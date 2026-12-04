package app.takes

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.media.MediaMetadataRetriever
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.takes.core.EditState
import app.takes.core.Project
import app.takes.core.RemoteEditException
import app.takes.core.RemoteEditorCommand
import app.takes.core.Size
import app.takes.core.SubtitleEditing
import app.takes.core.TrackEditState
import app.takes.core.toTimeline
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.net.Inet4Address
import java.net.NetworkInterface
import java.net.URLDecoder
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import javax.net.ssl.SSLServerSocket
import javax.net.ssl.SSLSocket
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

internal class RemoteReply(
    val status: Int,
    val contentType: String,
    val body: ByteArray,
    val headers: Map<String, String> = emptyMap(),
) {
    companion object {
        fun json(status: Int = 200, element: JSONObject, headers: Map<String, String> = emptyMap()): RemoteReply =
            RemoteReply(status, "application/json; charset=utf-8", element.toString().toByteArray(Charsets.UTF_8), headers)

        fun error(status: Int, message: String): RemoteReply =
            json(status, JSONObject().put("error", message))
    }
}

internal class RemoteEditorAPI {
    private var store: ProjectStore? = null
    private var projectId: String? = null
    private val allowedProjects = LinkedHashSet<String>()
    private var currentEdit: (() -> EditState)? = null
    private var currentPlayhead: (() -> Double)? = null
    private var canEdit: (() -> Boolean)? = null
    private var applyCommit: ((EditState, String, Double?) -> Boolean)? = null
    private var controlTransport: ((String, Double?) -> Double)? = null
    private var announce: ((String) -> Unit)? = null

    private val receipts = ConcurrentHashMap<String, RemoteReply>()
    private val drafts = ConcurrentHashMap<String, Draft>()
    private val sheets = ConcurrentHashMap<String, ByteArray>()

    private data class Draft(val id: String, val revision: String, val state: EditState, val name: String)

    fun attach(
        id: String,
        edit: () -> EditState,
        playhead: () -> Double,
        canEdit: () -> Boolean,
        commit: (EditState, String, Double?) -> Boolean,
        transport: (String, Double?) -> Double,
        announce: (String) -> Unit,
    ) {
        projectId = id
        this.currentEdit = edit
        this.currentPlayhead = playhead
        this.canEdit = canEdit
        this.applyCommit = commit
        this.controlTransport = transport
        this.announce = announce
    }

    fun begin(store: ProjectStore, project: Project) {
        end()
        this.store = store
        this.projectId = project.id
        allowedProjects += project.id
    }

    fun end() {
        receipts.clear()
        drafts.clear()
        sheets.clear()
        projectId = null
        allowedProjects.clear()
        store = null
    }

    fun detach() {
        currentEdit = null
        currentPlayhead = null
        canEdit = null
        applyCommit = null
        controlTransport = null
        announce = null
    }

    private fun currentProject(): Project {
        val p = store?.selected ?: throw RemoteEditException("No project is open.", 409)
        if (p.id != projectId) throw RemoteEditException("The authorized project is no longer open.", 409)
        return p
    }

    private fun revision(project: Project): String = "${project.id}.${project.historyCursor}.${project.updatedAt}"

