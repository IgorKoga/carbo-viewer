package com.IgorKoga.carboviewer.data.model

import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

/**
 * Configuração local do cálculo de insulina rápida por carboidratos.
 *
 * Representa a proporção pessoal configurada pelo usuário (por exemplo,
 * `1 un` de insulina rápida para cada `10 g` de carboidrato).
 *
 * Por segurança, a funcionalidade só fica ativa na tela principal quando:
 * 1. O usuário habilita explicitamente o recurso após ler o aviso ([enabled] == true); e
 * 2. Os valores numéricos do fator de sensibilidade são válidos e maiores que zero ([isConfigured] == true).
 */
data class InsulinSettings(
    /** Indica se o usuário ativou a exibição do cálculo na tela principal. */
    val enabled: Boolean = false,

    /** Quantidade de unidades de insulina rápida da proporção (padrão: 1 un). */
    val insulinUnits: Double? = DEFAULT_INSULIN_UNITS,

    /** Quantidade de gramas de carboidrato coberta por [insulinUnits] (ex: 10 g). */
    val carbsGrams: Double? = null
) {
    /** Verdadeiro quando ambos os valores da proporção foram preenchidos e são maiores que zero. */
    val isConfigured: Boolean
        get() = insulinUnits.isPositiveFinite() && carbsGrams.isPositiveFinite()

    /**
     * Verdadeiro apenas quando o recurso está explicitamente ativado E configurado.
     * Controla se a seção de insulina rápida aparece na tela principal.
     */
    val isActive: Boolean
        get() = enabled && isConfigured

    /**
     * Calcula a estimativa de unidades de insulina rápida para [totalCarbsGrams]
     * seguindo a regra de três: `(totalCarbsGrams / carbsGrams) * insulinUnits`.
     *
     * Retorna `null` se o recurso não estiver ativo/configurado ou se o total de carboidratos for inválido.
     */
    fun calculateRapidInsulinUnits(totalCarbsGrams: Double): Double? {
        if (!isActive || !totalCarbsGrams.isFinite() || totalCarbsGrams < 0.0) return null
        val units = insulinUnits ?: return null
        val carbs = carbsGrams ?: return null
        return (totalCarbsGrams / carbs) * units
    }

    /** Formata a proporção de forma compacta para badges (ex: `"1 un / 10 g"`). */
    fun formatRatioBadge(locale: Locale = Locale.getDefault()): String? {
        if (!isConfigured) return null
        val unitsText = formatCompactDecimal(insulinUnits!!, locale)
        val carbsText = formatCompactDecimal(carbsGrams!!, locale)
        return "$unitsText un / $carbsText g"
    }

    companion object {
        const val DEFAULT_INSULIN_UNITS = 1.0

        /**
         * Converte texto digitado pelo usuário (aceitando vírgula ou ponto) em um número
         * positivo finito; retorna `null` para entradas vazias, inválidas ou menores/iguais a zero.
         */
        fun parsePositiveDecimal(input: String): Double? {
            val normalized = input.trim().replace(',', '.')
            if (normalized.isEmpty()) return null
            return normalized.toDoubleOrNull()?.takeIf { it.isFinite() && it > 0.0 }
        }

        /**
         * Formata números removendo casas decimais desnecessárias (ex: `1.0` -> `"1"`, `1.5` -> `"1,5"`).
         */
        fun formatCompactDecimal(value: Double, locale: Locale = Locale.getDefault()): String {
            val roundedWhole = value.roundToLong()
            if (abs(value - roundedWhole.toDouble()) < 1e-6) {
                return roundedWhole.toString()
            }
            val formatted = String.format(locale, "%.2f", value)
            val decimalSep = formatted.firstOrNull { !it.isDigit() && it != '-' } ?: '.'
            return formatted
                .trimEnd('0')
                .trimEnd(decimalSep)
        }

        private fun Double?.isPositiveFinite(): Boolean =
            this != null && this.isFinite() && this > 0.0
    }
}
