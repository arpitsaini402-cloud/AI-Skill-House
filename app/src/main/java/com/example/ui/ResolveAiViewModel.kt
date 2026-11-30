package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.AiRepository
import com.example.ai.FirebaseAiRepository
import com.example.data.AppSettings
import com.example.data.ChatMessage
import com.example.data.FeedbackVote
import com.example.data.HandoffBrief
import com.example.data.MessageSender
import com.example.data.OrderSummary
import com.example.data.SettingsPreferences
import com.example.data.SupportSeedData
import com.example.data.SupportTicket
import com.example.data.ThemePreference
import com.example.data.TicketStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private const val TAG = "ResolveAiViewModel"

data class ResolveAiUiState(
    val tickets: List<SupportTicket> = SupportSeedData.initialTickets,
    val activeTicketId: String = "ticket_4821",
    val handoffBrief: HandoffBrief = SupportSeedData.defaultHandoffBrief,
    val isRefreshingBrief: Boolean = false,
    val briefNotice: String? = null,
    val showHandoffSheet: Boolean = false,
    val showOrderSwitcher: Boolean = false,
    val showPhotoInspector: Boolean = false,
    val isVoiceListening: Boolean = false,
    val isStreamingReply: Boolean = false,
    val snackbarMessage: String? = null,
    val isFirebaseConfigured: Boolean = false,
) {
    val activeTicket: SupportTicket
        get() = tickets.firstOrNull { it.id == activeTicketId } ?: tickets.first()
}

class ResolveAiViewModel(application: Application) : AndroidViewModel(application) {

    private val aiRepository: AiRepository = FirebaseAiRepository(application.applicationContext)
    private val settingsPreferences = SettingsPreferences(application.applicationContext)

    private val _uiState = MutableStateFlow(
        ResolveAiUiState(
            isFirebaseConfigured = aiRepository.isFirebaseConfigured(),
        )
    )
    val uiState: StateFlow<ResolveAiUiState> = _uiState.asStateFlow()

