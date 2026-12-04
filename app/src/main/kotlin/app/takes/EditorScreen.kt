@file:OptIn(UnstableApi::class)

package app.takes

import android.graphics.Bitmap
import androidx.annotation.OptIn
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.coroutines.launch
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material.icons.Icons
import androidx.compose.ui.semantics.Role
import java.util.Date
import java.text.DateFormat
import app.takes.core.CoverPick
import app.takes.core.UnusedTakes
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.activity.result.PickVisualMediaRequest
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.graphicsLayer
import app.takes.core.TextOverlay
import app.takes.core.TransitionSettings
import app.takes.core.TransitionStyle
import androidx.compose.material3.Slider
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import app.takes.core.AudioGainDrag
import app.takes.core.AudioItem
import android.net.Uri
import androidx.compose.runtime.mutableIntStateOf
import app.takes.core.PauseDetector
import android.os.Build
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.graphics.asComposeRenderEffect
import app.takes.core.ColorLook
import app.takes.core.ColorSettings
import app.takes.core.CropDraft
import app.takes.core.EffectPreviewWindow
import app.takes.core.GradeMotion
import app.takes.core.LUTInput
import app.takes.core.ImportedLUT
import app.takes.core.CropSettings
import app.takes.core.CropViewport
import app.takes.core.PictureFrame
import app.takes.core.PictureFraming
import app.takes.core.Size as FrameSize
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import android.app.Activity
import android.content.ContextWrapper
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import app.takes.core.PlacementDraft
import app.takes.core.PlacementSpots
import app.takes.core.SequenceOnly
import app.takes.core.TrackEditState
import app.takes.core.TrackComponents
import app.takes.core.TrackEditorEdits
import app.takes.core.VideoInsertionSite
import app.takes.core.InsertionSites
import androidx.compose.ui.platform.LocalResources
import app.takes.core.TimelineLinkError
import app.takes.core.TimelineLinkOutcome
import app.takes.core.TrackMoveSession
import app.takes.core.toEdit
import app.takes.core.toTimeline
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.util.UnstableApi
import app.takes.core.EditScope
import app.takes.core.EditTime
import app.takes.core.ClipAudio
import app.takes.core.EditState
import app.takes.core.EffectBackgroundSound
import app.takes.core.EditTargets
import app.takes.core.Project
import app.takes.core.RangeEditing
import app.takes.core.RangeMarks
import app.takes.core.RenderPlan
import app.takes.core.ReviewWindows
import app.takes.core.SubtitleEditing
import app.takes.core.TimelineClip
import app.takes.core.TimelineEditing
import app.takes.core.TimelineNavigation
import app.takes.core.TimelineZoom
import app.takes.core.ToolCompare
import app.takes.core.EditorTool
import app.takes.core.ToolRegion
import app.takes.core.TimelineLinkLayout
import app.takes.core.ToolRange
import app.takes.core.ToolRegions
import app.takes.core.ImageDraft
import app.takes.core.TrackPlacements
import app.takes.core.TrackTimeline
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import android.content.res.Configuration
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.Layout
import app.takes.core.TimelineSnapping
import app.takes.core.TitleMotionRanges
import app.takes.core.TrackRenderPlan
import app.takes.core.TrackAudioRegions
import app.takes.core.TrackMix
import app.takes.core.MovieLength
import app.takes.core.AudioToolKind
import app.takes.core.TrackAudio
import app.takes.core.TrackSequenceView
import app.takes.core.EditInterval
import app.takes.core.TimelineSelection
import app.takes.core.TrackCaptions
import app.takes.core.EditRender
import app.takes.core.TimelineTransition
import app.takes.core.EffectValue
import app.takes.core.VideoEffectID
import app.takes.core.VideoEffectSettings
import app.takes.core.TransitionAxis
import app.takes.core.TransitionDefaults
import app.takes.core.TransitionFraming
import app.takes.core.TransitionGeometry
import app.takes.core.TransitionLayout
import app.takes.core.TransitionScene
import app.takes.core.TransitionTiming
import app.takes.core.grade
import app.takes.core.gradeTime
import app.takes.core.visibleGrades
import app.takes.core.framingAt
import app.takes.core.resolvingEffects
import app.takes.core.EditorRangeTiming
import app.takes.core.EffectRangeEdit
import app.takes.core.EffectApplications
import app.takes.core.TimeRange
import app.takes.core.ScopedEffectOperation
import app.takes.core.isAudioRange
import app.takes.core.hasEditableRange
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.DragInteraction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs
import kotlin.math.roundToInt

private val Muted = Color(0xFFA0A4AB)
internal val TitleColor = Color(0xFFFFD54A)
internal val BookmarkColor = Color(0xFFFF7A45)

internal fun preciseLabel(seconds: Double): String {
    val tenths = (seconds.coerceAtLeast(0.0) * 10).toLong()
    return "%d:%02d.%d".format(tenths / 600, tenths / 10 % 60, tenths % 10)
}

/** The time of the playhead and the length of the movie, composed again only when the tenth of a second shown changes. */
@Composable
private fun PlayheadTime(playhead: () -> Double, duration: Double, modifier: Modifier = Modifier) {
    val shown by remember(playhead) { derivedStateOf { preciseLabel(playhead()) } }
    Text("$shown / ${preciseLabel(duration)}", modifier, color = Color.White, fontSize = 14.sp, maxLines = 2)
}

@Composable
fun EditorScreen(store: ProjectStore, exporter: Exporter, modifier: Modifier = Modifier, record: () -> Unit = {}) {
    val project = store.selected
    if (project == null || project.sources.isEmpty()) {
        Box(modifier.fillMaxSize().padding(32.dp), Alignment.Center) {
            Text(stringResource(if (project == null) R.string.editor_no_project else R.string.editor_no_recordings), color = Muted)
        }
        return
    }
    key(project.id) { Editor(project, store, exporter, modifier, record) }
}

