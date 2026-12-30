package `in`.bluetext.dualcalculator

import android.content.res.ColorStateList
import android.content.res.Configuration
import android.graphics.Rect
import android.graphics.Typeface
import android.media.AudioManager
import android.media.ToneGenerator
import android.content.Intent
import androidx.activity.compose.setContent
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import android.os.Bundle
import android.os.SystemClock
import android.text.Editable
import android.text.InputType
import android.text.TextWatcher
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.InputDevice
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.SoundEffectConstants
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.ContextCompat
import androidx.core.view.GravityCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.MobileAds
import com.google.android.material.button.MaterialButton
import `in`.bluetext.dualcalculator.calc.ExpressionEvaluator
import `in`.bluetext.dualcalculator.data.CalculatorStorage
import `in`.bluetext.dualcalculator.databinding.ActivityMainBinding
import `in`.bluetext.dualcalculator.model.AppState
import `in`.bluetext.dualcalculator.model.CalculatorSession
import `in`.bluetext.dualcalculator.ui.CalculatorPaneController
import `in`.bluetext.dualcalculator.ui.ThemePalette
import `in`.bluetext.dualcalculator.ui.ToolCategory
import `in`.bluetext.dualcalculator.ui.ToolKind
import `in`.bluetext.dualcalculator.ui.ToolsAndSheets
import java.math.BigDecimal
import java.util.UUID
import kotlin.math.abs

class MainActivity : AppCompatActivity() {

    private lateinit var binding: ActivityMainBinding
    private lateinit var storage: CalculatorStorage
    private lateinit var state: AppState

    private lateinit var primaryPane: CalculatorPaneController
    private lateinit var secondaryPane: CalculatorPaneController

    private var activePaneIsSecondary = false
    private var isStoreMode = false
    private var adView: AdView? = null
    private var toneGenerator: ToneGenerator? = null
    private var lastJoystickMoveMs = 0L

    private var swipeStartX = 0f
    private var swipeStartY = 0f

    private val variablesLauncher = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { result ->
        state = storage.load()
        persistAndRefresh()
        if (result.resultCode == RESULT_OK) {
            val varName = result.data?.getStringExtra(VariablesActivity.EXTRA_INSERT_VALUE)
            if (!varName.isNullOrBlank()) {
                activePane().insertVariable(varName)
            }
        }
    }

    private fun openVariablesScreen() {
        val intent = android.content.Intent(this, VariablesActivity::class.java).apply {
            putExtra(VariablesActivity.EXTRA_CURRENT_VALUE, activePane().currentValueForStore())
        }
        variablesLauncher.launch(intent)
    }

