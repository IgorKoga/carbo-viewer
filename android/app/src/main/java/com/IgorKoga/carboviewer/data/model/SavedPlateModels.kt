package com.IgorKoga.carboviewer.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.util.UUID

/**
 * Forma como o usuário informou a quantidade de um alimento dentro de um prato salvo.
 */
@Serializable
enum class PlateItemMeasureMode(val label: String) {
    /** Usuário informou os gramas daquele item (ex: 150 g de arroz). */
    GRAMS("Gramas"),

    /** Usuário informou em unidades caseiras (ex: 2 bifes médios). */
    UNITS("Unidades"),

    /** Usuário não pesou o item; ele divide o peso total informado para o prato. */
    AUTO_FROM_PLATE_WEIGHT("Peso do prato")
}

/**
 * Item individual que compõe um prato salvo ou a refeição repetida do dia.
 */
@Serializable
data class PlateFoodItem(
    @SerialName("id")
    val id: String = UUID.randomUUID().toString(),

    @SerialName("food_id")
    val foodId: String? = null,

    @SerialName("name")
    val name: String,

    @SerialName("category")
    val category: String = "",

    @SerialName("carbs_per_100g")
    val carbsPer100g: Double,

    @SerialName("measure_mode")
    val measureMode: PlateItemMeasureMode = PlateItemMeasureMode.GRAMS,

    /** Preenchido quando [measureMode] é [PlateItemMeasureMode.GRAMS]. */
    @SerialName("grams")
    val grams: Double? = null,

    /** Quantidade de unidades quando [measureMode] é [PlateItemMeasureMode.UNITS] (ex: 2.0). */
    @SerialName("unit_count")
    val unitCount: Double? = null,

    /** Nome da unidade caseira (ex: "bife médio", "colher de sopa"). */
    @SerialName("unit_name")
    val unitName: String = "unidade",

    /** Peso aproximado de 1 unidade em gramas. */
    @SerialName("grams_per_unit")
    val gramsPerUnit: Double = 100.0
) {
    /**
     * Retorna o peso explícito em gramas quando o item usa [PlateItemMeasureMode.GRAMS]
     * ou [PlateItemMeasureMode.UNITS], ou `null` quando depende do peso total do prato.
     */
    fun explicitGrams(): Double? = when (measureMode) {
        PlateItemMeasureMode.GRAMS -> (grams ?: 0.0).coerceAtLeast(0.0)
        PlateItemMeasureMode.UNITS -> {
            val count = (unitCount ?: 0.0).coerceAtLeast(0.0)
            val perUnit = gramsPerUnit.coerceAtLeast(0.0)
            count * perUnit
        }
        PlateItemMeasureMode.AUTO_FROM_PLATE_WEIGHT -> null
    }
}

/**
 * Prato cadastrado pelo usuário e persistido localmente para repetição rápida.
 */
@Serializable
data class SavedPlate(
    @SerialName("id")
    val id: String = UUID.randomUUID().toString(),

    @SerialName("name")
    val name: String,

    /**
     * Peso total aproximado do prato em gramas (opcional).
     * Usado principalmente quando há itens em [PlateItemMeasureMode.AUTO_FROM_PLATE_WEIGHT].
     */
    @SerialName("target_total_weight_grams")
    val targetTotalWeightGrams: Double? = null,

    @SerialName("items")
    val items: List<PlateFoodItem> = emptyList(),

    @SerialName("updated_at_epoch_ms")
    val updatedAtEpochMs: Long = System.currentTimeMillis()
)

/**
 * Sessão da refeição do dia baseada em um prato salvo, permitindo adicionar
 * ou remover itens apenas para a refeição de hoje sem sobrescrever o prato modelo.
 */
@Serializable
data class DailyMealSession(
    @SerialName("source_plate_id")
    val sourcePlateId: String,

    @SerialName("plate_name")
    val plateName: String,

    @SerialName("target_total_weight_grams")
    val targetTotalWeightGrams: Double? = null,

    @SerialName("items")
    val items: List<PlateFoodItem> = emptyList(),

    @SerialName("started_at_epoch_ms")
    val startedAtEpochMs: Long = System.currentTimeMillis()
)

