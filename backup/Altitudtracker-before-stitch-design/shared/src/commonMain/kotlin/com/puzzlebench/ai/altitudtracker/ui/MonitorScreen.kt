package com.puzzlebench.ai.altitudtracker.ui

import altitudtracker.shared.generated.resources.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.puzzlebench.ai.altitudtracker.data.AlertLevel
import com.puzzlebench.ai.altitudtracker.data.LinkError
import com.puzzlebench.ai.altitudtracker.data.SeaLevelAdvice
import com.puzzlebench.ai.altitudtracker.data.SensorReading
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MonitorScreen(
    state: MonitorState,
    debugEnabled: Boolean,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    onSimulate: (case: Int) -> Unit,
    onVersionTap: () -> Unit,
) {
    val reading = state.reading
    val snackbar = remember { SnackbarHostState() }
    DebugMessage(debugEnabled, snackbar)
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(Res.string.app_title)) },
                actions = {
                    if (reading != null) {
                        TextButton(onClick = onDisconnect) { Text(stringResource(Res.string.disconnect)) }
                    }
                },
            )
        },
        // The notice is always visible next to the alerts, never scrolled away.
        bottomBar = {
            if (reading != null) {
                Disclaimer()
            } else {
                VersionLabel(onVersionTap, Modifier.fillMaxWidth().navigationBarsPadding())
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        if (reading == null) {
            ConnectContent(state, onConnect, onDisconnect, Modifier.padding(padding))
        } else {
            ReadingContent(reading, state, debugEnabled, onSimulate, onVersionTap, padding)
        }
    }
}

@Composable
private fun ConnectContent(
    state: MonitorState,
    onConnect: () -> Unit,
    onDisconnect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically),
    ) {
        Text("🏔️", style = MaterialTheme.typography.displayLarge, modifier = Modifier.clearAndSetSemantics {})
        val status = when (state.status) {
            ConnectionStatus.DISCONNECTED -> null
            ConnectionStatus.SEARCHING -> Res.string.status_searching
            ConnectionStatus.CONNECTING -> Res.string.status_connecting
            ConnectionStatus.CONNECTED -> Res.string.status_waiting
            ConnectionStatus.RECONNECTING -> Res.string.status_reconnecting
        }
        if (status == null) {
            CenteredText(stringResource(Res.string.intro))
            state.error?.let { CenteredText(stringResource(errorText(it)), MaterialTheme.colorScheme.error) }
            Button(onClick = onConnect) { Text(stringResource(Res.string.connect)) }
        } else {
            CircularProgressIndicator()
            CenteredText(stringResource(status))
            OutlinedButton(onClick = onDisconnect) { Text(stringResource(Res.string.cancel)) }
        }
    }
}

@Composable
private fun CenteredText(text: String, color: Color = Color.Unspecified) {
    Text(
        text,
        color = color,
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.bodyLarge,
        modifier = Modifier.widthIn(max = 420.dp),
    )
}

private fun errorText(error: LinkError): StringResource = when (error) {
    LinkError.PERMISSION_DENIED -> Res.string.error_permission
    LinkError.BLUETOOTH_OFF -> Res.string.error_bluetooth_off
    LinkError.LOCATION_OFF -> Res.string.error_location_off
    LinkError.NOT_FOUND -> Res.string.error_not_found
    LinkError.INCOMPATIBLE -> Res.string.error_incompatible
    LinkError.FAILED -> Res.string.error_failed
}

