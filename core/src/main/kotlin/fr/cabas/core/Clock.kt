package fr.cabas.core

/** Horloge injectable, pour que les règles se testent sans attendre. */
fun interface Clock {
    fun now(): Long

    companion object {
        val System = Clock { java.lang.System.currentTimeMillis() }
    }
}
