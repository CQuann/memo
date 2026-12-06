package app.memo.android

import android.database.sqlite.SQLiteException
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import app.memo.android.data.Entry
import app.memo.android.data.EntryDao
import java.time.ZonedDateTime
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface Timeline {
    data object Loading : Timeline
    data object Failed : Timeline
    data class Ready(val entries: List<Entry>) : Timeline
}

enum class SaveStatus {
    Idle,
    Saving,
    Failed,
}

class TimelineViewModel(
    private val entries: EntryDao,
    private val savedState: SavedStateHandle,
) : ViewModel() {
    val timeline = entries.observeEntries()
        .map<List<Entry>, Timeline> { Timeline.Ready(it) }
        .catch { error ->
            if (error !is SQLiteException) throw error
            emit(Timeline.Failed)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), Timeline.Loading)

    val draftId = savedState.getStateFlow<String?>("draft_id", null)
    val draftText = savedState.getStateFlow("draft_text", "")

    private val mutableSaveStatus = MutableStateFlow(SaveStatus.Idle)
    val saveStatus = mutableSaveStatus.asStateFlow()

    fun openEditor() {
        if (draftId.value == null) {
            savedState["draft_id"] = UUID.randomUUID().toString()
        }
    }

    fun changeDraft(text: String) {
        savedState["draft_text"] = text
    }

    fun cancelEditor() {
        if (saveStatus.value == SaveStatus.Saving) return
        clearDraft()
    }

    fun save() {
        if (saveStatus.value == SaveStatus.Saving) return
        val id = draftId.value ?: return
        val text = draftText.value.trim()
        if (text.isEmpty()) return

        mutableSaveStatus.value = SaveStatus.Saving
        viewModelScope.launch {
            try {
                val now = ZonedDateTime.now()
                entries.insert(
                    Entry(
                        id = id,
                        text = text,
                        day = now.toLocalDate().toEpochDay(),
                        createdAt = now.toInstant().toEpochMilli(),
                    ),
                )
                clearDraft()
            } catch (_: SQLiteException) {
                mutableSaveStatus.value = SaveStatus.Failed
            }
        }
    }

    private fun clearDraft() {
        savedState["draft_text"] = ""
        savedState["draft_id"] = null
        mutableSaveStatus.value = SaveStatus.Idle
    }
}
