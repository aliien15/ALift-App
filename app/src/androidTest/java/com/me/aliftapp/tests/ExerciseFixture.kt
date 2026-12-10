package com.me.aliftapp.tests

import com.me.aliftapp.data.local.Exercise

internal fun exerciseFixture(name: String): Exercise =
    Exercise(
        exerciseName = name,
        equipment = emptySet(),
        primaryMuscles = emptySet(),
        secondaryMuscles = emptySet(),
    )
