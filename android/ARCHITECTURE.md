# Documentação da Arquitetura — CarboViewer (Android)

Este guia explica a estrutura do aplicativo Android em Kotlin + Jetpack Compose, o fluxo de dados (MVVM + UDF) e como o app se comunica diretamente com as APIs multimodais de IA a partir do celular.

---

## 1. Estrutura de Pastas e Responsabilidades

```text
app/src/main/
├── AndroidManifest.xml                  -> Permissões (INTERNET), FileProvider (câmera)
├── assets/
│   └── taco_foods.json                  -> Base brasileira TACO/TBCA de carboidratos (por 100g)
├── res/
│   ├── drawable/                        -> Ícone adaptativo "Optical Plate Aperture" (background, foreground, monochrome)
│   ├── font/                            -> Fontes locais offline Outfit e JetBrains Mono (.ttf)
│   ├── values/                          -> Paleta XML e tema de abertura Light (windowBackground)
│   └── values-night/                    -> Tema de abertura Dark (windowBackground grafite fosco)
└── java/com/IgorKoga/carboviewer/
    ├── MainActivity.kt                  -> Navegação por Floating Pill Dock (Foto / Pratos / Gramas), Tema e Configurações
    ├── data/
    │   ├── local/
    │   │   ├── AiSettingsStorage.kt     -> Salva provedor, modelo, URL customizada e chave de API no aparelho
    │   │   ├── SavedPlatesStorage.kt    -> Salva pratos cadastrados e refeição do dia no aparelho
    │   │   └── ThemeSettingsStorage.kt  -> Salva preferência de tema (Sistema / Claro / Escuro)
    │   ├── model/
    │   │   ├── AiProviderConfig.kt      -> Enum de provedores (Gemini, OpenAI, Claude, Custom) e AiSettings
    │   │   ├── BrazilianFoodModels.kt   -> Modelos da base TACO, medidas caseiras e perfis de refeição
    │   │   ├── CarboAnalysisModels.kt   -> Classes Kotlin que espelham o JSON estruturado retornado pela IA
    │   │   ├── SavedPlateModels.kt      -> Modelos de pratos salvos e motor PlateNutritionCalculator
    │   │   └── ThemeMode.kt             -> Enum ThemeMode (SYSTEM, LIGHT, DARK)
    │   ├── network/
    │   │   └── DirectAiAnalyzer.kt      -> Cliente HTTP direto (OkHttp) para Gemini, OpenAI, Anthropic e Custom
    │   └── repository/
    │       ├── BrazilianFoodRepository.kt -> Busca alimentos TACO e estima carboidratos por gramas (offline)
    │       └── CarboRepository.kt       -> Otimiza a foto no dispositivo e chama a API de IA via DirectAiAnalyzer
    └── ui/
        ├── theme/                       -> Paleta Mineral Zinc + Esmeralda Botânico, Outfit + JetBrains Mono, Shapes e Theme
        ├── components/
        │   └── CarboComponents.kt       -> Biblioteca compartilhada de UI (headers, painéis, inputs, shimmer, métricas)
        ├── calculator/
        │   ├── CalculatorUiState.kt     -> Estado da calculadora offline por gramas (TACO)
        │   ├── CalculatorViewModel.kt   -> Calcula carboidratos pelo peso total ou por item
        │   └── CalculatorScreen.kt      -> Aba "Gramas"
        ├── home/
        │   ├── HomeUiState.kt           -> Define os estados da tela principal (foto, peso e análise)
        │   ├── HomeViewModel.kt         -> Coordena foto, peso aproximado e envio direto para análise
        │   └── HomeScreen.kt            -> Aba "Foto" com visor óptico, câmera, galeria e skeleton shimmer
        ├── plates/
        │   ├── PlatesUiState.kt         -> Estado da lista, editor de prato e refeição do dia
        │   ├── PlatesViewModel.kt       -> CRUD de pratos salvos e repetição diária editável
        │   └── PlatesScreen.kt          -> Aba "Pratos" (pratos salvos e repetição diária)
        └── settings/
            ├── SettingsUiState.kt       -> Estado da tela de Configurações e teste direto de conexão
            ├── SettingsViewModel.kt     -> Salva credenciais e valida conexão direto com o provedor
            └── SettingsScreen.kt        -> Seção de Aparência (tema), IA/BYOK e diagnóstico direto
```

---

## 2. Como os dados fluem no app (MVVM + UDF)

O projeto segue o padrão oficial do Android (**MVVM com Unidirectional Data Flow**):

1. **Configuração de Tema e IA (`SettingsScreen`):**
   - O usuário escolhe o tema (**Sistema**, **Claro** ou **Escuro**), salvo por `ThemeSettingsStorage`.
   - Escolhe o provedor (`Gemini`, `OpenAI`, `Claude` ou `Outro / Custom`), o modelo e cola sua chave de API.
   - `AiSettingsStorage` salva esses dados localmente no dispositivo (`SharedPreferences` privado).
2. **Seleção da foto (`HomeScreen`):**
   - `PickVisualMedia` (galeria) ou `TakePicture` + `FileProvider` (câmera) devolve uma `Uri` segura.
   - `HomeViewModel.onImageSelected(uri)` atualiza o `HomeUiState`.
3. **Análise direta no celular (`CarboRepository` + `DirectAiAnalyzer`):**
   - `HomeViewModel.analyzeSelectedImage()` muda `analysisState` para `Loading`.
   - `CarboRepository` (em `Dispatchers.IO`) lê a imagem, redimensiona para no máximo `1280px` e comprime em JPEG.
   - `DirectAiAnalyzer` envia a imagem em Base64 + prompt nutricional (com JSON Schema no Gemini ou `json_object` na OpenAI) diretamente via HTTPS para o provedor escolhido, usando apenas cabeçalhos seguros (`x-goog-api-key`, `Authorization: Bearer`, `x-api-key`).
4. **Atualização reativa da UI:**
   - O resultado (`Success` ou `Error`) volta para o `HomeViewModel`, que atualiza o `StateFlow`.
   - `HomeScreen` observa o estado via `collectAsState()` e exibe a decomposição dos alimentos.

---

## 3. Formato JSON padronizado da Análise

Independentemente do provedor escolhido, `DirectAiAnalyzer` solicita e converte a resposta para o contrato `CarboAnalysisResponse`:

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

## 4. Design System e Identidade Visual

Toda a camada visual do aplicativo — do ícone adaptativo (*Optical Plate Aperture*) à paleta calibrada (**Mineral Zinc + Esmeralda Botânico**), tipografia offline (**Outfit + JetBrains Mono**), Floating Pill Dock e componentes compartilhados em `ui/components/CarboComponents.kt` — está detalhada em [DESIGN_SYSTEM.md](DESIGN_SYSTEM.md).

---

## 5. Verificação e Previews no Android Studio

1. **Testar os Previews no Android Studio:** abra `HomeScreen.kt`, `PlatesScreen.kt`, `CalculatorScreen.kt` ou `SettingsScreen.kt` e clique em **Split** para visualizar os estados Light/Dark sem precisar rodar o emulador.
2. **Compilar e testar pela linha de comando:**
   ```powershell
   cd android
   .\gradlew.bat :app:assembleDebug :app:testDebugUnitTest
   ```
3. **Rodar o app no Emulador ou Celular:** clique em **Run** (`Shift + F10`), configure sua chave de API em **Configurações** e teste a análise por foto ou as abas offline **Pratos** e **Gramas**.
