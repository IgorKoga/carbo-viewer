package com.IgorKoga.carboviewer.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

/**
 * Registro leve salvo no Feed Particular de refeições do usuário (armazenado apenas no aparelho).
 *
 * Por economia de armazenamento no celular:
 * - Persiste apenas os dados estruturados da refeição (sem armazenar a foto).
 * - Mantém histórico de no máximo [MealFeedAnalytics.MAX_RETENTION_DAYS] dias (90 dias),
 *   expirando automaticamente registros mais antigos.
 */
@Serializable
data class MealFeedEntry(
    @SerialName("id")
    val id: String = UUID.randomUUID().toString(),

    /** Título curto da refeição (ex: "Almoço", "Jantar de quarta"). */
    @SerialName("title")
    val title: String,

    /** Momento em que a refeição foi registrada (milissegundos desde epoch). */
    @SerialName("created_at_epoch_ms")
    val createdAtEpochMs: Long = System.currentTimeMillis(),

    /** Total de carboidratos estimado na análise, em gramas. */
    @SerialName("total_carbs_grams")
    val totalCarbsGrams: Double,

    /** Peso aproximado do prato informado pelo usuário, se houver. */
    @SerialName("meal_weight_grams")
    val mealWeightGrams: Double? = null,

    /** Observação adicionada pelo usuário (ex: itens encobertos ou bebidas). */
    @SerialName("user_observation")
    val userObservation: String? = null,

    /** Lista de alimentos identificados pela IA nessa refeição. */
    @SerialName("foods")
    val foods: List<DetectedFood> = emptyList(),

    /** Confiança retornada pela IA ("alta", "media", "baixa"). */
    @SerialName("confidence")
    val confidence: String? = null,

    /** Notas técnicas da IA sobre a estimativa. */
    @SerialName("ai_notes")
    val aiNotes: String? = null,

    /** Classificação nutricional bruta ("saudavel", "moderada", "pouco_saudavel"). */
    @SerialName("health_rating")
    val healthRating: String? = null,

    /** Justificativa curta da IA para a classificação nutricional. */
    @SerialName("health_summary")
    val healthSummary: String? = null,

    /** Estimativa opcional de insulina rápida registrada no momento da análise. */
    @SerialName("estimated_insulin_units")
    val estimatedInsulinUnits: Double? = null
) {
    /** Classificação tipada (✅, ⚠️ ou ❗) pronta para exibição na UI. */
    val resolvedHealthRating: MealHealthRating?
        get() = MealHealthRating.fromRaw(healthRating)
}

/**
 * Filtros rápidos de período disponíveis no Feed Particular (limitado à janela máxima de 90 dias).
 */
enum class FeedPeriodFilter(
    val label: String,
    val daysWindow: Long
) {
    THIS_WEEK(label = "7 dias", daysWindow = 7L),
    THIS_MONTH(label = "30 dias", daysWindow = 30L),
    LAST_90_DAYS(label = "90 dias", daysWindow = MealFeedAnalytics.MAX_RETENTION_DAYS)
}

/**
 * Resumo consolidado das refeições exibidas no período selecionado do feed.
 */
data class MealFeedSummary(
    val mealCount: Int,
    val totalCarbsGrams: Double,
    val averageCarbsGrams: Double,
    val healthyCount: Int,
    val moderateCount: Int,
    val unhealthyCount: Int
)

/**
 * Grupo cronológico de refeições pertencentes a um mesmo dia civil.
 */
data class MealFeedDaySection(
    val date: LocalDate,
    val headerLabel: String,
    val entries: List<MealFeedEntry>
)

/**
 * Funções puras de retenção (máximo 90 dias), filtragem, agrupamento por dia,
 * resumo nutricional e sugestão de título por horário para o Feed Particular.
 */
object MealFeedAnalytics {

    /** Prazo máximo de retenção das refeições salvas no feed local. */
    const val MAX_RETENTION_DAYS: Long = 90L

