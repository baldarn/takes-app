package app.takes.core

import kotlinx.serialization.Serializable

/** A `[start, end)` time span in seconds on the edited timeline. */
@Serializable
data class RemoteSpan(val start: Double, val end: Double) {
    fun checked(duration: Double): EditInterval {
        if (!start.isFinite() || !end.isFinite() || start < 0.0 ||
            EditTime.of(end) > EditTime.of(duration) ||
            end > duration + 0.000003 ||
            EditTime.of(end) <= EditTime.of(start)
        ) {
            throw RemoteEditException("A range must be inside the timeline with start < end.")
        }
        return EditInterval(EditTime.of(start), EditTime.of(end))
    }
}

/** Envelope for POST commands in the `YouRec/1` AI Server API. */
@Serializable
data class RemoteEditorCommand(
    val requestID: String,
    val revision: String,
    val name: String? = null,
    val operations: List<RemoteEditOperation>? = null,
    val time: Double? = null,
    val draft: String? = null,
    val projectID: String? = null,
) {
    companion object {
        fun decode(raw: String): RemoteEditorCommand =
            documentJson.decodeFromString(serializer(), raw)
    }
}

class RemoteEditException(message: String, val status: Int = 422) : RuntimeException(message)

/**
 * A single remote edit operation from the `YouRec/1` AI Server API
 * (YouRec/RemoteEditorEdits.swift).
 */
