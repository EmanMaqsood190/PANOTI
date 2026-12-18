package com.panoti.app

import android.app.ActivityManager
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
import java.io.BufferedInputStream
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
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

    @Volatile private var engine: Engine? = null
    @Volatile private var conversation: Conversation? = null

    interface DownloadCallback {
        fun onProgress(percent: Int, downloadedBytes: Long, totalBytes: Long)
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
    fun downloadModel(context: Context, callback: DownloadCallback) {
        val appContext = context.applicationContext
        if (isModelInstalled(appContext)) {
            mainHandler.post { callback.onComplete(true, "The AI model is already installed.") }
            return
        }
        if (!downloading.compareAndSet(false, true)) {
            mainHandler.post { callback.onComplete(false, "A model download is already running.") }
            return
        }

        downloadExecutor.execute {
            val destination = modelFile(appContext)
            val temporary = File(appContext.filesDir, "$MODEL_FILE.part")
            var connection: HttpURLConnection? = null
            try {
                temporary.delete()
                connection = (URL(MODEL_URL).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    connectTimeout = 20_000
                    readTimeout = 60_000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "PANOTI-Android/1.0.0")
                }
                connection.connect()
                val code = connection.responseCode
                if (code !in 200..299) throw IllegalStateException("Model server returned HTTP $code.")
                val total = connection.contentLengthLong
                val digest = MessageDigest.getInstance("SHA-256")
                var downloaded = 0L
                BufferedInputStream(connection.inputStream).use { input ->
                    FileOutputStream(temporary).use { output ->
                        val buffer = ByteArray(64 * 1024)
                        var count: Int
                        var lastPercent = -1
                        while (input.read(buffer).also { count = it } != -1) {
                            output.write(buffer, 0, count)
                            digest.update(buffer, 0, count)
                            downloaded += count
                            if (total > 0L) {
                                val percent = ((downloaded * 100L) / total).toInt().coerceIn(0, 100)
                                if (percent != lastPercent) {
                                    lastPercent = percent
                                    val progressBytes = downloaded
                                    mainHandler.post {
                                        callback.onProgress(percent, progressBytes, total)
                                    }
                                }
                            }
                        }
                        output.fd.sync()
                    }
                }

                if (downloaded < MIN_MODEL_BYTES) {
                    throw IllegalStateException("The downloaded model is incomplete ($downloaded bytes). Please try again.")
                }
                val actualHash = digest.digest().joinToString("") { "%02x".format(it.toInt() and 0xff) }
                if (!actualHash.equals(MODEL_SHA256, ignoreCase = true)) {
                    throw IllegalStateException("Model integrity check failed. The incomplete file was discarded.")
                }
                if (destination.exists()) destination.delete()
                if (!temporary.renameTo(destination)) {
                    temporary.copyTo(destination, overwrite = true)
                    temporary.delete()
                }
                mainHandler.post {
                    callback.onProgress(100, downloaded, if (total > 0) total else downloaded)
                    callback.onComplete(true, "AI model installed. You can now chat with the offline AI.")
                }
            } catch (error: Exception) {
                temporary.delete()
                mainHandler.post {
                    callback.onComplete(false, error.localizedMessage ?: "Model download failed.")
                }
            } finally {
                connection?.disconnect()
                downloading.set(false)
            }
        }
    }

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
                val answer = checkNotNull(conversation).sendMessage(prompt).toString().trim()
                if (answer.isBlank()) throw IllegalStateException("The model returned an empty answer. Please try again.")
                mainHandler.post { callback.onReply(answer) }
            } catch (error: Exception) {
                mainHandler.post { callback.onError(error.localizedMessage ?: "The offline AI could not answer.") }
            }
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

    private fun modelFile(context: Context): File = File(context.filesDir, MODEL_FILE)
}
