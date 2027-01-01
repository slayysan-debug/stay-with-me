package com.dynamicisland.app.island

import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import com.dynamicisland.app.core.ProgressInfo
import com.dynamicisland.app.core.StopwatchState
import com.dynamicisland.app.core.TimerState
import com.dynamicisland.app.core.TransferDirection

internal val TimerState.statusIcon: ImageVector
    @Composable get() = when {
        ringing -> Ios.bell
        paused -> Ios.pause
        else -> Ios.timer
    }

internal val StopwatchState.statusIcon: ImageVector
    @Composable get() = if (running) Ios.stopwatch else Ios.pause

internal val ProgressInfo.transferIcon: ImageVector
    @Composable get() = if (transferDetails?.direction == TransferDirection.UP) Ios.arrowUp else Ios.download
