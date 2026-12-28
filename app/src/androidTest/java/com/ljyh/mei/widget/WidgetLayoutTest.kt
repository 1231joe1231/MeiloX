package com.ljyh.mei.widget

import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Rect
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.RemoteViews
import android.widget.TextView
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.ljyh.mei.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import kotlin.math.abs
import kotlin.math.roundToInt

@RunWith(AndroidJUnit4::class)
class WidgetLayoutTest {
    @Test
    fun configuredCoversAndLabelsFitSmallHosts() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val app = instrumentation.targetContext
        val art = Bitmap.createBitmap(144, 144, Bitmap.Config.ARGB_8888)
        val title = "长标题 Long title ".repeat(6)
        instrumentation.runOnMainSync {
            for (scale in listOf(1f, 1.3f)) {
                val context = app.createConfigurationContext(Configuration().apply { fontScale = scale })
                val density = context.resources.displayMetrics.density
                fun measure(layout: Int, width: Int, height: Int, count: Int = 0) {
                    val views = RemoteViews(context.packageName, layout)
                    val covers = listOf(R.id.widget_apple_cover_1, R.id.widget_apple_cover_2, R.id.widget_apple_cover_3,
                        R.id.widget_apple_cover_4, R.id.widget_apple_cover_5, R.id.widget_apple_cover_6)
                    val labels = listOf(R.id.widget_apple_title_1, R.id.widget_apple_title_2, R.id.widget_apple_title_3,
                        R.id.widget_apple_title_4, R.id.widget_apple_title_5, R.id.widget_apple_title_6)
                    val images = if (count == 0) listOf(R.id.widget_artwork) else covers.take(count)
                    val texts = if (count == 0) listOf(R.id.widget_title, R.id.widget_subtitle) else labels.take(count)
                    val square = AppleMusicWidgetViews(context).squareArtwork(art)
                    images.forEach { views.setImageViewBitmap(it, square) }
                    texts.forEach { views.setTextViewText(it, title) }
                    val root = views.apply(context, FrameLayout(context)) as ViewGroup
                    fun exact(dp: Int) = View.MeasureSpec.makeMeasureSpec((dp * density).roundToInt(), View.MeasureSpec.EXACTLY)
                    root.measure(exact(width), exact(height))
                    root.layout(0, 0, root.measuredWidth, root.measuredHeight)
                    fun bounds(id: Int): Rect {
                        val child = root.findViewById<View>(id)
                        val area = Rect(0, 0, child.width, child.height)
                        root.offsetDescendantRectToMyCoords(child, area)
                        assertTrue(Rect(0, 0, root.width, root.height).contains(area))
                        return area
                    }
                    for (id in images) {
                        val cover = bounds(id)
                        assertTrue(cover.width() > 0 && abs(cover.width() - cover.height()) <= 1)
                        for (label in texts) assertFalse(Rect.intersects(cover, bounds(label)))
                    }
                    if (count == 0) {
                        val loaded = bounds(R.id.widget_artwork)
                        root.findViewById<android.widget.ImageView>(R.id.widget_artwork)
                            .setImageResource(R.mipmap.ic_launcher)
                        root.measure(exact(width), exact(height))
                        root.layout(0, 0, root.measuredWidth, root.measuredHeight)
                        assertEquals(bounds(R.id.widget_artwork), loaded)
                    }
                    for (id in texts) {
                        val label = root.findViewById<TextView>(id)
                        assertTrue(label.height >= label.layout.height)
                    }
                }
                measure(R.layout.widget_ncm_feature, 110, 110)
                measure(R.layout.widget_ncm_feature_wide, 280, 120)
                measure(R.layout.widget_ncm_feature_wide, 280, 260)
                measure(R.layout.widget_apple_pins, 206, 116, 4)
                measure(R.layout.widget_apple_pins_large, 240, 240, 6)
            }
        }
    }
}