@Composable
private fun ReadingContent(
    reading: SensorReading,
    state: MonitorState,
    debugEnabled: Boolean,
    onSimulate: (case: Int) -> Unit,
    onVersionTap: () -> Unit,
    padding: PaddingValues,
) {
    val connected = state.status == ConnectionStatus.CONNECTED
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(padding),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 600.dp).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (connected) {
                Text(
                    "● " + stringResource(Res.string.status_connected),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            } else {
                Notice(
                    stringResource(Res.string.status_reconnecting) + "\n" + stringResource(Res.string.old_data),
                    MaterialTheme.colorScheme.errorContainer,
                    MaterialTheme.colorScheme.onErrorContainer,
                )
            }
            reading.simulatedCase?.let { SimulationControls(it, connected, onSimulate) }
            if (state.simulationFailed) {
                Notice(
                    stringResource(Res.string.simulation_failed),
                    MaterialTheme.colorScheme.errorContainer,
                    MaterialTheme.colorScheme.onErrorContainer,
                )
            }
            Measurements(reading)
            LevelBanner(reading.level)
            if (reading.suggestRestNight) {
                TextCard(stringResource(Res.string.rest_night_title)) { Text(stringResource(Res.string.rest_night)) }
            }
            DayDetails(reading)
            if (reading.advice != SeaLevelAdvice.NONE) TripAdvice(reading.advice)
            // Above the button, so that extra fast taps on the version do not press it.
            VersionLabel(onVersionTap, Modifier.fillMaxWidth())
            if (debugEnabled && reading.simulatedCase == null) {
                OutlinedButton(
                    onClick = { onSimulate(1) },
                    enabled = connected,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) { Text(stringResource(Res.string.simulate)) }
            }
        }
    }
}

/** Tells that the debug mode changed. */
@Composable
private fun DebugMessage(debugEnabled: Boolean, snackbar: SnackbarHostState) {
    var announced by remember { mutableStateOf(debugEnabled) }
    val message = stringResource(if (debugEnabled) Res.string.debug_on else Res.string.debug_off)
    LaunchedEffect(debugEnabled) {
        if (announced == debugEnabled) return@LaunchedEffect
        announced = debugEnabled
        snackbar.showSnackbar(message)
    }
}

/** Hidden switch of the debug mode, so it gives no sign that it can be pressed. */
@Composable
private fun VersionLabel(onTap: () -> Unit, modifier: Modifier = Modifier) {
    Text(
        stringResource(Res.string.version, appVersion()),
        modifier.clickable(interactionSource = null, indication = null, onClick = onTap).padding(16.dp),
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun SimulationControls(case: Int, enabled: Boolean, onSimulate: (case: Int) -> Unit) {
    Surface(
        color = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        shape = MaterialTheme.shapes.large,
    ) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(Res.string.simulated, case), style = MaterialTheme.typography.titleSmall)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { onSimulate(case - 1) }, Modifier.weight(1f), enabled = enabled && case > 1) {
                    Text(stringResource(Res.string.simulate_previous))
                }
                Button(onClick = { onSimulate(case + 1) }, Modifier.weight(1f), enabled = enabled) {
                    Text(stringResource(Res.string.simulate_next))
                }
            }
            OutlinedButton(onClick = { onSimulate(0) }, Modifier.fillMaxWidth(), enabled = enabled) {
                Text(stringResource(Res.string.simulate_end))
            }
        }
    }
}

