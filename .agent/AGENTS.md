# AGENTS.md — Guia de Desenvolvimento para Agentes de IA (CarboViewer)

Este arquivo fornece contexto técnico, regras arquiteturais e contratos de integração para qualquer agente de IA que trabalhe no repositório **CarboViewer**.

---

## 1. Visão Geral do Projeto

**CarboViewer** é um aplicativo Android cujo objetivo é estimar a quantidade de **carboidratos** em um prato de comida a partir de uma foto, usando modelos multimodais de IA (como Google Gemini, OpenAI, Anthropic Claude ou outro provedor configurado pelo usuário).

### Modelo de Uso da IA (BYOK — *Bring Your Own Key*)
- O usuário pode escolher no próprio aplicativo Android **qual provedor de IA** deseja usar (`gemini`, `openai`, `anthropic`, `custom`), o **modelo** e inserir sua **própria chave de API**.
- A chave é salva **apenas localmente no aparelho do usuário** (`SharedPreferences` privado) e enviada ao backend Rust apenas no momento da requisição de análise via cabeçalho HTTP (`X-AI-Api-Key`).
- O backend em Rust atua como **gateway/orquestrador**: recebe a imagem + provedor + modelo + chave, adapta a chamada para a API do provedor selecionado com um prompt focado em nutrição/carboidratos e devolve um JSON padronizado para o Android.

---

## 2. Estrutura do Repositório

```text
carbo_viewer/
├── AGENTS.md                  -> Este guia para agentes de IA
├── .gitignore                 -> Regras globais do Git (protege .env, etc.)
├── android/                   -> Frontend Android (Kotlin + Jetpack Compose)
│   ├── ARCHITECTURE.md        -> Documentação detalhada da arquitetura Android
│   ├── gradle/libs.versions.toml
│   └── app/src/main/
│       ├── assets/taco_foods.json -> Base brasileira TACO/TBCA de carboidratos (por 100g)
│       └── java/com/IgorKoga/carboviewer/
│           ├── MainActivity.kt
│           ├── data/
│           │   ├── local/
│           │   │   ├── AiSettingsStorage.kt
│           │   │   └── SavedPlatesStorage.kt
│           │   ├── model/
│           │   │   ├── AiProviderConfig.kt
│           │   │   ├── BrazilianFoodModels.kt
│           │   │   ├── CarboAnalysisModels.kt
│           │   │   └── SavedPlateModels.kt
│           │   ├── network/CarboApiService.kt
│           │   ├── repository/BrazilianFoodRepository.kt
│           │   └── repository/CarboRepository.kt
│           └── ui/
│               ├── theme/
│               ├── calculator/
│               │   ├── CalculatorUiState.kt
│               │   ├── CalculatorViewModel.kt
│               │   └── CalculatorScreen.kt
│               ├── home/
│               │   ├── HomeUiState.kt
│               │   ├── HomeViewModel.kt
│               │   └── HomeScreen.kt
│               ├── plates/
│               │   ├── PlatesUiState.kt
│               │   ├── PlatesViewModel.kt
│               │   └── PlatesScreen.kt
│               └── settings/
│                   ├── SettingsUiState.kt
│                   ├── SettingsViewModel.kt
│                   └── SettingsScreen.kt
└── backend/                   -> Backend API em Rust (Axum/Tokio/Reqwest)
```

---

## 3. Contrato Oficial HTTP (`android/` ↔ `backend/`)

Qualquer alteração em endpoints, headers ou campos JSON **deve** manter sincronia entre `CarboApiService.kt` / `CarboAnalysisModels.kt` (Android) e as structs `serde` / handlers (Rust).

### `GET /health`
Verifica disponibilidade do servidor.
- **Resposta `200 OK` (`application/json`):**
```json
{
  "status": "ok"
}
```

### `POST /api/v1/analyze`
Recebe a foto do prato, o peso aproximado opcional e as credenciais/preferências da IA escolhida pelo usuário.

- **Content-Type:** `multipart/form-data`
- **Campos do formulário:**
  - `image`: bytes da imagem JPEG/PNG/WebP (obrigatório)
  - `meal_weight_grams`: número em texto plano com o peso aproximado total do prato em gramas, ex: `"400"` (opcional; quando presente, usar como referência para dimensionar as porções dos alimentos no prompt)
