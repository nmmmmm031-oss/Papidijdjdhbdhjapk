package com.example.ui.screens.library

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.LibraryBooks
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.tr
import com.example.data.local.AchievementEntity
import com.example.data.local.CartoonProjectEntity
import com.example.data.local.ConversationEntity
import com.example.data.local.FavoriteAudioEntity
import com.example.data.local.NoteEntity
import com.example.data.local.StoryEntity
import com.example.data.local.TaskReminderEntity
import com.example.domain.AssistantActions
import com.example.ui.components.EmptyStateView
import com.example.ui.components.GlassCard
import com.example.ui.components.SectionHeader
import com.example.ui.theme.CoralRed
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MintEmerald
import com.example.ui.theme.MutedSlate
import com.example.ui.theme.VividPurple
import com.example.ui.theme.WarmAmber

@Composable
fun LibraryScreen(
    stories: List<StoryEntity>,
    projects: List<CartoonProjectEntity>,
    notes: List<NoteEntity>,
    tasks: List<TaskReminderEntity>,
    savedChats: List<ConversationEntity>,
    audio: List<FavoriteAudioEntity>,
    achievements: List<AchievementEntity>,
    onAddNote: (title: String, body: String) -> Unit,
    onRenameNote: (NoteEntity, String) -> Unit,
    onDeleteNote: (NoteEntity) -> Unit,
    onAddTask: (title: String, dueMinutesFromNow: Int?) -> Unit,
    onToggleTask: (TaskReminderEntity) -> Unit,
    onDeleteTask: (TaskReminderEntity) -> Unit,
    onDeleteStory: (StoryEntity) -> Unit,
    onDeleteProject: (CartoonProjectEntity) -> Unit,
    onDeleteChat: (ConversationEntity) -> Unit,
    onDeleteAudio: (FavoriteAudioEntity) -> Unit,
    onOpenStory: (StoryEntity) -> Unit,
    onOpenProject: (CartoonProjectEntity) -> Unit,
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var showAddNoteDialog by remember { mutableStateOf(false) }
    var showAddTaskDialog by remember { mutableStateOf(false) }
    var noteToRename by remember { mutableStateOf<NoteEntity?>(null) }

    val tabs = listOf(
        tr("المهام والملاحظات", "Tasks & Notes"),
        tr("القصص", "Stories"),
        tr("الكرتون", "Cartoons"),
        tr("المحادثات", "Chats"),
        tr("الصوتيات", "Audio"),
        tr("الإنجازات", "Badges"),
    )

    Column(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            SectionHeader(
                title = tr("مكتبتي ومنظم يومي", "My Library & Planner"),
                subtitle = tr("كل حاجتك محفوظة محلياً بأمان على جهازك", "Everything stored privately on your device"),
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                placeholder = { Text(tr("دور في مكتبتك...", "Search your library...")) },
                singleLine = true,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth().testTag("library_search_input"),
            )
        }

        ScrollableTabRow(selectedTabIndex = selectedTab, contentColor = ElectricCyan, edgePadding = 8.dp) {
            tabs.forEachIndexed { idx, title ->
                Tab(selected = selectedTab == idx, onClick = { selectedTab = idx }, text = { Text(title) })
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val q = searchQuery.trim().lowercase()
            when (selectedTab) {
                0 -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { showAddTaskDialog = true },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("library_add_task_button"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text(tr("مهمة/تذكير", "Add Task"))
                        }
                        Button(
                            onClick = { showAddNoteDialog = true },
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("library_add_note_button"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null)
                            Spacer(Modifier.width(4.dp))
                            Text(tr("ملاحظة", "Add Note"))
                        }
                    }
                    val fTasks = tasks.filter { q.isBlank() || it.title.lowercase().contains(q) }
                    if (fTasks.isNotEmpty()) {
                        Text(tr("المهام اليومية", "Daily Tasks"), style = MaterialTheme.typography.titleMedium, color = ElectricCyan)
                        fTasks.forEach { t ->
                            GlassCard(glowColor = if (t.isCompleted) MintEmerald else ElectricCyan) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    Checkbox(checked = t.isCompleted, onCheckedChange = { onToggleTask(t) })
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(t.title, style = MaterialTheme.typography.titleSmall)
                                        if (t.notifyEnabled) {
                                            Text(tr("تذكير مفعل", "Reminder set"), style = MaterialTheme.typography.labelSmall, color = WarmAmber)
                                        }
                                    }
                                    IconButton(onClick = { AssistantActions.setAlarm(context, 8, 0, t.title) }) {
                                        Icon(Icons.Rounded.Alarm, contentDescription = tr("منبه", "Alarm"), tint = WarmAmber)
                                    }
                                    IconButton(onClick = { onDeleteTask(t) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = tr("حذف", "Delete"), tint = CoralRed)
                                    }
                                }
                            }
                        }
                    }
                    val fNotes = notes.filter { q.isBlank() || it.title.lowercase().contains(q) || it.body.lowercase().contains(q) }
                    if (fNotes.isNotEmpty()) {
                        Text(tr("الملاحظات", "Notes"), style = MaterialTheme.typography.titleMedium, color = VividPurple)
                        fNotes.forEach { n ->
                            GlassCard(glowColor = VividPurple) {
                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(n.title, style = MaterialTheme.typography.titleSmall)
                                        Text(n.body, style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                                    }
                                    IconButton(onClick = { noteToRename = n }) {
                                        Icon(Icons.Rounded.Edit, contentDescription = tr("تعديل الاسم", "Rename"), tint = ElectricCyan)
                                    }
                                    IconButton(onClick = { onDeleteNote(n) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = tr("حذف", "Delete"), tint = CoralRed)
                                    }
                                }
                            }
                        }
                    }
                    if (fTasks.isEmpty() && fNotes.isEmpty()) {
                        EmptyStateView(Icons.Rounded.LibraryBooks, tr("لسه مفيش مهام أو ملاحظات", "No tasks or notes yet"), tr("ضيف أول مهمة أو ملاحظة فوق", "Add your first task or note above"))
                    }
                }
                1 -> {
                    val f = stories.filter { q.isBlank() || it.title.lowercase().contains(q) }
                    if (f.isEmpty()) EmptyStateView(Icons.Rounded.LibraryBooks, tr("مفيش قصص محفوظة", "No saved stories"), "")
                    f.forEach { s ->
                        GlassCard(onClick = { onOpenStory(s) }, glowColor = ElectricCyan) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(s.title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                                IconButton(onClick = { onDeleteStory(s) }) { Icon(Icons.Rounded.Delete, contentDescription = null, tint = CoralRed) }
                            }
                        }
                    }
                }
                2 -> {
                    val f = projects.filter { q.isBlank() || it.title.lowercase().contains(q) }
                    if (f.isEmpty()) EmptyStateView(Icons.Rounded.LibraryBooks, tr("مفيش مشاريع كرتون", "No cartoon projects"), "")
                    f.forEach { p ->
                        GlassCard(onClick = { onOpenProject(p) }, glowColor = VividPurple) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(p.title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                                IconButton(onClick = { onDeleteProject(p) }) { Icon(Icons.Rounded.Delete, contentDescription = null, tint = CoralRed) }
                            }
                        }
                    }
                }
                3 -> {
                    val f = savedChats.filter { q.isBlank() || it.title.lowercase().contains(q) }
                    if (f.isEmpty()) EmptyStateView(Icons.Rounded.LibraryBooks, tr("مفيش محادثات محفوظة", "No saved chats"), tr("دوس على أيقونة الحفظ جوه الدردشة", "Tap Save inside Chat screen"))
                    f.forEach { c ->
                        GlassCard(glowColor = ElectricCyan) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(c.title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                                IconButton(onClick = { onDeleteChat(c) }) { Icon(Icons.Rounded.Delete, contentDescription = null, tint = CoralRed) }
                            }
                        }
                    }
                }
                4 -> {
                    val f = audio.filter { q.isBlank() || it.title.lowercase().contains(q) }
                    if (f.isEmpty()) EmptyStateView(Icons.Rounded.LibraryBooks, tr("مفيش صوتيات مفضلة", "No favorite audio"), "")
                    f.forEach { a ->
                        GlassCard(glowColor = MintEmerald) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(a.title, modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                                IconButton(onClick = { onDeleteAudio(a) }) { Icon(Icons.Rounded.Delete, contentDescription = null, tint = CoralRed) }
                            }
                        }
                    }
                }
                5 -> {
                    achievements.forEach { a ->
                        GlassCard(glowColor = if (a.unlocked) WarmAmber else MutedSlate) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = if (a.unlocked) MintEmerald else MutedSlate)
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(tr(a.titleAr, a.titleEn), style = MaterialTheme.typography.titleSmall)
                                    Text(tr(a.descriptionAr, a.descriptionEn), style = MaterialTheme.typography.bodySmall, color = MutedSlate)
                                }
                                Text("+${a.xpReward}", color = WarmAmber)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }
    }

    if (showAddNoteDialog) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddNoteDialog = false },
            title = { Text(tr("ملاحظة جديدة", "New Note")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(tr("العنوان", "Title")) })
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text(tr("النص", "Details")) })
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (title.isNotBlank()) { onAddNote(title.trim(), body.trim()); showAddNoteDialog = false }
                }) { Text(tr("حفظ", "Save")) }
            },
            dismissButton = { TextButton(onClick = { showAddNoteDialog = false }) { Text(tr("إلغاء", "Cancel")) } },
        )
    }

    if (showAddTaskDialog) {
        var title by remember { mutableStateOf("") }
        var mins by remember { mutableStateOf("60") }
        AlertDialog(
            onDismissRequest = { showAddTaskDialog = false },
            title = { Text(tr("مهمة وتذكير جديد", "New Task & Reminder")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(tr("اسم المهمة", "Task title")) })
                    OutlinedTextField(value = mins, onValueChange = { mins = it.filter(Char::isDigit) }, label = { Text(tr("تذكير بعد كام دقيقة؟ (اختياري)", "Remind in minutes (optional)")) })
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (title.isNotBlank()) {
                        onAddTask(title.trim(), mins.toIntOrNull())
                        showAddTaskDialog = false
                    }
                }) { Text(tr("إضافة", "Add")) }
            },
            dismissButton = { TextButton(onClick = { showAddTaskDialog = false }) { Text(tr("إلغاء", "Cancel")) } },
        )
    }

    noteToRename?.let { n ->
        var newName by remember(n) { mutableStateOf(n.title) }
        AlertDialog(
            onDismissRequest = { noteToRename = null },
            title = { Text(tr("إعادة تسمية الملاحظة", "Rename Note")) },
            text = { OutlinedTextField(value = newName, onValueChange = { newName = it }) },
            confirmButton = {
                TextButton(onClick = {
                    if (newName.isNotBlank()) onRenameNote(n, newName.trim())
                    noteToRename = null
                }) { Text(tr("حفظ", "Save")) }
            },
            dismissButton = { TextButton(onClick = { noteToRename = null }) { Text(tr("إلغاء", "Cancel")) } },
        )
    }
}
