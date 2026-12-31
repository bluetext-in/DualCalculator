package `in`.bluetext.dualcalculator

import android.text.InputType
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AlertDialog
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.checkbox.MaterialCheckBox

internal fun VaultActivity.showSetupPasswordDialog() {
    val pad = (16 * resources.displayMetrics.density).toInt()
    val container = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(pad, pad / 2, pad, 0)
    }
    val etPwd = EditText(this).apply {
        hint = "Custom password (numbers or text)"
        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
    }
    val etCode = EditText(this).apply {
        hint = "Secret calculator code (default: 1234)"
        setText(storage.secretCode)
        inputType = InputType.TYPE_CLASS_TEXT
    }
    container.addView(etPwd)
    container.addView(etCode)

    AlertDialog.Builder(this)
        .setTitle("Set Up Private Locker")
        .setMessage("Create a password to lock your files, notes, passwords, contacts & messages.")
        .setView(container)
        .setCancelable(false)
        .setPositiveButton("Save & Open") { _, _ ->
            val pwd = etPwd.text.toString()
            if (pwd.length < 4) {
                Toast.makeText(this, "Password must be at least 4 characters", Toast.LENGTH_SHORT).show()
                showSetupPasswordDialog()
                return@setPositiveButton
            }
            storage.setPassword(pwd)
            val code = etCode.text.toString().trim()
            if (code.isNotEmpty()) storage.secretCode = code
            onUnlocked(isDecoy = false)
        }
        .setNegativeButton("Cancel") { _, _ -> finish() }
        .show()
}

internal fun VaultActivity.authenticate() {
    val authenticators = BiometricManager.Authenticators.BIOMETRIC_WEAK or
        BiometricManager.Authenticators.DEVICE_CREDENTIAL
    val canBio = storage.useBiometric && BiometricManager.from(this)
        .canAuthenticate(authenticators) == BiometricManager.BIOMETRIC_SUCCESS

    if (canBio) {
        val executor = ContextCompat.getMainExecutor(this)
        val prompt = BiometricPrompt(this, executor, object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                onUnlocked(isDecoy = false)
            }

            override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                showPasswordPrompt()
            }

            override fun onAuthenticationFailed() = Unit
        })
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock Private Locker")
            .setSubtitle("Use fingerprint, face, device lock, or cancel for password")
            .setAllowedAuthenticators(authenticators)
            .build()
        prompt.authenticate(info)
    } else {
        showPasswordPrompt()
    }
}

internal fun VaultActivity.showPasswordPrompt() {
    val pad = (16 * resources.displayMetrics.density).toInt()
    val et = EditText(this).apply {
        hint = "Enter locker password"
        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
    }
    val box = LinearLayout(this).apply {
        setPadding(pad, pad / 2, pad, 0)
        addView(et, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT))
    }
    AlertDialog.Builder(this)
        .setTitle("Unlock Private Locker")
        .setView(box)
        .setCancelable(false)
        .setPositiveButton("Unlock") { _, _ ->
            val entered = et.text.toString()
            when {
                storage.verifyPassword(entered) -> onUnlocked(isDecoy = false)
                storage.verifyDecoyPassword(entered) -> onUnlocked(isDecoy = true)
                else -> {
                    Toast.makeText(this, "Wrong password", Toast.LENGTH_SHORT).show()
                    showPasswordPrompt()
                }
            }
        }
        .setNegativeButton("Cancel") { _, _ -> finish() }
        .show()
}

internal fun VaultActivity.showSecuritySettings() {
    val pad = (16 * resources.displayMetrics.density).toInt()
    val container = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(pad, pad / 2, pad, 0)
    }
    val etCode = EditText(this).apply {
        hint = "Secret calculator code (e.g. 1234 or 99*99)"
        setText(storage.secretCode)
    }
    val etNewPwd = EditText(this).apply {
        hint = "New password (leave blank to keep)"
        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
    }
    val etDecoyPwd = EditText(this).apply {
        hint = if (storage.hasDecoyPassword()) "Decoy password set (type to replace)" else "Optional decoy password (opens empty vault)"
        inputType = InputType.TYPE_CLASS_TEXT or InputType.TYPE_TEXT_VARIATION_PASSWORD
    }
    val cbBio = MaterialCheckBox(this).apply {
        text = "Use biometric / device lock"
        isChecked = storage.useBiometric
    }
    val lockOptions = arrayOf("Immediate (0s)", "30 seconds", "2 minutes", "5 minutes")
    val lockValues = intArrayOf(0, 30, 120, 300)
    var selectedLockIdx = lockValues.indexOfFirst { it == storage.autoLockSeconds }.coerceAtLeast(0)
    val btnAutoLock = MaterialButton(this, null, com.google.android.material.R.attr.materialButtonOutlinedStyle).apply {
        text = "Auto-lock: ${lockOptions[selectedLockIdx]}"
        isAllCaps = false
        setOnClickListener {
            selectedLockIdx = (selectedLockIdx + 1) % lockValues.size
            text = "Auto-lock: ${lockOptions[selectedLockIdx]}"
        }
    }
    container.addView(TextView(this).apply { text = "Secret Calculation Code"; textSize = 12f })
    container.addView(etCode)
    container.addView(TextView(this).apply { text = "Change Password"; textSize = 12f })
    container.addView(etNewPwd)
    container.addView(TextView(this).apply { text = "Decoy Password (Panic Lock)"; textSize = 12f })
    container.addView(etDecoyPwd)
    container.addView(cbBio)
    container.addView(btnAutoLock)

    AlertDialog.Builder(this)
        .setTitle("Locker Security")
        .setView(container)
        .setPositiveButton("Save") { _, _ ->
            val code = etCode.text.toString().trim()
            if (code.isNotEmpty()) storage.secretCode = code
            val np = etNewPwd.text.toString()
            if (np.isNotEmpty()) {
                if (np.length >= 4) storage.setPassword(np)
                else Toast.makeText(this, "Password too short (min 4)", Toast.LENGTH_SHORT).show()
            }
            val dpwd = etDecoyPwd.text.toString()
            if (dpwd.isNotEmpty()) {
                if (dpwd.length >= 4) storage.setDecoyPassword(dpwd)
                else Toast.makeText(this, "Decoy password too short (min 4)", Toast.LENGTH_SHORT).show()
            }
            storage.useBiometric = cbBio.isChecked
            storage.autoLockSeconds = lockValues[selectedLockIdx]
            Toast.makeText(this, "Security updated", Toast.LENGTH_SHORT).show()
        }
        .setNeutralButton(if (storage.hasDecoyPassword()) "Clear Decoy" else "Close") { _, _ ->
            if (storage.hasDecoyPassword()) {
                storage.clearDecoyPassword()
                Toast.makeText(this, "Decoy password cleared", Toast.LENGTH_SHORT).show()
            }
        }
        .setNegativeButton("Cancel", null)
        .show()
}
