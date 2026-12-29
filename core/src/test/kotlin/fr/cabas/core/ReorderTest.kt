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
}
