package com.example.nimmaguru

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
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
import androidx.core.net.toUri
import com.example.nimmaguru.ui.theme.NimmaGuruTheme

class StudentActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val name = intent.getStringExtra("name") ?: "Student"

        setContent {
            NimmaGuruTheme {
                StudentDashboardScreen(name)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudentDashboardScreen(studentName: String) {
    val context = LocalContext.current
    var selectedCategory by remember { mutableStateOf<Category?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var studentSessions by remember { mutableStateOf(listOf<Session>()) }

    LaunchedEffect(Unit) {
        FirebaseHelper.getTutors { tutors ->
            DataStore.mergeTutors(tutors)
        }
    }

    DisposableEffect(Unit) {
        // Mock student ID for demo
        val registration = FirebaseHelper.listenToSessions("demo_student_id", false) {
            studentSessions = it
        }
        onDispose {
            registration.remove()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.view_gurus)) },
                actions = {
                    IconButton(onClick = {
                        val intent = Intent(context, LoginActivity::class.java)
                        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        context.startActivity(intent)
                    }) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = stringResource(R.string.logout))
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
                text = "Hello, $studentName",
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )

            Text("Find specialized Gurus", color = Color.Gray)

            if (studentSessions.isNotEmpty()) {
                Text(text = "Your Booked Classes", fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 16.dp))
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(vertical = 8.dp)
                ) {
                    items(studentSessions, key = { it.id }) { session ->
                        Card(
                            colors = CardDefaults.cardColors(containerColor = Color(0xFFE3F2FD)),
                            modifier = Modifier.width(200.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(session.guruName, fontWeight = FontWeight.Bold)
                                Text("${session.date} | ${session.startTime}", fontSize = 12.sp)
                                Text(session.status.uppercase(), fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 🔍 SEARCH
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = { Text("Search tutor...") },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                shape = RoundedCornerShape(12.dp)
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 🔥 FILTER
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text(stringResource(R.string.filter_all)) }
                    )
                }

                items(Category.entries) { category ->
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = { selectedCategory = category },
                        label = { Text(getCategoryDisplayName(category)) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 🔥 FILTER LOGIC
            val filteredTutors = remember(searchQuery, selectedCategory, DataStore.tutorList.size) {
                DataStore.tutorList.filter { tutor ->
                    val matchSearch = tutor.name.contains(searchQuery, true) ||
                            tutor.subject.contains(searchQuery, true) ||
                            tutor.village.contains(searchQuery, true)
                    
                    val matchCategory = selectedCategory == null || tutor.category == selectedCategory

                    matchSearch && matchCategory
                }
            }

            if (filteredTutors.isEmpty()) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No Tutors Found", color = Color.Gray)
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(filteredTutors, key = { it.id }) { tutor ->
                        TutorCardModel(tutor)
                    }
                }
            }
        }
    }
}

@Composable
fun TutorCardModel(tutor: TutorModel) {
    val context = LocalContext.current

    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(6.dp),
        shape = RoundedCornerShape(16.dp),
        onClick = {
            val intent = Intent(context, TutorDetailActivity::class.java)
            intent.putExtra("tutorId", tutor.id)
            context.startActivity(intent)
        }
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {

            Column(modifier = Modifier.weight(1f)) {
                Text(tutor.name, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                Text(tutor.subject, color = MaterialTheme.colorScheme.secondary)
                Text("${tutor.experience} years experience • ${tutor.village}", fontSize = 14.sp)

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Star, null, tint = Color(0xFFFFB300), modifier = Modifier.size(16.dp))
                    Text(" ${tutor.rating}", fontSize = 14.sp)
                }
            }

            IconButton(onClick = {
                val intent = Intent(Intent.ACTION_DIAL)
                intent.data = "tel:${tutor.phone}".toUri()
                context.startActivity(intent)
            }) {
                Icon(Icons.Default.Call, null, tint = Color(0xFF4CAF50))
            }
        }
    }
}