@Composable
private fun Editor(project: Project, store: ProjectStore, exporter: Exporter, modifier: Modifier, record: () -> Unit) {
    val context = LocalContext.current
    val debuggable = remember(context) { (context.applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_DEBUGGABLE) != 0 }
    val owner = LocalLifecycleOwner.current
    // The Transition tool: the join it is working on and the settings not saved yet. The whole
    // editor shows the timeline as it would be with them, since a transition moves what follows it.
    var transitioning by remember { mutableStateOf<Transitioning?>(null) }
    val saved = project.edit
    // A cut being previewed: until it has played, the editor shows and plays the edit as it would be without the range.
    var auditioning by remember { mutableStateOf<Audition?>(null) }
    // Move: the session while it is on, and the draft the preview shows, made again when a drag ends (EditorView.swift:1216-1223).
    var moving by remember { mutableStateOf<TrackMoveSession?>(null) }
    var moveShown by remember { mutableStateOf<EditState?>(null) }
    // The boundary picker of Move, and the stops a tap on one dashed line could mean (EditorView.swift:288-302, :709-731).
    val picker = remember { MovePicker() }
    // The Placement tool, and the draft the preview shows, made again when the fingers lift.
    var placementWork by remember { mutableStateOf<Placing?>(null) }
    var placementShown by remember { mutableStateOf<EditState?>(null) }
    // The Pauses tool, and the edit it shows: its choices, or Before them (A/PausesPanel.kt).
    var pausing by remember { mutableStateOf<Pausing?>(null) }
    val pausingShown = pausing?.shown
    // The Color and Speed tools, and the edit they show: their setting, or Before it (A/ColorPanel.kt, A/SpeedPanel.kt).
    var coloring by remember { mutableStateOf<Coloring?>(null) }
    val inspection = remember { InspectionZoom() }
    val coloringShown = coloring?.shown
    var pacing by remember { mutableStateOf<Pacing?>(null) }
    val pacingShown = pacing?.shown
    // An effect edited on one clip, the selected clips or the marked range, or whole where it is held in parts, from its
    // badge (YouRec/EditorView.swift:521-527, 554-557 at 57e5d91): its tool opens on the edit each variant of it in its
    // slot, and what it leaves is taken back into the part, in the preview as on Apply.
    var scopedEdit by remember { mutableStateOf<ScopedEdit?>(null) }
    val scopedShown = { shown: EditState -> scopedEdit?.let { it.operation.applying(shown, it.base) } ?: shown }
    val edit = remember(saved, transitioning?.join, transitioning?.shown, auditioning, moveShown, placementShown, pausingShown, coloringShown, pacingShown, scopedEdit) {
        moveShown ?: placementShown ?: auditioning?.state ?: pausingShown ?: coloringShown?.let(scopedShown) ?: pacingShown ?: transitioning?.let { drafted(saved, it.join, it.shown) } ?: scopedEdit?.inspector ?: saved
    }
    val clips = edit.clips
    // The movie lasts until its sound ends, past the last picture in black, once the project takes that length ([MovieLength]).
    val withSound = store.soundLength(project)
    val duration = MovieLength.of(edit, withSound)
    val files = remember(project.sources) { project.sources.associate { it.id to store.file(project, it) } }
    val editor = remember { EditorPlayer(context) }
    // Read where it is drawn or used, or through a derived state that changes when what it shows does: a read in the
    // body of the editor would compose all of it again at every frame of a scrub or of playback.
    var playhead by remember { mutableDoubleStateOf(0.0) }
    var scale by remember { mutableFloatStateOf(48f) } // dp of timeline per second
    // From the whole project to 720 dp a second, as the original's viewport (C/TimelineZoom.kt).
    val timelineWidth = LocalConfiguration.current.screenWidthDp.toDouble()
    val zoomTo = { next: Double -> scale = TimelineZoom.clamped(next, timelineWidth, edit.duration).toFloat() }
    var pinchStart by remember { mutableDoubleStateOf(48.0) }
    val pixelsPerSecond = with(LocalDensity.current) { scale.dp.toPx() }
    val scroll = rememberScrollState()

    val remote = remember { RemoteEditorServer() }
    var remoteOpen by remember { mutableStateOf(false) }
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) {
                editor.pause()
                if (remote.running) remote.stop()
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer); remote.stop(); editor.release() }
    }
    // Watching the movie or waiting for an export must not let the screen turn off.
    val view = LocalView.current
    // The Subtitles tool: the edit it is working on, shown in the preview and not saved until applied.
    var subtitling by remember { mutableStateOf<EditState?>(null) }
    var subtitleWork by remember { mutableStateOf(false) } // downloading the model or transcribing
    // The Title tool: the title it is working on, shown in the preview and not saved until confirmed.
    var titling by remember { mutableStateOf<Titling?>(null) }
    // The Image tool: the picture it is working on, shown in the preview and not saved until confirmed.
    var imaging by remember { mutableStateOf<Imaging?>(null) }
    // Where a preview of a title's motion stops by itself.
    var auditionEnd by remember { mutableStateOf<Double?>(null) }
    // Where the picture goes back to when it has stopped there: the start of a transition played by itself, as in the original.
    var auditionReturn by remember { mutableStateOf<Double?>(null) }
    val busy = editor.playing || exporter.progress != null || subtitleWork
    DisposableEffect(busy) {
        view.keepScreenOn = busy
        onDispose { view.keepScreenOn = false }
    }
    val sounds = edit.audio.orEmpty()
    // How the edit is drawn: a sequence on two decks; pictures over one another or apart by picture layers, a player a
    // lane; or not at all, past the pictures the device decodes at once. For layers the render plan holds the sound tracks alone.
    val render = remember(edit) { EditRender.of(edit, EditRendering.LANES) }
    val layers = (render as? EditRender.Layers)?.plan
    val refusal = (render as? EditRender.TooManyLayers)?.let { EditRendering.tooMany(context, it) }
    val asked = remember(render) { (render as? EditRender.Sequence)?.plan ?: RenderPlan.of(EditState(audio = edit.audio)) }
    // A sequence whose sound runs past its last picture plays on over black to the end of the movie, as the export does.
    val plan = remember(asked, duration) { if (render is EditRender.Sequence && duration > asked.duration) asked.copy(duration = duration) else asked }
    // The sound is the audio engine's: the mix plan of the edit's timeline, as the export mixes it. The chains of
    // Enhance audio are processed for listening a stretch at a time, from the playhead to half a minute after it
    // ([TrackAudioRegions.windowRequests]), so a short stretch of a long take never processes the take; until one is
    // ready its pieces play the recording, then the mix takes it. The export processes every chain whole.
    val timeline = remember(edit) { edit.toTimeline() }
    var cleaned by remember { mutableIntStateOf(0) }
    var cleaningProgress by remember { mutableStateOf<Float?>(null) }
    // The speed to play on at once when the edit just saved is loaded: a level released while the movie played.
    var resumeSpeed by remember { mutableStateOf<Double?>(null) }
    // Enhance audio or Censor, open on what it acts on.
    var audioTool by remember { mutableStateOf<Pair<AudioToolKind, AudioToolWork>?>(null) }
    val listening by remember { derivedStateOf { (playhead / LISTEN_STEP).toInt() } }
    LaunchedEffect(timeline, listening, files) {
        val from = listening * LISTEN_STEP
        val requests = TrackAudioRegions.windowRequests(timeline, EditInterval.of(maxOf(0.0, from - LISTEN_STEP), from + LISTEN_AHEAD)).values
        try {
            for (request in requests) {
                val file = files[request.sourceID] ?: continue
                if (!Denoiser.playable(request.effects) || Denoiser.ready(file, request.effects) != null) continue
                for (span in request.spans) {
                    if (Denoiser.windows(file, request.effects).any { it.covers(span.start, span.end) }) continue
                    cleaningProgress = 0f
                    // In whole percents: the processing tells of every block it makes.
                    if (Denoiser.processWindow(file, request.effects, span) { cleaningProgress = (it * 100).toInt() / 100f } != null) cleaned++
                }
            }
        } finally {
            cleaningProgress = null
        }
    }
    // Which recordings have sound at all: one without takes no lane.
    var voiced by remember { mutableStateOf<Map<String, Boolean>?>(null) }
    LaunchedEffect(files) { voiced = withContext(Dispatchers.IO) { files.mapValues { hasSound(it.value) } } }
    // The sound a fade being listened to or a level being dragged would give, heard before it is saved: the mix plays it in place of the edit's.
    var soundTrial by remember { mutableStateOf<EditState?>(null) }
    // The effects' background movies that have sound, read once their names are known: their sound is mixed in as the export mixes it.
    val soundFolder = remember(project.id) { store.disk.folder(project.id) }
    val backgroundNames = remember(timeline) { EffectBackgroundSound.files(timeline) }
    var backgroundMovies by remember { mutableStateOf<Map<String, EffectBackgroundSound.Movie>>(emptyMap()) }
    LaunchedEffect(backgroundNames, soundFolder) { backgroundMovies = withContext(Dispatchers.IO) { BackgroundSounds.movies(soundFolder, backgroundNames) } }
    val soundFiles = remember(files, backgroundMovies) { BackgroundSounds.files(files, soundFolder, backgroundMovies) }
    val mixOf = { trial: EditState?, heard: Map<String, Boolean> ->
        val heardTimeline = trial?.toTimeline() ?: timeline
        EffectBackgroundSound.plan(TrackMix.plan(heardTimeline, voiced = { heard[it] == true }), heardTimeline, backgroundMovies)
    }
    val mixPlan = remember(timeline, soundTrial, voiced, backgroundMovies) { voiced?.let { mixOf(soundTrial, it) } }
    LaunchedEffect(mixPlan, cleaned) { mixPlan?.let { editor.loadSound(it, soundFiles, Denoiser.input(files)) } }
    // While an edit drawn by layers exports, its players let go of their decoders: the export needs one a lane as well.
    val exporting = exporter.progress != null
    LaunchedEffect(clips, sounds, layers, plan.duration, refusal != null, exporting && layers != null) {
        val resume = resumeSpeed
        resumeSpeed = null
        playhead = playhead.coerceIn(0.0, duration)
        when {
            layers != null && exporting -> editor.unload()
            layers != null -> editor.load(layers, files, playhead)
            refusal != null -> editor.unload()
            else -> editor.load(plan, files, playhead)
        }
        if (resume != null && refusal == null && !(exporting && layers != null)) editor.play(playhead, resume)
    }
    // The Crop tool: the framing it is working on and the clips it goes on, shown in the preview and not saved until applied.
    var cropping by remember { mutableStateOf<Cropping?>(null) }
    // The Video effects tool: the effects it is working on and the clips they go on, not saved until applied.
    var effecting by remember { mutableStateOf<EffectsWork?>(null) }
    // A Freeze Frame just put in from the Video effects tool, by its id: the tool opens again on its controls once the edit has it.
    var frozenEffect by remember { mutableStateOf<String?>(null) }
    // The timeline scrolls under a fixed playhead. Playback and edits move the
    // scroll position; a drag moves the playhead and seeks.
    LaunchedEffect(clips, pixelsPerSecond, editor.playing) {
        withFrameNanos { } // lay out the new clip widths first
        scroll.scrollTo((playhead.coerceIn(0.0, duration) * pixelsPerSecond).roundToInt())
        while (editor.playing) {
            withFrameNanos { }
            playhead = editor.tick().coerceIn(0.0, duration)
            scroll.scrollTo((playhead * pixelsPerSecond).roundToInt())
            auditionEnd?.let {
                if (playhead >= it) {
                    auditionEnd = null
                    editor.pause()
                    auditionReturn?.let { back ->
                        auditionReturn = null
                        playhead = back
                        editor.seek(back)
                        scroll.scrollTo((back * pixelsPerSecond).roundToInt())
                    }
                }
            }
        }
    }
    // The length now: a Move's draft can change it without changing the clips the timeline reads.
    val scrolledLength by rememberUpdatedState(duration)
    LaunchedEffect(clips, pixelsPerSecond) {
        snapshotFlow { scroll.value }.drop(1).collect { pixels ->
            val duration = scrolledLength
            val time = (pixels / pixelsPerSecond).toDouble().coerceIn(0.0, duration)
            // Picking a stop, the timeline may run past the end of the draft: the time shown goes on there, where the
            // playhead stays at the end, as the original's (EditorView.swift:584-590).
            picker.browse = (pixels / pixelsPerSecond).toDouble().takeIf { picker.picking && it > duration }
            // Our own scrollTo lands within half a pixel of the playhead.
            if (!editor.playing && abs(time - playhead) > 0.6 / pixelsPerSecond) {
                playhead = time
                editor.seek(time)
                // Moving the picture by hand leaves the end of a crop's motion it was parked on: the motion is shown as it runs.
                cropping?.let { if (it.draft.previewEndpoint != null) cropping = it.copy(draft = it.draft.scrubbed()) }
                coloring?.let { if (it.draft.previewEndpoint != null) it.draft = it.draft.scrubbed() }
            }
        }
    }

    // Previewing a cut: plays across it, then puts back the edit as it is and the playhead where it was.
    LaunchedEffect(auditioning) {
        val audition = auditioning ?: return@LaunchedEffect
        try {
            auditionEnd = audition.review.end
            auditionReturn = null
            playhead = audition.review.start
            editor.play(audition.review.start)
            snapshotFlow { editor.playing }.first { !it }
        } finally {
            auditionEnd = null
            auditioning = null
            playhead = audition.review.returnTo
        }
    }
    // Meanwhile the first touch anywhere ends the preview and does nothing else.
    val previewing = if (auditioning == null) Modifier else Modifier.pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial).consume()
            editor.pause()
            do {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                event.changes.forEach { it.consume() }
            } while (event.changes.any { it.pressed })
        }
    }

    // Lambdas, not local functions: references to local functions compare
    // equal across recompositions, so a long-lived gesture would keep the first.
    // [tool] is the tool whose edit [next] is: a new application of an effect with a range of its own remembers on the
    // items it is on that they hold it together, as the original's applyTool does for every tool
    // (YouRec/EditorView.swift:553-564; YouRec/VideoTools.swift:705-737). Null for an edit no tool made.
    val commitTool = { tool: EditorTool?, next: EditState?, time: Double ->
        // A tool opened on part of an effect leaves its edit in that part only (YouRec/EditorView.swift:554-557 at 57e5d91).
        val scoped = scopedEdit
        val applied = if (scoped == null || next == null) next else scoped.operation.applying(next, scoped.base).takeIf { it != scoped.base }
        val before = scoped?.base ?: saved
        val made = if (tool == null || applied == null) applied else EffectApplications.remembering(tool, applied, before)
        scopedEdit = null
        if (made != null) {
            editor.pause()
            playhead = time
            store.commit(project.id, made)
        }
    }
    val commit = { next: EditState?, time: Double -> commitTool(null, next, time) }
    // The clip under the playhead, by its place in the clips; where in it the playhead is, [TrackEditState.locate] at the time it is needed.
    val located by remember(edit) { derivedStateOf { TrackEditState.locate(edit, playhead)?.index } }
    // The marked range and the selection: the editor's own, never saved. They follow the edit as it changes.
    var marks by remember { mutableStateOf(RangeMarks()) }
    // An effect's range being adjusted by its two handles on the timeline (YouRec/EditorView.swift:1152-1191 at 57e5d91).
    var effectRange by remember { mutableStateOf<EffectRangeEdit?>(null) }
    // The marked range's duration being edited from the selection's menu.
    var durationOpen by remember { mutableStateOf(false) }
    // Link of picture and sound that cover different times, waiting for the question to be answered.
    var pendingLink by remember { mutableStateOf<PendingLink?>(null) }
    LaunchedEffect(saved) { marks = marks.retained(saved) }
    // The last thing that happened, said beside the Mark button for a moment.
    var feedback by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(feedback) { if (feedback != null) { kotlinx.coroutines.delay(3000); feedback = null } }
    // What the tools apply to, as the original's scope (EditorView.swift:518-522, 998-1002): while something is marked or
    // selected the clips inside, cut at the two ends of a range, and with nothing marked the whole project.
    val toolScope = remember(edit, marks) { RangeEditing.scoped(edit, marks.scope) }
    // The sounds on the audio tracks a tool for sound applies to as well: the ones selected whole, or all of them.
    val toolSounds = when (val scope = marks.scope) {
        is EditScope.Selected -> scope.targets.audio
        EditScope.Whole -> edit.audio.orEmpty().map { it.id }.toSet()
        else -> emptySet()
    }
    val toolScopeLabel = when (val scope = marks.scope) {
        is EditScope.Range -> stringResource(R.string.selection_tool_range, preciseLabel(scope.range.start), preciseLabel(scope.range.end))
        is EditScope.Selected -> stringResource(R.string.selection_tool_selected, selectionCount(edit, scope.targets))
        EditScope.Whole -> stringResource(R.string.selection_tool_whole, preciseLabel(duration))
    }
    // A tool cuts the clips at the ends of the range, and the pieces inside are new clips: a range limited
    // to some clips takes them in, as the original carries a range from the clips to their pieces.
    val applyScoped = { tool: EditorTool, scoped: RangeEditing.Scoped, next: EditState?, time: Double ->
        if (next != null) marks.rangeTargets?.let { marks = marks.copy(rangeTargets = it.copy(clips = it.clips + scoped.clips)) }
        commitTool(tool, next, time)
    }
    // The clip a tool shows the settings of: the one of its scope under the playhead, else the first.
    val toolSubject by remember(toolScope) {
        derivedStateOf {
            toolScope.let { scoped ->
                val under = TimelineEditing.locate(scoped.state.clips, playhead)?.let { scoped.state.clips[it.index] }?.takeIf { it.id in scoped.clips }
                under ?: scoped.state.clips.firstOrNull { it.id == scoped.clips.firstOrNull() }
            }
        }
    }

    // Trim handles change the clip under the playhead. The draft is shown in
    // the timeline while dragging and becomes one undo step on release.
    val durations = remember(project.sources) { project.sources.associate { it.id to it.duration } }
    var trim by remember { mutableStateOf<Trim?>(null) }
    // The draft is what the trim would leave: a transition the clip no longer has the footage for is gone from it, as it will be.
    val trimmed = trim?.takeIf { it.index in clips.indices }?.let { draft ->
        TimelineEditing.trim(edit, draft.index, draft.clip.start, draft.clip.end, durations[clips[draft.index].sourceID] ?: clips[draft.index].end)
    }
    val shown = trimmed?.clips ?: clips
    // Where each clip begins: in a row of clips the layout's, off a row its picture's own start.
    val clipStart = { state: EditState, index: Int -> TrackEditState.clipStart(state, index) ?: 0.0 }
    // The clips of a scope the Stabilize tool works on, in the order they play, each with where it begins.
    val stabilizePieces = { scoped: RangeEditing.Scoped ->
        scoped.state.clips.indices.filter { scoped.state.clips[it].id in scoped.clips }
            .map { EffectPreviewWindow.Piece(scoped.state.clips[it], clipStart(scoped.state, it)) }.sortedBy { it.start }
    }
    // The clip of the edit on view that shows a part of the tool's clips: the one of its recording at the middle of the part.
    val stabilizeShownBy = { shownEdit: EditState ->
        val shownBy: (EffectPreviewWindow.Part) -> TimelineClip? = { part ->
            val middle = part.start + (part.from + part.to) / 2
            shownEdit.clips.indices.firstOrNull { index ->
                val clip = shownEdit.clips[index]
                val start = clipStart(shownEdit, index)
                clip.sourceID == part.clip.sourceID && middle >= start - 0.0005 && middle <= start + clip.duration + 0.0005
            }?.let { shownEdit.clips[it] }
        }
        shownBy
    }
    val dragTrim = drag@{ pixels: Float ->
        val draft = trim ?: return@drag
        val original = clips.getOrNull(draft.index) ?: return@drag
        val delta = pixels / pixelsPerSecond * original.rate // the strip is drawn in timeline seconds
        val limit = durations[original.sourceID] ?: original.end
        val next = if (draft.leading) TimelineEditing.trimmed(original, original.start + delta, original.end, limit)
        else TimelineEditing.trimmed(original, original.start, original.end + delta, limit)
        trim = draft.copy(clip = next)
        // Show the frame at the moving edge while it is inside the current clip.
        val edge = if (draft.leading) next.start else next.end - 0.03
        if (edge in original.start..original.end) editor.seek(clipStart(edit, draft.index) + original.offset(edge))
    }
    val endTrim = end@{
        val draft = trim ?: return@end
        trim = null
        val original = clips.getOrNull(draft.index) ?: return@end
        val base = clipStart(edit, draft.index)
        val next = TimelineEditing.trim(edit, draft.index, draft.clip.start, draft.clip.end, durations[original.sourceID] ?: original.end)
        if (next == null) { editor.seek(playhead); return@end }
        // Keep the same frame under the playhead when it survives the trim.
        val offset = (playhead - base - original.offset(draft.clip.start)).coerceIn(0.0, draft.clip.duration - 0.01)
        val moved = base + offset - playhead
        commit(next, base + offset)
        scroll.dispatchRawDelta((moved * pixelsPerSecond).toFloat()) // no one-frame jump before the scroll catches up
    }

    // What the playhead shows on top of the picture: titles and the fade of a transition.
    val firstShape by produceState<Pair<Int, Int>?>(null, clips.firstOrNull()?.sourceID) {
        value = clips.firstOrNull()?.let { files[it.sourceID] }?.let { withContext(Dispatchers.IO) { displaySize(it) } }
    }
    // The movie's frame: the size the Crop tool fixed, or the one it frames into while open, else the first picture's shape.
    val originalShape = firstShape?.let { FrameSize(it.first.toDouble(), it.second.toDouble()) }
    val canvas: Pair<Int, Int>? = (originalShape?.let { cropping?.canvas(it) } ?: saved.outputSize ?: originalShape)
        ?.let { it.width.roundToInt() to it.height.roundToInt() }
    // The upright size of each recording, for framing.
    val sizes by produceState(emptyMap<String, FrameSize>(), project.sources) {
        value = withContext(Dispatchers.IO) {
            project.recordings.mapNotNull { source ->
                displaySize(store.file(project, source))?.let { source.id to FrameSize(it.first.toDouble(), it.second.toDouble()) }
            }.toMap()
        }
    }
    // The frame rate the movie will have with the export settings as they are: a flash cut counts its frames in
    // it, here as in the export.
    val movieRate = TransitionScene.frameRate(project.exportSettings.frameRate).toDouble()
    val frames = remember(movieRate) {
        val movie = movieRate
        val rate: (TransitionLayout.Join) -> Double = { movie }
        rate
    }
    // The Stabilize tool, while it is open.
    var stabilizing by remember { mutableStateOf<Stabilizing?>(null) }
    // A part of an effect is edited only while the tool opened on it is open.
    val scopedTool = coloring != null || cropping != null || effecting != null || titling != null || imaging != null || stabilizing != null || audioTool != null
    // What a tool opened from an effect's badge says it applies to: "This clip", or the clips of the effect's application.
    var openedOn by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(scopedTool) { if (!scopedTool) { scopedEdit = null; openedOn = null } }
    var adding by remember { mutableStateOf(false) }
    // The add button of the timeline the panel was opened from; null for the Add video tool, which adds at the playhead.
    var addSite by remember { mutableStateOf<VideoInsertionSite?>(null) }
    val unusedFailed = stringResource(R.string.unused_failed)
    // The unused takes chosen so far, in the order they will play; null while the list is closed.
    var choosing by remember { mutableStateOf<List<String>?>(null) }
    val current = located?.let { clips[it] }
    // Which deck shows each clip, and the clip each deck is playing now or holding the last frame of.
    // At the end of the pictures, their last frame shows, as the original's player has it at the out point (YouRec/EditorController.swift:11-20 at 57e5d91).
    val pictureEnd = asked.duration
    val deckClips by remember(plan, edit) {
        derivedStateOf {
            val at = RenderPlan.pictureTime(playhead, pictureEnd)
            List(2) { deck ->
                plan.onDeck(deck, at)?.index ?: plan.held(deck, at)?.index ?: located?.takeIf { plan.pictures.getOrNull(it)?.deck == deck }
            }
        }
    }
    // For an edit drawn by layers, the picture each lane shows: playing, holding a frame, or waiting to play next.
    val lanePictures by remember(layers) {
        derivedStateOf {
            layers?.let { drawn ->
                val at = RenderPlan.pictureTime(playhead, drawn.duration)
                List(drawn.lanes) { lane ->
                    drawn.onLane(lane, at)?.index ?: drawn.freezes.firstOrNull { it.lane == lane && at >= it.from && at < it.until }?.picture
                        ?: drawn.pictures.filter { it.lane == lane && it.start > at }.minByOrNull { it.start }?.index
                }
            }
        }
    }
    // The clip each deck or lane shows, and the second of the movie it begins at.
    val shownClips: List<Pair<TimelineClip, Double>?> = List(EditRendering.LANES) { deck ->
        if (layers != null) lanePictures?.getOrNull(deck)?.let { layers.pictures[it].content to layers.pictures[it].start }
        else deckClips.getOrNull(deck)?.let { plan.clips[it] to plan.pictures[it].start }
    }
    // The color each deck shows.
    val folder = remember(project.id) { store.disk.folder(project.id) }
    // Stabilised clips: their camera paths measured in the background, and what the Stabilize tool previews.
    val stabilization = remember(folder) { PreviewStabilization(folder) }
    val stabilizedClips = (layers?.pictures?.map { it.content } ?: plan.clips).filter { it.stabilization != null }
    LaunchedEffect(stabilization, stabilizedClips) { stabilization.follow(stabilizedClips, project.sources.associateBy { it.id }) }
    // Imported fonts come from this project's copies first.
    DisposableEffect(folder) { ImportedFonts.openFolder = folder; onDispose { if (ImportedFonts.openFolder == folder) ImportedFonts.openFolder = null } }
    // The recordings in Apple Log, whose picture is decoded to display before any grade, as in the export.
    val logProfiles by produceState(emptyMap<String, LUTInput>(), project.sources) {
        value = withContext(Dispatchers.IO) { project.recordings.mapNotNull { source -> LogFootage.profile(store.file(project, source))?.let { source.id to it } }.toMap() }
    }
    // The Crop tool's frame in the clip's color at that moment, as the original's still has it (CropEditor.swift:260-265).
    val cropGrade = remember(folder, logProfiles) {
        val made = HashMap<Pair<ColorSettings, LUTInput?>, ColorLuts.Preview>()
        val grade: (TimelineClip, Double) -> android.graphics.RenderEffect? = grade@{ clip, offset ->
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return@grade null
            val log = logProfiles[clip.sourceID]
            // Graded over parts of it, the grade in force at the frame (YouRec/VideoToolCompositor.swift:130-134).
            val graded = clip.grade(clip.gradeTime(offset.coerceIn(0.0, clip.duration)))
            if (graded == null && log == null) return@grade null
            val preview = made.getOrPut((graded ?: ColorSettings()) to log) { ColorLuts.Preview(graded ?: ColorSettings(), folder, log) }
            if (!preview.moves) preview.effect() else preview.effect(GradeMotion.fraction(clip, offset) ?: 0.0)
        }
        grade
    }
    val deckColors = shownClips.map { shown ->
        shown?.let { (clip, start) ->
            // Graded over parts of it, the grade in force at the playhead (YouRec/VideoToolCompositor.swift:130-134).
            val graded = if (clip.colorRegions == null) clip.color else clip.grade(clip.gradeTime((playhead - start).coerceIn(0.0, clip.duration)))
            logProfiles[clip.sourceID].let { log -> if (graded == null && log == null) null else (graded ?: ColorSettings()) to log }
        }
    }
    // The crop a clip shows at the playhead and the source second it is sampled at: its own, or while the Crop tool
    // is open what the tool would leave on it.
    // Outside the part of an effect being edited from its badge, a clip as it was (YouRec/CropEditor.swift:351 at 57e5d91).
    val scopedOutside = { clip: TimelineClip, time: Double ->
        scopedEdit?.takeIf { !it.operation.contains(time, clip.id) }?.let { scoped -> scoped.base.clips.firstOrNull { it.id == clip.id } ?: clip }
    }
    val cropFor = { clip: TimelineClip, start: Double ->
        val offset = (playhead - start).coerceIn(0.0, clip.duration)
        val shows = PictureFraming.motionTime(clip, offset)
        val framed = cropping
        val outside = scopedOutside(clip, start + offset)
        (if (outside != null) outside.framingAt(shows).crop else if (framed != null) framed.shown(clip, shows, start + offset) else clip.crop) to shows
    }
    // The framing each deck shows at this moment, for a frame of the size it is drawn in: a crop is sampled at the
    // source second its clip shows, so one that moves between two poses moves as the footage plays or is scrubbed.
    // With the Crop tool open, whether each deck shows a framing or a flip at all: derived, so that a scrub composes the
    // editor again only when one appears or goes, the framing itself being sampled when the picture is drawn.
    val toolFramed by remember(shownClips) {
        derivedStateOf {
            val tool = cropping ?: return@derivedStateOf null
            shownClips.map { shown ->
                shown?.let { (clip, start) ->
                    val (crop, shows) = cropFor(clip, start)
                    crop != null || tool.mirrorShown(clip, shows, start + (playhead - start).coerceIn(0.0, clip.duration)) != null
                } == true
            }
        }
    }
    val croppedFrames = shownClips.mapIndexed { deck, shown ->
        val size = shown?.let { sizes[it.first.sourceID] }
        val tool = cropping
        // A clip's own crop and flip: sampled at the source second when the picture is drawn, which a scrub does not compose again.
        if (tool == null) {
            val (clip, start) = shown ?: return@mapIndexed null
            if (size == null || (clip.crop == null && clip.mirror == null)) return@mapIndexed null
            val framing: (FrameSize) -> PictureFrame = { frame ->
                // The framing in force at the frame, inside its active range, as the exports draw it: at the
                // picture's own time, so the last frame shown at the end is framed as that frame and not at the
                // clip's end, which an active range leaves out.
                val shownAt = RenderPlan.pictureTime(playhead, pictureEnd) - start
                PictureFraming.frame(clip, shownAt.coerceIn(0.0, RenderPlan.pictureTime(clip.duration, clip.duration)), size, frame)
            }
            return@mapIndexed framing
        }
        if (shown == null || size == null || toolFramed?.getOrNull(deck) != true) null else {
            val (clip, start) = shown
            val framing: (FrameSize) -> PictureFrame = { frame ->
                val (crop, shows) = cropFor(clip, start)
                // The flip too, the one being worked on while the Crop tool is open.
                val at = start + (playhead - start).coerceIn(0.0, clip.duration)
                val outside = scopedOutside(clip, at)
                val mirror = if (outside != null) outside.framingAt(shows).mirror else tool.mirrorShown(clip, shows, at)
                PictureFraming.frame(crop, shows, size, frame, mirror)
            }
            framing
        }
    }
    // A stabilised clip's frame corrected before it is framed, the frame its deck shows chosen by the decoder's time.
    val deckFrames = croppedFrames.mapIndexed { deck, framing ->
        val shown = shownClips.getOrNull(deck)
        stabilization.framing(shown, shown?.let { sizes[it.first.sourceID] }, shown?.let { (clip, _) -> project.sources.firstOrNull { it.id == clip.sourceID } },
            sent = { editor.sentFrame(deck) }, playhead = { playhead }, base = framing)
    }
    // The titles and pictures under the playhead, with the one being worked on as it is now.
    val titledEdit = (titling?.applied(edit) ?: imaging?.shown(edit))?.let(scopedShown)
    val titled = titledEdit?.clips ?: clips
    val titlePlan = remember(titledEdit, plan) { titledEdit?.takeIf { it.isSequence }?.let { TrackRenderPlan.of(it) } ?: plan }
    // Worked out where they are drawn, at each frame, without composing the editor again. With the shader each clip's
    // titles are on its deck and go through the transition with it; over the picture only a split screen's.
    fun titleMoment() = titlePlan.moment(RenderPlan.pictureTime(playhead, pictureEnd), frames = frames)
    fun shownTitles() = RenderPlan.pictureTime(playhead, pictureEnd).let { at -> if (shadedPreview && layers == null) titlePlan.titleSides(titleMoment(), at).over else titlePlan.titlesShown(at, frames) }
    fun deckTitles() = titleMoment().let { titlePlan.titleSides(it, playhead).onDecks(it) }
    // An edit drawn by layers has its titles inside the layer of their picture: each lane's, as a clip by itself.
    val titleLayers = remember(titledEdit, layers) { titledEdit?.takeIf { !it.isSequence }?.let { (EditRender.of(it, EditRendering.LANES) as? EditRender.Layers)?.plan } ?: layers }
    // Worked out where the pictures are composed.
    fun laneTitles() = lanePictures.orEmpty().map { index ->
        val picture = index?.let { layers?.pictures?.getOrNull(it) } ?: return@map emptyList()
        val clip = titleLayers?.pictures?.firstOrNull { it.id == picture.id }?.content ?: picture.content
        if (clip.texts.isNullOrEmpty() && clip.images.isNullOrEmpty()) emptyList() else listOf(clip).let { alone -> TitleMotionRanges(alone).shown(alone, (playhead - picture.start).coerceIn(0.0, picture.duration), frames) }
    }
    val titlePainter = remember(folder) { TitlePainter(context.assets, OverlayPictures(folder, OverlayPictures.PREVIEW_PIXELS)) }
    // Taking a color from the picture: the preview as it is on screen, without the titles over it.
    var previewBounds by remember { mutableStateOf<androidx.compose.ui.geometry.Rect?>(null) }
    var sampling by remember { mutableStateOf(false) }
    val samplePicture: suspend () -> Bitmap? = sample@{
        val window = generateSequence(view.context) { (it as? ContextWrapper)?.baseContext }.filterIsInstance<Activity>().firstOrNull()?.window
        val area = previewBounds
        if (window == null || area == null || area.width < 2 || area.height < 2) return@sample null
        sampling = true
        try {
            repeat(2) { withFrameNanos { } } // let the titles leave the screen
            suspendCancellableCoroutine { waiting ->
                val picture = Bitmap.createBitmap(area.width.toInt(), area.height.toInt(), Bitmap.Config.ARGB_8888)
                val part = android.graphics.Rect(area.left.toInt(), area.top.toInt(), area.left.toInt() + picture.width, area.top.toInt() + picture.height)
                try {
                    PixelCopy.request(window, part, picture, { result -> waiting.resume(picture.takeIf { result == PixelCopy.SUCCESS }) }, Handler(Looper.getMainLooper()))
                } catch (_: IllegalArgumentException) {
                    waiting.resume(null)
                }
            }
        } finally {
            sampling = false
        }
    }
    // Subtitles, laid out once for the movie's shape and drawn by the code the export uses.
    val captionPlan = remember(subtitling, plan) { subtitling?.takeIf { it.isSequence }?.let { TrackRenderPlan.of(it) } ?: plan }
    val captionLayers = remember(subtitling, layers) { subtitling?.takeIf { !it.isSequence }?.let { (EditRender.of(it, EditRendering.LANES) as? EditRender.Layers)?.plan } ?: layers }
    val captions = captionLayers?.captions ?: captionPlan.captions
    val captionLook = if (captionLayers != null) captionLayers.subtitles else captionPlan.subtitles
    val captionLayout = remember(captions, captionLook?.style, captionLook?.resolvedFont, captionLook?.appearance?.layoutKey, captionLook?.motion, canvas) {
        val look = captionLook
        val shape = canvas
        if (look == null || shape == null) null else SubtitleLayout(captions, look, shape.first, shape.second, context.assets)
    }
    val scope = rememberCoroutineScope()
    val jump = { time: Double ->
        editor.pause()
        playhead = time
        editor.seek(time)
        scope.launch { scroll.scrollTo((time * pixelsPerSecond).roundToInt()) }
        Unit
    }
    // The stops of the previous and next change buttons, from the edit as it is shown.
    val navigation = remember(edit) { TimelineNavigation.of(edit) }
    val changeBack by remember(navigation) { derivedStateOf { navigation.destination(playhead, false) != null } }
    val changeOn by remember(navigation) { derivedStateOf { navigation.destination(playhead, true) != null } }
    // The magnet: when a scroll of the timeline by hand ends, the playhead settles on a clip edge or a bookmark
    // within reach on screen, as in the original (EditorTimeline.swift:515-525).
    val snap = remember { SnapSetting(context) }
    val snapNote = stringResource(R.string.editor_snap_note)
    val snapping by rememberUpdatedState(Triple(snap.on, edit, scale))
    val settle by rememberUpdatedState(jump)
    LaunchedEffect(scroll) {
        var scrubbed = false
        launch { scroll.interactionSource.interactions.collect { if (it is DragInteraction.Start) scrubbed = true } }
        snapshotFlow { scroll.isScrollInProgress }.collect { moving ->
            if (!moving && scrubbed) {
                scrubbed = false
                val (on, shown, zoom) = snapping
                if (on && !editor.playing) {
                    val target = TimelineSnapping.snap(playhead, zoom.toDouble(), TimelineSnapping.points(shown))
                    if (target != playhead) settle(target.coerceIn(0.0, shown.duration))
                }
            }
        }
    }
    var choosingExport by remember { mutableStateOf(false) }
    var covering by remember { mutableStateOf<CoverPick.Source?>(null) }
    // The clip the Sound dialog was opened on; null while it is closed.
    var editingAudio by remember { mutableStateOf<String?>(null) }
    // Whether the Sound dialog was opened from a level's chip, on that clip alone, rather than on the tools' scope.
    var soundPiece by remember { mutableStateOf(false) }
    var leveling by remember { mutableStateOf<Leveling?>(null) }
    val levelMeasuring = remember { java.util.concurrent.atomic.AtomicReference<kotlinx.coroutines.Job?>(null) }
    var chosenSound by remember { mutableStateOf<String?>(null) }   // the audio item being edited
    var shapingSound by remember { mutableStateOf(false) }
    val pickSound = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) store.importAudio(project.id, uri, playhead)
    }
    // Add audio at the playhead: record a voice or choose a file (AudioToolsEditor.swift:5-65, EditorView.swift:326, 339).
    var addingAudio by remember { mutableStateOf<Double?>(null) }
    // A picture, a movie or a clean plate for a video effect, kept in the project: what it is, the recording a plate is
    // for, and what takes the result.
    var mediaFor by remember { mutableStateOf<Triple<EffectMediaKind, String?, (EffectMediaPicked) -> Unit>?>(null) }
    val pickEffectMedia = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val asked = mediaFor
        mediaFor = null
        if (uri == null || asked == null) return@rememberLauncherForActivityResult
        val (kind, sourceID, picked) = asked
        scope.launch {
            // A plate is of the recording's shape, upright. VideoEffectsEditor.swift:822-827.
            val upright = if (kind != EffectMediaKind.Plate) null else withContext(Dispatchers.IO) {
                sourceID?.let { files[it] }?.let(::displaySize)?.let { app.takes.core.Size(it.first.toDouble(), it.second.toDouble()) }
            }
            picked(store.importEffectMedia(project.id, uri, kind, upright))
        }
    }
    val seekTo by rememberUpdatedState(jump)
    val effectTools = remember(project.id) {
        EffectTools(
            seek = { seekTo(it) },
            pickMedia = { kind, sourceID, picked ->
                mediaFor = Triple(kind, sourceID, picked)
                val type = if (kind == EffectMediaKind.Movie) ActivityResultContracts.PickVisualMedia.VideoOnly else ActivityResultContracts.PickVisualMedia.ImageOnly
                pickEffectMedia.launch(PickVisualMediaRequest.Builder().setMediaType(type).build())
            },
            samplePalette = { sourceID, time, count ->
                files[sourceID]?.let { file -> withContext(Dispatchers.IO) { runCatching { ScenePalettes.sample(file, time, count) }.getOrNull() } }
            },
        )
    }
    // New footage selected, the playhead where it begins (EditorView.swift:885-889).
    val resources = LocalResources.current
    val footageAdded = { made: TrackEditorEdits.Made, count: Int ->
        jump(made.position)
        marks = RangeMarks(selected = TrackComponents.targets(made.edit, made.selection))
        feedback = resources.getQuantityString(R.plurals.footage_inserted, count, count)
    }
    // Videos and photos from the phone go in at the playhead, or at the add button they were chosen from, in the
    // order picked, as the original's add panel (AddVideoPanel.swift:45-49).
    val pickMedia = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia()) { uris ->
        val site = addSite
        val at = InsertionSites.time(edit, playhead, site) ?: playhead
        if (uris.isNotEmpty()) store.insertMedia(project.id, uris, at, site) { made -> footageAdded(made, uris.size) }
    }
    // Or from Files, several in the order of their names (AddVideoPanel.swift:107-116).
    val pickFiles = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { picked ->
        val site = addSite
        val at = InsertionSites.time(edit, playhead, site) ?: playhead
        val uris = store.byName(picked)
        if (uris.isNotEmpty()) store.insertMedia(project.id, uris, at, site) { made -> footageAdded(made, uris.size) }
    }
    // Bookmarks anywhere: on the picture in front or the one selected, on a selected sound, or in empty time and at the
    // end (EditorView.swift:1259-1295). Made on the saved edit, so a draft on the screen is never committed with one.
    val bookmarks = rememberBookmarks(edit, saved, { playhead }, marks.selected, editable = moving == null, commit = commit, said = { feedback = it })
    var bookmarksOpen by remember { mutableStateOf(false) }
    val soundName = stringResource(R.string.editor_sound_default_name)
    val names = remember(project.sources, soundName) { project.sources.associate { it.id to (it.originalName ?: soundName) } }

    // The review speed, preview only as in the original (EditorView.swift:454-465): reviews of a cut, a transition or the playhead play at 1×.
    var reviewSpeed by remember { mutableDoubleStateOf(1.0) }
    var reviewSpeedsOpen by remember { mutableStateOf(false) }
    val chooseReviewSpeed = { speed: Double ->
        reviewSpeed = speed
        reviewSpeedsOpen = false
        if (editor.playing && auditionReturn == null && auditionEnd == null && auditioning == null) editor.play(playhead, speed)
    }
    // The movie full screen, with a transport of its own (A/FullPreview.kt).
    var fullPreview by remember { mutableStateOf(false) }
    val frameCopy = rememberPreviewFrameCopy()
    // The decks are drawn on new surfaces each way; paused, they show nothing there until they are put on their frame again.
    LaunchedEffect(fullPreview) {
        repeat(2) { withFrameNanos { } }
        if (!editor.playing) editor.seek(playhead)
    }
    // Play or pause, from the Play button or a tap on the picture. A pause during a quick review goes back to where it began.
    val togglePlay: () -> Unit = {
        auditionEnd = null
        val framed = cropping
        val colored = coloring
        if (editor.playing) { editor.pause(); auditionReturn?.let { auditionReturn = null; jump(it) } }
        // The Crop tool plays what it works on and stops at its end, as the original's preview does.
        else if (framed != null) {
            auditionEnd = (framed.on.end - PauseDetector.FRAME / 2).takeIf { framed.on.end < duration - 0.0005 }
            val from = framed.playFrom(playhead)
            playhead = from
            editor.play(from, reviewSpeed)
        // The Color tool too, over the stretch its grade's motion runs (EditorTools.swift:808-814).
        } else if (colored != null) {
            auditionEnd = (colored.stretch.endInclusive - PauseDetector.FRAME / 2).takeIf { colored.stretch.endInclusive < duration - 0.0005 }
            val from = colored.playFrom(playhead)
            playhead = from
            editor.play(from, reviewSpeed)
        } else editor.play(if (playhead >= duration - 0.05) 0.0 else playhead, reviewSpeed)
    }

    // Quick review, as the original's (EditorView.swift:526-547): with a range marked, the movie as it would be without it,
    // across the cut; otherwise a second on each side of the playhead, or of where the review under way began, and back.
    val quickReview: () -> Unit = {
        val range = marks.range
        val removed = range?.let { RangeEditing.delete(edit, marks.scope) }
        val cut = if (range != null && removed != null) ReviewWindows.cut(range.start, removed.state.duration, playhead) else null
        if (cut != null && removed != null) { editor.pause(); auditionEnd = null; auditionReturn = null; auditioning = Audition(removed.state, cut) }
        else if (clips.isNotEmpty()) {
            val review = ReviewWindows.quick(auditionReturn ?: playhead, duration)
            editor.pause()
            auditionEnd = review.end
            auditionReturn = review.returnTo
            playhead = review.start
            editor.play(review.start)
        }
    }
    // Play waits a moment for a second tap, which asks for a quick review instead; with a screen reader it plays at once,
    // and the review is one of the button's actions.
    var pendingPlay by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var playTapTime by remember { mutableLongStateOf(0L) }
    var playTapAnchor by remember { mutableDoubleStateOf(0.0) }
    val cancelPendingPlay: () -> Unit = { pendingPlay?.cancel(); pendingPlay = null }
    val playTapped: () -> Unit = {
        val reader = context.getSystemService(android.view.accessibility.AccessibilityManager::class.java)?.isTouchExplorationEnabled == true
        val now = android.os.SystemClock.uptimeMillis()
        if (reader) togglePlay()
        else if (now - playTapTime < (ReviewWindows.DOUBLE_TAP * 1000).toLong()) {
            cancelPendingPlay()
            playTapTime = 0L
            editor.pause()
            playhead = playTapAnchor
            quickReview()
        } else {
            playTapTime = now
            playTapAnchor = playhead
            if (editor.playing) togglePlay()
            else {
                cancelPendingPlay()
                pendingPlay = scope.launch {
                    kotlinx.coroutines.delay((ReviewWindows.DOUBLE_TAP * 1000).toLong())
                    pendingPlay = null
                    playTapTime = 0L
                    togglePlay()
                }
            }
        }
    }

    // In landscape the picture stands beside the tools and the timeline runs under both, as in the original's
    // landscape branch (EditorView.swift:354-383). The parts are the same ones in both orientations, so turning the
    // phone keeps the players, the scroll and a tool's draft.
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    // What a tool panel takes beside the picture in portrait; a panel of buttons takes the room it needs. Larger text
    // gives the panel more, as the original's panels grow at accessibility sizes (EditorTools.swift:1103).
    val toolWeight = when {
        moving != null -> 0f
        placementWork != null || effecting != null || cropping != null -> 1f
        titling != null || imaging != null || transitioning != null || pausing != null || subtitling != null || coloring != null || stabilizing != null -> 1.5f
        pacing != null -> 1f
        else -> 0f
    } * LocalDensity.current.fontScale.coerceIn(1f, 2f)
    val timelineRows = rememberScrollState()
    val toolRows = rememberScrollState()
    val accessible = accessibilityText()
    EditorFrame(landscape, accessible, toolWeight, modifier.fillMaxSize().then(previewing), workspace = cropping != null) {
        Row(Modifier.layoutId(EditorSlot.Header).fillMaxWidth().padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            // Beside the tools with large text there is no room for the name: the original's header in landscape has none (EditorView.swift:428).
            if (landscape && accessible) Spacer(Modifier.weight(1f))
            else Text(project.title, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
            if (remote.peer != null) {
                TextButton(onClick = { remoteOpen = true }, Modifier.widthIn(min = 48.dp)) {
                    Text(stringResource(R.string.ai_server_connected_short), color = Color(0xFF34C759), fontWeight = FontWeight.Bold)
                }
            }
            // Undo and Redo as wide as their icons and Export with less room around its name, so that beside the picture in
            // landscape the five fit and Export is not broken over two lines.
            TextButton(onClick = { editor.pause(); marks = marks.cleared(); store.undo(project.id) }, Modifier.widthIn(min = 48.dp), enabled = project.canUndo && subtitling == null && titling == null && imaging == null && transitioning == null && moving == null && placementWork == null) { Icon(Icons.AutoMirrored.Filled.Undo, stringResource(R.string.editor_undo)) }
            TextButton(onClick = { editor.pause(); marks = marks.cleared(); store.redo(project.id) }, Modifier.widthIn(min = 48.dp), enabled = project.canRedo && subtitling == null && titling == null && imaging == null && transitioning == null && moving == null && placementWork == null) { Icon(Icons.AutoMirrored.Filled.Redo, stringResource(R.string.editor_redo)) }
            SnapToggle(snap.on, snap::toggle) { store.error = snapNote }
            Button(
                onClick = { editor.pause(); choosingExport = true }, modifier = Modifier.padding(start = 4.dp),
                enabled = clips.isNotEmpty() && subtitling == null && titling == null && imaging == null && transitioning == null && moving == null && placementWork == null,
                contentPadding = if (landscape) PaddingValues(horizontal = 16.dp, vertical = 8.dp) else ButtonDefaults.ContentPadding,
            ) { Text(stringResource(R.string.editor_export), maxLines = 1) }
        }
        // The inspection zoom of the preview (EditorView.swift:1586-1601, PreviewZoom.kt): off while a tool works on the
        // picture with its own gestures, and back to 1× when the edit changes, as the original's player gets a new item.
        val inspectable = titling == null && imaging == null && transitioning?.settings?.style != TransitionStyle.Split && cropping == null && effecting == null &&
            placementWork == null && subtitling == null && moving == null && clips.isNotEmpty()
        LaunchedEffect(inspectable, saved) { inspection.reset() }
        LaunchedEffect(canvas) { inspection.canvas = canvas?.let { FrameSize(it.first.toDouble(), it.second.toDouble()) } }
        Box(Modifier.layoutId(EditorSlot.Preview).background(Color.Black).clipToBounds().inspecting(inspection, inspectable, inspectionLabels()), Alignment.Center) {
            // The export canvas: the first clip's shape. Other clips fit inside it.
            Box((canvas?.let { Modifier.aspectRatio(it.first.toFloat() / it.second) } ?: Modifier.fillMaxSize()).onGloballyPositioned { previewBounds = it.boundsInWindow() }.inspected(inspection).clipToBounds()) {
                val grades = deckColors.map { color ->
                    remember(color, folder) {
                        if (color != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) ColorLuts.Preview(color.first, folder, color.second) else null
                    }
                }
                // A log clip's local highlight recovery reads the frame its player shows, each time it shows a new one.
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && grades.any { it?.recovery != null }) {
                    val players = if (layers != null) editor.lanes else editor.decks
                    LaunchedEffect(grades, players) {
                        while (true) {
                            withFrameNanos { }
                            grades.forEachIndexed { index, grade ->
                                val (view, texture) = players.getOrNull(index)?.let(PreviewViews::of) ?: return@forEachIndexed
                                grade?.recovery?.sample(texture, view)
                            }
                        }
                    }
                }
                // The video effects after the color, as the export draws them: at the source second the deck shows.
                val effectPreviews = remember { if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) List(EditRendering.LANES) { EffectPreview() } else null }
                // A palette from the scene is analysed in the background the first time it is shown, and drawn once it is.
                var palettesReady by remember { mutableIntStateOf(0) }
                // The movies behind a Chroma Key's or an Auto Background's subject, one reader for each deck, read in the
                // background and drawn once a frame is there.
                val backgroundMovies = remember { List(EditRendering.LANES) { BackgroundMovies(wait = false, longSide = 960) { palettesReady++ } } }
                DisposableEffect(backgroundMovies) { onDispose { backgroundMovies.forEach { it.close() } } }
                // Made where the pictures are composed: at each frame only while a clip on view has effects, whose passes change with the time.
                fun effects() = List(EditRendering.LANES) { deck ->
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return@List null
                    // A moving grade at the source second the deck shows, as its crop: read at each frame only while one is on view.
                    val grade = grades[deck]?.let { preview ->
                        preview.recovery?.version?.intValue // read, so that the picture is drawn again with the frame's recovery
                        if (!preview.moves) preview.effect() else shownClips[deck]?.let { (clip, start) ->
                            preview.effect(GradeMotion.fraction(clip, playhead - start, deckColors[deck]?.first) ?: 0.0)
                        }
                    }
                    var restored: android.graphics.RenderEffect? = null
                    val shaded = shownClips[deck]?.takeIf { (clip, _) -> effecting != null || !clip.videoEffects.isNullOrEmpty() }?.let { (clip, start) ->
                        val offset = (playhead - start).coerceIn(0.0, clip.duration)
                        // While the Video effects tool is open, its draft (or nothing, comparing with the original).
                        val work = effecting
                        val sourceTime = clip.sourceTime(offset)
                        val outside = scopedOutside(clip, playhead)
                        val shown = if (outside != null) outside.resolvingEffects(sourceTime).videoEffects
                            else if (work != null) work.shown(clip, sourceTime, playhead)
                            else if (clip.effectWindows == null) clip.videoEffects else clip.resolvingEffects(clip.gradeTime(offset)).videoEffects
                        val assets = SourceAssets(files[clip.sourceID], folder, clip, wait = false, context = context, media = project.sources.firstOrNull { it.id == clip.sourceID }) { palettesReady++ }
                        palettesReady.let { } // read, so that the picture is drawn again once a palette or a person mask is ready
                        restored = effectPreviews?.get(deck)?.nightFix(shown, sourceTime)
                        // A held frame pushes in on the hold's clock; a cadence's held frames and Step Printing's blends the preview does not draw.
                        // A followed subject laid on the deck as the deck fits the clip, before its crop.
                        val placing = previewBounds?.let { b -> { upright: app.takes.core.Size -> PictureFraming.fit(upright, app.takes.core.Size(b.width.toDouble(), b.height.toDouble())).concatenating(app.takes.core.Affine.scale(1.0 / b.width, 1.0 / b.height)) } }
                        val passes = EffectShader.passes(shown, sourceTime, movieRate, EffectAssets.inputs(assets, shown, sourceTime, placing), clip.frozenFrame?.let { it.offset + offset })
                        previewBounds?.takeIf { passes.isNotEmpty() }?.let { bounds ->
                            effectPreviews?.get(deck)?.effect(
                                passes, bounds.width, bounds.height,
                                picture = { id ->
                                    shown?.firstOrNull { it.id == id }?.let { effect ->
                                        if (effect.choice("background", sourceTime) != "Video") assets.picture(effect)
                                        else assets.movie(effect)?.let { backgroundMovies[deck].frame(it, app.takes.core.EffectBackgroundLoop.time(effect, sourceTime)) }
                                    }
                                },
                                person = { smoothed -> assets.person(sourceTime, smoothed) },
                                plate = { id -> shown?.firstOrNull { it.id == id }?.let(assets::plate) },
                                ready = { palettesReady++ },
                            )
                        }
                    }
                    // Night fix on the raw picture, then its color, then the other effects.
                    val graded = if (restored != null && grade != null) android.graphics.RenderEffect.createChainEffect(grade, restored) else grade ?: restored
                    (if (shaded != null && graded != null) android.graphics.RenderEffect.createChainEffect(shaded, graded) else shaded ?: graded)?.asComposeRenderEffect()
                }
                val pastPictures by remember(asked) { derivedStateOf { playhead >= asked.duration + MovieLength.MARGIN } }
                // Where a clip's own picture lies in the frame, [offset] seconds into it: all of it when the piece of it playing
                // there is cropped, as the exports take it, else fitted inside it; with the Crop tool open, or outside the part
                // of an effect being edited, cropped as it shows.
                val splitCropped = { clip: TimelineClip, start: Double, offset: Double ->
                    val outside = scopedOutside(clip, start + offset)
                    when {
                        outside != null -> RenderPlan.splitCropped(outside, offset)
                        cropping != null -> cropFor(clip, start).first != null
                        else -> RenderPlan.splitCropped(clip, offset)
                    }
                }
                val content = { index: Int, offset: Double, frame: FrameSize ->
                    RenderPlan.content(frame, sizes[plan.pictures[index].sourceID], cropped = splitCropped(plan.clips[index], plan.pictures[index].start, offset))
                }
                val pictures: @Composable () -> Unit = {
                    when {
                        layers != null -> {
                            val perTransition = { _: TimelineTransition -> movieRate }
                            LayerPictures(
                                editor.lanes, layers.lanes, effects(), deckFrames, laneTitles(), titlePainter,
                                moment = { frame -> layers.moment(RenderPlan.pictureTime(playhead, layers.duration), frame, perTransition) },
                                content = { index, offset, frame ->
                                    val picture = layers.pictures[index]
                                    RenderPlan.content(frame, sizes[picture.sourceID], cropped = splitCropped(picture.content, picture.start, offset))
                                },
                            )
                        }
                        refusal != null -> LayersRefused(refusal)
                        else -> Box {
                            DeckPictures(editor.decks, effects(), deckFrames, moment = { frame -> plan.moment(RenderPlan.pictureTime(playhead, pictureEnd), frame, frames) }, content = content, held = editor.heldPictures, titles = deckTitles(), painter = titlePainter)
                            StabilizationStatus(stabilization, Modifier.align(Alignment.TopStart))
                            // Past the last picture the movie is black under its sound, as it is exported.
                            if (pastPictures) Box(Modifier.matchParentSize().background(Color.Black))
                        }
                    }
                }
                // Full screen the decks are drawn there alone, with the titles and subtitles over them.
                if (fullPreview) FullPreview(
                    aspect = canvas?.let { it.first.toFloat() / it.second }, playing = editor.playing, playhead = playhead, duration = duration, speed = reviewSpeed,
                    togglePlay = togglePlay, seek = jump, setSpeed = chooseReviewSpeed,
                    change = { forward -> navigation.destination(playhead, forward) != null },
                    toChange = { forward, effectsOnly -> navigation.destination(playhead, forward, effectsOnly)?.let(jump) },
                    previousBookmark = bookmarks.previous, nextBookmark = bookmarks.next,
                    bookmarkUnder = bookmarks.under != null, toggleBookmark = bookmarks.toggle,
                    bookmarks = bookmarks.times, close = { fullPreview = false },
                ) {
                    pictures()
                    Canvas(Modifier.fillMaxSize()) {
                        drawIntoCanvas { target ->
                            titlePainter.draw(target.nativeCanvas, size.width, size.height, shownTitles())
                            captionLook?.let { captionLayout?.draw(target.nativeCanvas, size.width, size.height, playhead, it) }
                        }
                    }
                } else pictures()
                // While a title is being worked on, a drag on the picture moves it and a pinch resizes it.
                val work by rememberUpdatedState(titling)
                var dragged by remember { mutableStateOf<Offset?>(null) } // where the drag is, before snapping to the middle
                val titleMoving = if (titling == null && imaging == null) Modifier else Modifier.pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val now = work ?: return@detectTransformGestures
                        fun snapped(value: Float) = if (abs(value - 0.5f) < 0.015f) 0.5 else value.toDouble()
                        val from = dragged?.takeIf { snapped(it.x) == now.title.x && snapped(it.y) == now.title.y } ?: Offset(now.title.x.toFloat(), now.title.y.toFloat())
                        val to = Offset((from.x + pan.x / size.width).coerceIn(0f, 1f), (from.y + pan.y / size.height).coerceIn(0f, 1f))
                        dragged = to
                        titling = now.copy(title = now.title.copy(x = snapped(to.x), y = snapped(to.y), size = (now.title.size * zoom).coerceIn(0.02, 0.3)))
                    }
                }
                // While a split screen is being worked on, a drag on a half pans its picture, a pinch zooms it and a double tap resets it.
                val shaping by rememberUpdatedState(transitioning)
                val framing = if (transitioning?.settings?.style != TransitionStyle.Split) Modifier else {
                    fun framed(at: Offset, width: Int, height: Int, change: (TransitionFraming, FrameSize, FrameSize) -> TransitionFraming) {
                        val now = shaping ?: return
                        val settings = now.settings
                        val second = if (settings.axis == TransitionAxis.Horizontal) at.x >= width * settings.divider else at.y >= height * settings.divider
                        // At an opening and at a close one half is a color, with nothing to frame.
                        val sides = TimelineEditing.layout(clips).join(now.join)
                        val clip = (if (second) sides?.incoming else sides?.outgoing) ?: return
                        if (clip !in clips.indices) return
                        val frame = FrameSize(width.toDouble(), height.toDouble())
                        val halves = TransitionGeometry.splitRects(settings, frame)
                        val next = change(if (second) settings.second else settings.first, content(clip, (playhead - plan.pictures[clip].start).coerceIn(0.0, plan.pictures[clip].duration), frame).size, (if (second) halves.second else halves.first).size)
                        transitioning = now.changed(if (second) settings.copy(second = next) else settings.copy(first = next))
                    }
                    Modifier.pointerInput(Unit) {
                        detectTransformGestures { centroid, pan, zoom, _ ->
                            framed(centroid, size.width, size.height) { framing, source, viewport ->
                                // As the original moves it: by the finger's travel in the clip's own pixels, kept inside the clip.
                                val scale = viewport.width / maxOf(1.0, framing.crop(source, viewport).width)
                                val moved = framing.copy(
                                    x = (framing.x - pan.x / maxOf(1.0, scale * source.width)).coerceIn(0.0, 1.0),
                                    y = (framing.y - pan.y / maxOf(1.0, scale * source.height)).coerceIn(0.0, 1.0),
                                    zoom = (framing.zoom * zoom).coerceIn(1.0, 4.0),
                                )
                                val kept = moved.crop(source, viewport)
                                moved.copy(x = (kept.midX / source.width).coerceIn(0.0, 1.0), y = (kept.midY / source.height).coerceIn(0.0, 1.0))
                            }
                        }
                    }.pointerInput(Unit) {
                        detectTapGestures(onDoubleTap = { at -> framed(at, size.width, size.height) { _, _, _ -> TransitionFraming() } })
                    }
                }
                // The Video effects tool keeps the touches on the picture to itself. The Crop tool frames on its own view, CropFrameView.
                val reframing = if (effecting == null) Modifier else Modifier.pointerInput(Unit) {
                    cropGestures(viewport = { null }, crop = { CropSettings() }, change = {})
                }
                // With the Subtitles tool open, a drag or a pinch on the captions places them (SubtitlePlacing.kt).
                // Whether a caption shows at the playhead, derived so that a scrub composes the editor again only when that changes.
                val captionShown by remember(captionLayout) { derivedStateOf { captionLayout?.let { SubtitleEditing.active(it.cues, playhead).isNotEmpty() } == true } }
                val placing by rememberUpdatedState(subtitling?.subtitles?.let { look -> captionLayout?.takeIf { captionShown }?.let { SubtitlePlacing(it.placement, look) } })
                var guiding by remember { mutableStateOf(false) }
                val placeCaptions = if (subtitling == null) Modifier else Modifier.subtitlePlacing({ placing }, { next -> editor.pause(); subtitling?.let { SubtitleEditing.restyle(it, next) }?.let { subtitling = it } }, { guiding = it }, subtitlePlacingActions())
                // Otherwise a tap on the picture plays or pauses, as in the original (EditorView.swift:449).
                val toggle by rememberUpdatedState(togglePlay)
                val cancelPending by rememberUpdatedState(cancelPendingPlay)
                val tapLabel = stringResource(if (editor.playing) R.string.editor_pause else R.string.common_play)
                // A long press copies the edited frame (A/FrameCopy.kt, EditorView.swift:1946-1952, 2044-2048).
                val copyLabel = stringResource(R.string.frame_copy_action)
                val copyFrame by rememberUpdatedState({ if (app.takes.core.FrameCopy.enabled(fullPreview, effecting != null, false, duration)) frameCopy.copy(project, store, playhead, duration) })
                val tapping = if (titling != null || imaging != null || transitioning?.settings?.style == TransitionStyle.Split || cropping != null || effecting != null || placementWork != null || clips.isEmpty()) Modifier
                else Modifier.pointerInput(Unit) { detectTapGestures(onTap = { cancelPending(); toggle() }, onLongPress = { copyFrame() }) }
                    .semantics { onClick(tapLabel) { cancelPending(); toggle(); true }; customActions = listOf(CustomAccessibilityAction(copyLabel) { copyFrame(); true }) }
                // In a layer of its own: the titles are drawn again at every frame of a scrub, and nothing around them is.
                Canvas(Modifier.fillMaxSize().then(titleMoving).then(framing).then(reframing).then(placeCaptions).then(tapping).graphicsLayer()) {
                    if (sampling) return@Canvas
                    if (guiding) placing?.let { subtitleGuide(it) }
                    drawIntoCanvas { target ->
                        titlePainter.draw(target.nativeCanvas, size.width, size.height, shownTitles())
                        captionLook?.let { captionLayout?.draw(target.nativeCanvas, size.width, size.height, playhead, it) }
                    }
                }
                imaging?.let { work -> ImageGestures(work, { imaging = it }) }
                // With Placement open, the pictures as they will be placed, and the gestures that place them.
                placementWork?.let { work ->
                    PlacementOverlay(
                        work, edit, files, { playhead }, editor.playing,
                        change = { next -> placementWork = placementWork?.copy(draft = next) },
                        settle = { placementWork?.let { now -> placementShown = now.draft.applied(now.timeline).toEdit(saved.captureBase) } },
                    )
                }
                // The Kaleidoscope's guide on the picture while its controls are open, laid as the deck lays the clip.
                effecting?.let { work ->
                    val deck = shownClips.indexOfFirst { shown -> shown != null && shown.first.sourceID == work.piece(playhead)?.clip?.sourceID }
                    KaleidoscopeOverlay(work, { playhead }, { w, h -> deckFrames.getOrNull(deck)?.invoke(FrameSize(w.toDouble(), h.toDouble()))?.layer }) { effecting = it }
                    // A colour picked from the picture, the player paused. VideoEffectsEditor.swift:865-880.
                    if (work.picking != null) {
                        LaunchedEffect(Unit) { editor.pause() }
                        val players = if (layers != null) editor.lanes else editor.decks
                        EffectColorPick(work, { playhead }, { at, w, h ->
                            EffectColorSampling.sample(players.getOrNull(deck), deckFrames.getOrNull(deck)?.invoke(FrameSize(w.toDouble(), h.toDouble()))?.layer, at, w, h, deckColors.getOrNull(deck)?.takeIf { it.second == null }?.first)
                        }) { effecting = it }
                    }
                }
            }
            // A tool's preview says how much it is magnified, as the original's (EditorView.swift:1526, 1541).
            InspectionReset(inspection, named = coloring != null || pacing != null || pausing != null || transitioning != null || stabilizing != null, Modifier.align(Alignment.BottomEnd))
            cleaningProgress?.let { CleaningProgress(it, Modifier.align(Alignment.Center)) }
            FrameCopyFeedback(frameCopy, Modifier.align(Alignment.Center))
            if (clips.isEmpty()) Text(stringResource(R.string.editor_timeline_empty), color = Muted)
            // The Crop tool's workspace has its own controls under the picture, as the original's (CropEditor.swift:382-409).
            else if (cropping == null) {
                // While a colour is picked from the picture, the bar saying what to tap in its place.
                effecting?.takeIf { it.picking != null }?.let { work -> EffectPickBar(work, { playhead }, { effecting = it }, Modifier.align(Alignment.BottomCenter)) }
                    ?: ReviewSpeed(reviewSpeed, reviewSpeedsOpen, Modifier.align(Alignment.BottomStart).padding(8.dp), toggle = { reviewSpeedsOpen = !reviewSpeedsOpen }, choose = chooseReviewSpeed)
                val fullLabel = stringResource(R.string.full_preview_open)
                IconButton(
                    onClick = { cancelPendingPlay(); fullPreview = true }, Modifier.align(Alignment.TopEnd).semantics { contentDescription = fullLabel },
                    enabled = titling == null && imaging == null && transitioning == null && cropping == null && effecting == null && subtitling == null && auditioning == null && moving == null && placementWork == null,
                ) { Icon(Icons.Filled.OpenInFull, null, tint = Color.White) }
            }
            // The Crop tool's Frame: the footage around the frame being cropped, over the preview (CropEditor.swift:365-367).
            cropping?.takeIf { !it.reviewing }?.let { work ->
                CropFrameView(
                    work, { playhead }, files, sizes, canvas?.let { FrameSize(it.first.toDouble(), it.second.toDouble()) },
                    grade = cropGrade, change = { next -> cropping?.let { now -> cropping = now.copy(draft = now.draft.adjusted(next)) } },
                    modifier = Modifier.matchParentSize(),
                )
            }
        }
        Column(Modifier.layoutId(EditorSlot.Transport)) {
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 4.dp), Arrangement.SpaceBetween, Alignment.CenterVertically) {
            // Measured after the buttons, so at a large font size the time goes on two lines rather than they shrink.
            PlayheadTime({ picker.browse?.takeIf { picker.picking } ?: playhead }, duration, Modifier.weight(1f, fill = false))
            val tight = PaddingValues(horizontal = 6.dp)
            // As the original's transport: the bookmarks in one menu, and on either side of Play the previous and the
            // next change, which a tap takes to the nearest cut or change of treatment and a hold to the nearest change only.
            val toChange = { forward: Boolean, effectsOnly: Boolean -> navigation.destination(playhead, forward, effectsOnly)?.let(jump); Unit }
            Row(verticalAlignment = Alignment.CenterVertically) {
                EditorBookmarks(bookmarks, { playhead }, bookmarksOpen, open = { editor.pause(); bookmarksOpen = it }, go = jump, frame = { time ->
                    // The picture in front at the bookmark, at the second of its recording shown there (EditorView.swift:1269-1273).
                    TrackEditState.locate(saved, time)?.let { at -> saved.clips[at.index].let { clip -> files[clip.sourceID]?.let { it to clip.sourceTime(at.offset) } } }
                })
                ChangeButton(forward = false, enabled = changeBack) { toChange(false, it) }
            }
            val reviewLabel = stringResource(R.string.editor_quick_review)
            TextButton(
                onClick = playTapped,
                modifier = Modifier.semantics { customActions = listOf(CustomAccessibilityAction(reviewLabel) { quickReview(); true }) },
                enabled = clips.isNotEmpty(), contentPadding = tight,
            ) {
                val pausing = editor.playing || pendingPlay != null
                Icon(if (pausing) Icons.Filled.Pause else Icons.Filled.PlayArrow, stringResource(if (editor.playing) R.string.editor_pause else R.string.common_play), Modifier.size(32.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                ChangeButton(forward = true, enabled = changeOn) { toChange(true, it) }
                // The original's span menu, with a step in and out for those who cannot pinch.
                ZoomMenu(
                    TimelineZoom.span(scale.toDouble(), timelineWidth, duration),
                    choose = { zoomTo(TimelineZoom.scale(it, timelineWidth, duration)) },
                    step = { by -> zoomTo(scale * if (by > 0) 1.5 else 1 / 1.5) },
                )
            }
        }
        }
        // A level being chosen by dragging a waveform up or down: the original's quick volume (EditorTimeline.swift:609-687).
        val leveled = leveling
        val levelChanged = stringResource(R.string.sound_level_changed)
        val trimmedSound = stringResource(R.string.sound_trimmed)
        val trimExtended = stringResource(R.string.sound_trim_extended)
        val levelGesture = LevelGesture(
            begin = begin@{ clip, sound, time ->
                if (subtitling != null || titling != null || imaging != null || transitioning != null || cropping != null || effecting != null || trim != null || moving != null || placementWork != null) return@begin false
                // The marked range or the whole selection when the finger goes down inside it; else the one waveform under it,
                // which becomes what is selected (EditorTimeline.swift:617-625).
                val range = marks.range?.takeIf { time >= it.start && time < it.end }
                val aimed = marks.rangeTargets
                val ranged = toolScope.takeIf { range != null && (clip != null && aimed?.clips?.contains(clip) != false || sound != null && aimed?.audio?.contains(sound) != false) }
                val selected = marks.range == null && marks.start == null && (clip != null && clip in marks.selected.clips || sound != null && sound in marks.selected.audio)
                val base = ranged?.state ?: edit
                // In a range, the sounds on the audio tracks in it too, as the original's range holds every lane in it.
                val rangeSounds = if (ranged == null || range == null) emptyList() else edit.audio.orEmpty().filter { aimed?.audio?.contains(it.id) != false && it.start < range.end && it.end > range.start }.map { it.id }
                val targets = when {
                    ranged != null -> soundTargets(base, ranged.clips, emptyList(), { "" }) { "" } + soundTargets(edit, emptyList(), rangeSounds, { "" }) { "" }
                    selected -> soundTargets(base, marks.selected.clips, marks.selected.audio, { "" }) { "" }
                    else -> soundTargets(base, listOfNotNull(clip), listOfNotNull(sound), { "" }) { "" }
                }
                if (targets.isEmpty()) return@begin false
                if (ranged == null && !selected) marks = marks.selecting(clip, sound)
                view.performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY)
                val adjustment = AudioGainDrag.begin(targets.map { it.audio.volumeDB })
                leveling = if (ranged == null || range == null) Leveling(base, targets, adjustment) else {
                    // A range: its sounds cut at its two ends and given the level, the pieces selected afterwards (EditorView.swift:964-976).
                    val clipsAimed = edit.clips.map { it.id }.filter { aimed?.clips?.contains(it) != false }
                    val selection = soundSelection(edit, clipsAimed, rangeSounds, EditInterval.of(range.start, range.end))
                    Leveling(base, targets, adjustment, applied = { level ->
                        var picked: TimelineSelection? = null
                        withTimeline(edit) { timeline -> TrackAudio.settingGain(timeline, level, selection)?.also { picked = it.selection }?.timeline ?: timeline }?.let { next ->
                            val chosen = picked ?: TimelineSelection()
                            Leveled(next, EditTargets(next.clips.map { it.id }.filter { it in chosen.video }.toSet(), next.audio.orEmpty().map { it.id }.filter { TrackSequenceView.soundID(next, it) in chosen.audio }.toSet()))
                        }
                    })
                }
                // How far the level can go, for the warning beside the finger: measured while the drag goes on.
                levelMeasuring.set(scope.launch {
                    val measured = try { Headroom.measure(base, files, soundFolder, targets.map { it.id }.toSet(), targets.minOf { it.start }..targets.maxOf { it.end }) } catch (stopped: kotlinx.coroutines.CancellationException) { throw stopped } catch (problem: Exception) { null }
                    leveling?.let { if (it.targets === targets) leveling = it.copy(headroom = measured) }
                })
                true
            },
            drag = { up, sideways, at, height ->
                leveling?.let { current ->
                    val next = current.adjustment.updated(up)
                    if (next.value != current.adjustment.value) view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
                    val now = current.copy(adjustment = next, cancelling = AudioGainDrag.cancels(sideways), at = at, height = height)
                    leveling = now
                    // The preview's mix follows the finger, the movie playing on (EditorTimeline.swift:662-670).
                    if (now.tried != current.tried) soundTrial = now.heard()
                }
            },
            rest = {
                // Resting against the top or the bottom of the screen, the level keeps stepping.
                leveling?.takeIf { !it.cancelling }?.let { current ->
                    val density = view.resources.displayMetrics.density
                    @Suppress("DEPRECATION") val insets = view.rootWindowInsets
                    @Suppress("DEPRECATION") val top = (insets?.systemWindowInsetTop ?: 0) / density
                    @Suppress("DEPRECATION") val bottom = (view.rootView.height - (insets?.systemWindowInsetBottom ?: 0)) / density
                    val delta = AudioGainDrag.edgeStep(current.height, top.toDouble(), bottom.toDouble())
                    if (delta != 0.0) {
                        val now = current.copy(adjustment = current.adjustment.steppedAtEdge(delta))
                        leveling = now
                        if (now.tried != current.tried) soundTrial = now.heard()
                    }
                }
            },
            end = { lifted ->
                levelMeasuring.get()?.cancel()
                leveling?.let { current ->
                    leveling = null
                    soundTrial = null
                    current.adjustment.committed(cancelled = !lifted || current.cancelling)?.let { level ->
                        current.applied(level)?.let { next ->
                            // Released, the level is kept and the movie plays on, as the original resumes its preview (Tests/EditorUITests.swift:2611-2623).
                            if (editor.playing) resumeSpeed = reviewSpeed
                            commit(next.state, playhead)
                            // As in the original, what was changed is what is selected afterwards.
                            marks = RangeMarks(selected = next.selected)
                            feedback = levelChanged.format(levelLabel(level))
                        }
                    }
                }
            },
            readout = leveled?.readout(stringResource(R.string.sound_level_mixed), stringResource(R.string.common_cancel)),
        )
        // While Move is on the timeline draws the draft as it is under the finger; off a row of clips, on rows of pictures.
        val session = moving
        val live = remember(session?.draft) { session?.draft?.toEdit(saved.captureBase) }
        val rows = remember(live, trimmed ?: edit) {
            if (session != null && live != null) TimelineRows.of(live, session.draft, session.moving.video, session.ghost) else TimelineRows.of(trimmed ?: edit)
        }
        // The sounds of their own on rows of their own, from the timeline, and the pictures whose sound was unlinked into one of them.
        val drawnEdit = live ?: trimmed ?: edit
        val soundRows = remember(drawnEdit) { TrackComponents.soundRows(drawnEdit) }
        val soundless = remember(drawnEdit) { TrackComponents.soundless(drawnEdit.toTimeline()) }
        val movingSounds = remember(drawnEdit, session?.moving) { session?.let { TrackComponents.targets(drawnEdit, it.moving).audio }.orEmpty() }
        // Where the footage of each clip would begin, which its thumbnails keep to through a split or a move (YouRec/EditorTimeline.swift:1298 at 57e5d91).
        val filmOrigins = remember(drawnEdit) { (drawnEdit.layered ?: drawnEdit.toTimeline()).video.associate { it.id to (it.start - it.localOrigin).seconds } }
        // The thumbnails of the picture as edited, kept by what they draw (YouRec/Filmstrip.swift:95-275 at 57e5d91), in
        // the movie's own frame whatever a tool frames into while it is open.
        val filmFrames = remember(folder) { FilmstripFrames(context, folder) }
        DisposableEffect(filmFrames) { onDispose { filmFrames.close() } }
        val filmCanvas = (saved.outputSize ?: originalShape)?.let { it.width.roundToInt() to it.height.roundToInt() }
        filmFrames.setting = filmCanvas?.let { shape ->
            FilmstripSetting(files, sizes, project.sources.associateBy { it.id }, logProfiles, shape, movieRate)
        }
        val filmstrip = remember(drawnEdit, filmFrames) { filmFrames.view(drawnEdit, drawnEdit.layered ?: drawnEdit.toTimeline()) }.takeIf { filmCanvas != null }
        // How linked groups are stitched on the timeline, its pictures on their rows and its sounds on their tracks (YouRec/EditorTimeline.swift:406 at 57e5d91).
        val linkLayout = remember(drawnEdit, rows, soundRows, session != null) {
            if (session != null) null
            else TimelineLinkLayout.drawn(drawnEdit, drawnEdit.clips.mapIndexed { index, clip -> clip.id to (rows?.rows?.getOrNull(index) ?: 0) }.toMap(), soundRows.items)
        }
        // The picked material's start put on a stop, the playhead with it (EditorView.swift:1184-1198).
        // A change of scope, a nudge, a stop or the end of a drag: the draft is the preview's at once.
        val updateMove = { next: TrackMoveSession? -> if (next != null) { moving = next; moveShown = next.draft.toEdit(saved.captureBase) } }
        val placeStop = { time: EditTime ->
            moving?.placed(time)?.let { next ->
                updateMove(next)
                picker.picking = false
                jump(time.seconds.coerceIn(0.0, maxOf(duration, next.viewportDuration.seconds)))
            }
            Unit
        }
        val snapFeedback = { before: TrackMoveSession, after: TrackMoveSession ->
            if (after.snap != null && after.snap != before.snap) view.performHapticFeedback(android.view.HapticFeedbackConstants.CLOCK_TICK)
        }
        val addSites = remember(edit) { AddSite.of(edit) }
        val markedView by remember(marks) { derivedStateOf { MarkedView.of(marks, playhead) } }
        // In landscape the timeline keeps the original's 164 points and scrolls up and down past them (EditorView.swift:376).
        Column(Modifier.layoutId(EditorSlot.Timeline).then(if (landscape) Modifier.heightIn(max = 164.dp).verticalScroll(timelineRows) else Modifier)) {
        Timeline(
            live?.clips ?: leveled?.shown(shown) ?: shown, files, leveled?.takeIf { live == null }?.shownSounds(soundRows.items) ?: soundRows.items, names,
            // A tap picks one item, or lets go of it when it is all that is picked; a long press adds it or takes it out.
            select = { clip, audio ->
                if (subtitling == null && titling == null && imaging == null && transitioning == null && cropping == null && effecting == null && moving == null && placementWork == null) {
                    val one = EditTargets(setOfNotNull(clip), setOfNotNull(audio))
                    marks = if (marks.range == null && marks.start == null && marks.selected == one) marks.cleared() else marks.selecting(clip, audio)
                }
            },
            toggle = { clip, audio ->
                if (subtitling == null && titling == null && imaging == null && transitioning == null && cropping == null && effecting == null && moving == null && placementWork == null) {
                    editor.pause()
                    marks = if (clip != null) marks.togglingClip(clip) else if (audio != null) marks.togglingAudio(audio) else marks
                }
            },
            // A tap beside the clips and sounds goes there and lets go of everything; above them it only goes there.
            seek = { time, deselect ->
                if (subtitling == null && titling == null && imaging == null && transitioning == null && cropping == null && effecting == null && moving == null && placementWork == null) {
                    if (deselect) marks = marks.selecting()
                    jump(time.coerceIn(0.0, duration))
                }
            },
            // A title is opened from its bar, on the piece the bar is on. The picture goes to where that piece shows it.
            openTitle = { index, title ->
                val clip = clips.getOrNull(index)
                if (clip != null && subtitling == null && titling == null && imaging == null && transitioning == null && cropping == null && effecting == null && moving == null && placementWork == null && trim == null) {
                    editor.pause()
                    TimelineEditing.titleRange(clips, index, title)?.let { range ->
                        jump(titleOpening(edit, title, range, clip.id).coerceIn(0.0, duration))
                        titling = Titling(title, range, clip.id, title, range)
                    }
                }
            },
            // The clip being trimmed where the draft has it: an outward trim over a neighbour makes the draft one of rows, in another order.
            trim?.let { draft -> shown.indexOfFirst { it.id == clips.getOrNull(draft.index)?.id }.takeIf { it >= 0 } ?: draft.index } ?: located,
            trim?.let { draft -> shown.indexOfFirst { it.id == clips.getOrNull(draft.index)?.id }.takeIf { it >= 0 }?.let { draft.copy(index = it) } ?: draft }, pixelsPerSecond,
            // A leading trim of a row of clips keeps what follows still while the draft closes up; a draft of rows has every picture at its own place.
            shift = trim?.takeIf { it.leading && trimmed?.isSequence != false }?.let { ((it.clip.start - clips[it.index].start) * pixelsPerSecond).toFloat() } ?: 0f,
            scroll = scroll, touched = { editor.pause() },
            // A picture is opened from its bar, on the piece the bar is on, as a title is.
            openImage = { index, image ->
                if (subtitling == null && titling == null && imaging == null && transitioning == null && cropping == null && effecting == null && moving == null && placementWork == null && trim == null) {
                    editor.pause()
                    Imaging.opening(clips, index, image)?.let { work ->
                        if (playhead < work.range.start || playhead >= work.range.endInclusive) jump(work.range.start.coerceIn(0.0, duration))
                        imaging = work
                    }
                }
            },
            // A tap on the name of a transition puts the playhead on its join, where the row below offers it, as in the original.
            focusTransition = { time ->
                if (subtitling == null && titling == null && imaging == null && transitioning == null && cropping == null && effecting == null && moving == null && placementWork == null) {
                    marks = marks.selecting()
                    jump(time.coerceIn(0.0, duration))
                }
            },
            beginTrim = { leading -> if (subtitling == null && titling == null && imaging == null && transitioning == null && cropping == null && effecting == null && moving == null && placementWork == null) located?.let { trim = Trim(it, leading, clips[it]) } },
            dragTrim = dragTrim, endTrim = endTrim,
            // A range still open runs to the playhead. Nothing is marked on a timeline a tool is redrawing.
            marked = if (transitioning == null && trim == null && auditioning == null && moving == null) markedView else null,
            level = levelGesture,
            pinch = { factor -> if (factor == null) pinchStart = scale.toDouble() else zoomTo(TimelineZoom.pinched(pinchStart, factor.toDouble(), timelineWidth, duration)) },
            rows = rows,
            soundRows = soundRows.count, syncOffsets = soundRows.offsets, soundless = soundless, movingSounds = movingSounds,
            // While moving, to the end of the draft or of a stop chosen beyond it (EditorTimeline.swift:24).
            length = maxOf(duration, session?.viewportDuration?.seconds ?: 0.0),
            boundaries = session?.takeIf { picker.picking }?.boundaries?.times,
            // The add buttons, while nothing else is under way (EditorTimeline.swift:318-320).
            addSites = addSites.takeIf { subtitling == null && titling == null && imaging == null && transitioning == null && cropping == null && effecting == null && moving == null && placementWork == null && trim == null && auditioning == null },
            addVideo = { site -> cancelPendingPlay(); editor.pause(); addSite = site; adding = true },
            bookmarks = bookmarks.times, openBookmarks = { editor.pause(); bookmarksOpen = true },
            // A sound selected by itself is trimmed by its handles, inwards a deletion and outwards a reveal (EditorView.swift:1241-1258).
            trimSound = if (subtitling == null && titling == null && imaging == null && transitioning == null && cropping == null && effecting == null && moving == null && placementWork == null && trim == null && auditioning == null) { id, leading, seconds ->
                sounds.firstOrNull { it.id == id }?.let { item ->
                    TimelineEditing.trimAudioEdge(edit, id, leading, seconds, durations[item.sourceID] ?: item.sourceEnd)?.let { next ->
                        commit(next, playhead)
                        feedback = if (if (leading) seconds < 0 else seconds > 0) trimExtended else trimmedSound
                    }
                }
            } else null,
            // The handles of an effect's range: each frame they move to is shown paused (YouRec/EditorView.swift:1156-1164).
            effectRange = effectRange?.let { draft ->
                EffectRangeHandles(draft.timing.range.start, draft.timing.range.endInclusive, toolTint(draft.region.tool)) { edge, time ->
                    effectRange?.let { now ->
                        val next = now.setting(edge, time)
                        if (next.timing.range != now.timing.range || now.lastEdge != edge) {
                            effectRange = next
                            val frame = next.timing.previewTime(edge)
                            editor.pause(); playhead = frame; editor.seek(frame)
                        }
                    }
                }
            },
            pickBoundary = { stops -> if (stops.size == 1) placeStop(stops[0]) else if (stops.isNotEmpty()) picker.nearby = stops },
            links = linkLayout, origins = filmOrigins, filmstrip = filmstrip,
            moveDrag = session?.takeIf { !picker.picking }?.let {
                MoveDrag(
                    drag = { seconds -> moving?.let { now -> val next = now.dragged(seconds, snap.on, scale.toDouble()); snapFeedback(now, next); moving = next } },
                    end = { updateMove(moving?.dragEnded()) },
                    cancel = { updateMove(moving?.dragCancelled()?.dragEnded()) },
                )
            },
        )
        // The badges of Enhance audio and Censor, under the timeline and scrolling with it.
        AudioToolBadges(timeline, scroll, pixelsPerSecond) { badge -> audioTool = badge.kind to AudioToolWork.of(edit, badge, soundSelection(edit, marks.selected.clips, marks.selected.audio, marks.range?.let { EditInterval.of(it.start, it.end) })).ranged(badge.kind, duration) }
        }
        val framing = cropping
        // Once the edit holds the Freeze Frame just made, the tool opens on its controls.
        LaunchedEffect(edit, frozenEffect) {
            val id = frozenEffect ?: return@LaunchedEffect
            val hold = edit.clips.firstOrNull { clip -> clip.videoEffects.orEmpty().any { it.id == id } } ?: return@LaunchedEffect
            frozenEffect = null
            effecting = EffectsWork.opening(edit, null, hold).copy(selected = id, page = EffectsPage.Inspector)
        }
        val effectsWork = effecting
        val placed = placementWork
        val movedDone = stringResource(R.string.move_done)
        val moveCancelled = stringResource(R.string.move_cancelled)
        val moveStale = stringResource(R.string.move_stale)
        // Cancel puts back the playhead and the scale Move began with. EditorView.swift:1224-1239.
        val endMove = { applying: Boolean ->
            moving?.let { now ->
                moving = null
                moveShown = null
                picker.reset()
                val outcome = if (applying) now.done(saved.toTimeline()) else null
                when (outcome) {
                    // The playhead stays where the stops and the edge scrolling took it, which the timeline shows.
                    is TrackMoveSession.Outcome.Moved -> { commit(outcome.timeline.toEdit(saved.captureBase), playhead); marks = marks.cleared(); feedback = movedDone }
                    TrackMoveSession.Outcome.Unchanged -> feedback = null
                    TrackMoveSession.Outcome.Stale -> feedback = moveStale
                    null -> { scale = now.scale.toFloat(); jump(now.playhead); feedback = moveCancelled }
                }
            }
            Unit
        }
        // The project changed under the session (it cannot be undone meanwhile, but a take may arrive): it ends, as in the original.
        LaunchedEffect(saved) { moving?.let { if (!it.isCurrent(saved.toTimeline())) { moving = null; moveShown = null; feedback = moveStale } } }
        if (session != null) {
            Box(Modifier.layoutId(EditorSlot.Tools).then(if (landscape) Modifier.verticalScroll(toolRows) else Modifier)) {
                MoveControls(session, picker, update = updateMove, place = placeStop, pause = { cancelPendingPlay(); editor.pause() }, end = endMove)
            }
        } else if (placed != null) {
            val applied = stringResource(R.string.placement_applied)
            val removedNote = stringResource(R.string.placement_removed)
            LaunchedEffect(saved) { if (placementWork?.timeline != saved.layered) { placementWork = null; placementShown = null } }
            PlacementPanel(
                placed, edit, { playhead }, editor.playing, change = { placementWork = placed.copy(draft = it); placementShown = it.applied(placed.timeline).toEdit(saved.captureBase) },
                seek = jump, play = { from, until -> auditionEnd = until.takeIf { it < duration - 0.0005 }; playhead = from; editor.play(from, reviewSpeed) }, pause = { auditionEnd = null; editor.pause() },
                apply = {
                    val next = placed.draft.applied(placed.timeline)
                    placementWork = null
                    placementShown = null
                    if (next != placed.timeline) { commit(next.toEdit(saved.captureBase), playhead); feedback = applied }
                },
                remove = {
                    val next = placed.draft.removed(placed.timeline)
                    placementWork = null
                    placementShown = null
                    if (next != placed.timeline) { commit(next.toEdit(saved.captureBase), playhead); feedback = removedNote }
                },
                cancel = { placementWork = null; placementShown = null },
                modifier = Modifier.layoutId(EditorSlot.Tools),
            )
        } else if (effectsWork != null) {
            // The tool closes when the edit changes under it, as with Undo.
            LaunchedEffect(edit) { if (effecting?.on?.base != edit) effecting = null }
            val freezeRefused = stringResource(R.string.effects_freeze_refused)
            EffectsPanel(
                effectsWork, { playhead }, change = { effecting = it },
                // One Undo step for everything done in the tool. Effects that change nothing are not saved.
                apply = {
                    val next = effectsWork.applied()
                    effecting = null
                    effectsWork.on.scoped?.let { applyScoped(EditorTool.VideoEffects, it, next, playhead) } ?: commitTool(EditorTool.VideoEffects, next, playhead)
                },
                cancel = { effecting = null },
                modifier = Modifier.layoutId(EditorSlot.Tools), appliesTo = scopedEdit?.title ?: openedOn ?: toolScopeLabel, tools = effectTools,
                // The held frame goes in at the playhead as one Undo step, with what the tool had done so far in the step before it.
                freeze = {
                    val base = effectsWork.applied()?.takeIf { effectsWork.on.scoped == null } ?: edit
                    val made = TimelineEditing.freezing(base, playhead)
                    if (made == null) feedback = freezeRefused else {
                        effecting = null
                        frozenEffect = made.second
                        commit(made.first, playhead)
                    }
                },
            )
        } else if (framing != null) {
            val shape = canvas?.let { FrameSize(it.first.toDouble(), it.second.toDouble()) }
            // The tool closes when the edit changes under it, as with Undo.
            LaunchedEffect(edit) { if (cropping?.on?.base != edit) cropping = null }
            // Parked on an end of the motion, the picture stands where that end shows: the start for A, the peak
            // or the last frame for B. It follows the peak as the timing changes.
            val parked = framing.draft.previewEndpoint
            LaunchedEffect(parked, framing.draft.animation?.timing) {
                framing.parkedAt(playhead)?.coerceIn(0.0, duration)?.let { if (editor.playing || abs(it - playhead) > 0.0005) { auditionEnd = null; jump(it) } }
            }
            // Playing shows the motion run; when it stops, the picture goes back to the end being edited.
            LaunchedEffect(editor.playing) {
                val now = cropping ?: return@LaunchedEffect
                if (editor.playing) { if (now.draft.previewEndpoint != null) cropping = now.copy(draft = now.draft.scrubbed()) }
                else if (now.draft.endpoint != null) cropping = now.copy(draft = now.draft.copy(previewEndpoint = now.draft.endpoint), reviewing = false)
            }
            // The picture stands inside what the tool works on (CropEditor.swift:119).
            LaunchedEffect(framing.on) { framing.on.position(playhead).let { if (abs(it - playhead) > 0.0005) jump(it) } }
            // Until the framing is changed, the controls start from the crop of the clip shown, as the original's
            // frame does each time it is read (CropEditor.swift:274-278).
            val shownPiece by remember(framing.on) { derivedStateOf { framing.on.active(framing.on.position(playhead))?.clip?.id } }
            LaunchedEffect(shownPiece) {
                val now = cropping ?: return@LaunchedEffect
                val piece = now.on.pieces.firstOrNull { it.clip.id == shownPiece } ?: return@LaunchedEffect
                if (!now.draft.framingChanged && !now.draft.animationChanged && now.draft.endpoint == null) {
                    val opened = CropDraft.opening(piece.clip.crop, now.draft.crop.id)
                    if (opened != now.draft) cropping = now.copy(draft = opened)
                }
            }
            // The size of the footage under the playhead, derived so that a scrub composes the editor again only at another clip.
            val cropSource by remember(framing, sizes) { derivedStateOf { framing.on.active(playhead)?.let { sizes[it.clip.sourceID] } } }
            // The tool frames and flips at once: a new crop and a new flip each remember the items they were applied to
            // together, as every tool's edit does in the original (YouRec/EditorView.swift:563; YouRec/VideoTools.swift:705-737).
            val framed = { made: EditState, before: EditState ->
                EffectApplications.remembering(EditorTool.Mirror, EffectApplications.remembering(EditorTool.Crop, made, before), before)
            }
            CropPanel(
                framing, source = cropSource, canvas = shape,
                whole = framing.on.start <= 0.0005 && framing.on.end >= duration - 0.0005,
                change = { cropping = framing.copy(draft = it) },
                reshape = { cropping = framing.reshaped(it) },
                flip = { cropping = framing.flipped(it) },
                apply = { removing ->
                    val next = originalShape?.let { framing.applied(sizes, it, removing) }
                    editor.pause()
                    auditionEnd = null
                    cropping = null
                    val scoped = scopedEdit
                    if (next != null && scoped != null) {
                        // On a part of a crop, what the tool leaves is taken back into the part; the movie's shape changes only
                        // with the whole crop (YouRec/ScopedEffect.swift:300-305 at 57e5d91).
                        scopedEdit = null
                        val made = scoped.operation.applying(next.state.copy(outputSize = next.outputSize), scoped.base)
                        if (made != scoped.base) framed(made, scoped.base).let { store.commit(project.id, it, it.outputSize) }
                    } else if (next != null) {
                        // One Undo step for the framing, the flip and the movie's shape (CropEditor.swift:212-237).
                        if (next.state != framing.on.base) framing.on.scoped?.let { scoped -> marks.rangeTargets?.let { marks = marks.copy(rangeTargets = it.copy(clips = it.clips + scoped.clips)) } }
                        store.commit(project.id, framed(next.state, saved), next.outputSize)
                    }
                },
                cancel = { editor.pause(); auditionEnd = null; cropping = null },
                modifier = Modifier.layoutId(EditorSlot.Tools), appliesTo = scopedEdit?.title ?: openedOn ?: toolScopeLabel, shapeLocked = scopedEdit?.operation?.local == true,
                // The frame at the edge moved, else the playhead kept inside the new range (YouRec/CropEditor.swift:233).
                trim = { edge, time, previewEdge ->
                    val next = framing.trimmed(edge, time)
                    cropping = next
                    next.timing?.let { timing -> jump((if (previewEdge) timing.previewTime(edge) else minOf(timing.previewTime(EditorRangeTiming.Edge.End), maxOf(timing.range.start, playhead))).coerceIn(0.0, duration)) }
                },
                headerModifier = Modifier.layoutId(EditorSlot.ToolHeader), playbackModifier = Modifier.layoutId(EditorSlot.ToolPlayback),
                playhead = { playhead }, playing = editor.playing,
                // Back to the frame stops the preview, as the original's (CropEditor.swift:294-299).
                review = { result -> if (!result) { editor.pause(); auditionEnd = null }; cropping = cropping?.copy(reviewing = result) },
                // Play shows the preview first (CropEditor.swift:321-328).
                togglePlay = { cropping?.let { if (!it.reviewing && !editor.playing) cropping = it.copy(reviewing = true) }; togglePlay() },
                seek = { time ->
                    cropping?.let { if (it.draft.previewEndpoint != null) cropping = it.copy(draft = it.draft.scrubbed()) }
                    auditionEnd = null
                    jump(framing.on.position(time))
                },
            )
        } else if (titling != null) {
            val work = titling!!
            // A new title may go anywhere in the movie; an existing one is worked on inside the clip of the piece that was opened.
            val index = work.clipID?.let { id -> clips.indexOfFirst { it.id == id } }
            val bounds = if (index == null) 0.0..duration else TimelineEditing.clipRange(clips, index)
            if (bounds == null) titling = null else TitlePanel(
                draft = work.title, existing = work.existing,
                change = { next ->
                    // Still on the frame the tool opened on, a new motion moves it to where the title is readable (YouRec/EditorTools.swift:296-305).
                    if (next.motion != work.title.motion && !editor.playing && abs(playhead - titleOpening(edit, work.title, work.range, work.clipID).coerceIn(0.0, duration)) < 1e-5) {
                        jump(titleOpening(edit, next, work.range, work.clipID).coerceIn(0.0, duration))
                    }
                    titling = work.copy(title = next)
                },
                range = work.range, bounds = bounds, setRange = if (scopedEdit != null) null else ({ titling = work.copy(range = it) }),
                replay = { exit, title ->
                    // On the clips as they would be with the title as it is at this moment.
                    val moved = work.copy(title = title).applied(edit)?.clips ?: titled
                    val run = TitleMotionRanges(moved).range(title, work.range.start)
                    val motion = title.motion
                    if (run != null && motion != null && title.hasText) {
                        val window = motion.previewWindow(exit, run.endInclusive - run.start)
                        val from = (run.start + window.start).coerceIn(0.0, duration)
                        val to = (run.start + window.endInclusive).coerceIn(0.0, duration)
                        if (to > from) {
                            auditionEnd = to
                            auditionReturn = null
                            playhead = from
                            editor.play(from)
                        }
                    }
                },
                sample = samplePicture,
                // One undo step for everything done in the tool. A motion that does nothing is not saved.
                done = {
                    val title = work.title.copy(text = work.title.text.trim(), motion = work.title.motion?.takeIf { it.active })
                    titling = null
                    auditionEnd = null
                    commitTool(EditorTool.Text, work.copy(title = title).applied(edit), playhead)
                },
                // From the piece that was opened only; another piece carrying the title keeps it.
                remove = {
                    titling = null
                    auditionEnd = null
                    if (index != null) commitTool(EditorTool.Text, TimelineEditing.removeText(edit, index, work.title.id), playhead)
                },
                cancel = { editor.pause(); auditionEnd = null; titling = null },
                modifier = Modifier.layoutId(EditorSlot.Tools), canvas = canvas,
            )
        } else if (imaging != null) {
            val work = imaging!!
            // A new picture may go anywhere in the movie; an existing one is worked on inside the clip of the piece that was opened.
            val bounds = work.clipID?.let { id -> clips.indexOfFirst { it.id == id }.takeIf { it >= 0 }?.let { TimelineEditing.clipRange(clips, it) } } ?: 0.0..duration
            ImageTool(
                work, { imaging = it }, edit, bounds, { playhead }, editor.playing, jump, store, project.id,
                commit = { commitTool(EditorTool.Image, it, playhead) }, close = { editor.pause(); auditionEnd = null; imaging = null },
                modifier = Modifier.layoutId(EditorSlot.Tools), ranged = scopedEdit == null,
            )
        } else if (transitioning != null) {
            val work = transitioning!!
            val join = TimelineEditing.join(clips, work.join)?.takeIf { it.transition == work.shown.copy(nextClipID = it.transition?.nextClipID) }
            val middle = { TimelineEditing.layout(clips).join(work.join)?.let { if (join != null) it.origin + it.timing.videoDuration / 2 else it.time } ?: playhead }
            // Which end of which clip: an opening and a close keep their number while their clip is not the first or the last.
            val place = TimelineEditing.layout(saved.clips).join(work.join)
            // The picture goes to the middle of the transition whenever its place or its length changes.
            LaunchedEffect(work.join, join?.origin, join?.timing?.videoDuration) { jump(middle().coerceIn(0.0, duration)) }
            // A change of length moves clips and reloads the players, so it waits for the slider to rest.
            LaunchedEffect(work.settings) {
                kotlinx.coroutines.delay(150)
                transitioning = transitioning?.let { if (it.settings == work.settings) it.copy(shown = work.settings) else it }
            }
            TransitionPanel(
                settings = work.settings, existing = work.initial != null, change = { transitioning = work.changed(it) },
                index = work.join, count = saved.clips.size, edge = place?.edge ?: 0, join = join,
                maximum = TimelineEditing.joinMaximum(saved.clips, work.join), projectDuration = duration,
                // Against the timeline as saved, as the original's note reads: an existing transition opens unchanged, a new one against the straight cut.
                lengthChange = duration - (if (work.initial != null) saved else TimelineEditing.setJoin(saved, work.join, null) ?: saved).duration,
                audioMaximum = TransitionDefaults.audioMaximum(clips.maxOfOrNull { it.duration }),
                framesPerSecond = TimelineEditing.layout(clips).join(work.join)?.let(frames) ?: TransitionScene.FRAMES_PER_SECOND,
                playing = editor.playing,
                play = {
                    if (editor.playing) { auditionEnd = null; editor.pause() } else join?.let {
                        // A little of each clip around it, as the original plays it: to one frame before the end, and then back to the start.
                        val from = (it.range.start - 0.65).coerceAtLeast(0.0)
                        auditionEnd = ((it.range.endInclusive + 0.65).coerceAtMost(duration) - PauseDetector.FRAME).coerceAtLeast(from)
                        auditionReturn = from
                        playhead = from
                        editor.play(from)
                    }
                },
                // To another join only while nothing here would be lost.
                step = { by -> if (work.settings == (work.initial ?: work.fresh)) transitioning = Transitioning.at(saved, work.join + by, canvas) },
                apply = {
                    val next = drafted(saved, work.join, work.settings)
                    val time = middle()
                    transitioning = null
                    auditionEnd = null
                    if (next != saved) commit(next, time.coerceIn(0.0, next.duration)) else editor.pause()
                },
                remove = {
                    val next = TimelineEditing.setJoin(saved, work.join, null)
                    transitioning = null
                    auditionEnd = null
                    commit(next, next?.let { TimelineEditing.layout(it.clips).join(work.join)?.time ?: place?.time?.coerceAtMost(it.duration) } ?: playhead)
                },
                cancel = { editor.pause(); auditionEnd = null; transitioning = null },
                modifier = Modifier.layoutId(EditorSlot.Tools),
            )
        } else if (stabilizing != null) {
            val work = stabilizing!!
            // An edit made meanwhile, such as a take that arrives, ends the tool.
            LaunchedEffect(saved) { if (work.from != saved) stabilizing = null }
            StabilizePanel(
                work, stabilization, project.sources.associateBy { it.id }, folder,
                // One undo step for the whole tool; the playhead stays where it is.
                apply = { next ->
                    stabilizing = null
                    val scoped = work.scope
                    if (next != null) { if (scoped != null) applyScoped(EditorTool.Stabilize, scoped, next, playhead) else commitTool(EditorTool.Stabilize, next, playhead) }
                },
                cancel = { stabilizing = null },
                modifier = Modifier.layoutId(EditorSlot.Tools),
            )
        } else if (pausing != null) {
            val work = pausing!!
            // An edit made meanwhile, such as a take that arrives, ends the tool.
            LaunchedEffect(saved) { if (work.from != saved) pausing = null }
            val done = { next: EditState ->
                editor.pause()
                auditionEnd = null
                auditionReturn = null
                pausing = null
                val scoped = toolScope
                // One undo step for the whole tool; the playhead stays where it is in the edit.
                if (next != saved) {
                    val time = playhead.coerceIn(0.0, next.duration)
                    if (scoped != null && work.label != null) applyScoped(EditorTool.Pauses, scoped, next, time) else commitTool(EditorTool.Pauses, next, time)
                }
            }
            PausesPanel(
                work, files, playing = editor.playing,
                seek = { jump(it.coerceIn(0.0, duration)) },
                listen = { range ->
                    editor.pause()
                    auditionReturn = playhead
                    auditionEnd = range.endInclusive
                    playhead = range.start
                    editor.play(range.start)
                },
                stop = {
                    editor.pause()
                    auditionEnd = null
                    auditionReturn?.let { auditionReturn = null; jump(it) }
                },
                apply = done, remove = done,
                cancel = { editor.pause(); auditionEnd = null; auditionReturn = null; pausing = null },
                modifier = Modifier.layoutId(EditorSlot.Tools),
            )
        } else if (coloring != null) {
            val work = coloring!!
            // An edit made meanwhile, such as a take that arrives, ends the tool.
            LaunchedEffect(saved) { if (work.from != saved) coloring = null }
            // Parked on an end of the grade's motion, the picture stands where that end shows, following the peak as the
            // timing changes; playing shows the motion run, and stopping goes back to the end being edited (EditorTools.swift:278-310).
            LaunchedEffect(work.draft.previewEndpoint, work.draft.animation?.timing) {
                work.parkedAt(playhead)?.coerceIn(0.0, duration)?.let { if (editor.playing || abs(it - playhead) > 0.0005) { auditionEnd = null; jump(it) } }
            }
            LaunchedEffect(editor.playing) { work.draft = if (editor.playing) work.draft.scrubbed() else work.draft.stopped() }
            val done = { next: EditState ->
                editor.pause()
                coloring = null
                // One undo step for the whole tool; with a range, the cuts at its ends only when something changed.
                if (next != work.base) work.scoped?.let { applyScoped(EditorTool.Color, it, next, playhead) } ?: commitTool(EditorTool.Color, next, playhead)
            }
            ColorPanel(
                work, folder, importLut = { uri -> store.importLut(project.id, uri) },
                apply = { done(work.applied()) }, remove = { done(work.applied(removing = true)) },
                cancel = { editor.pause(); coloring = null },
                modifier = Modifier.layoutId(EditorSlot.Tools),
                // The recordings of the tool's clips in Log, for its local highlight recovery (EditorTools.swift:774-784).
                logSources = work.base.clips.filter { it.id in work.ids }.map { it.sourceID }.toSet().count { it in logProfiles },
            )
        } else if (pacing != null) {
            val work = pacing!!
            LaunchedEffect(saved) { if (work.from != saved) pacing = null }
            // A new rate moves the footage: the playhead stays on the frame it showed (ToolCompare.mapped).
            var lastShown by remember(work) { mutableStateOf(work.from) }
            LaunchedEffect(work, pacingShown) {
                val now = pacingShown ?: return@LaunchedEffect
                if (now != lastShown) { jump(ToolCompare.mapped(lastShown, now, playhead)); lastShown = now }
            }
            val done = { next: EditState ->
                val time = ToolCompare.mapped(edit, next, playhead)
                editor.pause()
                pacing = null
                if (next != work.base) work.scoped?.let { applyScoped(EditorTool.Speed, it, next, time) } ?: commitTool(EditorTool.Speed, next, time)
            }
            SpeedPanel(
                work, apply = { done(work.applied()) }, remove = { done(work.applied(removing = true)) },
                cancel = { editor.pause(); pacing = null },
                modifier = Modifier.layoutId(EditorSlot.Tools),
            )
        } else if (subtitling != null) {
            SubtitlesPanel(
                saved = edit, draft = subtitling ?: edit, change = { subtitling = it },
                // What a transcription listens to: the marked range, the span of what is selected, or the whole timeline.
                listened = TrackCaptions.scope(timeline, marks.range?.let { TimelineSelection(range = EditInterval.of(it.start, it.end)) }
                    ?: marks.selected.takeIf { !it.isEmpty }?.let { TimelineSelection(it.clips, it.audio.mapTo(LinkedHashSet()) { id -> TrackSequenceView.soundID(edit, id) }) }),
                files = files, layout = captionLayout, playhead = { playhead }, playing = editor.playing,
                seek = jump, working = { subtitleWork = it },
                // One undo step for everything done in the tool.
                apply = { val next = subtitling; subtitling = null; if (next != null && next != edit) commit(next, playhead) },
                close = { subtitling = null }, sample = samplePicture,
                audition = { from, to -> auditionEnd = to; auditionReturn = null; playhead = from; editor.play(from) },
                modifier = Modifier.layoutId(EditorSlot.Tools),
            )
        } else {
            // Tools act on the clip under the playhead. Rows that go onto more lines when their buttons do not fit (ToolRows.kt).
            val tight = PaddingValues(horizontal = 8.dp)
            val compact = Modifier.defaultMinSize(minWidth = 48.dp)
            val endAfterStart = stringResource(R.string.range_end_after_start)
            val tooShort = stringResource(R.string.range_too_short)
            val aligned = stringResource(R.string.range_aligned_to_join)
            val cleared = stringResource(R.string.selection_cleared)
            val deleted = stringResource(R.string.selection_deleted)
            val nothingToDelete = stringResource(R.string.selection_nothing_to_delete)
            val clipboard = rememberClipboard(
                store, project.id, edit, saved, marks, { playhead }, editor.playing, pause = { editor.pause() }, commit = commit,
                select = { marks = it }, said = { feedback = it },
            )
            val open = marks.range != null || marks.start != null
            // The transitions offered beside Mark, as the original offers them (EditorView.swift:633-674, 803-826): with the
            // playhead on a join (Transitions.swift:254-257) that has room for a frame, a new one or the one that is there;
            // and every other one the playhead is inside. A join between two clips comes before an opening or a close there.
            val offered = if (!edit.isSequence) emptyList() else remember(clips) { derivedStateOf {
                // The change buttons stop on the first frame that shows a change. The original's cuts lie on
                // its frame grid, so that frame is the join; here a cut can fall between frames, so a join
                // less than a frame behind the playhead still counts as under it.
                val on = TimelineEditing.layout(clips).joins.filter { abs(it.time - playhead) < TimelineEditing.JOIN_REACH || (playhead - it.time) in 0.0..(1.0 / 30) }
                    .let { found -> found.firstOrNull { it.edge == 0 } ?: found.firstOrNull() }
                    ?.takeIf { TimelineEditing.joinMaximum(clips, it.index) >= PauseDetector.FRAME }
                listOfNotNull(on) + TimelineEditing.transitions(clips).filter { it.index != on?.index && playhead >= it.range.start && playhead <= it.range.endInclusive }
            } }.value
            // Off a row of clips: Placement where pictures play together, Close gap where nothing plays.
            val spot by remember(edit) { derivedStateOf { edit.layered?.let { PlacementSpots.at(it, playhead) } } }
            val gaps = remember(edit) { edit.layered?.let { TrackEditState.gaps(edit) } }
            val gap by remember(gaps) { derivedStateOf { gaps?.firstOrNull { playhead >= it.start - 0.0005 && playhead < it.end } } }
            val placementLabel = stringResource(R.string.placement_open)
            val closeGapLabel = stringResource(R.string.gap_close_description)
            val gapClosed = stringResource(R.string.gap_closed)
            val syncRestored = stringResource(R.string.sync_restored)
            // The one sound selected, when it plays apart from its picture: offered back in sync.
            val syncOffset = remember(edit, marks) { if (open || marks.selected.isEmpty) null else TrackComponents.offset(edit, marks.selected) }
            // Unlink and Link (EditorView.swift:1137-1161): Unlink when the selection is one link, else Link of what is selected.
            val heldCount = selectionCount(edit, marks.selected)
            val unlinkedNote = stringResource(R.string.link_unlinked, heldCount)
            val linkedNote = stringResource(R.string.link_linked)
            val clearRange = stringResource(R.string.link_clear_range)
            val linkErrors = linkErrorTexts()
            val linking = remember(edit, marks) { !open && !marks.selected.isEmpty && TrackComponents.isLinked(edit, marks.selected) }
            val applyLink = { base: EditState, targets: EditTargets, intersection: Boolean ->
                when (val joined = TrackComponents.linking(base, targets, intersection)) {
                    is TimelineLinkOutcome.Refused -> store.error = linkErrors.getValue(joined.error)
                    is TimelineLinkOutcome.Done -> { commit(joined.value.state, playhead); marks = RangeMarks(selected = joined.value.targets); feedback = linkedNote }
                }
            }
            val toggleLink = {
                cancelPendingPlay()
                editor.pause()
                when {
                    open -> store.error = clearRange
                    linking -> TrackComponents.unlinking(edit, marks.selected)?.let { done ->
                        commit(done.state, playhead)
                        marks = RangeMarks(selected = done.targets)
                        feedback = unlinkedNote
                    }
                    else -> when (val plan = TrackComponents.linkPlan(edit, marks.selected)) {
                        is TimelineLinkOutcome.Refused -> store.error = linkErrors.getValue(plan.error)
                        is TimelineLinkOutcome.Done -> {
                            val shared = plan.value.intersection
                            if (plan.value.needsIntersection && shared != null) pendingLink = PendingLink(edit, marks.selected, shared.start.seconds, shared.end.seconds)
                            else applyLink(edit, marks.selected, false)
                        }
                    }
                }
                Unit
            }
            pendingLink?.let { pending ->
                val stale = stringResource(R.string.link_stale)
                AlertDialog(
                    onDismissRequest = { pendingLink = null },
                    title = { Text(stringResource(R.string.link_intersection_title)) },
                    text = { Text(stringResource(R.string.link_intersection_message, preciseLabel(pending.start), preciseLabel(pending.end))) },
                    confirmButton = {
                        TextButton(onClick = {
                            pendingLink = null
                            if (pending.base == edit) applyLink(pending.base, pending.targets, true) else store.error = stale
                        }) { Text(stringResource(R.string.link_intersection_confirm)) }
                    },
                    dismissButton = { TextButton(onClick = { pendingLink = null }) { Text(stringResource(R.string.common_cancel)) } },
                )
            }
            // What the tools left on the edit (VideoTools.swift:567-627): those at the playhead as chips beside Mark, every one
            // in the tools' "In this project". Worked out again when the edit changes; which play at the playhead is a derived
            // state, so that a scrub composes the editor again only when it crosses one.
            val regions = remember(edit) { ToolRegions.of(edit) }
            val here by remember(regions) {
                derivedStateOf { ToolRegions.at(regions, playhead).filter { it.tool != EditorTool.Transition && it.tool != EditorTool.Placement } }
            }
            val removedNote = stringResource(R.string.effect_removed)
            val thisClipWords = stringResource(R.string.effect_opened_this_clip)
            // A region opened in its tool on its own piece, as the original's badge does (VideoTools.swift:455-489): the
            // clip it is on, the sound for a level, the sounds of a censor or a chain; the playhead goes into it first.
            // [scoped] opens it on the part of the effect from its options, on the edit with each variant of it in its slot, on
            // the clips of the part, without the range editor (YouRec/EditorView.swift:1122-1131, 521-527 at 57e5d91).
            val openRegionIn: (ToolRegion, ScopedEdit?) -> Unit = { region, scoped ->
                cancelPendingPlay()
                editor.pause()
                val state = scoped?.inspector ?: edit
                val clips = state.clips
                val duration = MovieLength.of(state, withSound)
                // Opened whole, a tool acts on the effect's application: every piece made with this one, across cuts, takes
                // and gaps, as the original's request for a badge (YouRec/VideoTools.swift:688-704; YouRec/EditorView.swift:1125-1130,
                // 1369-1380). Its clips when they are more than the badge's own; a censor's or a chain's sounds and range.
                val application = if (scoped == null && region.tool.hasEditableRange) EffectApplications.scope(edit, region, openingBadge = true, regions = regions) else null
                val parts = scoped?.operation?.parts?.keys?.toList() ?: application?.clipIDs?.takeIf { it.size > 1 }?.toList()
                if (scoped != null) {
                    // On the middle of the footage of the part, or of the badge's own piece of it (YouRec/EditorTools.swift:310-318).
                    val operation = scoped.operation
                    val tapped = operation.parts[region.clipID].orEmpty().mapNotNull { it.intersection(EditInterval.of(region.start, region.end)) }
                    val footage = (if (!operation.local && tapped.isNotEmpty()) tapped else operation.parts.values.flatten()).map { it.start.seconds..it.end.seconds }.sortedBy { it.start }
                    val range = operation.range
                    if (!operation.contains(playhead)) jump((range.start + EditorRangeTiming(range, 0.0..maxOf(duration, range.endInclusive)).openingPosition(footage, null)).coerceIn(0.0, duration))
                } else if (playhead < region.start || playhead > region.end) jump(region.start.coerceIn(0.0, duration))
                val index = clips.indexOfFirst { it.id == region.clipID }
                val clip = clips.getOrNull(index)
                val on = parts?.let { RangeEditing.Scoped(state, it) }
                // What it says it applies to, as the original titles a badge's request (YouRec/VideoTools.swift:700).
                val applicationTitle = application?.clipIDs?.let { ids ->
                    if (ids.size == 1) thisClipWords else resources.getQuantityString(R.plurals.effect_opened_clips, ids.size, ids.size)
                }
                openedOn = null
                when (region.tool) {
                    EditorTool.Text -> clip?.texts?.firstOrNull { it.id == region.effectID }?.let { title ->
                        (application?.takeIf { parts != null }?.range ?: TimelineEditing.titleRange(clips, index, title))?.let { range ->
                            val owner = clip.id.takeIf { parts == null || parts.size <= 1 }
                            if (scoped == null) jump(titleOpening(state, title, range, owner).coerceIn(0.0, duration))
                            titling = Titling(title, range, owner, title, range)
                        }
                    }
                    EditorTool.Image -> clip?.images?.firstOrNull { it.id == region.effectID }?.let { image ->
                        val across = application?.takeIf { scoped == null && parts != null }
                        (if (across != null) Imaging(ImageDraft.opening(image), across.range, null, image, across.range, clips = parts!!.toSet()) else Imaging.opening(clips, index, image))?.let { imaging = it }
                    }
                    // On a part, the grade of the effect itself: it keeps its id, by which its part is taken back.
                    EditorTool.Color -> clip?.let {
                        val grade = if (scoped == null) it.color else it.visibleGrades.firstOrNull { entry -> entry.grade.id == region.effectID }?.grade ?: it.color
                        coloring = Coloring(saved, state, parts ?: listOf(it.id), null, scoped?.title ?: applicationTitle, grade ?: ColorSettings())
                    }
                    // From its badge, with the range editor over the clip, which a moved range puts the crop back on alone.
                    EditorTool.Crop, EditorTool.Mirror -> clip?.let {
                        val opened = Cropping.opening(state, on, it)
                        cropping = when {
                            scoped != null || region.tool == EditorTool.Mirror -> opened
                            // Over the clips of an application, a moved range puts the crop back on them without the whole of it.
                            parts != null -> opened.ranged(parts.toSet()) { ScopedEffectOperation.of(region, state, null, regions)?.removing(state) ?: ToolRegions.removing(state, region) }
                            else -> opened.ranged(setOf(it.id)) { ToolRegions.removing(state, region) }
                        }
                    }
                    EditorTool.Speed -> {
                        if (clip != null) {
                            pacing = Pacing(saved, edit, listOf(clip.id), TimelineSelection(video = setOf(clip.id)), null, null, clip.rate, id = region.effectID)
                        } else {
                            val sound = edit.toTimeline().audio.firstOrNull { it.id == region.clipID && it.followsVideo == null }
                            if (sound != null) {
                                pacing = Pacing(saved, edit, emptyList(), TimelineSelection(audio = setOf(sound.id)), null, null, sound.independentRate, id = region.effectID)
                            }
                        }
                    }
                    // On a part, straight to the effect's controls (YouRec/VideoEffects/VideoEffectsEditor.swift:1094 at 57e5d91).
                    EditorTool.VideoEffects -> clip?.let {
                        val opened = EffectsWork.opening(state, on, it)
                        effecting = if (scoped == null) opened else opened.copy(selected = region.effectID, page = EffectsPage.Inspector, ranged = false)
                    }
                    EditorTool.Pauses -> clip?.let { pausing = Pausing(saved, edit, listOf(it.id), null) }
                    EditorTool.Subtitles -> subtitling = edit
                    EditorTool.CensorAudio, EditorTool.EnhanceAudio -> region.audio?.let { badge ->
                        val selection = if (scoped == null) application?.targets?.let { TimelineSelection(video = emptySet(), audio = it.audio, range = it.range) } ?: TimelineSelection()
                            else TimelineSelection(video = emptySet(), audio = scoped.operation.parts.keys, range = scoped.operation.range.let { EditInterval.of(it.start, it.endInclusive) })
                        audioTool = badge.kind to AudioToolWork.of(state, badge, selection).let { if (scoped == null) it.ranged(badge.kind, duration) else it }
                    }
                    EditorTool.Volume -> {
                        // A picture's own sound in the clip's Sound, a sound of its own in Volume and fades.
                        val follows = edit.toTimeline().audio.firstOrNull { it.id == region.clipID }?.followsVideo
                        val owner = clips.firstOrNull { it.id == follows || TrackTimeline.counterpart(it.id) == region.clipID }
                        if (owner != null) { soundPiece = true; editingAudio = owner.id }
                        else edit.audio.orEmpty().firstOrNull { TrackSequenceView.soundID(edit, it.id) == region.clipID }?.let { chosenSound = it.id; shapingSound = true }
                    }
                    EditorTool.Transition -> region.join?.let { transitioning = Transitioning.at(edit, it, canvas) }
                    EditorTool.Placement -> edit.layered?.let { timeline ->
                        PlacementSpots.at(timeline, region.start)?.let { found ->
                            PlacementDraft.open(timeline, found.participants, region.start)?.let { placementWork = Placing(it, found, timeline) }
                        }
                    }
                    EditorTool.Stabilize -> if (clip != null) {
                        val scope = on ?: RangeEditing.Scoped(state, listOf(clip.id))
                        stabilizing = Stabilizing(
                            saved, scope, scoped?.title ?: applicationTitle, ranged = false,
                            pieces = stabilizePieces(scope), anchor = playhead.coerceIn(region.start, region.end), shownBy = stabilizeShownBy(state),
                        )
                    }
                }
                // Kept only while its tool is open.
                val opened = coloring != null || cropping != null || effecting != null || titling != null || imaging != null || stabilizing != null || audioTool != null
                scopedEdit = scoped?.takeIf { opened }
                openedOn = applicationTitle?.takeIf { opened }
            }
            val openRegion: (ToolRegion) -> Unit = { region -> openRegionIn(region, null) }
            // What the menu names a part by, and the stretch it spans in seconds (YouRec/ScopedEffect.swift:276-281 at 57e5d91).
            val scopeTitle = { operation: ScopedEffectOperation ->
                val seconds = java.text.NumberFormat.getNumberInstance().apply { minimumFractionDigits = 0; maximumFractionDigits = 2 }
                val words = if (!operation.local) R.string.effect_scope_entire else when (operation.scopeName) {
                    ScopedEffectOperation.ScopeName.MarkedRange -> R.string.effect_scope_marked_range
                    ScopedEffectOperation.ScopeName.ThisClip -> R.string.effect_scope_this_clip
                    ScopedEffectOperation.ScopeName.ThisAudioClip -> R.string.effect_scope_this_audio_clip
                    ScopedEffectOperation.ScopeName.SelectedClips -> R.string.effect_scope_selected_clips
                }
                resources.getString(words, seconds.format(operation.range.start), seconds.format(operation.range.endInclusive))
            }
            // The whole effect: through its parts when it is held in more than one, or in windows or variants; else its tool
            // on the badge's clip, as before (YouRec/EditorView.swift:1125-1130 at 57e5d91).
            val openWhole: (ToolRegion) -> Unit = { region ->
                val whole = ScopedEffectOperation.of(region, edit, null, regions)?.takeIf { it.needsProjection(edit) }
                openRegionIn(region, whole?.let { ScopedEdit(it, edit, scopeTitle(it)) })
            }
            val removeRegion: (ToolRegion, String) -> Unit = { region, label ->
                ToolRegions.removing(edit, region)?.let { next -> commit(next, playhead.coerceAtMost(next.duration)); feedback = removedNote.format(label) }
            }
            // An effect's options (YouRec/EditorView.swift:1116-1155 at 57e5d91): its part on this clip, the selected
            // clips or the marked range taken away; the whole effect opened or taken away; its range adjusted on the timeline.
            val optionWords = EffectOptionWords(
                removeThisClip = stringResource(R.string.effect_remove_this_clip), removeThisAudioClip = stringResource(R.string.effect_remove_this_audio_clip),
                removeSelected = stringResource(R.string.effect_remove_selected_clips), removeMarked = stringResource(R.string.effect_remove_marked_range),
                editWhole = stringResource(R.string.effect_edit_whole), adjust = stringResource(R.string.effect_adjust_range), removeWhole = stringResource(R.string.effect_remove_whole),
                editThisClip = stringResource(R.string.effect_edit_this_clip), editThisAudioClip = stringResource(R.string.effect_edit_this_audio_clip),
                editSelected = stringResource(R.string.effect_edit_selected_clips), editMarked = stringResource(R.string.effect_edit_marked_range),
            )
            val regionOptions: (ToolRegion, String) -> List<ChipOption> = { region, label ->
                val timeline = edit.toTimeline()
                val marking = marks.range != null || marks.start != null || !marks.selected.isEmpty
                val scope = if (!marking) null else {
                    val chosen = marks.rangeTargets ?: marks.selected.takeIf { !it.isEmpty }
                    TimelineSelection(
                        chosen?.clips ?: timeline.video.mapTo(HashSet()) { it.id },
                        chosen?.audio?.mapTo(HashSet()) { TrackSequenceView.soundID(edit, it) } ?: timeline.audio.mapTo(HashSet()) { it.id },
                        marks.range?.let { EditInterval.of(it.start, it.end) },
                    )
                }
                val audio = region.tool.isAudioRange
                val selection = scope ?: TimelineSelection(video = if (audio) emptySet() else setOf(region.clipID), audio = if (audio) setOf(region.clipID) else emptySet())
                val local = if (marks.start == null) ScopedEffectOperation.of(region, edit, selection, regions) else null
                val trim = EffectRangeEdit.of(region, edit, playhead, regions)
                fun removed(next: EditState) { if (next != edit) { commit(next, playhead.coerceAtMost(next.duration)); feedback = removedNote.format(label) } }
                buildList {
                    local?.let { operation ->
                        val edits = when (operation.scopeName) {
                            ScopedEffectOperation.ScopeName.MarkedRange -> optionWords.editMarked
                            ScopedEffectOperation.ScopeName.ThisClip -> optionWords.editThisClip
                            ScopedEffectOperation.ScopeName.ThisAudioClip -> optionWords.editThisAudioClip
                            ScopedEffectOperation.ScopeName.SelectedClips -> optionWords.editSelected
                        }
                        add(ChipOption(edits, Icons.Outlined.Edit) { openRegionIn(region, ScopedEdit(operation, edit, scopeTitle(operation))) })
                        val words = when (operation.scopeName) {
                            ScopedEffectOperation.ScopeName.MarkedRange -> optionWords.removeMarked
                            ScopedEffectOperation.ScopeName.ThisClip -> optionWords.removeThisClip
                            ScopedEffectOperation.ScopeName.ThisAudioClip -> optionWords.removeThisAudioClip
                            ScopedEffectOperation.ScopeName.SelectedClips -> optionWords.removeSelected
                        }
                        add(ChipOption(words, Icons.Outlined.RemoveCircleOutline, destructive = true) { removed(operation.removing(edit)) })
                    }
                    add(ChipOption(optionWords.editWhole, Icons.Outlined.Tune) { openWhole(region) })
                    trim?.let { draft -> add(ChipOption(optionWords.adjust, Icons.Outlined.SwapHoriz) { cancelPendingPlay(); editor.pause(); effectRange = draft }) }
                    add(ChipOption(optionWords.removeWhole, Icons.Outlined.Delete, destructive = true) {
                        val whole = ScopedEffectOperation.of(region, edit, null, regions)
                        if (whole != null) removed(whole.removing(edit)) else removeRegion(region, label)
                    })
                }
            }
            // In landscape the tools scroll beside the picture.
            Column(Modifier.layoutId(EditorSlot.Tools).then(if (landscape) Modifier.verticalScroll(toolRows) else Modifier)) {
            val markedRange = marks.range
            if (durationOpen && markedRange != null) {
                val back = Snapshot.withoutReadObservation { playhead }
                SelectionDurationDialog(
                    markedRange.start..markedRange.end, 0.0..duration,
                    show = { time -> editor.pause(); playhead = time; editor.seek(time) },
                    cancel = { durationOpen = false; jump(back) },
                    done = { range -> durationOpen = false; marks = marks.copy(range = TimeRange(range.start, range.endInclusive)); jump(range.start) },
                )
            }
            effectRange?.let { draft ->
                EffectRangeActions(
                    cancel = { effectRange = null; jump(draft.originalPlayhead) },
                    done = {
                        effectRange = null
                        val next = draft.applying(edit)
                        if (next != edit) commitTool(draft.region.tool, next, draft.originalPlayhead.coerceAtMost(next.duration)) else jump(draft.originalPlayhead)
                    },
                )
            }
            if (effectRange == null) SelectionBar(
                step = marks.step,
                // On the frame grid, on a cut when one is near, and never inside a transition.
                mark = if (duration <= 0) null else ({
                    val time = RangeEditing.markTime(edit, playhead, scale.toDouble())
                    feedback = if (RangeEditing.transitionAt(clips, RangeEditing.quantize(playhead)) != null && abs(time - playhead) > RangeEditing.EPSILON) aligned else null
                    jump(time)
                    when (marks.refusal(time)) {
                        RangeMarks.Refusal.EndBeforeStart -> feedback = endAfterStart
                        RangeMarks.Refusal.TooShort -> feedback = tooShort
                        null -> marks = marks.marked(time)
                    }
                }),
                title = if (open || !marks.selected.isEmpty) selectionTitle(saved, if (open) marks.rangeTargets else marks.selected, names) else null,
                detail = when {
                    marks.start != null -> stringResource(R.string.range_choose_end)
                    else -> marks.range?.let { preciseLabel(it.duration) } ?: selectionCount(edit, marks.selected)
                },
                message = feedback ?: stringResource(R.string.range_hint),
                clear = { marks = marks.cleared(); feedback = cleared },
                // The movie as it would be without the range, played across the place where the range began.
                preview = marks.range?.let { range ->
                    {
                        TrackComponents.delete(edit, marks.scope)?.let { removed ->
                            ReviewWindows.cut(range.start, removed.state.duration, playhead)?.let { auditioning = Audition(removed.state, it) }
                        }
                        Unit
                    }
                },
                // One Undo step; the playhead stays on its frame, or goes to the cut when its frame went away.
                // A linked pair closes the time it leaves; a picture or a sound by itself leaves a gap (EditorView.swift:1125-1132).
                delete = if (!marks.canDelete) null else ({
                    val removed = TrackComponents.delete(edit, marks.scope, playhead)
                    if (removed != null) commit(removed.state, removed.position ?: playhead)
                    marks = marks.cleared()
                    feedback = if (removed != null) deleted else nothingToDelete
                }),
                deleteLabel = if (!open && TrackComponents.leavesGap(edit, marks.selected)) R.string.selection_delete_gap else R.string.selection_delete,
                editDuration = marks.range?.let { { editor.pause(); durationOpen = true } },
                restoreSync = syncOffset?.let { off ->
                    SyncAction(signedSeconds(off.seconds)) {
                        TrackComponents.restoringSync(edit, off.audio)?.let { next -> commit(next, playhead); feedback = syncRestored }
                    }
                },
                // Copy, Cut and Paste of the track model, on a row of clips and on rows alike (EditorView.swift:839-869).
                canCopy = marks.canCopy,
                copy = clipboard.copy, cut = clipboard.cut,
                paste = clipboard.held?.let { clipboard.paste }, pasteTargets = clipboard.choices,
                canPaste = !editor.playing, replacesTransition = clipboard.replacesTransition,
                clearClipboard = { store.clipboards.remove(project.id) },
                // A sound on an audio track is opened from here once it is the one thing selected.
                editSound = marks.selected.audio.singleOrNull()?.takeIf { !open && marks.selected.clips.isEmpty() }?.let { id -> { editor.pause(); chosenSound = id } },
                transitions = offered.map { join ->
                    val style = join.transition?.style
                    val name = stringResource(style?.label ?: R.string.editor_transition)
                    TransitionChip(
                        name, if (style == null) stringResource(R.string.transition_chip_add) else stringResource(R.string.transition_chip_edit, name), adds = style == null,
                        id = join.transition?.let { "transition-${it.id}" },
                        remove = join.transition?.let { { TimelineEditing.setJoin(edit, join.index, null)?.let { next -> commit(next, playhead.coerceAtMost(next.duration)); feedback = removedNote.format(name) } } },
                    ) { editor.pause(); jump(join.time.coerceIn(0.0, duration)); transitioning = Transitioning.at(edit, join.index, canvas) }
                } + listOfNotNull(
                    // In time where nothing plays, Close gap (EditorView.swift:675-682).
                    gap?.let { found ->
                        TransitionChip(stringResource(R.string.gap_close), closeGapLabel, adds = false, color = Color(0xFF64D2FF)) {
                            TrackEditState.closingGap(edit, playhead)?.let { next -> commit(next, found.start); feedback = gapClosed }
                        }
                    },
                ),
                // At an overlap, the Placement bubble (VideoTools.swift:612-622), offered beside a selection too (EditorView.swift:665).
                placement = spot?.let { found ->
                    val name = stringResource(if (found.placementID == null) R.string.placement_default else R.string.placement_title)
                    TransitionChip(
                        name, placementLabel, adds = false, color = PlacementColor, id = "placement-${found.placementID}",
                        remove = found.placementID?.let { id -> { withTimeline(edit) { TrackPlacements.removing(it, id) }?.let { next -> commit(next, playhead); feedback = removedNote.format(name) } } },
                    ) {
                        editor.pause()
                        val timeline = edit.layered
                        val draft = timeline?.let { PlacementDraft.open(it, found.participants, playhead) }
                        if (timeline != null && draft != null) placementWork = Placing(draft, found, timeline)
                    }
                },
                // The rest of what the tools left at the playhead: a tap opens it, a touch and hold offers to take it away (EditorView.swift:803-835).
                effects = here.map { region ->
                    val name = regionLabel(region)
                    TransitionChip(
                        name, stringResource(R.string.effect_chip_edit, name), adds = false, color = toolTint(region.tool),
                        id = region.id, remove = { removeRegion(region, name) }, options = { regionOptions(region, name) },
                    ) { openWhole(region) }
                },
            )
            // Whether Split cuts at the playhead. Knowing it means making the cut, too much for every frame of a scrub on the
            // main thread: it is worked out on another thread for the latest time, and the button shows the latest answer.
            val splits by produceState(remember { TimelineEditing.split(edit, Snapshot.withoutReadObservation { playhead }) != null }, edit) {
                snapshotFlow { playhead }.conflate().collect { at -> value = withContext(Dispatchers.Default) { TimelineEditing.split(edit, at) != null } }
            }
            // These apply to the clips of the scope: of a range or a selection, else of the whole project; a scope that holds no clip has nothing for them.
            val scopeHasClips = toolScope.clips.isNotEmpty()
            val scopeFramed = remember(toolScope, sizes) { toolScope.state.clips.any { it.id in toolScope.clips && sizes[it.sourceID] != null } }
            // Split, Sound and Tools, as the original's row of Mark, Split, Tools and Export (EditorView.swift:902-922), with
            // Sound standing for its volume control beside Move (:951-955). The other tools are in the Tools sheet.
            var toolsOpen by remember { mutableStateOf(false) }
            ToolRow(Modifier.fillMaxWidth()) {
                TextButton(onClick = { TimelineEditing.split(edit, playhead)?.let { commit(it, playhead); marks = marks.cleared() } }, compact,
                    enabled = splits, contentPadding = tight) { Text(stringResource(R.string.editor_split)) }
                TextButton(onClick = { editor.pause(); soundPiece = false; editingAudio = current?.id }, compact, enabled = located != null && (scopeHasClips || toolSounds.isNotEmpty()), contentPadding = tight) { Text(stringResource(R.string.editor_sound)) }
                TextButton(onClick = { cancelPendingPlay(); editor.pause(); toolsOpen = true }, compact, contentPadding = tight) {
                    Icon(Icons.Outlined.GridView, null, Modifier.size(18.dp))
                    Text(stringResource(R.string.tools_title), Modifier.padding(start = 4.dp))
                }
            }
            if (toolsOpen) {
                val at = Snapshot.withoutReadObservation { playhead }
                val range = marks.range?.let { EditInterval.of(it.start, it.end) }
                val sounds = remember(edit, toolScope, toolSounds, range) { soundSelection(edit, toolScope.clips, toolSounds, range) }
                val canAdjust = duration > 0
                val starterText = stringResource(R.string.title_starter)
                val entries = mapOf(
                    SheetTool.AddVideo to SheetEntry(true) { editor.pause(); addSite = null; adding = true },
                    SheetTool.AddAudio to SheetEntry(clips.isNotEmpty()) { editor.pause(); addingAudio = playhead },
                    // Always a new title, also over another one: one that is there is opened from its bar or its chip. It starts at the
                    // playhead and stays three seconds of the movie, on every clip those seconds cover; over the marked range when there is one.
                    SheetTool.Title to SheetEntry(canAdjust && located != null) {
                        if (clips.isNotEmpty()) {
                            val fresh = TextOverlay.fresh(starterText)
                            val range = marks.range?.let { it.start..it.end } ?: TimelineEditing.newTitleRange(clips, playhead)
                            editor.pause()
                            jump(titleOpening(edit, fresh, range, null).coerceIn(0.0, duration))
                            titling = Titling(fresh, range, null, null, null)
                        }
                    },
                    // A picture over the footage (EditorTools.swift:54): over the marked range, over the clips selected and on them alone,
                    // else three seconds from the playhead (EditorView.swift:1012-1016).
                    SheetTool.Image to SheetEntry(canAdjust && located != null) {
                        val selected = marks.selected.clips.takeIf { marks.range == null && marks.start == null && it.isNotEmpty() }
                        val spans = selected?.let { ids -> clips.indices.filter { clips[it].id in ids }.mapNotNull { index -> TrackEditState.clipStart(edit, index)?.let { it..it + clips[index].duration } } }
                        val over = spans?.takeIf { it.isNotEmpty() }?.let { it.minOf { span -> span.start }..it.maxOf { span -> span.endInclusive } }
                        if (clips.isNotEmpty()) imaging = Imaging.adding(over ?: newImageRange(clips, playhead, marks.range?.let { it.start..it.end }), selected.takeIf { over != null })
                    },
                    SheetTool.Effects to SheetEntry(canAdjust && scopeHasClips) { toolSubject?.let { subject -> effecting = EffectsWork.opening(edit, toolScope, subject) } },
                    // Stabilize after the effects, as the original's tools (EditorTools.swift:61): the clips of the scope, previewed ten
                    // seconds of them around the playhead, or around the nearest edge of the nearest one (:472-482).
                    SheetTool.Stabilize to SheetEntry(canAdjust && scopeHasClips) {
                        stabilizing = Stabilizing(
                            saved, toolScope, toolScopeLabel, ranged = marks.scope is EditScope.Range,
                            pieces = stabilizePieces(toolScope), anchor = playhead, shownBy = stabilizeShownBy(edit),
                        )
                    },
                    // The picture shown while framing is the clip of the scope nearest the playhead, which stays where it is
                    // inside what the tool works on (CropEditor.swift:97-119).
                    SheetTool.Crop to SheetEntry(canAdjust && scopeFramed) {
                        val subject = toolSubject
                        subject?.let {
                            val opened = Cropping.opening(edit, toolScope, it)
                            val targets = (marks.scope as? EditScope.Range)?.targets?.clips?.takeIf { chosen -> chosen.isNotEmpty() }
                            cropping = opened.ranged(ToolRange.eligible(edit, toolScope.clips.toSet(), opened.on.start..opened.on.end, targets))
                        }
                    },
                    // On the clips of the range, the selection or the whole project, cut at the ends of a range.
                    SheetTool.Color to SheetEntry(canAdjust && scopeHasClips) {
                        coloring = Coloring(saved, toolScope.state, toolScope.clips, toolScope, toolScopeLabel, toolSubject?.color ?: ColorSettings())
                    },
                    SheetTool.Speed to SheetEntry(canAdjust && (scopeHasClips || sounds.audio.isNotEmpty())) {
                        val speedTargets = TimelineSelection(video = toolScope.clips.toSet(), audio = sounds.audio)
                        val rates = (toolScope.state.clips.filter { it.id in speedTargets.video && it.frozenFrame == null }.map { it.rate } +
                            toolScope.state.toTimeline().audio.filter { it.id in speedTargets.audio && it.followsVideo == null }.map { it.independentRate }).toSet()
                        pacing = Pacing(
                            saved, toolScope.state, toolScope.clips, speedTargets, toolScope, toolScopeLabel,
                            initial = rates.singleOrNull() ?: 1.0, mixed = rates.size > 1,
                        )
                    },
                    SheetTool.Pauses to SheetEntry(canAdjust && scopeHasClips) { pausing = Pausing(saved, toolScope.state, toolScope.clips, toolScopeLabel) },
                    // Enhance audio and Censor on the sounds of the scope, in the marked range when there is one.
                    SheetTool.Enhance to SheetEntry(canAdjust && sounds.audio.isNotEmpty()) { audioTool = AudioToolKind.Enhance to AudioToolWork(edit, null, sounds).ranged(AudioToolKind.Enhance, duration) },
                    SheetTool.Censor to SheetEntry(canAdjust && sounds.audio.isNotEmpty()) { audioTool = AudioToolKind.Censor to AudioToolWork(edit, null, sounds).ranged(AudioToolKind.Censor, duration) },
                    SheetTool.Subtitles to SheetEntry(canAdjust && (!edit.audio.isNullOrEmpty() || clips.isNotEmpty() || edit.subtitles != null)) { subtitling = edit },
                )
                ToolsSheet(
                    insertAt = preciseLabel(at),
                    overlayScope = if (marks.range == null) stringResource(R.string.tools_overlay_scope, preciseLabel(at)) else toolScopeLabel,
                    scope = toolScopeLabel, entries = entries, canCensor = marks.range != null,
                    // Frames of the range, of the selection or of the whole project (EditorTools.swift:39-48, EditorView.swift:1003-1009).
                    cover = remember(saved) { saved.toTimeline().video.isNotEmpty() }.takeIf { it }?.let {
                        {
                            editor.pause()
                            covering = CoverPick.source(saved.toTimeline(), marks.range, video = if (marks.range == null) marks.selected.clips else emptySet(), audio = if (marks.range == null) marks.selected.audio else emptySet())
                        }
                    },
                    // What the tools left, of the items selected when there are any, those at the playhead first, each effect once
                    // (EditorView.swift:977-989).
                    regions = remember(regions, marks) {
                        val chosen = if (marks.range != null) marks.rangeTargets else marks.selected.takeIf { !it.isEmpty }
                        val ids = chosen?.let { it.clips + it.audio.map { id -> TrackSequenceView.soundID(edit, id) } }
                            ?: if (marks.range != null) regions.map { it.clipID }.toSet() else emptySet()
                        ToolRegions.listed(regions, at, ids, marks.range?.let { it.start..it.end })
                    },
                    editRegion = openRegion, snap = snap, openRemote = { remoteOpen = true }, close = { toolsOpen = false },
                )
            }
            val canRemoteEdit = subtitling == null && titling == null && imaging == null && transitioning == null &&
                moving == null && placementWork == null && cropping == null && coloring == null && pacing == null &&
                pausing == null && audioTool == null && effecting == null && !choosingExport && exporter.progress == null
            LaunchedEffect(project.id, saved, canRemoteEdit) {
                remote.api.attach(
                    id = project.id,
                    edit = { saved },
                    playhead = { playhead },
                    canEdit = { canRemoteEdit },
                    commit = { next, _, pos -> commit(next, pos ?: playhead); true },
                    transport = { action, t ->
                        when (action) {
                            "seek" -> { val target = (t ?: 0.0).coerceIn(0.0, saved.duration); jump(target); target }
                            "play" -> { editor.play(playhead); playhead }
                            "pause" -> { editor.pause(); playhead }
                            else -> playhead
                        }
                    },
                    announce = { feedback = it },
                )
            }
            if (remoteOpen || remote.pending != null) {
                RemoteEditorDialog(remote, store, project) { remoteOpen = false }
            }
            // A project made before the movie took its sound's length is shown the longer one once, and chooses.
            val pastPicture = if (withSound) 0.0 else MovieLength.pastPicture(saved)
            if (pastPicture > 0) {
                AlertDialog(
                    onDismissRequest = {},
                    title = { Text(stringResource(R.string.sound_past_picture_title)) },
                    text = { Text(stringResource(R.string.sound_past_picture_message, timeLabel(pastPicture))) },
                    confirmButton = { TextButton(onClick = { store.adoptSoundLength(project.id) }) { Text(stringResource(R.string.sound_past_picture_keep)) } },
                    dismissButton = {
                        TextButton(onClick = {
                            MovieLength.trimmed(saved)?.let { commit(it, playhead.coerceAtMost(saved.duration)) }
                            store.adoptSoundLength(project.id)
                        }) { Text(stringResource(R.string.sound_past_picture_trim)) }
                    },
                )
            }
            addingAudio?.let { at ->
                val added = stringResource(R.string.add_audio_added)
                AddAudio(
                    store, project.id, at, chooseFile = { addingAudio = null; pickSound.launch("audio/*") },
                    inserted = { addingAudio = null; jump(at); feedback = added }, close = { addingAudio = null },
                )
            }
            if (adding) {
                val site = addSite
                AddVideoDialog(
                    site, timeLabel(playhead), UnusedTakes.of(project).size,
                    // From an add button, the clipboard goes there too (AddVideoPanel.swift:51-58).
                    pasteHere = if (site != null && clipboard.held != null) ({ adding = false; clipboard.pasteAt(site) }) else null,
                    recordHere = { adding = false; store.recordHere(project.id, InsertionSites.time(edit, playhead, site) ?: playhead); record() },
                    phone = {
                        adding = false
                        pickMedia.launch(PickVisualMediaRequest.Builder().setMediaType(ActivityResultContracts.PickVisualMedia.ImageAndVideo).setOrderedSelection(true).build())
                    },
                    unused = { adding = false; choosing = emptyList() },
                    dismiss = { adding = false },
                    files = { adding = false; pickFiles.launch(arrayOf("video/*", "image/*")) },
                )
            }
            choosing?.let { chosen ->
                val unused = UnusedTakes.of(project)
                AlertDialog(
                    onDismissRequest = { choosing = null },
                    title = { Text(stringResource(R.string.unused_title)) },
                    text = {
                        // Tap to add a take to the playback order, tap again to take it out.
                        Column(Modifier.verticalScroll(rememberScrollState())) {
                            Text(stringResource(R.string.unused_note), color = Muted, fontSize = 13.sp, modifier = Modifier.padding(bottom = 8.dp))
                            for (take in unused) {
                                val place = chosen.indexOf(take.id)
                                val file = store.file(project, take)
                                val image by produceState<Bitmap?>(null, file) { value = Thumbnails.frame(file, 0.0) }
                                Row(
                                    Modifier.fillMaxWidth().clickable(role = Role.Checkbox) { choosing = if (place >= 0) chosen - take.id else chosen + take.id }.padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(Modifier.size(56.dp).background(Color(0xFF2A2D33), RoundedCornerShape(6.dp)).clipToBounds()) {
                                        image?.let { Image(it.asImageBitmap(), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) }
                                    }
                                    Column(Modifier.padding(start = 12.dp).weight(1f)) {
                                        Text(DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT).format(Date(take.recordedAt)), maxLines = 2)
                                        Text(preciseLabel(take.duration), color = Muted, fontSize = 13.sp)
                                    }
                                    if (place >= 0) Text("${place + 1}", fontWeight = FontWeight.Bold, color = BookmarkColor, modifier = Modifier.padding(horizontal = 8.dp))
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(enabled = chosen.isNotEmpty(), onClick = {
                            val takes = chosen.mapNotNull { id -> unused.firstOrNull { it.id == id } }
                            choosing = null
                            store.addUnused(project.id, takes, InsertionSites.time(edit, playhead, addSite) ?: playhead, addSite)?.let { made -> footageAdded(made, takes.size) }
                                ?: run { store.error = unusedFailed }
                        }) { Text(if (chosen.isEmpty()) stringResource(R.string.unused_insert) else stringResource(R.string.unused_insert_count, chosen.size)) }
                    },
                    dismissButton = { TextButton(onClick = { choosing = null }) { Text(stringResource(R.string.common_cancel)) } },
                )
            }
            val nothingToMove = stringResource(R.string.move_nothing)
            ArrangeTools(
                TrackEditState.unavailable(edit, SequenceOnly.Reorder)?.text(), explain = { store.error = it },
                reorderable = { step -> located?.let { it + step in clips.indices } == true },
                reorder = { step ->
                    TrackEditState.locate(edit, playhead)?.let { at ->
                        val target = at.index + step
                        val next = TimelineEditing.move(edit, at.index, target)
                        commit(next, next?.let { TimelineEditing.clipStart(it.clips, target) + at.offset } ?: playhead)
                    }
                },
                // Move: the selection dragged along the timeline, one Undo step on Done (EditorView.swift:950).
                canMove = marks.canDelete && marks.start == null && clips.isNotEmpty(),
                move = {
                    cancelPendingPlay()
                    editor.pause()
                    val begun = beginMove(edit, marks, playhead, scale.toDouble())
                    if (begun == null) feedback = nothingToMove else { moving = begun; moveShown = null }
                },
                linking = linking, canLink = marks.canDelete && clips.isNotEmpty(), link = toggleLink,
                addVideo = { editor.pause(); addSite = null; adding = true },
                canDelete = located != null, delete = { located?.let { commit(TimelineEditing.delete(edit, it), clipStart(edit, it)) } },
            )
            }
        }
    }

    store.importing?.let { step ->
        AlertDialog(onDismissRequest = {}, confirmButton = {}, title = { Text(stringResource(R.string.common_importing)) }, text = { Text(step) })
    }
    // Listening to a fade of the Sound dialog (TrackEditors.swift:381-390): the sound it would save, at 1×, from [from] to [until].
    val listenTo = { base: EditState, targets: List<SoundTarget> ->
        { from: Double, until: Double, change: (SoundTarget) -> ClipAudio ->
            val trial = withSound(base, targets, change) ?: base
            soundTrial = trial
            // Loaded before playing, so the first moment heard is already the fade being tried.
            voiced?.let { editor.loadSound(mixOf(trial, it), soundFiles, Denoiser.input(files)) }
            auditionReturn = null
            auditionEnd = until.takeIf { it < duration - 0.0005 }
            playhead = from
            editor.play(from)
        }
    }
    val stopListening = { if (soundTrial != null) { soundTrial = null; auditionEnd = null; editor.pause() } }
    sounds.firstOrNull { it.id == chosenSound }?.let { item ->
        if (shapingSound) {
            val targets = soundTargets(edit, emptyList(), listOf(item.id), { "" }) { names[it.sourceID] ?: soundName }
            SoundDialog(
                targets,
                measure = { change -> Headroom.measure(withSound(edit, targets, change) ?: edit, files, soundFolder, setOf(item.id), item.start..item.end) },
                save = { change -> stopListening(); commit(withSound(edit, targets, change), playhead); shapingSound = false; chosenSound = null },
                dismiss = { stopListening(); shapingSound = false }, title = stringResource(R.string.sound_volume_and_fades),
                listen = listenTo(edit, targets), playing = editor.playing, pause = { auditionEnd = null; editor.pause() },
            )
        } else {
            AudioItemDialog(
                name = names[item.sourceID] ?: soundName, item = item,
                moved = TimelineEditing.moveAudio(edit, item.id, playhead),
                startHere = TimelineEditing.trimAudio(edit, item.id, playhead, leading = true),
                endHere = TimelineEditing.trimAudio(edit, item.id, playhead, leading = false),
                removed = TimelineEditing.removeAudio(edit, item.id),
                apply = { commit(it, playhead); chosenSound = null },
                shape = { shapingSound = true },
                dismiss = { chosenSound = null },
            )
        }
    }

    val audioClip = editingAudio
    if (audioClip != null && located != null && current != null) {
        // The clip under the playhead when the dialog opened, kept while a fade being listened to moves the playhead onto the next;
        // in a scope its clips, cut at the ends of a range, and the sounds on the audio tracks selected with them, which have no noise reduction.
        val base = if (soundPiece) edit else toolScope.state
        val scopeClips = if (soundPiece) listOf(audioClip) else toolScope.clips
        val scopeSounds = if (soundPiece) emptySet() else toolSounds
        val clipName = stringResource(R.string.sound_target_clip)
        val targets = soundTargets(base, scopeClips, scopeSounds, { clipName.format(it + 1) }) { names[it.sourceID] ?: soundName }
        SoundDialog(
            targets,
            // Enhance audio and Censor act on the same sounds, in the marked range when there is one.
            tools = { kind ->
                val selection = soundSelection(edit, scopeClips, scopeSounds, marks.range?.let { EditInterval.of(it.start, it.end) })
                stopListening()
                editingAudio = null
                audioTool = kind to AudioToolWork(edit, null, selection).ranged(kind, duration)
            },
            measure = { change ->
                if (targets.isEmpty()) null
                else Headroom.measure(withSound(base, targets, change) ?: base, files, soundFolder, targets.map { it.id }.toSet(), targets.minOf { it.start }..targets.maxOf { it.end })
            },
            save = { change ->
                stopListening()
                // Nothing changed changes nothing: the cuts at the ends of a range are then not made either.
                val next = withSound(base, targets, change)
                commit(next, playhead)
                // As the original after Volume on a range: the range is let go.
                if (next != null && marks.range != null) marks = marks.cleared()
                editingAudio = null
            },
            dismiss = { stopListening(); editingAudio = null },
            appliesTo = if (soundPiece) null else toolScopeLabel,
            listen = listenTo(base, targets), playing = editor.playing, pause = { auditionEnd = null; editor.pause() },
        )
    }
    audioTool?.let { (kind, work) ->
        val done = { next: EditState? -> commitTool(if (kind == AudioToolKind.Enhance) EditorTool.EnhanceAudio else EditorTool.CensorAudio, next, playhead); audioTool = null }
        // The range moved, the frame at the edge moved shown (YouRec/TrackEditors.swift:326-332; YouRec/AudioToolsEditor.swift:147-153).
        val trim = { edge: EditorRangeTiming.Edge, time: Double, _: Boolean ->
            val next = work.trimmed(edge, time)
            audioTool = kind to next
            next.timing?.let { jump(it.previewTime(edge).coerceIn(0.0, duration)) }
            Unit
        }
        if (kind == AudioToolKind.Enhance) {
            LaunchedEffect(work) { editor.pause() }
            EnhanceInspector(work, files, voiced, playhead, apply = { done(work.enhanced(it)) }, remove = { done(if (work.region != null) work.removed() else work.enhanced(emptyList())) }, dismiss = { audioTool = null }, trim = trim)
        }
        else CensorDialog(work.censor, apply = { done(work.censored(it)) }, remove = work.region?.let { { done(work.removed()) } }, dismiss = { audioTool = null }, timing = work.timing, trim = trim)
    }
    ExportPanel(project, canvas, store, exporter, choosingExport) { choosingExport = false }
    covering?.let { CoverPicker(project, store, it) { covering = null } }
}