    fun handle(method: String, path: String, query: Map<String, String>, bodyBytes: ByteArray): RemoteReply {
        return try {
            when {
                method == "GET" && path == "/get-api-doc" -> documentation()
                method == "GET" && path == "/timeline" -> timeline()
                method == "GET" && path == "/projects" -> projects()
                method == "GET" && path == "/transcript" -> transcript(query)
                method == "GET" && path == "/frame" -> frame(query)
                method == "GET" && path == "/sheet" -> sheet(query)
                method == "GET" && path == "/sheet-image" -> sheetImage(query)
                method == "POST" && path == "/draft" -> handleCommand(bodyBytes) { cmd, project -> createDraft(cmd, project) }
                method == "POST" && path == "/commit" -> handleCommand(bodyBytes) { cmd, project -> commitDraft(cmd, project) }
                method == "POST" && path == "/edits" -> handleCommand(bodyBytes) { cmd, project -> commitOperations(cmd, project) }
                method == "POST" && path == "/seek" -> handleCommand(bodyBytes) { cmd, _ ->
                    val t = cmd.time ?: throw RemoteEditException("Supply time.")
                    val at = controlTransport?.invoke("seek", t) ?: t
                    RemoteReply.json(element = JSONObject().put("time", at))
                }
                method == "POST" && path == "/play" -> handleCommand(bodyBytes) { _, _ ->
                    val at = controlTransport?.invoke("play", null) ?: 0.0
                    RemoteReply.json(element = JSONObject().put("time", at))
                }
                method == "POST" && path == "/pause" -> handleCommand(bodyBytes) { _, _ ->
                    val at = controlTransport?.invoke("pause", null) ?: 0.0
                    RemoteReply.json(element = JSONObject().put("time", at))
                }
                else -> RemoteReply.error(404, "Unknown route: $method $path")
            }
        } catch (e: RemoteEditException) {
            RemoteReply.error(e.status, e.message ?: "Remote edit error.")
        } catch (e: Throwable) {
            RemoteReply.error(500, e.message ?: "Internal error.")
        }
    }

    private fun documentation(): RemoteReply {
        val p = currentProject()
        val rev = revision(p)
        val reads = JSONObject()
            .put("GET /timeline", "Tracks with stable IDs and source runs, marks, playhead, output size, duration, revision.")
            .put("GET /projects", "The original project and this session's copies.")
            .put("GET /sheet?start=0&end=8&size=4", "JSON tile map and JPEG URL. size 2..8.")
            .put("GET /frame?time=1.2", "Rendered JPEG. Optional draft=<UUID>.")
            .put("GET /transcript", "Timestamped phrases and words when subtitles exist.")
        val writes = JSONObject()
            .put("envelope", "POST application/json with requestID and revision from /timeline.")
            .put("/edits", "Add name and operations array. Commits atomically.")
            .put("/draft", "Accepts identical input without committing and returns a draft UUID.")
            .put("/commit", "Takes draft UUID from /draft and commits it.")
            .put("/seek", "Add time to show a frame in the phone editor.")
            .put("/play and /pause", "Control the phone's transport. Pause returns the stopped timestamp.")
        return RemoteReply.json(
            element = JSONObject()
                .put("api", "YouRec/1")
                .put("project", p.title)
                .put("id", p.id)
                .put("revision", rev)
                .put("time", "All times are seconds on the edited timeline. Ranges are [start,end).")
                .put("session", "Reuse the HTTPS pin and session cookie from this connection. All routes are relative. Keep the editor open.")
                .put("workflow", "GET /timeline, /transcript and /sheet. Inspect a passage, then POST /draft. Inspect the draft, POST /commit when satisfied. Each commit is one Undo.")
                .put("reads", reads)
                .put("writes", writes),
        )
    }

    private fun timeline(): RemoteReply {
        val p = currentProject()
        val state = currentEdit?.invoke() ?: p.edit
        val tl = state.toTimeline()
        val rev = revision(p)
        val playhead = currentPlayhead?.invoke() ?: 0.0
        val out = state.outputSize
        val videoArr = JSONArray()
        for (v in tl.video) {
            videoArr.put(
                JSONObject()
                    .put("id", v.id)
                    .put("sourceID", v.content.sourceID)
                    .put("start", v.start.seconds)
                    .put("end", v.end.seconds)
                    .put("sourceStart", v.content.start)
                    .put("sourceEnd", v.content.end)
                    .put("rate", v.content.rate)
                    .put("layer", v.layer),
            )
        }
        val audioArr = JSONArray()
        for (a in tl.audio) {
            val obj = JSONObject()
                .put("id", a.id)
                .put("sourceID", a.sourceID)
                .put("start", a.start.seconds)
                .put("end", a.end.seconds)
                .put("volumeDB", a.volumeDB)
                .put("muted", a.muted)
            a.followsVideo?.let { obj.put("followsVideo", it) }
            audioArr.put(obj)
        }
        val doc = JSONObject()
            .put("id", p.id)
            .put("title", p.title)
            .put("revision", rev)
            .put("duration", state.duration)
            .put("playhead", playhead)
            .put("video", videoArr)
            .put("audio", audioArr)
        out?.let { doc.put("outputSize", JSONObject().put("width", it.width).put("height", it.height)) }
        return RemoteReply.json(element = doc)
    }

