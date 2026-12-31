package `in`.bluetext.dualcalculator

import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import `in`.bluetext.dualcalculator.calc.Mood
import `in`.bluetext.dualcalculator.calc.ToolFeedback
import `in`.bluetext.dualcalculator.calc.ToolMath
import `in`.bluetext.dualcalculator.calc.ToolTemplate
import `in`.bluetext.dualcalculator.ui.ToolKind
import kotlinx.coroutines.delay

@Composable
internal fun ToolCalculatorScreen(
    tool: ToolKind,
    hapticEnabled: Boolean,
    onBack: () -> Unit,
    onInsertToCalc: (String) -> Unit,
    onSaveHistory: (String, String) -> Boolean
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val colors = MaterialTheme.colorScheme
    val template = remember(tool) { templateFor(tool) }
    val specs = remember(tool) { inputSpecsFor(tool) }
    val currencyKeys = remember { ToolMath.CURRENCY_RATES.keys.toList() }
    val unitNames = remember { ToolMath.UNIT_LIST.map { it.first } }

    var in0 by rememberSaveable(tool.name) { mutableStateOf(specs.getOrNull(0)?.defaultValue.orEmpty()) }
    var in1 by rememberSaveable(tool.name) { mutableStateOf(specs.getOrNull(1)?.defaultValue.orEmpty()) }
    var in2 by rememberSaveable(tool.name) { mutableStateOf(specs.getOrNull(2)?.defaultValue.orEmpty()) }
    var in3 by rememberSaveable(tool.name) { mutableStateOf(specs.getOrNull(3)?.defaultValue.orEmpty()) }
    var spin1 by rememberSaveable(tool.name) { mutableIntStateOf(0) }
    var spin2 by rememberSaveable(tool.name) { mutableIntStateOf(4.coerceAtMost(currencyKeys.lastIndex)) }
    var justSaved by remember { mutableStateOf(false) }

    LaunchedEffect(justSaved) { if (justSaved) { delay(1000L); justSaved = false } }

    val values = listOf(in0, in1, in2, in3)
    val output = remember(tool, in0, in1, in2, in3, spin1, spin2) { computeToolOutput(tool, values, currencyKeys, spin1, spin2) }
    val feedback = remember(tool, output, in0, in1, in2, in3) { ToolFeedback.feedbackFor(tool, output, specs.indices.map { values[it].toDoubleOrNull() ?: 0.0 }) }
    val fbText = stringResource(feedbackMessageRes(feedback.messageKey))
    val accentColor = colorResource(when (template) {
        ToolTemplate.FINANCE -> R.color.tool_accent_finance
        ToolTemplate.CONVERTER -> R.color.tool_accent_converter
        ToolTemplate.HEALTH -> R.color.tool_accent_health
        ToolTemplate.MATH -> R.color.tool_accent_math
    })
    val animatedStroke by animateColorAsState(
        targetValue = when (feedback.mood) {
            Mood.POSITIVE -> colorResource(R.color.mood_positive)
            Mood.WARNING -> colorResource(R.color.mood_warning)
            Mood.ERROR -> colorResource(R.color.mood_error)
            Mood.NEUTRAL -> accentColor
        },
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "heroStroke"
    )
    val invalidMsg = stringResource(R.string.enter_valid_values_first)
    val savedToast = stringResource(R.string.saved_to_master_history)

    val inputsCard: @Composable () -> Unit = {
        ToolInputsCard(tool, specs, values, onValueChange = { idx, next ->
            when (idx) { 0 -> in0 = next; 1 -> in1 = next; 2 -> in2 = next; 3 -> in3 = next }
        }, currencyKeys, unitNames, spin1, spin2, { spin1 = it }, { spin2 = it }, { val t = spin1; spin1 = spin2; spin2 = t })
    }
    val actionsRow: @Composable () -> Unit = {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Button(onClick = {
                if (output.insertValue.isBlank()) { Toast.makeText(context, invalidMsg, Toast.LENGTH_SHORT).show(); return@Button }
                if (hapticEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onInsertToCalc(output.insertValue)
            }, modifier = Modifier.weight(1f), shape = CircleShape) {
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.insert_to_calc), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            FilledTonalButton(onClick = {
                if (output.insertValue.isBlank()) { Toast.makeText(context, invalidMsg, Toast.LENGTH_SHORT).show(); return@FilledTonalButton }
                if (onSaveHistory(output.historyExpr, output.insertValue)) {
                    if (hapticEnabled) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    justSaved = true; Toast.makeText(context, savedToast, Toast.LENGTH_SHORT).show()
                }
            }, modifier = Modifier.weight(1f), shape = CircleShape) {
                Icon(if (justSaved) Icons.Rounded.Check else Icons.Rounded.BookmarkAdd, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(if (justSaved) R.string.saved_short else R.string.save_to_history), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
    val heroCard: @Composable () -> Unit = { ToolHeroCard(output, feedback.emoji, fbText, accentColor, animatedStroke) }
    val breakdownSection: @Composable () -> Unit = {
        ToolBreakdownSection(tool, template, output, in0.toDoubleOrNull() ?: 0.0, currencyKeys.getOrElse(spin1) { "USD" }, accentColor)
    }

    Surface(modifier = Modifier.fillMaxSize(), color = colors.background) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize().safeDrawingPadding(), contentAlignment = Alignment.TopCenter) {
            val isTwoColumn = maxWidth >= 600.dp
            Column(modifier = Modifier.fillMaxSize().widthIn(max = 1040.dp).padding(horizontal = 16.dp)) {
                ToolHeaderRow(tool, template, onBack)
                if (isTwoColumn) {
                    Row(modifier = Modifier.fillMaxSize().padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        Column(Modifier.weight(0.48f).fillMaxHeight().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            inputsCard(); actionsRow(); Spacer(Modifier.height(8.dp))
                        }
                        Column(Modifier.weight(0.52f).fillMaxHeight().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            heroCard(); breakdownSection(); Spacer(Modifier.height(8.dp))
                        }
                    }
                } else {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        heroCard(); inputsCard(); breakdownSection(); actionsRow()
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolHeaderRow(tool: ToolKind, template: ToolTemplate, onBack: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val typography = MaterialTheme.typography
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back") }
        Surface(shape = RoundedCornerShape(16.dp), color = colors.primaryContainer, modifier = Modifier.size(44.dp)) {
            Box(contentAlignment = Alignment.Center) { Text(tool.emoji, fontSize = 22.sp) }
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(tool.title, style = typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold), color = colors.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                stringResource(R.string.tool_subtitle_format, template.name.lowercase().replaceFirstChar { it.uppercase() }, tool.subtitle),
                style = typography.labelSmall, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }
    }
}
