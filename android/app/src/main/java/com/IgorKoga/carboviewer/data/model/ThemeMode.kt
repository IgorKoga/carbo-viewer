package com.IgorKoga.carboviewer.data.model

/**
 * Opções de aparência do aplicativo disponíveis nas Configurações.
 *
 * - [SYSTEM]: acompanha automaticamente o modo claro/escuro do Android.
 * - [LIGHT]: força o tema claro (Mineral Zinc).
 * - [DARK]: força o tema escuro (Grafite Fosco).
 */
enum class ThemeMode(val id: String, val label: String) {
    SYSTEM("system", "Sistema"),
    LIGHT("light", "Claro"),
    DARK("dark", "Escuro");

    companion object {
        fun fromId(id: String?): ThemeMode =
            entries.firstOrNull { it.id == id } ?: SYSTEM
    }
}