    private fun projects(): RemoteReply {
        val s = store ?: throw RemoteEditException("No store.", 409)
        val arr = JSONArray()
        for (p in s.projects) {
            if (p.id in allowedProjects) {
                arr.put(JSONObject().put("id", p.id).put("title", p.title))
            }
        }
        return RemoteReply.json(element = JSONObject().put("projects", arr))
    }

    private fun transcript(query: Map<String, String>): RemoteReply {
        val p = currentProject()
        val state = currentEdit?.invoke() ?: p.edit
        val start = query["start"]?.toDoubleOrNull() ?: 0.0
        val end = query["end"]?.toDoubleOrNull() ?: state.duration
        val cues = SubtitleEditing.cues(state).filter { it.end > start && it.start < end }
        val arr = JSONArray()
        for (cue in cues) {
            arr.put(
                JSONObject()
                    .put("id", cue.id)
                    .put("start", cue.start)
                    .put("end", cue.end)
                    .put("text", cue.text),
            )
        }
        return RemoteReply.json(element = JSONObject().put("cues", arr))
    }

    private fun stateFor(query: Map<String, String>, project: Project): EditState {
        val draftId = query["draft"]
        if (draftId != null) {
            val d = drafts[draftId] ?: throw RemoteEditException("Unknown draft.", 404)
            return d.state
        }
        return currentEdit?.invoke() ?: project.edit
    }

    private fun renderFrameBitmap(state: EditState, project: Project, time: Double, maxEdge: Int): Pair<Bitmap, Double>? {
        val s = store ?: return null
        val loc = TrackEditState.locate(state, time.coerceIn(0.0, max(0.0, state.duration - 0.001))) ?: return null
        val clip = state.clips[loc.index]
        val source = project.sources.firstOrNull { it.id == clip.sourceID } ?: return null
        val file = s.file(project, source)
        if (!file.exists()) return null
        val sourceSec = clip.sourceTime(loc.offset)
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            val bmp = retriever.getFrameAtTime((sourceSec * 1_000_000.0).toLong(), MediaMetadataRetriever.OPTION_CLOSEST) ?: return null
            val scale = min(1.0f, maxEdge.toFloat() / max(bmp.width, bmp.height).coerceAtLeast(1))
            val scaled = if (scale < 0.99f) {
                Bitmap.createScaledBitmap(bmp, max(1, (bmp.width * scale).toInt()), max(1, (bmp.height * scale).toInt()), true).also { bmp.recycle() }
            } else bmp
            scaled to time
        } catch (_: Throwable) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun frame(query: Map<String, String>): RemoteReply {
        val p = currentProject()
        val state = stateFor(query, p)
        val time = query["time"]?.toDoubleOrNull() ?: throw RemoteEditException("Supply time.")
        val full = query["size"] == "full"
        val (bmp, actualTime) = renderFrameBitmap(state, p, time, if (full) 1920 else 640)
            ?: throw RemoteEditException("Could not render frame.", 422)
        val out = ByteArrayOutputStream()
        bmp.compress(Bitmap.CompressFormat.JPEG, 85, out)
        bmp.recycle()
        return RemoteReply(200, "image/jpeg", out.toByteArray(), mapOf("X-YouRec-Time" to actualTime.toString()))
    }

