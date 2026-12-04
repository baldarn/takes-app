package app.takes

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

internal enum class PromptMode { Scroll, Duration }

internal enum class PromptBackground(val alpha: Float, val titleRes: Int) {
    Light(0.22f, R.string.teleprompter_bg_light),
    Medium(0.48f, R.string.teleprompter_bg_medium),
    Dark(0.80f, R.string.teleprompter_bg_dark),
    Outline(0f, R.string.teleprompter_bg_outline),
}

internal data class TeleprompterState(
    val enabled: Boolean = false,
    val script: String = "",
    val mode: PromptMode = PromptMode.Scroll,
    val seconds: Int = 60,
    val background: PromptBackground = PromptBackground.Light,
    val textSize: Float = 22f,
    val panelHeightDp: Float = 186f,
)

private object TeleprompterPrefs {
    private const val PREFS = "takes_teleprompter"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_SCRIPT = "script"
    private const val KEY_MODE = "mode"
    private const val KEY_SECONDS = "seconds"
    private const val KEY_BACKGROUND = "background"
    private const val KEY_TEXT_SIZE = "textSize"
    private const val KEY_PANEL_HEIGHT = "panelHeightDp"

    fun load(context: Context): TeleprompterState {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val mode = prefs.getString(KEY_MODE, null)?.let { runCatching { PromptMode.valueOf(it) }.getOrNull() } ?: PromptMode.Scroll
        val background = prefs.getString(KEY_BACKGROUND, null)?.let { runCatching { PromptBackground.valueOf(it) }.getOrNull() } ?: PromptBackground.Light
        return TeleprompterState(
            enabled = prefs.getBoolean(KEY_ENABLED, false),
            script = prefs.getString(KEY_SCRIPT, "") ?: "",
            mode = mode,
            seconds = prefs.getInt(KEY_SECONDS, 60).coerceAtLeast(1),
            background = background,
            textSize = prefs.getFloat(KEY_TEXT_SIZE, 22f).coerceIn(16f, 48f),
            panelHeightDp = prefs.getFloat(KEY_PANEL_HEIGHT, 186f).coerceIn(116f, 800f),
        )
    }

    fun save(context: Context, state: TeleprompterState) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putBoolean(KEY_ENABLED, state.enabled)
            .putString(KEY_SCRIPT, state.script)
            .putString(KEY_MODE, state.mode.name)
            .putInt(KEY_SECONDS, state.seconds.coerceAtLeast(1))
            .putString(KEY_BACKGROUND, state.background.name)
            .putFloat(KEY_TEXT_SIZE, state.textSize.coerceIn(16f, 48f))
            .putFloat(KEY_PANEL_HEIGHT, state.panelHeightDp.coerceIn(116f, 800f))
            .apply()
    }

    fun observe(context: Context, onChange: (TeleprompterState) -> Unit): () -> Unit {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> onChange(load(context)) }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        return { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
}

@Composable
internal fun rememberTeleprompterState(): TeleprompterState {
    val context = LocalContext.current
    var state by remember { mutableStateOf(TeleprompterPrefs.load(context)) }
    DisposableEffect(context) {
        val stop = TeleprompterPrefs.observe(context) { state = it }
        onDispose { stop() }
    }
    return state
}

