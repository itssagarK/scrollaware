package com.sagar.scrollaware.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sagar.scrollaware.data.AnalyticsRepository
import com.sagar.scrollaware.ui.viewmodel.UsageViewModel

@Composable
fun AnalyticsScreen(viewModel: UsageViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    var selectedRange by remember { mutableStateOf(7) } // Default to Weekly

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Text(
                text = "Analytics",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
        }

        item {
            RangeSelector(selectedRange) { range ->
                selectedRange = range
                viewModel.loadAnalytics(range)
            }
        }

        uiState.analyticsSummary?.let { summary ->
            item {
                AnalyticsSummaryCard(summary, selectedRange)
            }

            item {
                Text(
                    text = "Behavioral Scores",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            item {
                ScoreCard(
                    title = "Addiction Score",
                    score = summary.addictionScore,
                    description = "Higher score indicates higher risk of binge scrolling.",
                    color = if (summary.addictionScore > 70) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            }

            item {
                ScoreCard(
                    title = "Focus Score",
                    score = summary.focusScore,
                    description = "Your ability to resist distractions while using apps.",
                    color = if (summary.focusScore > 70) Color(0xFF4CAF50) else MaterialTheme.colorScheme.secondary
                )
            }

            item {
                Text(
                    text = "Deep Insights",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }

            item {
                InsightCard(
                    title = "Peak Usage",
                    value = if (summary.peakHour >= 0) "${summary.peakHour % 12 ?: 12} ${if (summary.peakHour >= 12) "PM" else "AM"}" else "N/A",
                    icon = Icons.Default.Schedule,
                    description = "You are most active during this time of the day."
                )
            }

            item {
                InsightCard(
                    title = "Top App",
                    value = summary.topApp,
                    icon = Icons.Default.Apps,
                    description = "This app contributes most to your reel consumption."
                )
            }

            item {
                InsightCard(
                    title = "Binge Average",
                    value = "${summary.averageBingeDuration} min",
                    icon = Icons.Default.Timer,
                    description = "Average duration of a continuous scrolling session."
                )
            }
        } ?: item {
            Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
        }

        if (uiState.reminders.isNotEmpty()) {
            item {
                Text(
                    text = "Active Reminders",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
            }
            items(uiState.reminders) { reminder ->
                ReminderItem(reminder) {
                    viewModel.deleteReminder(reminder)
                }
            }
        }
    }
}

@Composable
fun RangeSelector(selectedRange: Int, onRangeSelected: (Int) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        val ranges = listOf(1 to "Daily", 7 to "Weekly", 30 to "Monthly")
        ranges.forEach { (days, label) ->
            FilterChip(
                selected = selectedRange == days,
                onClick = { onRangeSelected(days) },
                label = { Text(label) }
            )
        }
    }
}

@Composable
fun AnalyticsSummaryCard(summary: AnalyticsRepository.AnalyticsSummary, range: Int) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "${if (range == 7) "Weekly" else if (range == 30) "Monthly" else "Daily"} Overview",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(16.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                AnalyticsStatItem("Reels", summary.totalReels.toString(), Icons.Default.SlowMotionVideo)
                AnalyticsStatItem("Sessions", summary.totalSessions.toString(), Icons.Default.History)
                AnalyticsStatItem("Score", summary.addictionScore.toString(), Icons.Default.TrendingUp)
            }
        }
    }
}

@Composable
fun ScoreCard(title: String, score: Int, description: String, color: Color) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = title, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "$score/100", 
                    style = MaterialTheme.typography.titleLarge, 
                    fontWeight = FontWeight.Bold,
                    color = color
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = score / 100f,
                modifier = Modifier.fillMaxWidth().height(8.dp),
                color = color,
                trackColor = color.copy(alpha = 0.2f)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(text = description, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun ReminderItem(reminder: com.sagar.scrollaware.data.local.entities.ReminderEntity, onDelete: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.NotificationsActive, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.width(16.dp))
                Column {
                    Text(
                        text = String.format("%02d:%02d", reminder.hour, reminder.minute),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(text = reminder.label, style = MaterialTheme.typography.labelSmall)
                }
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
            }
        }
    }
}

@Composable
fun AnalyticsStatItem(label: String, value: String, icon: ImageVector) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
        Text(text = value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Text(text = label, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
fun InsightCard(title: String, value: String, icon: ImageVector, description: String) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                icon, 
                contentDescription = null, 
                modifier = Modifier.size(32.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(text = title, style = MaterialTheme.typography.titleSmall)
                    Text(text = value, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                }
                Text(text = description, style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