    val settings: StateFlow<AppSettings> = settingsPreferences.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = AppSettings(),
    )

    private var activeStreamJob: Job? = null
    private var voiceTimerJob: Job? = null

    fun selectTicket(ticketId: String) {
        _uiState.update { it.copy(activeTicketId = ticketId) }
    }

    fun startChatWithQuery(query: String, order: OrderSummary? = null) {
        val trimmed = query.trim()
        val targetOrder = order ?: when {
            trimmed.contains("4790") -> SupportSeedData.order4790
            trimmed.contains("4855") -> SupportSeedData.order4855
            else -> SupportSeedData.order4821
        }
        val existingTicket = _uiState.value.tickets.firstOrNull { it.order.id == targetOrder.id }
        if (existingTicket != null) {
            _uiState.update { it.copy(activeTicketId = existingTicket.id) }
            if (trimmed.isNotEmpty()) {
                sendMessage(trimmed)
            }
        } else {
            val newId = "ticket_${UUID.randomUUID().toString().take(6)}"
            val newTicket = SupportTicket(
                id = newId,
                order = targetOrder,
                title = "${targetOrder.orderCode} Support",
                subtitle = trimmed.ifEmpty { "Instant AI session started" },
                updatedAgo = "Just now",
                status = TicketStatus.IN_PROGRESS,
                slaText = "Avg. resolution: < 30 sec",
                messages = emptyList(),
            )
            _uiState.update { state ->
                state.copy(
                    tickets = listOf(newTicket) + state.tickets,
                    activeTicketId = newId,
                )
            }
            if (trimmed.isNotEmpty()) {
                sendMessage(trimmed)
            }
        }
    }

    fun sendMessage(text: String, attachedBitmap: Bitmap? = null) {
        val cleanText = text.trim()
        if (cleanText.isEmpty() && attachedBitmap == null) return

        val ticket = _uiState.value.activeTicket
        val timeStr = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
        val userMsgId = "u_${UUID.randomUUID()}"
        val aiMsgId = "ai_${UUID.randomUUID()}"

        val userMessage = ChatMessage(
            id = userMsgId,
            sender = MessageSender.USER,
            senderName = "You",
            timestamp = timeStr,
            text = cleanText.ifEmpty { "Attached photo for inspection" },
            attachedBitmap = attachedBitmap,
        )
        val streamingPlaceholder = ChatMessage(
            id = aiMsgId,
            sender = MessageSender.AI,
            senderName = "ResolveAI Assistant",
            timestamp = "Just now",
            text = "",
            isStreaming = true,
        )

        updateTicket(ticket.id) { current ->
            current.copy(
                messages = current.messages + userMessage + streamingPlaceholder,
                updatedAgo = "Just now",
            )
        }

        activeStreamJob?.cancel()
        activeStreamJob = viewModelScope.launch {
            _uiState.update { it.copy(isStreamingReply = true) }
            try {
                aiRepository.streamSupportReply(
                    order = ticket.order,
                    history = ticket.messages + userMessage,
                    userMessage = cleanText.ifEmpty { "Please analyze this attached delivery photo." },
                    attachedBitmap = attachedBitmap,
                ).collect { partialText ->
                    updateMessage(ticket.id, aiMsgId) { msg ->
                        msg.copy(text = partialText, isStreaming = true, isError = false)
                    }
                }
                updateMessage(ticket.id, aiMsgId) { msg ->
                    msg.copy(isStreaming = false)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Error streaming AI response", e)
                val errorText = e.localizedMessage
                    ?: "Unable to reach ResolveAI right now. Please try again or talk to a human specialist."
                updateMessage(ticket.id, aiMsgId) { msg ->
                    msg.copy(
                        text = errorText,
                        isStreaming = false,
                        isError = true,
                    )
                }
            } finally {
                _uiState.update { it.copy(isStreamingReply = false) }
            }
        }
    }

    fun switchOrder(order: OrderSummary) {
        val matchingTicket = _uiState.value.tickets.firstOrNull { it.order.id == order.id }
        if (matchingTicket != null) {
            _uiState.update {
                it.copy(
                    activeTicketId = matchingTicket.id,
                    showOrderSwitcher = false,
                    snackbarMessage = "Switched context to ${order.orderCode}",
                )
            }
        } else {
            _uiState.update { it.copy(showOrderSwitcher = false) }
            startChatWithQuery("Check status for ${order.orderCode}", order)
        }
    }

    fun setFeedbackVote(vote: FeedbackVote) {
        val ticket = _uiState.value.activeTicket
        val nextVote = if (ticket.feedbackVote == vote) FeedbackVote.NONE else vote
        updateTicket(ticket.id) { it.copy(feedbackVote = nextVote) }
    }

    fun setOrderSwitcherVisible(visible: Boolean) {
        _uiState.update { it.copy(showOrderSwitcher = visible) }
    }

    fun setPhotoInspectorVisible(visible: Boolean) {
        _uiState.update { it.copy(showPhotoInspector = visible) }
    }

    fun openHandoffSheet() {
        val ticket = _uiState.value.activeTicket
        val baseBrief = HandoffBrief(
            issueType = if (ticket.order.id == SupportSeedData.order4821.id) {
                "Missing Delivered Package / Delivery Dispute"
            } else {
                "${ticket.order.orderCode} Support Escalation"
            },
            targetItem = "${ticket.order.orderCode} (${ticket.order.itemTitle} • ${ticket.order.priceFormatted})",
            insuredBadge = if (ticket.order.isInsured) "Insured" else "Standard",
            steps = SupportSeedData.defaultHandoffBrief.steps,
            recommendedAction = SupportSeedData.defaultHandoffBrief.recommendedAction,
        )
        _uiState.update {
            it.copy(
                showHandoffSheet = true,
                handoffBrief = baseBrief,
                briefNotice = null,
            )
        }

        if (aiRepository.isFirebaseConfigured()) {
            viewModelScope.launch {
                _uiState.update { it.copy(isRefreshingBrief = true) }
                try {
                    val liveBrief = aiRepository.generateHandoffBrief(
                        order = ticket.order,
                        history = ticket.messages,
                    )
                    _uiState.update {
                        it.copy(
                            handoffBrief = liveBrief,
                            isRefreshingBrief = false,
                        )
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Log.w(TAG, "Using cached handoff brief: ${e.message}")
                    _uiState.update {
                        it.copy(
                            isRefreshingBrief = false,
                            briefNotice = e.localizedMessage,
                        )
                    }
                }
            }
        }
    }

    fun dismissHandoffSheet() {
        _uiState.update { it.copy(showHandoffSheet = false) }
    }

    fun continueInLiveChatWithAgent() {
        val ticket = _uiState.value.activeTicket
        val timeStr = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
        val agentMsg = ChatMessage(
            id = "ag_${UUID.randomUUID()}",
            sender = MessageSender.AGENT,
            senderName = "Sarah M. • Logistics Tier 2",
            timestamp = timeStr,
            text = "Hi! I've reviewed your ResolveAI handoff brief for ${ticket.order.orderCode} (${ticket.order.itemTitle}). I'm initiating a priority carrier trace now and have authorized instant store-credit protection if the parcel isn't located within 2 hours.",
        )
        updateTicket(ticket.id) { current ->
            current.copy(
                messages = current.messages + agentMsg,
                escalatedToAgent = true,
                updatedAgo = "Just now",
            )
        }
        _uiState.update {
            it.copy(
                showHandoffSheet = false,
                snackbarMessage = "Connected with Sarah M. in Live Chat",
            )
        }
    }

    fun requestCallback() {
        val ticket = _uiState.value.activeTicket
        updateTicket(ticket.id) { current ->
            current.copy(callbackRequested = true, updatedAgo = "Just now")
        }
        _uiState.update {
            it.copy(
                showHandoffSheet = false,
                snackbarMessage = "Callback requested — Sarah M. will call within 2 mins",
            )
        }
    }

    fun markActiveTicketResolved() {
        val ticket = _uiState.value.activeTicket
        val timeStr = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date())
        val summaryMsg = ChatMessage(
            id = "res_${UUID.randomUUID()}",
            sender = MessageSender.AI,
            senderName = "ResolveAI Assistant",
            timestamp = timeStr,
            text = "Query marked as Resolved! A summary transcript for ${ticket.order.orderCode} has been saved to your Tickets history.",
        )
        updateTicket(ticket.id) { current ->
            current.copy(
                status = TicketStatus.RESOLVED,
                updatedAgo = "Just now",
                slaText = "Resolved",
                messages = current.messages + summaryMsg,
            )
        }
        _uiState.update {
            it.copy(
                showHandoffSheet = false,
                snackbarMessage = "${ticket.order.orderCode} marked as Resolved",
            )
        }
    }

    fun clearActiveConversation() {
        val ticket = _uiState.value.activeTicket
        val original = SupportSeedData.initialTickets.firstOrNull { it.id == ticket.id }
        updateTicket(ticket.id) { current ->
            current.copy(
                messages = original?.messages ?: emptyList(),
                status = original?.status ?: TicketStatus.IN_PROGRESS,
                escalatedToAgent = false,
                callbackRequested = false,
            )
        }
        _uiState.update { it.copy(snackbarMessage = "Conversation reset") }
    }

    fun toggleVoiceListening() {
        val currentlyListening = _uiState.value.isVoiceListening
        voiceTimerJob?.cancel()
        if (currentlyListening) {
            _uiState.update { it.copy(isVoiceListening = false) }
        } else {
            _uiState.update { it.copy(isVoiceListening = true) }
            voiceTimerJob = viewModelScope.launch {
                delay(3_000L)
                _uiState.update { it.copy(isVoiceListening = false) }
            }
        }
    }

    fun clearSnackbar() {
        _uiState.update { it.copy(snackbarMessage = null) }
    }

    fun setThemePreference(theme: ThemePreference) {
        viewModelScope.launch { settingsPreferences.setTheme(theme) }
    }

    fun setInstantAlerts(enabled: Boolean) {
        viewModelScope.launch { settingsPreferences.setInstantAlerts(enabled) }
    }

    fun setShareTelemetry(enabled: Boolean) {
        viewModelScope.launch { settingsPreferences.setShareTelemetry(enabled) }
    }

    fun setVoiceAssist(enabled: Boolean) {
        viewModelScope.launch { settingsPreferences.setVoiceAssist(enabled) }
    }

    private fun updateTicket(ticketId: String, transform: (SupportTicket) -> SupportTicket) {
        _uiState.update { state ->
            state.copy(
                tickets = state.tickets.map { if (it.id == ticketId) transform(it) else it }
            )
        }
    }

    private fun updateMessage(
        ticketId: String,
        messageId: String,
        transform: (ChatMessage) -> ChatMessage,
    ) {
        updateTicket(ticketId) { ticket ->
            ticket.copy(
                messages = ticket.messages.map { if (it.id == messageId) transform(it) else it }
            )
        }
    }
}
