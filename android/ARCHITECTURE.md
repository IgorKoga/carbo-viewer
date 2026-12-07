# Documentação da Base — CarboViewer (Android + Rust + Gemini)

Este guia explica cada parte da base do aplicativo Android criada em Kotlin + Jetpack Compose, e como ela se conecta ao futuro backend em Rust.

---

## 1. Estrutura de Pastas e Responsabilidades

```text
app/src/main/
├── AndroidManifest.xml                  -> Permissões (INTERNET), FileProvider (câmera)
├── assets/
│   └── taco_foods.json                  -> Base brasileira TACO/TBCA de carboidratos (por 100g)
└── java/com/IgorKoga/carboviewer/
    ├── MainActivity.kt                  -> Navegação por abas (Foto / Meus Pratos / Por Gramas) e Configurações
    ├── data/
    │   ├── local/
    │   │   ├── AiSettingsStorage.kt     -> Salva provedor, modelo e chave de API no aparelho
    │   │   └── SavedPlatesStorage.kt    -> Salva pratos cadastrados e refeição do dia no aparelho
    │   ├── model/
    │   │   ├── AiProviderConfig.kt      -> Enum de provedores (Gemini, OpenAI, Claude, Custom)
    │   │   ├── BrazilianFoodModels.kt   -> Modelos da base TACO, medidas caseiras e perfis de refeição
    │   │   ├── CarboAnalysisModels.kt   -> Classes Kotlin que espelham o JSON retornado pelo Rust
    │   │   └── SavedPlateModels.kt      -> Modelos de pratos salvos e motor PlateNutritionCalculator
    │   ├── network/
    │   │   └── CarboApiService.kt       -> Contrato HTTP (Retrofit) e configuração da URL base
    │   └── repository/
    │       ├── BrazilianFoodRepository.kt -> Busca alimentos TACO e estima carboidratos por gramas
    │       └── CarboRepository.kt       -> Lê os bytes da foto (Uri) e envia ao servidor Rust
    └── ui/
        ├── theme/                       -> Cores, tipografia e tema Material 3
        ├── calculator/
        │   ├── CalculatorUiState.kt     -> Estado da calculadora offline por gramas (TACO)
        │   ├── CalculatorViewModel.kt   -> Calcula carboidratos pelo peso total ou por item
        │   └── CalculatorScreen.kt      -> Aba "Por Gramas"
        ├── home/
        │   ├── HomeUiState.kt           -> Define os estados da tela principal (foto, peso e análise)
        │   ├── HomeViewModel.kt         -> Coordena foto, peso aproximado e envio para análise
        │   └── HomeScreen.kt            -> Aba "Foto" com câmera, galeria e peso opcional
        ├── plates/
        │   ├── PlatesUiState.kt         -> Estado da lista, editor de prato e refeição do dia
        │   ├── PlatesViewModel.kt       -> CRUD de pratos salvos e repetição diária editável
        │   └── PlatesScreen.kt          -> Aba "Meus Pratos" (entre Foto e Por Gramas)
        └── settings/
            ├── SettingsUiState.kt       -> Estado da tela de Configurações e teste /health
            ├── SettingsViewModel.kt     -> Salva provedor/chave e testa conexão com Rust
            └── SettingsScreen.kt        -> Seção dedicada para configurar IA e chave de API
```

---

## 2. Como os dados fluem no app (MVVM + UDF)

O projeto usa o padrão oficial do Android (**MVVM com Unidirectional Data Flow**):

1. **Usuário toca no ícone de engrenagem** no topo da `HomeScreen` para abrir a `SettingsScreen`.
   - Lá ele escolhe o provedor (`Gemini`, `OpenAI`, `Claude` ou `Outro`), o modelo e cola sua chave de API.
   - `AiSettingsStorage` salva esses dados localmente no dispositivo (`SharedPreferences` privado).
2. **Na `HomeScreen`, usuário toca em "Escolher foto"**.
   - O `PickVisualMedia` (seletor nativo do Android) abre a galeria sem exigir permissões manuais de armazenamento.
   - O Android devolve uma `Uri` (um endereço seguro apontando para a imagem).
