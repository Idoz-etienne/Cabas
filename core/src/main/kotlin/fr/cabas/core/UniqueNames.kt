package fr.cabas.core

sealed interface NameCheck {
    data class Valid(val name: String) : NameCheck
    data object Empty : NameCheck
    data class Taken(val existing: String) : NameCheck
}

/** US-01, US-03 et US-14 : un nom de magasin ou de catégorie n'est ni vide ni déjà pris. */
object UniqueNames {
    /** [others] : noms des autres, sans celui que l'on renomme. */
    fun check(raw: String, others: Collection<String>): NameCheck {
        val name = Names.clean(raw)
        if (name.isEmpty()) return NameCheck.Empty
        val key = Names.fold(name)
        val existing = others.firstOrNull { Names.fold(it) == key }
        return if (existing != null) NameCheck.Taken(existing) else NameCheck.Valid(name)
    }
}
