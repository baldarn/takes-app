package app.takes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.takes.core.EditState
import app.takes.core.RangeEditing
import app.takes.core.SpeedSettings
import app.takes.core.TimelineSelection
import app.takes.core.ToolCompare
import app.takes.core.newID
import app.takes.core.toTimeline
import kotlin.math.abs
import kotlin.math.roundToInt

private val Muted = Color(0xFFA0A4AB)
private val RemoveRed = Color(0xFFFF6961)

/**
 * The Speed tool at work, as the original's tool workspace keeps it
 * (YouRec/EditorTools.swift:170-190, 700-704): the rate chosen for the clips
 * [ids] of [base], the rate the preview plays (the slider's once it rests: a
 * new rate moves every later clip, and the players load the edit again), and
 * whether the preview shows Before. [base] is the edit the tool opened on, cut
 * at the ends of a range ([scoped]); [from] is the saved edit then.
 */
internal class Pacing(
    val from: EditState,
    val base: EditState,
    val ids: List<String>,
    val selection: TimelineSelection,
    val scoped: RangeEditing.Scoped?,
    val label: String?,
    initial: Double,
    mixed: Boolean = false,
    /** The id the speed is saved under on every item: the one opened from its chip, else a new one (EditorTools.swift:428, 703). */
    val id: String = newID(),
) {
    var rate by mutableDoubleStateOf(SpeedSettings.stepped(initial))
    var settled by mutableDoubleStateOf(rate)
    var mixedSpeeds by mutableStateOf(mixed)
    /** Before: the clips as recorded (EditorTools.swift:369, 704). */
    var original by mutableStateOf(false)
    /** Whether any targeted video or independent audio item had a speed when the tool opened. */
    val existing = base.clips.any { it.id in ids && it.speed != null } ||
        base.toTimeline().audio.any { it.id in selection.audio && it.followsVideo == null && it.speed != null }

    private var made: Pair<Double, EditState>? = null

    fun selectRate(value: Double, commitPreview: Boolean = false) {
        val next = SpeedSettings.stepped(value)
        mixedSpeeds = false
        rate = next
        if (commitPreview) settled = next
        made = null
    }

    /** What the editor shows: the items at the rate, or Before as recorded. */
    val shown: EditState
        get() {
            if (mixedSpeeds && !original) return base
            val playing = if (original) 1.0 else settled
            made?.let { if (it.first == playing) return it.second }
            val next = if (selection.audio.isNotEmpty() || selection.video.isNotEmpty()) {
                ToolCompare.paced(base, selection, playing)
            } else {
                ToolCompare.paced(base, ids, playing)
            }
            return next.also { made = playing to it }
        }

    /** The edit with the rate applied, or with the speed removed. */
    fun applied(removing: Boolean = false): EditState {
        if (mixedSpeeds && !removing) return base
        val targetRate = if (removing) 1.0 else rate
        val removingOnly = if (removing) id else null
        return if (selection.audio.isNotEmpty() || selection.video.isNotEmpty()) {
            ToolCompare.paced(base, selection, targetRate, id, removingOnly)
        } else {
            ToolCompare.paced(base, ids, targetRate, id)
        }
    }
}

/**
 * The Speed tool, as the original's (EditorTools.swift), in place of the
 * timeline with the editor's preview playing the items at the rate: Cancel and
 * Apply, Before and After, percentage with 1% steppers, a logarithmic slider
 * from 5% to 1000% centered at 100%, and quick choices.
 */
@Composable
internal fun SpeedPanel(work: Pacing, apply: () -> Unit, remove: () -> Unit, cancel: () -> Unit, modifier: Modifier = Modifier) {
    val name = stringResource(R.string.speed_slider)
    val percent = (work.rate * 100).roundToInt()
    val display = if (work.mixedSpeeds) stringResource(R.string.speed_mixed) else "$percent%"
    Column(modifier.fillMaxWidth().background(Color(0xFF1B1D21))) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = cancel) { Text(stringResource(R.string.common_cancel)) }
            Column(Modifier.weight(1f).padding(horizontal = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(R.string.editor_speed), color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1)
                work.label?.let { Text(it, color = Muted, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            }
            TextButton(onClick = apply) { Text(stringResource(R.string.speed_apply), fontWeight = FontWeight.Bold) }
        }
        BeforeAfter(work.original, { work.original = it })
        // Scrolls where the screen is short, as in landscape.
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { work.selectRate((percent - 1) / 100.0, commitPreview = true) },
                    enabled = percent > (SpeedSettings.MINIMUM_RATE * 100).roundToInt(),
                ) {
                    Icon(Icons.Outlined.Remove, stringResource(R.string.speed_decrease), tint = Color.White)
                }
                Text(display, color = Color.White, fontSize = 34.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 16.dp))
                IconButton(
                    onClick = { work.selectRate((percent + 1) / 100.0, commitPreview = true) },
                    enabled = percent < (SpeedSettings.MAXIMUM_RATE * 100).roundToInt(),
                ) {
                    Icon(Icons.Outlined.Add, stringResource(R.string.speed_increase), tint = Color.White)
                }
            }
            Slider(
                value = SpeedSettings.sliderPosition(work.rate).toFloat(),
                onValueChange = { work.selectRate(SpeedSettings.rateFromSlider(it.toDouble())) },
                onValueChangeFinished = { work.settled = work.rate },
                valueRange = 0f..1f,
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = name; stateDescription = display },
            )
            FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
                for (quick in listOf(0.05, 0.5, 1.0, 1.5, 2.0, 10.0)) {
                    FilterChip(
                        !work.mixedSpeeds && abs(work.rate - quick) < 0.001,
                        onClick = { work.selectRate(quick, commitPreview = true) },
                        label = { Text(speedLabel(quick)) },
                    )
                }
            }
            Text(stringResource(R.string.speed_note), color = Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 12.dp))
            if (work.existing) {
                TextButton(onClick = remove, modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)) {
                    Icon(Icons.Outlined.Delete, null, tint = RemoveRed)
                    Text(stringResource(R.string.speed_remove), color = RemoveRed, modifier = Modifier.padding(start = 6.dp))
                }
            }
        }
    }
}