/** [change] made to each clip of a tool's scope, by its place in the edit, as one edit. Null when it changes none of them: the cuts at the ends of a range are then not made either. */
private fun applied(scoped: RangeEditing.Scoped, change: (EditState, Int) -> EditState?): EditState? {
    var state = scoped.state
    var changed = false
    for (id in scoped.clips) change(state, state.clips.indexOfFirst { it.id == id })?.let { state = it; changed = true }
    return state.takeIf { changed }
}

/** A cut being previewed: the edit without what would be removed, and the stretch of it to play. */
private data class Audition(val state: EditState, val review: ReviewWindows.Review)

/** The parts of the editor's screen, which [EditorFrame] lays out for the orientation. */
private enum class EditorSlot { Header, Preview, Transport, Timeline, Tools, ToolHeader, ToolPlayback }

/**
 * The editor's screen. In portrait, from the top: the header, the picture, the transport, the timeline and the tools;
 * the picture takes what is left, shared with a tool panel by [toolWeight] when one is open. In landscape, as the
 * original's (EditorView.swift:354-383): the timeline runs along the bottom, and above it the picture, under the
 * header, stands beside the transport and the tools, which take 52 % of the width. With [accessible] text the
 * original gives the controls 56 % of the width and the whole height (EditorView.swift:366-370): here the tools
 * have the height beside the picture, and the timeline runs under the picture alone. The keyboard leaves no room
 * for the timeline in landscape: it goes while the keyboard is up.
 *
 * A tool that is a [workspace] of its own, as the original's Crop (CropEditor.swift:340-379), has the screen
 * instead of the header, the transport and the timeline, which stay composed but are not laid out: its header
 * on top, then the picture with its playback under it, and its settings, at most 280 dp (340 with larger text)
 * and 43 % of the height; in landscape the settings stand beside the picture, at most 320 dp and 38 % of the width.
 */