@Composable
internal fun TeleprompterSettingsScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var state by remember { mutableStateOf(TeleprompterPrefs.load(context)) }
    fun update(transform: (TeleprompterState) -> TeleprompterState) {
        state = transform(state)
        TeleprompterPrefs.save(context, state)
    }

    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFF2C2C2E)).padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.teleprompter_enable), color = Color.White, modifier = Modifier.weight(1f))
            Switch(checked = state.enabled, onCheckedChange = { enabled -> update { it.copy(enabled = enabled) } })
        }
        Text(
            stringResource(R.string.teleprompter_enable_note),
            color = Color(0xFF98989F),
            fontSize = 12.sp,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
        )

        Spacer(Modifier.height(12.dp))
        Text(stringResource(R.string.teleprompter_scrolling), color = Color(0xFF98989F), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFF2C2C2E)).padding(14.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = state.mode == PromptMode.Scroll,
                    onClick = { update { it.copy(mode = PromptMode.Scroll) } },
                    label = { Text(stringResource(R.string.teleprompter_mode_scroll)) },
                )
                FilterChip(
                    selected = state.mode == PromptMode.Duration,
                    onClick = { update { it.copy(mode = PromptMode.Duration) } },
                    label = { Text(stringResource(R.string.teleprompter_mode_duration)) },
                )
            }
            if (state.mode == PromptMode.Duration) {
                val mins = state.seconds / 60
                val secs = state.seconds % 60
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(stringResource(R.string.teleprompter_reading_time), color = Color.White)
                    Text("%d:%02d".format(mins, secs), color = Color(0xFF98989F), fontWeight = FontWeight.Medium)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { update { it.copy(seconds = (mins - 1).coerceAtLeast(0) * 60 + secs.coerceAtLeast(if (mins - 1 <= 0) 1 else 0)) } }, enabled = mins > 0) {
                            Icon(Icons.Filled.Remove, null, tint = Color.White)
                        }
                        Text(stringResource(R.string.teleprompter_minutes, mins), color = Color.White, fontSize = 14.sp)
                        IconButton(onClick = { update { it.copy(seconds = (mins + 1).coerceAtMost(99) * 60 + secs) } }, enabled = mins < 99) {
                            Icon(Icons.Filled.Add, null, tint = Color.White)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { update { it.copy(seconds = (it.seconds - 5).coerceAtLeast(1)) } }, enabled = state.seconds > 1) {
                            Icon(Icons.Filled.Remove, null, tint = Color.White)
                        }
                        Text(stringResource(R.string.teleprompter_seconds, secs), color = Color.White, fontSize = 14.sp)
                        IconButton(onClick = { update { it.copy(seconds = (it.seconds + 5).coerceAtMost(99 * 60 + 59)) } }) {
                            Icon(Icons.Filled.Add, null, tint = Color.White)
                        }
                    }
                }
            }
            Text(
                stringResource(if (state.mode == PromptMode.Scroll) R.string.teleprompter_scroll_note else R.string.teleprompter_duration_note),
                color = Color(0xFF98989F),
                fontSize = 12.sp,
                modifier = Modifier.padding(top = 6.dp),
            )
        }

        Spacer(Modifier.height(12.dp))
        Text(stringResource(R.string.teleprompter_script), color = Color(0xFF98989F), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
        OutlinedTextField(
            value = state.script,
            onValueChange = { script -> update { it.copy(script = script) } },
            placeholder = { Text(stringResource(R.string.teleprompter_script_placeholder), color = Color(0xFF707078)) },
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedContainerColor = Color(0xFF2C2C2E),
                unfocusedContainerColor = Color(0xFF2C2C2E),
                focusedBorderColor = SettingsCyan,
                unfocusedBorderColor = Color.Transparent,
            ),
            shape = RoundedCornerShape(14.dp),
            minLines = 5,
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(12.dp))
        Text(stringResource(R.string.teleprompter_appearance), color = Color(0xFF98989F), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color(0xFF2C2C2E)).padding(14.dp)) {
            var bgMenu by remember { mutableStateOf(false) }
            Row(
                Modifier.fillMaxWidth().clickable(role = Role.DropdownList) { bgMenu = true }.heightIn(min = 44.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.teleprompter_background), color = Color.White, modifier = Modifier.weight(1f))
                Box {
                    Text(stringResource(state.background.titleRes), color = Color(0xFF98989F))
                    DropdownMenu(bgMenu, { bgMenu = false }) {
                        PromptBackground.entries.forEach { bg ->
                            DropdownMenuItem(
                                text = { Text(stringResource(bg.titleRes)) },
                                onClick = { update { it.copy(background = bg) }; bgMenu = false },
                                trailingIcon = { if (bg == state.background) Icon(Icons.Filled.Check, null) },
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.teleprompter_text_size), color = Color.White, modifier = Modifier.weight(1f))
                Text("${state.textSize.roundToInt()} pt", color = Color(0xFF98989F))
            }
            Slider(
                value = state.textSize,
                onValueChange = { size -> update { it.copy(textSize = (size / 2f).roundToInt() * 2f) } },
                valueRange = 16f..48f,
                steps = 15,
            )
            Spacer(Modifier.height(8.dp))
            val sample = state.script.trim().lineSequence().firstOrNull { it.isNotBlank() }?.take(120)
                ?: stringResource(R.string.teleprompter_sample)
            Box(
                Modifier.fillMaxWidth().height(80.dp).clip(RoundedCornerShape(10.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF424242), Color(0xFFEAEAEA))))
                    .padding(8.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Box(
                    Modifier.fillMaxSize().clip(RoundedCornerShape(8.dp)).background(Color.Black.copy(alpha = state.background.alpha)).padding(horizontal = 12.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    PromptText(text = sample, background = state.background, points = state.textSize, maxLines = 2)
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun PromptText(text: String, background: PromptBackground, points: Float, maxLines: Int = Int.MAX_VALUE) {
    val base = TextStyle(fontSize = points.sp, fontWeight = FontWeight.SemiBold)
    if (background == PromptBackground.Outline) {
        Box {
            Text(
                text = text,
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis,
                style = base.copy(
                    color = Color.Black,
                    drawStyle = Stroke(width = 6f, join = StrokeJoin.Round),
                ),
            )
            Text(
                text = text,
                maxLines = maxLines,
                overflow = TextOverflow.Ellipsis,
                style = base.copy(color = Color.White),
            )
        }
    } else {
        Text(
            text = text,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
            style = base.copy(
                color = Color.White,
                shadow = Shadow(color = Color.Black.copy(alpha = 0.85f), offset = Offset(0f, 1f), blurRadius = 3f),
            ),
        )
    }
}

@Composable
internal fun CameraTeleprompter(
    recording: Boolean,
    rewindKey: Int,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val state = rememberTeleprompterState()
    if (!state.enabled || state.script.isBlank()) return

    val density = LocalDensity.current
    val scroll = rememberScrollState()
    val dragged by scroll.interactionSource.collectIsDraggedAsState()
    var viewportHeightPx by remember { mutableIntStateOf(0) }
    var dragDeltaDp by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(rewindKey, state.script) {
        scroll.scrollTo(0)
    }

    LaunchedEffect(recording, state.mode, state.seconds, state.script, dragged, scroll.maxValue) {
        if (!recording || state.mode != PromptMode.Duration || dragged || scroll.maxValue <= 0) return@LaunchedEffect
        var lastNanos = 0L
        var fractional = scroll.value.toDouble()
        val ratePxPerSec = scroll.maxValue.toDouble() / state.seconds.coerceAtLeast(1)
        while (recording && scroll.value < scroll.maxValue) {
            withFrameNanos { now ->
                if (lastNanos != 0L) {
                    val dt = (now - lastNanos) / 1_000_000_000.0
                    fractional = minOf(scroll.maxValue.toDouble(), fractional + dt * ratePxPerSec)
                    val target = fractional.roundToInt()
                    if (target != scroll.value) {
                        scroll.dispatchRawDelta((target - scroll.value).toFloat())
                    }
                }
                lastNanos = now
            }
        }
    }

    BoxWithConstraints(modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        val maxDp = maxHeight.value.coerceAtLeast(116f)
        val minDp = minOf(116f, maxDp)
        val heightDp = (state.panelHeightDp + dragDeltaDp).coerceIn(minDp, maxDp)
        val gripDp = minOf(36f, heightDp / 2f)

        Column(
            Modifier.widthIn(max = 520.dp).fillMaxWidth().height(heightDp.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                Modifier.weight(1f).fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.Black.copy(alpha = state.background.alpha))
                    .onSizeChanged { viewportHeightPx = it.height },
            ) {
                val pad = with(density) { (viewportHeightPx / 2f).toDp() }.coerceAtMost(18.dp)
                Column(
                    Modifier.fillMaxSize().verticalScroll(scroll).padding(horizontal = 16.dp, vertical = pad),
                ) {
                    PromptText(text = state.script, background = state.background, points = state.textSize)
                    Spacer(Modifier.height(with(density) { (viewportHeightPx * 0.4f).toDp() }))
                }
            }
            val resizeDesc = stringResource(R.string.teleprompter_resize)
            Box(
                Modifier.width(84.dp).height(gripDp.dp)
                    .semantics { contentDescription = resizeDesc; stateDescription = "${heightDp.roundToInt()} dp" }
                    .pointerInput(state.panelHeightDp, minDp, maxDp) {
                        detectVerticalDragGestures(
                            onDragEnd = {
                                val next = (state.panelHeightDp + dragDeltaDp).coerceIn(minDp, maxDp)
                                dragDeltaDp = 0f
                                TeleprompterPrefs.save(context, state.copy(panelHeightDp = next))
                            },
                            onDragCancel = { dragDeltaDp = 0f },
                        ) { _, dragAmount ->
                            dragDeltaDp = (state.panelHeightDp + dragDeltaDp + with(density) { dragAmount.toDp().value }).coerceIn(minDp, maxDp) - state.panelHeightDp
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier.width(40.dp).height(5.dp).clip(CircleShape)
                        .background(Color.White).border(1.dp, Color.Black.copy(alpha = 0.75f), CircleShape),
                )
            }
        }
    }
}
