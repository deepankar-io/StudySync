package com.studysync.app.ui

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
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.studysync.app.AlarmScheduler
import com.studysync.app.data.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayDashboardTab(
    subjects: List<Subject>,
    chapters: List<Chapter>,
    calendarItems: List<CalendarItem>,
    holidays: List<Holiday>,
    dao: StudyDao,
    onStartFocus: () -> Unit
) {
    val today = LocalDate.now()
    val todayStr = today.toString()
    val scope = rememberCoroutineScope()

    val upcomingExams = calendarItems.filter {
        it.type == EventType.EXAM && !it.isDone && runCatching { !LocalDate.parse(it.date).isBefore(today) }.getOrDefault(false)
    }.sortedBy { it.date }

    val todayItems = calendarItems.filter { it.date == todayStr }
    val todayHolidays = holidays.filter { it.date == todayStr }
    val upcomingHolidays = holidays.filter {
        runCatching {
            val d = LocalDate.parse(it.date)
            !d.isBefore(today) && ChronoUnit.DAYS.between(today, d) <= 30
        }.getOrDefault(false)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("StudySync", fontWeight = FontWeight.Bold)
                        Text(
                            today.format(DateTimeFormatter.ofPattern("EEEE, dd MMM yyyy")),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    FilledTonalButton(onClick = onStartFocus, modifier = Modifier.padding(end = 12.dp)) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Focus")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Text("Exam Countdowns", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                if (upcomingExams.isEmpty()) {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "No upcoming exams pinned. Add exams in the Calendar tab to see live day counters.",
                            modifier = Modifier.padding(16.dp),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(upcomingExams) { exam ->
                            val daysLeft = ChronoUnit.DAYS.between(today, LocalDate.parse(exam.date))
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFEF5350).copy(alpha = 0.16f)),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier.width(170.dp)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(
                                        text = when (daysLeft) {
                                            0L -> "TODAY"
                                            1L -> "1 DAY LEFT"
                                            else -> "$daysLeft DAYS LEFT"
                                        },
                                        color = Color(0xFFEF5350),
                                        fontWeight = FontWeight.ExtraBold,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(exam.title, fontWeight = FontWeight.Bold, maxLines = 1)
                                    Text(exam.date, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }

            if (todayHolidays.isNotEmpty()) {
                item {
                    todayHolidays.forEach { hol ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF26A69A).copy(alpha = 0.2f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Celebration, contentDescription = null, tint = Color(0xFF26A69A))
                                Spacer(Modifier.width(10.dp))
                                Text("Holiday Today: ${hol.name}", fontWeight = FontWeight.Bold, color = Color(0xFF26A69A))
                            }
                        }
                    }
                }
            }

            item {
                Text("Today's Schedule & Dues", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(8.dp))
                if (todayItems.isEmpty()) {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "Nothing scheduled for today. Tap any day in Calendar to assign chapters or tasks.",
                            modifier = Modifier.padding(16.dp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        todayItems.forEach { item ->
                            CalendarItemCard(
                                item = item,
                                onToggleDone = { scope.launch { dao.updateCalendarItem(item.copy(isDone = !item.isDone)) } },
                                onDelete = { scope.launch { dao.deleteCalendarItem(item) } }
                            )
                        }
                    }
                }
            }

            item {
                val totalCh = chapters.size
                val doneCh = chapters.count { it.status == ChapterStatus.COMPLETED }
                val practiceCh = chapters.count { it.status == ChapterStatus.PRACTICE_LEFT }
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Syllabus Snapshot", fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Subjects: ${subjects.size}  •  Completed: $doneCh/$totalCh  •  Practice Left: $practiceCh",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (upcomingHolidays.isNotEmpty()) {
                item {
                    Text("Upcoming Festivals & Holidays (30 Days)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))
                    upcomingHolidays.forEach { hol ->
                        val days = ChronoUnit.DAYS.between(today, LocalDate.parse(hol.date))
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("${hol.name} (${hol.date})", style = MaterialTheme.typography.bodyMedium)
                            Text("in $days d", color = Color(0xFF26A69A), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarTab(
    subjects: List<Subject>,
    chapters: List<Chapter>,
    calendarItems: List<CalendarItem>,
    holidays: List<Holiday>,
    dao: StudyDao
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var currentMonth by remember { mutableStateOf(YearMonth.now()) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    var showAddDialog by remember { mutableStateOf(false) }

    val selectedDateStr = selectedDate.toString()
    val daysDiff = ChronoUnit.DAYS.between(LocalDate.now(), selectedDate)
    val dayItems = calendarItems.filter { it.date == selectedDateStr }
    val dayHolidays = holidays.filter { it.date == selectedDateStr }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(currentMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy")), fontWeight = FontWeight.Bold) },
                actions = {
                    IconButton(onClick = { currentMonth = currentMonth.minusMonths(1) }) {
                        Icon(Icons.Default.ChevronLeft, contentDescription = "Previous Month")
                    }
                    IconButton(onClick = { currentMonth = currentMonth.plusMonths(1) }) {
                        Icon(Icons.Default.ChevronRight, contentDescription = "Next Month")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Assign Event")
            }
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp)) {
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach { day ->
                    Text(
                        text = day,
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(6.dp))

            val firstDay = currentMonth.atDay(1)
            val offset = firstDay.dayOfWeek.value - 1
            val daysInMonth = currentMonth.lengthOfMonth()
            val totalCells = ((offset + daysInMonth + 6) / 7) * 7

            for (row in 0 until (totalCells / 7)) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    for (col in 0 until 7) {
                        val cellIndex = row * 7 + col
                        val dayNum = cellIndex - offset + 1
                        if (dayNum in 1..daysInMonth) {
                            val date = currentMonth.atDay(dayNum)
                            val dStr = date.toString()
                            val isSelected = date == selectedDate
                            val isToday = date == LocalDate.now()
                            val hasExam = calendarItems.any { it.date == dStr && it.type == EventType.EXAM }
                            val hasTask = calendarItems.any { it.date == dStr && it.type != EventType.EXAM }
                            val hasHoliday = holidays.any { it.date == dStr }

                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .padding(2.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        when {
                                            isSelected -> MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                                            isToday -> MaterialTheme.colorScheme.surfaceVariant
                                            else -> Color.Transparent
                                        }
                                    )
                                    .border(
                                        width = if (isSelected) 1.5.dp else 0.dp,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                                        shape = RoundedCornerShape(10.dp)
                                    )
                                    .clickable { selectedDate = date },
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Text(
                                    text = "$dayNum",
                                    fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (hasHoliday) Color(0xFF26A69A) else MaterialTheme.colorScheme.onSurface
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                    if (hasExam) Box(Modifier.size(5.dp).clip(CircleShape).background(Color(0xFFEF5350)))
                                    if (hasTask) Box(Modifier.size(5.dp).clip(CircleShape).background(Color(0xFF42A5F5)))
                                    if (hasHoliday) Box(Modifier.size(5.dp).clip(CircleShape).background(Color(0xFF26A69A)))
                                }
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                        }
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            HorizontalDivider()
            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = selectedDate.format(DateTimeFormatter.ofPattern("dd MMM yyyy")),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = when {
                        daysDiff == 0L -> "Today"
                        daysDiff == 1L -> "Tomorrow (1 day left)"
                        daysDiff > 1L -> "$daysDiff days left"
                        else -> "${-daysDiff} days ago"
                    },
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Spacer(Modifier.height(8.dp))

            LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items(dayHolidays) { hol ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF26A69A).copy(alpha = 0.2f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Festival / Holiday: ${hol.name}",
                            modifier = Modifier.padding(12.dp),
                            color = Color(0xFF26A69A),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (dayItems.isEmpty() && dayHolidays.isEmpty()) {
                    item {
                        Text(
                            "No exams, dues, or study tasks assigned to this date. Tap + to assign.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                } else {
                    items(dayItems, key = { it.id }) { item ->
                        CalendarItemCard(
                            item = item,
                            onToggleDone = { scope.launch { dao.updateCalendarItem(item.copy(isDone = !item.isDone)) } },
                            onDelete = { scope.launch { dao.deleteCalendarItem(item) } }
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog) {
        AddCalendarItemDialog(
            dateStr = selectedDateStr,
            subjects = subjects,
            chapters = chapters,
            onDismiss = { showAddDialog = false },
            onConfirm = { newItem ->
                scope.launch {
                    val id = dao.insertCalendarItem(newItem).toInt()
                    val triggerMillis = AlarmScheduler.dateTimeToMillis(newItem.date, newItem.reminderTime)
                    if (triggerMillis != null) {
                        AlarmScheduler.scheduleExact(
                            context = context,
                            requestCode = 10000 + id,
                            triggerAtMillis = triggerMillis,
                            title = "${newItem.type.label}: ${newItem.title}",
                            message = if (newItem.subjectName.isNotBlank()) "Subject: ${newItem.subjectName}" else "Scheduled for ${newItem.date}",
                            isAlarm = false
                        )
                    }
                    showAddDialog = false
                }
            }
        )
    }
}

@Composable
fun CalendarItemCard(
    item: CalendarItem,
    onToggleDone: () -> Unit,
    onDelete: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp)) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Checkbox(checked = item.isDone, onCheckedChange = { onToggleDone() })
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    fontWeight = FontWeight.SemiBold,
                    textDecoration = if (item.isDone) TextDecoration.LineThrough else TextDecoration.None
                )
                val subText = buildString {
                    append(item.type.label)
                    if (item.subjectName.isNotBlank()) append(" • ${item.subjectName}")
                    if (item.reminderTime.isNotBlank()) append(" • Reminder ${item.reminderTime}")
                }
                Text(text = subText, style = MaterialTheme.typography.bodySmall, color = Color(item.type.colorHex))
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Gray)
            }
        }
    }
}

@Composable
fun AddCalendarItemDialog(
    dateStr: String,
    subjects: List<Subject>,
    chapters: List<Chapter>,
    onDismiss: () -> Unit,
    onConfirm: (CalendarItem) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var selectedType by remember { mutableStateOf(EventType.STUDY_PLAN) }
    var selectedSubject by remember { mutableStateOf("") }
    var reminderTime by remember { mutableStateOf("08:00") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Assign to $dateStr") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    EventType.entries.forEach { type ->
                        FilterChip(
                            selected = selectedType == type,
                            onClick = { selectedType = type },
                            label = { Text(type.label.substringBefore(" "), style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title (e.g. Physics Pre-Board / Ch 3)") },
                    singleLine = true
                )
                if (chapters.isNotEmpty()) {
                    Text("Or quick-pick an existing chapter:", style = MaterialTheme.typography.labelSmall)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(chapters) { ch ->
                            val subj = subjects.find { it.id == ch.subjectId }?.name ?: ""
                            AssistChip(
                                onClick = {
                                    title = ch.title
                                    selectedSubject = subj
                                },
                                label = { Text(ch.title, maxLines = 1) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = reminderTime,
                    onValueChange = { reminderTime = it },
                    label = { Text("Reminder Time (HH:mm, 24h)") },
                    singleLine = true
                )
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (title.isNotBlank()) {
                    onConfirm(
                        CalendarItem(
                            date = dateStr,
                            title = title.trim(),
                            type = selectedType,
                            subjectName = selectedSubject,
                            reminderTime = reminderTime.trim()
                        )
                    )
                }
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}