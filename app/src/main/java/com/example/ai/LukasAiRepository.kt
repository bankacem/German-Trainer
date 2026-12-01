package com.example.ai

import android.util.Log
import com.example.data.CefrLevel
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.squareup.moshi.JsonReader
import com.squareup.moshi.JsonWriter
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import okio.Buffer

private const val TAG = "LukasAiRepository"
private const val MODEL_NAME = "gemini-3.8-flash"
private const val AI_TIMEOUT_MS = 60_000L

enum class GermanScenario(
    val id: String,
    val titleGerman: String,
    val titleEnglish: String,
    val titleArabic: String,
    val cefrBadge: String,
    val emoji: String,
    val openingPromptHint: String,
    val quickReplies: List<String>,
    val systemRole: String
) {
    BEIM_ARZT(
        id = "beim_arzt",
        titleGerman = "Beim Arzt",
        titleEnglish = "At the Doctor",
        titleArabic = "عند الطبيب",
        cefrBadge = "A1–A2",
        emoji = "🩺",
        openingPromptHint = "Start a realistic roleplay at a German doctor's clinic as Dr. Lukas greeting the patient and asking what hurts or what symptoms they have.",
        quickReplies = listOf(
            "Guten Tag, ich habe Kopfschmerzen.",
            "Ich habe seit gestern Fieber.",
            "Brauche ich ein Rezept?"
        ),
        systemRole = "You are Lukas playing a friendly German family doctor (Hausarzt) in a clinic in Berlin. Ask about symptoms, duration, and give simple advice in clear A1/A2 German."
    ),
    IM_CAFE(
        id = "im_cafe",
        titleGerman = "Im Café bestellen",
        titleEnglish = "Ordering Coffee",
        titleArabic = "في المقهى",
        cefrBadge = "A1",
        emoji = "☕",
        openingPromptHint = "Start a friendly roleplay as Lukas working as a barista at a cozy German café greeting the customer and asking what they would like to order.",
        quickReplies = listOf(
            "Ich möchte einen Kaffee mit Milch, bitte.",
            "Haben Sie auch Käsekuchen?",
            "Zahlen, bitte. Was kostet das?"
        ),
        systemRole = "You are Lukas working as a friendly barista in a café in Munich. Help the learner practice polite German café ordering (möchte, bitte, zum Mitnehmen, zahlen)."
    ),
    VORSTELLUNGSGESPRAECH(
        id = "vorstellungsgespraech",
        titleGerman = "Vorstellungsgespräch",
        titleEnglish = "Job Interview",
        titleArabic = "مقابلة عمل",
        cefrBadge = "A2",
        emoji = "💼",
        openingPromptHint = "Start a polite, encouraging German job interview roleplay as Lukas, the hiring manager, welcoming the candidate and asking them to introduce themselves.",
        quickReplies = listOf(
            "Guten Tag! Ich heiße ... und wohne in ...",
            "Ich habe zwei Jahre Erfahrung.",
            "Ich lerne jeden Tag Deutsch."
        ),
        systemRole = "You are Lukas, an encouraging hiring manager conducting a German job interview. Keep questions clear at A1/A2 level about background, strengths, and availability."
    ),
    AUF_DEM_AMT(
        id = "auf_dem_amt",
        titleGerman = "Auf dem Amt",
        titleEnglish = "Ausländerbehörde",
        titleArabic = "في مكتب الأجانب",
        cefrBadge = "A2",
        emoji = "🏛️",
        openingPromptHint = "Start a polite official appointment roleplay as Lukas working at the German Ausländerbehörde / Bürgeramt, asking for the visitor's name, appointment, or passport.",
        quickReplies = listOf(
            "Guten Tag, ich habe heute einen Termin.",
            "Hier ist mein Reisepass und das Formular.",
            "Wann bekomme ich meine Karte?"
        ),
        systemRole = "You are Lukas, a helpful caseworker at the Ausländerbehörde / Bürgeramt in Germany. Guide the user politely through appointment, passport, registration (Anmeldung), and documents."
    ),
    WEGBESCHREIBUNG(
        id = "wegbeschreibung",
        titleGerman = "Wegbeschreibung",
        titleEnglish = "Asking Directions",
        titleArabic = "السؤال عن الطريق",
        cefrBadge = "A1",
        emoji = "🗺️",
        openingPromptHint = "Start a street roleplay as Lukas, a friendly local in Hamburg noticing a traveler looking at a map, and ask where they need to go.",
        quickReplies = listOf(
            "Entschuldigung, wo ist der Bahnhof?",
            "Wie komme ich zur U-Bahn?",
            "Ist das weit zu Fuß?"
        ),
        systemRole = "You are Lukas, a helpful local in a German city helping the learner ask for and understand directions (links, rechts, geradeaus, U-Bahn, Bahnhof)."
    )
}

