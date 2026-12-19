package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.local.AiEngineMode
import com.example.data.local.ChatMessageEntity
import com.example.data.local.RobotMood
import com.example.data.local.UserPreferences
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

private const val TAG = "AiBrainRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded",
)

data class StoryChapterData(
    val title: String,
    val text: String,
    val choices: List<String>,
    val historicalFactNote: String,
    val isFiction: Boolean,
)

data class GeneratedCartoonScene(
    val sceneNumber: Int,
    val heading: String,
    val actionDescription: String,
    val dialogue: String,
    val cameraShot: String,
    val imagePrompt: String,
)

data class GeneratedCartoonPlan(
    val title: String,
    val charactersSummary: String,
    val visualStyle: String,
    val scenes: List<GeneratedCartoonScene>,
)

data class QuizQuestionData(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String,
)

class AiBrainRepository {

    private val httpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(40, TimeUnit.SECONDS)
            .build()
    }

    private fun buildSystemInstruction(mood: RobotMood, memories: List<String>, isArabic: Boolean): Content {
        val moodDesc = when (mood) {
            RobotMood.FRIENDLY -> "friendly, warm, cheerful, supportive"
            RobotMood.FUNNY -> "witty, playful, light Egyptian humor"
            RobotMood.WISE -> "thoughtful, calm, educational, clear"
            RobotMood.CALM -> "gentle, soothing, concise"
            RobotMood.ENERGETIC -> "enthusiastic, upbeat, encouraging"
        }
        val memBlock = if (memories.isNotEmpty()) {
            "\nUser-approved memories to respect naturally:\n" + memories.joinToString("\n") { "- $it" }
        } else ""
        val langRule = if (isArabic) {
            "Respond naturally in warm, clear Egyptian Arabic (العامية المصرية) unless the user asks in another language."
        } else {
            "Respond in clear, warm English unless the user writes in Arabic (then reply in Egyptian Arabic)."
        }
        return content {
            text(
                "You are Mishmish (مشمش), a cute, smart, loyal 3D robot AI companion inside the Mishmish AI Android app. " +
                    "Personality: $moodDesc. $langRule " +
                    "Help explain, teach, summarize, translate, brainstorm, and answer questions accurately. " +
                    "Never invent live web facts or pretend to control hardware you cannot access. Keep answers crisp and well-formatted.$memBlock"
            )
        }
    }

    private fun createGeneralModel(
        modelName: String,
        level: ThinkingLevel,
        systemInstruction: Content,
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        systemInstruction = systemInstruction,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig { thinkingLevel = level }
        },
    )

    private val storySchema by lazy {
        Schema.obj(
            properties = mapOf(
                "title" to Schema.string(description = "Story chapter title"),
                "text" to Schema.string(description = "Vivid storytelling paragraph in Egyptian Arabic or requested language"),
                "choices" to Schema.array(
                    items = Schema.string(),
                    description = "2 to 3 engaging choices for what happens next (empty array if story ends)",
                ),
                "historicalFactNote" to Schema.string(description = "Verified historical fact note separated from fiction; empty string if not historical"),
                "isFiction" to Schema.boolean(description = "True if narrative includes fictional storytelling"),
            )
        )
    }

    private val cartoonSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "title" to Schema.string(description = "Cartoon movie title"),
                "charactersSummary" to Schema.string(description = "Consistent visual and personality description of main characters to lock appearance across every scene"),
                "visualStyle" to Schema.string(description = "Consistent art direction style"),
                "scenes" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "sceneNumber" to Schema.integer(),
                            "heading" to Schema.string(description = "Short scene title and location"),
                            "actionDescription" to Schema.string(description = "What happens visually in this shot"),
                            "dialogue" to Schema.string(description = "Character dialogue lines"),
                            "cameraShot" to Schema.string(description = "Camera framing and movement"),
                            "imagePrompt" to Schema.string(description = "Detailed English prompt for image generation keeping character appearance consistent"),
                        )
                    )
                ),
            )
        )
    }

    private val quizSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "questions" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "question" to Schema.string(),
                            "options" to Schema.array(items = Schema.string(), description = "Exactly 4 answer choices"),
                            "correctIndex" to Schema.integer(description = "0-based index of the correct option"),
                            "explanation" to Schema.string(description = "Short friendly explanation"),
                        )
                    )
                )
            )
        )
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; falling back to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    fun streamChat(
        prefs: UserPreferences,
        history: List<ChatMessageEntity>,
        userPrompt: String,
        memories: List<String>,
        attachedImage: Bitmap? = null,
    ): Flow<String> = flow {
        if (prefs.aiEngine == AiEngineMode.OPENAI_BACKEND) {
            val reply = callOpenAiBackend(prefs, history, userPrompt, memories)
            emit(reply)
            return@flow
        }

        val sys = buildSystemInstruction(prefs.robotMood, memories, prefs.isArabic)
        val primary = createGeneralModel("gemini-4-hydrogen", ThinkingLevel.LOW, sys)
        val fallback = createGeneralModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL, sys)

        val accumulated = StringBuilder()
        if (attachedImage != null) {
            val promptContent = content {
                image(attachedImage)
                text(
                    userPrompt.ifBlank {
                        if (prefs.isArabic) "وصف الصورة دي بوضوح وطلع أي نص مكتوب فيها لو موجود."
                        else "Describe this image clearly and read any visible text."
                    }
                )
            }
            val result = runWithFallback(primary, fallback) { model ->
                val buf = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        buf.append(delta)
                    }
                }
                buf.toString()
            }
            if (result.isBlank()) throw IllegalStateException("Empty AI response.")
            emit(result)
        } else {
            val chatHistory = history.takeLast(16).map { msg ->
                content(if (msg.role == "user") "user" else "model") { text(msg.content) }
            }
            var emittedAny = false
            try {
                withTimeout(PRIMARY_TIMEOUT_MS) {
                    val chat = primary.startChat(history = chatHistory)
                    chat.sendMessageStream(userPrompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            emittedAny = true
                            accumulated.append(delta)
                            emit(accumulated.toString())
                        }
                    }
                }
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                if (emittedAny) throw e
                Log.w(TAG, "Primary chat timed out; trying fallback", e)
                accumulated.clear()
                withTimeout(FALLBACK_TIMEOUT_MS) {
                    val chat = fallback.startChat(history = chatHistory)
                    chat.sendMessageStream(userPrompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            accumulated.append(delta)
                            emit(accumulated.toString())
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (emittedAny || !isTransientFailure(e)) throw e
                Log.w(TAG, "Primary chat transient error; trying fallback", e)
                accumulated.clear()
                withTimeout(FALLBACK_TIMEOUT_MS) {
                    val chat = fallback.startChat(history = chatHistory)
                    chat.sendMessageStream(userPrompt).collect { chunk ->
                        val delta = chunk.text
                        if (!delta.isNullOrEmpty()) {
                            accumulated.append(delta)
                            emit(accumulated.toString())
                        }
                    }
                }
            }
            if (accumulated.isBlank()) {
                throw IllegalStateException("AI returned an empty response.")
            }
        }
    }.flowOn(Dispatchers.IO)

    private suspend fun callOpenAiBackend(
        prefs: UserPreferences,
        history: List<ChatMessageEntity>,
        userPrompt: String,
        memories: List<String>,
    ): String = withContext(Dispatchers.IO) {
        val url = prefs.openAiBackendUrl.trim()
        if (url.isBlank() || !url.startsWith("https://")) {
            throw IllegalStateException(
                if (prefs.isArabic) {
                    "وضع OpenAI الخلفي يحتاج رابط HTTPS صحيح من الإعدادات، أو بدّل لمحرك Gemini المدمج."
                } else {
                    "Custom OpenAI backend requires a valid HTTPS URL in Settings, or switch back to built-in Gemini."
                }
            )
        }
        val messagesJson = JSONArray()
        val memNote = if (memories.isNotEmpty()) "\nMemories: ${memories.joinToString("; ")}" else ""
        messagesJson.put(
            JSONObject()
                .put("role", "system")
                .put("content", "You are Mishmish, a helpful funny Egyptian Arabic AI robot companion.$memNote")
        )
        history.takeLast(12).forEach { msg ->
            messagesJson.put(
                JSONObject()
                    .put("role", if (msg.role == "user") "user" else "assistant")
                    .put("content", msg.content)
            )
        }
        messagesJson.put(JSONObject().put("role", "user").put("content", userPrompt))

        val bodyJson = JSONObject()
            .put("model", "gpt-4o-mini")
            .put("messages", messagesJson)

        val requestBuilder = Request.Builder()
            .url(url)
            .post(bodyJson.toString().toRequestBody("application/json; charset=utf-8".toMediaType()))
            .header("Accept", "application/json")

        if (prefs.openAiAuthToken.isNotBlank()) {
            requestBuilder.header("Authorization", "Bearer ${prefs.openAiAuthToken}")
        }

        httpClient.newCall(requestBuilder.build()).execute().use { response ->
            val raw = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("Backend HTTP ${response.code}: ${raw.take(180)}")
            }
            val parsed = JSONObject(raw)
            // Support OpenAI Chat Completions format or simple {"reply":"..."} proxy format
            when {
                parsed.has("reply") -> parsed.getString("reply")
                parsed.has("text") -> parsed.getString("text")
                parsed.has("choices") -> parsed.getJSONArray("choices")
                    .getJSONObject(0)
                    .getJSONObject("message")
                    .getString("content")
                else -> throw IllegalStateException("Unexpected JSON response format from custom backend.")
            }
        }
    }

    suspend fun generateStoryChapter(
        genre: String,
        topic: String,
        previousSummary: String?,
        chosenOption: String?,
        isArabic: Boolean,
    ): StoryChapterData = withContext(Dispatchers.IO) {
        val cfg: (ThinkingLevel) -> com.google.firebase.ai.type.GenerationConfig = { level ->
            generationConfig {
                responseMimeType = "application/json"
                responseSchema = storySchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        }
        val primary = Firebase.ai.generativeModel("gemini-4-hydrogen", generationConfig = cfg(ThinkingLevel.LOW))
        val fallback = Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = cfg(ThinkingLevel.MINIMAL))

        val langInstruction = if (isArabic) "Write in vivid, friendly Egyptian Arabic suitable for narration." else "Write in vivid, engaging English."
        val historicalRule = if (genre == "historical") {
            "Separate verified historical facts into historicalFactNote and keep fictionalized dialogue/characters marked with isFiction=true."
        } else {
            "Keep age-appropriate (no graphic violence). Put empty string in historicalFactNote."
        }
        val prompt = buildString {
            append("Genre: $genre. Topic: $topic. $langInstruction $historicalRule\n")
            if (previousSummary.isNullOrBlank()) {
                append("Write the opening chapter (130-190 words) with 3 intriguing interactive choices.")
            } else {
                append("Previous story context: ${previousSummary.take(900)}\n")
                append("User chose: $chosenOption\n")
                append("Write the next chapter (120-180 words) continuing logically, with 2-3 new choices (or empty choices if natural ending).")
            }
        }

        val jsonStr = runWithFallback(primary, fallback) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString()
        }
        val obj = JSONObject(jsonStr)
        val arr = obj.optJSONArray("choices") ?: JSONArray()
        val choices = (0 until arr.length()).mapNotNull { arr.optString(it).takeIf { s -> s.isNotBlank() } }
        StoryChapterData(
            title = obj.optString("title", if (isArabic) "فصل جديد" else "New Chapter"),
            text = obj.optString("text"),
            choices = choices,
            historicalFactNote = obj.optString("historicalFactNote"),
            isFiction = obj.optBoolean("isFiction", genre != "historical"),
        )
    }

    suspend fun generateCartoonPlan(
        idea: String,
        characterNotes: String,
        style: String,
        isArabic: Boolean,
    ): GeneratedCartoonPlan = withContext(Dispatchers.IO) {
        val cfg: (ThinkingLevel) -> com.google.firebase.ai.type.GenerationConfig = { level ->
            generationConfig {
                responseMimeType = "application/json"
                responseSchema = cartoonSchema
                maxOutputTokens = 6144
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            }
        }
        val primary = Firebase.ai.generativeModel("gemini-4-hydrogen", generationConfig = cfg(ThinkingLevel.LOW))
        val fallback = Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = cfg(ThinkingLevel.MINIMAL))

        val langNote = if (isArabic) "Write title, headings, actionDescription, dialogue, and charactersSummary in Egyptian Arabic; keep imagePrompt in detailed English."
        else "Write all fields in crisp English."
        val prompt = """
            Create a complete 4-scene animated cartoon movie production plan.
            Story idea: $idea
            Character notes: ${characterNotes.ifBlank { "Include Mishmish, a cute navy-and-cyan glowing robot hero." }}
            Visual style: $style
            Keep character appearance strictly consistent across all 4 imagePrompts!
            $langNote
        """.trimIndent()

        val jsonStr = runWithFallback(primary, fallback) { model ->
            val buf = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
            buf.toString()
        }
        val obj = JSONObject(jsonStr)
        val scenesArr = obj.optJSONArray("scenes") ?: JSONArray()
        val scenes = (0 until scenesArr.length()).map { i ->
            val s = scenesArr.getJSONObject(i)
            GeneratedCartoonScene(
                sceneNumber = s.optInt("sceneNumber", i + 1),
                heading = s.optString("heading"),
                actionDescription = s.optString("actionDescription"),
                dialogue = s.optString("dialogue"),
                cameraShot = s.optString("cameraShot"),
                imagePrompt = s.optString("imagePrompt"),
            )
        }
        GeneratedCartoonPlan(
            title = obj.optString("title", idea.take(36)),
            charactersSummary = obj.optString("charactersSummary"),
            visualStyle = obj.optString("visualStyle", style),
            scenes = scenes,
        )
    }

    suspend fun generateQuiz(topic: String, isArabic: Boolean): List<QuizQuestionData> = withContext(Dispatchers.IO) {
        val cfg = generationConfig {
            responseMimeType = "application/json"
            responseSchema = quizSchema
            maxOutputTokens = 4096
            thinkingConfig = thinkingConfig { thinkingLevel = ThinkingLevel.MINIMAL }
        }
        val model = Firebase.ai.generativeModel("gemini-3.5-flash-lite", generationConfig = cfg)
        val lang = if (isArabic) "Egyptian Arabic" else "English"
        val prompt = "Generate 5 fun, educational multiple-choice trivia questions about '$topic' in $lang. Each must have exactly 4 options."
        val buf = StringBuilder()
        withTimeout(30_000L) {
            model.generateContentStream(prompt).collect { chunk ->
                buf.append(chunk.text.orEmpty())
            }
        }
        val arr = JSONObject(buf.toString()).getJSONArray("questions")
        (0 until arr.length()).map { i ->
            val q = arr.getJSONObject(i)
            val optsArr = q.getJSONArray("options")
            QuizQuestionData(
                question = q.getString("question"),
                options = (0 until optsArr.length()).map { optsArr.getString(it) },
                correctIndex = q.optInt("correctIndex", 0).coerceIn(0, 3),
                explanation = q.optString("explanation"),
            )
        }
    }

    suspend fun fetchLiveWeatherIfConfigured(prefs: UserPreferences, city: String): String? = withContext(Dispatchers.IO) {
        if (prefs.weatherApiUrl.isBlank() || !prefs.weatherApiUrl.startsWith("https://")) return@withContext null
        val url = prefs.weatherApiUrl
            .replace("{city}", city)
            .replace("{key}", prefs.weatherApiKey)
        val req = Request.Builder().url(url).get().build()
        httpClient.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) throw IllegalStateException("Weather HTTP ${resp.code}")
            resp.body?.string()?.take(500)
        }
    }
}
