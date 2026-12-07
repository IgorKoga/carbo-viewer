package com.IgorKoga.carboviewer.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Representa um alimento da base brasileira importada em `assets/taco_foods.json`
 * (Tabela TACO 4ª edição - NEPA/UNICAMP e TBCA/USP).
 */
@Serializable
data class BrazilianFoodItem(
    @SerialName("id")
    val id: String,

    @SerialName("name")
    val name: String,

    @SerialName("category")
    val category: String,

    /** Gramas de carboidrato a cada 100 g de alimento pronto/comestível. */
    @SerialName("carbs_per_100g")
    val carbsPer100g: Double,

    @SerialName("source")
    val source: String,

    /** Medida caseira sugerida (ex: "bife médio", "colher de sopa", "concha média"). */
    @SerialName("unit_name")
    val unitName: String = "unidade",

    /** Peso aproximado em gramas de 1 unidade da medida caseira sugerida. */
    @SerialName("unit_grams")
    val unitGrams: Double = 100.0
) {
    /**
     * Calcula os gramas de carboidrato para uma porção específica em [grams].
     */
    fun calculateCarbs(grams: Double): Double {
        if (grams <= 0.0) return 0.0
        return (grams * carbsPer100g) / 100.0
    }
}

/**
 * Item adicionado pelo usuário ao montar sua refeição alimento por alimento.
 */
data class MealItemEntry(
    val food: BrazilianFoodItem,
    val grams: Double
) {
    val carbsGrams: Double
        get() = food.calculateCarbs(grams)
}

/**
 * Perfis típicos de refeição brasileira para estimar carboidratos apenas
 * informando o **peso total aproximado do prato em gramas** (ex: prato de restaurante por quilo).
 */
enum class MealCompositionPreset(
    val title: String,
    val description: String,
    val proportions: List<Pair<String, Double>>
) {
    BRAZILIAN_PF(
        title = "PF Brasileiro padrão",
        description = "40% arroz branco, 20% feijão, 25% proteína grelhada, 15% salada",
        proportions = listOf(
            "arroz_branco_cozido" to 0.40,
            "feijao_carioca_cozido" to 0.20,
            "carne_bovina_grelhada" to 0.25,
            "alface_crua" to 0.08,
            "tomate_cru" to 0.07
        )
    ),
    PF_WITH_FAROFA_FRIES(
        title = "PF com farofa e batata frita",
        description = "35% arroz, 15% feijão, 10% farofa, 15% batata frita, 25% carne",
        proportions = listOf(
            "arroz_branco_cozido" to 0.35,
            "feijao_carioca_cozido" to 0.15,
            "farofa_pronta" to 0.10,
            "batata_inglesa_frita" to 0.15,
            "carne_bovina_grelhada" to 0.25
        )
    ),
    PASTA_MEAL(
        title = "Massa / Macarronada",
        description = "75% macarrão cozido, 25% proteína/carne",
        proportions = listOf(
            "macarrao_cozido" to 0.75,
            "carne_bovina_grelhada" to 0.25
        )
    ),
    BALANCED_LOW_CARB(
        title = "Prato leve / Low-carb",
        description = "20% batata-doce cozida, 45% frango grelhado, 35% hortaliças",
        proportions = listOf(
            "batata_doce_cozida" to 0.20,
            "frango_peito_grelhado" to 0.45,
            "brocolis_cozido" to 0.20,
            "cenoura_cozida" to 0.15
        )
    )
}