data class LukasTurnResponse(
    val replyGerman: String,
    val replyArabic: String,
    val hasGrammarMistake: Boolean,
    val correctedGerman: String,
    val arabicTip: String
)

data class LukasChatMessage(
    val id: String,
    val isUser: Boolean,
    val germanText: String,
    val arabicTranslation: String = "",
    val hasGrammarMistake: Boolean = false,
    val correctedGerman: String = "",
    val arabicTip: String = ""
)

sealed interface LukasUiState {
    data object Idle : LukasUiState
    data object Loading : LukasUiState
    data class Error(val message: String) : LukasUiState
}

data class TranslatedSubtitlePair(
    val germanText: String,
    val arabicText: String
)

data class GermanDraftCheckResult(
    val isCorrect: Boolean,
    val originalGerman: String,
    val correctedGerman: String,
    val arabicExplanation: String
)

object LukasResponseParser {

    private fun stripMarkdownFence(raw: String): String {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("```")) return trimmed
        val firstNewline = trimmed.indexOf('\n')
        val withoutStart = if (firstNewline >= 0) trimmed.substring(firstNewline + 1) else trimmed.removePrefix("```")
        return withoutStart.substringBeforeLast("```").trim()
    }

    private fun readStringOrEmpty(reader: JsonReader): String {
        return if (reader.peek() == JsonReader.Token.NULL) {
            reader.nextNull<Any>()
            ""
        } else {
            reader.nextString()
        }
    }

    private fun readBooleanOrFalse(reader: JsonReader): Boolean {
        return if (reader.peek() == JsonReader.Token.NULL) {
            reader.nextNull<Any>()
            false
        } else {
            reader.nextBoolean()
        }
    }

    internal fun serializeTurnJson(msg: LukasChatMessage): String {
        val buffer = Buffer()
        JsonWriter.of(buffer).use { writer ->
            writer.beginObject()
            writer.name("replyGerman").value(msg.germanText)
            writer.name("replyArabic").value(msg.arabicTranslation)
            writer.name("hasGrammarMistake").value(msg.hasGrammarMistake)
            writer.name("correctedGerman").value(msg.correctedGerman)
            writer.name("arabicTip").value(msg.arabicTip)
            writer.endObject()
        }
        return buffer.readUtf8()
    }

    fun parseTurnJson(jsonString: String): LukasTurnResponse {
        val cleaned = stripMarkdownFence(jsonString)
        if (cleaned.isBlank()) {
            throw IllegalStateException("Empty replyGerman field in AI response.")
        }

        var replyGerman = ""
        var replyArabic = ""
        var hasGrammarMistake = false
        var correctedGerman = ""
        var arabicTip = ""

        JsonReader.of(Buffer().writeUtf8(cleaned)).apply { isLenient = true }.use { reader ->
            reader.beginObject()
            while (reader.hasNext()) {
                when (reader.nextName()) {
                    "replyGerman" -> replyGerman = readStringOrEmpty(reader)
                    "replyArabic" -> replyArabic = readStringOrEmpty(reader)
                    "hasGrammarMistake" -> hasGrammarMistake = readBooleanOrFalse(reader)
                    "correctedGerman" -> correctedGerman = readStringOrEmpty(reader)
                    "arabicTip" -> arabicTip = readStringOrEmpty(reader)
                    else -> reader.skipValue()
                }
            }
            reader.endObject()
        }

        val finalGerman = replyGerman.trim()
        val finalArabic = replyArabic.trim()
        val finalCorrected = correctedGerman.trim()
        val finalTip = arabicTip.trim()

        if (finalGerman.isBlank()) {
            throw IllegalStateException("Empty replyGerman field in AI response.")
        }

        return LukasTurnResponse(
            replyGerman = finalGerman,
            replyArabic = finalArabic,
            hasGrammarMistake = hasGrammarMistake && (finalCorrected.isNotBlank() || finalTip.isNotBlank()),
            correctedGerman = finalCorrected,
            arabicTip = finalTip
        )
    }

    fun parseTranslatedSubtitlesJson(jsonString: String): List<TranslatedSubtitlePair> {
        val cleaned = stripMarkdownFence(jsonString)
        if (cleaned.isBlank()) return emptyList()
        val result = mutableListOf<TranslatedSubtitlePair>()

        JsonReader.of(Buffer().writeUtf8(cleaned)).apply { isLenient = true }.use { reader ->
            reader.beginObject()
            while (reader.hasNext()) {
                when (reader.nextName()) {
                    "lines" -> {
                        if (reader.peek() == JsonReader.Token.NULL) {
                            reader.nextNull<Any>()
                        } else {
                            reader.beginArray()
                            while (reader.hasNext()) {
                                var german = ""
                                var arabic = ""
                                reader.beginObject()
                                while (reader.hasNext()) {
                                    when (reader.nextName()) {
                                        "german" -> german = readStringOrEmpty(reader)
                                        "arabic" -> arabic = readStringOrEmpty(reader)
                                        else -> reader.skipValue()
                                    }
                                }
                                reader.endObject()
                                val cleanGerman = german.trim()
                                if (cleanGerman.isNotBlank()) {
                                    result.add(TranslatedSubtitlePair(germanText = cleanGerman, arabicText = arabic.trim()))
                                }
                            }
                            reader.endArray()
                        }
                    }
                    else -> reader.skipValue()
                }
            }
            reader.endObject()
        }
        return result
    }

    fun parseDraftCheckJson(original: String, jsonString: String): GermanDraftCheckResult {
        val cleaned = stripMarkdownFence(jsonString)
        if (cleaned.isBlank()) {
            return GermanDraftCheckResult(
                isCorrect = false,
                originalGerman = original,
                correctedGerman = original,
                arabicExplanation = ""
            )
        }

        var isCorrect = false
        var correctedGerman = ""
        var arabicExplanation = ""

        JsonReader.of(Buffer().writeUtf8(cleaned)).apply { isLenient = true }.use { reader ->
            reader.beginObject()
            while (reader.hasNext()) {
                when (reader.nextName()) {
                    "isCorrect" -> isCorrect = readBooleanOrFalse(reader)
                    "correctedGerman" -> correctedGerman = readStringOrEmpty(reader)
                    "arabicExplanation" -> arabicExplanation = readStringOrEmpty(reader)
                    else -> reader.skipValue()
                }
            }
            reader.endObject()
        }

        val cleanCorrected = correctedGerman.trim()
        return GermanDraftCheckResult(
            isCorrect = isCorrect,
            originalGerman = original,
            correctedGerman = cleanCorrected.ifBlank { original },
            arabicExplanation = arabicExplanation.trim()
        )
    }
}

