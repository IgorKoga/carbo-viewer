# Design System — CarboViewer

Documentação oficial da identidade visual, tokens de cor, tipografia, ícone e biblioteca de componentes do aplicativo Android **CarboViewer**.

O sistema foi modelado com base em diretrizes de alta precisão editorial e técnica: **base neutra consistente, acento único calibrado, tipografia geométrica + monoespaçada tabular, física de mola sutil e hierarquia por espaço negativo + bordas finas** (evitando excesso de cards).

---

## 1. Identidade e Ícone do Aplicativo

### Conceito: *Optical Plate Aperture*
O ícone representa simultaneamente a **silhueta de um prato** e a **abertura de uma lente óptica** emoldurando uma medição nutricional, sem elementos genéricos (sem estrelinhas de IA ou emojis).

| Arquivo | Função |
| --- | --- |
| `app/src/main/res/drawable/ic_launcher_background.xml` | Base grafite fosco (`#1C2320` → `#111514` → `#0C0F0E`) com retícula circular discreta (`#22302B`). |
| `app/src/main/res/drawable/ic_launcher_foreground.xml` | Abertura geométrica "C" em branco porcelana (`#F4F6F5`), arco interno de medição e ponto focal em Esmeralda Botânico (`#4AC296`), centralizados dentro da zona segura de `66dp` (viewport `108×108dp`). |
| `app/src/main/res/drawable/ic_launcher_monochrome.xml` | Versão monocromática branca (`#FFFFFFFF`) para ícones temáticos do Android 13+. |
| `CarboBrandMark` (`ui/components/CarboComponents.kt`) | Versão vetorial em `Canvas` do mesmo emblema para uso interno no cabeçalho da tela principal. |

### Tema de Inicialização (Cold Start)
- Light Mode (`res/values/themes.xml`): `windowBackground` em `#F7F8F7` (`zinc_canvas_light`).
- Dark Mode (`res/values-night/themes.xml`): `windowBackground` em `#0F1211` (`zinc_canvas_dark`).
- Barras de sistema transparentes para suportar `enableEdgeToEdge()` sem flash de cor na abertura.

---

## 2. Sistema Cromático Calibrado (`ui/theme/Color.kt` e `Theme.kt`)

### Regras
- **Família neutra única:** Mineral Zinc (não misturar cinzas quentes e frios).
- **Sem preto puro (`#000000`):** o modo escuro utiliza grafite fosco (`#0F1211`).
- **Acento único:** Esmeralda Botânico com saturação controlada (`< 78%`), sem cores concorrentes (sem roxo/neon e sem acento âmbar disputando atenção).
- **`dynamicColor` desativado:** `CarboViewerTheme` preserva a paleta da marca independentemente do papel de parede do Android 12+.

### Tokens Principais

| Papel | Light Mode | Dark Mode | Uso |
| --- | --- | --- | --- |
| `background` / Canvas | `#F7F8F7` | `#0F1211` | Fundo principal das telas |
| `panelSurface` | `#FFFFFF` | `#161A18` | Painéis elevados (`CarboPanel`), visor e dock |
| `recessedSurface` | `#F2F4F3` | `#1C211F` | Campos inativos, badges neutros, linhas selecionáveis |
| `hairlineBorder` | `#E1E5E3` | `#262D2A` | Bordas finas de `1dp` e divisórias de seção |
| `onBackground` (Ink) | `#111413` | `#F1F3F2` | Títulos e texto principal |
| `onSurfaceVariant` | `#555E5A` | `#939E99` | Subtítulos, porções e textos auxiliares |
| `primary` (Acento único) | `#0E6B4E` | `#4AC296` | CTAs principais, métricas de carboidratos e barras proporcionais |
| `primaryContainer` | `#E6F4EE` | `#132D24` | Cápsula ativa da dock, chips selecionados e badges em destaque |
| `error` / `errorContainer` | `#B42318` / `#FEF3F2` | `#F07167` / `#2D1614` | Estados de erro e ações destrutivas |

Tokens estendidos (`panelSurface`, `recessedSurface`, `hairlineBorder`, `innerGlassHighlight`, `dockSurface`) são expostos via `CarboTheme.colors` (`CompositionLocal`).

---

## 3. Tipografia (`ui/theme/Type.kt` e `res/font/`)

As fontes estão empacotadas localmente em `app/src/main/res/font/` (funcionam 100% offline e nos `@Preview` do Android Studio):

- **UI e Títulos — `Outfit`** (`outfit_regular`, `outfit_medium`, `outfit_semibold`, `outfit_bold`): sans-serif geométrica com tracking levemente negativo nos títulos (`-0.8sp` a `-0.3sp`).
- **Dados Técnicos e Números — `JetBrains Mono`** (`jetbrains_mono_regular`, `jetbrains_mono_medium`, `jetbrains_mono_semibold`, `jetbrains_mono_bold`): aplicada a todos os valores numéricos (`tnum` — algarismos tabulares que evitam tremor durante animações), gramas, totais de carboidratos, *eyebrows* de seção e endpoints HTTP.

