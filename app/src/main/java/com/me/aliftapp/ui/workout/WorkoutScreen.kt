package com.me.aliftapp.ui.workout

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.me.aliftapp.data.local.EquipmentType
import com.me.aliftapp.data.local.MuscleGroup
import com.me.aliftapp.data.local.preferences.AppSettings
import com.me.aliftapp.data.repository.WorkoutRepository
import com.me.aliftapp.ui.components.ConfirmationDialog
import com.me.aliftapp.ui.components.OverflowMenu
import com.me.aliftapp.ui.components.OverflowMenuItem
import com.me.aliftapp.util.TimeUtils
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorkoutScreen(
    workoutViewModel: ActiveWorkoutViewModel,
    exerciseSearchViewModel: ExerciseSearchViewModel,
    onOpenSettings: () -> Unit,
    onOpenMain: () -> Unit,
) {
    val workout by workoutViewModel.workoutState.collectAsStateWithLifecycle()
    val settings by workoutViewModel.settingsState.collectAsStateWithLifecycle()

    // Rest timer state
    val isRestTimerActive by workoutViewModel.isRestTimerActive.collectAsStateWithLifecycle()
    val restTimeRemaining by workoutViewModel.restTimeRemaining.collectAsStateWithLifecycle()

    var activeConfirmation by remember { mutableStateOf<WorkoutConfirmation?>(null) }

    var pickerMode by remember { mutableStateOf<ExercisePickerMode?>(null) }

    var currentTime by remember { mutableLongStateOf(System.currentTimeMillis()) }

    val groupedExercises =
        remember(workout?.workoutSets) {
            workout?.workoutSets?.groupBy { it.exerciseName }?.entries?.toList().orEmpty()
        }

    LaunchedEffect(Unit) {
        do {
            delay(1.seconds)
            currentTime = System.currentTimeMillis()
        } while (true)
    }

    val view = LocalView.current
    val keepScreenAwake = settings?.keepScreenAwake ?: AppSettings.DEFAULT_KEEP_SCREEN_AWAKE
    DisposableEffect(view, keepScreenAwake) {
        view.keepScreenOn = keepScreenAwake

        onDispose { view.keepScreenOn = false }
    }

    Column(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // Top Header
        Box(
            modifier =
                Modifier.fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .statusBarsPadding()
                    .padding(16.dp),
            contentAlignment = Alignment.Center,
        ) {
            val focusManager = LocalFocusManager.current
            var workoutName by
                remember(workout?.session?.sessionId) {
                    val savedName = workout?.session?.name
                    mutableStateOf(
                        if (
                            savedName.isNullOrBlank() ||
                                savedName == WorkoutRepository.DEFAULT_WORKOUT_NAME
                        ) {
                            ""
                        } else {
                            savedName
                        }
                    )
                }

            BasicTextField(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 56.dp),
                value = workoutName,
                onValueChange = { newValue ->
                    if (newValue.contains('\n') || newValue.length > 40) {
                        return@BasicTextField
                    }

                    workoutName = newValue

                    val savedName =
                        newValue.trim().ifBlank { WorkoutRepository.DEFAULT_WORKOUT_NAME }
                    workout?.session?.let { activeSession ->
                        if (savedName != activeSession.name) {
                            workoutViewModel.updateSession(activeSession.copy(name = savedName))
                        }
                    }
                },
                singleLine = true,
                textStyle =
                    MaterialTheme.typography.headlineMedium.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                keyboardOptions =
                    KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Done,
                    ),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                decorationBox = { innerTextField ->
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        if (workoutName.isEmpty()) {
                            Text(
                                text = WorkoutRepository.DEFAULT_WORKOUT_NAME,
                                style = MaterialTheme.typography.headlineMedium,
                                color =
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        innerTextField()
                    }
                },
            )

            Button(
                modifier = Modifier.align(Alignment.CenterEnd).size(48.dp),
                shape = CircleShape,
                contentPadding = PaddingValues(0.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                onClick = onOpenSettings,
            ) {
                Icon(imageVector = Icons.Default.Settings, contentDescription = "Settings")
            }
        }

        HorizontalDivider(thickness = 2.dp, color = MaterialTheme.colorScheme.outlineVariant)

        // Middle scrollable content
        LazyColumn(
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Exercise Boxes
            items(items = groupedExercises, key = { (exerciseName, _) -> exerciseName }) {
                (exerciseName, workoutSets) ->
                Card(
                    modifier = Modifier.fillMaxWidth().animateItem(),
                    colors =
                        CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant
                        ),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = exerciseName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(start = 4.dp).weight(1f),
                            )

                            OverflowMenu(
                                items =
                                    listOf(
                                        OverflowMenuItem(
                                            "Swap Exercise",
                                            onClick = {
                                                pickerMode = ExercisePickerMode.Swap(exerciseName)
                                            },
                                            icon = Icons.Default.Edit,
                                        ),
                                        OverflowMenuItem(
                                            "Delete Exercise",
                                            onClick = {
                                                workout?.session?.let { activeSession ->
                                                    workoutViewModel.removeExerciseFromSession(
                                                        activeSession.sessionId,
                                                        exerciseName,
                                                    )
                                                }
                                            },
                                            icon = Icons.Default.Delete,
                                            isDestructive = true,
                                        ),
                                    )
                            )
                        }

                        workoutSets.forEachIndexed { index, workoutSet ->
                            key(workoutSet.setId) {
                                val backgroundColor =
                                    if (workoutSet.isCompleted) MaterialTheme.colorScheme.tertiary
                                    else MaterialTheme.colorScheme.background

                                SwipeToDismissBox(
                                    state = rememberSwipeToDismissBoxState(),
                                    enableDismissFromStartToEnd = false,
                                    onDismiss = { dismissValue ->
                                        if (dismissValue == SwipeToDismissBoxValue.EndToStart) {
                                            workoutViewModel.deleteSetById(workoutSet.setId)
                                        }
                                    },
                                    backgroundContent = {
                                        Box(
                                            modifier =
                                                Modifier.fillMaxSize()
                                                    .clip(CardDefaults.shape)
                                                    .background(
                                                        MaterialTheme.colorScheme.errorContainer
                                                    )
                                                    .padding(horizontal = 16.dp),
                                            contentAlignment = Alignment.CenterEnd,
                                        ) {
                                            Text(
                                                text = "Delete",
                                                color = MaterialTheme.colorScheme.onErrorContainer,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    },
                                ) {
                                    Card(
                                        modifier =
                                            Modifier.fillMaxWidth().clickable {
                                                val isNowComplete = !workoutSet.isCompleted
                                                val updatedSet =
                                                    workoutSet.copy(isCompleted = isNowComplete)
                                                workoutViewModel.updateSet(updatedSet)

                                                val autoStart =
                                                    settings?.autoStartRestTimer
                                                        ?: AppSettings.DEFAULT_AUTO_START_REST_TIMER
                                                val timerSeconds =
                                                    settings?.restTimerSeconds
                                                        ?: AppSettings.DEFAULT_REST_TIMER_SECONDS

                                                if (isNowComplete && autoStart) {
                                                    workoutViewModel.startRestTimer(timerSeconds)
                                                }
                                            },
                                        colors =
                                            CardDefaults.cardColors(
                                                containerColor = backgroundColor
                                            ),
                                    ) {
                                        Row(
                                            modifier =
                                                Modifier.fillMaxWidth()
                                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                if (workoutSet.isCompleted) {
                                                    Text(text = "✓", fontWeight = FontWeight.Bold)
                                                } else {
                                                    Text(
                                                        text = "${index + 1}",
                                                        fontWeight = FontWeight.Bold,
                                                    )
                                                }
                                            }

                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                var setWeight by
                                                    remember(workoutSet.setId) {
                                                        mutableStateOf(
                                                            when {
                                                                workoutSet.weight == 0.0 -> ""
                                                                workoutSet.weight % 1.0 == 0.0 ->
                                                                    workoutSet.weight
                                                                        .toInt()
                                                                        .toString()

                                                                else -> workoutSet.weight.toString()
                                                            }
                                                        )
                                                    }

                                                BasicTextField(
                                                    modifier = Modifier.width(64.dp),
                                                    value = setWeight,
                                                    onValueChange = { newValue ->
                                                        val normalized = newValue.replace(",", ".")

                                                        if (
                                                            normalized.length > 6 ||
                                                                normalized.count { it == '.' } >
                                                                    1 ||
                                                                normalized.any {
                                                                    !it.isDigit() && it != '.'
                                                                }
                                                        ) {
                                                            return@BasicTextField
                                                        }

                                                        setWeight = normalized

                                                        val parsedWeight =
                                                            if (normalized.isEmpty()) 0.0
                                                            else normalized.toDoubleOrNull()
                                                        if (
                                                            parsedWeight != null &&
                                                                parsedWeight != workoutSet.weight
                                                        ) {
                                                            workoutViewModel.updateSet(
                                                                workoutSet.copy(
                                                                    weight = parsedWeight
                                                                )
                                                            )
                                                        }
                                                    },
                                                    singleLine = true,
                                                    textStyle =
                                                        MaterialTheme.typography.bodyMedium.copy(
                                                            color =
                                                                MaterialTheme.colorScheme
                                                                    .onSurfaceVariant,
                                                            textAlign = TextAlign.Center,
                                                        ),
                                                    cursorBrush =
                                                        SolidColor(
                                                            MaterialTheme.colorScheme.primary
                                                        ),
                                                    keyboardOptions =
                                                        KeyboardOptions(
                                                            keyboardType = KeyboardType.Decimal
                                                        ),
                                                    decorationBox = { innerTextField ->
                                                        Box(
                                                            modifier =
                                                                Modifier.fillMaxWidth()
                                                                    .clip(RoundedCornerShape(8.dp))
                                                                    .background(
                                                                        MaterialTheme.colorScheme
                                                                            .surfaceVariant
                                                                    )
                                                                    .padding(
                                                                        vertical = 6.dp,
                                                                        horizontal = 4.dp,
                                                                    ),
                                                            contentAlignment = Alignment.Center,
                                                        ) {
                                                            if (setWeight.isEmpty()) {
                                                                Text(
                                                                    text = "---",
                                                                    style =
                                                                        MaterialTheme.typography
                                                                            .bodyMedium,
                                                                    color =
                                                                        MaterialTheme.colorScheme
                                                                            .onSurfaceVariant
                                                                            .copy(alpha = 0.6f),
                                                                )
                                                            }
                                                            innerTextField()
                                                        }
                                                    },
                                                )

                                                Text(text = "kg")
                                            }

                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                var setReps by
                                                    remember(workoutSet.setId) {
                                                        mutableStateOf(
                                                            if (workoutSet.reps == 0) ""
                                                            else workoutSet.reps.toString()
                                                        )
                                                    }

                                                BasicTextField(
                                                    modifier = Modifier.width(64.dp),
                                                    value = setReps,
                                                    onValueChange = { newValue ->
                                                        if (
                                                            newValue.length > 4 ||
                                                                !newValue.all { it.isDigit() }
                                                        ) {
                                                            return@BasicTextField
                                                        }

                                                        setReps = newValue

                                                        val parsedReps = newValue.toIntOrNull() ?: 0
                                                        if (parsedReps != workoutSet.reps) {
                                                            workoutViewModel.updateSet(
                                                                workoutSet.copy(reps = parsedReps)
                                                            )
                                                        }
                                                    },
                                                    singleLine = true,
                                                    textStyle =
                                                        MaterialTheme.typography.bodyMedium.copy(
                                                            color =
                                                                MaterialTheme.colorScheme
                                                                    .onSurfaceVariant,
                                                            textAlign = TextAlign.Center,
                                                        ),
                                                    cursorBrush =
                                                        SolidColor(
                                                            MaterialTheme.colorScheme.primary
                                                        ),
                                                    keyboardOptions =
                                                        KeyboardOptions(
                                                            keyboardType = KeyboardType.Number
                                                        ),
                                                    decorationBox = { innerTextField ->
                                                        Box(
                                                            modifier =
                                                                Modifier.fillMaxWidth()
                                                                    .clip(RoundedCornerShape(8.dp))
                                                                    .background(
                                                                        MaterialTheme.colorScheme
                                                                            .surfaceVariant
                                                                    )
                                                                    .padding(
                                                                        vertical = 6.dp,
                                                                        horizontal = 4.dp,
                                                                    ),
                                                            contentAlignment = Alignment.Center,
                                                        ) {
                                                            if (setReps.isEmpty()) {
                                                                Text(
                                                                    text = "---",
                                                                    style =
                                                                        MaterialTheme.typography
                                                                            .bodyMedium,
                                                                    color =
                                                                        MaterialTheme.colorScheme
                                                                            .onSurfaceVariant
                                                                            .copy(alpha = 0.6f),
                                                                )
                                                            }
                                                            innerTextField()
                                                        }
                                                    },
                                                )

                                                Text(text = "reps")
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Button(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            onClick = {
                                workout?.session?.let { activeSession ->
                                    workoutViewModel.addSetToSession(
                                        activeSession.sessionId,
                                        exerciseName,
                                    )
                                }
                            },
                        ) {
                            Text(text = "+ Add Set", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // New add exercise button
            item(key = "add_exercise_button") {
                OutlinedButton(
                    onClick = { pickerMode = ExercisePickerMode.Add },
                    modifier = Modifier.fillMaxWidth(),
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                ) {
                    Text("+ Add Exercise")
                }
            }
        }

        HorizontalDivider(thickness = 2.dp, color = MaterialTheme.colorScheme.outlineVariant)

        // Fixed Bottom Area
        Box(
            modifier =
                Modifier.fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .navigationBarsPadding()
                    .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = { activeConfirmation = WorkoutConfirmation.DISCARD },
                    modifier = Modifier.size(48.dp),
                    shape = CircleShape,
                    contentPadding = PaddingValues(0.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.background,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                ) {
                    Text("-")
                }

                Surface(
                    shape = ButtonDefaults.shape,
                    color =
                        if (isRestTimerActive) MaterialTheme.colorScheme.tertiary
                        else MaterialTheme.colorScheme.primary,
                    contentColor =
                        if (isRestTimerActive) MaterialTheme.colorScheme.onTertiary
                        else MaterialTheme.colorScheme.onPrimary,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                ) {
                    val timerText =
                        if (isRestTimerActive) {
                            val m = (restTimeRemaining / 60).toString().padStart(2, '0')
                            val s = (restTimeRemaining % 60).toString().padStart(2, '0')
                            "Rest $m:$s"
                        } else {
                            val startTime = workout?.session?.startTimestamp ?: currentTime
                            TimeUtils.formatTime(startTime, currentTime.coerceAtLeast(startTime))
                        }

                    Text(
                        text = timerText,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }

                Button(
                    onClick = { activeConfirmation = WorkoutConfirmation.FINISH },
                    modifier = Modifier.size(48.dp),
                    shape = CircleShape,
                    contentPadding = PaddingValues(0.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    colors =
                        ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.background,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                ) {
                    Text("✓")
                }
            }
        }

        // Exercise search sub-menu
        pickerMode?.let { mode ->
            val searchQuery by exerciseSearchViewModel.searchQuery.collectAsStateWithLifecycle()
            val exercises by exerciseSearchViewModel.exerciseList.collectAsStateWithLifecycle()
            val filteredExercises =
                remember(exercises, groupedExercises) {
                    val workoutExercisesNames = groupedExercises.mapTo(HashSet()) { it.key }
                    exercises.filter { exercise -> exercise.exerciseName !in workoutExercisesNames }
                }
            val filter by exerciseSearchViewModel.filter.collectAsStateWithLifecycle()
            var isFilterExpanded by remember { mutableStateOf(false) }
            val closeSheet = {
                pickerMode = null
                exerciseSearchViewModel.updateSearchQuery("")
                exerciseSearchViewModel.clearAllFilters()
            }

            ModalBottomSheet(
                onDismissRequest = closeSheet,
                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val searchText =
                            when (mode) {
                                ExercisePickerMode.Add -> "Search exercise..."
                                is ExercisePickerMode.Swap -> "Swap ${mode.currentExercise}..."
                            }

                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = exerciseSearchViewModel::updateSearchQuery,
                            placeholder = { Text(searchText) },
                            leadingIcon = {
                                Icon(imageVector = Icons.Default.Search, contentDescription = null)
                            },
                            trailingIcon = {
                                if (searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = { exerciseSearchViewModel.updateSearchQuery("") }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Clear search",
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            colors =
                                OutlinedTextFieldDefaults.colors(
                                    focusedContainerColor = MaterialTheme.colorScheme.background,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.background,
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                                ),
                            modifier = Modifier.weight(1f),
                        )

                        BadgedBox(
                            badge = {
                                if (filter.activeFilterCount > 0) {
                                    Badge(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                    ) {
                                        Text(filter.activeFilterCount.toString())
                                    }
                                }
                            }
                        ) {
                            val isHighlighted = isFilterExpanded || filter.activeFilterCount > 0

                            OutlinedIconToggleButton(
                                checked = isFilterExpanded,
                                onCheckedChange = { isFilterExpanded = it },
                                modifier = Modifier.size(56.dp),
                                shape = RoundedCornerShape(12.dp),
                                border =
                                    BorderStroke(
                                        width = 1.dp,
                                        color =
                                            if (isHighlighted) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.outline
                                            },
                                    ),
                                colors =
                                    IconButtonDefaults.outlinedIconToggleButtonColors(
                                        containerColor = MaterialTheme.colorScheme.background,
                                        contentColor = MaterialTheme.colorScheme.onBackground,
                                        checkedContainerColor =
                                            MaterialTheme.colorScheme.primaryContainer,
                                        checkedContentColor =
                                            MaterialTheme.colorScheme.onPrimaryContainer,
                                    ),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Menu,
                                    contentDescription = "Toggle filters",
                                )
                            }
                        }
                    }

                    AnimatedVisibility(visible = isFilterExpanded) {
                        Column(
                            modifier =
                                Modifier.heightIn(max = 260.dp)
                                    .verticalScroll(rememberScrollState())
                                    .padding(16.dp)
                        ) {
                            // Equipment filters
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "AVAILABLE EQUIPMENT",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onBackground,
                                    )

                                    if (filter.activeFilterCount > 0) {
                                        Text(
                                            text = "Clear all",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier =
                                                Modifier.clickable {
                                                    exerciseSearchViewModel.clearAllFilters()
                                                },
                                        )
                                    }
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(0.dp),
                                ) {
                                    for (equipment in EquipmentType.entries) {
                                        val isSelected = equipment in filter.equipment

                                        FilterChip(
                                            selected = isSelected,
                                            onClick = {
                                                exerciseSearchViewModel.toggleEquipment(equipment)
                                            },
                                            label = { Text(equipment.displayName) },
                                            colors =
                                                FilterChipDefaults.filterChipColors(
                                                    containerColor =
                                                        MaterialTheme.colorScheme.background,
                                                    labelColor =
                                                        MaterialTheme.colorScheme.onBackground,
                                                ),
                                            leadingIcon =
                                                if (isSelected) {
                                                    {
                                                        Icon(
                                                            imageVector = Icons.Default.Check,
                                                            contentDescription = null,
                                                            modifier =
                                                                Modifier.size(
                                                                    FilterChipDefaults.IconSize
                                                                ),
                                                        )
                                                    }
                                                } else {
                                                    null
                                                },
                                        )
                                    }
                                }
                            }

                            // Muscle filters
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "MUSCLE GROUPS",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(0.dp),
                                ) {
                                    for (muscle in MuscleGroup.entries) {
                                        val isSelected = muscle in filter.muscles

                                        FilterChip(
                                            selected = isSelected,
                                            onClick = {
                                                exerciseSearchViewModel.toggleMuscle(muscle)
                                            },
                                            label = { Text(muscle.displayName) },
                                            colors =
                                                FilterChipDefaults.filterChipColors(
                                                    containerColor =
                                                        MaterialTheme.colorScheme.background,
                                                    labelColor =
                                                        MaterialTheme.colorScheme.onBackground,
                                                ),
                                            leadingIcon =
                                                if (isSelected) {
                                                    {
                                                        Icon(
                                                            imageVector = Icons.Default.Check,
                                                            contentDescription = null,
                                                            modifier =
                                                                Modifier.size(
                                                                    FilterChipDefaults.IconSize
                                                                ),
                                                        )
                                                    }
                                                } else {
                                                    null
                                                },
                                        )
                                    }
                                }
                            }
                        }
                    }

                    LazyColumn(
                        modifier = Modifier.fillMaxWidth().weight(1f),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(items = filteredExercises, key = { it.exerciseName }) { item ->
                            OutlinedCard(
                                onClick = {
                                    workout?.session?.let { activeSession ->
                                        when (mode) {
                                            ExercisePickerMode.Add -> {
                                                workoutViewModel.addSetToSession(
                                                    activeSession.sessionId,
                                                    item.exerciseName,
                                                )
                                            }
                                            is ExercisePickerMode.Swap -> {
                                                workoutViewModel.swapExercise(
                                                    activeSession.sessionId,
                                                    mode.currentExercise,
                                                    item.exerciseName,
                                                )
                                            }
                                        }

                                        closeSheet()
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                colors =
                                    CardDefaults.outlinedCardColors(
                                        containerColor = MaterialTheme.colorScheme.background,
                                        contentColor = MaterialTheme.colorScheme.onBackground,
                                    ),
                            ) {
                                Column(
                                    modifier =
                                        Modifier.fillMaxWidth()
                                            .padding(horizontal = 16.dp, vertical = 14.dp)
                                ) {
                                    Text(
                                        text = item.exerciseName,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Medium,
                                    )

                                    Text(
                                        text =
                                            "${item.primaryMuscles.joinToString { it.displayName }} • ${item.equipment.joinToString { it.displayName }}",
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Confirmation dialogs
        activeConfirmation?.let { confirmation ->
            ConfirmationDialog(
                title = confirmation.title,
                description = confirmation.description,
                confirmText = confirmation.confirmText,
                onConfirm = {
                    when (confirmation) {
                        WorkoutConfirmation.DISCARD -> {
                            workout?.session?.let { activeSession ->
                                workoutViewModel.discardSession(activeSession)
                            }
                            onOpenMain()
                        }
                        WorkoutConfirmation.FINISH -> {
                            workout?.session?.let { activeSession ->
                                workoutViewModel.finishSession(activeSession)
                            }
                            onOpenMain()
                        }
                    }
                },
                onDismiss = { activeConfirmation = null },
                isDestructive = confirmation.isDestructive,
            )
        }
    }
}

private enum class WorkoutConfirmation(
    val title: String,
    val description: String,
    val confirmText: String,
    val isDestructive: Boolean,
) {
    DISCARD(
        title = "Discard workout?",
        description = "Are you sure you want to discard this workout? This cannot be undone.",
        confirmText = "Discard",
        isDestructive = true,
    ),
    FINISH(
        title = "Finish workout?",
        description = "Finish and save your current workout.",
        confirmText = "Finish",
        isDestructive = false,
    ),
}

private sealed interface ExercisePickerMode {
    data object Add : ExercisePickerMode

    data class Swap(val currentExercise: String) : ExercisePickerMode
}
