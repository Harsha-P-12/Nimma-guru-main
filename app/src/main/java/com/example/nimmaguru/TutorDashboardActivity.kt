package com.example.nimmaguru

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.appcompat.app.AppCompatActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.DateRange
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
import com.example.nimmaguru.ui.theme.NimmaGuruTheme

class TutorDashboardActivity : AppCompatActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val tutorName = intent.getStringExtra("tutorName") ?: "Guru"
        setContent {
            NimmaGuruTheme {
                TutorDashboardScreen(tutorName)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TutorDashboardScreen(tutorName: String) {
    val context = LocalContext.current
    var sessions by remember { mutableStateOf(listOf<Session>()) }

    LaunchedEffect(Unit) {
        FirebaseHelper.getStudents { students ->
            DataStore.mergeStudents(students)
        }
    }

    val currentTutor by remember(tutorName) {
        derivedStateOf { DataStore.tutorList.find { it.name == tutorName } }
    }

    DisposableEffect(currentTutor?.id) {
        var registration: com.google.firebase.firestore.ListenerRegistration? = null
        
        currentTutor?.let { tutor ->
            registration = FirebaseHelper.listenToSessions(tutor.id, true) {
                sessions = it.sortedByDescending { s -> s.createdAt }
            }
        }
        
        onDispose {
            registration?.remove()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.view_leads)) },
                actions = {
                    IconButton(onClick = {
                        val currentTutor = DataStore.tutorList.find { it.name == tutorName }
                        currentTutor?.let {
                            val intent = Intent(context, ScheduleActivity::class.java)
                            intent.putExtra("guruId", it.id)
                            intent.putExtra("isGuruMode", true)
                            context.startActivity(intent)
                        }
                    }) {
                        Icon(Icons.Default.DateRange, contentDescription = "Manage Availability")
                    }
                    IconButton(onClick = {
                        val intent = Intent(context, LoginActivity::class.java)
                        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        context.startActivity(intent)
                    }) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Logout")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            )
        }
    ) { innerPadding ->
        Column(modifier = Modifier.padding(innerPadding).padding(16.dp)) {
            Text(
                text = "Welcome, $tutorName",
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            
            if (sessions.isNotEmpty()) {
                Text(text = "Upcoming Booked Sessions", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 16.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    items(sessions, key = { it.id }) { session ->
                        Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(session.studentName, fontWeight = FontWeight.Bold)
                                Text("${session.date} | ${session.startTime}", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            Text(text = "Students looking for Gurus near you", fontSize = 16.sp, color = Color.Gray, modifier = Modifier.padding(top = 16.dp))

            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(DataStore.studentList, key = { it.id }) { student ->
                    StudentRequirementCard(student) {
                        val intent = Intent(Intent.ACTION_DIAL).apply {
                            data = Uri.parse("tel:${student.contactNumber}")
                        }
                        context.startActivity(intent)
                    }
                }
            }
        }
    }
}

@Composable
fun StudentRequirementCard(student: StudentModel, onContactClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(4.dp),
        shape = MaterialTheme.shapes.medium
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = student.name,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = student.grade,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Needs help with:",
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.secondary
            )
            Text(
                text = student.subjectsNeeded.joinToString(", "),
                fontSize = 15.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Location: ${student.village}",
                fontSize = 13.sp,
                color = Color.Gray
            )

            if (student.additionalNote.isNotEmpty()) {
                Text(
                    text = "\"${student.additionalNote}\"",
                    fontSize = 13.sp,
                    fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = onContactClick,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF4CAF50))
            ) {
                Icon(Icons.Default.Call, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Contact Student")
            }
        }
    }
}
