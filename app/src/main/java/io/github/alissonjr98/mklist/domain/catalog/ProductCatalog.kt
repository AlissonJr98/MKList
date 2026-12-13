package io.github.alissonjr98.mklist.domain.catalog

import io.github.alissonjr98.mklist.domain.model.ItemCategory
import io.github.alissonjr98.mklist.domain.model.ItemUnit
import io.github.alissonjr98.mklist.domain.model.TextNormalizer
import java.util.Locale

data class CatalogProduct(
    val id: String,
    val namePt: String,
    val nameEn: String,
    val category: ItemCategory,
    val defaultUnit: ItemUnit,
    val badgeEmoji: String,
    val keywords: List<String> = emptyList()
) {
    fun localizedName(locale: Locale = Locale.getDefault()): String =
        if (locale.language.equals("en", ignoreCase = true)) nameEn else namePt
}

/**
 * Catalogo embutido 100% offline com ~96 produtos comuns de supermercado brasileiro,
 * ja organizados por corredor (categoria), unidade padrao e icone ilustrativo.
 */
object ProductCatalog {

    val all: List<CatalogProduct> = listOf(
        // Hortifruti (PRODUCE)
        CatalogProduct("banana", "Banana", "Banana", ItemCategory.PRODUCE, ItemUnit.KG, "🍌", listOf("prata", "nanica")),
        CatalogProduct("maca", "Maçã", "Apple", ItemCategory.PRODUCE, ItemUnit.KG, "🍎", listOf("fuji", "gala")),
        CatalogProduct("laranja", "Laranja", "Orange", ItemCategory.PRODUCE, ItemUnit.KG, "🍊", listOf("pera", "lima")),
        CatalogProduct("limao", "Limão", "Lime", ItemCategory.PRODUCE, ItemUnit.KG, "🍋", listOf("tahiti")),
        CatalogProduct("uva", "Uva", "Grapes", ItemCategory.PRODUCE, ItemUnit.PACK, "🍇"),
        CatalogProduct("morango", "Morango", "Strawberries", ItemCategory.PRODUCE, ItemUnit.PACK, "🍓"),
        CatalogProduct("abacaxi", "Abacaxi", "Pineapple", ItemCategory.PRODUCE, ItemUnit.UNIT, "🍍"),
        CatalogProduct("melancia", "Melancia", "Watermelon", ItemCategory.PRODUCE, ItemUnit.UNIT, "🍉"),
        CatalogProduct("abacate", "Abacate", "Avocado", ItemCategory.PRODUCE, ItemUnit.KG, "🥑"),
        CatalogProduct("tomate", "Tomate", "Tomato", ItemCategory.PRODUCE, ItemUnit.KG, "🍅", listOf("italiano", "cereja")),
        CatalogProduct("batata", "Batata", "Potato", ItemCategory.PRODUCE, ItemUnit.KG, "🥔", listOf("inglesa", "doce")),
        CatalogProduct("cebola", "Cebola", "Onion", ItemCategory.PRODUCE, ItemUnit.KG, "🧅", listOf("roxa")),
        CatalogProduct("alho", "Alho", "Garlic", ItemCategory.PRODUCE, ItemUnit.KG, "🧄"),
        CatalogProduct("cenoura", "Cenoura", "Carrot", ItemCategory.PRODUCE, ItemUnit.KG, "🥕"),
        CatalogProduct("alface", "Alface", "Lettuce", ItemCategory.PRODUCE, ItemUnit.UNIT, "🥬", listOf("americana", "crespa")),
        CatalogProduct("brocolis", "Brócolis", "Broccoli", ItemCategory.PRODUCE, ItemUnit.UNIT, "🥦"),
        CatalogProduct("pepino", "Pepino", "Cucumber", ItemCategory.PRODUCE, ItemUnit.KG, "🥒"),
        CatalogProduct("pimentao", "Pimentão", "Bell pepper", ItemCategory.PRODUCE, ItemUnit.KG, "🫑"),
        CatalogProduct("milho_verde", "Milho verde", "Sweet corn", ItemCategory.PRODUCE, ItemUnit.PACK, "🌽"),

        // Padaria (BAKERY)
        CatalogProduct("pao_frances", "Pão francês", "French bread", ItemCategory.BAKERY, ItemUnit.KG, "🥖", listOf("paozinho", "cacetinho")),
        CatalogProduct("pao_forma", "Pão de forma", "Sliced bread", ItemCategory.BAKERY, ItemUnit.PACK, "🍞", listOf("integral")),
        CatalogProduct("pao_alho", "Pão de alho", "Garlic bread", ItemCategory.BAKERY, ItemUnit.PACK, "🥖"),
        CatalogProduct("bolo", "Bolo", "Cake", ItemCategory.BAKERY, ItemUnit.UNIT, "🍰"),
        CatalogProduct("croissant", "Croissant", "Croissant", ItemCategory.BAKERY, ItemUnit.UNIT, "🥐"),
        CatalogProduct("biscoito", "Biscoito / Bolacha", "Cookies", ItemCategory.BAKERY, ItemUnit.PACK, "🍪", listOf("cream cracker", "recheada")),
        CatalogProduct("torrada", "Torrada", "Toast", ItemCategory.BAKERY, ItemUnit.PACK, "🍞"),

        // Acougue (BUTCHER)
        CatalogProduct("peito_frango", "Peito de frango", "Chicken breast", ItemCategory.BUTCHER, ItemUnit.KG, "🍗", listOf("file", "sassami")),
        CatalogProduct("coxa_frango", "Coxa e sobrecoxa", "Chicken thighs", ItemCategory.BUTCHER, ItemUnit.KG, "🍗"),
        CatalogProduct("carne_moida", "Carne moída", "Ground beef", ItemCategory.BUTCHER, ItemUnit.KG, "🥩", listOf("patinho", "acem")),
        CatalogProduct("bife_bovino", "Bife (alcatra / contrafilé)", "Beef steak", ItemCategory.BUTCHER, ItemUnit.KG, "🥩", listOf("alcatra", "contrafile", "carne")),
        CatalogProduct("picanha", "Picanha", "Picanha steak", ItemCategory.BUTCHER, ItemUnit.KG, "🥩"),
        CatalogProduct("linguica", "Linguiça toscana", "Pork sausage", ItemCategory.BUTCHER, ItemUnit.KG, "🌭", listOf("calabresa")),
        CatalogProduct("bacon", "Bacon", "Bacon", ItemCategory.BUTCHER, ItemUnit.GRAM, "🥓"),
        CatalogProduct("peixe", "Filé de peixe", "Fish fillet", ItemCategory.BUTCHER, ItemUnit.KG, "🐟", listOf("tilapia", "salmao")),

        // Laticinios e Frios (DAIRY)
        CatalogProduct("leite", "Leite integral", "Whole milk", ItemCategory.DAIRY, ItemUnit.LITER, "🥛", listOf("desnatado", "semidesnatado")),
        CatalogProduct("ovos", "Ovos", "Eggs", ItemCategory.DAIRY, ItemUnit.BOX, "🥚", listOf("duzia", "bandeja")),
        CatalogProduct("queijo_mussarela", "Queijo mussarela", "Mozzarella cheese", ItemCategory.DAIRY, ItemUnit.GRAM, "🧀", listOf("prato", "fatiado")),
        CatalogProduct("requeijao", "Requeijão", "Cream cheese spread", ItemCategory.DAIRY, ItemUnit.UNIT, "🧀"),
        CatalogProduct("manteiga", "Manteiga", "Butter", ItemCategory.DAIRY, ItemUnit.UNIT, "🧈", listOf("margarina")),
        CatalogProduct("iogurte", "Iogurte", "Yogurt", ItemCategory.DAIRY, ItemUnit.UNIT, "🥛", listOf("natural", "grego")),
        CatalogProduct("presunto", "Presunto", "Ham", ItemCategory.DAIRY, ItemUnit.GRAM, "🍖"),
        CatalogProduct("creme_leite", "Creme de leite", "Heavy cream", ItemCategory.DAIRY, ItemUnit.BOX, "🥛"),
        CatalogProduct("leite_condensado", "Leite condensado", "Condensed milk", ItemCategory.DAIRY, ItemUnit.BOX, "🍮"),

        // Mercearia (GROCERY)
        CatalogProduct("arroz", "Arroz 5kg", "Rice", ItemCategory.GROCERY, ItemUnit.PACK, "🍚", listOf("branco", "integral", "parboilizado")),
        CatalogProduct("feijao", "Feijão 1kg", "Beans", ItemCategory.GROCERY, ItemUnit.PACK, "🫘", listOf("carioca", "preto")),
        CatalogProduct("macarrao", "Macarrão", "Pasta", ItemCategory.GROCERY, ItemUnit.PACK, "🍝", listOf("espaguete", "penne", "parafuso")),
        CatalogProduct("molho_tomate", "Molho de tomate", "Tomato sauce", ItemCategory.GROCERY, ItemUnit.PACK, "🥫", listOf("extrato")),
        CatalogProduct("oleo", "Óleo de soja", "Cooking oil", ItemCategory.GROCERY, ItemUnit.UNIT, "🫗"),
        CatalogProduct("azeite", "Azeite de oliva", "Olive oil", ItemCategory.GROCERY, ItemUnit.UNIT, "🫒"),
        CatalogProduct("acucar", "Açúcar", "Sugar", ItemCategory.GROCERY, ItemUnit.PACK, "🧂", listOf("cristal", "refinado", "demerara")),
        CatalogProduct("sal", "Sal refinado", "Salt", ItemCategory.GROCERY, ItemUnit.PACK, "🧂"),
        CatalogProduct("cafe", "Café em pó", "Ground coffee", ItemCategory.GROCERY, ItemUnit.PACK, "☕", listOf("torrado", "capsula")),
        CatalogProduct("achocolatado", "Achocolatado", "Chocolate powder", ItemCategory.GROCERY, ItemUnit.UNIT, "🍫", listOf("toddy", "nescau")),
        CatalogProduct("farinha_trigo", "Farinha de trigo", "Wheat flour", ItemCategory.GROCERY, ItemUnit.PACK, "🌾"),
        CatalogProduct("farinha_mandioca", "Farinha de mandioca", "Cassava flour", ItemCategory.GROCERY, ItemUnit.PACK, "🌾", listOf("farofa")),
        CatalogProduct("aveia", "Aveia", "Oats", ItemCategory.GROCERY, ItemUnit.BOX, "🥣"),
        CatalogProduct("granola", "Granola", "Granola", ItemCategory.GROCERY, ItemUnit.PACK, "🥣"),
        CatalogProduct("milho_pipoca", "Milho de pipoca", "Popcorn kernels", ItemCategory.GROCERY, ItemUnit.PACK, "🍿"),
        CatalogProduct("maionese", "Maionese", "Mayonnaise", ItemCategory.GROCERY, ItemUnit.UNIT, "🫙"),
        CatalogProduct("ketchup", "Ketchup", "Ketchup", ItemCategory.GROCERY, ItemUnit.UNIT, "🍅"),
        CatalogProduct("chocolate", "Barra de chocolate", "Chocolate bar", ItemCategory.GROCERY, ItemUnit.UNIT, "🍫"),
        CatalogProduct("atum", "Atum em lata", "Canned tuna", ItemCategory.GROCERY, ItemUnit.UNIT, "🥫", listOf("sardinha")),

        // Bebidas (BEVERAGES)
        CatalogProduct("agua", "Água mineral", "Mineral water", ItemCategory.BEVERAGES, ItemUnit.PACK, "💧", listOf("com gas", "sem gas")),
        CatalogProduct("refrigerante", "Refrigerante", "Soda", ItemCategory.BEVERAGES, ItemUnit.UNIT, "🥤", listOf("coca", "guarana")),
        CatalogProduct("suco", "Suco integral", "Fruit juice", ItemCategory.BEVERAGES, ItemUnit.LITER, "🧃", listOf("laranja", "uva")),
        CatalogProduct("cerveja", "Cerveja", "Beer", ItemCategory.BEVERAGES, ItemUnit.PACK, "🍺", listOf("lata", "long neck")),
        CatalogProduct("vinho", "Vinho", "Wine", ItemCategory.BEVERAGES, ItemUnit.UNIT, "🍷"),
        CatalogProduct("cha", "Chá", "Tea", ItemCategory.BEVERAGES, ItemUnit.BOX, "🍵"),

        // Congelados (FROZEN)
        CatalogProduct("batata_congelada", "Batata frita congelada", "Frozen fries", ItemCategory.FROZEN, ItemUnit.PACK, "🍟"),
        CatalogProduct("pizza_congelada", "Pizza congelada", "Frozen pizza", ItemCategory.FROZEN, ItemUnit.BOX, "🍕"),
        CatalogProduct("lasanha", "Lasanha congelada", "Frozen lasagna", ItemCategory.FROZEN, ItemUnit.BOX, "🍝"),
        CatalogProduct("pao_queijo", "Pão de queijo congelado", "Cheese bread", ItemCategory.FROZEN, ItemUnit.PACK, "🧀"),
        CatalogProduct("hamburguer", "Hambúrguer", "Burger patties", ItemCategory.FROZEN, ItemUnit.BOX, "🍔"),
        CatalogProduct("sorvete", "Sorvete", "Ice cream", ItemCategory.FROZEN, ItemUnit.UNIT, "🍨"),
        CatalogProduct("polpa_fruta", "Polpa de fruta", "Fruit pulp", ItemCategory.FROZEN, ItemUnit.PACK, "🧊"),

        // Limpeza (CLEANING)
        CatalogProduct("detergente", "Detergente", "Dish soap", ItemCategory.CLEANING, ItemUnit.UNIT, "🧴"),
        CatalogProduct("sabao_po", "Sabão em pó / líquido", "Laundry detergent", ItemCategory.CLEANING, ItemUnit.BOX, "🧺", listOf("omo", "roupa")),
        CatalogProduct("amaciante", "Amaciante", "Fabric softener", ItemCategory.CLEANING, ItemUnit.LITER, "🫧"),
        CatalogProduct("agua_sanitaria", "Água sanitária", "Bleach", ItemCategory.CLEANING, ItemUnit.LITER, "🧪"),
        CatalogProduct("desinfetante", "Desinfetante", "Disinfectant", ItemCategory.CLEANING, ItemUnit.LITER, "🧹"),
        CatalogProduct("esponja", "Esponja de louça", "Dish sponge", ItemCategory.CLEANING, ItemUnit.PACK, "🧽"),
        CatalogProduct("papel_toalha", "Papel toalha", "Paper towels", ItemCategory.CLEANING, ItemUnit.PACK, "🧻"),
        CatalogProduct("saco_lixo", "Saco de lixo", "Trash bags", ItemCategory.CLEANING, ItemUnit.PACK, "🗑️"),
        CatalogProduct("alcool", "Álcool 70%", "Cleaning alcohol", ItemCategory.CLEANING, ItemUnit.LITER, "🧴"),

        // Higiene (HYGIENE)
        CatalogProduct("papel_higienico", "Papel higiênico", "Toilet paper", ItemCategory.HYGIENE, ItemUnit.PACK, "🧻"),
        CatalogProduct("sabonete", "Sabonete", "Soap bar", ItemCategory.HYGIENE, ItemUnit.UNIT, "🧼"),
        CatalogProduct("shampoo", "Shampoo", "Shampoo", ItemCategory.HYGIENE, ItemUnit.UNIT, "🧴", listOf("xampu")),
        CatalogProduct("condicionador", "Condicionador", "Conditioner", ItemCategory.HYGIENE, ItemUnit.UNIT, "🧴"),
        CatalogProduct("pasta_dente", "Creme dental", "Toothpaste", ItemCategory.HYGIENE, ItemUnit.UNIT, "🪥", listOf("pasta de dente")),
        CatalogProduct("escova_dente", "Escova de dente", "Toothbrush", ItemCategory.HYGIENE, ItemUnit.UNIT, "🪥"),
        CatalogProduct("desodorante", "Desodorante", "Deodorant", ItemCategory.HYGIENE, ItemUnit.UNIT, "✨"),
        CatalogProduct("fio_dental", "Fio dental", "Dental floss", ItemCategory.HYGIENE, ItemUnit.UNIT, "🦷"),

        // Pet (PET)
        CatalogProduct("racao_cao", "Ração para cachorro", "Dog food", ItemCategory.PET, ItemUnit.PACK, "🐶", listOf("cao", "pet")),
        CatalogProduct("racao_gato", "Ração para gato", "Cat food", ItemCategory.PET, ItemUnit.PACK, "🐱"),
        CatalogProduct("areia_gato", "Areia higiênica", "Cat litter", ItemCategory.PET, ItemUnit.PACK, "🐾"),
        CatalogProduct("petisco_pet", "Petisco para pet", "Pet treats", ItemCategory.PET, ItemUnit.PACK, "🦴"),

        // Outros (OTHER)
        CatalogProduct("carvao", "Carvão para churrasco", "Charcoal", ItemCategory.OTHER, ItemUnit.PACK, "🔥"),
        CatalogProduct("papel_aluminio", "Papel alumínio", "Aluminum foil", ItemCategory.OTHER, ItemUnit.UNIT, "📦"),
        CatalogProduct("filme_pvc", "Plástico filme", "Plastic wrap", ItemCategory.OTHER, ItemUnit.UNIT, "📦"),
        CatalogProduct("pilha", "Pilhas AA / AAA", "Batteries", ItemCategory.OTHER, ItemUnit.PACK, "🔋")
    )

