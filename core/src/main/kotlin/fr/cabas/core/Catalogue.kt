package fr.cabas.core

/** Une catégorie fournie au premier lancement. [icon] et [color] sont des noms, dessinés par l'interface. */
data class ProvidedCategory(val name: String, val icon: String, val color: String, val products: List<String>)

/**
 * US-09 : catégories et produits fournis, validés avec l'utilisateur, dans l'ordre de départ (US-10).
 * Copiés une seule fois dans la base. Les corriger ici ne change rien sur un téléphone déjà installé.
 */
object Catalogue {
    val categories: List<ProvidedCategory> = listOf(
        category(
            "Boissons", "verre", "aqua",
            """
            Coca, eau, eau gazeuse, eau plate, jus d’orange, jus de fruits, jus de pomme, jus de tomate, limonade,
            Orangina, Perrier, sirop, soda, thé glacé, bière, champagne, cidre, pastis, porto, rhum, rosé, vin, vin
            blanc, vin rouge, whisky, Badoit, Contrex, eau aromatisée, Evian, Hépar, Quézac, Vichy, Vittel, Volvic,
            Coca Zéro, grenadine, Ice Tea, jus d’ananas, jus de pamplemousse, jus de raisin, jus multivitaminé,
            nectar d’abricot, Oasis, Pepsi, Schweppes, sirop de menthe, smoothie, armagnac, bière blonde, bière
            brune, bière sans alcool, calvados, cognac, crémant, crème de cassis, gin, kir, liqueur, martini,
            mousseux, muscat, prosecco, Ricard, sangria, vin cuit, vodka
            """,
        ),
        category(
            "Épicerie", "bocal", "peche",
            """
            blé, boulgour, coquillettes, lentilles, nouilles, pâtes, pois chiches, purée, quinoa, riz, semoule,
            spaghettis, cassoulet, cornichons, cœurs de palmier, haricots blancs, haricots rouges, maïs, olives,
            raviolis, sauce tomate, concentré de tomates, soupe, tomates pelées, bouillon cube, curry, épices,
            herbes de Provence, huile, huile d’olive, huile de tournesol, ketchup, mayonnaise, moutarde, poivre,
            sauce soja, sel, vinaigre, vinaigrette, biscottes, café, café en grains, café moulu, dosettes de café,
            céréales, chicorée, chocolat en poudre, confiture, infusion, miel, muesli, Nutella, thé, tisane,
            chocolat pâtissier, farine, levure, maïzena, sucre, sucre en poudre, sucre glace, sucre vanillé,
            biscuits, bonbons, chewing-gum, chocolat, compote, gâteaux secs, madeleines, amandes, cacahuètes, chips,
            crackers, gâteaux apéritif, noisettes, noix, pistaches, pruneaux, raisins secs, pâte à pizza, pâte
            brisée, pâte feuilletée, pâte sablée, cannellonis, farfalles, flageolets, fusillis, gnocchis, haricots
            secs, linguines, macaronis, penne, plaques de lasagnes, polenta, pois cassés, riz basmati, riz complet,
            riz rond, tagliatelles, vermicelles, ananas en boîte, asperges en bocal, câpres, champignons en boîte,
            coulis de tomates, fruits au sirop, haricots verts en boîte, lait de coco, maquereaux en boîte, petits
            pois carottes, petits pois en boîte, piquillos, pulpe de tomates, ratatouille, sardines à l’huile, soupe
            en brique, thon en boîte, tomates séchées, ail en poudre, bouillon de légumes, bouillon de volaille,
            cannelle, cumin, fleur de sel, fond de veau, gros sel, huile de colza, huile de noix, muscade, paprika,
            pesto, piment d’Espelette, sauce barbecue, sauce béarnaise, sauce bolognaise, sauce burger, Tabasco,
            vinaigre balsamique, vinaigre de cidre, beurre de cacahuète, café décaféiné, capsules de café, confiture
            d’abricots, confiture de fraises, flocons d’avoine, gelée de groseilles, pain grillé, pâte à tartiner,
            Ricoré, thé vert, verveine, arôme vanille, bicarbonate, cacao, cassonade, colorant alimentaire, crème de
            marrons, édulcorant, feuilles de brick, fructose, gélatine, levure de boulanger, noix de coco râpée,
            pépites de chocolat, poudre d’amandes, préparation pour gâteau, sucre en morceaux, sucre roux, barres de
            céréales, biscuits à la cuillère, caramels, chocolat au lait, chocolat noir, galettes bretonnes,
            galettes de riz, gaufrettes, palets bretons, pastilles à la menthe, petits-beurre, réglisse, sablés,
            spéculoos, abricots secs, bretzels, dattes, figues sèches, fruits secs, graines de courge, graines de
            tournesol, noix de cajou, noix de pécan, pignons de pin, pop-corn, Tuc
            """,
        ),
        category(
            "Hygiène et entretien", "savon", "lavande",
            """
            après-shampoing, brosse à dents, coton, cotons-tiges, crème pour les mains, dentifrice, déodorant, fil
            dentaire, gel douche, lames de rasoir, mousse à raser, mouchoirs, rasoirs, savon, serviettes
            hygiéniques, shampoing, essuie-tout, Sopalin, papier toilette, PQ, serviettes en papier, papier
            aluminium, papier cuisson, film étirable, sacs congélation, sacs poubelle, balai, désodorisant,
            détartrant, éponges, eau de Javel, gants de ménage, liquide vaisselle, nettoyant sol, nettoyant vitres,
            pastilles lave-vaisselle, produit WC, sel lave-vaisselle, liquide de rinçage, serpillière, adoucissant,
            assouplissant, détachant, lessive, allumettes, ampoules, bougies, piles, après-rasage, bain de bouche,
            bain moussant, brosse à cheveux, brossettes interdentaires, crème de jour, crème hydratante, crème
            solaire, démaquillant, disques de coton, eau de Cologne, eau micellaire, gel coiffant, gel
            hydroalcoolique, gel pour les mains, laque, lingettes, nettoyant pour dentier, protège-slips, savon de
            Marseille, savon liquide, stick à lèvres, talc, tampons, boîtes de conservation, filtres à café,
            mouchoirs en papier, nappe en papier, sacs aspirateur, anticalcaire, balai-brosse, bloc WC, chiffons,
            cire pour meubles, cristaux de soude, débouche-évier, dégraissant, désinfectant, éponge grattoir,
            essuie-vitres, insecticide, lavettes, lingettes ménagères, microfibres, nettoyant four, nettoyant salle
            de bains, pelle et balayette, pierre blanche, poudre à récurer, seau, vinaigre blanc, vinaigre ménager,
            antimites, lessive en capsules, lessive en poudre, lessive liquide, lingettes décolorantes, pinces à
            linge, briquet, colle, cure-dents, pailles, ruban adhésif
            """,
        ),
        category(
            "Pharmacie", "croix", "aqua",
            """
            Advil, aspirine, Dafalgan, Doliprane, Efferalgan, Gaviscon, ibuprofène, Imodium, laxatif, Maalox,
            médicaments, Nurofen, ordonnance, paracétamol, probiotiques, Rennie, Smecta, Spasfon, baume du tigre,
            eau de mer, Fervex, Humex, inhalation, pastilles pour la gorge, sirop pour la toux, spray nasal, spray
            pour la gorge, Strepsils, Vicks, compléments alimentaires, Euphytose, fer, homéopathie, huiles
            essentielles, magnésium, mélatonine, vitamine C, vitamine D, vitamines, alcool à 70°, bandes, Bétadine,
            Cicaderma, Coalgan, compresses, désinfectant pour plaies, eau oxygénée, pansements, pansements ampoules,
            sparadrap, strips, arnica, Biafine, coricide, crème anti-démangeaisons, crème cicatrisante, crème pour
            les pieds, gel anti-inflammatoire, pommade, vaseline, Voltarène, bouchons d’oreilles, collyre, fixateur
            dentaire, gouttes pour les yeux, piles auditives, sérum physiologique, solution pour lentilles, spray
            pour les oreilles, attelle, bandelettes de glycémie, bas de contention, bouillotte, ceinture lombaire,
            chevillère, genouillère, lancettes, masques, pilulier, semelles, seringues, tensiomètre, tests Covid,
            thermomètre, anti-moustiques, anti-poux, lubrifiant, préservatifs, protections urinaires, tire-tique
            """,
        ),
        category(
            "Fruits et légumes", "pomme", "vert",
            """
            ail, artichaut, asperges, aubergine, avocat, betterave, blettes, brocoli, carottes, céleri, champignons,
            chou, chou-fleur, choux de Bruxelles, concombre, courge, courgettes, échalotes, endives, épinards,
            fenouil, haricots verts, navets, oignons, panais, patate douce, petits pois, poireaux, poivrons, pommes
            de terre, potiron, potimarron, radis, tomates, tomates cerises, salade, laitue, mâche, roquette,
            basilic, ciboulette, coriandre, menthe, persil, gingembre, abricots, ananas, bananes, cerises, citron,
            citron vert, clémentines, figues, fraises, framboises, kiwis, mangue, melon, mirabelles, myrtilles,
            nectarines, oranges, pamplemousse, pastèque, pêches, poires, pommes, prunes, raisin, rhubarbe, artichaut
            poivrade, asperges blanches, asperges vertes, betterave cuite, brocolini, butternut, cardons, carottes
            fanes, céleri branche, céleri-rave, chou chinois, chou frisé, chou kale, chou pointu, chou romanesco,
            chou rouge, chou vert, chou-rave, choucroute crue, cornichons frais, courge musquée, courge spaghetti,
            courgettes jaunes, courgettes rondes, crosnes, échalions, fèves, germes de soja, haricots beurre,
            haricots coco, haricots plats, légumes, légumes pour soupe, maïs frais, navets boule d’or, oignons
            blancs, oignons nouveaux, oignons rouges, pak choï, pâtisson, petites carottes, piment, pois gourmands,
            poivron jaune, poivron rouge, poivron vert, radis noir, radis rose, rutabaga, salsifis, tétragone,
            topinambours, pommes de terre à chair ferme, pommes de terre Agata, pommes de terre Bintje, pommes de
            terre Charlotte, pommes de terre grenaille, pommes de terre Monalisa, pommes de terre ratte, vitelottes,
            tomates anciennes, tomates cœur de bœuf, tomates grappe, tomates noires de Crimée, tomates olivettes,
            cèpes, champignons de Paris, chanterelles, girolles, morilles, pleurotes, shiitakés, trompettes de la
            mort, truffe, batavia, chicorée frisée, cresson, feuille de chêne, frisée, iceberg, mesclun, pissenlit,
            pourpier, pousses d’épinards, romaine, scarole, sucrine, trévise, aneth, bouquet garni, cerfeuil,
            citronnelle, estragon, laurier, livèche, marjolaine, origan frais, oseille, persil frisé, persil plat,
            persil racine, romarin, sauge, thym, verveine fraîche, bergamote, bigarreaux, brugnons, cassis, cerises
            burlat, châtaignes, clémentines de Corse, coing, fraises gariguette, fraises Mara des bois, fruit de la
            passion, fruits, grenade, groseilles, kaki, litchis, mandarines, melon charentais, mûres, nèfles, noix
            de coco, oranges à jus, oranges sanguines, papaye, pêches blanches, pêches jaunes, pêches plates,
            physalis, pomelo, prunes d’Ente, quetsches, reines-claudes, pommes Boskoop, pommes Canada, pommes Gala,
            pommes golden, pommes Granny Smith, pommes Pink Lady, pommes reinettes, poires Comice, poires
            Conférence, poires Williams, raisin blanc, raisin chasselas, raisin muscat, raisin noir
            """,
        ),
        category(
            "Boulangerie", "pain", "sable",
            """
            baguette, brioche, burger buns, pain, pain complet, pain de campagne, pain de mie, pains au lait,
            chausson aux pommes, croissants, éclair, galette des rois, gâteau, pain au chocolat, pain aux raisins,
            tarte, tarte aux pommes, bagel, baguette tradition, couronne, croûtons, ficelle, focaccia, fougasse,
            naan, pain au levain, pain aux céréales, pain aux noix, pain d’épices, pain de seigle, pain pita, pain
            sans gluten, pain sans sel, pain suédois, pain viennois, petits pains, tortillas de blé, bûche de Noël,
            cake, chouquettes, crêpes, éclair au café, éclair au chocolat, far breton, flan pâtissier, gaufres,
            kouign-amann, macarons, meringues, mille-feuille, paris-brest, religieuse, tarte au citron, tarte aux
            fraises
            """,
        ),
        category(
            "Boucherie", "poulet", "rose",
            """
            bavette, bifteck, bœuf bourguignon, bœuf haché, côte de bœuf, entrecôte, escalope de veau, faux-filet,
            foie, joue de bœuf, langue de bœuf, os à moelle, pot-au-feu, rôti de bœuf, rôti de veau, rumsteck,
            steak, steak haché, blanquette de veau, viande hachée, côtelettes, côtes d’agneau, côtes de porc,
            échine, épaule d’agneau, filet mignon, gigot, rôti de porc, sauté de porc, travers de porc, blanc de
            poulet, canard, cuisses de poulet, dinde, escalope de dinde, escalope de poulet, lapin, magret, pintade,
            poulet, brochettes, aiguillette de bœuf, aloyau, araignée, basse côte, bœuf, bœuf à braiser, bœuf à
            mijoter, boulettes de bœuf, bourguignon, carpaccio, chateaubriand, contre-filet, côte à l’os, dessus de
            côte, émincé de bœuf, fausse araignée, filet de bœuf, gîte, hampe, jarret de bœuf, jumeau, macreuse,
            merlan de bœuf, onglet, paleron, pavé de bœuf, pavé de rumsteck, plat de côtes, poire de bœuf, poitrine
            de bœuf, queue de bœuf, rosbif, steak tartare, tartare, tende de tranche, tournedos, tranche grasse,
            viande à fondue, côte de veau, épaule de veau, grenadin de veau, jarret de veau, noix de veau, osso
            buco, paupiettes, poitrine de veau, sauté de veau, tendron de veau, veau, échine de porc, épaule de
            porc, escalope de porc, grillades de porc, jarret de porc, longe de porc, palette de porc, porc, rouelle
            de porc, agneau, carré d’agneau, chevreau, collier d’agneau, gigot d’agneau, navarin d’agneau, poitrine
            d’agneau, sauté d’agneau, selle d’agneau, souris d’agneau, aiguillettes de canard, aiguillettes de
            poulet, ailes de poulet, caille, chapon, coq, coquelet, cuisse de lapin, cuisses de canard, émincé de
            dinde, émincé de poulet, filet de canard, filet de dinde, filet de poulet, haut de cuisse, oie, pigeon,
            pilons de poulet, poularde, poule, poulet fermier, poulet rôti, rable de lapin, rôti de dinde, sauté de
            dinde, cervelle, cœur de bœuf, crépine, foie de génisse, foie de veau, foies de volaille, langue de
            veau, oreilles de porc, pied de porc, pieds de veau, ris de veau, rognons, tête de veau, tripes,
            chevreuil, faisan, farce, hachis, rôti, sanglier, steak de cheval, viande
            """,
        ),
        category(
            "Charcuterie", "saucisson", "mauve",
            """
            bacon, chorizo, coppa, jambon, jambon blanc, jambon cru, jambon de Bayonne, mortadelle, rosette, salami,
            saucisson, viande des Grisons, foie gras, mousse de canard, pâté, pâté de campagne, pâté en croûte,
            rillettes, terrine, andouille, andouillette, boudin noir, chair à saucisse, knacks, lardons, poitrine
            fumée, saucisse de Morteau, saucisse de Strasbourg, saucisse de Toulouse, boudin blanc, chipolatas,
            merguez, saucisses, allumettes de jambon, blanc de dinde, bresaola, coppa corse, dés de jambon, jambon à
            l’os, jambon d’Auvergne, jambon de Parme, jambon de Savoie, jambon de Vendée, jambon fumé, jambon
            persillé, jambon Serrano, jambonneau, lonzo, pancetta, pastrami, rôti de porc cuit, speck, ventrèche,
            cervelas, diots, figatelli, fuet, jésus de Lyon, rosette de Lyon, saucisse aux herbes, saucisse de
            Francfort, saucisse de Montbéliard, saucisse fumée, saucisse sèche, saucisses cocktail, saucisses de
            volaille, saucisson à cuire, saucisson à l’ail, saucisson brioché, saucisson sec, andouille de Guémené,
            andouille de Vire, andouillette de Troyes, boudin antillais, caillette, confit de canard, crépinettes,
            farce à tomates, fricandeau, fromage de tête, galantine, gésiers, grattons, mousse de foie, museau, pâté
            basque, pâté breton, pâté de foie, petit salé, poitrine de porc, quenelles, rillettes de canard,
            rillettes d’oie, rillettes du Mans, rillons, terrine de lapin, tripoux
            """,
        ),
        category(
            "Traiteur", "plat", "peche",
            """
            carottes râpées, céleri rémoulade, champignons à la grecque, guacamole, houmous, macédoine, piémontaise,
            salade composée, salade de pommes de terre, taboulé, tapenade, tarama, tzatziki, brandade, choucroute,
            couscous, gratin dauphinois, hachis parmentier, lasagnes, paella, plat préparé, sushis, tomates farcies,
            tortilla, accras, blinis, bouchées à la reine, croque-monsieur, feuilletés, friands, gougères, nems,
            quiche, quiche lorraine, rouleaux de printemps, samoussas, sandwich, tourte, wrap
            """,
        ),
        category(
            "Poissonnerie", "poisson", "bleu",
            """
            bar, cabillaud, colin, daurade, églefin, filet de poisson, haddock, julienne, lieu, limande, lotte,
            maquereau, merlan, merlu, poisson, raie, rouget, sardines, saumon, sole, thon, thon frais, truite,
            bulots, calamars, coquilles Saint-Jacques, crabe, crevettes, gambas, huîtres, langoustines, moules, œufs
            de lump, saumon fumé, surimi, truite fumée, aile de raie, anchois, anguille, brochet, carrelet, congre,
            dos de cabillaud, espadon, filets de hareng, hareng, lieu noir, morue, pavé de saumon, perche,
            roussette, Saint-Pierre, sandre, turbot, bigorneaux, coques, crevettes grises, crevettes roses,
            encornets, fruits de mer, homard, langouste, moules de bouchot, noix de Saint-Jacques, palourdes,
            plateau de fruits de mer, poulpe, seiche, tourteau, rillettes de saumon, rillettes de thon, rollmops,
            soupe de poisson
            """,
        ),
        category(
            "Fromage", "fromage", "jaune",
            """
            beaufort, bleu, brie, camembert, cantal, chèvre, comté, coulommiers, emmental, époisses, fromage, gouda,
            gruyère, mimolette, morbier, munster, parmesan, pont-l’évêque, raclette, reblochon, roquefort,
            saint-nectaire, tomme, Boursin, feta, fromage à tartiner, fromage râpé, mascarpone, mozzarella, ricotta,
            Vache qui rit, abbaye de Cîteaux, abondance, boulette d’Avesnes, brie de Meaux, brie de Melun,
            brillat-savarin, cancoillotte, cantal entre-deux, carré de l’Est, chaource, cœur de Neufchâtel, comté 12
            mois, comté 18 mois, comté 24 mois, Entrammes, gaperon, laguiole, langres, livarot, maroilles, mont
            d’or, neufchâtel, olivet cendré, saint-félicien, saint-marcellin, saint-paulin, salers, soumaintrain,
            tamié, tomme de Savoie, tomme des Pyrénées, vacherin, Vieux-Lille, banon, bûche de chèvre, cabécou,
            chabichou, charolais, chèvre frais, chevrotin, crottin de chèvre, mothais, pélardon, picodon,
            pouligny-saint-pierre, rigotte de Condrieu, rocamadour, sainte-maure, sainte-maure de Touraine,
            selles-sur-cher, tomme de chèvre, valençay, bethmale, brocciu, brousse, fromage corse, fromage de
            brebis, ossau-iraty, tomme de brebis, bleu d’Auvergne, bleu de Bresse, bleu de Gex, bleu de Laqueuille,
            bleu des Causses, fourme d’Ambert, fourme de Montbrison, persillé, saint-agur, burrata, cheddar, edam,
            gorgonzola, grana padano, halloumi, manchego, pecorino, provolone, stilton, tête de moine, Babybel,
            Caprice des dieux, Carré frais, Chaussée aux Moines, Chavroux, Coeur de Lion, emmental râpé, Etorki,
            Ficello, Fol Epi, fromage à burger, fromage à raclette, fromage ail et fines herbes, fromage aux noix,
            gruyère râpé, Kiri, Leerdammer, parmesan râpé, pavé d’Affinois, Philadelphia, Port-Salut, P’tit Louis,
            Rondelé, saint-albray, Saint-Môret, Samos, Tartare ail et fines herbes, Vieux Pané
            """,
        ),
        category(
            "Crèmerie", "lait", "lavande",
            """
            beurre, beurre doux, beurre demi-sel, margarine, œufs, lait, lait demi-écrémé, lait entier, crème, crème
            fraîche, crème liquide, crème chantilly, compote fraîche, crème dessert, faisselle, flan, fromage blanc,
            mousse au chocolat, petits-suisses, riz au lait, skyr, yaourts, yaourts nature, yaourts aux fruits,
            beurre allégé, beurre de baratte, lait d’amande, lait d’avoine, lait de brebis, lait de chèvre, lait de
            soja, lait écrémé, lait fermenté, lait ribot, lait sans lactose, kéfir, œufs bio, œufs plein air,
            Actimel, crème anglaise, crème brûlée, crème caramel, crème épaisse, Danette, desserts au soja,
            entremets, fromage frais, gâteau de semoule, île flottante, liégeois, panna cotta, tiramisu, yaourt à
            boire, yaourt au bifidus, yaourt de brebis, yaourt grec, yaourts au soja, yaourts vanille
            """,
        ),
        category(
            "Surgelés", "flocon", "bleu",
            """
            cordons bleus, épinards surgelés, frites, haricots verts surgelés, légumes surgelés, nuggets, petits
            pois surgelés, pizza, poisson pané, poêlée de légumes, pommes noisettes, bûche glacée, esquimaux, fruits
            rouges surgelés, glace, glaçons, sorbet, brocolis surgelés, champignons surgelés, crevettes surgelées,
            escargots, galettes de légumes, gratin surgelé, herbes surgelées, oignons surgelés, pain surgelé, plats
            surgelés, poêlée campagnarde, poisson surgelé, pommes dauphine, pommes duchesse, potatoes, ratatouille
            surgelée, saumon surgelé, soupe surgelée, steaks hachés surgelés, bâtonnets glacés, cônes glacés,
            framboises surgelées, gâteau glacé, glace au chocolat, glace vanille, profiteroles, sorbet citron,
            vacherin glacé
            """,
        ),
    )

    private fun category(name: String, icon: String, color: String, products: String) = ProvidedCategory(
        name,
        icon,
        color,
        products.split(',').map { Names.clean(it) },
    )
}
