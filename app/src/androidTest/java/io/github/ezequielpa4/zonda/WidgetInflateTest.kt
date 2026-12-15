package io.github.ezequielpa4.zonda

import android.widget.FrameLayout
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import io.github.ezequielpa4.zonda.widget.ZondaWidgetProvider
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith

/** Comprueba en un dispositivo real o emulado que la vista del widget se infla sin errores. */
@RunWith(AndroidJUnit4::class)
class WidgetInflateTest {
    @Test
    fun widgetViewInflates() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val views = ZondaWidgetProvider.build(context)
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            val view = views.apply(context, FrameLayout(context))
            assertNotNull(view.findViewById(R.id.clock))
        }
    }
}
