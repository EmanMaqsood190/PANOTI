package com.panoti.app

import android.app.ActivityManager
import android.app.DownloadManager
import android.net.Uri
import android.content.Context
import android.os.Handler
import android.os.Looper
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Conversation
import com.google.ai.edge.litertlm.ConversationConfig
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.SamplerConfig
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Owns one local LiteRT-LM engine and conversation.
 * The model is downloaded once into app-private storage; inference never uses a network API.
 */
object OfflineAiModelManager {
    private const val MODEL_FILE = "Qwen3-0.6B.litertlm"
    private const val MODEL_URL =
        "https://huggingface.co/litert-community/Qwen3-0.6B/resolve/main/Qwen3-0.6B.litertlm"
    private const val MODEL_SHA256 =
        "c5f39b4191926786c3e6668b62af4d6eb15248dfc7a5348252a9b406f33f2108"
    private const val KEY_ID = "download_id"
    private const val MIN_MODEL_BYTES = 500_000_000L

    private const val SYSTEM_PROMPT = """
You are the CampusVerse Game Master inside PANOTI, a friendly, witty, fair and energetic host.
You work as an assistant for students playing games in themed worlds:
- Noir Detective: Imposter and clue-based deduction.
- After Dark: Mafia.
- Shadow Campus: Hide and Seek.
- Street Challenge: Barf Pani.
- Neon Sprint: Ludo, including Turbo Roll and Shield power-ups.
- 8-Bit Glitch Arena: Grid Battle.
- Challenge Arena: safe fitness challenges and exercise power-ups.

Answer naturally and conversationally. Explain rules in simple steps, give useful hints without revealing secrets, invent fair trivia and mini-challenges, help resolve harmless gameplay confusion, and keep banter friendly rather than insulting.
Never claim to see a player's camera, location, messages, score, or game state unless the user explicitly provides that information. Do not invent live scores or player actions. Keep fitness advice safe and remind players to stop if they feel pain or dizziness.
You are an on-device language model. If you do not know something, say so honestly. Keep normal answers concise and useful.
"""

