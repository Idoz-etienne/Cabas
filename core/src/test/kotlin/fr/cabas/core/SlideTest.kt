package fr.cabas.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SlideTest {
    @Test
    fun `US-21 le produit change a partir de 40 pour cent de la largeur`() {
        assertFalse(Slide.changes(39.9f, 100f))
        assertTrue(Slide.changes(40f, 100f))
        assertTrue(Slide.changes(-40f, 100f))
        assertFalse(Slide.changes(0f, 0f))
    }

    @Test
    fun `US-21 a droite pour cocher, a gauche pour remettre a acheter`() {
        assertEquals(30f, Slide.limit(30f, checked = false))
        assertEquals(0f, Slide.limit(-30f, checked = false))
        assertEquals(-30f, Slide.limit(-30f, checked = true))
        assertEquals(0f, Slide.limit(30f, checked = true))
    }
}
