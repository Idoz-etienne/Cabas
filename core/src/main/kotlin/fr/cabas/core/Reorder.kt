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
}
