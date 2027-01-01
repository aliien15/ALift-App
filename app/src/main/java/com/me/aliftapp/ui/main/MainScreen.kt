package com.me.aliftapp.ui.main

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.FitnessCenter
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.me.aliftapp.data.repository.WorkoutRepository
import com.me.aliftapp.ui.components.CardDivider
import com.me.aliftapp.util.TimeUtils
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.*
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay

@Composable
fun MainScreen(
    mainScreenViewModel: MainScreenViewModel,
    onOpenSettings: () -> Unit,
    onOpenWorkout: () -> Unit,
) {
    val recentWorkouts by mainScreenViewModel.threeMostRecentWorkouts.collectAsStateWithLifecycle()
    val activeWorkout by mainScreenViewModel.activeWorkout.collectAsStateWithLifecycle()
    val displayedMonth by mainScreenViewModel.displayedMonth.collectAsStateWithLifecycle()
    val displayedMonthWorkoutDays by
        mainScreenViewModel.displayedMonthWorkoutDays.collectAsStateWithLifecycle()

    val userStreak by mainScreenViewModel.userStreak.collectAsStateWithLifecycle()
    val userSessions by mainScreenViewModel.userSessions.collectAsStateWithLifecycle()
    val userSets by mainScreenViewModel.userSets.collectAsStateWithLifecycle()
    val userUniqueExercises by mainScreenViewModel.userUniqueExercises.collectAsStateWithLifecycle()

    val settings by mainScreenViewModel.settingsState.collectAsStateWithLifecycle()
    val weightUnit = settings.weightUnit

    var currentTime by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(activeWorkout?.session?.sessionId) {
        activeWorkout?.let {
            do {
                currentTime = System.currentTimeMillis()
                delay(1.seconds)
            } while (true)
        }
    }

    val formattedDate = remember {
        SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).format(Date())
    }
    val sessionDateFormatter = remember { SimpleDateFormat("MMM d", Locale.getDefault()) }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Row(
            modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column {
                Text(
                    text = "| ALift",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.Bold,
                )

                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Button(
                modifier = Modifier.size(48.dp),
                shape = CircleShape,
                contentPadding = PaddingValues(0.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                onClick = onOpenSettings,
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    ),
            ) {
                Icon(imageVector = Icons.Default.Settings, contentDescription = "Settings")
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f).navigationBarsPadding(),
            contentPadding = PaddingValues(top = 8.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(key = "workout_session") {
                OutlinedCard(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    colors =
                        CardDefaults.outlinedCardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onBackground,
                        ),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        activeWorkout?.let { workout ->
                            val exerciseCount =
                                remember(workout.workoutSets) {
                                    workout.workoutSets.distinctBy { it.exerciseName }.size
                                }
                            val exerciseLabel = if (exerciseCount == 1) "exercise" else "exercises"
                            val totalSets = workout.workoutSets.size
                            val completedSets =
                                remember(workout.workoutSets) {
                                    workout.workoutSets.count { it.isCompleted }
                                }
                            val safeCurrentTime =
                                currentTime.coerceAtLeast(workout.session.startTimestamp)

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "ACTIVE WORKOUT",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )

                                Text(
                                    text =
                                        TimeUtils.formatTime(
                                            workout.session.startTimestamp,
                                            safeCurrentTime,
                                        ),
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = workout.session.name.ifBlank { "New Workout" },
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )

                                Text(
                                    text =
                                        "$exerciseCount $exerciseLabel • $completedSets/$totalSets sets completed",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }

                            Button(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                onClick = onOpenWorkout,
                            ) {
                                Text(text = "Resume Workout", fontWeight = FontWeight.SemiBold)
                            }
                        }
                            ?: run {
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "Ready to Train?",
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )

                                    Text(
                                        text = "Start an empty session and log your sets.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }

                                Button(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    onClick = {
                                        mainScreenViewModel.startNewWorkout(
                                            WorkoutRepository.DEFAULT_WORKOUT_NAME
                                        )
                                        onOpenWorkout()
                                    },
                                ) {
                                    Text(
                                        text = "Start Empty Workout",
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                }
                            }
                    }
                }
            }

            item(key = "personal_stats_header") {
                Text(
                    text = "Personal Stats",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(start = 16.dp, top = 8.dp, end = 16.dp),
                )
            }

            item(key = "personal_stats_card") {
                OutlinedCard(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    colors =
                        CardDefaults.outlinedCardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "Stats",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(end = 8.dp),
                        )

                        Text(text = "Current Streak: $userStreak")

                        Text(text = "Total Workouts: $userSessions")

                        Text(text = "Total Sets: $userSets")

                        Text(text = "Total Unique Exercises: $userUniqueExercises")

                        Text(
                            text = "Workout Calendar",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 8.dp),
                        )

                        OutlinedCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            colors =
                                CardDefaults.outlinedCardColors(
                                    containerColor = MaterialTheme.colorScheme.background,
                                    contentColor = MaterialTheme.colorScheme.onBackground,
                                ),
                        ) {
                            WorkoutCalendar(
                                displayedMonth = displayedMonth,
                                workoutDays = displayedMonthWorkoutDays,
                                weekStartOnMonday = settings.weekStartOnMonday,
                                onPreviousMonth = mainScreenViewModel::previousMonth,
                                onNextMonth = mainScreenViewModel::nextMonth,
                            )
                        }
                    }
                }
            }

            item(key = "recent_workouts_header") {
                Text(
                    text = "Recent Workouts",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(start = 16.dp, top = 8.dp, end = 16.dp),
                )
            }

            if (recentWorkouts.isEmpty()) {
                item(key = "empty_recent_workouts") {
                    OutlinedCard(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        colors =
                            CardDefaults.outlinedCardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                    ) {
                        Text(
                            text = "No completed workouts yet.",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            } else {
                item(key = "recent_workouts_pager") {
                    val pagerState = rememberPagerState { recentWorkouts.size }

                    HorizontalPager(
                        state = pagerState,
                        contentPadding =
                            PaddingValues(
                                start = 16.dp,
                                end = if (recentWorkouts.size == 1) 16.dp else 48.dp,
                            ),
                        pageSpacing = 12.dp,
                        key = { recentWorkouts[it].session.sessionId },
                    ) { page ->
                        val sessionWithSets = recentWorkouts[page]
                        val totalVolume =
                            remember(sessionWithSets.workoutSets, weightUnit) {
                                weightUnit.formatFromKg(
                                    sessionWithSets.workoutSets.sumOf { it.weight * it.reps }
                                )
                            }
                        val exerciseSummaries =
                            remember(sessionWithSets.workoutSets) {
                                sessionWithSets.workoutSets
                                    .groupBy { it.exerciseName }
                                    .map { (name, sets) -> name to sets.size }
                            }
                        val exerciseCount = exerciseSummaries.size
                        val setCount = sessionWithSets.workoutSets.size
                        val exerciseLabel = if (exerciseCount == 1) "Exercise" else "Exercises"
                        val setLabel = if (setCount == 1) "Set" else "Sets"
                        val workoutDate =
                            remember(sessionWithSets.session.startTimestamp) {
                                sessionDateFormatter.format(
                                    Date(sessionWithSets.session.startTimestamp)
                                )
                            }

                        OutlinedCard(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            colors =
                                CardDefaults.outlinedCardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = MaterialTheme.colorScheme.onBackground,
                                ),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier =
                                            Modifier.size(40.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.background)
                                                .border(
                                                    BorderStroke(
                                                        1.dp,
                                                        MaterialTheme.colorScheme.outline,
                                                    ),
                                                    CircleShape,
                                                ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.FitnessCenter,
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }

                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text =
                                                sessionWithSets.session.name.ifBlank { "Workout" },
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )

                                        Text(
                                            text = workoutDate,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }

                                CardDivider()

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Text(
                                            text = "$totalVolume ${weightUnit.name}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )

                                        Text(
                                            text = "Volume",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Text(
                                            text = exerciseCount.toString(),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )

                                        Text(
                                            text = exerciseLabel,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Text(
                                            text = setCount.toString(),
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )

                                        Text(
                                            text = setLabel,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }

                                CardDivider()

                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                    modifier = Modifier.padding(top = 4.dp),
                                ) {
                                    for (idx in 0..2) {
                                        val summary = exerciseSummaries.getOrNull(idx)
                                        val exerciseName = summary?.first ?: "---"
                                        val setsLabel =
                                            when (val count = summary?.second ?: 0) {
                                                0 -> "---"
                                                1 -> "1 Set"
                                                else -> "$count Sets"
                                            }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                text = exerciseName,
                                                style = MaterialTheme.typography.bodySmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f),
                                            )

                                            Text(
                                                text = setsLabel,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        val remainingExercises =
                                            (exerciseCount - 3).coerceAtLeast(0)
                                        if (remainingExercises > 0) {
                                            val moreLabel =
                                                if (remainingExercises == 1) "exercise"
                                                else "exercises"
                                            Text(
                                                text = "+$remainingExercises more $moreLabel",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }

                                        Spacer(modifier = Modifier.weight(1f))

                                        Surface(
                                            onClick = { /* TODO */ },
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.background,
                                            border =
                                                BorderStroke(
                                                    1.dp,
                                                    MaterialTheme.colorScheme.outline,
                                                ),
                                        ) {
                                            Text(
                                                text = "View",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier =
                                                    Modifier.padding(
                                                        horizontal = 16.dp,
                                                        vertical = 6.dp,
                                                    ),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WorkoutCalendar(
    displayedMonth: YearMonth,
    workoutDays: Set<Int>,
    weekStartOnMonday: Boolean,
    onPreviousMonth: () -> Unit,
    onNextMonth: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val today = remember { LocalDate.now() }
    val isCurrentMonth = remember(displayedMonth, today) { displayedMonth == YearMonth.from(today) }
    val tileShape = remember { RoundedCornerShape(8.dp) }
    val navButtonColors =
        ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
        )

    val weeks: List<List<Int?>> =
        remember(displayedMonth, weekStartOnMonday) {
            val firstDayValue = displayedMonth.atDay(1).dayOfWeek.value
            val leadingBlanks = if (weekStartOnMonday) firstDayValue - 1 else firstDayValue % 7

            val cells: List<Int?> =
                List(leadingBlanks) { null } + (1..displayedMonth.lengthOfMonth()).toList()

            val remainder = cells.size % 7
            val trailingBlanks = if (remainder == 0) 0 else 7 - remainder

            (cells + List(trailingBlanks) { null }).chunked(7)
        }

    val monthTitle =
        remember(displayedMonth) {
            displayedMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()))
        }

    val daysOfWeek =
        remember(weekStartOnMonday) {
            if (weekStartOnMonday) {
                listOf("M", "T", "W", "T", "F", "S", "S")
            } else {
                listOf("S", "M", "T", "W", "T", "F", "S")
            }
        }

    Column(
        modifier = modifier.fillMaxWidth().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(
                onClick = onPreviousMonth,
                modifier = Modifier.size(32.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(width = 1.dp, color = MaterialTheme.colorScheme.outline),
                colors = navButtonColors,
                contentPadding = PaddingValues(0.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Go to the previous month",
                    modifier = Modifier.size(16.dp),
                )
            }

            Text(
                text = monthTitle,
                style = MaterialTheme.typography.titleSmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(136.dp),
            )

            Button(
                onClick = onNextMonth,
                enabled = !isCurrentMonth,
                modifier = Modifier.size(32.dp),
                shape = RoundedCornerShape(12.dp),
                border =
                    BorderStroke(
                        width = 1.dp,
                        color =
                            MaterialTheme.colorScheme.outline.copy(
                                alpha = if (!isCurrentMonth) 1f else 0.4f
                            ),
                    ),
                colors = navButtonColors,
                contentPadding = PaddingValues(0.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Go to the next month",
                    modifier = Modifier.size(16.dp),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            for (day in daysOfWeek) {
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                    Text(text = day, style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        for (week in weeks) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                for (day in week) {
                    if (day != null) {
                        val hasWorkout = day in workoutDays
                        val isToday = isCurrentMonth && day == today.dayOfMonth
                        val backgroundColor =
                            if (hasWorkout) {
                                MaterialTheme.colorScheme.tertiary
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant
                            }
                        val contentColor =
                            if (hasWorkout) {
                                MaterialTheme.colorScheme.onTertiary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            }

                        Box(
                            modifier =
                                Modifier.weight(1f)
                                    .aspectRatio(1f)
                                    .clip(tileShape)
                                    .background(backgroundColor)
                                    .then(
                                        if (isToday) {
                                            Modifier.border(
                                                width = 1.5.dp,
                                                color = MaterialTheme.colorScheme.onBackground,
                                                shape = tileShape,
                                            )
                                        } else {
                                            Modifier
                                        }
                                    ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = day.toString(),
                                color = contentColor,
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    } else {
                        Box(modifier = Modifier.weight(1f).aspectRatio(1f))
                    }
                }
            }
        }
    }
}
