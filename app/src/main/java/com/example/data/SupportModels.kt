package com.example.data

import android.graphics.Bitmap
import androidx.compose.runtime.Immutable

enum class TicketStatus(val label: String) {
    IN_PROGRESS("IN PROGRESS"),
    ACTION_NEEDED("ACTION NEEDED"),
    RESOLVED("RESOLVED"),
}

enum class MessageSender {
    USER,
    AI,
    AGENT,
}

enum class FeedbackVote {
    NONE,
    HELPFUL,
    NOT_HELPFUL,
}

@Immutable
data class OrderSummary(
    val id: String,
    val orderCode: String,
    val itemTitle: String,
    val priceFormatted: String,
    val statusLabel: String,
    val carrierDetails: String,
    val deliverySummary: String,
    val gpsCoordinates: String,
    val dropTag: String,
    val proofPhotoUrl: String,
    val isInsured: Boolean = true,
)

@Immutable
data class DeliveryStep(
    val label: String,
    val isCompleted: Boolean,
    val isFinalLocation: Boolean = false,
)

@Immutable
data class RichDeliverySolution(
    val headline: String,
    val description: String,
    val verificationBadge: String,
    val steps: List<DeliveryStep>,
    val gpsCoordinates: String,
    val dropTag: String,
    val photoLabel: String,
    val photoUrl: String,
)

@Immutable
data class ChatMessage(
    val id: String,
    val sender: MessageSender,
    val senderName: String,
    val timestamp: String,
    val text: String = "",
    val attachedBitmap: Bitmap? = null,
    val richSolution: RichDeliverySolution? = null,
    val isStreaming: Boolean = false,
    val isError: Boolean = false,
)

@Immutable
data class SupportTicket(
    val id: String,
    val order: OrderSummary,
    val title: String,
    val subtitle: String,
    val updatedAgo: String,
    val status: TicketStatus,
    val slaText: String,
    val messages: List<ChatMessage>,
    val feedbackVote: FeedbackVote = FeedbackVote.NONE,
    val escalatedToAgent: Boolean = false,
    val callbackRequested: Boolean = false,
)

@Immutable
data class HandoffBrief(
    val issueType: String,
    val targetItem: String,
    val insuredBadge: String,
    val steps: List<String>,
    val recommendedAction: String,
    val isAiRefreshed: Boolean = false,
)

@Immutable
data class SolutionArticle(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: String,
    val estimatedTime: String,
    val iconKey: String,
    val accentType: String,
    val starterPrompt: String,
)

enum class ThemePreference(val label: String) {
    LIGHT("Light (ResolveAI Signature)"),
    DARK("Dark"),
    SYSTEM("System Default"),
}

@Immutable
data class AppSettings(
    val themePreference: ThemePreference = ThemePreference.LIGHT,
    val instantAlertsEnabled: Boolean = true,
    val shareTelemetryOnHandoff: Boolean = true,
    val voiceAssistEnabled: Boolean = true,
)
