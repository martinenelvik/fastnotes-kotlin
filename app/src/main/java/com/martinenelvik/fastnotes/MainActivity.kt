package com.martinenelvik.fastnotes

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.martinenelvik.fastnotes.ui.theme.FastNotesTheme
import kotlinx.coroutines.launch
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.automirrored.filled.ArrowBack

data class Note(
    val id: Int,
    val title: String,
    val content: String

)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            FastNotesTheme(darkTheme = true) {
                FastNotesApp()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FastNotesApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val storedRaw by NotesStorage.notesJsonFlow(context).collectAsState(initial = "")
    var notes by remember { mutableStateOf(emptyList<Note>()) }


    var selectedId by remember { mutableStateOf<Int?>(null) }


    LaunchedEffect(storedRaw) {
        notes = NotesCodec.decode(storedRaw)
    }

    val selectedNote = notes.firstOrNull { it.id == selectedId }

    if (selectedNote == null) {
        NotesListScreen(
            notes = notes,
            onAdd = {
                val nextId = (notes.maxOfOrNull { it.id } ?: 0) + 1
                notes = notes + Note(nextId, "Nytt notat #$nextId", "")
            },
            onOpen = { noteId -> selectedId = noteId },
                    onDelete = { id ->
                val updatedList = notes.filterNot { it.id == id }
                notes = updatedList
                scope.launch {
                    NotesStorage.saveNotesJson(context, NotesCodec.encode(updatedList))
                }
            }
        )
    } else {
        NoteEditorScreen(
            note = selectedNote,
            onBack = { selectedId = null },
            onSave = { updated ->
                val updatedList = notes.map { if (it.id == updated.id) updated else it }
                notes = updatedList
                selectedId = null

                scope.launch {
                    NotesStorage.saveNotesJson(context, NotesCodec.encode(updatedList))
                }
            }
        )
    }
}


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotesListScreen(
    notes: List<Note>,
    onAdd: () -> Unit,
    onOpen: (Int) -> Unit,
    onDelete: (Int) -> Unit
) {
    Scaffold(
        topBar = { TopAppBar(title = { Text("FastNotes") }) },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAdd,
                containerColor = Color(0xFFFFD179)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Nytt notat",
                    tint = Color(0xFF121212)
                )
            }
        }
    ) { padding ->
        NotesList(
            notes = notes,
            modifier = Modifier.padding(padding).fillMaxSize(),
            onOpen = onOpen,
            onDelete = onDelete
        )
    }
}

@Composable
fun NotesList(
    notes: List<Note>,
    modifier: Modifier = Modifier,
    onOpen: (Int) -> Unit,
    onDelete: (Int) -> Unit
) {
    if (notes.isEmpty()) {
        Box(modifier, contentAlignment = Alignment.Center) {
            Text("Ingen notater ennå. Trykk + for å legge til.")
        }
        return
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .imePadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(notes, key = { it.id }) { note ->
            NoteCard(
                note = note,
                onClick = { onOpen(note.id) },
                onDelete = { onDelete(note.id)})
        }
    }
}

@Composable
fun NoteCard(note: Note, onClick: () -> Unit, onDelete: () -> Unit) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth().height(110.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(note.title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
                Spacer(Modifier.height(6.dp))
                Text(note.content.ifBlank { "—" }, maxLines = 2)
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Slett")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditorScreen(
    note: Note,
    onBack: () -> Unit,
    onSave: (Note) -> Unit
) {
    var title by remember(note.id) { mutableStateOf(note.title) }
    var content by remember(note.id) { mutableStateOf(note.content) }

    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    LaunchedEffect(note.id) {
        focusRequester.requestFocus()
        keyboard?.show()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Rediger notat") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Tilbake")
                    }
                },
                actions = {
                    TextButton(onClick = { onSave(note.copy(title = title, content = content)) }) {
                        Text("Lagre")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .imePadding()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Tittel") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .focusRequester(focusRequester),
                colors = TextFieldDefaults.colors(
                    focusedLabelColor = Color.LightGray,
                    unfocusedLabelColor = Color.Gray,
                    focusedContainerColor = Color(0xFF1E1E1E),
                    unfocusedContainerColor = Color(0xFF1E1E1E),
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    cursorColor = Color(0xFF6200EE)
                )
            )

            TextField(
                value = content,
                onValueChange = { content = it },
                label = { Text("Innhold") },
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                colors = TextFieldDefaults.colors(
                    focusedLabelColor = Color.LightGray,
                    unfocusedLabelColor = Color.Gray,
                    focusedContainerColor = Color(0xFF1E1E1E),
                    unfocusedContainerColor = Color(0xFF1E1E1E),
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    cursorColor = Color(0xFFFFD179)
                )
            )
        }
    }
}