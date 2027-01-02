# Design System — App Bíblia Sagrada

Identidade visual inspirada nas **Bíblias clássicas**: capa em **corino preto com letras douradas**, e miolo em **papel branco suave (quase pastel)** com **tinta preta nítida**. Minimalista, elegante e sem distrações visuais.

---

## Temas

O tema **padrão é o Claro** (ideal para leitura rápida na igreja), com **Sépia** em destaque para leituras longas e **Escuro** como opção secundária suave (sem branco puro em preto absoluto).

| Token | Claro *(padrão)* | Sépia *(estudo)* | Escuro *(opcional)* |
|---|---|---|---|
| Fundo (papel) | `#FAF8F4` | `#F2E8D2` | `#1A1815` |
| Superfície (sheets/barras) | `#F4F0E8` | `#EADFCA` | `#23201C` |
| Superfície elevada / chips | `#EAE3D5` | `#E1D3B8` | `#2D2924` |
| Texto principal (tinta) | `#1E1C19` | `#33291E` | `#E2DBD0` |
| Texto secundário / nº versículo | `#686054` | `#6E5D48` | `#A79D8E` |
| Acento dourado (`primary`) | `#8A6A28` | `#855E22` | `#D4B46A` |
| Corino (`secondary`) | `#1B1917` | `#2E251B` | `#E2DBD0` |
| Divisórias / filetes | `#D9D0C0` | `#CEBE9F` | `#3B352D` |

> **Capa / Ícone / Splash:** fundo **corino preto** (`#1B1917`) com tipografia/símbolo em **dourado fosco** (`#C9A45C`), preservando a referência clássica logo na abertura do app.

---

## Paleta de Grifos (5 cores suaves)

Tons pensados como marca-texto para folha fina — boa legibilidade sem agredir os olhos nos temas Claro e Sépia (e variantes escurecidas automáticas no modo Escuro):

| Nome | Claro / Sépia (`color_hex`) | Escuro |
|---|---|---|
| Ouro | `#F3E1A0` | `#4F421E` |
| Pêssego | `#F3CFC0` | `#523026` |
| Sálvia | `#CDE2C6` | `#2B4028` |
| Celeste | `#C9DCEB` | `#24394A` |
| Lavanda | `#DDD3E6` | `#3B3048` |

---

## Tipografia

* **Texto bíblico (leitor):** `Serif` (clássica e confortável em leituras longas), tamanho padrão `18sp` (ajustável de `14sp` a `30sp`), `lineHeight = 1.6×`.
* **Número do versículo:** sobrescrito menor (`0.68×` do corpo), seminegrito, em cor secundária / dourado discreto.
* **Interface (menus, botões, rótulos, anotações):** `SansSerif` limpa, com bastante espaço em branco e poucos elementos por tela.

---

## Estrutura de Telas (MVP)

1. **Leitor (tela inicial):**
   * Barra superior discreta: seletor **Livro e Capítulo** (ex.: `João 3 ▾`) + atalhos minimalistas para **Busca** e **Ajustes (Aa / Tema)**.
   * Corpo limpo focado só no texto bíblico, margens generosas (`20dp`–`24dp`), filete dourado fino sob o título do capítulo.
   * Botões sutis de **capítulo anterior / próximo** no rodapé (e transição suave).
   * Ao tocar em versículo(s): seleção visual sutil + barra/bottom sheet inferior com **5 cores de grifo**, **Anotar**, **Copiar** e **Limpar grifo**.
   * Versículos com anotação recebem um indicador discreto (ex.: pequeno ponto/traço dourado ao lado do número).
2. **Seletor de Livro e Capítulo:** abas `AT` e `NT`, lista limpa de livros e grade numérica de capítulos.
3. **Meus Estudos:** abas **Grifos** (filtro por cor) e **Anotações**, tocando abre direto a passagem no leitor.
4. **Busca:** campo minimalista usando FTS4 (sem acentos), lista de resultados com referência em dourado e trecho abaixo.
5. **Ajustes rápidos (Modal Bottom Sheet):** seletor visual **Claro | Sépia | Escuro**, controle de **tamanho da fonte (`A− / A+`)** e espaçamento.
6. **Sobre:** cartão com ícone, versão, repositório e contato, no formato do AmpSim; abaixo, os créditos do texto e da fonte.
