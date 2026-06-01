package com.example.nimmaguru

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.firebase.firestore.ListenerRegistration

class ManageAvailabilityActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val guruId = intent.getStringExtra("guruId") ?: ""
        if (guruId.isEmpty()) {
            finish()
            return
        }
        setContent {
            ManageAvailabilityScreen(guruId)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ManageAvailabilityScreen(guruId: String) {
    val context = LocalContext.current
    var slots by remember { mutableStateOf(listOf<AvailabilitySlot>()) }
    var showAddDialog by remember { mutableStateOf(false) }
    var listenerRegistration by remember { mutableStateOf<ListenerRegistration?>(null) }

    LaunchedEffect(guruId) {
        listenerRegistration = FirebaseHelper.listenToAvailability(guruId) {
            slots = it.sortedBy { slot -> slot.day }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            listenerRegistration?.remove()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Manage Availability") },
                navigationIcon = {
                    IconButton(onClick = { (context as? ComponentActivity)?.finish() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Add Slot")
            }
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding).padding(16.dp)) {
            Text(
                text = "Add your available days and time slots so students can book classes with you.",
                fontSize = 14.sp,
                color = Color.Gray
            )
            
            Spacer(modifier = Modifier.height(16.dp))

            if (slots.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No slots added yet.")
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(slots, key = { it.id }) { slot ->
                        AvailabilitySlotCard(guruId, slot)
                    }
                }
            }
        }

        if (showAddDialog) {
            AddSlotDialog(
                onDismiss = { showAddDialog = false },
                onConfirm = { day, start, end ->
                    FirebaseHelper.addAvailabilitySlot(guruId, AvailabilitySlot(day = day, startTime = start, endTime = end))
                    showAddDialog = false
                }
            )
        }
    }
}

@Composable
fun AvailabilitySlotCard(guruId: String, slot: AvailabilitySlot) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(2.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(text = slot.day, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(text = "${slot.startTime} - ${slot.endTime}", color = MaterialTheme.colorScheme.secondary)
                if (slot.isBooked) {
                    Text(text = "Booked", color = Color(0xFF4CAF50), fontWeight = FontWeight.Bold)
                }
            }
            IconButton(onClick = { FirebaseHelper.deleteAvailabilitySlot(guruId, slot.id) }) {
                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color.Red)
            }
        }
    }
}

@Composable
fun AddSlotDialog(onDismiss: () -> Unit, onConfirm: (String, String, String) -> Unit) {
    var day by remember { mutableStateOf("Monday") }
    var startTime by remember { mutableStateOf("") }
    var endTime by remember { mutableStateOf("") }

    val days = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Availability Slot") },
        text = {
            Column {
                Text("Select Day", fontWeight = FontWeight.Bold)
                // Simplified selection for brevity
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                   // In a real app, use a proper dropdown. For now, simple text fields.
                }
                OutlinedTextField(value = day, onValueChange = { day = it }, label = { Text("Day (e.g. Monday)") })
                OutlinedTextField(value = startTime, onValueChange = { startTime = it }, label = { Text("Start Time (e.g. 17:00)") })
                OutlinedTextField(value = endTime, onValueChange = { endTime = it }, label = { Text("End Time (e.g. 19:00)") })
            }
        },
        confirmButton = {
            Button(onClick = { onConfirm(day, startTime, endTime) }) {
                Text("Add")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
