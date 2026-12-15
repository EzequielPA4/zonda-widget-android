package io.github.ezequielpa4.zonda.data

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** La lista que viene en la app: búsqueda mientras se escribe y lugar más cercano sin internet. */
@RunWith(AndroidJUnit4::class)
@Config(sdk = [34])
class LocalitiesTest {
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @Test fun searchFiltersAsYouType() {
        val a = Localities.search(ctx, "alta gr")
        assertEquals("Alta Gracia", a.first().name)
        assertEquals("Córdoba", a.first().admin)
        // Sin tildes y en minúsculas también encuentra.
        assertTrue(Localities.search(ctx, "rio cuarto").any { it.name == "Río Cuarto" })
        // Más letras, menos resultados.
        assertTrue(Localities.search(ctx, "san").size >= Localities.search(ctx, "san ma").size)
        assertTrue(Localities.search(ctx, "c").isEmpty())
    }

    @Test fun nearestPlaceName() {
        assertEquals("Córdoba", Localities.nearest(ctx, -31.41, -64.18)?.name)
        assertEquals("Alta Gracia", Localities.nearest(ctx, -31.65, -64.43)?.name)
    }
}