    private fun sheet(query: Map<String, String>): RemoteReply {
        val p = currentProject()
        val state = stateFor(query, p)
        val size = (query["size"]?.toIntOrNull() ?: 4).coerceIn(2, 8)
        val start = (query["start"]?.toDoubleOrNull() ?: 0.0).coerceIn(0.0, state.duration)
        val end = (query["end"]?.toDoubleOrNull() ?: state.duration).coerceIn(start, state.duration)
        if (end <= start) throw RemoteEditException("Empty range.")
        val count = size * size
        val step = (end - start) / count
        val tiles = ArrayList<Pair<Double, Bitmap>>()
        for (i in 0 until count) {
            val t = start + (i + 0.5) * step
            val rendered = renderFrameBitmap(state, p, t, 320) ?: continue
            tiles += rendered.second to rendered.first
        }
        if (tiles.isEmpty()) throw RemoteEditException("Could not render contact sheet.", 422)
        val tileW = tiles.first().second.width
        val tileH = tiles.first().second.height
        val cols = size
        val rows = ceil(tiles.size / cols.toDouble()).toInt()
        val sheetBmp = Bitmap.createBitmap(cols * tileW, rows * tileH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(sheetBmp)
        canvas.drawColor(AndroidColor.BLACK)
        val paint = Paint()
        tiles.forEachIndexed { idx, (_, bmp) ->
            val c = idx % cols
            val r = idx / cols
            canvas.drawBitmap(bmp, (c * tileW).toFloat(), (r * tileH).toFloat(), paint)
            bmp.recycle()
        }
        val jpeg = ByteArrayOutputStream()
        sheetBmp.compress(Bitmap.CompressFormat.JPEG, 82, jpeg)
        sheetBmp.recycle()
        val sheetId = UUID.randomUUID().toString()
        sheets.clear()
        sheets[sheetId] = jpeg.toByteArray()
        val tilesArr = JSONArray()
        tiles.forEachIndexed { idx, (t, _) ->
            tilesArr.put(
                JSONObject()
                    .put("index", idx)
                    .put("time", t)
                    .put("start", start + idx * step)
                    .put("end", start + (idx + 1) * step),
            )
        }
        return RemoteReply.json(
            element = JSONObject()
                .put("image", "/sheet-image?id=$sheetId")
                .put("tiles", tilesArr),
        )
    }

    private fun sheetImage(query: Map<String, String>): RemoteReply {
        val id = query["id"] ?: throw RemoteEditException("Missing id.")
        val bytes = sheets[id] ?: throw RemoteEditException("Sheet expired.", 404)
        return RemoteReply(200, "image/jpeg", bytes)
    }

    private fun handleCommand(bodyBytes: ByteArray, block: (RemoteEditorCommand, Project) -> RemoteReply): RemoteReply {
        val cmd = try {
            RemoteEditorCommand.decode(bodyBytes.toString(Charsets.UTF_8))
        } catch (_: Throwable) {
            throw RemoteEditException("Invalid JSON command.", 400)
        }
        receipts[cmd.requestID]?.let { return it }
        val p = currentProject()
        if (cmd.revision != revision(p)) {
            throw RemoteEditException("Project changed since that revision. Reread /timeline.", 409)
        }
        val reply = block(cmd, p)
        receipts[cmd.requestID] = reply
        return reply
    }

    private fun createDraft(cmd: RemoteEditorCommand, project: Project): RemoteReply {
        val ops = cmd.operations ?: throw RemoteEditException("Supply operations.")
        var state = currentEdit?.invoke() ?: project.edit
        val canvas = state.outputSize ?: Size(1080.0, 1920.0)
        for (op in ops) {
            state = op.apply(state, canvas)
        }
        val id = UUID.randomUUID().toString()
        val name = cmd.name ?: "Remote edit"
        drafts[id] = Draft(id, revision(project), state, name)
        return RemoteReply.json(
            element = JSONObject()
                .put("draft", id)
                .put("duration", state.duration),
        )
    }

    private fun commitDraft(cmd: RemoteEditorCommand, project: Project): RemoteReply {
        if (canEdit?.invoke() != true) throw RemoteEditException("Close the active tool on the phone before committing.", 409)
        val draftId = cmd.draft ?: throw RemoteEditException("Supply draft UUID.")
        val d = drafts[draftId] ?: throw RemoteEditException("Unknown draft.", 404)
        if (d.revision != revision(project)) throw RemoteEditException("Draft is stale. Reread /timeline.", 409)
        val committed = applyCommit?.invoke(d.state, d.name, null) ?: false
        if (!committed) throw RemoteEditException("Could not commit edit.", 409)
        drafts.remove(draftId)
        val updated = currentProject()
        announce?.invoke(d.name)
        return RemoteReply.json(
            element = JSONObject()
                .put("revision", revision(updated))
                .put("duration", d.state.duration),
        )
    }

    private fun commitOperations(cmd: RemoteEditorCommand, project: Project): RemoteReply {
        if (canEdit?.invoke() != true) throw RemoteEditException("Close the active tool on the phone before committing.", 409)
        val ops = cmd.operations ?: throw RemoteEditException("Supply operations.")
        var state = currentEdit?.invoke() ?: project.edit
        val canvas = state.outputSize ?: Size(1080.0, 1920.0)
        for (op in ops) {
            state = op.apply(state, canvas)
        }
        val name = cmd.name ?: "Remote edit"
        val committed = applyCommit?.invoke(state, name, null) ?: false
        if (!committed) throw RemoteEditException("Could not commit edit.", 409)
        val updated = currentProject()
        announce?.invoke(name)
        return RemoteReply.json(
            element = JSONObject()
                .put("revision", revision(updated))
                .put("duration", state.duration),
        )
    }
}

internal class RemoteEditorServer {
    val api = RemoteEditorAPI()

