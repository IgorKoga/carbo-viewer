# AGENTS.md — Guia de Desenvolvimento para Agentes de IA (CarboViewer)

Este arquivo fornece contexto técnico, regras arquiteturais e padrões de código para qualquer agente de IA que trabalhe no repositório **CarboViewer**.

---

## 1. Visão Geral do Projeto

**CarboViewer** é um aplicativo Android autônomo cujo objetivo é estimar a quantidade de **carboidratos** em um prato de comida a partir de uma foto, usando modelos multimodais de IA (Google Gemini, OpenAI, Anthropic Claude ou endpoint customizado compatível), além de contar com calculadora offline baseada na tabela brasileira **TACO/TBCA** e gerenciamento de pratos salvos.

### Modelo de Uso da IA (BYOK — *Bring Your Own Key*)
- O usuário escolhe no próprio aplicativo Android **qual provedor de IA** deseja usar (`gemini`, `openai`, `anthropic`, `custom`), o **modelo** e insere sua **própria chave de API**.
- A chave é salva **apenas localmente no aparelho do usuário** (`SharedPreferences` `MODE_PRIVATE`) e enviada diretamente do celular via HTTPS para a API oficial do provedor selecionado (sem servidor intermediário).

---

## 2. Estrutura do Repositório

```text
carbo_viewer/
├── .agent/AGENTS.md           -> Este guia para agentes de IA
├── .gitignore                 -> Regras globais do Git
├── README.md                  -> Visão geral do projeto
├── logo/                      -> Ativos de identidade visual
└── android/                   -> Aplicativo Android (Kotlin + Jetpack Compose)
    ├── ARCHITECTURE.md        -> Documentação detalhada da arquitetura Android
    ├── DESIGN_SYSTEM.md       -> Guia do Design System (ícone, paleta, tipografia e componentes)
    ├── gradle/libs.versions.toml
    └── app/src/main/
        ├── assets/taco_foods.json -> Base brasileira TACO/TBCA de carboidratos (por 100g)
        ├── res/font/              -> Fontes offline Outfit e JetBrains Mono (.ttf)
        └── java/com/IgorKoga/carboviewer/
            ├── MainActivity.kt
            ├── data/
            │   ├── local/
            │   │   ├── AiSettingsStorage.kt
            │   │   ├── SavedPlatesStorage.kt
            │   │   └── ThemeSettingsStorage.kt
            │   ├── model/
            │   │   ├── AiProviderConfig.kt
            │   │   ├── BrazilianFoodModels.kt
            │   │   ├── CarboAnalysisModels.kt
            │   │   ├── SavedPlateModels.kt
            │   │   └── ThemeMode.kt
            │   ├── network/DirectAiAnalyzer.kt
            │   ├── repository/BrazilianFoodRepository.kt
            │   └── repository/CarboRepository.kt
            └── ui/
                ├── theme/         -> Color.kt, Type.kt, Shape.kt, Theme.kt
                ├── components/
                │   └── CarboComponents.kt -> Biblioteca compartilhada de UI
                ├── calculator/
                │   ├── CalculatorUiState.kt
                │   ├── CalculatorViewModel.kt
                │   └── CalculatorScreen.kt
                ├── home/
                │   ├── HomeUiState.kt
                │   ├── HomeViewModel.kt
                │   └── HomeScreen.kt
                ├── plates/
                │   ├── PlatesUiState.kt
                │   ├── PlatesViewModel.kt
                │   └── PlatesScreen.kt
                └── settings/
                    ├── SettingsUiState.kt
                    ├── SettingsViewModel.kt
                    └── SettingsScreen.kt
```

---

## 3. Diretrizes para o Frontend Android (`android/`)

### Stack e Padrões
- **Linguagem / UI:** Kotlin + Jetpack Compose + Material 3.
- **Arquitetura:** MVVM com Unidirectional Data Flow (UDF).
  - `HomeScreen` (stateful) conecta no `HomeViewModel`; `HomeScreenContent` (stateless) facilita `@Preview`.
  - Estado único imutável exposto via `StateFlow`.
- **Rede & Serialização:** OkHttp + `kotlinx.serialization` em `DirectAiAnalyzer.kt` (com Structured Outputs no Gemini e `json_object` na OpenAI).
- **Imagens:** Coil 3 (`coil3.compose.AsyncImage`) + `ActivityResultContracts.PickVisualMedia` / `TakePicture`.
- **Persistência Local:** `AiSettingsStorage`, `SavedPlatesStorage` e `ThemeSettingsStorage` (`SharedPreferences` `MODE_PRIVATE`).

### Regras Importantes para Agentes
1. **Segurança da Chave de API (CRÍTICO):**
   - **NUNCA** logar a `apiKey` (`Log.d`, `println`, etc.) nem enviá-la via query string (`?key=...`). Use exclusivamente cabeçalhos HTTPS (`x-goog-api-key`, `Authorization: Bearer`, `x-api-key`).
2. **Didática:** O dono do projeto está aprendendo Android. Ao criar novos arquivos/funções, mantenha KDoc e comentários concisos em português explicando o porquê das decisões.
3. **Catálogo Gradle:** Sempre declare novas dependências em `android/gradle/libs.versions.toml` antes de referenciá-las em `android/app/build.gradle.kts`.
4. **Verificação obrigatória:** Após editar código em `android/`, execute o build e os testes para garantir compilação limpa:
   ```powershell
   .\gradlew.bat :app:assembleDebug :app:testDebugUnitTest
   ```
5. **Consistência Visual (`DESIGN_SYSTEM.md`):** Ao criar ou editar telas Android, reutilize os componentes de `ui/components/CarboComponents.kt` (`CarboPanel`, `EditorialScreenHeader`, `SubFlowHeader`, `LabeledFieldBlock`, `TactilePrimaryButton`, `CarboSegmentedControl`, `AnimatedCarbMetric`, `HairlineSectionHeader`, `ShimmerBox`), mantenha a paleta Mineral Zinc + acento único Esmeralda Botânico (`CarboTheme.colors`), use `CarboMonoStyles` para números/gramas e nunca insira emojis na UI.
