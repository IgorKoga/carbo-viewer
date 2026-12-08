# CarboViewer

Aplicativo Android autônomo para estimar a quantidade de **carboidratos** em um prato de comida a partir de uma foto usando IA multimodal (Google Gemini, OpenAI, Anthropic Claude ou endpoint customizado compatível com OpenAI), além de oferecer consulta offline à base brasileira **TACO/TBCA**, calculadora por gramas e gerenciamento de pratos salvos.

---

## Estrutura do Repositório

```text
carbo_viewer/
├── android/                   # Aplicativo Android (Kotlin + Jetpack Compose)
│   ├── ARCHITECTURE.md        # Documentação detalhada da arquitetura Android
│   ├── DESIGN_SYSTEM.md       # Guia visual: ícone, paleta, tipografia e componentes
│   └── app/src/main/assets/
│       └── taco_foods.json    # Base brasileira TACO/TBCA de carboidratos (por 100g)
├── logo/                      # Ativos e referências da identidade visual
├── .gitignore
├── LICENSE
└── README.md
```

---

## Tecnologias Utilizadas

- **Android (`android/`):** Kotlin, Jetpack Compose, Material 3, Design System próprio (`Outfit` + `JetBrains Mono`, paleta Mineral Zinc + Esmeralda Botânico), arquitetura MVVM (UDF com `StateFlow`), OkHttp + `kotlinx.serialization`, Coil 3 (`minSdk 26`).
- **IA Multimodal (BYOK — *Bring Your Own Key*):** O próprio aplicativo envia a foto otimizada diretamente via HTTPS para o provedor escolhido pelo usuário (`Gemini`, `OpenAI`, `Anthropic` ou endpoint compatível), sem depender de servidor intermediário no PC.

---

## Como Rodar

Pré-requisitos: Android Studio (ou JDK 11+ com Android SDK configurado).

1. Abra a pasta `android/` no Android Studio ou compile pela linha de comando:
   ```powershell
   cd android
   .\gradlew.bat :app:assembleDebug
   ```
2. Instale no emulador ou celular físico.
3. No aplicativo, abra **Configurações** (ícone de engrenagem), escolha seu provedor de IA, informe sua **Chave de API** e toque em **Salvar credenciais**.
4. As abas **Pratos** e **Gramas (TACO)** funcionam 100% offline.
5. Mais detalhes sobre os módulos, fluxo de dados e persistência local estão em [android/ARCHITECTURE.md](android/ARCHITECTURE.md), e o guia de identidade visual/componentes em [android/DESIGN_SYSTEM.md](android/DESIGN_SYSTEM.md).

---

## Segurança e Privacidade

- Sua chave de API fica armazenada **apenas localmente no aparelho** (`SharedPreferences` `MODE_PRIVATE`) e é enviada diretamente via cabeçalho HTTPS para o provedor de IA selecionado.
- Nunca versione chaves de assinatura Android (`.jks`, `.keystore`) — todas já estão protegidas pelo `.gitignore`.

---

## Licença

Este projeto está licenciado sob a licença GNU General Public License v3.0 (GPL-3.0) — veja o arquivo [LICENSE](LICENSE) para mais detalhes.