@Serializable
data class RemoteEditOperation(
    val op: String,
    val cueIDs: List<String>? = null,
    val wordsPerCaption: Int? = null,
    val ranges: List<RemoteSpan>? = null,
    val range: RemoteSpan? = null,
    val items: List<String>? = null,
    val time: Double? = null,
    val delta: Double? = null,
    val db: Double? = null,
    val muted: Boolean? = null,
    val shape: String? = null,
    val x: Double? = null,
    val y: Double? = null,
    val zoom: Double? = null,
    val rate: Double? = null,
    val look: String? = null,
    val amount: Double? = null,
    val text: String? = null,
    val rise: Double? = null,
) {
    fun apply(state: EditState, canvas: Size): EditState {
        val timeline = state.toTimeline()
        val allIds = (timeline.video.map { it.id } + timeline.audio.map { it.id }).toSet()
        val ids = items?.toSet() ?: allIds
        if (ids.isEmpty() || !allIds.containsAll(ids)) {
            throw RemoteEditException("Unknown or empty item selection. Reread /timeline.")
        }
        val selection = TrackLinking.selection(timeline, ids)
        return when (op) {
            "assemble" -> {
                val spans = ranges ?: throw RemoteEditException("Supply ordered ranges.")
                val assembled = assembled(timeline, spans)
                TrackEditState.edit(assembled, state.captureBase).copy(outputSize = state.outputSize)
            }
            "split" -> {
                val at = time ?: throw RemoteEditException("Choose an interior cut time.")
                if (!at.isFinite() || at <= 0.0 || at >= state.duration) {
                    throw RemoteEditException("Choose an interior cut time.")
                }
                if (TrackLayout.of(timeline).transition(at) != null) {
                    throw RemoteEditException("Remove the overlapping transition before splitting here.")
                }
                val split = timeline.split(EditTime.of(at), selection)
                if (split.children.isEmpty()) {
                    throw RemoteEditException("No selected item spans that frame.")
                }
                TrackEditState.edit(split.timeline, state.captureBase).copy(outputSize = state.outputSize)
            }
            "move" -> {
                if (items == null || delta == null || !delta.isFinite() || kotlin.math.abs(delta) > 604_800.0) {
                    throw RemoteEditException("Supply items and a displacement in seconds.")
                }
                val moved = TrackMove.moved(timeline, selection, EditTime.of(delta))
                TrackEditState.edit(moved, state.captureBase).copy(outputSize = state.outputSize)
            }
            "volume" -> {
                val level = db ?: throw RemoteEditException("Select sound and supply db from -60 to 12.")
                if (!level.isFinite() || level !in ClipAudio.MINIMUM_DB..ClipAudio.MAXIMUM_DB || selection.audio.isEmpty()) {
                    throw RemoteEditException("Select sound and supply db from -60 to 12.")
                }
                val updated = timeline.copy(
                    audio = timeline.audio.map { item ->
                        if (item.id !in selection.audio) item
                        else item.copy(volumeDB = level, muted = muted ?: item.muted)
                    },
                )
                TrackEditState.edit(updated, state.captureBase).copy(outputSize = state.outputSize)
            }
            "speed" -> {
                val speedRate = rate ?: throw RemoteEditException("Use a rate from 0.25 to 4.")
                if (!speedRate.isFinite() || speedRate !in SpeedSettings.MINIMUM_RATE..SpeedSettings.MAXIMUM_RATE) {
                    throw RemoteEditException("Use a rate from ${SpeedSettings.MINIMUM_RATE} to ${SpeedSettings.MAXIMUM_RATE}.")
                }
                val expanded = TrackLinking.expanded(timeline, selection)
                val setting = if (speedRate == 1.0) null else SpeedSettings(rate = speedRate)
                val next = TrackEditing.settingSpeed(timeline, setting, expanded)
                TrackEditState.edit(next, state.captureBase).copy(outputSize = state.outputSize)
            }
            "reframe" -> {
                val shapeName = shape?.lowercase()
                val format = OutputShape.entries.firstOrNull { it.name.equals(shapeName, ignoreCase = true) }
                val aspect = format?.aspect
                val fx = x ?: 0.5
                val fy = y ?: 0.5
                val fz = zoom ?: 1.0
                if (aspect == null || selection.video.isEmpty() || canvas.width <= 0.0 || canvas.height <= 0.0 ||
                    fx !in 0.0..1.0 || fy !in 0.0..1.0 || fz !in 1.0..8.0
                ) {
                    throw RemoteEditException("Choose portrait, landscape, square or feed. x/y are 0..1, zoom is 1..8.")
                }
                val newOutput = OutputShape.canvas(canvas, aspect)
                val updated = timeline.copy(
                    video = timeline.video.map { item ->
                        if (item.id !in selection.video) return@map item
                        val clip = item.content
                        if (!clip.framingVariants.isNullOrEmpty() || clip.crop?.motion != null) {
                            throw RemoteEditException("This clip already has animated or ranged framing. Adjust it in Crop.")
                        }
                        item.copy(content = clip.copy(crop = CropSettings(id = clip.crop?.id ?: newID(), x = fx, y = fy, zoom = fz)))
                    },
                )
                TrackEditState.edit(updated, state.captureBase).copy(outputSize = newOutput)
            }
            "grade" -> {
                val span = (range ?: RemoteSpan(0.0, state.duration)).checked(state.duration)
                val lookName = look
                val chosen = ColorLook.entries.firstOrNull { it.name.equals(lookName, ignoreCase = true) || it.title.equals(lookName, ignoreCase = true) }
                val amt = amount ?: 1.0
                if (selection.video.isEmpty() || chosen == null || amt !in 0.0..1.0) {
                    throw RemoteEditException("Supply a built-in look and amount from 0 to 1.")
                }
                var grade = ColorSettings(look = chosen, amount = amt)
                if (rise != null) {
                    if (!rise.isFinite() || rise <= 0.0 || rise > span.duration.seconds) {
                        throw RemoteEditException("Rise must fit inside the grade range.")
                    }
                    val initial = grade.copy(amount = 0.0)
                    val motion = EffectAnimation(
                        a = initial.pose,
                        b = grade.pose,
                        timing = EffectTiming(curve = EffectCurve.RiseAndHold, rise = rise),
                        duration = span.duration.seconds,
                    )
                    grade = grade.copy(motion = motion)
                }
                val scoped = TrackEditing.scoped(timeline, TimelineSelection(video = selection.video, range = span))
                val clips = scoped.timeline.projectedClips.map { clip ->
                    if (clip.id !in scoped.selection.video) clip else clip.copy(color = grade, colorRegions = null)
                }
                val next = TrackEditing.replacingVideoContents(scoped.timeline, clips)
                TrackEditState.edit(next, state.captureBase).copy(outputSize = state.outputSize)
            }
            "mark" -> {
                val at = time ?: throw RemoteEditException("Invalid mark time or label.")
                val label = text ?: ""
                if (!at.isFinite() || at < 0.0 || at > state.duration || label.length > 120) {
                    throw RemoteEditException("Invalid mark time or label.")
                }
                val updated = timeline.copy(
                    bookmarks = timeline.bookmarks + TimelineBookmark(label = label, anchor = BookmarkAnchor.Project(EditTime.of(at))),
                )
                TrackEditState.edit(updated, state.captureBase).copy(outputSize = state.outputSize)
            }
            else -> throw RemoteEditException("Unknown operation: $op")
        }
    }

    companion object {
        fun assembled(original: TrackTimeline, ranges: List<RemoteSpan>): TrackTimeline {
            if (ranges.isEmpty() || ranges.size > 128) {
                throw RemoteEditException("Choose 1–128 passages.")
            }
            var result = TrackTimeline()
            for (requested in ranges) {
                val span = requested.checked(original.duration.seconds)
                val scoped = TrackEditing.scoped(original, TrackLinking.entireSelection(original, span))
                val fragment = TrackClipboard.fragment(scoped.timeline, scoped.selection, keepGaps = true)
                if (fragment.isEmpty || fragment.timeline.duration != span.duration) {
                    throw RemoteEditException("This passage begins or ends in a gap or partial transition. Choose its media boundaries.")
                }
                val extraMarks = original.bookmarks.mapNotNull { mark ->
                    val anchor = mark.anchor as? BookmarkAnchor.Project ?: return@mapNotNull null
                    if (span.contains(anchor.time)) mark.copy(anchor = BookmarkAnchor.Project(anchor.time - span.start)) else null
                }
                val withMarks = fragment.copy(timeline = fragment.timeline.copy(bookmarks = fragment.timeline.bookmarks + extraMarks))
                if (result.duration.seconds + span.duration.seconds > 604_800.0) {
                    throw RemoteEditException("Assembled timeline is too long.")
                }
                result = TrackClipboard.pasting(result, withMarks, result.duration).timeline
            }
            return result
        }
    }
}