@Composable
private fun Notice(text: String, container: Color, content: Color) {
    Surface(color = container, contentColor = content, shape = MaterialTheme.shapes.medium) {
        Text(text, Modifier.fillMaxWidth().padding(12.dp), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun Measurements(reading: SensorReading) {
    val unknown = stringResource(Res.string.value_unknown)
    TextCard {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Measurement(
                stringResource(Res.string.altitude),
                reading.altitude?.let { stringResource(Res.string.value_metres, it) } ?: unknown,
                Modifier.weight(1f),
            )
            Measurement(
                stringResource(Res.string.temperature),
                reading.temperatureCelsius?.let { stringResource(Res.string.value_celsius, it.oneDecimal()) } ?: unknown,
                Modifier.weight(1f),
            )
        }
        DetailRow(
            stringResource(Res.string.pressure),
            reading.pressureHpa?.let { stringResource(Res.string.value_hpa, it.oneDecimal()) } ?: unknown,
        )
    }
}

@Composable
private fun Measurement(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier.semantics(mergeDescendants = true) {}) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
private fun LevelBanner(level: AlertLevel?) {
    val colors = levelColors(level)
    val (icon, title, message) = when (level) {
        AlertLevel.OK -> Triple("🙂", Res.string.level_1_title, Res.string.level_1_message)
        AlertLevel.INFO -> Triple("😐", Res.string.level_2_title, Res.string.level_2_message)
        AlertLevel.CAUTION -> Triple("🙁", Res.string.level_3_title, Res.string.level_3_message)
        AlertLevel.HIGH_RISK -> Triple("⚠️", Res.string.level_4_title, Res.string.level_4_message)
        AlertLevel.CRITICAL -> Triple("💀", Res.string.level_5_title, Res.string.level_5_message)
        null -> Triple("❔", Res.string.level_unknown_title, Res.string.level_unknown_message)
    }
    Surface(color = colors.container, contentColor = colors.content, shape = MaterialTheme.shapes.large) {
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(icon, style = MaterialTheme.typography.displaySmall, modifier = Modifier.clearAndSetSemantics {})
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                val name = stringResource(title)
                Text(
                    if (level == null) name else stringResource(Res.string.level_label, level.code, name),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
                Text(stringResource(message), style = MaterialTheme.typography.bodyLarge)
            }
        }
    }
}

@Composable
private fun DayDetails(reading: SensorReading) {
    @Composable
    fun metres(value: Int) = stringResource(Res.string.value_metres, value)

    TextCard(stringResource(Res.string.details_title)) {
        DetailRow(
            stringResource(Res.string.slept_at),
            reading.originAltitude?.let { metres(it) } ?: stringResource(Res.string.slept_unknown),
        )
        if (reading.altitude != null) {
            DetailRow(stringResource(Res.string.max_today), metres(reading.maxAltitude))
            DetailRow(stringResource(Res.string.sleep_here), metres(reading.sleepAltitude))
            reading.originAltitude?.let { origin ->
                val change = reading.sleepAltitude - origin
                DetailRow(stringResource(Res.string.sleep_gain), (if (change > 0) "+" else "") + metres(change))
            }
        }
        DetailRow(stringResource(Res.string.nights), reading.nightsAbove2500.toString())
        DetailRow(stringResource(Res.string.accumulated), metres(reading.accumulatedAscent))
        if (reading.nightOverdue) Text(stringResource(Res.string.night_overdue), color = MaterialTheme.colorScheme.error)
    }
}

@Composable
private fun TripAdvice(advice: SeaLevelAdvice) {
    val high = advice == SeaLevelAdvice.MODERATE_HIGH
    TextCard(stringResource(Res.string.advice_title)) {
        AdviceItem(Res.string.advice_urgent_title, Res.string.advice_urgent, MaterialTheme.colorScheme.error)
        AdviceItem(
            Res.string.advice_expect_title,
            if (high) Res.string.advice_expect_high else Res.string.advice_expect_moderate,
        )
        AdviceItem(
            Res.string.advice_stages_title,
            if (high) Res.string.advice_stages_high else Res.string.advice_stages_moderate,
        )
        AdviceItem(Res.string.advice_first_title, Res.string.advice_first)
        AdviceItem(Res.string.advice_food_title, Res.string.advice_food)
        AdviceItem(Res.string.advice_clothes_title, Res.string.advice_clothes)
        AdviceItem(Res.string.advice_doctor_title, Res.string.advice_doctor)
    }
}

@Composable
private fun AdviceItem(title: StringResource, text: StringResource, titleColor: Color = Color.Unspecified) {
    Column {
        Text(stringResource(title), style = MaterialTheme.typography.titleSmall, color = titleColor)
        Text(stringResource(text), style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun TextCard(title: String? = null, content: @Composable () -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = MaterialTheme.shapes.large) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (title != null) Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            content()
        }
    }
}

@Composable
private fun DetailRow(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(label, Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun Disclaimer() {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh) {
        Column {
            HorizontalDivider()
            Text(
                stringResource(Res.string.disclaimer),
                Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

internal fun Float.oneDecimal(): String {
    val tenths = (this * 10).roundToInt()
    return (if (tenths < 0) "-" else "") + "${abs(tenths) / 10}.${abs(tenths) % 10}"
}
