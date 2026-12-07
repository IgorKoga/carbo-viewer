package com.IgorKoga.carboviewer.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Modelos de dados que representam o JSON retornado pelo backend em Rust.
 *
 * A anotação `@Serializable` (da biblioteca kotlinx.serialization) ensina o Kotlin
 * a converter automaticamente o JSON recebido da rede para objetos Kotlin tipados.
 *
 * A anotação `@SerialName` faz a ponte entre o padrão `snake_case` (comum em Rust/JSON)
 * e o padrão `camelCase` (usado em Kotlin).
 */
@Serializable
data class CarboAnalysisResponse(
    /** Quantidade total estimada de carboidratos no prato, em gramas. */
    @SerialName("total_carbs_grams")
    val totalCarbsGrams: Double,

    /** Lista de alimentos identificados pela API do Gemini na imagem enviada. */
    @SerialName("foods")
    val foods: List<DetectedFood> = emptyList(),

    /** Nível de confiança da estimativa (ex: "alta", "media", "baixa"), opcional. */
    @SerialName("confidence")
    val confidence: String? = null,

    /** Observações extras geradas pela IA (ex: "Porção média estimada visualmente"). */
    @SerialName("notes")
    val notes: String? = null
)

/**
 * Representa um alimento individual identificado no prato.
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

/**
 * Resposta simples do endpoint `GET /health` para verificar se o servidor Rust está de pé.
 */
@Serializable
data class HealthResponse(
    @SerialName("status")
    val status: String
)