Estilos monoespaçados dedicados ficam centralizados em `CarboMonoStyles`:
- `metricHero` (`36sp` Bold, `tnum`) — total principal de carboidratos
- `metricLarge` (`24sp` SemiBold, `tnum`) — totais secundários
- `metricMedium` (`15sp` SemiBold, `tnum`) — gramas por item e endpoints
- `metricSmall` (`12sp` Medium, `tnum`) — badges e proporções (`g/100g`)
- `eyebrow` (`10.5sp` Medium, tracking `1.2sp`) — rótulos técnicos de seção em caixa alta

---

## 4. Geometria, Materialidade e Movimento

- **Raios (`ui/theme/Shape.kt`):** `8dp` (`extraSmall`), `12dp` (`small`), `16dp` (`medium` — botões e banners), `24dp` (`large` — painéis e visor de câmera), `32dp` (`extraLarge` — Floating Pill Dock).
- **Materialidade (*Liquid Glass edge*):** `CarboPanel` e `FloatingNavigationDock` usam borda de `1dp` (`hairlineBorder`) combinada com uma linha superior interna sutil (`innerGlassHighlight`) em vez de sombras pesadas.
- **Anti-overuse de cards:** listas de alimentos detectados, composição de pratos e diagnóstico do backend usam `HairlineSectionHeader`, divisórias `1dp` e espaço negativo em vez de encapsular cada bloco em cards aninhados.
- **Física e micro-interações:**
  - `Modifier.tactilePress(...)`: redução elástica de escala (`0.975f`) com `spring(dampingRatio = 0.65f)` ao pressionar botões, chips e ícones.
  - `AnimatedCarbMetric`: interpolação em mola dos totais de carboidratos ao editar pesos ou itens.
  - `CarboSegmentedControl`: cápsula ativa deslizante com `animateDpAsState` em mola.
  - **Carregamento com Skeleton Shimmer:** `AnalysisSkeletonPanel` e `ShimmerBox` substituem spinners circulares genéricos por esqueletos proporcionais ao resultado final.

---

## 5. Biblioteca de Componentes (`ui/components/CarboComponents.kt`)

Sempre reutilize os componentes compartilhados ao criar novas telas ou expandir fluxos:

| Componente | Responsabilidade |
| --- | --- |
| `CarboBrandMark` | Emblema geométrico da marca em `Canvas`. |
| `EditorialScreenHeader` | Cabeçalho assimétrico alinhado à esquerda com *eyebrow* mono, título, subtítulo e botão circular de configurações. |
| `SubFlowHeader` | Cabeçalho de sub-telas (Editor de Prato, Sessão Diária, Configurações) com botão circular de voltar. |
| `CarboPanel` | Container arquitetônico com borda `1dp`, raio `24dp` e refração interna superior. |
| `HairlineSectionHeader` | Separador de seção com linha superior `1dp` e rótulo técnico monoespaçado. |
| `TactilePrimaryButton` / `TactileSecondaryButton` | Botões padrão (`52dp`, raio `16dp`) com resposta tátil em mola. |
| `LabeledFieldBlock` | Campo de formulário com **rótulo acima do input**, texto auxiliar abaixo e fonte mono automática em campos numéricos. |
| `AnimatedCarbMetric` | Exibição animada do total de carboidratos em `JetBrains Mono` tabular. |
| `MonoStatusBadge` | Badge compacto monoespaçado para peso total, confiança e contadores. |
| `CarboSegmentedControl` | Seletor segmentado com cápsula deslizante em mola. |
| `CarboPillChip` | Chip de filtro/seleção com borda `1dp` e destaque no acento esmeralda. |
| `ShimmerBox` / `AnalysisSkeletonPanel` | Estados de carregamento com brilho deslizante proporcional ao layout. |
| `EditorialEmptyState` | Estado vazio editorial alinhado à esquerda com orientação concreta. |

---

## 6. Navegação e Padrões por Tela

- **Navegação raiz (`MainActivity.kt`):** `FloatingNavigationDock` (cápsula flutuante sobre `navigationBarsPadding()`) conectando as 3 abas (`Foto`, `Pratos`, `Gramas`) com `AnimatedContent`.
- **Foto (`HomeScreen.kt`):** `PlateViewfinderStage` com retículas ópticas nos cantos, botões assimétricos (`Galeria` + `Analisar prato`), skeleton shimmer durante a requisição e decomposição de alimentos com barra proporcional de carboidratos.
- **Meus Pratos (`PlatesScreen.kt`):** banner destacado para refeição ativa do dia, modelos salvos com ações compactas (`Repetir hoje`, editar, excluir), steppers circulares `−`/`+` e construtor de itens com `CarboSegmentedControl` (`Base TACO` / `Outro alimento`).
- **Por Gramas (`CalculatorScreen.kt`):** alternância deslizante entre estimativa por peso total e montagem por alimento, leitura animada e barras proporcionais de carboidratos por item.
- **Configurações (`SettingsScreen.kt`):** cartão de credenciais BYOK com indicador visual de chave ativa, chips de provedor, formulário `LabeledFieldBlock` e seção de diagnóstico do backend Rust (`GET /health`) com endpoint em monoespaçado.
