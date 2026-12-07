/// Prompt enviado ao modelo multimodal para estimar carboidratos a partir da foto do prato.
///
/// Centralizar o prompt neste módulo facilita ajustes de instrução, formato de saída
/// e regras de estimativa sem poluir o código das rotas HTTP.
pub const CARBO_ANALYSIS_PROMPT: &str = r#"Identifique os alimentos neste prato e estime os carboidratos em gramas.
Quando não for possível estimar com precisão a quantidade de um alimento, informe a faixa de quantidades possíveis (ex.: "180g a 250g") no nome ou na descrição do alimento e considere essa faixa na estimativa.
Responda APENAS com um JSON válido no formato: {"alimentos": [{"nome": "...", "carboidratos_g": 0.0}], "total_carboidratos_g": 0.0}"#;
