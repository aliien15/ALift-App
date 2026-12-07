package com.me.aliftapp.util

object TimeUtils {
    fun formatTime(startTime: Long, currentTime: Long): String {
        require(startTime <= currentTime) {
            "Contract Violation: startTime ($startTime) cannot be greater than currentTime ($currentTime)"
        }

        val currentMillis = currentTime - startTime
        val totalSeconds = currentMillis / 1000

        val seconds = (totalSeconds % 60).toString().padStart(2, '0')
        val minutes = ((totalSeconds / 60) % 60).toString().padStart(2, '0')
        val hours = (totalSeconds / 3600).toString().padStart(2, '0')

        return if (hours != "00") {
            "$hours:$minutes:$seconds"
        } else {
            "$minutes:$seconds"
        }
    }
}
