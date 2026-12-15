package io.github.ezequielpa4.zonda

import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.ezequielpa4.zonda.widget.WidgetRenderer
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** En un dispositivo real o emulado: los cinco diseños se inflan y muestran el lugar. */
@RunWith(AndroidJUnit4::class)
class WidgetInflateTest {
    @Test
    fun everyLayoutInflatesAndShowsThePlace() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val all = WidgetRenderer.sized(context, 0)
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            all.forEach { (size, views) ->
                val root = views.apply(context, FrameLayout(context))
                assertNotNull("reloj en $size", root.findViewById<View>(R.id.clock))
                val place = root.findViewById<TextView>(R.id.place_line)
                assertTrue("lugar en $size", place.text.contains("Córdoba"))
                assertTrue(root is ViewGroup)
            }
        }
    }
}
