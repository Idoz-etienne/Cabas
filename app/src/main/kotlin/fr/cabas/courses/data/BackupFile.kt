package fr.cabas.courses.data

import fr.cabas.core.Catalogue
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** Tout ce que contient l'app, sans rien de propre à la base : les identifiants ne servent que dans le fichier. */
data class Backup(
    val theme: String?,
    /** Vide avant le format 4. */
    val decor: Boolean?,
    /** Vide avant le format 3. */
    val ways: CheckWays?,
    val categories: List<BackupCategory>,
    val products: List<BackupProduct>,
    val stores: List<BackupStore>,
)

/** Dans l'ordre des listes. */
data class BackupCategory(val id: Long, val name: String, val icon: String, val color: String, val provided: Boolean)

data class BackupProduct(val name: String, val category: Long?, val lastUsedAt: Long, val forgotten: Boolean)

data class BackupStore(val name: String, val items: List<BackupItem>)

/** Dans l'ordre d'ajout. */
data class BackupItem(val name: String, val quantity: String, val checkedAt: Long?)

sealed interface BackupReading {
    data class Valid(val backup: Backup) : BackupReading

    /** Fichier d'une version plus récente de l'app : le lire à moitié perdrait des données. */
    data object TooRecent : BackupReading

    data object Unreadable : BackupReading
}

/**
 * US-16 et US-17 : format du fichier exporté. Les fichiers déjà exportés doivent rester lisibles :
 * toute évolution augmente [FORMAT], et [read] continue d'accepter tous les formats précédents.
 *
 * Format 2 (0.6.0) : « origine » pour une catégorie fournie avec l'app, « oublie » pour un produit oublié.
 * Format 3 (0.10.0) : « toucher » et « glisser », les façons de cocher.
 * Format 4 (1.1.0) : « decor », les écrans colorés.
 */
object BackupFile {
    const val FORMAT = 4
    private const val APP = "cabas"
    private val providedNames = Catalogue.categories.map { it.name }.toSet()

    fun write(backup: Backup, appVersion: String): String = JSONObject()
        .put("app", APP)
        .put("format", FORMAT)
        .put("version", appVersion)
        .put(
            "reglages",
            JSONObject().putOpt("theme", backup.theme).putOpt("decor", backup.decor)
                .putOpt("toucher", backup.ways?.touch).putOpt("glisser", backup.ways?.slide),
        )
        .put(
            "categories",
            array(backup.categories) {
                JSONObject().put("id", it.id).put("nom", it.name).put("icone", it.icon).put("couleur", it.color)
                    .put("origine", it.provided)
            },
        )
        .put(
            "produits",
            array(backup.products) {
                JSONObject().put("nom", it.name).putOpt("categorie", it.category).put("saisi", it.lastUsedAt)
                    .apply { if (it.forgotten) put("oublie", true) }
            },
        )
        .put(
            "magasins",
            array(backup.stores) { store ->
                JSONObject().put("nom", store.name).put(
                    "liste",
                    array(store.items) {
                        JSONObject().put("nom", it.name).put("quantite", it.quantity).putOpt("coche", it.checkedAt)
                    },
                )
            },
        )
        .toString(1)

    fun read(text: String): BackupReading = try {
        // Certains éditeurs de texte ajoutent une marque invisible au début du fichier.
        val root = JSONObject(text.removePrefix("\uFEFF"))
        when {
            root.getString("app") != APP || root.getInt("format") < 1 -> BackupReading.Unreadable
            root.getInt("format") > FORMAT -> BackupReading.TooRecent
            else -> BackupReading.Valid(backup(root))
        }
    } catch (_: JSONException) {
        BackupReading.Unreadable
    }

    private fun backup(root: JSONObject) = Backup(
        theme = root.getJSONObject("reglages").optString("theme").ifEmpty { null },
        decor = root.getJSONObject("reglages").takeIf { it.has("decor") }?.getBoolean("decor"),
        ways = root.getJSONObject("reglages").takeIf { it.has("toucher") }
            ?.let { CheckWays(it.getBoolean("toucher"), it.getBoolean("glisser")) }?.takeIf { it.usable },
        categories = root.getJSONArray("categories").objects {
            // Au format 1, rien ne le dit : c'est le nom qui fait foi, on ne pouvait pas encore le changer.
            val provided = if (root.getInt("format") == 1) it.name() in providedNames else it.getBoolean("origine")
            BackupCategory(it.getLong("id"), it.name(), it.getString("icone"), it.getString("couleur"), provided)
        },
        products = root.getJSONArray("produits").objects {
            BackupProduct(it.name(), it.longOrNull("categorie"), it.getLong("saisi"), it.optBoolean("oublie"))
        },
        stores = root.getJSONArray("magasins").objects { store ->
            BackupStore(
                store.name(),
                store.getJSONArray("liste").objects {
                    BackupItem(it.name(), it.getString("quantite"), it.longOrNull("coche"))
                },
            )
        },
    )

    private fun <T> array(values: List<T>, transform: (T) -> JSONObject) =
        JSONArray().apply { values.forEach { put(transform(it)) } }

    private fun <T> JSONArray.objects(transform: (JSONObject) -> T) = (0 until length()).map { transform(getJSONObject(it)) }

    private fun JSONObject.name(): String =
        getString("nom").also { if (it.isBlank()) throw JSONException("nom vide") }

    private fun JSONObject.longOrNull(name: String): Long? = if (has(name)) getLong(name) else null
}
