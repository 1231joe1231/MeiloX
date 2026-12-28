package com.ljyh.mei.widget

import android.util.TypedValue.COMPLEX_UNIT_DIP
import android.util.TypedValue.COMPLEX_UNIT_PX
import android.view.ViewGroup.LayoutParams.MATCH_PARENT
import android.widget.RemoteViews
import com.ljyh.mei.R
import kotlin.math.roundToInt

// Always write both states: the launcher may reapply a RemoteViews after resizing.
private fun RemoteViews.horizontalMargin(id: Int, value: Float) {
    setViewLayoutMargin(id, RemoteViews.MARGIN_START, value, COMPLEX_UNIT_DIP)
    setViewLayoutMargin(id, RemoteViews.MARGIN_END, value, COMPLEX_UNIT_DIP)
}

private fun RemoteViews.cappedHeight(id: Int, height: Float, limit: Float) {
    if (height > 0f) setViewLayoutHeight(id, minOf(height, limit), COMPLEX_UNIT_DIP)
    else setViewLayoutHeight(id, MATCH_PARENT.toFloat(), COMPLEX_UNIT_PX)
}

internal fun RemoteViews.fitControls(family: WidgetFamily, width: Float, height: Float, scale: Float) {
    when (family) {
        WidgetFamily.PLAYER -> horizontalMargin(R.id.widget_compact_controls, if (width < 116) 14f else 18f)
        WidgetFamily.PLAYER_LARGE -> horizontalMargin(R.id.widget_play, if (width < 252) 15f else 22f)
        WidgetFamily.PLAYER_MINI_WIDE -> {
            cappedHeight(R.id.widget_mini_content, height, 120f)
            setInt(R.id.widget_title, "setMaxLines", if (height < 33 + 70 * scale) 1 else 2)
        }
        WidgetFamily.LYRICS_LARGE -> {
            // The song row gets 18 of the original 101 shares of the available height.
            val extra = ((56f - (height - 1) * 18 / 101) * 101 / 83).coerceIn(0f, 56f)
            setViewLayoutHeight(R.id.widget_lyrics_track, extra, COMPLEX_UNIT_DIP)
        }
        WidgetFamily.RADIO -> {
            val short = height < 155
            cappedHeight(R.id.widget_radio_body, height, 155f)
            setViewLayoutHeight(R.id.widget_radio_panel, if (short) 52f else 71f, COMPLEX_UNIT_DIP)
            setViewLayoutMargin(R.id.widget_radio_actions, RemoteViews.MARGIN_BOTTOM, if (short) 5f else 13f, COMPLEX_UNIT_DIP)
            setViewLayoutMargin(R.id.widget_artwork, RemoteViews.MARGIN_TOP, if (short) 8f else 20f, COMPLEX_UNIT_DIP)
            for (id in intArrayOf(R.id.widget_like, R.id.widget_play)) {
                setViewLayoutMargin(id, RemoteViews.MARGIN_TOP, if (short) 18f else 30f, COMPLEX_UNIT_DIP)
            }
        }
        WidgetFamily.VINYL -> {
            setInt(R.id.widget_title, "setMaxLines", if (height >= 160 * scale) 2 else 1)
            val gap = if (height in 155f..164f && scale <= 1f) 2f else 4f
            setViewLayoutMargin(R.id.widget_subtitle, RemoteViews.MARGIN_TOP, gap, COMPLEX_UNIT_DIP)
        }
        else -> Unit
    }
}

internal fun RemoteViews.fitAppleContent(family: WidgetFamily, height: Float, scale: Float, density: Float) {
    fun padding(id: Int, horizontal: Int, vertical: Int) {
        val x = (horizontal * density).roundToInt()
        val y = (vertical * density).roundToInt()
        setViewPadding(id, x, y, x, y)
    }
    when (family) {
        WidgetFamily.NOW_PLAYING -> {
            val small = height < 82 + 32 * scale
            val inset = if (small) 8 else 12
            padding(R.id.widget_playing_content, inset, inset)
            setViewLayoutHeight(R.id.widget_apple_hero_play, if (small) 22f else 32f, COMPLEX_UNIT_DIP)
        }
        WidgetFamily.RECOMMENDATIONS, WidgetFamily.CHARTS_MEDIUM, WidgetFamily.CHARTS_LARGE -> {
            val count = if (family == WidgetFamily.CHARTS_LARGE) 5 else 2
            val short = height < 30 + 19 * scale + count * maxOf(36f, 32 * scale)
            padding(R.id.widget_list_content, 12, if (short) 3 else 12)
            val titles = intArrayOf(R.id.widget_apple_title_1, R.id.widget_apple_title_2, R.id.widget_apple_title_3,
                R.id.widget_apple_title_4, R.id.widget_apple_title_5)
            val details = intArrayOf(R.id.widget_apple_detail_1, R.id.widget_apple_detail_2, R.id.widget_apple_detail_3,
                R.id.widget_apple_detail_4, R.id.widget_apple_detail_5)
            val factor = if (short) minOf(scale, 1f) else scale
            repeat(count) {
                setTextViewTextSize(titles[it], COMPLEX_UNIT_DIP, 13f * factor)
                setTextViewTextSize(details[it], COMPLEX_UNIT_DIP, 10f * factor)
            }
        }
        else -> Unit
    }
}