    /**
     * Remove automaticamente refeições mais antigas que [maxRetentionDays] dias
     * e ordena da mais recente para a mais antiga.
     */
    fun pruneExpired(
        entries: List<MealFeedEntry>,
        maxRetentionDays: Long = MAX_RETENTION_DAYS,
        nowEpochMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<MealFeedEntry> {
        val cutoffDate = Instant.ofEpochMilli(nowEpochMs)
            .atZone(zoneId)
            .toLocalDate()
            .minusDays((maxRetentionDays - 1L).coerceAtLeast(0L))

        return entries
            .filter { entry ->
                val entryDate = Instant.ofEpochMilli(entry.createdAtEpochMs)
                    .atZone(zoneId)
                    .toLocalDate()
                !entryDate.isBefore(cutoffDate)
            }
            .sortedByDescending { it.createdAtEpochMs }
    }

    fun filterEntries(
        entries: List<MealFeedEntry>,
        period: FeedPeriodFilter,
        healthFilter: MealHealthRating? = null,
        nowEpochMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): List<MealFeedEntry> {
        val cutoffDate = Instant.ofEpochMilli(nowEpochMs)
            .atZone(zoneId)
            .toLocalDate()
            .minusDays((period.daysWindow - 1L).coerceAtLeast(0L))

        return entries
            .asSequence()
            .filter { entry ->
                val entryDate = Instant.ofEpochMilli(entry.createdAtEpochMs)
                    .atZone(zoneId)
                    .toLocalDate()
                !entryDate.isBefore(cutoffDate)
            }
            .filter { entry ->
                healthFilter == null || entry.resolvedHealthRating == healthFilter
            }
            .sortedByDescending { it.createdAtEpochMs }
            .toList()
    }

    fun summarize(entries: List<MealFeedEntry>): MealFeedSummary {
        if (entries.isEmpty()) {
            return MealFeedSummary(
                mealCount = 0,
                totalCarbsGrams = 0.0,
                averageCarbsGrams = 0.0,
                healthyCount = 0,
                moderateCount = 0,
                unhealthyCount = 0
            )
        }

        val totalCarbs = entries.sumOf { it.totalCarbsGrams }
        var healthy = 0
        var moderate = 0
        var unhealthy = 0

        entries.forEach { entry ->
            when (entry.resolvedHealthRating) {
                MealHealthRating.HEALTHY -> healthy++
                MealHealthRating.MODERATE -> moderate++
                MealHealthRating.UNHEALTHY -> unhealthy++
                null -> Unit
            }
        }

        return MealFeedSummary(
            mealCount = entries.size,
            totalCarbsGrams = totalCarbs,
            averageCarbsGrams = totalCarbs / entries.size.toDouble(),
            healthyCount = healthy,
            moderateCount = moderate,
            unhealthyCount = unhealthy
        )
    }

    fun groupByDay(
        entries: List<MealFeedEntry>,
        nowEpochMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault(),
        locale: Locale = Locale.forLanguageTag("pt-BR")
    ): List<MealFeedDaySection> {
        val today = Instant.ofEpochMilli(nowEpochMs).atZone(zoneId).toLocalDate()
        val yesterday = today.minusDays(1)
        val dayFormatter = DateTimeFormatter.ofPattern("EEEE, dd MMM", locale)

        return entries
            .sortedByDescending { it.createdAtEpochMs }
            .groupBy { entry ->
                Instant.ofEpochMilli(entry.createdAtEpochMs).atZone(zoneId).toLocalDate()
            }
            .entries
            .sortedByDescending { it.key }
            .map { (date, dayEntries) ->
                val label = when (date) {
                    today -> "Hoje"
                    yesterday -> "Ontem"
                    else -> date.format(dayFormatter).replaceFirstChar { ch ->
                        if (ch.isLowerCase()) ch.titlecase(locale) else ch.toString()
                    }
                }
                MealFeedDaySection(
                    date = date,
                    headerLabel = label,
                    entries = dayEntries
                )
            }
    }

    /**
     * Sugere um título inicial amigável com base no horário em que a refeição foi registrada.
     */
    fun suggestMealTitle(
        epochMs: Long = System.currentTimeMillis(),
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val hour = Instant.ofEpochMilli(epochMs).atZone(zoneId).hour
        return when (hour) {
            in 5..10 -> "Café da manhã"
            in 11..14 -> "Almoço"
            in 15..17 -> "Lanche da tarde"
            in 18..21 -> "Jantar"
            else -> "Lanche / Ceia"
        }
    }

    fun formatTime(
        epochMs: Long,
        zoneId: ZoneId = ZoneId.systemDefault()
    ): String {
        val formatter = DateTimeFormatter.ofPattern("HH:mm")
        return Instant.ofEpochMilli(epochMs).atZone(zoneId).format(formatter)
    }
}
