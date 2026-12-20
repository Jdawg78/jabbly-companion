package com.jabbly.companion.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.jabbly.companion.data.CharacterItem
import com.jabbly.companion.data.ChatMessageItem
import com.jabbly.companion.data.JabblyRepository
import com.jabbly.companion.data.JabblyUser
import com.jabbly.companion.data.SessionItem
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.random.Random

data class DiceRollEntry(
    val id: Long,
    val title: String,
    val detail: String,
    val total: Int,
)

@OptIn(ExperimentalCoroutinesApi::class)
class JabblyViewModel(
    private val repo: JabblyRepository = JabblyRepository(),
) : ViewModel() {

    val user: StateFlow<JabblyUser> = repo.observeUser()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), JabblyUser())

    val sessions: StateFlow<List<SessionItem>> = repo.observePublicSessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val characters: StateFlow<List<CharacterItem>> = user
        .flatMapLatest { repo.observeCharacters(it.uid) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _selectedRoom = MutableStateFlow("general")
    val selectedRoom: StateFlow<String> = _selectedRoom.asStateFlow()

    val chatMessages: StateFlow<List<ChatMessageItem>> = _selectedRoom
        .flatMapLatest { repo.observeChatMessages(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _diceHistory = MutableStateFlow<List<DiceRollEntry>>(emptyList())
    val diceHistory: StateFlow<List<DiceRollEntry>> = _diceHistory.asStateFlow()

    private val _authError = MutableStateFlow<String?>(null)
    val authError: StateFlow<String?> = _authError.asStateFlow()

    private val _authLoading = MutableStateFlow(false)
    val authLoading: StateFlow<Boolean> = _authLoading.asStateFlow()

    private val _inviteLookupMessage = MutableStateFlow<String?>(null)
    val inviteLookupMessage: StateFlow<String?> = _inviteLookupMessage.asStateFlow()

    fun selectRoom(roomId: String) {
        _selectedRoom.value = roomId
    }

    fun signIn(usernameOrEmail: String, password: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _authLoading.value = true
            _authError.value = null
            try {
                repo.signIn(usernameOrEmail, password)
                onSuccess()
            } catch (e: Exception) {
                _authError.value = e.message ?: "Sign-in failed."
            } finally {
                _authLoading.value = false
            }
        }
    }

    fun signOut() {
        repo.signOut()
    }

    fun clearAuthError() {
        _authError.value = null
    }

    fun sendMessage(text: String) {
        viewModelScope.launch {
            runCatching {
                repo.sendChatMessage(_selectedRoom.value, user.value, text)
            }
        }
    }

    fun lookupInvite(code: String, onFound: (SessionItem) -> Unit) {
        viewModelScope.launch {
            _inviteLookupMessage.value = "Looking up invite code…"
            try {
                val found = repo.findSessionByInviteCode(code)
                if (found != null) {
                    _inviteLookupMessage.value = "Found: ${found.name}"
                    onFound(found)
                } else {
                    _inviteLookupMessage.value = "No session found for code \"${code.trim().uppercase()}\"."
                }
            } catch (e: Exception) {
                _inviteLookupMessage.value = e.message ?: "Lookup failed."
            }
        }
    }

    fun rollDice(count: Int, sides: Int, modifier: Int = 0, label: String? = null) {
        val safeCount = count.coerceIn(1, 30)
        val safeSides = sides.coerceIn(2, 1000)
        val rolls = List(safeCount) { Random.nextInt(1, safeSides + 1) }
        val total = rolls.sum() + modifier
        val modText = when {
            modifier > 0 -> " + $modifier"
            modifier < 0 -> " - ${-modifier}"
            else -> ""
        }
        val title = label ?: "${safeCount}d$safeSides$modText"
        val detail = "[${rolls.joinToString(", ")}]$modText"
        val entry = DiceRollEntry(System.nanoTime(), title, detail, total)
        _diceHistory.value = listOf(entry) + _diceHistory.value.take(24)
    }
}
