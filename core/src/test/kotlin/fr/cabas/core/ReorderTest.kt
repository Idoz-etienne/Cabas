package fr.cabas.core

import org.junit.Assert.assertEquals
import org.junit.Test

class ReorderTest {
    private val order = listOf("a", "b", "c", "d")

    @Test
    fun `US-23 deplacer vers le haut, vers le bas et en tete`() {
        assertEquals(listOf("a", "d", "b", "c"), Reorder.move(order, "d", after = "a"))
        assertEquals(listOf("b", "c", "a", "d"), Reorder.move(order, "a", after = "c"))
        assertEquals(listOf("c", "a", "b", "d"), Reorder.move(order, "c", after = null))
    }

    @Test
    fun `US-23 reposer a la meme place ne change rien`() {
        assertEquals(order, Reorder.move(order, "b", after = "a"))
        assertEquals(order, Reorder.move(order, "b", after = "b"))
        assertEquals(order, Reorder.move(order, "a", after = null))
        assertEquals(order, Reorder.move(order, "x", after = "a"))
    }

    @Test
    fun `US-18 et US-23 l'ordre choisi reste affiche pendant l'enregistrement`() {
        assertEquals(order, Reorder.show(order, null))
        assertEquals(listOf("d", "a", "b", "c"), Reorder.show(order, listOf("d", "a", "b", "c")))
        assertEquals(listOf("d", "a", "c", "e"), Reorder.show(listOf("a", "c", "d", "e"), listOf("d", "a", "b", "c")))
    }
}
