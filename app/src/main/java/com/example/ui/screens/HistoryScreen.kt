package com.example.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.ExerciseLog
import com.example.data.WorkoutSession
import com.example.viewmodel.GymViewModel
import java.text.SimpleDateFormat
import java.util.*

@Composable
fun HistoryScreen(
    viewModel: GymViewModel,
    modifier: Modifier = Modifier
) {
    val sessionsList by viewModel.sessions.collectAsStateWithLifecycle(initialValue = emptyList())
    val allLogsList by viewModel.allLogs.collectAsStateWithLifecycle(initialValue = emptyList())

    var selectedSessionToShare by remember { mutableStateOf<WorkoutSession?>(null) }
    var selectedSessionExercises by remember { mutableStateOf<List<ExerciseLog>>(emptyList()) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        if (sessionsList.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(32.dp)
                ) {
                    Text("🏋️", fontSize = 64.sp)
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "Your lifting history is clear!",
                        color = Color(0xFF1D1B20),
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Once you complete a scheduled workout session, your statistics, sets, and progress lines will display here.",
                        color = Color(0xFF49454F),
                        fontSize = 12.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    Text(
                        text = "Training History Log",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color(0xFF1D1B20),
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                items(sessionsList) { session ->
                    val sessionLogs = allLogsList.filter { it.sessionId == session.id }
                    HistorySessionCard(
                        session = session,
                        logs = sessionLogs,
                        onShare = {
                            selectedSessionToShare = session
                            selectedSessionExercises = sessionLogs
                        },
                        onDelete = { viewModel.deleteSession(session.id) }
                    )
                }
            }
        }

        // Share Badge Dialog Overlay
        if (selectedSessionToShare != null) {
            ShareBadgeDialog(
                session = selectedSessionToShare!!,
                logs = selectedSessionExercises,
                onDismiss = { selectedSessionToShare = null }
            )
        }
    }
}

