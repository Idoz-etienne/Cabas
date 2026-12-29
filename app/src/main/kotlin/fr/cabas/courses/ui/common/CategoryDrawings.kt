package fr.cabas.courses.ui.common

import androidx.annotation.StringRes
import fr.cabas.courses.R

/** Un dessin au trait, dans un carré de 24, et son nom pour la lecture d'écran. */
class CategoryDrawing(@param:StringRes val label: Int, val path: String)

/** US-14 : les 36 dessins au choix, dans l'ordre affiché. Les noms sont enregistrés en base : ne pas les changer. */
val CategoryDrawings: Map<String, CategoryDrawing> = mapOf(
    "pomme" to CategoryDrawing(
        R.string.icon_pomme,
        "M12 8c-2-1.6-6.5-1-6.5 4 0 4 2.5 7.5 4.7 7.5.8 0 1.2-.4 1.8-.4s1 .4 1.8.4c2.2 0 4.7-3.5" +
            " 4.7-7.5 0-5-4.5-5.6-6.5-4zM12 8c0-2 .8-3.6 2.8-4.2",
    ),
    "poulet" to CategoryDrawing(
        R.string.icon_poulet,
        "M15.5 7.7C14.2 6.6 12.5 6 10.7 6 6 6 3 9.7 3 14c0 2.8 1.7 4.5 4.5 4.5H15c3.2 0 5-1.9 5-4.5" +
            " 0-1.1-.3-2.1-.8-3M9 18.5c-1-3.7 1-6.5 4-6.5 1 0 1.9.3 2.6.9M14.8 12.2L19 7M17.3 5.6l3.3 2.7",
    ),
    "saucisson" to CategoryDrawing(
        R.string.icon_saucisson,
        "M5.8 14.2l8.4-8.4a2.8 2.8 0 0 1 4 4l-8.4 8.4a2.8 2.8 0 0 1-4-4zM18.2 5.8L20.5 3.5M5.8 18.2L3.5" +
            " 20.5M9.8 12l2.2 2.2M13 8.8l2.2 2.2",
    ),
    "poisson" to CategoryDrawing(
        R.string.icon_poisson,
        "M3 12c3-5.5 9.5-6.5 13.5-1.5L21 7v10l-4.5-3.5c-4 5-10.5 4-13.5-1.5zM8 11h.01",
    ),
    "fromage" to CategoryDrawing(
        R.string.icon_fromage,
        "M3.5 12.5L15.5 5c3 .6 5 3.5 5 7.5zM3.5 12.5v7h17v-7M9 16h.01M14.5 16.5h.01",
    ),
    "lait" to CategoryDrawing(
        R.string.icon_lait,
        "M9.5 3.5h5M10.3 3.5v4L7.5 11.5V19A1.5 1.5 0 0 0 9 20.5h6a1.5 1.5 0 0 0 1.5-1.5v-7.5l-2.8-4v-4" +
            "M7.5 14.5h9",
    ),
    "pain" to CategoryDrawing(
        R.string.icon_pain,
        "M4 10a4 4 0 0 1 4-4.5h8a4 4 0 0 1 4 4.5c0 1-.7 1.7-1.5 2V19h-13v-7C4.7 11.7 4 11 4 10zM10 10.5" +
            "v4M14 10.5v4",
    ),
    "bocal" to CategoryDrawing(
        R.string.icon_bocal,
        "M7.5 3.5h9V7h-9zM8 7C6.5 8 6 9 6 10.5V18.5A2 2 0 0 0 8 20.5h8a2 2 0 0 0 2-2v-8C18 9 17.5 8 16" +
            " 7M6 12h12M6 16.5h12",
    ),
    "verre" to CategoryDrawing(
        R.string.icon_verre,
        "M6.5 8h11l-1.3 12.5H7.8zM7 13h10M12.5 8L14 3.5h3.5",
    ),
    "flocon" to CategoryDrawing(
        R.string.icon_flocon,
        "M12 3.5v17M4.7 7.8l14.6 8.4M19.3 7.8L4.7 16.2M9.5 5l2.5 2.2L14.5 5M9.5 19l2.5-2.2 2.5 2.2",
    ),
    "savon" to CategoryDrawing(
        R.string.icon_savon,
        "M6 12.5h12a3 3 0 0 1 3 3v1.5a3 3 0 0 1-3 3H6a3 3 0 0 1-3-3v-1.5a3 3 0 0 1 3-3zM9 4.5a2.3 2.3 0" +
            " 1 0 0 4.6a2.3 2.3 0 1 0 0-4.6zM15.5 6.5a1.5 1.5 0 1 0 0 3a1.5 1.5 0 1 0 0-3z",
    ),
    "carotte" to CategoryDrawing(
        R.string.icon_carotte,
        "M10 9.5c2.5-1.5 6 2 4.5 4.5L4.5 20zM14 9.5L19 4.5M14.5 10.5l5.5-1.5M13 9L14.5 4M8.5 13.5l1.5" +
            " 1.5",
    ),
    "gateau" to CategoryDrawing(
        R.string.icon_gateau,
        "M5 11.5h14V20H5zM5 15.5c2.3 2 4.7-2 7 0s4.7-2 7 0M12 11.5V8M12 4.5v.01",
    ),
    "tasse" to CategoryDrawing(
        R.string.icon_tasse,
        "M5 9h11v6.5a4 4 0 0 1-4 4H9a4 4 0 0 1-4-4zM16 10.5h1.5a2.5 2.5 0 0 1 0 5H16M8.5 3.5V6M12.5 3.5" +
            "V6",
    ),
    "oeuf" to CategoryDrawing(
        R.string.icon_oeuf,
        "M12 3.5c3.5 0 6 5.5 6 9.5a6 6 0 0 1-12 0c0-4 2.5-9.5 6-9.5z",
    ),
    "plat" to CategoryDrawing(
        R.string.icon_plat,
        "M4 16.5a8 8 0 0 1 16 0zM3 19.5h18M12 8.5V6.5M10.8 6.5h2.4M7.5 14a5 5 0 0 1 2.8-2.7",
    ),
    "plante" to CategoryDrawing(
        R.string.icon_plante,
        "M12 20.5V11M12 13.5C7 13.5 4.5 10.5 4.5 6.5c4.5 0 7.5 2.5 7.5 7zM12 11c0-4 2.5-6.5 7.5-6.5 0" +
            " 4.5-3 6.5-7.5 6.5z",
    ),
    "patte" to CategoryDrawing(
        R.string.icon_patte,
        "M12 12c-2.5 0-5 3-5 5.5 0 2 2 2.5 5 1.5 3 1 5 .5 5-1.5 0-2.5-2.5-5.5-5-5.5zM5.5 10v1M9.8 6v1.5" +
            "M14.2 6v1.5M18.5 10v1",
    ),
    "biberon" to CategoryDrawing(
        R.string.icon_biberon,
        "M8.5 9.5h7V19a1.5 1.5 0 0 1-1.5 1.5h-4A1.5 1.5 0 0 1 8.5 19zM7.5 7h9v2.5h-9zM10.5 7c0-2 .3-3.5" +
            " 1.5-3.5S13.5 5 13.5 7M8.5 13h3M8.5 16.5h3",
    ),
    "croix" to CategoryDrawing(
        R.string.icon_croix,
        "M9.5 4h5v5.5H20v5h-5.5V20h-5v-5.5H4v-5h5.5z",
    ),
    "maison" to CategoryDrawing(
        R.string.icon_maison,
        "M4 11.5L12 4.5l8 7M6 10v10h12V10M10 20v-5.5h4V20",
    ),
    "marteau" to CategoryDrawing(
        R.string.icon_marteau,
        "M6 4.5h8.5c2 0 3.5 1 4.5 3h-4.5V10H6zM9 10v10.5h3.5V10",
    ),
    "rouleau" to CategoryDrawing(
        R.string.icon_rouleau,
        "M4.5 4.5h12v5h-12zM16.5 7H20v5.5h-8V15M10.5 15h3v5.5h-3z",
    ),
    "scie" to CategoryDrawing(
        R.string.icon_scie,
        "M3 14l11-6v9l-1.8-1.6L10.4 17l-1.8-1.6L6.8 17 5 15.4 3 17zM14 8h4.5A2.5 2.5 0 0 1 21 10.5" +
            "v4a2.5 2.5 0 0 1-2.5 2.5H14M17.5 11v3",
    ),
    "cle" to CategoryDrawing(
        R.string.icon_cle,
        "M9 3.5V8h6V3.5a5.5 5.5 0 0 1-1 9.5v6.5a2 2 0 0 1-4 0V13a5.5 5.5 0 0 1-1-9.5z",
    ),
    "engrenage" to CategoryDrawing(
        R.string.icon_engrenage,
        "M10.46 5.58L10.73 3.09L13.27 3.09L13.54 5.58L15.45 6.37L17.4 4.8L19.2 6.6L17.63 8.55L18.42" +
            " 10.46L20.91 10.73L20.91 13.27L18.42 13.54L17.63 15.45L19.2 17.4L17.4 19.2L15.45 17.63L13.54" +
            " 18.42L13.27 20.91L10.73 20.91L10.46 18.42L8.55 17.63L6.6 19.2L4.8 17.4L6.37 15.45L5.58 13.54" +
            "L3.09 13.27L3.09 10.73L5.58 10.46L6.37 8.55L4.8 6.6L6.6 4.8L8.55 6.37zM12 9.2a2.8 2.8 0 1 0 0" +
            " 5.6a2.8 2.8 0 1 0 0-5.6z",
    ),
    "ecrou" to CategoryDrawing(
        R.string.icon_ecrou,
        "M12 3l7.8 4.5v9L12 21l-7.8-4.5v-9zM12 8.5a3.5 3.5 0 1 0 0 7a3.5 3.5 0 1 0 0-7z",
    ),
    "ampoule" to CategoryDrawing(
        R.string.icon_ampoule,
        "M9 16c0-1.8-3-3-3-6.5a6 6 0 0 1 12 0c0 3.5-3 4.7-3 6.5zM9.5 18.5h5M10.5 21h3",
    ),
    "prise" to CategoryDrawing(
        R.string.icon_prise,
        "M6.5 8.5h11V12a5.5 5.5 0 0 1-11 0zM9.5 8.5v-5M14.5 8.5v-5M12 17.5V21",
    ),
    "eclair" to CategoryDrawing(
        R.string.icon_eclair,
        "M13.5 3l-8 10.5H11L10 21l8.5-11h-6z",
    ),
    "voiture" to CategoryDrawing(
        R.string.icon_voiture,
        "M4 16.5v-4l2-5c.3-.7.8-1 1.5-1h9c.7 0 1.2.3 1.5 1l2 5v4zM4 12h16M6 16.5V19M18 16.5V19M7.5 14.3" +
            "h.01M16.5 14.3h.01",
    ),
    "velo" to CategoryDrawing(
        R.string.icon_velo,
        "M6 12.5a3.5 3.5 0 1 0 0 7a3.5 3.5 0 1 0 0-7zM18 12.5a3.5 3.5 0 1 0 0 7a3.5 3.5 0 1 0 0-7zM6 16" +
            "l3.5-6.5h6L18 16M9.5 9.5l2.5 6.5 3.5-6.5L14.8 6.5h2.7M8 7h3M9.5 9.5L8.8 7",
    ),
    "haltere" to CategoryDrawing(
        R.string.icon_haltere,
        "M7 6v12M17 6v12M3.5 9v6M20.5 9v6M7 12h10",
    ),
    "ballon" to CategoryDrawing(
        R.string.icon_ballon,
        "M12 3.2a8.8 8.8 0 1 0 0 17.6a8.8 8.8 0 1 0 0-17.6zM12 8.6L15.23 10.95L14 14.75L10 14.75L8.77" +
            " 10.95zM12 8.6L12 3.2M15.23 10.95L20.37 9.28M14 14.75L17.17 19.12M10 14.75L6.83 19.12M8.77" +
            " 10.95L3.63 9.28",
    ),
    "tshirt" to CategoryDrawing(
        R.string.icon_tshirt,
        "M8.5 4L3 7.5l2 4 2.5-1.2V20h9v-9.7l2.5 1.2 2-4L15.5 4a3.5 3.5 0 0 1-7 0z",
    ),
    "crayon" to CategoryDrawing(
        R.string.icon_crayon,
        "M4 20l1.2-4.8L16 4.4a2.2 2.2 0 0 1 3.1 0l.5.5a2.2 2.2 0 0 1 0 3.1L8.8 18.8zM13.8 6.6l3.6 3.6" +
            "M5.2 15.2l3.6 3.6",
    ),
)
