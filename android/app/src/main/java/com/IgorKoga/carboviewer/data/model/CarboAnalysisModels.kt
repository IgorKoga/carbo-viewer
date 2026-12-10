package com.IgorKoga.carboviewer.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.text.Normalizer
import java.util.Locale

/**
 * Modelos de dados que representam o JSON estruturado retornado pelas APIs de IA.
 *
 * A anotação `@Serializable` (da biblioteca kotlinx.serialization) converte
 * automaticamente o JSON recebido para objetos Kotlin tipados.
 *
 * A anotação `@SerialName` mapeia campos em `snake_case` do JSON
 * para propriedades em `camelCase` no Kotlin.
 */
@Serializable
data class CarboAnalysisResponse(
    /** Quantidade total estimada de carboidratos no prato, em gramas. */
    @SerialName("total_carbs_grams")
    val totalCarbsGrams: Double,

    /** Lista de alimentos identificados pela API de IA na imagem e nas observações do usuário. */
    @SerialName("foods")
    val foods: List<DetectedFood> = emptyList(),

    /** Nível de confiança da estimativa (ex: "alta", "media", "baixa"), opcional. */
    @SerialName("confidence")
    val confidence: String? = null,

    /** Observações extras geradas pela IA (ex: "Porção média estimada visualmente"). */
    @SerialName("notes")
    val notes: String? = null,

    /**
     * Classificação nutricional da refeição retornada pela IA
     * ("saudavel", "moderada" ou "pouco_saudavel").
     * Mantida como String no JSON para tolerar variações entre provedores e evitar falhas de parsing.
     */
    @SerialName("health_rating")
    val healthRating: String? = null,

    /** Justificativa curta gerada pela IA explicando o porquê da classificação nutricional. */
    @SerialName("health_summary")
    val healthSummary: String? = null
) {
    /** Classificação tipada da qualidade da refeição pronta para exibição na UI. */
    val resolvedHealthRating: MealHealthRating?
        get() = MealHealthRating.fromRaw(healthRating)

    /**
     * Retorna uma nova resposta com o alimento em [index] editado manualmente
     * e o total de carboidratos recalculado a partir da soma dos itens.
     */
    fun withEditedFood(
        index: Int,
        name: String,
        estimatedPortion: String,
        carbsGrams: Double
    ): CarboAnalysisResponse {
        if (index !in foods.indices) return this
        val sanitizedCarbs = carbsGrams.coerceAtLeast(0.0)
        val updatedFoods = foods.mapIndexed { idx, item ->
            if (idx == index) {
                item.copy(
                    name = name.trim().ifEmpty { item.name },
                    estimatedPortion = estimatedPortion.trim().ifEmpty { item.estimatedPortion },
                    carbsGrams = sanitizedCarbs
                )
            } else {
                item
            }
        }
        return copy(
            foods = updatedFoods,
            totalCarbsGrams = updatedFoods.sumOf { it.carbsGrams }
        )
    }

    /**
     * Retorna uma nova resposta sem o alimento em [index], recalculando
     * o total de carboidratos com base nos itens restantes.
     */
    fun withoutFoodAt(index: Int): CarboAnalysisResponse {
        if (index !in foods.indices) return this
        val updatedFoods = foods.filterIndexed { idx, _ -> idx != index }
        return copy(
            foods = updatedFoods,
            totalCarbsGrams = updatedFoods.sumOf { it.carbsGrams }
        )
    }
}

/**
 * Classificação qualitativa do quanto a refeição é equilibrada/saudável,
 * utilizando os indicadores solicitados (✅, ⚠️, ❗).
 */
enum class MealHealthRating(
    val symbol: String,
    val label: String,
    val defaultSummary: String
) {
    HEALTHY(
        symbol = "✅",
        label = "Saudável",
        defaultSummary = "Refeição equilibrada, com boa combinação nutricional."
    ),
    MODERATE(
        symbol = "⚠️",
        label = "Moderada",
        defaultSummary = "Refeição aceitável, mas com pontos de atenção nas porções ou acompanhamentos."
    ),
    UNHEALTHY(
        symbol = "❗",
        label = "Pouco saudável",
        defaultSummary = "Alto impacto glicêmico ou excesso de açúcares, frituras ou ultraprocessados."
    );

    companion object {
        /**
         * Converte de forma tolerante o texto (ou símbolo) devolvido por qualquer provedor de IA
         * para um dos três níveis padronizados de [MealHealthRating].
         */
        fun fromRaw(raw: String?): MealHealthRating? {
            val trimmed = raw?.trim().orEmpty()
            if (trimmed.isEmpty()) return null

            // Aceita diretamente os símbolos caso algum modelo customizado os devolva no JSON
            if (trimmed.contains("✅")) return HEALTHY
            if (trimmed.contains("⚠️") || trimmed.contains("⚠")) return MODERATE
            if (trimmed.contains("❗") || trimmed == "!") return UNHEALTHY

            val normalized = Normalizer.normalize(trimmed, Normalizer.Form.NFD)
                .replace(Regex("\\p{Mn}+"), "")
                .lowercase(Locale.ROOT)
                .replace(Regex("[\\s-]+"), "_")

            return when (normalized) {
                "saudavel", "boa", "bom", "otima", "otimo", "excelente", "equilibrada", "equilibrado", "healthy", "good" ->
                    HEALTHY

                "moderada", "moderado", "atencao", "media", "medio", "regular", "razoavel", "moderate", "warning", "caution" ->
                    MODERATE

                "pouco_saudavel", "nao_saudavel", "ruim", "evitar", "alerta", "critica", "critico", "desbalanceada", "unhealthy", "poor", "bad" ->
                    UNHEALTHY

                else -> null
            }
        }
    }
}

/**
 * Representa um alimento individual identificado no prato ou informado nas observações.
 */
@Serializable
data class DetectedFood(
    /** Nome do alimento (ex: "Arroz branco", "Feijão carioca"). */
    @SerialName("name")
    val name: String,

    /** Porção visual estimada pelo modelo (ex: "150g" ou "1 concha"). */
    @SerialName("estimated_portion")
    val estimatedPortion: String,

    /** Carboidratos estimados apenas para esse alimento, em gramas. */
    @SerialName("carbs_grams")
    val carbsGrams: Double
)
