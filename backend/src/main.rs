//! Backend do Carbo Viewer.
//!
//! Servidor HTTP em Rust (usando Axum) que atua como ponte segura entre
//! o app Android (Kotlin) e a API do Gemini:
//! 1. Recebe a foto do prato em Base64 enviada pelo app.
//! 2. Envia a imagem + prompt para a API do Gemini usando a `GEMINI_API_KEY` do servidor.
//! 3. Faz o parse da resposta em JSON estruturado e devolve para o app.

mod prompt;

use axum::{http::StatusCode, routing::post, Json, Router};
use serde::{Deserialize, Serialize};

/// Modelo do Gemini usado para analisar as imagens.
const GEMINI_MODEL: &str = "gemini-4-hydrogen";

/// Dados esperados na requisição `POST /analisar` vinda do app Android.
#[derive(Deserialize)]
struct ImagemRequest {
    /// Imagem codificada em Base64 (sem o prefixo `data:image/...;base64,`).
    imagem_base64: String,
    /// Tipo MIME da imagem, por exemplo: `"image/jpeg"` ou `"image/png"`.
    mime_type: String,
}

/// Representa um alimento individual identificado no prato.
#[derive(Serialize, Deserialize)]
struct Alimento {
    /// Nome do alimento (ex: `"Arroz branco"`).
    nome: String,
    /// Quantidade estimada de carboidratos em gramas.
    carboidratos_g: f32,
}

/// Resposta final devolvida em JSON para o app Android.
#[derive(Serialize, Deserialize)]
struct AnaliseResponse {
    /// Lista de alimentos identificados na foto.
    alimentos: Vec<Alimento>,
    /// Soma total estimada de carboidratos do prato em gramas.
    total_carboidratos_g: f32,
}

#[tokio::main]
async fn main() {
    // Carrega o arquivo .env em desenvolvimento local;
    // em produção (Docker/servidor), usa as variáveis de ambiente do sistema.
    dotenvy::dotenv().ok();

    // Define as rotas da API. Aqui temos apenas `POST /analisar`.
    let app = Router::new().route("/analisar", post(analisar_prato));

    // `0.0.0.0:3000` permite conexões tanto do próprio PC quanto do emulador Android (10.0.2.2).
    let listener = tokio::net::TcpListener::bind("0.0.0.0:3000")
        .await
        .expect("Falha ao abrir a porta 3000");

    println!("Servidor rodando em http://0.0.0.0:3000");
    axum::serve(listener, app)
        .await
        .expect("Erro ao executar o servidor");
}

/// Handler da rota `POST /analisar`.
///
/// Recebe `Json<ImagemRequest>` do frontend, consulta a API do Gemini
/// e retorna `Json<AnaliseResponse>` ou um erro HTTP `(StatusCode, String)`.
async fn analisar_prato(
    Json(payload): Json<ImagemRequest>,
) -> Result<Json<AnaliseResponse>, (StatusCode, String)> {
    // Busca a chave da API do Gemini nas variáveis de ambiente.
    let api_key = std::env::var("GEMINI_API_KEY").map_err(|_| {
        (
            StatusCode::INTERNAL_SERVER_ERROR,
            "Defina a variável GEMINI_API_KEY no arquivo .env".to_string(),
        )
    })?;

    let client = reqwest::Client::new();

    // Monta o corpo da requisição multimodal para o Gemini:
    // - Uma parte de texto com as instruções (prompt)
    // - Uma parte com a imagem em Base64 (`inline_data`)
    // - `response_mime_type: "application/json"` força o modelo a responder só em JSON.
    let body = serde_json::json!({
        "contents": [{
            "parts": [
                {
                    "text": prompt::CARBO_ANALYSIS_PROMPT
                },
                {
                    "inline_data": {
                        "mime_type": payload.mime_type,
                        "data": payload.imagem_base64
                    }
                }
            ]
        }],
        "generationConfig": {
            "response_mime_type": "application/json"
        }
    });

    let url = format!(
        "https://generativelanguage.googleapis.com/v1beta/models/{GEMINI_MODEL}:generateContent?key={api_key}"
    );

    // Envia a requisição POST para o Gemini e aguarda a resposta em JSON.
    let res: serde_json::Value = client
        .post(&url)
        .json(&body)
        .send()
        .await
        .map_err(|e| (StatusCode::BAD_GATEWAY, format!("Erro ao chamar Gemini: {e}")))?
        .json()
        .await
        .map_err(|e| (StatusCode::BAD_GATEWAY, format!("Resposta inválida do Gemini: {e}")))?;

    // Navega na estrutura padrão de resposta do Gemini até o texto gerado.
    let texto_json = res["candidates"][0]["content"]["parts"][0]["text"]
        .as_str()
        .ok_or_else(|| {
            (
                StatusCode::BAD_GATEWAY,
                format!("Formato inesperado do Gemini: {res}"),
            )
        })?;

    // Converte a string JSON retornada pelo Gemini para a struct `AnaliseResponse`.
    let resultado: AnaliseResponse = serde_json::from_str(texto_json).map_err(|e| {
        (
            StatusCode::INTERNAL_SERVER_ERROR,
            format!("Erro ao fazer parse do JSON: {e}"),
        )
    })?;

    // Retorna HTTP 200 OK com o JSON serializado para o app Android.
    Ok(Json(resultado))
}