    private val toolLauncher = registerForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            val data = result.data ?: return@registerForActivityResult
            when (data.getStringExtra(ToolActivity.EXTRA_ACTION)) {
                ToolActivity.ACTION_INSERT -> {
                    val value = data.getStringExtra(ToolActivity.EXTRA_INSERT_VALUE)
                    if (!value.isNullOrBlank()) activePane().insertValue(value)
                }
                ToolActivity.ACTION_HISTORY -> {
                    val expr = data.getStringExtra(ToolActivity.EXTRA_HISTORY_EXPR).orEmpty()
                    val res = data.getStringExtra(ToolActivity.EXTRA_HISTORY_RESULT).orEmpty()
                    if (expr.isNotBlank() && res.isNotBlank()) {
                        activeSession().rows.add(`in`.bluetext.dualcalculator.model.CalculationRow(expr, res))
                        persistAndRefresh()
                    }
                }
            }
        }
    }
    private val saveDispatcher = Dispatchers.IO.limitedParallelism(1)
    private var saveJob: kotlinx.coroutines.Job? = null

    private fun scheduleSave() {
        saveJob?.cancel()
        saveJob = lifecycleScope.launch(saveDispatcher) {
            kotlinx.coroutines.delay(300L)
            storage.save(state)
        }
    }

    private fun flushSaveNow() {
        saveJob?.cancel()
        saveJob = null
        storage.save(state)
    }

    private var trackingSwipe = false

    override fun onCreate(savedInstanceState: Bundle?) {
        storage = CalculatorStorage(this)
        state = storage.load()
        applyThemeMode(state.settings.themeMode)

        super.onCreate(savedInstanceState)
        if (!mobileAdsStarted) {
            mobileAdsStarted = true
            lifecycleScope.launch(Dispatchers.IO) {
                MobileAds.initialize(applicationContext) {
                    android.util.Log.i("DCAds", "MobileAds initialized")
                }
            }
        }
        binding = ActivityMainBinding.inflate(layoutInflater)
        val mappedInit = `in`.bluetext.dualcalculator.ui.CalcStateMapper.fromAppState(state)
        setContent {
            `in`.bluetext.dualcalculator.ui.ComposeCalculatorHost(
                initialState = `in`.bluetext.dualcalculator.ui.CalculatorUiState(
                    expression = mappedInit.sessions.getOrNull(mappedInit.activeIndex)?.currentInput.orEmpty(),
                    result = mappedInit.sessions.getOrNull(mappedInit.activeIndex)?.result ?: "0",
                    variables = mappedInit.variables
                ),
                initialSessions = mappedInit.sessions,
                initialVariables = mappedInit.variables,
                initialActiveIndex = mappedInit.activeIndex,
                onStateChanged = { snaps, vars, activeIdx ->
                    `in`.bluetext.dualcalculator.ui.CalcStateMapper.applyToAppState(state, snaps, vars, activeIdx)
                    scheduleSave()
                },
                onOpenHistory = {
                    ToolsAndSheets.showHistoryDialog(this, state) {
                        storage.save(state)
                    }
                },
                onOpenTools = {
                    startActivity(Intent(this, MediaToolsActivity::class.java))
                },
                onToolSelected = { toolId ->
                    when (`in`.bluetext.dualcalculator.core.tools.registry.ToolRoutes.targetFor(toolId)) {
                        `in`.bluetext.dualcalculator.core.tools.registry.RouteTarget.MEDIA -> {
                            val mode = when (toolId) {
                                "video" -> MediaToolsActivity.Mode.VIDEO
                                "music" -> MediaToolsActivity.Mode.MUSIC
                                "browser" -> MediaToolsActivity.Mode.BROWSER
                                "docs" -> MediaToolsActivity.Mode.DOCUMENTS
                                "zip" -> MediaToolsActivity.Mode.ARCHIVES
                                else -> MediaToolsActivity.Mode.GALLERY
                            }
                            startActivity(Intent(this, MediaToolsActivity::class.java).apply {
                                putExtra("extra_mode", mode.name)
                            })
                        }
                        `in`.bluetext.dualcalculator.core.tools.registry.RouteTarget.DEVICE -> {
                            startActivity(Intent(this, DeviceToolsActivity::class.java).apply {
                                putExtra(DeviceToolsActivity.EXTRA_TOOL_ID, toolId)
                            })
                        }
                        `in`.bluetext.dualcalculator.core.tools.registry.RouteTarget.ARCHIVE -> {
                            startActivity(Intent(this, ArchiveToolsActivity::class.java).apply {
                                putExtra(ArchiveToolsActivity.EXTRA_TOOL_ID, toolId)
                            })
                        }
                        `in`.bluetext.dualcalculator.core.tools.registry.RouteTarget.EXTRA -> {
                            startActivity(Intent(this, ExtraToolsActivity::class.java).apply {
                                putExtra(ExtraToolsActivity.EXTRA_TOOL_ID, toolId)
                            })
                        }
                        `in`.bluetext.dualcalculator.core.tools.registry.RouteTarget.PDF -> {
                            startActivity(Intent(this, PdfToolsActivity::class.java).apply {
                                putExtra(PdfToolsActivity.EXTRA_TOOL_ID, toolId)
                            })
                        }
                        `in`.bluetext.dualcalculator.core.tools.registry.RouteTarget.IMAGE -> {
                            startActivity(Intent(this, ImageToolsActivity::class.java).apply {
                                putExtra(ImageToolsActivity.EXTRA_TOOL_ID, toolId)
                            })
                        }
                        `in`.bluetext.dualcalculator.core.tools.registry.RouteTarget.QUICK -> {
                            startActivity(Intent(this, QuickToolsActivity::class.java).apply {
                                putExtra(QuickToolsActivity.EXTRA_TOOL_ID, toolId)
                            })
                        }
                        `in`.bluetext.dualcalculator.core.tools.registry.RouteTarget.CALC -> {
                            val kind = when (toolId) {
                                "emi" -> ToolKind.EMI
                                "gst" -> ToolKind.GST
                                "mortgage" -> ToolKind.MORTGAGE
                                "discount" -> ToolKind.DISCOUNT
                                "units" -> ToolKind.UNIT
                                "currency" -> ToolKind.CURRENCY
                                else -> ToolKind.DATE_AGE
                            }
                            startActivity(Intent(this, ToolActivity::class.java).apply {
                                putExtra(ToolActivity.EXTRA_TOOL_NAME, kind.name)
                            })
                        }
                        null -> {
                            val label = `in`.bluetext.dualcalculator.core.tools.registry.ToolRegistry.byId(toolId)?.name ?: toolId
                            androidx.appcompat.app.AlertDialog.Builder(this)
                                .setTitle("Coming soon")
                                .setMessage("$label is not available yet.")
                                .setPositiveButton("OK", null)
                                .show()
                        }
                    }
                },
                onOpenGames = {
                    startActivity(Intent(this, GamesActivity::class.java))
                },
                onOpenMore = {
                    ToolsAndSheets.showSettingsDialog(this, state) {
                        applyThemeMode(state.settings.themeMode)
                        storage.save(state)
                    }
                },
                onOpenVault = {
                    startActivity(Intent(this, VaultActivity::class.java))
                },
                onEvaluationCommitted = { sessionUuid, expr, res ->
                    val target = state.sessions.firstOrNull { it.id == sessionUuid }
                        ?: state.sessions.firstOrNull { it.id == state.primarySessionId }
                        ?: state.sessions.firstOrNull()
                    if (target != null) {
                        target.rows.add(`in`.bluetext.dualcalculator.model.CalculationRow(expression = expr, result = res))
                        target.currentInput = ""
                        target.justEvaluated = true
                        scheduleSave()
                    }
                },
                adSlot = {
                    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
                    val adView = androidx.compose.runtime.remember {
                        com.google.android.gms.ads.AdView(this@MainActivity).apply {
                            setAdSize(com.google.android.gms.ads.AdSize.BANNER)
                            adUnitId = getString(R.string.admob_banner_unit_id)
                            adListener = object : com.google.android.gms.ads.AdListener() {
                                override fun onAdLoaded() {
                                    android.util.Log.i("DCAds", "loaded")
                                }

                                override fun onAdFailedToLoad(error: com.google.android.gms.ads.LoadAdError) {
                                    android.util.Log.w("DCAds", "failed code=${error.code} msg=${error.message}")
                                }
                            }
                            loadAd(com.google.android.gms.ads.AdRequest.Builder().build())
                        }
                    }
                    androidx.compose.runtime.DisposableEffect(lifecycleOwner, adView) {
                        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
                            when (event) {
                                androidx.lifecycle.Lifecycle.Event.ON_PAUSE -> adView.pause()
                                androidx.lifecycle.Lifecycle.Event.ON_RESUME -> adView.resume()
                                else -> Unit
                            }
                        }
                        lifecycleOwner.lifecycle.addObserver(observer)
                        onDispose {
                            lifecycleOwner.lifecycle.removeObserver(observer)
                            adView.destroy()
                        }
                    }
                    androidx.compose.ui.viewinterop.AndroidView(factory = { adView })
                }
            )
        }
        return
        setContentView(binding.root)

        ViewCompat.setOnApplyWindowInsetsListener(binding.mainRoot) { v, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            v.setPadding(bars.left, bars.top, bars.right, bars.bottom)
            insets
        }

        val drawerBasePad = (12f * resources.displayMetrics.density).toInt()
        ViewCompat.setOnApplyWindowInsetsListener(binding.navDrawer.root) { v, insets ->
            val bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
            )
            v.setPadding(
                drawerBasePad + bars.left,
                drawerBasePad + bars.top,
                drawerBasePad,
                drawerBasePad + bars.bottom
            )
            insets
        }

        primaryPane = CalculatorPaneController(
            binding = binding.panePrimary,
            variableLookup = ::numericVariables,
            onActivated = { setActivePane(secondary = false) },
            onStateChanged = { persistAndRefresh() },
            onSessionHeaderClicked = { session -> showSessionOptionsDialog(session) },
            onSaveToVarClick = { value -> showQuickSaveVariableDialog(value) }
        )

        secondaryPane = CalculatorPaneController(
            binding = binding.paneSecondary,
            variableLookup = ::numericVariables,
            onActivated = { setActivePane(secondary = true) },
            onStateChanged = { persistAndRefresh() },
            onSessionHeaderClicked = { session -> showSessionOptionsDialog(session) },
            onSaveToVarClick = { value -> showQuickSaveVariableDialog(value) }
        )

        binding.btnMenu.setOnClickListener {
            renderDrawerContent(binding.navDrawer.etToolSearch.text.toString())
            binding.drawerLayout.openDrawer(GravityCompat.START)
        }
        binding.btnReset.setOnClickListener { resetVariablesAndInput() }
        binding.btnHistory.setOnClickListener {
            ToolsAndSheets.showHistoryDialog(this, state) {
                persistAndRefresh()
                primaryPane.bindSession(findSession(state.primarySessionId) ?: state.sessions.first())
                secondaryPane.bindSession(findSession(state.secondarySessionId) ?: state.sessions.first())
            }
        }
        binding.btnAddSession.setOnClickListener { addNewSession() }
        binding.btnVars.setOnClickListener { openVariablesScreen() }
        binding.btnToggleDual.setOnClickListener { toggleDualMode() }
        binding.btnSto.setOnClickListener { toggleStoreMode() }
        binding.btnAddVariable.setOnClickListener { showAddVariableDialog() }

        setupSharedKeypad()
        setupScientificBar()
        setupDrawer()

        binding.navCalc.setOnClickListener {
            binding.drawerLayout.closeDrawer(GravityCompat.START)
        }
        binding.navTools.setOnClickListener {
            renderDrawerContent(binding.navDrawer.etToolSearch.text.toString())
            binding.drawerLayout.openDrawer(GravityCompat.START)
        }
        binding.navGames.setOnClickListener {
            startActivity(android.content.Intent(this, GamesActivity::class.java))
        }
        binding.navHistory.setOnClickListener {
            binding.btnHistory.performClick()
        }
        binding.navMore.setOnClickListener {
            binding.navDrawer.btnDrawerSettings.performClick()
        }

        bindAll()
        setupBannerAd()
    }

    override fun onStart() {
        super.onStart()
        if (!::primaryPane.isInitialized) return
        // Reload from storage because ToolActivity and VariablesActivity write directly to it while MainActivity is stopped.
        state = storage.load()
        persistAndRefresh()
    }

    override fun onStop() {
        flushSaveNow()
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        adView?.resume()
    }

    override fun onPause() {
        adView?.pause()
        storage.save(state)
        super.onPause()
    }

    override fun onDestroy() {
        adView?.destroy()
        toneGenerator?.release()
        toneGenerator = null
        super.onDestroy()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        if (!::primaryPane.isInitialized) return super.onConfigurationChanged(newConfig)
        super.onConfigurationChanged(newConfig)
        applyLayoutMode()
    }

    private fun applyThemeMode(mode: String) {
        val target = when (mode) {
            "dark" -> AppCompatDelegate.MODE_NIGHT_YES
            else -> AppCompatDelegate.MODE_NIGHT_NO
        }
        if (AppCompatDelegate.getDefaultNightMode() != target) {
            AppCompatDelegate.setDefaultNightMode(target)
        }
    }

    private fun isWideScreen(): Boolean = resources.configuration.screenWidthDp >= 600

    /**
     * Phones (< 600dp) always use 1 swipeable box; tablets/desktop (>= 600dp) support Dual split view.
     */
    private fun isDualEnabled(): Boolean {
        return isWideScreen() && (state.isDualMode ?: true)
    }

    private fun activePane(): CalculatorPaneController {
        return if (isDualEnabled() && activePaneIsSecondary) secondaryPane else primaryPane
    }

    private fun activeSession(): CalculatorSession {
        val id = if (isDualEnabled() && activePaneIsSecondary) {
            state.secondarySessionId
        } else {
            state.primarySessionId
        }
        return findSession(id) ?: state.sessions.first()
    }

    private fun setActivePane(secondary: Boolean) {
        val target = secondary && isDualEnabled()
        if (activePaneIsSecondary == target) return
        activePaneIsSecondary = target
        updateActivePaneHighlight()
        updateTopCenterTitle()
        renderSessionTabs()
    }

    private fun updateActivePaneHighlight() {
        val dual = isDualEnabled()
        if (dual) {
            primaryPane.setActive(!activePaneIsSecondary)
            secondaryPane.setActive(activePaneIsSecondary)
        } else {
            primaryPane.setBorderless()
        }
    }

    private fun updateTopCenterTitle() {
        val primary = findSession(state.primarySessionId) ?: state.sessions.first()
        val secondary = findSession(state.secondarySessionId) ?: primary
        val dual = isDualEnabled()
        val modeLabel = if (state.settings.scientificMode) "Scientific" else "Shopkeeper"

        if (dual) {
            binding.tvTopTitle.text = "${primary.name}  |  ${secondary.name}"
            binding.tvTopSubtitle.visibility = View.VISIBLE
            binding.tvTopSubtitle.text = "Active: ${activeSession().name} · $modeLabel"
        } else {
            binding.tvTopTitle.text = primary.name
            binding.tvTopSubtitle.visibility = View.GONE
        }
    }

    private fun applyAccentColors() {
        val accent = ThemePalette.get(this, state.settings.accentTheme)
        val softList = ColorStateList.valueOf(accent.softBg)

        binding.btnMenu.backgroundTintList = softList
        binding.btnMenu.iconTint = ColorStateList.valueOf(accent.softText)
        binding.btnReset.backgroundTintList = softList
        binding.btnReset.setTextColor(accent.softText)
        binding.btnHistory.backgroundTintList = softList
        binding.btnHistory.setTextColor(accent.softText)
        binding.btnAddSession.backgroundTintList = softList
        binding.btnAddSession.setTextColor(accent.softText)
        binding.btnAddVariable.setTextColor(accent.primary)
        binding.btnToggleDual.setTextColor(accent.primary)

        val k = binding.sharedKeypad
        k.sBtnEquals.backgroundTintList = ColorStateList.valueOf(accent.primary)
        k.sBtnEquals.setTextColor(accent.onPrimary)
        for (opBtn in listOf(k.sBtnParen, k.sBtnPercent, k.sBtnDivide, k.sBtnMultiply, k.sBtnMinus, k.sBtnPlus)) {
            opBtn.backgroundTintList = softList
            opBtn.setTextColor(accent.softText)
        }

        primaryPane.applyAccent(accent)
        secondaryPane.applyAccent(accent)
    }

    private fun bindAll() {
        val primarySession = findSession(state.primarySessionId) ?: state.sessions.first()
        val secondarySession = findSession(state.secondarySessionId) ?: state.sessions.getOrElse(1) { primarySession }
        state.primarySessionId = primarySession.id
        state.secondarySessionId = secondarySession.id

        primaryPane.bindSession(primarySession)
        secondaryPane.bindSession(secondarySession)

        applyLayoutMode()
        applyAccentColors()
        updateTopCenterTitle()
        renderSessionTabs()
        renderVariableChips()
        updateStoreModeUi()
        renderDrawerContent(binding.navDrawer.etToolSearch.text.toString())
    }

    private fun applyLayoutMode() {
        val wide = isWideScreen()
        val dual = isDualEnabled()
        val useSharedKeypad = !wide

        binding.btnToggleDual.visibility = if (wide) View.VISIBLE else View.GONE
        binding.btnToggleDual.text = getString(if (dual) R.string.dual_view else R.string.single_view)
        binding.paneSecondary.root.visibility = if (dual) View.VISIBLE else View.GONE
        binding.paneSpacer.visibility = if (dual) View.VISIBLE else View.GONE
        binding.sharedKeypad.sharedKeypadRoot.visibility = if (useSharedKeypad) View.VISIBLE else View.GONE
        binding.scientificBar.visibility = if (state.settings.scientificMode) View.VISIBLE else View.GONE

        val keypadLp = binding.sharedKeypad.sharedKeypadRoot.layoutParams as LinearLayout.LayoutParams
        keypadLp.weight = if (state.settings.largeKeypad) 1.65f else 1.35f
        binding.sharedKeypad.sharedKeypadRoot.layoutParams = keypadLp

        primaryPane.setKeypadVisible(!useSharedKeypad)
        secondaryPane.setKeypadVisible(dual && !useSharedKeypad)
        primaryPane.setKeypadLarge(state.settings.largeKeypad)
        secondaryPane.setKeypadLarge(state.settings.largeKeypad)

        if (!dual) {
            activePaneIsSecondary = false
        }

        binding.panesContainer.orientation = LinearLayout.HORIZONTAL
        val primaryLp = binding.panePrimary.root.layoutParams as LinearLayout.LayoutParams
        val secondaryLp = binding.paneSecondary.root.layoutParams as LinearLayout.LayoutParams
        primaryLp.width = 0
        primaryLp.height = ViewGroup.LayoutParams.MATCH_PARENT
        secondaryLp.width = 0
        secondaryLp.height = ViewGroup.LayoutParams.MATCH_PARENT
        primaryLp.weight = 1f
        secondaryLp.weight = 1f
        binding.panePrimary.root.layoutParams = primaryLp
        binding.paneSecondary.root.layoutParams = secondaryLp

        updateActivePaneHighlight()
    }

    private fun setupSharedKeypad() {
        val k = binding.sharedKeypad
        val digitAndOp = listOf(
            k.sBtn0 to "0", k.sBtn1 to "1", k.sBtn2 to "2", k.sBtn3 to "3",
            k.sBtn4 to "4", k.sBtn5 to "5", k.sBtn6 to "6", k.sBtn7 to "7",
            k.sBtn8 to "8", k.sBtn9 to "9", k.sBtnDot to ".",
            k.sBtnPlus to "+", k.sBtnMinus to "-", k.sBtnMultiply to "×",
            k.sBtnDivide to "÷", k.sBtnPercent to "%"
        )
        for ((btn, token) in digitAndOp) {
            btn.setOnClickListener {
                performHaptic(btn)
                activePane().appendToken(token)
            }
        }
        k.sBtnParen.setOnClickListener {
            performHaptic(it)
            activePane().insertSmartParen()
        }
        k.sBtnBackspace.setOnClickListener {
            performHaptic(it)
            activePane().backspace()
        }
        k.sBtnClear.setOnClickListener {
            performHaptic(it)
            activePane().clearInput()
        }
        k.sBtnClear.setOnLongClickListener {
            performHaptic(it)
            activePane().clearAll()
            true
        }
        k.sBtnEquals.setOnClickListener {
            performHaptic(it)
            val expr = activeSession().currentInput
            if (`in`.bluetext.dualcalculator.data.VaultStorage(this).matchesSecretCode(expr)) {
                activePane().clearInput()
                openHiddenLocker()
                return@setOnClickListener
            }
            activePane().evaluateAndCommit()
        }
    }

    private fun setupScientificBar() {
        val container = binding.scientificButtons
        container.removeAllViews()
        val tokens = listOf("sqrt(", "sin(", "cos(", "tan(", "log(", "ln(", "^", "π")
        val marginEnd = (6 * resources.displayMetrics.density).toInt()
        val accent = ThemePalette.get(this, state.settings.accentTheme)
        for (tok in tokens) {
            val btn = MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
                text = tok.removeSuffix("(")
                textSize = 12f
                insetTop = 0
                insetBottom = 0
                minWidth = 0
                isAllCaps = false
                setPadding(24, 0, 24, 0)
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    (34 * resources.displayMetrics.density).toInt()
                ).apply { setMargins(0, 0, marginEnd, 0) }
                setBackgroundColor(accent.softBg)
                setTextColor(accent.softText)
                setOnClickListener {
                    performHaptic(it)
                    activePane().appendToken(tok)
                }
            }
            container.addView(btn)
        }
    }

    private fun performHaptic(view: View) {
        view.animate().cancel()
        view.scaleX = 0.89f
        view.scaleY = 0.89f
        view.animate()
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(140L)
            .setInterpolator(android.view.animation.OvershootInterpolator(2.0f))
            .start()

        if (state.settings.soundFeedback) {
            try {
                if (toneGenerator == null) {
                    toneGenerator = ToneGenerator(AudioManager.STREAM_MUSIC, 85)
                }
                toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP, 35)
            } catch (_: Throwable) {
                view.playSoundEffect(SoundEffectConstants.CLICK)
            }
        }
        if (state.settings.hapticFeedback) {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }

    // --- Navigation Drawer & Tools Menu ---

    private fun setupDrawer() {
        val d = binding.navDrawer
        d.btnCloseDrawer.setOnClickListener { binding.drawerLayout.closeDrawer(GravityCompat.START) }
        d.btnDrawerNewSession.setOnClickListener {
            addNewSession()
            binding.drawerLayout.closeDrawer(GravityCompat.START)
        }
        d.btnDrawerVariables.setOnClickListener {
            binding.drawerLayout.closeDrawer(GravityCompat.START)
            openVariablesScreen()
        }
        d.btnDrawerHistory.setOnClickListener {
            binding.drawerLayout.closeDrawer(GravityCompat.START)
            ToolsAndSheets.showHistoryDialog(this, state) {
                persistAndRefresh()
                primaryPane.bindSession(findSession(state.primarySessionId) ?: state.sessions.first())
                secondaryPane.bindSession(findSession(state.secondarySessionId) ?: state.sessions.first())
            }
        }
        d.btnDrawerSettings.setOnClickListener {
            binding.drawerLayout.closeDrawer(GravityCompat.START)
            ToolsAndSheets.showSettingsDialog(this, state) {
                storage.save(state)
                applyLayoutMode()
                applyAccentColors()
                setupScientificBar()
                renderSessionTabs()
                renderVariableChips()
                updateStoreModeUi()
            }
        }
        d.etToolSearch.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                renderDrawerContent(s?.toString().orEmpty())
            }
        })
    }

    private fun renderDrawerContent(query: String) {
        val d = binding.navDrawer
        val density = resources.displayMetrics.density
        fun dp(v: Int): Int = (v * density).toInt()
        val q = query.trim().lowercase()
        val accent = ThemePalette.get(this, state.settings.accentTheme)

        d.btnDrawerNewSession.backgroundTintList = ColorStateList.valueOf(accent.softBg)
        d.btnDrawerNewSession.setTextColor(accent.softText)

        fun applyRowStyle(view: View, selected: Boolean) {
            view.background = android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                cornerRadius = 10f * density
                if (selected) {
                    setColor(accent.softBg)
                    setStroke((1.5f * density).toInt(), accent.primary)
                } else {
                    setColor(ContextCompat.getColor(this@MainActivity, R.color.pane_bg_inactive))
                    setStroke((1f * density).toInt(), ContextCompat.getColor(this@MainActivity, R.color.pane_border_inactive))
                }
            }
        }

        d.drawerSessionsList.removeAllViews()
        val activeId = activeSession().id
        for (session in state.sessions) {
            var sSum = BigDecimal.ZERO
            session.rows.forEach { it.result.toBigDecimalOrNull()?.let { v -> sSum = sSum.add(v) } }
            val sumText = if (session.rows.isEmpty()) "" else "Σ ${ExpressionEvaluator.formatDecimal(sSum)}"
            val isCurr = session.id == activeId

            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                minimumHeight = dp(46)
                setPadding(dp(12), dp(8), dp(12), dp(8))
                applyRowStyle(this, isCurr)
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(6) }
                setOnClickListener {
                    selectSessionForActivePane(session)
                    binding.drawerLayout.closeDrawer(GravityCompat.START)
                }
            }
            row.addView(TextView(this).apply {
                text = session.name
                textSize = 15f
                setTypeface(null, Typeface.BOLD)
                setTextColor(if (isCurr) accent.softText else ContextCompat.getColor(context, R.color.text_primary))
                layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
            })
            if (sumText.isNotEmpty()) {
                row.addView(TextView(this).apply {
                    text = sumText
                    textSize = 13f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(if (isCurr) accent.softText else ContextCompat.getColor(context, R.color.text_secondary))
                })
            }
            d.drawerSessionsList.addView(row)
        }

        fun toolItem(title: String, subtitle: String, badge: String? = null, onClick: () -> Unit): View? {
            if (q.isNotEmpty() && !title.lowercase().contains(q) && !subtitle.lowercase().contains(q)) {
                return null
            }
            val isActive = badge != null
            return LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                minimumHeight = dp(46)
                setPadding(dp(12), dp(8), dp(12), dp(8))
                applyRowStyle(this, isActive)
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(6) }
                setOnClickListener { onClick() }

                addView(TextView(context).apply {
                    text = title
                    textSize = 15f
                    setTypeface(null, Typeface.BOLD)
                    setTextColor(if (isActive) accent.softText else ContextCompat.getColor(context, R.color.text_primary))
                    layoutParams = LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f)
                })

                if (badge != null) {
                    addView(TextView(context).apply {
                        text = "●"
                        textSize = 11f
                        setTextColor(accent.primary)
                    })
                }
            }
        }

        d.drawerCoreList.removeAllViews()
        data class CoreTile(val icon: String, val label: String, val active: Boolean = false, val onClick: () -> Unit)
        val coreTiles = listOf(
            CoreTile("🧮", "Standard", !state.settings.scientificMode) {
                state.settings.scientificMode = false
                storage.save(state)
                bindAll()
                binding.drawerLayout.closeDrawer(GravityCompat.START)
            },
            CoreTile("📐", "Scientific", state.settings.scientificMode) {
                state.settings.scientificMode = true
                storage.save(state)
                bindAll()
                binding.drawerLayout.closeDrawer(GravityCompat.START)
            },
            CoreTile("🖼️", "Gallery") {
                binding.drawerLayout.closeDrawer(GravityCompat.START)
                startActivity(android.content.Intent(this, MediaToolsActivity::class.java).putExtra(MediaToolsActivity.EXTRA_MODE, MediaToolsActivity.Mode.GALLERY.name))
            },
            CoreTile("🎬", "Video") {
                binding.drawerLayout.closeDrawer(GravityCompat.START)
                startActivity(android.content.Intent(this, MediaToolsActivity::class.java).putExtra(MediaToolsActivity.EXTRA_MODE, MediaToolsActivity.Mode.VIDEO.name))
            },
            CoreTile("🎵", "Music") {
                binding.drawerLayout.closeDrawer(GravityCompat.START)
                startActivity(android.content.Intent(this, MediaToolsActivity::class.java).putExtra(MediaToolsActivity.EXTRA_MODE, MediaToolsActivity.Mode.MUSIC.name))
            },
            CoreTile("🌐", "Browser") {
                binding.drawerLayout.closeDrawer(GravityCompat.START)
                startActivity(android.content.Intent(this, MediaToolsActivity::class.java).putExtra(MediaToolsActivity.EXTRA_MODE, MediaToolsActivity.Mode.BROWSER.name))
            },
            CoreTile("🎮", "Games") {
                binding.drawerLayout.closeDrawer(GravityCompat.START)
                startActivity(android.content.Intent(this, GamesActivity::class.java))
            },
            CoreTile("➕", "More") {
                Toast.makeText(this, "More tools coming soon", Toast.LENGTH_SHORT).show()
            }
        )
        val filteredCore = if (q.isEmpty()) coreTiles else coreTiles.filter { it.label.lowercase().contains(q) }
        var idx = 0
        while (idx < filteredCore.size) {
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = dp(8) }
            }
            for (c in 0 until 2) {
                val tile = filteredCore.getOrNull(idx + c)
                val card = LinearLayout(this).apply {
                    orientation = LinearLayout.VERTICAL
                    gravity = Gravity.CENTER
                    setPadding(dp(8), dp(12), dp(8), dp(12))
                    layoutParams = LinearLayout.LayoutParams(0, dp(72), 1f).apply {
                        if (c == 0) marginEnd = dp(8)
                    }
                    if (tile != null) {
                        applyRowStyle(this, tile.active)
                        setOnClickListener { tile.onClick() }
                    } else {
                        visibility = View.INVISIBLE
                    }
                }
                if (tile != null) {
                    card.addView(TextView(this).apply {
                        text = tile.icon
                        textSize = 22f
                        gravity = Gravity.CENTER
                    })
                    card.addView(TextView(this).apply {
                        text = tile.label
                        textSize = 13f
                        setTypeface(null, Typeface.BOLD)
                        gravity = Gravity.CENTER
                        setTextColor(if (tile.active) accent.softText else ContextCompat.getColor(context, R.color.text_primary))
                    })
                }
                row.addView(card)
            }
            d.drawerCoreList.addView(row)
            idx += 2
        }

        fun populateTools(container: LinearLayout, category: ToolCategory) {
            container.removeAllViews()
            for (kind in ToolKind.entries.filter { it.category == category }) {
                toolItem("${kind.emoji}  ${kind.title}", kind.subtitle) {
                    binding.drawerLayout.closeDrawer(GravityCompat.START)
                    toolLauncher.launch(
                        android.content.Intent(this, ToolActivity::class.java)
                            .putExtra(ToolActivity.EXTRA_TOOL_NAME, kind.name)
                            .putExtra(ToolActivity.EXTRA_TARGET_SESSION_ID, activeSession().id)
                    )
                }?.let { container.addView(it) }
            }
        }
        populateTools(d.drawerFinanceList, ToolCategory.FINANCE)
        populateTools(d.drawerConvertersList, ToolCategory.CONVERTER)
    }

    // --- Sessions & Swipe Switching ---

    private fun toggleDualMode() {
        val next = !isDualEnabled()
        state.isDualMode = next
        if (next && state.sessions.size < 2) {
            addNewSession(bindToSecondary = true)
            return
        }
        if (next && state.primarySessionId == state.secondarySessionId) {
            state.secondarySessionId = state.sessions.first { it.id != state.primarySessionId }.id
        }
        storage.save(state)
        bindAll()
    }

    private fun nextUniqueSessionName(): String {
        val existing = state.sessions.map { it.name }.toSet()
        var n = 1
        while ("Calc $n" in existing) n++
        return "Calc $n"
    }

    private fun addNewSession(bindToSecondary: Boolean = false) {
        val newSession = CalculatorSession(id = UUID.randomUUID().toString(), name = nextUniqueSessionName())
        state.sessions.add(newSession)
        if (bindToSecondary || (isDualEnabled() && activePaneIsSecondary)) {
            state.secondarySessionId = newSession.id
        } else {
            state.primarySessionId = newSession.id
        }
        storage.save(state)
        bindAll()
    }

    private fun selectSessionForActivePane(session: CalculatorSession, swipeDirection: Int = 0) {
        android.util.Log.d("SwipeTrack", "selectSession: target='${session.name}'('${session.currentInput}') dir=$swipeDirection dual=${isDualEnabled()}")
        if (isDualEnabled() && activePaneIsSecondary) {
            state.secondarySessionId = session.id
        } else {
            state.primarySessionId = session.id
        }
        storage.save(state)
        bindAll()

        if (swipeDirection != 0) {
            val targetView = if (isDualEnabled() && activePaneIsSecondary) {
                binding.paneSecondary.root
            } else {
                binding.panePrimary.root
            }
            val shift = swipeDirection * 64f * resources.displayMetrics.density
            targetView.translationX = shift
            targetView.alpha = 0.65f
            targetView.animate().translationX(0f).alpha(1f).setDuration(180L).start()
        }
    }

    private fun cycleActiveSession(step: Int) {
        if (state.sessions.size <= 1) return
        val currentId = activeSession().id
        val idx = state.sessions.indexOfFirst { it.id == currentId }.coerceAtLeast(0)
        val nextIdx = (idx + step + state.sessions.size) % state.sessions.size
        selectSessionForActivePane(state.sessions[nextIdx], swipeDirection = step)
    }

    private fun renderSessionTabs() {
        val container = binding.sessionTabsContainer
        container.removeAllViews()
        val dual = isDualEnabled()
        val marginEnd = (6 * resources.displayMetrics.density).toInt()
        val accent = ThemePalette.get(this, state.settings.accentTheme)

        for (session in state.sessions) {
            val isPrimary = session.id == state.primarySessionId
            val isSecondary = dual && session.id == state.secondarySessionId
            val isSelectedInActive = if (dual && activePaneIsSecondary) isSecondary else isPrimary

            val chip = MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
                text = when {
                    dual && isPrimary && isSecondary -> "${session.name} (L/R)"
                    dual && isPrimary -> "${session.name} (L)"
                    dual && isSecondary -> "${session.name} (R)"
                    else -> session.name
                }
                textSize = 12f
                insetTop = 0
                insetBottom = 0
                minWidth = 0
                setPadding(24, 0, 24, 0)
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    (32 * resources.displayMetrics.density).toInt()
                ).apply { setMargins(0, 0, marginEnd, 0) }
                isFocusable = true
                if (isSelectedInActive) {
                    setBackgroundColor(accent.primary)
                    setTextColor(accent.onPrimary)
                } else if (isPrimary || isSecondary) {
                    setBackgroundColor(accent.softBg)
                    setTextColor(accent.softText)
                } else {
                    setTextColor(ContextCompat.getColor(context, R.color.text_primary))
                }
                setOnClickListener { selectSessionForActivePane(session) }
                setOnLongClickListener {
                    showSessionOptionsDialog(session)
                    true
                }
            }
            container.addView(chip)
        }
    }

    // --- Shared Variables & 1-Tap Save ---

    private fun renderVariableChips() {
        val container = binding.variablesContainer
        container.removeAllViews()
        val marginEnd = (6 * resources.displayMetrics.density).toInt()
        val accent = ThemePalette.get(this, state.settings.accentTheme)

        for ((name, value) in state.variables) {
            val hasValue = value.isNotBlank()
            val chip = MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
                text = if (hasValue) "$name = $value" else name
                textSize = 12f
                insetTop = 0
                insetBottom = 0
                minWidth = 0
                isAllCaps = false
                setPadding(22, 0, 22, 0)
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    (32 * resources.displayMetrics.density).toInt()
                ).apply { setMargins(0, 0, marginEnd, 0) }
                isFocusable = true
                setBackgroundColor(
                    if (hasValue) accent.softBg else ContextCompat.getColor(context, R.color.var_chip_empty_bg)
                )
                setTextColor(
                    if (hasValue) accent.softText else ContextCompat.getColor(context, R.color.text_secondary)
                )
                setOnClickListener { onVariableClicked(name, value) }
                setOnLongClickListener {
                    showVariableOptionsDialog(name)
                    true
                }
            }
            container.addView(chip)
        }
    }

    private fun showQuickSaveVariableDialog(valueToSave: String) {
        val keys = state.variables.keys.toList()
        val labels = keys.map { k ->
            val existing = state.variables[k].orEmpty()
            if (existing.isNotBlank()) "Overwrite $k (currently $existing)" else "Save into $k"
        } + "+ Create New Variable"

        AlertDialog.Builder(this)
            .setTitle("Save $valueToSave to Variable")
            .setItems(labels.toTypedArray()) { _, which ->
                if (which == keys.size) {
                    showAddVariableDialog()
                } else {
                    val chosen = keys[which]
                    state.variables[chosen] = valueToSave
                    isStoreMode = false
                    updateStoreModeUi()
                    persistAndRefresh()
                    Toast.makeText(this, "Saved $chosen = $valueToSave", Toast.LENGTH_SHORT).show()
                }
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun resetVariablesAndInput() {
        AlertDialog.Builder(this)
            .setTitle("Reset Variables & Input?")
            .setMessage("This will clear all saved variables and current inputs. Your calculation history will be kept.")
            .setPositiveButton("Reset") { _, _ ->
                state.variables.clear()
                state.variables.putAll(CalculatorStorage.defaultVariableSlots())
                state.variableNotes.clear()
                isStoreMode = false
                for (s in state.sessions) {
                    s.currentInput = ""
                    s.justEvaluated = false
                }
                storage.save(state)
                bindAll()
                Toast.makeText(this, "Variables & input reset (history kept)", Toast.LENGTH_SHORT).show()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun toggleStoreMode() {
        if (!isStoreMode && activePane().currentValueForStore() == null) {
            Toast.makeText(this, "Calculate a number first to save", Toast.LENGTH_SHORT).show()
            return
        }
        isStoreMode = !isStoreMode
        updateStoreModeUi()
    }

    private fun updateStoreModeUi() {
        val accent = ThemePalette.get(this, state.settings.accentTheme)
        if (isStoreMode) {
            val valToStore = activePane().currentValueForStore()
            if (valToStore == null) {
                isStoreMode = false
                binding.tvStoreHint.visibility = View.GONE
            } else {
                binding.tvStoreHint.visibility = View.VISIBLE
                binding.tvStoreHint.text = getString(R.string.store_mode_active, valToStore)
                binding.btnSto.setBackgroundColor(ContextCompat.getColor(this, R.color.sto_active_bg))
                binding.btnSto.setTextColor(ContextCompat.getColor(this, R.color.brand_secondary))
                return
            }
        }
        binding.tvStoreHint.visibility = View.GONE
        binding.btnSto.setBackgroundColor(ContextCompat.getColor(this, android.R.color.transparent))
        binding.btnSto.setTextColor(accent.primary)
    }

    private fun onVariableClicked(name: String, currentValue: String) {
        if (isStoreMode) {
            val valToStore = activePane().currentValueForStore()
            if (valToStore != null) {
                state.variables[name] = valToStore
                isStoreMode = false
                updateStoreModeUi()
                persistAndRefresh()
                Toast.makeText(this, "Saved $name = $valToStore", Toast.LENGTH_SHORT).show()
            }
            return
        }

        if (currentValue.isNotBlank()) {
            activePane().insertVariable(name)
        } else {
            val valToStore = activePane().currentValueForStore()
            if (valToStore != null) {
                state.variables[name] = valToStore
                persistAndRefresh()
                Toast.makeText(this, "Saved $name = $valToStore", Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(this, "Calculate a value first, then tap $name or Save → Var", Toast.LENGTH_SHORT).show()
            }
        }
    }

    private fun showAddVariableDialog() {
        val input = EditText(this).apply {
            hint = "Variable name (e.g. Milk, Tax)"
            inputType = InputType.TYPE_CLASS_TEXT
        }
        val currentVal = activePane().currentValueForStore()
        val message = if (currentVal != null) {
            "Current value ($currentVal) will be saved to this variable."
        } else {
            "Use letters or underscores (e.g. Milk, GST)."
        }

        AlertDialog.Builder(this)
            .setTitle("New Variable")
            .setMessage(message)
            .setView(input)
            .setPositiveButton("Save") { _, _ ->
                val clean = input.text.toString().trim().replace(Regex("[^A-Za-z0-9_]"), "")
                val reserved = setOf("sin", "cos", "tan", "log", "ln", "sqrt", "pi", "e")
                if (clean.isEmpty() || !clean.first().isLetter()) {
                    Toast.makeText(this, "Name must start with a letter", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                if (clean.lowercase() in reserved) {
                    Toast.makeText(this, "'$clean' is a reserved math name", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                if (state.variables.keys.any { it.equals(clean, ignoreCase = true) }) {
                    Toast.makeText(this, "Variable '$clean' already exists", Toast.LENGTH_SHORT).show()
                    return@setPositiveButton
                }
                state.variables[clean] = currentVal ?: ""
                isStoreMode = false
                updateStoreModeUi()
                persistAndRefresh()
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun showVariableOptionsDialog(name: String) {
        val options = mutableListOf("Save current result into $name", "Open Variables & Inventory", "Clear $name")
        val isDefault = name in CalculatorStorage.DEFAULT_VAR_KEYS
        if (!isDefault) options.add("Delete $name")

        AlertDialog.Builder(this)
            .setTitle("Variable $name")
            .setItems(options.toTypedArray()) { _, which ->
                when (which) {
                    0 -> {
                        val valToStore = activePane().currentValueForStore()
                        if (valToStore != null) {
                            state.variables[name] = valToStore
                            persistAndRefresh()
                        } else {
                            Toast.makeText(this, "No result to save", Toast.LENGTH_SHORT).show()
                        }
                    }
                    1 -> openVariablesScreen()
                    2 -> {
                        state.variables[name] = ""
                        persistAndRefresh()
                    }
                    3 -> {
                        state.variables.remove(name)
                        state.variableNotes.remove(name)
                        persistAndRefresh()
                    }
                }
            }
            .show()
    }

    private fun showSessionOptionsDialog(session: CalculatorSession) {
        val options = mutableListOf("Rename session")
        if (state.sessions.size > 1) options.add("Close session")

        AlertDialog.Builder(this)
            .setTitle(session.name)
            .setItems(options.toTypedArray()) { _, which ->
                if (which == 0) {
                    val input = EditText(this).apply { setText(session.name) }
                    AlertDialog.Builder(this)
                        .setTitle("Rename Session")
                        .setView(input)
                        .setPositiveButton("Save") { _, _ ->
                            val newName = input.text.toString().trim()
                            if (newName.isNotEmpty()) {
                                session.name = newName
                                storage.save(state)
                                bindAll()
                            }
                        }
                        .setNegativeButton("Cancel", null)
                        .show()
                } else if (which == 1 && state.sessions.size > 1) {
                    AlertDialog.Builder(this)
                        .setTitle("Close ${session.name}?")
                        .setMessage("This will delete all ${session.rows.size} history rows in ${session.name}.")
                        .setPositiveButton("Close") { _, _ ->
                            state.sessions.removeAll { it.id == session.id }
                            if (state.primarySessionId == session.id) {
                                state.primarySessionId = state.sessions.first().id
                            }
                            if (state.secondarySessionId == session.id) {
                                state.secondarySessionId = state.sessions.getOrElse(1) { state.sessions.first() }.id
                            }
                            storage.save(state)
                            bindAll()
                        }
                        .setNegativeButton("Cancel", null)
                        .show()
                }
            }
            .show()
    }

    private fun numericVariables(): Map<String, BigDecimal> {
        val map = LinkedHashMap<String, BigDecimal>()
        for ((k, v) in state.variables) {
            val bd = v.toBigDecimalOrNull() ?: continue
            map[k] = bd
        }
        return map
    }

    private fun persistAndRefresh() {
        if (!::primaryPane.isInitialized || !::secondaryPane.isInitialized) return
        storage.save(state)
        primaryPane.refreshPreview()
        secondaryPane.refreshPreview()
        renderVariableChips()
        renderSessionTabs()
        updateTopCenterTitle()
        if (isStoreMode) updateStoreModeUi()
    }

    private fun findSession(id: String): CalculatorSession? = state.sessions.firstOrNull { it.id == id }

    // --- Horizontal Swipe to Switch Sessions ---

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (!binding.drawerLayout.isDrawerOpen(GravityCompat.START)) {
            when (ev.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    val rect = Rect()
                    binding.panesContainer.getGlobalVisibleRect(rect)
                    if (rect.contains(ev.rawX.toInt(), ev.rawY.toInt())) {
                        swipeStartX = ev.rawX
                        swipeStartY = ev.rawY
                        trackingSwipe = true
                    } else {
                        trackingSwipe = false
                    }
                }
                MotionEvent.ACTION_UP -> {
                    if (trackingSwipe) {
                        trackingSwipe = false
                        val dx = ev.rawX - swipeStartX
                        val dy = ev.rawY - swipeStartY
                        val thresholdPx = 48 * resources.displayMetrics.density
                        val pullDownThresholdPx = 110 * resources.displayMetrics.density
                        if (dy > pullDownThresholdPx && dy > abs(dx) * 1.5f) {
                            val cancel = MotionEvent.obtain(ev).apply { action = MotionEvent.ACTION_CANCEL }
                            super.dispatchTouchEvent(cancel)
                            cancel.recycle()
                            openHiddenLocker()
                            return true
                        }
                        if (abs(dx) > thresholdPx && abs(dx) > abs(dy) * 1.35f) {
                            val cancel = MotionEvent.obtain(ev).apply { action = MotionEvent.ACTION_CANCEL }
                            super.dispatchTouchEvent(cancel)
                            cancel.recycle()
                            cycleActiveSession(if (dx < 0) 1 else -1)
                            return true
                        }
                    }
                }
                MotionEvent.ACTION_CANCEL -> trackingSwipe = false
            }
        }
        return super.dispatchTouchEvent(ev)
    }

    private fun openHiddenLocker() {
        startActivity(android.content.Intent(this, VaultActivity::class.java))
    }

    // --- Keyboard & Gamepad Support ---

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (!::primaryPane.isInitialized) return super.dispatchKeyEvent(event)
        val focused = currentFocus
        val allowCalcKeys = focused !is EditText || focused.id == R.id.tvExpression
        if (event.action == KeyEvent.ACTION_DOWN && allowCalcKeys) {
            val keyCode = event.keyCode
            if (handleGamepadButton(keyCode)) return true
            if (handleHardwareKeyboard(event)) return true
        }
        return super.dispatchKeyEvent(event)
    }

    private fun handleGamepadButton(keyCode: Int): Boolean {
        return when (keyCode) {
            KeyEvent.KEYCODE_BUTTON_A -> {
                val focused = currentFocus
                if (focused != null && focused.isClickable) {
                    focused.performClick()
                } else {
                    activePane().evaluateAndCommit()
                }
                true
            }
            KeyEvent.KEYCODE_BUTTON_B -> {
                activePane().backspace()
                true
            }
            KeyEvent.KEYCODE_BUTTON_X -> {
                activePane().evaluateAndCommit()
                true
            }
            KeyEvent.KEYCODE_BUTTON_Y -> {
                activePane().clearInput()
                true
            }
            KeyEvent.KEYCODE_BUTTON_L1 -> {
                if (isDualEnabled()) setActivePane(secondary = false) else cycleActiveSession(-1)
                true
            }
            KeyEvent.KEYCODE_BUTTON_R1 -> {
                if (isDualEnabled()) setActivePane(secondary = true) else cycleActiveSession(1)
                true
            }
            else -> false
        }
    }

    private fun handleHardwareKeyboard(event: KeyEvent): Boolean {
        val ctrl = event.isCtrlPressed
        val alt = event.isAltPressed
        val keyCode = event.keyCode

        if (ctrl && (keyCode == KeyEvent.KEYCODE_N || keyCode == KeyEvent.KEYCODE_T)) {
            addNewSession()
            return true
        }
        if (ctrl && keyCode == KeyEvent.KEYCODE_S) {
            toggleStoreMode()
            return true
        }
        if (ctrl && keyCode == KeyEvent.KEYCODE_L) {
            activePane().clearRows()
            return true
        }
        if ((alt || ctrl) && keyCode == KeyEvent.KEYCODE_DPAD_LEFT) {
            if (isDualEnabled()) setActivePane(secondary = false) else cycleActiveSession(-1)
            return true
        }
        if ((alt || ctrl) && keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) {
            if (isDualEnabled()) setActivePane(secondary = true) else cycleActiveSession(1)
            return true
        }

        when (keyCode) {
            KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> {
                if (currentFocus?.id == R.id.btnEquals || currentFocus == null || currentFocus !is MaterialButton) {
                    activePane().evaluateAndCommit()
                    return true
                }
                return false
            }
            KeyEvent.KEYCODE_NUMPAD_EQUALS, KeyEvent.KEYCODE_EQUALS -> {
                if (!event.isShiftPressed || keyCode == KeyEvent.KEYCODE_NUMPAD_EQUALS) {
                    activePane().evaluateAndCommit()
                    return true
                }
            }
            KeyEvent.KEYCODE_DEL -> {
                activePane().backspace()
                return true
            }
            KeyEvent.KEYCODE_FORWARD_DEL, KeyEvent.KEYCODE_ESCAPE -> {
                activePane().clearInput()
                return true
            }
        }

        val ch = event.unicodeChar
        if (ch != 0) {
            val c = ch.toChar()
            when {
                c in '0'..'9' || c == '.' || c == '+' || c == '-' || c == '*' || c == '/' || c == '(' || c == ')' || c == '%' || c == '^' -> {
                    activePane().appendToken(c.toString())
                    return true
                }
                c == '=' -> {
                    activePane().evaluateAndCommit()
                    return true
                }
                c.isLetter() -> {
                    val matchedVar = state.variables.keys.firstOrNull { it.equals(c.toString(), ignoreCase = true) }
                    activePane().appendToken(matchedVar ?: c.toString())
                    return true
                }
            }
        }
        return false
    }

    override fun dispatchGenericMotionEvent(ev: MotionEvent): Boolean {
        if (!::primaryPane.isInitialized) return super.dispatchGenericMotionEvent(ev)
        val isJoystick = (ev.source and InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK ||
            (ev.source and InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD

        if (isJoystick && ev.action == MotionEvent.ACTION_MOVE) {
            val now = SystemClock.uptimeMillis()
            if (now - lastJoystickMoveMs >= 180L) {
                val x = ev.getAxisValue(MotionEvent.AXIS_X)
                val y = ev.getAxisValue(MotionEvent.AXIS_Y)
                val hatX = ev.getAxisValue(MotionEvent.AXIS_HAT_X)
                val hatY = ev.getAxisValue(MotionEvent.AXIS_HAT_Y)

                val dx = if (abs(hatX) > 0.5f) hatX else x
                val dy = if (abs(hatY) > 0.5f) hatY else y

                val dpadKey = when {
                    abs(dx) >= abs(dy) && dx > 0.55f -> KeyEvent.KEYCODE_DPAD_RIGHT
                    abs(dx) >= abs(dy) && dx < -0.55f -> KeyEvent.KEYCODE_DPAD_LEFT
                    abs(dy) > abs(dx) && dy > 0.55f -> KeyEvent.KEYCODE_DPAD_DOWN
                    abs(dy) > abs(dx) && dy < -0.55f -> KeyEvent.KEYCODE_DPAD_UP
                    else -> 0
                }

                if (dpadKey != 0) {
                    lastJoystickMoveMs = now
                    dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, dpadKey))
                    dispatchKeyEvent(KeyEvent(KeyEvent.ACTION_UP, dpadKey))
                    return true
                }
            }
        }
        return super.dispatchGenericMotionEvent(ev)
    }

    // --- Google AdMob Adaptive Banner ---

    private fun setupBannerAd() {
        try {
            if (!adsInitialized) {
                adsInitialized = true
                MobileAds.initialize(applicationContext) {}
            }
            val banner = AdView(this).apply {
                adUnitId = getString(R.string.admob_banner_unit_id)
                setAdSize(
                    if (resources.configuration.screenWidthDp >= 600) {
                        AdSize.LEADERBOARD
                    } else {
                        AdSize.BANNER
                    }
                )
            }
            adView = banner
            binding.adContainer.removeAllViews()
            binding.adContainer.addView(
                banner,
                android.widget.FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    Gravity.CENTER
                )
            )
            banner.loadAd(AdRequest.Builder().build())
        } catch (_: Throwable) {
            // Keep calculator usable even if Play Services / Ads fails to initialize
        }
    }

    companion object {
        @Volatile
        private var adsInitialized = false
        @Volatile
        private var mobileAdsStarted = false
    }
}
