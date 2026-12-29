package fr.cabas.core

import org.junit.Assert.assertEquals
import org.junit.Test

class UniqueNamesTest {
    @Test
    fun `US-01 un nom vide est refuse`() {
        assertEquals(NameCheck.Empty, UniqueNames.check("", emptyList()))
        assertEquals(NameCheck.Empty, UniqueNames.check("  \u00A0 ", emptyList()))
    }

    @Test
    fun `US-01 un nom deja pris est refuse sans tenir compte des accents ni des majuscules`() {
        assertEquals(NameCheck.Taken("Marché"), UniqueNames.check(" marche ", listOf("Leclerc", "Marché")))
    }

    @Test
    fun `US-01 un nom valide est nettoye`() {
        assertEquals(NameCheck.Valid("Super U"), UniqueNames.check("  super   U ", listOf("Leclerc")))
        assertEquals(NameCheck.Valid("Épicerie"), UniqueNames.check("épicerie", emptyList()))
    }

    @Test
    fun `US-03 renommer en changeant seulement un accent est permis`() {
        assertEquals(NameCheck.Valid("Marché"), UniqueNames.check("Marché", listOf("Leclerc")))
    }
}
