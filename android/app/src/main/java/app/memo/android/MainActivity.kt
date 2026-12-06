package app.memo.android

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import app.memo.android.data.Entry
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

class MainActivity : ComponentActivity() {
    private val timelineViewModel by viewModels<TimelineViewModel> {
        viewModelFactory {
            initializer {
                val database = (application as MemoApplication).database
                TimelineViewModel(database.entries(), createSavedStateHandle())
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(colorScheme = if (isSystemInDarkTheme()) darkColorScheme() else lightColorScheme()) {
                MemoHome(timelineViewModel)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MemoHome(viewModel: TimelineViewModel) {
    val timeline by viewModel.timeline.collectAsStateWithLifecycle()
    val draftId by viewModel.draftId.collectAsStateWithLifecycle()
    val draftText by viewModel.draftText.collectAsStateWithLifecycle()
    val saveStatus by viewModel.saveStatus.collectAsStateWithLifecycle()
    val newEntry = stringResource(R.string.new_entry)

    Scaffold(
        topBar = { TopAppBar(title = { Text(stringResource(R.string.app_name)) }) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = viewModel::openEditor,
                modifier = Modifier.semantics { contentDescription = newEntry },
            ) {
                Text("+", style = MaterialTheme.typography.headlineSmall)
            }
        },
    ) { contentPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding),
        ) {
            when (val state = timeline) {
                Timeline.Loading -> CircularProgressIndicator(Modifier.align(Alignment.Center))
                Timeline.Failed -> Text(
                    stringResource(R.string.timeline_unavailable),
                    modifier = Modifier.align(Alignment.Center).padding(24.dp),
                )
                is Timeline.Ready -> TimelineEntries(state.entries)
            }
        }
    }

    if (draftId != null) {
        EntryEditor(
            text = draftText,
            status = saveStatus,
            onTextChange = viewModel::changeDraft,
            onDismiss = viewModel::cancelEditor,
            onSave = viewModel::save,
        )
    }
}

@Composable
private fun TimelineEntries(entries: List<Entry>) {
    if (entries.isEmpty()) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(stringResource(R.string.empty_timeline), style = MaterialTheme.typography.headlineSmall)
            Text(stringResource(R.string.empty_timeline_hint), style = MaterialTheme.typography.bodyMedium)
        }
        return
    }

    val entriesByDay = remember(entries) { entries.groupBy(Entry::day) }
    val dateFormatter = remember { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM) }
    LazyColumn(
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        entriesByDay.forEach { (day, dayEntries) ->
            item(key = "day-$day") {
                Text(
                    text = LocalDate.ofEpochDay(day).format(dateFormatter),
                    modifier = Modifier.padding(top = 8.dp),
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            items(dayEntries, key = Entry::id) { entry ->
                Card(Modifier.fillMaxWidth()) {
                    Text(
                        text = entry.text,
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            }
        }
    }
}

@Composable
private fun EntryEditor(
    text: String,
    status: SaveStatus,
    onTextChange: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    val saving = status == SaveStatus.Saving
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.new_entry)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = onTextChange,
                    enabled = !saving,
                    modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                    label = { Text(stringResource(R.string.entry_text)) },
                    minLines = 3,
                    maxLines = 6,
                )
                if (status == SaveStatus.Failed) {
                    Text(stringResource(R.string.entry_save_failed), color = MaterialTheme.colorScheme.error)
                }
            }
            LaunchedEffect(Unit) { focusRequester.requestFocus() }
        },
        confirmButton = {
            Button(enabled = text.isNotBlank() && !saving, onClick = onSave) {
                Text(stringResource(if (saving) R.string.saving_entry else R.string.save_entry))
            }
        },
        dismissButton = {
            TextButton(enabled = !saving, onClick = onDismiss) {
                Text(stringResource(R.string.cancel_entry))
            }
        },
    )
}
