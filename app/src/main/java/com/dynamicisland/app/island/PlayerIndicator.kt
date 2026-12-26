package com.dynamicisland.app.island

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.dynamicisland.app.core.IslandBus
import com.dynamicisland.app.core.MediaInfo
import com.dynamicisland.app.core.tr
import com.dynamicisland.app.data.IslandSettings
import com.dynamicisland.app.service.TrackRhythm

@Composable
internal fun PlayerIndicator(
    media: MediaInfo,
    s: IslandSettings,
    modifier: Modifier,
    accent: Color = media.accent,
) {
    val egg by IslandBus.egg.collectAsState()
    val label = when {
        media.loading -> tr("Buffering")
        media.playing -> tr("Playing")
        else -> tr("Paused")
    }
    val tint = remember(accent) { equalizerTint(accent) }
    val followTrack = !LocalIslandPreview.current && !egg && s.liveEqualizer && media.playing && !media.loading && media.hasPlaybackPosition
    val beats = if (followTrack && s.trackRhythmEqualizer) {
        TrackRhythm.beats.collectAsState().value?.takeIf { it.trackKey == media.key }
    } else null
    val timing = remember(beats) { beats?.let { EqualizerTiming(it.positionsMs) } }
    Box(modifier.semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        when {
            egg && media.playing -> Equalizer(Color.White, true, s.liveEqualizer, Modifier.fillMaxSize(), media = media)
            media.loading -> ProgressRing(null, tint, Modifier.size(14.dp), stroke = 1.7.dp, animate = !s.reduceEffects)
            media.playing -> Equalizer(accent, true, s.liveEqualizer, Modifier.fillMaxSize(), media = media, timing = timing)
            else -> Icon(Ios.pause, null, tint = tint, modifier = Modifier.size(13.dp))
        }
    }
}