@Composable
fun HistorySessionCard(
    session: WorkoutSession,
    logs: List<ExerciseLog>,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val sdf = remember { SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()) }
    val timeLabel = remember(session.timestamp) { sdf.format(Date(session.timestamp)) }

    // Group logs by exercise name
    val groupedLogs = logs.groupBy { it.exerciseName }
    val totalVolume = logs.sumOf { it.reps.toDouble() * it.weightKg }.toInt()

    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(24.dp),
        border = BorderStroke(1.dp, Color(0xFFCAC4D0)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("history_card_${session.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Title + Meta Rating Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = session.name,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color(0xFF1D1B20),
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = timeLabel,
                        fontSize = 11.sp,
                        color = Color(0xFF49454F)
                    )
                }

                Row {
                    repeat(session.rating) {
                        Text("⭐", fontSize = 11.sp)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Spec chips: duration, sets, total volume
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .background(Color(0xFFFEF7FF), RoundedCornerShape(10.dp))
                        .border(BorderStroke(1.dp, Color(0xFFCAC4D0)), RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Timer, contentDescription = null, tint = Color(0xFF6750A4), modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("${session.durationMinutes} Mins", color = Color(0xFF21005D), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Box(
                    modifier = Modifier
                        .background(Color(0xFFFEF7FF), RoundedCornerShape(10.dp))
                        .border(BorderStroke(1.dp, Color(0xFFCAC4D0)), RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.FitnessCenter, contentDescription = null, tint = Color(0xFF7D5260), modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("${groupedLogs.size} Exercises", color = Color(0xFF21005D), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }

                Box(
                    modifier = Modifier
                        .background(Color(0xFFFEF7FF), RoundedCornerShape(10.dp))
                        .border(BorderStroke(1.dp, Color(0xFFCAC4D0)), RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Whatshot, contentDescription = null, tint = Color(0xFFB3261E), modifier = Modifier.size(12.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("$totalVolume kg Lifted", color = Color(0xFF21005D), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Exercise Detail previews
            if (groupedLogs.isNotEmpty()) {
                Divider(color = Color(0xFFCAC4D0), modifier = Modifier.padding(vertical = 12.dp))
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    groupedLogs.forEach { (exName, setList) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = exName,
                                color = Color(0xFF1D1B20),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${setList.size} sets (${setList.maxOfOrNull { it.weightKg }}kg peak)",
                                color = Color(0xFF49454F),
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }

            Divider(color = Color(0xFFCAC4D0), modifier = Modifier.padding(vertical = 12.dp))

            // Action row: Share and Delete
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = onDelete,
                    contentPadding = PaddingValues(0.dp),
                    modifier = Modifier.height(32.dp).testTag("delete_session_btn")
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, tint = Color(0xFFB3261E), modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Delete Log", color = Color(0xFFB3261E), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = onShare,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6750A4), contentColor = Color.White),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                    modifier = Modifier.height(34.dp).testTag("share_summary_btn")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, tint = Color.White, modifier = Modifier.size(13.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Share Progress Card", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }
            }
        }
    }
}

// Share progress card Dialog including standard Android SEND intent
@Composable
fun ShareBadgeDialog(
    session: WorkoutSession,
    logs: List<ExerciseLog>,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val totalVolume = logs.sumOf { it.reps.toDouble() * it.weightKg }.toInt()

    // Render a high-fidelity visual card badge in the dialog
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "🏆 Active Progression Card",
                color = Color(0xFF1D1B20),
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        },
        containerColor = Color.White,
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(modifier = Modifier.height(8.dp))

                // Stylized Visual Badge Layout (Dual tones light lavender brush)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(24.dp))
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(Color(0xFFFEF7FF), Color(0xFFEADDFF))
                            )
                        )
                        .border(1.dp, Color(0xFF6750A4).copy(alpha = 0.5f), RoundedCornerShape(24.dp))
                        .padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        // Golden Dumbbell Medal
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .background(Color(0xFFFFF1CC), CircleShape)
                                .border(1.dp, Color(0xFFFFD54F), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = null,
                                tint = Color(0xFFE4A100),
                                modifier = Modifier.size(36.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "TRAINING COMPLETE!",
                            fontSize = 11.sp,
                            color = Color(0xFF6750A4),
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = session.name,
                            fontSize = 18.sp,
                            color = Color(0xFF1D1B20),
                            fontWeight = FontWeight.Black,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            BadgeStatBlock("DURATION", "${session.durationMinutes}m", Icons.Default.Timer, Color(0xFF6750A4))
                            BadgeStatBlock("LIFT VOLUME", "${totalVolume}kg", Icons.Default.Whatshot, Color(0xFFB3261E))
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            repeat(session.rating) {
                                Text("⭐", fontSize = 15.sp)
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Tracked on Gym Tracker App",
                            fontSize = 9.sp,
                            color = Color(0xFF49454F)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "Select a recipient below to share your workout summary details directly.",
                    color = Color(0xFF49454F),
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    triggerAndroidShare(context, session, totalVolume)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6750A4), contentColor = Color.White)
            ) {
                Icon(Icons.Default.Share, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Share with Friends 💬", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = Color(0xFF49454F))
            }
        }
    )
}

@Composable
fun BadgeStatBlock(
    label: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.height(4.dp))
        Text(value, fontSize = 15.sp, color = Color(0xFF1D1B20), fontWeight = FontWeight.ExtraBold)
        Text(label, fontSize = 9.sp, color = Color(0xFF49454F), fontWeight = FontWeight.Bold)
    }
}

// Creates standard platform Intent.ACTION_SEND
private fun triggerAndroidShare(context: Context, session: WorkoutSession, volume: Int) {
    val ratingStars = "⭐".repeat(session.rating)
    val shareBody = """
        🔥 I just crushed my '${session.name}' training routine! 

        ⚡ Duration: ${session.durationMinutes} Minutes
        💪 Total Volume Lifted: $volume kg 
        📈 Workout Quality: $ratingStars

        Join me and track your metrics using Gym Tracker App! Let's get elite. 🏋️📈💪
    """.trimIndent()

    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, "Crushed My Workout Progress!")
        putExtra(Intent.EXTRA_TEXT, shareBody)
    }
    context.startActivity(Intent.createChooser(intent, "Share Finished Workout"))
}
