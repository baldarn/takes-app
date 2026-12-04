package app.takes.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RemoteEditorEditsTest {
    private val source = SourceMedia(id = "S1", filename = "s1.mp4", duration = 10.0, recordedAt = 0L)
    private val clip = TimelineClip(id = "C1", sourceID = source.id, start = 0.0, end = 10.0)
    private val base = EditState(listOf(clip))

    @Test
    fun assembleBuildsOrderedCutFromPassages() {
        val next = RemoteEditOperation(
            op = "assemble",
            ranges = listOf(RemoteSpan(6.0, 8.0), RemoteSpan(1.0, 4.0)),
        ).apply(base, Size(1920.0, 1080.0))
        assertEquals(5.0, next.duration, 1e-4)
        assertEquals(2, next.clips.size)
        assertEquals(6.0, next.clips[0].start, 1e-4)
        assertEquals(8.0, next.clips[0].end, 1e-4)
        assertEquals(1.0, next.clips[1].start, 1e-4)
        assertEquals(4.0, next.clips[1].end, 1e-4)
    }

    @Test
    fun reframeSetsOutputSizeAndCrop() {
        val next = RemoteEditOperation(
            op = "reframe",
            shape = "portrait",
            x = 0.4,
            y = 0.6,
            zoom = 1.5,
        ).apply(base, Size(1920.0, 1080.0))
        assertEquals(OutputShape.canvas(Size(1920.0, 1080.0), OutputShape.Portrait.aspect), next.outputSize)
        val crop = next.clips.single().crop!!
        assertEquals(0.4, crop.x, 1e-6)
        assertEquals(0.6, crop.y, 1e-6)
        assertEquals(1.5, crop.zoom, 1e-6)
    }

    @Test
    fun speedAndMarkAndGradeApplyCleanly() {
        val sped = RemoteEditOperation(op = "speed", rate = 2.0).apply(base, Size(1920.0, 1080.0))
        assertEquals(5.0, sped.duration, 1e-4)
        val marked = RemoteEditOperation(op = "mark", time = 2.5, text = "Hook").apply(sped, Size(1920.0, 1080.0))
        assertEquals(1, marked.toTimeline().bookmarks.size)
        val graded = RemoteEditOperation(
            op = "grade",
            look = "Warm",
            amount = 0.7,
            range = RemoteSpan(1.0, 3.0),
            rise = 0.5,
        ).apply(marked, Size(1920.0, 1080.0))
        assertTrue(graded.clips.any { it.color?.look == ColorLook.Warm })
    }
}
