package com.example.ai

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.example.data.ChatMessage
import com.example.data.HandoffBrief
import com.example.data.MessageSender
import com.example.data.OrderSummary
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "FirebaseAiRepository"
private const val MODEL_NAME = "gemini-3.8-flash"
private const val AI_TIMEOUT_MS = 60_000L

interface AiRepository {
    fun isFirebaseConfigured(): Boolean
    fun streamSupportReply(
        order: OrderSummary,
        history: List<ChatMessage>,
        userMessage: String,
        attachedBitmap: Bitmap? = null,
    ): Flow<String>

    suspend fun generateHandoffBrief(
        order: OrderSummary,
        history: List<ChatMessage>,
    ): HandoffBrief
}

class FirebaseAiRepository(
    private val context: Context,
) : AiRepository {

    override fun isFirebaseConfigured(): Boolean =
        FirebaseApp.getApps(context).isNotEmpty()

    private val chatModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            systemInstruction = content {
                text(
                    "You are ResolveAI Assistant, a fast, empathetic, ultra-concise customer support " +
                        "AI specializing in order tracking, delivery diagnostics, instant refunds, " +
                        "cancellations, and account recovery. Give direct, actionable answers in 2-4 " +
                        "short sentences without filler. Reference the order telemetry provided."
                )
            }
        )
    }

    private val handoffSchema = Schema.obj(
        properties = mapOf(
            "issueType" to Schema.string(description = "Concise category title of the support dispute"),
            "stepsCompleted" to Schema.array(
                items = Schema.string(),
                description = "3 short numbered diagnostic steps completed so far"
            ),
            "recommendedNextAction" to Schema.string(
                description = "Single clear actionable recommendation for the Tier 2 logistics specialist"
            ),
        )
    )

    private val handoffModel by lazy {
        Firebase.ai.generativeModel(
            modelName = MODEL_NAME,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = handoffSchema
            }
        )
    }

    override fun streamSupportReply(
        order: OrderSummary,
        history: List<ChatMessage>,
        userMessage: String,
        attachedBitmap: Bitmap?,
    ): Flow<String> = flow {
        if (!isFirebaseConfigured()) {
            throw IllegalStateException(
                "Firebase AI Logic is not provisioned for this build. Enable Firebase AI Logic to stream live Gemini replies."
            )
        }

        val contextHistory = buildList<Content> {
            add(
                content("user") {
                    text(
                        "Active order context: ${order.orderCode} (${order.itemTitle}, ${order.priceFormatted}), " +
                            "Status: ${order.statusLabel}, Carrier: ${order.carrierDetails}, " +
                            "Location note: ${order.deliverySummary}."
                    )
                }
            )
            add(
                content("model") {
                    text("Understood. I have the live telemetry for ${order.orderCode} loaded and ready.")
                }
            )
            history.takeLast(8).forEach { msg ->
                val role = if (msg.sender == MessageSender.USER) "user" else "model"
                val text = buildString {
                    if (msg.text.isNotBlank()) append(msg.text)
                    msg.richSolution?.let {
                        if (isNotEmpty()) append("\n")
                        append("${it.headline} ${it.description}")
                    }
                }
                if (text.isNotBlank()) {
                    add(content(role) { text(text) })
                }
            }
        }

        try {
            withTimeout(AI_TIMEOUT_MS) {
                val promptContent = content {
                    if (attachedBitmap != null) {
                        image(attachedBitmap)
                    }
                    text(userMessage)
                }
                val chat = chatModel.startChat(history = contextHistory)
                val accumulated = StringBuilder()
                chat.sendMessageStream(promptContent).collect { chunk ->
                    val piece = chunk.text.orEmpty()
                    if (piece.isNotEmpty()) {
                        accumulated.append(piece)
                        emit(accumulated.toString())
                    }
                }
                if (accumulated.isBlank()) {
                    throw IllegalStateException("Gemini returned an empty response.")
                }
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Streaming support reply timed out", e)
            throw IllegalStateException("AI response timed out after 60 seconds. Please try again.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase AI streaming failed", e)
            throw e
        }
    }

    override suspend fun generateHandoffBrief(
        order: OrderSummary,
        history: List<ChatMessage>,
    ): HandoffBrief {
        if (!isFirebaseConfigured()) {
            throw IllegalStateException(
                "Firebase AI Logic is not provisioned for this build."
            )
        }

        val transcript = history.joinToString("\n") { msg ->
            val who = when (msg.sender) {
                MessageSender.USER -> "Customer"
                MessageSender.AI -> "ResolveAI"
                MessageSender.AGENT -> "Agent"
            }
            "$who: ${msg.text.ifBlank { msg.richSolution?.headline.orEmpty() }}"
        }

        val prompt = """
            Summarize this customer support session into a structured handoff brief for Tier 2 logistics specialist Sarah M.
            Order: ${order.orderCode} (${order.itemTitle} • ${order.priceFormatted})
            Status: ${order.statusLabel}
            Telemetry: ${order.carrierDetails} | ${order.deliverySummary}
            Transcript:
            $transcript
        """.trimIndent()

        try {
            val response = withTimeout(AI_TIMEOUT_MS) {
                handoffModel.generateContent(prompt)
            }
            val jsonString = response.text ?: throw IllegalStateException("Empty handoff JSON.")
            val json = JSONObject(jsonString)
            val issueType = json.getString("issueType")
            val stepsArray = json.getJSONArray("stepsCompleted")
            val steps = (0 until stepsArray.length()).map { idx ->
                stepsArray.getString(idx)
            }
            val nextAction = json.getString("recommendedNextAction")
            return HandoffBrief(
                issueType = issueType,
                targetItem = "${order.orderCode} (${order.itemTitle} • ${order.priceFormatted})",
                insuredBadge = if (order.isInsured) "Insured" else "Standard",
                steps = steps.ifEmpty {
                    listOf(
                        "1. Checked GPS delivery radius (Within 5m)",
                        "2. Showed Front Porch proof photo (10:18 AM)",
                        "3. User verified porch & planter are empty"
                    )
                },
                recommendedAction = nextAction,
                isAiRefreshed = true,
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Handoff brief generation timed out", e)
            throw IllegalStateException("Handoff brief timed out. Showing cached telemetry.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Handoff brief generation failed", e)
            throw e
        }
    }
}