3. **`HomeViewModel.onImageSelected(uri)`** salva essa `Uri` dentro do `HomeUiState`.
4. **Usuário toca em "Analisar"**:
   - `HomeViewModel.analyzeSelectedImage()` muda `analysisState` para `Loading`.
   - Chama `CarboRepository.analyzePlate(imageUri, aiSettings)` em uma coroutine (`viewModelScope.launch`).
5. **`CarboRepository`** (na thread `Dispatchers.IO`):
   - Lê os bytes da imagem usando `context.contentResolver.openInputStream(uri)`.
   - Monta um formulário `multipart/form-data` com o campo `"image"`.
   - Envia via Retrofit para `POST http://10.0.2.2:3000/api/v1/analyze` com os cabeçalhos `X-AI-Provider`, `X-AI-Model` e `X-AI-Api-Key`.
6. **Resposta volta para o `HomeViewModel`**:
   - Se deu certo: atualiza `analysisState` para `Success(response)`.
   - Se deu erro (ex: servidor desligado ou chave inválida): atualiza para `Error(message)`.
7. **`HomeScreen`** observa `uiState` via `collectAsState()` e redesenha a interface automaticamente.

---

## 3. Contrato HTTP esperado pelo Backend em Rust

O app Android foi configurado para conversar com o servidor Rust usando duas rotas:

### `GET /health`
Usada para checar se o servidor está online.
```json
{
  "status": "ok"
}
```

### `POST /api/v1/analyze`
- **Content-Type:** `multipart/form-data`
- **Campo do arquivo:** `image` (bytes da imagem JPEG/PNG do prato)
- **Cabeçalhos enviados pelo app:**
  - `X-AI-Provider`: `"gemini"` | `"openai"` | `"anthropic"` | `"custom"`
  - `X-AI-Model`: nome do modelo escolhido (opcional)
  - `X-AI-Api-Key`: chave de API inserida pelo usuário (opcional em dev se o servidor usar `.env`)
- **Resposta esperada (`200 OK`, `application/json`):**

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

### Exemplo mínimo de structs em Rust (`serde`)
No seu backend Rust (por exemplo usando `axum` + `serde` + `reqwest` para chamar a API do Gemini), as structs equivalentes ficam assim:

```rust
use serde::Serialize;

#[derive(Serialize)]
pub struct CarboAnalysisResponse {
    pub total_carbs_grams: f64,
    pub foods: Vec<DetectedFood>,
    pub confidence: Option<String>,
    pub notes: Option<String>,
}

#[derive(Serialize)]
pub struct DetectedFood {
    pub name: String,
    pub estimated_portion: String,
    pub carbs_grams: f64,
}
```

---

## 4. Endereço do Servidor (Emulador vs Celular Físico)

Em `CarboApiService.kt`, a URL padrão é:
```kotlin
private const val BASE_URL = "http://10.0.2.2:3000/"
```

- **No Emulador do Android Studio:** `10.0.2.2` é o IP especial que aponta para o `localhost` (`127.0.0.1`) da sua máquina Windows.
- **No Celular Físico (via USB/Wi-Fi):** troque `10.0.2.2` pelo IP local do seu computador na rede Wi-Fi (ex: `http://192.168.1.15:3000/`).

---

## 5. Próximos Passos Sugeridos

1. **Testar os Previews no Android Studio:** abra `HomeScreen.kt` e clique em **Split** no canto superior direito do editor para ver os 3 estados da tela (`Tela Inicial`, `Resultado da Análise`, `Estado de Erro`).
2. **Rodar o app no Emulador:** clique em **Run** (`Shift + F10`) e teste selecionar uma imagem e usar o botão de simulação.
3. **Criar o backend em Rust:** em uma pasta irmã (ex: `carbo_viewer/backend`), subir o servidor Axum na porta `3000` recebendo o campo `image` em `POST /api/v1/analyze` e encaminhando para a API do Gemini com *Structured Outputs* (JSON).
4. **Adicionar Câmera direta (opcional):** depois que a galeria + backend estiverem redondos, adicionar um botão para tirar foto direto com `ActivityResultContracts.TakePicture()` + `FileProvider`.
