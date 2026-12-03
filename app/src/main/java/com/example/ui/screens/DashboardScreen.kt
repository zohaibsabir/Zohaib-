package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CefrLevel
import com.example.model.UserProfile
import com.example.ui.components.CefrBadge
import com.example.ui.components.FreeUserSponsorBanner
import com.example.ui.components.ScoreRingIndicator
import com.example.ui.components.WeeklyMinutesChart

@Composable
fun DashboardScreen(
    profile: UserProfile,
    isProActive: Boolean,
    freeDailyMinutesLimit: Long,
    onStartSpeaking: () -> Unit,
    onDailyLesson: () -> Unit,
    onPracticeConversation: () -> Unit,
    onInterviewPractice: () -> Unit,
    onVocabulary: () -> Unit,
    onMyProgress: () -> Unit,
    onOpenPro: () -> Unit,
    modifier: Modifier = Modifier
) {
    val level = CefrLevel.fromCode(profile.englishLevel)
    val goalProgress = (profile.minutesPracticedToday.toFloat() / profile.dailyGoalMinutes.coerceAtLeast(1L)).coerceIn(0f, 1f)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                // Hero Studio Card with Streak + Speaking CTA
                Card(
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box {
                        Image(
                            painter = painterResource(id = R.drawable.img_speaking_hero),
                            contentDescription = "SpeakMate AI Studio Hero",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .matchParentSize()
                        )
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color(0xB8083834),
                                            Color(0xE6062E2A)
                                        )
                                    )
                                )
                        )
                        Column(modifier = Modifier.padding(20.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Image(
                                        painter = painterResource(id = R.drawable.img_tutor_avatar),
                                        contentDescription = "SpeakMate AI Tutor Avatar",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(CircleShape)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column {
                                        Text(
                                            text = "Salam, ${profile.name}!",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${profile.mainGoal} • ${level.label}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFFD4F1EB)
                                        )
                                    }
                                }
                                Surface(
                                    color = if (isProActive) Color(0xFFD98416) else Color(0x33FFFFFF),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .clickable(onClick = onOpenPro)
                                        .testTag("dashboard_pro_chip")
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.WorkspacePremium,
                                            contentDescription = "Pro Plan",
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = if (isProActive) "PRO" else "Free",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(16.dp))

                            if (profile.planSummary.isNotBlank()) {
                                Text(
                                    text = profile.planSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFEAF7F4)
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                            }

                            Button(
                                onClick = onStartSpeaking,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.tertiary,
                                    contentColor = MaterialTheme.colorScheme.onTertiary
                                ),
                                shape = RoundedCornerShape(16.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(54.dp)
                                    .testTag("dashboard_start_speaking_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Mic,
                                    contentDescription = null,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.start_speaking),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            item {
                // Streak + Today's Goal Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                    shape = CircleShape,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.LocalFireDepartment,
                                            contentDescription = "Streak",
                                            tint = MaterialTheme.colorScheme.tertiary
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    val streakLabel = if (profile.currentStreak > 0) {
                                        "${profile.currentStreak}-day streak! Keep going."
                                    } else {
                                        "Start your Day 1 streak today!"
                                    }
                                    Text(
                                        text = streakLabel,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Today's Goal: ${profile.minutesPracticedToday}/${profile.dailyGoalMinutes} min" +
                                            if (!isProActive) " • Free daily limit: ${freeDailyMinutesLimit}m" else "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            CefrBadge(level = level)
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        LinearProgressIndicator(
                            progress = { goalProgress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                        )
                    }
                }
            }

            item {
                // Core Stats Row: Speaking Score, Words Learned, Minutes Practiced
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                        ) {
                            ScoreRingIndicator(
                                score = profile.latestSpeakingScore.toInt(),
                                label = "Score",
                                ringSize = 68.dp
                            )
                        }
                    }

                    StatSummaryTile(
                        title = "Words Learned",
                        value = "${profile.wordsLearnedCount}",
                        subtitle = "Saved & practiced",
                        modifier = Modifier.weight(1f)
                    )
                    StatSummaryTile(
                        title = "Minutes",
                        value = "${profile.totalMinutesPracticed}",
                        subtitle = "${profile.totalPracticeDays} active days",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            item {
                // Weekly Progress Card
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "Weekly Progress",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${profile.weeklyMinutes.sum()} min this week",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        WeeklyMinutesChart(
                            weeklyMinutes = profile.weeklyMinutes,
                            dailyGoal = profile.dailyGoalMinutes
                        )
                    }
                }
            }

            item {
                Text(
                    text = "Practice Modes",
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            // 6 Main Dashboard Actions (including Start Speaking above + grid below)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        DashboardActionTile(
                            title = stringResource(R.string.start_speaking),
                            subtitle = "Live AI voice coach",
                            icon = Icons.Filled.GraphicEq,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            onClick = onStartSpeaking,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("action_start_speaking")
                        )
                        DashboardActionTile(
                            title = stringResource(R.string.daily_lesson),
                            subtitle = "5–15 min guided plan",
                            icon = Icons.Filled.AutoStories,
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            onClick = onDailyLesson,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("action_daily_lesson")
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        DashboardActionTile(
                            title = stringResource(R.string.practice_conversation),
                            subtitle = "Daily, Work, Travel",
                            icon = Icons.Filled.Forum,
                            containerColor = MaterialTheme.colorScheme.surface,
                            onClick = onPracticeConversation,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("action_practice_conversation")
                        )
                        DashboardActionTile(
                            title = stringResource(R.string.interview_practice),
                            subtitle = "AI job interviewer",
                            icon = Icons.Filled.Work,
                            containerColor = MaterialTheme.colorScheme.surface,
                            onClick = onInterviewPractice,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("action_interview_practice")
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        DashboardActionTile(
                            title = stringResource(R.string.vocabulary),
                            subtitle = "Urdu meanings & quiz",
                            icon = Icons.AutoMirrored.Filled.MenuBook,
                            containerColor = MaterialTheme.colorScheme.surface,
                            onClick = onVocabulary,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("action_vocabulary")
                        )
                        DashboardActionTile(
                            title = stringResource(R.string.my_progress),
                            subtitle = "Scores, CEFR & IELTS",
                            icon = Icons.AutoMirrored.Filled.TrendingUp,
                            containerColor = MaterialTheme.colorScheme.surface,
                            onClick = onMyProgress,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("action_my_progress")
                        )
                    }
                }
            }

            if (!isProActive) {
                item {
                    FreeUserSponsorBanner(onUpgradeClick = onOpenPro)
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun StatSummaryTile(
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(18.dp),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DashboardActionTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    containerColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .height(104.dp)
            .clickable(onClick = onClick)
    ) {
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp)
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}