@Composable
private fun EditorFrame(landscape: Boolean, accessible: Boolean, toolWeight: Float, modifier: Modifier, workspace: Boolean = false, content: @Composable () -> Unit) {
    Layout(content, modifier) { measurables, constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        fun slot(id: EditorSlot) = measurables.firstOrNull { it.layoutId == id }
        fun Measurable.natural(width: Int, room: Int) = measure(Constraints(width, width, 0, maxOf(0, room)))
        if (workspace) {
            // Measured as usual though not placed, so the timeline keeps the length it scrolls over and the playhead stays.
            slot(EditorSlot.Header)?.natural(width, height)
            slot(EditorSlot.Transport)?.natural(width, height)
            slot(EditorSlot.Timeline)?.natural(if (landscape && accessible) width - (width * 0.56f).toInt() else width, height)
            val head = slot(EditorSlot.ToolHeader)?.natural(width, height)
            var room = height - (head?.height ?: 0)
            val side = if (landscape) minOf(320.dp.roundToPx(), (width * 0.38f).toInt()) else width
            val left = if (landscape) width - side else width
            val settings = if (landscape) room else minOf((if (accessible) 340 else 280).dp.roundToPx(), (height * 0.43f).toInt(), room / 2)
            val panel = slot(EditorSlot.Tools)?.measure(Constraints.fixed(side, maxOf(0, settings)))
            if (!landscape) room -= panel?.height ?: 0
            val playback = slot(EditorSlot.ToolPlayback)?.natural(left, room / 2)
            val picture = slot(EditorSlot.Preview)?.measure(Constraints.fixed(left, maxOf(0, room - (playback?.height ?: 0))))
            return@Layout layout(width, height) {
                val top = head?.height ?: 0
                head?.place(0, 0)
                picture?.place(0, top)
                playback?.place(0, top + (picture?.height ?: 0))
                if (landscape) panel?.place(left, top) else panel?.place(0, top + (picture?.height ?: 0) + (playback?.height ?: 0))
            }
        }
        val header: Placeable?
        val transport: Placeable?
        val timeline: Placeable?
        val preview: Placeable?
        val tools: Placeable?
        if (!landscape) {
            var room = height
            header = slot(EditorSlot.Header)?.natural(width, room)?.also { room -= it.height }
            transport = slot(EditorSlot.Transport)?.natural(width, room)?.also { room -= it.height }
            timeline = slot(EditorSlot.Timeline)?.natural(width, room)?.also { room -= it.height }
            room = maxOf(0, room)
            val panel = slot(EditorSlot.Tools)
            tools = if (panel != null && toolWeight > 0) panel.measure(Constraints.fixed(width, (room * toolWeight / (1 + toolWeight)).toInt()))
            else panel?.natural(width, room)
            preview = slot(EditorSlot.Preview)?.measure(Constraints.fixed(width, maxOf(0, room - (tools?.height ?: 0))))
            layout(width, height) {
                var y = 0
                listOf(header, preview, transport, timeline, tools).forEach { it?.place(0, y); y += it?.height ?: 0 }
            }
        } else {
            val side = (width * (if (accessible) 0.56f else 0.52f)).toInt()
            val picture = width - side
            // With the keyboard up there is no room for it: the picture and the tool being typed into keep the screen.
            timeline = if (height < 240.dp.roundToPx()) null else slot(EditorSlot.Timeline)?.natural(if (accessible) picture else width, height / 2)
            val top = height - (timeline?.height ?: 0)
            header = slot(EditorSlot.Header)?.natural(picture, top)
            preview = slot(EditorSlot.Preview)?.measure(Constraints.fixed(picture, maxOf(0, top - (header?.height ?: 0))))
            val column = if (accessible) height else top
            transport = slot(EditorSlot.Transport)?.natural(side, column)
            val room = maxOf(0, column - (transport?.height ?: 0))
            val panel = slot(EditorSlot.Tools)
            tools = if (panel != null && toolWeight > 0) panel.measure(Constraints.fixed(side, room)) else panel?.natural(side, room)
            layout(width, height) {
                header?.place(0, 0)
                preview?.place(0, header?.height ?: 0)
                transport?.place(picture, 0)
                tools?.place(picture, transport?.height ?: 0)
                timeline?.place(0, top)
            }
        }
    }
}

