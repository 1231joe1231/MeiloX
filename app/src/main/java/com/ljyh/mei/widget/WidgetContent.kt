package com.ljyh.mei.widget

import android.content.Context
import android.content.SharedPreferences
import androidx.media3.common.Player
import com.ljyh.mei.R
import com.ljyh.mei.data.model.toMediaMetadata
import com.ljyh.mei.di.AppDatabase
import com.ljyh.mei.playback.PrivateFmMode
import com.ljyh.mei.source.shared.OnlineComment
import com.ljyh.mei.source.api.TrackRefCodec
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

internal data class WidgetTrack(val id: String, val title: String, val artist: String, val artwork: String) {
    val historyId: String get() = TrackRefCodec.decode(id)?.let(TrackRefCodec::storageKey) ?: id
}

internal data class WidgetPlayback(
    val track: WidgetTrack?,
    val playing: Boolean = false,
    val previous: Boolean = false,
    val next: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val shuffle: Boolean = false,
    val radioMode: PrivateFmMode? = null,
    val supportsRadioModes: Boolean = true,
) {
    fun persist(prefs: SharedPreferences) {
        if (track == null) {
            if (prefs.contains("track_id") || prefs.getBoolean("supports_radio_modes", true) != supportsRadioModes)
                prefs.edit().remove("track_id").remove("title")
                .remove("artist").remove("artwork").remove("next").remove("previous")
                .remove("repeat").remove("shuffle").remove("radio").putBoolean("supports_radio_modes", supportsRadioModes).apply()
        } else if (read(prefs).copy(playing = playing) != this) {
            prefs.edit().putString("track_id", track.id).putString("title", track.title)
                .putString("artist", track.artist).putString("artwork", track.artwork)
                .putBoolean("previous", previous).putBoolean("next", next)
                .putInt("repeat", repeatMode).putBoolean("shuffle", shuffle)
                .putString("radio", radioMode?.name).putBoolean("supports_radio_modes", supportsRadioModes).apply()
        }
    }

    companion object {
        fun read(prefs: SharedPreferences): WidgetPlayback {
            val supportsModes = prefs.getBoolean("supports_radio_modes", true)
            val id = prefs.getString("track_id", null) ?: return WidgetPlayback(null, supportsRadioModes = supportsModes)
            return WidgetPlayback(
                track = WidgetTrack(id, prefs.getString("title", "").orEmpty(), prefs.getString("artist", "").orEmpty(), prefs.getString("artwork", "").orEmpty()),
                previous = prefs.getBoolean("previous", false),
                next = prefs.getBoolean("next", false),
                repeatMode = prefs.getInt("repeat", Player.REPEAT_MODE_OFF),
                shuffle = prefs.getBoolean("shuffle", false),
                radioMode = PrivateFmMode.entries.firstOrNull { it.name == prefs.getString("radio", null) },
                supportsRadioModes = supportsModes,
            )
        }
    }
}

internal data class WidgetLyrics(val previous: String?, val current: String?, val next: String?)

internal data class WidgetProgress(val positionMs: Long = 0, val durationMs: Long = 0)

internal data class WidgetContent(
    val playback: WidgetPlayback,
    val progress: WidgetProgress,
    val lyrics: WidgetLyrics?,
    val liked: Boolean?,
    val recent: List<WidgetTrack>,
    val catalog: WidgetCatalog,
    val listening: WidgetListeningCalendar?,
    val comment: OnlineComment?,
)

internal enum class AppleWidgetSize { SMALL, MEDIUM, LARGE, TABLET_WIDE, TABLET_PORTRAIT }

