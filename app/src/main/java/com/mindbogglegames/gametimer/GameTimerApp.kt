package com.mindbogglegames.gametimer

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.Button
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.CircularProgressIndicator
import androidx.wear.compose.material3.ColorScheme
import androidx.wear.compose.material3.CompactButton
import androidx.wear.compose.material3.FilledTonalIconButton
import androidx.wear.compose.material3.MaterialTheme
import androidx.wear.compose.material3.ProgressIndicatorDefaults
import androidx.wear.compose.material3.SwipeToDismissBox
import androidx.wear.compose.material3.Text
import kotlinx.coroutines.delay

private val Running = Color(0xFF7FE0A0)
private val Over = Color(0xFFFF6B5E)
private val Track = Color(0xFF2A2D2B)
private val Muted = Color(0xFFB4B9B6)

val Colors = ColorScheme(
    primary = Running,
    onPrimary = Color.Black,
    surfaceContainer = Track,
    onSurface = Color.White,
    onSurfaceVariant = Color.White,
)

@Composable
fun GameTimerApp(timer: TurnTimer, onChange: (TurnTimer) -> Unit) {
    var choosingTarget by rememberSaveable { mutableStateOf(false) }
    MaterialTheme(colorScheme = Colors) {
        BackHandler(enabled = choosingTarget) { choosingTarget = false }
        // A swipe on the target screen goes back to the timer instead of closing the app.
        SwipeToDismissBox(
            onDismissed = { choosingTarget = false },
            userSwipeEnabled = choosingTarget,
        ) { isBackground ->
            if (choosingTarget && !isBackground) {
                TargetScreen(
                    targetMs = timer.targetMs,
                    onTargetChange = { onChange(timer.copy(targetMs = it)) },
                    onDone = { choosingTarget = false },
                )
            } else {
                TimerScreen(
                    timer = timer,
                    now = currentTime(timer),
                    onTap = { onChange(timer.tap(SystemClock.elapsedRealtime())) },
                    onResume = { onChange(timer.resume(SystemClock.elapsedRealtime())) },
                    onChooseTarget = { choosingTarget = true },
                )
            }
        }
    }
}

/** The clock, updated each time the running timer reaches a new whole second. */
@Composable
private fun currentTime(timer: TurnTimer): Long {
    var now by remember(timer) { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(timer) {
        while (timer.isRunning) {
            delay(1000 - timer.elapsedMs(SystemClock.elapsedRealtime()) % 1000)
            now = SystemClock.elapsedRealtime()
        }
    }
    return now
}

/** The whole screen is the start/stop button. Nothing else can be hit while a turn is running. */
@Composable
fun TimerScreen(
    timer: TurnTimer,
    now: Long,
    onTap: () -> Unit,
    onResume: () -> Unit,
    onChooseTarget: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val elapsed = timer.elapsedMs(now)
    val over = timer.isOver(now)
    val color = when {
        over -> Over
        timer.isRunning -> Running
        else -> Color.White
    }
    // The ring only redraws when a state it reads changes, so a plain value would leave it stuck.
    val progress by rememberUpdatedState((elapsed.toFloat() / timer.targetMs).coerceIn(0f, 1f))
    val tapLabel = stringResource(if (timer.isRunning) R.string.stop else R.string.start)

    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .clickable(onClickLabel = tapLabel) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                onTap()
            },
    ) {
        CircularProgressIndicator(
            progress = { progress },
            modifier = Modifier.fillMaxSize().padding(4.dp),
            colors = ProgressIndicatorDefaults.colors(
                indicatorColor = if (over) Over else Running,
                trackColor = Track,
            ),
            strokeWidth = 8.dp,
        )

        val target = stringResource(R.string.target, formatTime(timer.targetMs))
        Box(Modifier.align(Alignment.TopCenter).padding(top = 28.dp).size(120.dp, 48.dp)) {
            if (timer.isRunning) {
                Text(target, Modifier.align(Alignment.Center), color = Muted, fontSize = 14.sp)
            } else {
                CompactButton(
                    onClick = onChooseTarget,
                    modifier = Modifier.align(Alignment.Center),
                    colors = ButtonDefaults.filledTonalButtonColors(),
                ) {
                    Text(target, fontSize = 14.sp)
                }
            }
        }

        Text(
            text = formatTime(elapsed),
            modifier = Modifier.align(Alignment.Center),
            color = color,
            style = MaterialTheme.typography.numeralLarge,
            fontSize = if (elapsed >= 600_000) 56.sp else 68.sp,
            maxLines = 1,
        )

        Box(Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp).size(130.dp, 48.dp)) {
            val modifier = Modifier.align(Alignment.Center)
            when {
                timer.isRunning && over -> Text(
                    stringResource(R.string.over, formatTime(elapsed - timer.targetMs)),
                    modifier, color = Over, fontSize = 16.sp,
                )
                timer.isRunning -> Text(
                    stringResource(R.string.tap_to_stop), modifier, color = Muted, fontSize = 14.sp,
                )
                timer.isStopped -> CompactButton(
                    onClick = onResume,
                    modifier = modifier,
                    colors = ButtonDefaults.filledTonalButtonColors(),
                ) { Text(stringResource(R.string.resume), fontSize = 14.sp) }
                else -> Text(
                    stringResource(R.string.tap_to_start), modifier, color = Muted, fontSize = 14.sp,
                )
            }
        }
    }
}

@Composable
fun TargetScreen(targetMs: Long, onTargetChange: (Long) -> Unit, onDone: () -> Unit) {
    Column(
        Modifier.fillMaxSize().background(Color.Black),
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(R.string.target_title), color = Muted, fontSize = 14.sp)
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StepButton("−", stringResource(R.string.shorter)) { onTargetChange(stepTarget(targetMs, -1)) }
            Box(Modifier.size(84.dp, 52.dp), contentAlignment = Alignment.Center) {
                Text(
                    formatTime(targetMs),
                    style = MaterialTheme.typography.numeralSmall,
                    fontSize = 30.sp,
                    maxLines = 1,
                )
            }
            StepButton("+", stringResource(R.string.longer)) { onTargetChange(stepTarget(targetMs, 1)) }
        }
        Button(onClick = onDone) { Text(stringResource(R.string.done)) }
    }
}

@Composable
private fun StepButton(symbol: String, description: String, onClick: () -> Unit) {
    FilledTonalIconButton(
        onClick = onClick,
        modifier = Modifier.size(52.dp).semantics { contentDescription = description },
    ) { Text(symbol, fontSize = 28.sp) }
}
