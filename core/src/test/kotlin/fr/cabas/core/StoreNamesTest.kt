package fr.cabas.core

import org.junit.Assert.assertEquals
import org.junit.Test

class StoreNamesTest {
    @Test
    fun `US-01 un nom vide est refuse`() {
        assertEquals(NameCheck.Empty, StoreNames.check("", emptyList()))
        assertEquals(NameCheck.Empty, StoreNames.check("  \u00A0 ", emptyList()))
    }

    @Test
    fun `US-01 un nom deja pris est refuse sans tenir compte des accents ni des majuscules`() {
        assertEquals(NameCheck.Taken("Marché"), StoreNames.check(" marche ", listOf("Leclerc", "Marché")))
    }

    @Test
    fun `US-01 un nom valide est nettoye`() {
        assertEquals(NameCheck.Valid("Super U"), StoreNames.check("  super   U ", listOf("Leclerc")))
        assertEquals(NameCheck.Valid("Épicerie"), StoreNames.check("épicerie", emptyList()))
    }

    @Test
    fun `US-03 renommer en changeant seulement un accent est permis`() {
        assertEquals(NameCheck.Valid("Marché"), StoreNames.check("Marché", listOf("Leclerc")))
    }
}