internal enum class WidgetFamily(
    val provider: Class<out MusicWidgetProvider>,
    val xiaomiProvider: Class<out MusicWidgetProvider>,
    val title: Int,
    val preview: Int,
    val cells: String,
    val readsPlayback: Boolean = false,
    val readsHistory: Boolean = false,
    val readsCatalog: Boolean = false,
    val readsProgress: Boolean = false,
    val readsLyrics: Boolean = false,
    val readsFavorite: Boolean = false,
    val apple: Boolean = false,
) {
    PLAYER(
        PlayerWidget::class.java, XiaomiPlayerWidget::class.java,
        R.string.widget_player_mini, R.drawable.widget_preview_player, "2 × 2", readsPlayback = true, readsFavorite = true),
    PLAYER_MINI_WIDE(
        PlayerMiniWideWidget::class.java, XiaomiPlayerMiniWideWidget::class.java,
        R.string.widget_player_mini, R.drawable.widget_preview_player_mini_wide, "4 × 2", readsPlayback = true, readsFavorite = true),
    PLAYER_BAR(
        PlayerBarWidget::class.java, XiaomiPlayerBarWidget::class.java,
        R.string.widget_player_bar, R.drawable.widget_preview_player_bar, "4 × 1", readsPlayback = true, readsProgress = true, readsFavorite = true),
    PLAYER_WIDE(
        PlayerWideWidget::class.java, XiaomiPlayerWideWidget::class.java,
        R.string.widget_player, R.drawable.widget_preview_player_wide, "4 × 2", readsPlayback = true, readsProgress = true, readsFavorite = true),
    PLAYER_LARGE(
        PlayerLargeWidget::class.java, XiaomiPlayerLargeWidget::class.java,
        R.string.widget_player, R.drawable.widget_preview_player_large, "4 × 4", readsPlayback = true, readsProgress = true, readsLyrics = true, readsFavorite = true),
    NOW_PLAYING(
        NowPlayingWidget::class.java, XiaomiNowPlayingWidget::class.java,
        R.string.widget_apple_now_playing, R.drawable.widget_preview_now_playing, "2 × 2", readsPlayback = true, readsHistory = true, apple = true),
    RECENT(
        RecentMusicWidget::class.java, XiaomiRecentMusicWidget::class.java,
        R.string.widget_recent, R.drawable.widget_preview_recent, "4 × 2", readsPlayback = true, readsHistory = true, apple = true),
    RECENT_LARGE(
        RecentMusicLargeWidget::class.java, XiaomiRecentMusicLargeWidget::class.java,
        R.string.widget_recent, R.drawable.widget_preview_recent_large, "4 × 4", readsPlayback = true, readsHistory = true, apple = true),
    NCM_RECENT(
        NcmRecentMusicWidget::class.java, XiaomiNcmRecentMusicWidget::class.java,
        R.string.widget_ncm_recent_title, R.drawable.widget_preview_ncm_recent, "4 × 2", readsHistory = true),
    LYRICS(
        LyricsWidget::class.java, XiaomiLyricsWidget::class.java,
        R.string.widget_lyrics, R.drawable.widget_preview_lyrics, "4 × 2", readsPlayback = true, readsLyrics = true),
    LYRICS_LARGE(
        LyricsLargeWidget::class.java, XiaomiLyricsLargeWidget::class.java,
        R.string.widget_lyrics, R.drawable.widget_preview_lyrics_large, "4 × 4", readsPlayback = true, readsLyrics = true),
    COMMENT(
        CommentWidget::class.java, XiaomiCommentWidget::class.java,
        R.string.widget_comment, R.drawable.widget_preview_comment, "4 × 2", readsPlayback = true),
    COMMENT_LARGE(
        CommentLargeWidget::class.java, XiaomiCommentLargeWidget::class.java,
        R.string.widget_comment, R.drawable.widget_preview_comment_large, "4 × 4", readsPlayback = true),
    CLOSE_FRIENDS(
        CloseFriendsWidget::class.java, XiaomiCloseFriendsWidget::class.java,
        R.string.widget_close_friends, R.drawable.widget_preview_close_friends, "2 × 2"),
    CLOSE_FRIENDS_LARGE(
        CloseFriendsLargeWidget::class.java, XiaomiCloseFriendsLargeWidget::class.java,
        R.string.widget_close_friends, R.drawable.widget_preview_close_friends_large, "4 × 4"),
    RADIO(
        PrivateRadioWidget::class.java, XiaomiPrivateRadioWidget::class.java,
        R.string.widget_ncm_radio, R.drawable.widget_preview_radio, "4 × 2", readsPlayback = true, readsFavorite = true),
    VINYL(
        VinylMusicWidget::class.java, XiaomiVinylMusicWidget::class.java,
        R.string.widget_vinyl, R.drawable.widget_preview_vinyl, "4 × 2", readsPlayback = true, readsCatalog = true, readsFavorite = true),
    APPLE_RADIO(
        AppleRadioWidget::class.java, XiaomiAppleRadioWidget::class.java,
        R.string.widget_apple_radio, R.drawable.widget_preview_apple_radio, "4 × 4", readsPlayback = true, apple = true),
    SHORTCUTS(
        MusicShortcutsWidget::class.java, XiaomiMusicShortcutsWidget::class.java,
        R.string.widget_shortcuts, R.drawable.widget_preview_shortcuts, "2 × 2", readsHistory = true, readsCatalog = true),
    SHORTCUTS_WIDE(
        MusicShortcutsWideWidget::class.java, XiaomiMusicShortcutsWideWidget::class.java,
        R.string.widget_shortcuts, R.drawable.widget_preview_shortcuts_wide, "4 × 2", readsHistory = true, readsCatalog = true),
    SHORTCUTS_LARGE(
        MusicShortcutsLargeWidget::class.java, XiaomiMusicShortcutsLargeWidget::class.java,
        R.string.widget_shortcuts, R.drawable.widget_preview_shortcuts_large, "4 × 4", readsHistory = true, readsCatalog = true),
    UNIVERSAL(
        UniversalMusicWidget::class.java, XiaomiUniversalMusicWidget::class.java,
        R.string.widget_universal, R.drawable.widget_preview_universal, "2 × 2", readsHistory = true, readsCatalog = true),
    UNIVERSAL_WIDE(
        UniversalMusicWideWidget::class.java, XiaomiUniversalMusicWideWidget::class.java,
        R.string.widget_universal, R.drawable.widget_preview_universal_wide, "4 × 2", readsHistory = true, readsCatalog = true),
    LISTENING(
        ListeningWidget::class.java, XiaomiListeningWidget::class.java,
        R.string.widget_listening, R.drawable.widget_preview_listening, "4 × 2"),
    OPEN_MUSIC(
        OpenMusicWidget::class.java, XiaomiOpenMusicWidget::class.java,
        R.string.widget_open_music, R.drawable.widget_preview_open_music, "1 × 1", apple = true),
    PINS(
        PinnedMusicWidget::class.java, XiaomiPinnedMusicWidget::class.java,
        R.string.widget_pins, R.drawable.widget_preview_pins, "4 × 2", apple = true),
    PINS_LARGE(
        PinnedMusicLargeWidget::class.java, XiaomiPinnedMusicLargeWidget::class.java,
        R.string.widget_pins, R.drawable.widget_preview_pins_large, "4 × 4", apple = true),
    RECOMMENDATIONS(
        RecommendationsWidget::class.java, XiaomiRecommendationsWidget::class.java,
        R.string.widget_discover, R.drawable.widget_preview_recommendations, "4 × 2", readsCatalog = true, apple = true),
    RECOMMENDATIONS_LARGE(
        RecommendationsLargeWidget::class.java, XiaomiRecommendationsLargeWidget::class.java,
        R.string.widget_discover, R.drawable.widget_preview_recommendations_large, "4 × 4", readsCatalog = true, apple = true),
    CHARTS(
        ChartsWidget::class.java, XiaomiChartsWidget::class.java,
        R.string.widget_charts, R.drawable.widget_preview_charts, "2 × 2", readsCatalog = true, apple = true),
    CHARTS_MEDIUM(
        ChartsMediumWidget::class.java, XiaomiChartsMediumWidget::class.java,
        R.string.widget_charts, R.drawable.widget_preview_charts_medium, "4 × 2", readsCatalog = true, apple = true),
    CHARTS_LARGE(
        ChartsLargeWidget::class.java, XiaomiChartsLargeWidget::class.java,
        R.string.widget_charts, R.drawable.widget_preview_charts_large, "4 × 4", readsCatalog = true, apple = true),
}

internal fun recentUpdates(context: Context) = AppDatabase.getDatabase(context).historyDao().observeRecentSongs(8)
    .map { songs ->
        songs.map { song ->
            val track = song.toMediaMetadata()
            WidgetTrack(song.id, track.title, track.artists.joinToString { it.name }, track.coverUrl)
        }
    }
    .distinctUntilChanged()
