package fr.cabas.core

import kotlin.math.abs

/** US-21 : glisser un produit vers la droite le coche, vers la gauche le remet à acheter. */
object Slide {
    const val THRESHOLD = 0.4f

    /** Un produit ne glisse que dans le sens qui le change. */
    fun limit(distance: Float, checked: Boolean): Float =
        if (checked) distance.coerceAtMost(0f) else distance.coerceAtLeast(0f)

    /** Vrai si le produit change quand le doigt se lève. */
    fun changes(distance: Float, width: Float): Boolean = width > 0 && abs(distance) >= width * THRESHOLD
}