    var running by mutableStateOf(false)
        private set
    var address by mutableStateOf("")
        private set
    var pin by mutableStateOf("")
        private set
    var pending by mutableStateOf<String?>(null)
        private set
    var peer by mutableStateOf<String?>(null)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    val instructions: String
        get() = buildString {
            appendLine("Read the API documentation from $address/get-api-doc")
            appendLine("TLS SPKI SHA-256 pin: $pin")
            append("Wait for me to tap Allow on the phone, then reuse the session cookie for all requests.")
        }

    private var serverSocket: SSLServerSocket? = null
    private var scope: CoroutineScope? = null
    private var sessionCookie: String? = null
    private var pendingApproval: CompletableDeferred<Boolean>? = null

    fun start(store: ProjectStore, project: Project) {
        stop()
        error = null
        running = true
        val serverScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        scope = serverScope
        api.begin(store, project)

        serverScope.launch {
            try {
                val identity = RemoteEditorIdentity.create()
                val socket = identity.socketFactory.createServerSocket(0) as SSLServerSocket
                serverSocket = socket
                val ip = localIPv4Address() ?: "127.0.0.1"
                val port = socket.localPort
                withContext(Dispatchers.Main) {
                    pin = identity.pin
                    address = "https://$ip:$port"
                }
                while (running) {
                    val client = socket.accept() as SSLSocket
                    serverScope.launch { handleClient(client) }
                }
            } catch (t: Throwable) {
                if (running) {
                    withContext(Dispatchers.Main) {
                        error = t.message ?: "Server error"
                        running = false
                    }
                }
            }
        }
    }

    fun approve(allow: Boolean) {
        val currentPending = pending
        pending = null
        if (allow) {
            if (sessionCookie == null) sessionCookie = UUID.randomUUID().toString()
            peer = currentPending ?: "Computer"
        }
        pendingApproval?.complete(allow)
        pendingApproval = null
    }

    fun stop() {
        running = false
        pendingApproval?.complete(false)
        pendingApproval = null
        runCatching { serverSocket?.close() }
        serverSocket = null
        scope?.cancel()
        scope = null
        sessionCookie = null
        pending = null
        peer = null
        address = ""
        pin = ""
        api.end()
    }

