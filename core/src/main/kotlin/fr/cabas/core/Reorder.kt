package fr.cabas.core

/** US-23 : déplacement à la main dans une liste ordonnée. */
object Reorder {
    /** Place [moved] juste après [after], ou en tête si [after] est vide. */
    fun <T> move(order: List<T>, moved: T, after: T?): List<T> {
        if (moved == after || moved !in order) return order
        val others = order - moved
        val index = if (after == null) 0 else others.indexOf(after) + 1
        return others.take(index) + moved + others.drop(index)
    }

    /**
     * L'ordre à montrer : celui que la personne a [chosen], même si [saved] est en retard d'un enregistrement.
     * Les nouveaux éléments vont à la fin, ceux qui n'existent plus disparaissent.
     */
    fun <T> show(saved: List<T>, chosen: List<T>?): List<T> =
        if (chosen == null) saved else chosen.filter { it in saved } + (saved - chosen.toSet())
}