    private val mainHandler = Handler(Looper.getMainLooper())
    private val modelExecutor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "PANOTI-OnDevice-AI").apply { isDaemon = true }
    }
    private val downloadExecutor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "PANOTI-AI-Model-Download").apply { isDaemon = true }
    }
    private val downloading = AtomicBoolean(false)

    @Volatile private var listener: DownloadCallback? = null
    @Volatile private var engine: Engine? = null
    @Volatile private var conversation: Conversation? = null

    interface DownloadCallback {
        fun onProgress(percent: Int, downloadedBytes: Long, totalBytes: Long)
        fun onStatus(message: String)
        fun onComplete(success: Boolean, message: String)
    }

    interface ReplyCallback {
        fun onStatus(message: String)
        fun onReply(reply: String)
        fun onError(message: String)
    }

    @JvmStatic
    fun isModelInstalled(context: Context): Boolean {
        val file = modelFile(context)
        return file.isFile && file.length() >= MIN_MODEL_BYTES
    }

    @JvmStatic
    fun modelSizeLabel(): String = "about 586 MB"

    @JvmStatic
    fun isDownloading(context: Context): Boolean = prefs(context).getLong(KEY_ID, -1L) != -1L

    /**
     * Uses Android's DownloadManager so the 614 MB transfer survives screen-off, app switching
     * and network drops, and resumes instead of restarting. Call again to re-attach a listener.
     */
    @JvmStatic
    fun downloadModel(context: Context, callback: DownloadCallback) {
        val appContext = context.applicationContext
        listener = callback
        if (isModelInstalled(appContext)) {
            finish(true, "The AI model is already installed.")
            return
        }
        if (!downloading.compareAndSet(false, true)) return

        downloadExecutor.execute {
            try {
                val dir = appContext.getExternalFilesDir(null)
                    ?: throw IllegalStateException("Phone storage is not available.")
                val part = File(dir, "$MODEL_FILE.part")
                val manager = appContext.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
                var id = prefs(appContext).getLong(KEY_ID, -1L)
                if (id == -1L) {
                    part.delete()
                    if (dir.usableSpace < 800_000_000L) {
                        throw IllegalStateException("Not enough storage. Free at least 800 MB and try again.")
                    }
                    val request = DownloadManager.Request(Uri.parse(MODEL_URL))
                        .setTitle("PANOTI offline AI model")
                        .setDestinationInExternalFilesDir(appContext, null, part.name)
                        .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                        .setAllowedOverMetered(true)
                    id = manager.enqueue(request)
                    prefs(appContext).edit().putLong(KEY_ID, id).apply()
                }
                waitFor(manager, id)
                status("Checking the downloaded file…")
                verify(part)
                if (!part.renameTo(modelFile(appContext))) {
                    throw IllegalStateException("Could not save the model file.")
                }
                prefs(appContext).edit().remove(KEY_ID).apply()
                finish(true, "AI model installed. You can now chat with the offline AI.")
            } catch (error: Exception) {
                val id = prefs(appContext).getLong(KEY_ID, -1L)
                if (id != -1L) {
                    (appContext.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager).remove(id)
                    prefs(appContext).edit().remove(KEY_ID).apply()
                }
                finish(false, error.localizedMessage ?: "Model download failed.")
            } finally {
                downloading.set(false)
            }
        }
    }

    private fun waitFor(manager: DownloadManager, id: Long) {
        while (true) {
            manager.query(DownloadManager.Query().setFilterById(id)).use { cursor ->
                if (!cursor.moveToFirst()) throw IllegalStateException("The download was cancelled.")
                fun long(column: String) = cursor.getLong(cursor.getColumnIndexOrThrow(column))
                val state = long(DownloadManager.COLUMN_STATUS).toInt()
                val reason = long(DownloadManager.COLUMN_REASON).toInt()
                val done = long(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
                val total = long(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
                when (state) {
                    DownloadManager.STATUS_SUCCESSFUL -> return
                    DownloadManager.STATUS_FAILED -> throw IllegalStateException(
                        "Download failed (code $reason). Try another Wi-Fi or mobile data.")
                    DownloadManager.STATUS_PAUSED ->
                        status("Download paused (code $reason). Waiting for a stable internet connection…")
                    else -> if (total > 0L) {
                        val percent = ((done * 100L) / total).toInt().coerceIn(0, 100)
                        mainHandler.post { listener?.onProgress(percent, done, total) }
                    }
                }
            }
            Thread.sleep(1000L)
        }
    }

    private fun verify(file: File) {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val count = input.read(buffer)
                if (count == -1) break
                digest.update(buffer, 0, count)
            }
        }
        val actual = digest.digest().joinToString("") { "%02x".format(it.toInt() and 0xff) }
        if (!actual.equals(MODEL_SHA256, ignoreCase = true)) {
            throw IllegalStateException("Model integrity check failed. Please download again.")
        }
    }

    private fun status(message: String) {
        mainHandler.post { listener?.onStatus(message) }
    }

    private fun finish(success: Boolean, message: String) {
        mainHandler.post { listener?.onComplete(success, message) }
    }

    private fun prefs(context: Context) =
        context.getSharedPreferences("panoti_ai", Context.MODE_PRIVATE)

    @JvmStatic
    fun generate(context: Context, prompt: String, callback: ReplyCallback) {
        val appContext = context.applicationContext
        modelExecutor.execute {
            try {
                if (!isModelInstalled(appContext)) {
                    throw IllegalStateException("Download the on-device AI model first. The prepared offline Game Master is still available.")
                }
                callbackStatus(callback, "Loading the on-device AI…")
                ensureEngine(appContext)
                callbackStatus(callback, "The offline AI is thinking…")
                // /no_think turns off Qwen3's long hidden reasoning, the main cause of slow replies.
                val answer = checkNotNull(conversation).sendMessage("$prompt /no_think").toString()
                    .replace(Regex("(?s)<think>.*?(</think>|$)"), "").trim()
                if (answer.isBlank()) throw IllegalStateException("The model returned an empty answer. Please try again.")
                mainHandler.post { callback.onReply(answer) }
            } catch (error: Exception) {
                mainHandler.post { callback.onError(error.localizedMessage ?: "The offline AI could not answer.") }
            }
        }
    }

    /** Load the model when the chat opens so the first reply is faster. */
    @JvmStatic
    fun warmUp(context: Context) {
        val appContext = context.applicationContext
        if (!isModelInstalled(appContext)) return
        modelExecutor.execute {
            try { ensureEngine(appContext) } catch (error: Exception) { /* reported on first question */ }
        }
    }

    /** Release native memory after leaving AI-enabled screens. Queued after any active reply. */
    @JvmStatic
    fun release() {
        modelExecutor.execute {
            val oldConversation = conversation
            conversation = null
            try {
                oldConversation?.close()
            } finally {
                val oldEngine = engine
                engine = null
                oldEngine?.close()
            }
        }
    }

    private fun callbackStatus(callback: ReplyCallback, message: String) {
        mainHandler.post { callback.onStatus(message) }
    }

    private fun ensureEngine(context: Context) {
        if (conversation != null) return

        val memory = ActivityManager.MemoryInfo()
        (context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(memory)
        val totalGb = memory.totalMem / (1024.0 * 1024.0 * 1024.0)
        val freeGb = memory.availMem / (1024.0 * 1024.0 * 1024.0)
        if (totalGb < 4.0 || freeGb < 1.6) {
            throw IllegalStateException(
                "This phone currently has about %.1f GB RAM and %.1f GB available. The on-device AI needs a phone with at least 4 GB RAM and enough free memory. Close other apps and try again, or use the built-in offline Game Master."
                    .format(totalGb, freeGb)
            )
        }

        val config = EngineConfig(
            modelPath = modelFile(context).absolutePath,
            backend = Backend.CPU(),
            cacheDir = context.cacheDir.absolutePath
        )
        val candidate = Engine(config)
        candidate.initialize()
        try {
            val newConversation = candidate.createConversation(
                ConversationConfig(
                    systemInstruction = Contents.of(SYSTEM_PROMPT),
                    samplerConfig = SamplerConfig(topK = 20, topP = 0.9, temperature = 0.7)
                )
            )
            engine = candidate
            conversation = newConversation
        } catch (error: Exception) {
            candidate.close()
            throw error
        }
    }

    private fun modelFile(context: Context): File =
        File(context.getExternalFilesDir(null) ?: context.filesDir, MODEL_FILE)
}