@Composable
internal fun ColorSettings.label(): String =
    imported?.name ?: stringResource(if (look == ColorLook.Natural && hasBalance) R.string.color_balance else look.label)

@Composable
internal fun <T> Choices(label: String, options: List<Pair<String, T>>, selected: T, choose: (T) -> Unit) {
    Text(label, color = Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 12.dp))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (name, value) -> FilterChip(selected = value == selected, onClick = { choose(value) }, label = { Text(name) }) }
    }
}

/** What can be done to a sound on an audio track. Each edit is given ready, or null when it does not apply at the playhead. */
@Composable
private fun AudioItemDialog(
    name: String, item: AudioItem, moved: EditState?, startHere: EditState?, endHere: EditState?, removed: EditState?,
    apply: (EditState?) -> Unit, shape: () -> Unit, dismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = dismiss,
        title = { Text(name, maxLines = 2, overflow = TextOverflow.Ellipsis) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(stringResource(R.string.sound_item_range, preciseLabel(item.start), preciseLabel(item.end), item.track + 1), color = Muted, fontSize = 13.sp)
                TextButton(onClick = shape) { Text(stringResource(R.string.sound_volume_and_fades)) }
                TextButton(onClick = { apply(moved) }, enabled = moved != null) { Text(stringResource(R.string.sound_move_to_playhead)) }
                TextButton(onClick = { apply(startHere) }, enabled = startHere != null) { Text(stringResource(R.string.sound_cut_before)) }
                TextButton(onClick = { apply(endHere) }, enabled = endHere != null) { Text(stringResource(R.string.sound_cut_after)) }
                TextButton(onClick = { apply(removed) }) { Text(stringResource(R.string.common_remove), color = RecordRed) }
            }
        },
        confirmButton = { TextButton(onClick = dismiss) { Text(stringResource(R.string.common_done)) } },
    )
}