/**
 * Item com peso em gramas e carboidratos já resolvidos para exibição na UI.
 */
data class ResolvedPlateItem(
    val item: PlateFoodItem,
    val resolvedGrams: Double,
    val carbsGrams: Double,
    val isEstimatedFromTotalWeight: Boolean
)

/**
 * Resultado completo do cálculo de carboidratos e pesos de um prato ou refeição do dia.
 */
data class PlateCalculationResult(
    val resolvedItems: List<ResolvedPlateItem>,
    val totalCarbsGrams: Double,
    val totalGrams: Double,
    val explicitGramsTotal: Double,
    val hasAutoWeightItems: Boolean,
    val missingTotalWeightForAutoItems: Boolean
)

/**
 * Motor puro de cálculo para pratos salvos e refeições do dia.
 *
 * Regras:
 * 1. Itens em [PlateItemMeasureMode.GRAMS] contribuem com seus gramas informados.
 * 2. Itens em [PlateItemMeasureMode.UNITS] contribuem com `unitCount * gramsPerUnit`.
 * 3. Itens em [PlateItemMeasureMode.AUTO_FROM_PLATE_WEIGHT] dividem igualmente o
 *    peso restante `(targetTotalWeightGrams - explicitGramsTotal)` quando o peso total
 *    do prato for maior que a soma dos itens explícitos.
 */
object PlateNutritionCalculator {

    fun calculate(
        items: List<PlateFoodItem>,
        targetTotalWeightGrams: Double?
    ): PlateCalculationResult {
        val explicitTotal = items.sumOf { it.explicitGrams() ?: 0.0 }
        val autoItemsCount = items.count { it.measureMode == PlateItemMeasureMode.AUTO_FROM_PLATE_WEIGHT }
        val sanitizedTarget = targetTotalWeightGrams?.takeIf { it > 0.0 }

        val perAutoItemGrams = if (autoItemsCount > 0 && sanitizedTarget != null && sanitizedTarget > explicitTotal) {
            (sanitizedTarget - explicitTotal) / autoItemsCount.toDouble()
        } else {
            0.0
        }

        val resolvedItems = items.map { item ->
            val explicit = item.explicitGrams()
            val isAuto = explicit == null
            val grams = explicit ?: perAutoItemGrams
            val carbs = if (grams > 0.0) (grams * item.carbsPer100g.coerceAtLeast(0.0)) / 100.0 else 0.0

            ResolvedPlateItem(
                item = item,
                resolvedGrams = grams,
                carbsGrams = carbs,
                isEstimatedFromTotalWeight = isAuto
            )
        }

        val totalCarbs = resolvedItems.sumOf { it.carbsGrams }
        val resolvedGramsSum = resolvedItems.sumOf { it.resolvedGrams }
        val totalGrams = if (sanitizedTarget != null && sanitizedTarget > resolvedGramsSum && autoItemsCount == 0) {
            resolvedGramsSum
        } else {
            resolvedGramsSum
        }

        val missingWeight = autoItemsCount > 0 && (sanitizedTarget == null || sanitizedTarget <= explicitTotal)

        return PlateCalculationResult(
            resolvedItems = resolvedItems,
            totalCarbsGrams = totalCarbs,
            totalGrams = totalGrams,
            explicitGramsTotal = explicitTotal,
            hasAutoWeightItems = autoItemsCount > 0,
            missingTotalWeightForAutoItems = missingWeight
        )
    }

    fun calculate(plate: SavedPlate): PlateCalculationResult =
        calculate(items = plate.items, targetTotalWeightGrams = plate.targetTotalWeightGrams)

    fun calculate(session: DailyMealSession): PlateCalculationResult =
        calculate(items = session.items, targetTotalWeightGrams = session.targetTotalWeightGrams)
}
