package com.IgorKoga.carboviewer

import com.IgorKoga.carboviewer.data.model.InsulinSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class InsulinSettingsTest {

    @Test
    fun `funcionalidade inicia desativada e nao calcula insulina`() {
        val settings = InsulinSettings()

        assertFalse(settings.enabled)
        assertFalse(settings.isConfigured)
        assertFalse(settings.isActive)
        assertNull(settings.calculateRapidInsulinUnits(50.0))
    }

    @Test
    fun `ativado sem carboidratos configurados permanece inativo`() {
        val settings = InsulinSettings(
            enabled = true,
            insulinUnits = 1.0,
            carbsGrams = null
        )

        assertFalse(settings.isConfigured)
        assertFalse(settings.isActive)
        assertNull(settings.calculateRapidInsulinUnits(60.0))
    }

    @Test
    fun `configurado mas desativado nao retorna dose`() {
        val settings = InsulinSettings(
            enabled = false,
            insulinUnits = 1.0,
            carbsGrams = 10.0
        )

        assertTrue(settings.isConfigured)
        assertFalse(settings.isActive)
        assertNull(settings.calculateRapidInsulinUnits(56.0))
    }

    @Test
    fun `calcula insulina rapida corretamente para proporcao 1 un para 10g`() {
        val settings = InsulinSettings(
            enabled = true,
            insulinUnits = 1.0,
            carbsGrams = 10.0
        )

        assertTrue(settings.isActive)
        assertEquals(5.6, settings.calculateRapidInsulinUnits(56.0)!!, 0.001)
        assertEquals(0.0, settings.calculateRapidInsulinUnits(0.0)!!, 0.001)
    }

    @Test
    fun `calcula insulina rapida corretamente para proporcoes fracionadas`() {
        val ratio15g = InsulinSettings(
            enabled = true,
            insulinUnits = 1.0,
            carbsGrams = 15.0
        )
        assertEquals(3.0, ratio15g.calculateRapidInsulinUnits(45.0)!!, 0.001)

        val ratioFractionalUnits = InsulinSettings(
            enabled = true,
            insulinUnits = 1.5,
            carbsGrams = 10.0
        )
        assertEquals(6.0, ratioFractionalUnits.calculateRapidInsulinUnits(40.0)!!, 0.001)
    }

    @Test
    fun `rejeita valores invalidos de carboidratos no calculo`() {
        val settings = InsulinSettings(
            enabled = true,
            insulinUnits = 1.0,
            carbsGrams = 10.0
        )

        assertNull(settings.calculateRapidInsulinUnits(-5.0))
        assertNull(settings.calculateRapidInsulinUnits(Double.NaN))
        assertNull(settings.calculateRapidInsulinUnits(Double.POSITIVE_INFINITY))
    }

    @Test
    fun `parsePositiveDecimal aceita virgula e ponto e rejeita zero ou negativo`() {
        assertEquals(10.5, InsulinSettings.parsePositiveDecimal("10,5")!!, 0.001)
        assertEquals(10.5, InsulinSettings.parsePositiveDecimal("10.5")!!, 0.001)
        assertEquals(1.0, InsulinSettings.parsePositiveDecimal(" 1 ")!!, 0.001)

        assertNull(InsulinSettings.parsePositiveDecimal(""))
        assertNull(InsulinSettings.parsePositiveDecimal("0"))
        assertNull(InsulinSettings.parsePositiveDecimal("-10"))
        assertNull(InsulinSettings.parsePositiveDecimal("abc"))
    }

    @Test
    fun `formatRatioBadge formata inteiros e decimais de forma limpa`() {
        val ptBr = Locale.forLanguageTag("pt-BR")
        val wholeRatio = InsulinSettings(enabled = true, insulinUnits = 1.0, carbsGrams = 10.0)
        val decimalRatio = InsulinSettings(enabled = true, insulinUnits = 1.5, carbsGrams = 12.5)

        assertEquals("1 un / 10 g", wholeRatio.formatRatioBadge(ptBr))
        assertEquals("1,5 un / 12,5 g", decimalRatio.formatRatioBadge(ptBr))
    }
}