/**
 * A transition being worked on in the Transition tool: at which join, as it
 * is now, as the timeline shows it (a change of length waits for the slider
 * to rest), as it was saved ([initial], null when new) and as a new one starts ([fresh]).
 */
private data class Transitioning(val join: Int, val settings: TransitionSettings, val shown: TransitionSettings, val initial: TransitionSettings?, val fresh: TransitionSettings) {
    /** With new settings; shown at once when they leave every clip where it is. */
    fun changed(next: TransitionSettings): Transitioning =
        copy(settings = next, shown = if (TransitionTiming.of(next) == TransitionTiming.of(shown)) next else shown)

    companion object {
        /** The tool opened on [join] of [state]: its transition, or a new one as the original starts it. */
        fun at(state: EditState, join: Int, canvas: Pair<Int, Int>?): Transitioning? {
            val found = TimelineEditing.layout(state.clips).join(join) ?: return null
            val existing = TimelineEditing.joinSettings(state.clips, join)
            val fresh = TransitionDefaults.new(TimelineEditing.joinMaximum(state.clips, join), canvas?.let { FrameSize(it.first.toDouble(), it.second.toDouble()) })
            return Transitioning(join, existing ?: fresh, existing ?: fresh, existing, fresh)
        }
    }
}

/** [state] with [settings] on [join]; when they leave less than a frame of transition, with a plain cut there. */
private fun drafted(state: EditState, join: Int, settings: TransitionSettings): EditState =
    TimelineEditing.setJoin(state, join, settings)
        ?: if (TimelineEditing.joinSettings(state.clips, join)?.copy(nextClipID = null) == settings.copy(nextClipID = null)) state else TimelineEditing.setJoin(state, join, null) ?: state