    private val indexed = all.map { product ->
        val tokens = listOf(product.namePt, product.nameEn) + product.keywords
        product to tokens.map { TextNormalizer.normalizeItemName(it) }
    }

    fun search(query: String, category: ItemCategory? = null, limit: Int = 12): List<CatalogProduct> {
        val norm = TextNormalizer.normalizeItemName(query)
        val pool = if (category == null) indexed else indexed.filter { it.first.category == category }
        if (norm.isEmpty()) {
            return pool.take(limit).map { it.first }
        }
        return pool
            .mapNotNull { (product, normTokens) ->
                val startsMatch = normTokens.any { it.startsWith(norm) }
                val containsMatch = normTokens.any { it.contains(norm) }
                when {
                    startsMatch -> 0 to product
                    containsMatch -> 1 to product
                    else -> null
                }
            }
            .sortedBy { it.first }
            .take(limit)
            .map { it.second }
    }

    /**
     * Encontra um produto do catalogo correspondente ao nome de um item
     * para exibir o avatar ilustrado automaticamente mesmo sem foto personalizada.
     */
    fun findBestMatch(rawItemName: String): CatalogProduct? {
        val norm = TextNormalizer.normalizeItemName(rawItemName)
        if (norm.length < 2) return null
        return indexed.firstOrNull { (_, tokens) ->
            tokens.any { token -> token == norm || norm.startsWith(token) || token.startsWith(norm) }
        }?.first
            ?: indexed.firstOrNull { (_, tokens) ->
                tokens.any { token ->
                    (token.length >= 4 && norm.contains(token)) ||
                        (norm.length >= 4 && token.contains(norm))
                }
            }?.first
    }
}
