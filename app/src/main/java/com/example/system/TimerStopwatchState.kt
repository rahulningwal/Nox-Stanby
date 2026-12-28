package com.example.system

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class TimerState(
    val durationSeconds: Int = 300,
    val remainingMillis: Long = 300_000L,
    val isRunning: Boolean = false,
    val targetEndMillis: Long = 0L,
    val isFinished: Boolean = false
)

data class StopwatchState(
    val elapsedMillis: Long = 0L,
    val isRunning: Boolean = false,
    val startBaseMillis: Long = 0L
)

class TimerStopwatchController(
    private val clockMillis: () -> Long = { System.currentTimeMillis() }
) {
    private val _timer = MutableStateFlow(TimerState())
    val timer: StateFlow<TimerState> = _timer.asStateFlow()

    private val _stopwatch = MutableStateFlow(StopwatchState())
    val stopwatch: StateFlow<StopwatchState> = _stopwatch.asStateFlow()

    fun setTimerDuration(seconds: Int) {
        val safe = seconds.coerceIn(10, 36000)
        _timer.value = TimerState(
            durationSeconds = safe,
            remainingMillis = safe * 1000L,
            isRunning = false,
            isFinished = false
        )
    }

    fun toggleTimer() {
        val current = _timer.value
        val now = clockMillis()
        if (current.isRunning) {
            val remaining = (current.targetEndMillis - now).coerceAtLeast(0L)
            _timer.value = current.copy(
                remainingMillis = remaining,
                isRunning = false,
                targetEndMillis = 0L,
                isFinished = remaining == 0L
            )
        } else {
            val base = if (current.remainingMillis <= 0L) current.durationSeconds * 1000L else current.remainingMillis
            _timer.value = current.copy(
                remainingMillis = base,
                isRunning = true,
                targetEndMillis = now + base,
                isFinished = false
            )
        }
    }

    fun resetTimer() {
        val dur = _timer.value.durationSeconds
        _timer.value = TimerState(
            durationSeconds = dur,
            remainingMillis = dur * 1000L,
            isRunning = false,
            isFinished = false
        )
    }

    fun currentTimerRemainingMillis(now: Long = clockMillis()): Long {
        val t = _timer.value
        return if (t.isRunning) {
            val rem = (t.targetEndMillis - now).coerceAtLeast(0L)
            if (rem == 0L) {
                _timer.value = t.copy(remainingMillis = 0L, isRunning = false, targetEndMillis = 0L, isFinished = true)
            }
            rem
        } else t.remainingMillis
    }

    fun toggleStopwatch() {
        val current = _stopwatch.value
        val now = clockMillis()
        if (current.isRunning) {
            _stopwatch.value = current.copy(
                elapsedMillis = (now - current.startBaseMillis).coerceAtLeast(0L),
                isRunning = false,
                startBaseMillis = 0L
            )
        } else {
            _stopwatch.value = current.copy(
                isRunning = true,
                startBaseMillis = now - current.elapsedMillis
            )
        }
    }

    fun resetStopwatch() {
        _stopwatch.value = StopwatchState()
    }

    fun currentStopwatchElapsedMillis(now: Long = clockMillis()): Long {
        val sw = _stopwatch.value
        return if (sw.isRunning) (now - sw.startBaseMillis).coerceAtLeast(0L) else sw.elapsedMillis
    }

    companion object {
        fun formatDuration(millis: Long): String {
            val totalSeconds = (millis / 1000L).coerceAtLeast(0L)
            val hours = totalSeconds / 3600L
            val minutes = (totalSeconds % 3600L) / 60L
            val seconds = totalSeconds % 60L
            return if (hours > 0) {
                String.format("%02d:%02d:%02d", hours, minutes, seconds)
            } else {
                String.format("%02d:%02d", minutes, seconds)
            }
        }
    }
}