    private suspend fun handleClient(socket: SSLSocket) {
        socket.use { s ->
            val input = s.inputStream.bufferedReader()
            val requestLine = input.readLine() ?: return
            val parts = requestLine.split(" ")
            if (parts.size < 2) return
            val method = parts[0].uppercase()
            val rawTarget = parts[1]
            val qIdx = rawTarget.indexOf('?')
            val path = if (qIdx >= 0) rawTarget.substring(0, qIdx) else rawTarget
            val query = if (qIdx >= 0) parseQuery(rawTarget.substring(qIdx + 1)) else emptyMap()

            val headers = HashMap<String, String>()
            while (true) {
                val line = input.readLine() ?: break
                if (line.isEmpty()) break
                val colon = line.indexOf(':')
                if (colon > 0) {
                    headers[line.substring(0, colon).trim().lowercase()] = line.substring(colon + 1).trim()
                }
            }
            val contentLength = headers["content-length"]?.toIntOrNull()?.coerceIn(0, 4 * 1024 * 1024) ?: 0
            val bodyChars = CharArray(contentLength)
            var read = 0
            while (read < contentLength) {
                val n = input.read(bodyChars, read, contentLength - read)
                if (n < 0) break
                read += n
            }
            val bodyBytes = String(bodyChars, 0, read).toByteArray(Charsets.UTF_8)

            val cookie = headers["cookie"].orEmpty()
            val validCookie = sessionCookie != null && cookie.contains("YouRecSession=$sessionCookie")

            val reply: RemoteReply
            if (!validCookie) {
                if (method == "GET" && path == "/get-api-doc" && peer == null) {
                    val clientIp = s.inetAddress?.hostAddress ?: "Computer"
                    val decision = CompletableDeferred<Boolean>()
                    withContext(Dispatchers.Main) {
                        pendingApproval?.complete(false)
                        pendingApproval = decision
                        pending = clientIp
                    }
                    val allowed = decision.await()
                    if (allowed && sessionCookie != null) {
                        val base = api.handle(method, path, query, bodyBytes)
                        val setCookie = "YouRecSession=$sessionCookie; Path=/; HttpOnly; Secure; SameSite=Strict"
                        reply = RemoteReply(base.status, base.contentType, base.body, base.headers + ("Set-Cookie" to setCookie))
                    } else {
                        reply = RemoteReply.error(403, "Connection declined.")
                    }
                } else {
                    reply = RemoteReply.error(401, "Unauthorized. Request /get-api-doc and approve on the phone.")
                }
            } else {
                reply = withContext(Dispatchers.Main) { api.handle(method, path, query, bodyBytes) }
            }

            val out = s.outputStream
            val headerText = buildString {
                append("HTTP/1.1 ${reply.status} ${statusText(reply.status)}\r\n")
                append("Content-Type: ${reply.contentType}\r\n")
                append("Content-Length: ${reply.body.size}\r\n")
                append("Connection: close\r\n")
                for ((k, v) in reply.headers) {
                    append("$k: $v\r\n")
                }
                append("\r\n")
            }
            out.write(headerText.toByteArray(Charsets.US_ASCII))
            out.write(reply.body)
            out.flush()
        }
    }

    private fun parseQuery(raw: String): Map<String, String> {
        if (raw.isEmpty()) return emptyMap()
        val map = LinkedHashMap<String, String>()
        for (pair in raw.split('&')) {
            val eq = pair.indexOf('=')
            if (eq > 0) {
                val k = URLDecoder.decode(pair.substring(0, eq), "UTF-8")
                val v = URLDecoder.decode(pair.substring(eq + 1), "UTF-8")
                map[k] = v
            }
        }
        return map
    }

    private fun statusText(code: Int): String = when (code) {
        200 -> "OK"
        400 -> "Bad Request"
        401 -> "Unauthorized"
        403 -> "Forbidden"
        404 -> "Not Found"
        409 -> "Conflict"
        422 -> "Unprocessable Entity"
        else -> "Error"
    }

    private fun localIPv4Address(): String? {
        val interfaces = runCatching { NetworkInterface.getNetworkInterfaces() }.getOrNull() ?: return null
        while (interfaces.hasMoreElements()) {
            val iface = interfaces.nextElement()
            if (!iface.isUp || iface.isLoopback) continue
            val addrs = iface.inetAddresses
            while (addrs.hasMoreElements()) {
                val addr = addrs.nextElement()
                if (addr is Inet4Address && !addr.isLoopbackAddress && addr.isSiteLocalAddress) {
                    return addr.hostAddress
                }
            }
        }
        return null
    }
}
