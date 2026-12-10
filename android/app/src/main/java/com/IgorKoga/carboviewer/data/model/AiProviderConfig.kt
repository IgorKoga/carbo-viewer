package com.IgorKoga.carboviewer.data.model

/**
 * Provedores de IA suportados diretamente pelo aplicativo Android (sem necessidade de PC).
 */
enum class AiProvider(
    val id: String,
    val displayName: String,
    val defaultModel: String,
    val suggestedModels: List<String>,
    val apiKeyHint: String
) {
    GEMINI(
        id = "gemini",
        displayName = "Google Gemini",
        defaultModel = "gemini-4-hydrogen",
        suggestedModels = listOf(
            "gemini-4-hydrogen",
            "gemini-4-carbon",
            "gemini-4-neon"
        ),
        apiKeyHint = "Ex: AIzaSy..."
    ),
    OPENAI(
        id = "openai",
        displayName = "OpenAI",
        defaultModel = "gpt-4o-mini",
        suggestedModels = listOf(
            "gpt-4o-mini",
            "gpt-4o"
        ),
        apiKeyHint = "Ex: sk-proj-..."
    ),
    ANTHROPIC(
        id = "anthropic",
        displayName = "Anthropic Claude",
        defaultModel = "claude-sonnet-4-5",
        suggestedModels = listOf(
            "claude-sonnet-4-5",
            "claude-haiku-4-5"
        ),
        apiKeyHint = "Ex: sk-ant-..."
    ),
    CUSTOM(
        id = "custom",
        displayName = "Outro / Custom",
        defaultModel = "",
        suggestedModels = emptyList(),
        apiKeyHint = "Cole sua chave de API"
    );

    companion object {
        /** Converte o ID salvo ou vindo de texto para o enum correspondente. */
        fun fromId(id: String?): AiProvider =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: GEMINI
    }
}

/**
 * Configurações de IA escolhidas pelo usuário e armazenadas apenas no aparelho.
 */
data class AiSettings(
    val provider: AiProvider = AiProvider.GEMINI,
    val model: String = AiProvider.GEMINI.defaultModel,
    val apiKey: String = "",
    val customBaseUrl: String = ""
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
