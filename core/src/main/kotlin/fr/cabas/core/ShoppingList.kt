package fr.cabas.core

/** Un produit noté dans la liste d'un magasin. */
data class ListItem(
    val id: Long,
    val key: String,
    val name: String,
    val quantity: String,
    /** Place parmi les produits à acheter. Elle ne change pas quand on coche. */
    val position: Long,
    val checkedAt: Long?,
) {
    val checked: Boolean get() = checkedAt != null
}

/** Ce que devient un produit saisi dans la barre d'ajout. */
sealed interface AddDecision {
    data object Blank : AddDecision

    /** Déjà à acheter : on le signale, sans doublon et sans rien changer. */
    data class AlreadyToBuy(val item: ListItem) : AddDecision

    /** Il était coché : il redevient à acheter, avec la nouvelle quantité, même vide. */
    data class BackToBuy(val item: ListItem, val quantity: String) : AddDecision

    data class New(val key: String, val name: String, val quantity: String) : AddDecision
}

object ShoppingList {
    /**
     * US-05 : les produits à acheter gardent leur place, les cochés suivent, le dernier coché en dernier.
     * [settling] : produits qui viennent d'être cochés et qui ne bougent pas encore.
     */
    fun order(items: List<ListItem>, settling: Set<Long> = emptySet()): List<ListItem> {
        val (down, up) = items.partition { it.checked && it.id !in settling }
        return up.sortedWith(compareBy({ it.position }, { it.id })) +
            down.sortedWith(compareBy({ it.checkedAt }, { it.id }))
    }

    /** Toujours après les autres cochés, même si l'heure du téléphone a reculé. */
    fun nextCheckedAt(items: List<ListItem>, clock: Clock): Long =
        maxOf(clock.now(), (items.mapNotNull { it.checkedAt }.maxOrNull() ?: 0L) + 1)

    fun nextPosition(items: List<ListItem>): Long = (items.maxOfOrNull { it.position } ?: 0L) + 1

    /** US-04 */
    fun decideAdd(items: List<ListItem>, rawName: String, rawQuantity: String): AddDecision {
        val name = Names.clean(rawName)
        if (name.isEmpty()) return AddDecision.Blank
        val key = ProductKey.of(name)
        val quantity = rawQuantity.trim()
        val existing = items.firstOrNull { it.key == key }
        return when {
            existing == null -> AddDecision.New(key, name, quantity)
            existing.checked -> AddDecision.BackToBuy(existing, quantity)
            else -> AddDecision.AlreadyToBuy(existing)
        }
    }

    /** US-06 : un produit renommé ne peut pas en doubler un autre de la même liste. */
    fun checkRename(items: List<ListItem>, id: Long, rawName: String): NameCheck {
        val name = Names.clean(rawName)
        if (name.isEmpty()) return NameCheck.Empty
        val key = ProductKey.of(name)
        val other = items.firstOrNull { it.id != id && it.key == key }
        return if (other != null) NameCheck.Taken(other.name) else NameCheck.Valid(name)
    }
}