- **Cabeçalhos HTTP:**
  - `X-AI-Provider`: `"gemini"` | `"openai"` | `"anthropic"` | `"custom"` (obrigatório)
  - `X-AI-Model`: nome do modelo, ex: `"gemini-2.5-flash"` (opcional; se ausente, usar padrão do provedor no backend)
  - `X-AI-Api-Key`: chave da API informada pelo usuário no app (opcional apenas se o backend estiver configurado em dev local para usar `.env` como fallback; em produção ou se ausente sem fallback, retornar `401 Unauthorized` com mensagem clara)

- **Resposta esperada `200 OK` (`application/json`):**
```json
{
  "total_carbs_grams": 61.5,
  "foods": [
    {
      "name": "Arroz branco cozido",
      "estimated_portion": "150g (4 colheres de sopa)",
      "carbs_grams": 42.0
    },
    {
      "name": "Feijão carioca",
      "estimated_portion": "100g (1 concha média)",
      "carbs_grams": 14.0
    }
  ],
  "confidence": "alta",
  "notes": "Estimativa visual aproximada."
}
```

---

## 4. Diretrizes para o Frontend Android (`android/`)

### Stack e Padrões
- **Linguagem / UI:** Kotlin + Jetpack Compose + Material 3.
- **Arquitetura:** MVVM com Unidirectional Data Flow (UDF).
  - `HomeScreen` (stateful) conecta no `HomeViewModel`; `HomeScreenContent` (stateless) facilita `@Preview`.
  - Estado único imutável em `HomeUiState` exposto via `StateFlow`.
- **Rede & Serialização:** Retrofit + OkHttp + `kotlinx.serialization` (`@SerialName` em `snake_case` para bater com o Rust).
- **Imagens:** Coil 3 (`coil3.compose.AsyncImage`) + `ActivityResultContracts.PickVisualMedia` (Photo Picker nativo).
- **Persistência da Chave:** `AiSettingsStorage` (`SharedPreferences` `MODE_PRIVATE`).

### Regras Importantes para Agentes no Android
1. **Didática:** O dono do projeto está aprendendo Android. Ao criar novos arquivos/funções, mantenha KDoc e comentários concisos em português explicando o porquê das decisões.
2. **Catálogo Gradle:** Sempre declare novas dependências em `android/gradle/libs.versions.toml` antes de referenciá-las em `android/app/build.gradle.kts`.
3. **Verificação obrigatória:** Após editar código em `android/`, execute o build para garantir compilação limpa:
   ```powershell
   .\gradlew.bat :app:assembleDebug
   ```
4. **Ambiente Local:** No emulador Android, o `localhost` do host Windows é `http://10.0.2.2:3000/`. Não remova `usesCleartextTraffic="true"` durante desenvolvimento local HTTP sem orientar o usuário sobre HTTPS.

---

## 5. Diretrizes para o Backend Rust (`backend/`)

### Stack Recomendada
- `axum` (rotas HTTP e extração de `Multipart` + `HeaderMap`)
- `tokio` (runtime assíncrono)
- `reqwest` (cliente HTTP para chamar Gemini, OpenAI, Anthropic, etc.)
- `serde` + `serde_json` (serialização/deserialização estrita do contrato JSON)
- `base64` (conversão dos bytes da imagem para enviar às APIs multimodais)
- `dotenvy` (carregamento de `.env` local apenas para desenvolvimento)
- `tower-http` (CORS / tracing sem expor headers sensíveis)

### Regras Importantes para Agentes no Backend
1. **Segurança da Chave de API (CRÍTICO):**
   - **NUNCA** logar o cabeçalho `X-AI-Api-Key`, URLs com `?key=...` (atenção especial à API REST do Gemini que pode usar header `x-goog-api-key` — **prefira sempre o header `x-goog-api-key` em vez de query string** para evitar vazamento da chave em logs HTTP!).
   - **NUNCA** persistir chaves enviadas pelos usuários em disco ou banco de dados.
   - **NUNCA** commitar arquivos `.env` reais no Git.
2. **Normalização Multi-Provedor:**
   - Centralize a chamada às IAs atrás de um módulo/trait (ex: `src/ai/mod.rs` com `gemini.rs`, `openai.rs`, `anthropic.rs`) que sempre devolva o mesmo `CarboAnalysisResponse`.
   - Use **Structured Outputs / JSON Schema** quando o provedor suportar (ex: `responseMimeType: "application/json"` + `responseSchema` no Gemini) para evitar texto solto ou markdown quebrando o parser.
3. **Validação de Entrada:**
   - Limite o tamanho máximo do upload de imagem (ex: `10 MB`) e valide que a imagem não está vazia.
   - Retorne erros HTTP claros (`400`, `401`, `502`) em JSON legível.
4. **Verificação obrigatória:** Após editar código em `backend/`, execute `cargo check` e `cargo test`.
