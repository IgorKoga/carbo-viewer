package com.IgorKoga.carboviewer.data.model

/**
 * Provedores de IA suportados na interface do aplicativo.
 *
 * O [id] é enviado ao backend Rust no cabeçalho HTTP `X-AI-Provider` para que o
 * servidor saiba para qual API (Gemini, OpenAI, Anthropic, etc.) deve formatar
 * a imagem e o prompt.
 */
enum class AiProvider(
    val id: String,
    val displayName: String,
    val defaultModel: String,
    val apiKeyHint: String
) {
    GEMINI(
        id = "gemini",
        displayName = "Google Gemini",
        defaultModel = "gemini-2.5-flash",
        apiKeyHint = "Ex: AIzaSy..."
    ),
    OPENAI(
        id = "openai",
        displayName = "OpenAI",
        defaultModel = "gpt-4o-mini",
        apiKeyHint = "Ex: sk-proj-..."
    ),
    ANTHROPIC(
        id = "anthropic",
        displayName = "Anthropic Claude",
        defaultModel = "claude-sonnet-4-5",
        apiKeyHint = "Ex: sk-ant-..."
    ),
    CUSTOM(
        id = "custom",
        displayName = "Outro / Custom",
        defaultModel = "",
        apiKeyHint = "Cole sua chave de API"
    );

    companion object {
        /** Converte o ID salvo ou vindo de texto para o enum correspondente. */
        fun fromId(id: String?): AiProvider =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: GEMINI
    }
}

/**
 * Configurações de IA escolhidas pelo usuário dentro do aplicativo.
 */
data class AiSettings(
    val provider: AiProvider = AiProvider.GEMINI,
    val model: String = AiProvider.GEMINI.defaultModel,
    val apiKey: String = ""
) {
    /** Indica se o usuário já informou uma chave de API não vazia. */
    val hasApiKey: Boolean
        get() = apiKey.isNotBlank()

    /**
     * Retorna uma versão mascarada da chave (ex: `AIza••••9xYz`) para exibir
     * na tela sem expor o segredo completo.
     */
    fun maskedApiKey(): String {
        val trimmed = apiKey.trim()
        if (trimmed.isEmpty()) return ""
        if (trimmed.length <= 8) return "••••••••"
        return "${trimmed.take(4)}••••${trimmed.takeLast(4)}"
    }
}