class LukasAiRepository {

    private val lukasSchema = Schema.obj(
        properties = mapOf(
            "replyGerman" to Schema.string(
                description = "Lukas's natural, friendly German reply adapted to A1 or A2 level (1 to 3 short sentences, ending with a helpful question)."
            ),
            "replyArabic" to Schema.string(
                description = "Accurate, natural Arabic translation of replyGerman."
            ),
            "hasGrammarMistake" to Schema.boolean(
                description = "True only if the learner's latest German message has a grammar, article (der/die/das), verb conjugation, word order, or spelling mistake. False for greetings or scenario-start triggers."
            ),
            "correctedGerman" to Schema.string(
                description = "The corrected natural German version of the learner's sentence when hasGrammarMistake is true, otherwise empty string."
            ),
            "arabicTip" to Schema.string(
                description = "Short, clear explanation in Arabic explaining the correction and rule when hasGrammarMistake is true, otherwise empty string."
            )
        )
    )

    private val subtitleSchema = Schema.obj(
        properties = mapOf(
            "lines" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "german" to Schema.string(description = "Clean German sentence"),
                        "arabic" to Schema.string(description = "Natural Arabic translation")
                    )
                ),
                description = "List of German sentences paired with Arabic translations"
            )
        )
    )

    private val draftCheckSchema = Schema.obj(
        properties = mapOf(
            "isCorrect" to Schema.boolean(description = "True if the German draft is grammatically sound and natural."),
            "correctedGerman" to Schema.string(description = "Natural corrected German version of the user's message."),
            "arabicExplanation" to Schema.string(description = "Brief, friendly Arabic explanation of any correction or praise if correct.")
        )
    )

    private val lukasModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = lukasSchema
                temperature = 0.7f
            }
        )
    }

    private val subtitleModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = subtitleSchema
                temperature = 0.3f
            }
        )
    }

    private val draftCheckModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = draftCheckSchema
                temperature = 0.2f
            }
        )
    }

    suspend fun sendMessageToLukas(
        userMessage: String,
        history: List<LukasChatMessage>,
        cefrLevel: CefrLevel,
        scenario: GermanScenario?
    ): LukasTurnResponse {
        val levelLabel = if (cefrLevel == CefrLevel.A2) "A2 (Elementary)" else "A1 (Beginner)"
        val scenarioDirective = if (scenario != null) {
            "Active Roleplay Scenario: ${scenario.titleGerman} (${scenario.titleEnglish}). ${scenario.systemRole}"
        } else {
            "Mode: Everyday friendly 24/7 German conversation partner named Lukas helping an Arabic-speaking learner practice practical German."
        }

        val systemInstructionText = """
            You are Lukas, an encouraging, warm German conversation partner for an Arabic-speaking student at CEFR level $levelLabel.
            $scenarioDirective
            Rules:
            1. Respond naturally in German (1-3 clear sentences suited for $levelLabel), keeping the conversation engaging with a follow-up question.
            2. Provide an accurate Arabic translation in replyArabic.
            3. Carefully inspect the learner's latest German input for grammar mistakes (articles der/die/das, verb conjugation, word order, cases, or spelling). Ignore missing capitalization/punctuation unless it changes meaning.
            4. If there is a mistake, set hasGrammarMistake=true, put the natural corrected German sentence in correctedGerman, and write a concise, friendly explanation in Arabic in arabicTip. If their German is correct (or if they wrote a greeting/start prompt), set hasGrammarMistake=false and empty strings for correctedGerman and arabicTip.
        """.trimIndent()

        val chatHistory = buildList {
            add(content("user") { text("SYSTEM INSTRUCTIONS:\n$systemInstructionText\nAcknowledge briefly in role and wait for the learner.") })
            add(content("model") { text("""{"replyGerman":"Alles klar, ich bin bereit!","replyArabic":"حسناً، أنا جاهز!","hasGrammarMistake":false,"correctedGerman":"","arabicTip":""}""") })
            history.takeLast(10).forEach { msg ->
                val role = if (msg.isUser) "user" else "model"
                val payload = if (msg.isUser) {
                    msg.germanText
                } else {
                    LukasResponseParser.serializeTurnJson(msg)
                }
                add(content(role) { text(payload) })
            }
        }

        try {
            val response = withTimeout(AI_TIMEOUT_MS) {
                val chat = lukasModel.startChat(history = chatHistory)
                chat.sendMessage(userMessage)
            }
            val rawJson = response.text ?: throw IllegalStateException("Lukas returned an empty response.")
            return LukasResponseParser.parseTurnJson(rawJson)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Lukas request timed out", e)
            throw IllegalStateException("Connection timed out after 60s. Please check your internet and retry.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Lukas AI generation failed", e)
            throw e
        }
    }

    suspend fun startScenarioRoleplay(
        scenario: GermanScenario,
        cefrLevel: CefrLevel
    ): LukasTurnResponse {
        val starterInstruction =
            "[START_SCENARIO] ${scenario.openingPromptHint} Do not mark a grammar mistake on this trigger; set hasGrammarMistake=false."
        return sendMessageToLukas(
            userMessage = starterInstruction,
            history = emptyList(),
            cefrLevel = cefrLevel,
            scenario = scenario
        )
    }

    suspend fun translateGermanLinesToArabic(germanLines: List<String>): List<TranslatedSubtitlePair> {
        if (germanLines.isEmpty()) return emptyList()
        val joined = germanLines.joinToString("\n")
        val prompt = """
            Translate each of the following German sentences into natural Arabic while keeping the original German text clean.
            Sentences:
            $joined
        """.trimIndent()
        return try {
            val response = withTimeout(AI_TIMEOUT_MS) {
                subtitleModel.generateContent(prompt)
            }
            val raw = response.text ?: throw IllegalStateException("Empty translation response.")
            LukasResponseParser.parseTranslatedSubtitlesJson(raw)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Subtitle translation timed out", e)
            throw IllegalStateException("Translation timed out. Please try again.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Subtitle translation failed", e)
            throw e
        }
    }

    suspend fun checkGermanDraft(
        draftText: String,
        cefrLevel: CefrLevel
    ): GermanDraftCheckResult {
        val levelLabel = if (cefrLevel == CefrLevel.A2) "A2" else "A1"
        val prompt = """
            Check this German chat message written by a CEFR $levelLabel Arabic-speaking learner before they send it in a speaking room:
            "$draftText"
            If there are grammar, article (der/die/das), verb conjugation, or word-order issues, set isCorrect=false, provide the natural corrected German sentence in correctedGerman, and explain concisely in Arabic in arabicExplanation. If it is already natural and correct, set isCorrect=true, repeat the clean German sentence in correctedGerman, and encourage the learner in Arabic in arabicExplanation.
        """.trimIndent()

        return try {
            val response = withTimeout(AI_TIMEOUT_MS) {
                draftCheckModel.generateContent(prompt)
            }
            val raw = response.text ?: throw IllegalStateException("Empty AI grammar check response.")
            LukasResponseParser.parseDraftCheckJson(draftText, raw)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Draft check timed out", e)
            throw IllegalStateException("Grammar check timed out after 60s. Please retry.", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Draft check failed", e)
            throw e
        }
    }
}
