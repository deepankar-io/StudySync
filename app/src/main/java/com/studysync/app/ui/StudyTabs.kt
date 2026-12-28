package com.studysync.app.ui

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.studysync.app.AlarmScheduler
import com.studysync.app.data.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubjectsTab(
    subjects: List<Subject>,
    allChapters: List<Chapter>,
    dao: StudyDao
) {
    var selectedSubject by remember { mutableStateOf<Subject?>(null) }
    var showAddSubjectDialog by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    if (selectedSubject != null) {
        BackHandler { selectedSubject = null }
        SubjectDetailScreen(
            subject = selectedSubject!!,
            dao = dao,
            onBack = { selectedSubject = null }
        )
    } else {
        Scaffold(
            topBar = { TopAppBar(title = { Text("Subjects & Syllabus", fontWeight = FontWeight.Bold) }) },
            floatingActionButton = {
                FloatingActionButton(onClick = { showAddSubjectDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Add Subject")
                }
            }
        ) { padding ->
            if (subjects.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                    Text("Tap + to add your subjects (e.g. Physics, Chemistry, CS)")
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(subjects, key = { it.id }) { subject ->
                        val subChapters = allChapters.filter { it.subjectId == subject.id }
                        val completed = subChapters.count { it.status == ChapterStatus.COMPLETED }
                        val progress = if (subChapters.isEmpty()) 0f else completed.toFloat() / subChapters.size

                        Card(
                            modifier = Modifier.fillMaxWidth().clickable { selectedSubject = subject },
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(14.dp).clip(CircleShape).background(Color(subject.colorHex)))
                                    Spacer(Modifier.width(10.dp))
                                    Text(
                                        text = subject.name,
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = "${subject.studyMinutes}m studied",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    IconButton(onClick = { scope.launch { dao.deleteSubject(subject) } }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Gray)
                                    }
                                }
                                Spacer(Modifier.height(8.dp))
                                LinearProgressIndicator(
                                    progress = { progress },
                                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                                    color = Color(subject.colorHex)
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "$completed / ${subChapters.size} chapters completed (${(progress * 100).toInt()}%)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddSubjectDialog) {
        var name by remember { mutableStateOf("") }
        val colors = listOf(0xFF7E57C2, 0xFF26A69A, 0xFF42A5F5, 0xFFFF7043, 0xFFEC407A)
        var selectedColor by remember { mutableStateOf(colors.first()) }

        AlertDialog(
            onDismissRequest = { showAddSubjectDialog = false },
            title = { Text("Add Subject") },
            text = {
                Column {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Subject Name") },
                        singleLine = true
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        colors.forEach { color ->
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(Color(color))
                                    .border(
                                        width = if (selectedColor == color) 2.dp else 0.dp,
                                        color = Color.White,
                                        shape = CircleShape
                                    )
                                    .clickable { selectedColor = color }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (name.isNotBlank()) {
                        scope.launch {
                            dao.insertSubject(Subject(name = name.trim(), colorHex = selectedColor))
                            showAddSubjectDialog = false
                        }
                    }
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showAddSubjectDialog = false }) { Text("Cancel") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubjectDetailScreen(subject: Subject, dao: StudyDao, onBack: () -> Unit) {
    val chapters by dao.getChaptersForSubject(subject.id).collectAsState(initial = emptyList())
    var showAddChapterDialog by remember { mutableStateOf(false) }
    var editingNoteChapter by remember { mutableStateOf<Chapter?>(null) }
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(subject.name, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddChapterDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Add Chapter")
            }
        }
    ) { padding ->
        if (chapters.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("No chapters yet. Tap + to add chapters.")
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(chapters, key = { it.id }) { chapter ->
                    Card(
                        modifier = Modifier.fillMaxWidth().clickable { editingNoteChapter = chapter },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(chapter.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Medium)
                                Text(
                                    text = if (chapter.notes.isNotBlank()) "Note: ${chapter.notes}" else "Tap to add notes/formulas",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                modifier = Modifier.clip(RoundedCornerShape(8.dp)).clickable {
                                    scope.launch { dao.updateChapter(chapter.copy(status = chapter.status.next())) }
                                },
                                color = Color(chapter.status.colorHex).copy(alpha = 0.2f)
                            ) {
                                Text(
                                    text = chapter.status.label,
                                    color = Color(chapter.status.colorHex),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            IconButton(onClick = { scope.launch { dao.deleteChapter(chapter) } }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Gray)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddChapterDialog) {
        var title by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddChapterDialog = false },
            title = { Text("Add Chapter") },
            text = {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Chapter Title") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    if (title.isNotBlank()) {
                        scope.launch {
                            dao.insertChapter(Chapter(subjectId = subject.id, title = title.trim()))
                            showAddChapterDialog = false
                        }
                    }
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showAddChapterDialog = false }) { Text("Cancel") } }
        )
    }

    if (editingNoteChapter != null) {
        var notes by remember { mutableStateOf(editingNoteChapter!!.notes) }
        AlertDialog(
            onDismissRequest = { editingNoteChapter = null },
            title = { Text("Notes — ${editingNoteChapter!!.title}") },
            text = {
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Key formulas, weak points, or reminders") },
                    minLines = 4
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        dao.updateChapter(editingNoteChapter!!.copy(notes = notes.trim()))
                        editingNoteChapter = null
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editingNoteChapter = null }) { Text("Cancel") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DuesTab(
    subjects: List<Subject>,
    calendarItems: List<CalendarItem>,
    dao: StudyDao
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dues = calendarItems.filter { it.type == EventType.DUE }
    var showAddDueDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Dues & Practicals", fontWeight = FontWeight.Bold) }) },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDueDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Add Due")
            }
        }
    ) { padding ->
        if (dues.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("No pending dues or practical files. Tap + to add one.")
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(dues, key = { it.id }) { due ->
                    val daysLeft = runCatching {
                        ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(due.date))
                    }.getOrNull()

                    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = due.isDone,
                                onCheckedChange = { scope.launch { dao.updateCalendarItem(due.copy(isDone = !due.isDone)) } }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = due.title,
                                    fontWeight = FontWeight.Bold,
                                    textDecoration = if (due.isDone) TextDecoration.LineThrough else TextDecoration.None
                                )
                                Text(
                                    text = "Due: ${due.date}" + if (due.subjectName.isNotBlank()) " • ${due.subjectName}" else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (daysLeft != null && !due.isDone) {
                                Text(
                                    text = when {
                                        daysLeft < 0 -> "Overdue"
                                        daysLeft == 0L -> "Today"
                                        else -> "${daysLeft}d left"
                                    },
                                    color = if (daysLeft <= 1) Color(0xFFEF5350) else Color(0xFFFFCA28),
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            IconButton(onClick = { scope.launch { dao.deleteCalendarItem(due) } }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Gray)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDueDialog) {
        var title by remember { mutableStateOf("") }
        var dateStr by remember { mutableStateOf(LocalDate.now().plusDays(2).toString()) }
        var subjectName by remember { mutableStateOf(subjects.firstOrNull()?.name ?: "") }

        AlertDialog(
            onDismissRequest = { showAddDueDialog = false },
            title = { Text("Add Assignment / Practical Due") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Task (e.g. Physics Lab File)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = subjectName,
                        onValueChange = { subjectName = it },
                        label = { Text("Subject") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = dateStr,
                        onValueChange = { dateStr = it },
                        label = { Text("Due Date (YYYY-MM-DD)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    if (title.isNotBlank()) {
                        scope.launch {
                            val item = CalendarItem(
                                date = dateStr.trim(),
                                title = title.trim(),
                                type = EventType.DUE,
                                subjectName = subjectName.trim(),
                                reminderTime = "08:00"
                            )
                            val id = dao.insertCalendarItem(item).toInt()
                            AlarmScheduler.dateTimeToMillis(item.date, "08:00")?.let { millis ->
                                AlarmScheduler.scheduleExact(
                                    context = context,
                                    requestCode = 20000 + id,
                                    triggerAtMillis = millis,
                                    title = "Due Today: ${item.title}",
                                    message = "Subject: ${item.subjectName}",
                                    isAlarm = false
                                )
                            }
                            showAddDueDialog = false
                        }
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddDueDialog = false }) { Text("Cancel") } }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusAndAlarmsTab(
    subjects: List<Subject>,
    alarms: List<StudyAlarm>,
    dao: StudyDao
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedMinutes by remember { mutableIntStateOf(25) }
    var remainingSeconds by remember { mutableIntStateOf(25 * 60) }
    var isRunning by remember { mutableStateOf(false) }
    var activeSubject by remember { mutableStateOf<Subject?>(null) }
    var showAddAlarmDialog by remember { mutableStateOf(false) }

    LaunchedEffect(isRunning) {
        while (isRunning && remainingSeconds > 0) {
            delay(1000L)
            remainingSeconds--
        }
        if (isRunning && remainingSeconds == 0) {
            isRunning = false
            activeSubject?.let { subj ->
                dao.updateSubject(subj.copy(studyMinutes = subj.studyMinutes + selectedMinutes))
            }
        }
    }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Focus Timer & Alarms", fontWeight = FontWeight.Bold) }) }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Study Session Timer", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(12.dp))

                        val mins = remainingSeconds / 60
                        val secs = remainingSeconds % 60
                        Text(
                            text = String.format(Locale.US, "%02d:%02d", mins, secs),
                            style = MaterialTheme.typography.displayLarge,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Spacer(Modifier.height(12.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(15, 25, 45, 60).forEach { preset ->
                                FilterChip(
                                    selected = selectedMinutes == preset && !isRunning,
                                    onClick = {
                                        if (!isRunning) {
                                            selectedMinutes = preset
                                            remainingSeconds = preset * 60
                                        }
                                    },
                                    label = { Text("${preset}m") }
                                )
                            }
                        }

                        if (subjects.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(subjects) { subj ->
                                    FilterChip(
                                        selected = activeSubject?.id == subj.id,
                                        onClick = { activeSubject = if (activeSubject?.id == subj.id) null else subj },
                                        label = { Text(subj.name) }
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(14.dp))

                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Button(onClick = { isRunning = !isRunning }) {
                                Icon(if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text(if (isRunning) "Pause" else "Start")
                            }
                            OutlinedButton(onClick = {
                                isRunning = false
                                remainingSeconds = selectedMinutes * 60
                            }) { Text("Reset") }
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Study & Wake-Up Alarms", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    FilledTonalButton(onClick = { showAddAlarmDialog = true }) {
                        Icon(Icons.Default.AlarmAdd, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New Alarm")
                    }
                }
            }

            if (alarms.isEmpty()) {
                item {
                    Text(
                        "No study alarms set. Add a morning revision or mock test alarm.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(alarms, key = { it.id }) { alarm ->
                    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
                        Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = String.format(Locale.US, "%02d:%02d", alarm.hour, alarm.minute),
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(alarm.label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = alarm.isEnabled,
                                onCheckedChange = { enabled ->
                                    scope.launch {
                                        dao.updateAlarm(alarm.copy(isEnabled = enabled))
                                        if (enabled) scheduleDailyOrNextAlarm(context, alarm)
                                    }
                                }
                            )
                            IconButton(onClick = { scope.launch { dao.deleteAlarm(alarm) } }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Gray)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddAlarmDialog) {
        var hourStr by remember { mutableStateOf("06") }
        var minStr by remember { mutableStateOf("00") }
        var label by remember { mutableStateOf("Morning Revision") }

        AlertDialog(
            onDismissRequest = { showAddAlarmDialog = false },
            title = { Text("Set Study Alarm") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = hourStr,
                            onValueChange = { if (it.length <= 2) hourStr = it },
                            label = { Text("Hour (0-23)") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = minStr,
                            onValueChange = { if (it.length <= 2) minStr = it },
                            label = { Text("Min (0-59)") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it },
                        label = { Text("Alarm Label") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val h = hourStr.toIntOrNull()?.coerceIn(0, 23) ?: 6
                    val m = minStr.toIntOrNull()?.coerceIn(0, 59) ?: 0
                    scope.launch {
                        val alarm = StudyAlarm(hour = h, minute = m, label = label.trim().ifBlank { "Study Alarm" })
                        val id = dao.insertAlarm(alarm).toInt()
                        scheduleDailyOrNextAlarm(context, alarm.copy(id = id))
                        showAddAlarmDialog = false
                    }
                }) { Text("Set Alarm") }
            },
            dismissButton = { TextButton(onClick = { showAddAlarmDialog = false }) { Text("Cancel") } }
        )
    }
}

private fun scheduleDailyOrNextAlarm(context: Context, alarm: StudyAlarm) {
    val now = LocalDateTime.now()
    var target = now.withHour(alarm.hour).withMinute(alarm.minute).withSecond(0).withNano(0)
    if (!target.isAfter(now)) target = target.plusDays(1)
    val millis = target.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    AlarmScheduler.scheduleExact(
        context = context,
        requestCode = 30000 + alarm.id,
        triggerAtMillis = millis,
        title = "Study Alarm: ${alarm.label}",
        message = String.format(Locale.US, "Scheduled for %02d:%02d", alarm.hour, alarm.minute),
        isAlarm = true
    )
}