/**
 * A title being worked on in the Title tool: as it is now and the seconds of
 * the movie it shows over. A new one ([clipID] and [existing] null) goes on
 * every clip those seconds cover; one opened from its bar is worked on on
 * that clip only, and [opened] is what it showed over then.
 */
/**
 * An effect's part being edited from its badge: [operation] on [base], the edit as it was, its tool opened on
 * [inspector], with [title] saying which part, as the original's request (YouRec/ScopedEffect.swift:276-292 at 57e5d91).
 */
private class ScopedEdit(val operation: ScopedEffectOperation, val base: EditState, val title: String) {
    val inspector: EditState = operation.inspectorState(base)
}

private data class Titling(
    val title: TextOverlay, val range: ClosedFloatingPointRange<Double>, val clipID: String?, val existing: TextOverlay?,
    val opened: ClosedFloatingPointRange<Double>?,
) {
    /** The edit with the title as it is now; null when that changes nothing. */
    fun applied(edit: EditState): EditState? = TimelineEditing.placeTitle(edit, title, range, clipID?.let { setOf(it) }, opened)
}

/** A playback rate as the person reads it: 0.5×, 2×. */
internal fun speedLabel(rate: Double): String = (if (rate % 1.0 == 0.0) rate.toInt().toString() else rate.toString()) + "×"

