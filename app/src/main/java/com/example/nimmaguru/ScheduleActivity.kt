package com.example.nimmaguru

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.firestore.ListenerRegistration
import com.example.nimmaguru.ui.theme.NimmaGuruTheme

class ScheduleActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val guruId = intent.getStringExtra("guruId") ?: ""
        val guruName = intent.getStringExtra("guruName") ?: "Guru"
        val isGuruMode = intent.getBooleanExtra("isGuruMode", false)

        if (guruId.isEmpty()) {
            finish()
            return
        }

        setContent {
            NimmaGuruTheme {
                ScheduleScreen(guruId, guruName, isGuruMode) { finish() }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleScreen(guruId: String, guruName: String, isGuruMode: Boolean, onBack: () -> Unit) {
    val context = LocalContext.current
    var slots by remember { mutableStateOf(listOf<AvailabilitySlot>()) }
    var isLoading by remember { mutableStateOf(true) }
    var selectedSlotForBooking by remember { mutableStateOf<AvailabilitySlot?>(null) }
    var showAddDialog by remember { mutableStateOf(false) }

    DisposableEffect(guruId) {
        val registration = FirebaseHelper.listenToAvailability(guruId) {
            slots = it.sortedWith(compareBy({ s -> s.day }, { s -> s.startTime }))
            isLoading = false
        }
        onDispose { registration.remove() }
    }

    Scaffold(
        topBar = {
            LargeTopAppBar(
                title = {
                    Column {
                        Text(if (isGuruMode) "My Class Schedule" else "$guruName's Classes", fontWeight = FontWeight.Bold)
                        Text(
                            text = if (isGuruMode) "Manage your availability" else "Book a session with your Guru",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.largeTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        },
        floatingActionButton = {
            if (isGuruMode) {
                ExtendedFloatingActionButton(
                    onClick = { showAddDialog = true },
                    icon = { Icon(Icons.Default.Add, null) },
                    text = { Text("Add Slot") },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = Color.White
                )
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            if (isLoading) {
                CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
            } else if (slots.isEmpty()) {
                EmptyScheduleState(isGuruMode)
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(slots, key = { it.id }) { slot ->
                        ModernScheduleCard(
                            slot = slot,
                            isGuruMode = isGuruMode,
                            onBook = { selectedSlotForBooking = it },
                            onDelete = { FirebaseHelper.deleteAvailabilitySlot(guruId, it.id) }
                        )
                    }
                }
            }
        }

        // Add Slot Dialog for Guru
        if (showAddDialog) {
            AddSlotDialogModern(
                onDismiss = { showAddDialog = false },
                onConfirm = { day, start, end, subject, online ->
                    FirebaseHelper.addAvailabilitySlot(
                        guruId,
                        AvailabilitySlot(
                            guruId = guruId,
                            day = day,
                            startTime = start,
                            endTime = end,
                            subject = subject,
                            isOnline = online
                        )
                    )
                    showAddDialog = false
                    Toast.makeText(context, "Slot added successfully", Toast.LENGTH_SHORT).show()
                }
            )
        }

        // Booking Confirmation for Student
        selectedSlotForBooking?.let { slot ->
            AlertDialog(
                onDismissRequest = { selectedSlotForBooking = null },
                title = { Text("Confirm Booking") },
                text = {
                    Text("Do you want to reserve this ${slot.subject} class on ${slot.day} at ${slot.startTime}?")
                },
                confirmButton = {
                    Button(onClick = {
                        val session = Session(
                            guruId = guruId,
                            guruName = guruName,
                            studentId = "demo_student_id",
                            studentName = "Demo Student",
                            date = slot.day,
                            startTime = slot.startTime,
                            endTime = slot.endTime
                        )
                        FirebaseHelper.bookSession(session, slot.id) { success ->
                            if (success) {
                                Toast.makeText(context, "Class Booked!", Toast.LENGTH_LONG).show()
                            } else {
                                Toast.makeText(context, "Slot no longer available", Toast.LENGTH_SHORT).show()
                            }
                            selectedSlotForBooking = null
                        }
                    }) {
                        Text("Confirm Booking")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { selectedSlotForBooking = null }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

@Composable
fun ModernScheduleCard(
    slot: AvailabilitySlot,
    isGuruMode: Boolean,
    onBook: (AvailabilitySlot) -> Unit,
    onDelete: (AvailabilitySlot) -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (slot.isBooked) MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f) else Color.White
        ),
        modifier = Modifier.fillMaxWidth().animateContentSize()
    ) {
        Row(
            modifier = Modifier.padding(20.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Time Indicator
            Surface(
                shape = CircleShape,
                color = if (slot.isBooked) Color.Gray.copy(alpha = 0.2f) else MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(56.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (slot.isOnline) Icons.Default.Videocam else Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = if (slot.isBooked) Color.Gray else MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = slot.subject,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Badge(
                        containerColor = if (slot.isOnline) Color(0xFFE3F2FD) else Color(0xFFE8F5E9),
                        contentColor = if (slot.isOnline) Color(0xFF1976D2) else Color(0xFF2E7D32)
                    ) {
                        Text(if (slot.isOnline) "ONLINE" else "OFFLINE", modifier = Modifier.padding(horizontal = 4.dp))
                    }
                }

                Text(
                    text = "${slot.day} • ${slot.startTime} - ${slot.endTime}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.Gray
                )

                if (slot.isBooked) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 4.dp)
                    ) {
                        Icon(Icons.Default.CheckCircle, null, tint = Color(0xFF4CAF50), modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Booked by Student", color = Color(0xFF4CAF50), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Action Buttons
            if (isGuruMode) {
                IconButton(onClick = { onDelete(slot) }) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red.copy(alpha = 0.7f))
                }
            } else if (!slot.isBooked) {
                Button(
                    onClick = { onBook(slot) },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp)
                ) {
                    Text("Book")
                }
            }
        }
    }
}

@Composable
fun EmptyScheduleState(isGuruMode: Boolean) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            Icons.Default.DateRange,
            contentDescription = null,
            modifier = Modifier.size(80.dp),
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = if (isGuruMode) "No Availability Set" else "No Classes Available",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold
        )
        Text(
            text = if (isGuruMode) "Start by adding your teaching hours so students can find you." else "This Guru hasn't posted any slots yet. Check back later!",
            textAlign = TextAlign.Center,
            color = Color.Gray
        )
    }
}

@Composable
fun AddSlotDialogModern(onDismiss: () -> Unit, onConfirm: (String, String, String, String, Boolean) -> Unit) {
    var day by remember { mutableStateOf("Monday") }
    var startTime by remember { mutableStateOf("17:00") }
    var endTime by remember { mutableStateOf("18:00") }
    var subject by remember { mutableStateOf("") }
    var isOnline by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Class Slot", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = day, onValueChange = { day = it }, label = { Text("Day") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = startTime, onValueChange = { startTime = it }, label = { Text("Start") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = endTime, onValueChange = { endTime = it }, label = { Text("End") }, modifier = Modifier.weight(1f))
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isOnline, onCheckedChange = { isOnline = it })
                    Text("This is an online session")
                }
            }
        },
        confirmButton = {
            Button(onClick = { if (subject.isNotEmpty()) onConfirm(day, startTime, endTime, subject, isOnline) }) {
                Text("Create Slot")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
        shape = RoundedCornerShape(28.dp)
    )
}
