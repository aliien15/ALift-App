package com.me.aliftapp.data.local.preferences

import kotlin.math.round

enum class WeightUnit(val symbol: String, private val kgPerUnit: Double) {
    KG("kg", 1.0),
    LBS("lb", 0.45359237);

    fun next(): WeightUnit {
        return entries[(this.ordinal + 1) % entries.size]
    }

    fun toKg(weight: Double): Double {
        return weight * this.kgPerUnit
    }

    fun fromKg(weight: Double): Double {
        return weight / this.kgPerUnit
    }

    fun formatFromKg(weightInKg: Double): String {
        if (weightInKg == 0.0) {
            return ""
        }

        val converted = fromKg(weightInKg)
        val rounded = round(converted * 10.0) / 10.0

        return if (rounded % 1.0 == 0.0) {
            rounded.toInt().toString()
        } else {
            rounded.toString()
        }
    }
}
