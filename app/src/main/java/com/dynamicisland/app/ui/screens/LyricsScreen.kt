package com.dynamicisland.app.ui.screens

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.dynamicisland.app.core.tr
import com.dynamicisland.app.data.SettingsRepo
import com.dynamicisland.app.ui.Group
import com.dynamicisland.app.ui.GroupSlider
import com.dynamicisland.app.ui.GroupToggle
import com.dynamicisland.app.ui.Page
import com.dynamicisland.app.ui.Pos
import com.dynamicisland.app.ui.Tile

@Composable
fun LyricsScreen(onBack: () -> Unit) {
    val s by SettingsRepo.state.collectAsState()
    Page("Lyrics", onBack) {
        Group {
            GroupToggle(
                if (s.lyricsEnabled) Pos.First else Pos.Single,
                Icons.Rounded.LibraryMusic,
                "Lyrics",
                "Show synced lyrics in the player and floating live view",
                s.lyricsEnabled,
                color = Tile.Pink,
            ) { v -> SettingsRepo.update { copy(lyricsEnabled = v) } }
            if (s.lyricsEnabled) {
                GroupToggle(
                    Pos.Middle,
                    Icons.Rounded.LibraryMusic,
                    "Scroll long lines",
                    "Keep long karaoke lyrics on one scrolling line",
                    s.lyricsScroll,
                    color = Tile.Pink,
                ) { value -> SettingsRepo.update { copy(lyricsScroll = value) } }
                GroupToggle(
                    Pos.Middle,
                    Icons.Rounded.LibraryMusic,
                    "Fade animation",
                    "Softly fade lines in and out during live lyrics",
                    s.lyricsFadeEnabled,
                    color = Tile.Pink,
                ) { value -> SettingsRepo.update { copy(lyricsFadeEnabled = value) } }
                GroupToggle(Pos.Middle, Icons.Rounded.LibraryMusic, tr("Karaoke highlight"),
                    tr("Fill the line in time with the song"), s.lyricsKaraoke, color = Tile.Pink,
                ) { value -> SettingsRepo.update { copy(lyricsKaraoke = value) } }
                GroupToggle(Pos.Middle, Icons.Rounded.LibraryMusic, tr("Show next line"),
                    tr("Preview the coming line under the current one"), s.lyricsNextLine, color = Tile.Pink,
                ) { value -> SettingsRepo.update { copy(lyricsNextLine = value) } }
                GroupSlider(Pos.Middle, Icons.Rounded.LibraryMusic, tr("Live lyrics size"),
                    s.lyricsSizePercent.toFloat(), 70f..150f, "${s.lyricsSizePercent}%", color = Tile.Pink,
                    onChange = { v -> SettingsRepo.update { copy(lyricsSizePercent = (v / 5f).toInt() * 5) } },
                )
                GroupSlider(
                    Pos.Last,
                    Icons.Rounded.Speed,
                    "Sync offset",
                    s.lyricsOffsetMs.toFloat(),
                    -1500f..1500f,
                    "${if (s.lyricsOffsetMs > 0) "+" else ""}${s.lyricsOffsetMs} ms",
                    color = Tile.Pink,
                    onChange = { v -> SettingsRepo.update { copy(lyricsOffsetMs = (v / 25f).toInt() * 25) } },
                )
            }
        }
        Group {
            GroupToggle(Pos.Single, Icons.Rounded.LibraryMusic, tr("Player progress bar"),
                tr("Show time and the seek bar in the music player"), s.playerSeekBar, color = Tile.Pink,
            ) { value -> SettingsRepo.update { copy(playerSeekBar = value) } }
        }
        SettingsHint(
            "Use sync offset if lyrics appear early (slide left) or late (slide right). Karaoke uses real Enhanced LRC word timestamps when available.",
        )
    }
}