/** Link of [targets] on [base] waiting for the question whether to link only the time from [start] to [end] that they share. */
private data class PendingLink(val base: EditState, val targets: EditTargets, val start: Double, val end: Double)

/** How far the playhead moves before the chains are processed for the next stretch, and how far past it they are, in seconds. */
private const val LISTEN_STEP = 10.0
private const val LISTEN_AHEAD = 30.0

/** What each refusal of Link says, in the user's language. */
@Composable
private fun linkErrorTexts(): Map<TimelineLinkError, String> = TimelineLinkError.entries.associateWith { error ->
    stringResource(
        when (error) {
            TimelineLinkError.TooFew -> R.string.link_too_few
            TimelineLinkError.NonContiguous -> R.string.link_non_contiguous
            TimelineLinkError.NoIntersection -> R.string.link_no_intersection
            TimelineLinkError.ConfirmationRequired -> R.string.link_intersection_title
            TimelineLinkError.TransitionBoundary -> R.string.link_transition_boundary
        },
    )
}

/** The words of an effect's options, read once where they are composed. */
private class EffectOptionWords(
    val removeThisClip: String, val removeThisAudioClip: String, val removeSelected: String, val removeMarked: String,
    val editWhole: String, val adjust: String, val removeWhole: String,
    val editThisClip: String, val editThisAudioClip: String, val editSelected: String, val editMarked: String,
)

/** "Drag either handle." with Cancel and Done, while an effect's range is adjusted (YouRec/EditorView.swift:1166-1191 at 57e5d91). */
@Composable
private fun EffectRangeActions(cancel: () -> Unit, done: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.effect_range_hint), Modifier.weight(1f), color = Color(0xFFA0A4AB), fontSize = 13.sp)
        TextButton(onClick = cancel) { Text(stringResource(R.string.effect_range_cancel)) }
        Button(onClick = done) { Text(stringResource(R.string.effect_range_done)) }
    }
}
