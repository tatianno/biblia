# TODO — App Bíblia Sagrada (Android)

Plano de desenvolvimento do aplicativo offline de leitura e estudo bíblico em **Kotlin + Jetpack Compose + Room (SQLite)**, sem permissões especiais.

---

## Fase 1 — Estrutura Base (Fundação)

### Ambiente e projeto
- [x] Instalar Android Studio (`/usr/local/android-studio`) e SDK (`android-37.0`, `build-tools 36.0.0`, `platform-tools`, emulador)
- [x] Criar projeto base Android (Kotlin, Jetpack Compose, Material 3, `minSdk = 24`, `targetSdk = 37`, zero permissões no `AndroidManifest.xml`)
- [x] Confirmar primeiro Gradle Sync e execução do app no emulador ou celular físico
- [x] Inicializar repositório Git (`git init` + commit inicial)
- [x] Definir `applicationId` / `namespace` definitivo: `io.github.tatianno.biblia`

### Pipeline de dados (`bible.db`)
- [x] Criar pasta `data-pipeline/raw/` e documentação em `data-pipeline/README.md`
- [x] Selecionar tradução inicial de uso livre (`BLIVRE` — Bíblia Livre, 2018, Creative Commons Atribuição, com crédito obrigatório aos autores)
- [x] Criar `data-pipeline/build_bible_db.py` (normalização, validação, índices e FTS4 `unicode61`)
- [x] Gerar e validar `app/src/main/assets/databases/bible.db` (66 livros, 1.189 capítulos, 31.103 versículos, 8,43 MB, `integrity_check = ok`)
- [x] *(Opcional)* Corrigir o desmembramento de **Salmos 46:2–3** na `BLIVRE` (o versículo 3 veio colado ao fim do versículo 2)
- [ ] *(Opcional)* Instalar `sqlite3` / `sqlitebrowser` para inspeção visual rápida do banco

### Camada de dados Android (Room)
- [x] Adicionar dependências no `gradle/libs.versions.toml` e `app/build.gradle.kts`:
  - `room-runtime`, `room-ktx` e `ksp` (`room-compiler`)
  - `lifecycle-viewmodel-compose`
  - `navigation-compose`
  - `datastore-preferences` (para salvar tema, tamanho da fonte e último livro/capítulo lido)
- [x] Configurar **dois bancos SQLite separados**:
  - `BibleDatabase` (`bible.db`, somente leitura, carregado via `.createFromAsset("databases/bible.db")`)
  - `UserDatabase` (`user_data.db`, leitura e escrita, com dados do usuário)
- [x] Criar entidades e DAOs do `BibleDatabase`:
  - `TranslationEntity`, `BookEntity`, `VerseEntity`, `VerseFtsEntity` (`@Fts4(contentEntity = VerseEntity::class)`)
  - `BibleDao`: listar livros (AT/NT), listar capítulos, buscar versículos por capítulo, pesquisa textual via FTS4
- [x] Criar entidades e DAOs do `UserDatabase`:
  - `HighlightEntity` (`book_id`, `chapter`, `verse`, `translation_id`, `start_offset`, `end_offset`, `color_hex`, `created_at`, `updated_at`)
  - `NoteEntity` (`id`, `title`, `body`, `created_at`, `updated_at`)
  - `NoteLinkEntity` (`note_id`, `book_id`, `chapter`, `verse_start`, `verse_end`)
  - `UserStudyDao`: CRUD de grifos, CRUD de notas e consulta por capítulo / listagem geral
- [x] Criar camada `Repository` e injeção simples (`AppContainer` + `BibleApplication`)
- [x] Validar compilação Android com Gradle + KSP (`./gradlew compileDebugKotlin` passou com AGP 9.5.3 / KSP 2.3.6)

---

## Fase 2 — Design (UX/UI e Fluxos)

### Identidade visual e leitura
- [x] Definir paleta de cores de leitura confortável em [DESIGN.md](DESIGN.md) (tema **Claro** padrão, **Sépia** para estudo longo e **Escuro** suave opcional — inspirados em capa corino preto + letras douradas e papel branco quase pastel)
- [x] Definir paleta de **cores de grifo** (5 cores suaves: Ouro, Pêssego, Sálvia, Celeste e Lavanda, com variantes para claro/sépia e escuro)
- [x] Escolher tipografia e hierarquia do leitor (`Serif` para texto bíblico, `SansSerif` para interface, tamanho configurável de `14sp` a `30sp`)
- [x] Implementar paleta, tipografia e tema em `ui/theme/` (`Color.kt`, `Type.kt`, `Theme.kt`)

### Arquitetura de navegação e wireframes
- [ ] Definir mapa de telas (MVP):
  1. **Leitor (tela inicial):** abre no último capítulo lido (padrão: Gênesis 1)
  2. **Seletor de Livro e Capítulo:** abas AT / NT + grade de capítulos
  3. **Meus Estudos:** abas ou filtros para **Grifos** e **Anotações**
  4. **Busca:** campo de pesquisa com resultados e trecho destacado
  5. **Ajustes rápidos:** tamanho de fonte, tema e espaçamento (pode ser modal/sheet)
- [ ] Definir interação de estudo no leitor:
  - Toque ou seleção de um ou mais versículos → barra/bottom sheet de ações (**Grifar**, **Anotar**, **Copiar**, **Limpar grifo**)
  - Indicador visual discreto para versículos que possuem anotação (ex.: ícone ou sublinhado sutil)
  - Navegação entre capítulos anterior/próximo (botões e/ou gesto lateral)
- [ ] Definir editor de anotação:
  - Referência da passagem no topo (ex.: *João 3:16–18*)
  - Campo de título (opcional) + corpo da nota
  - Ações de salvar, editar e excluir (com confirmação)

### Decisões de escopo antes de codar a UI
- [x] Grifo no MVP: **versículo inteiro** (mantendo `start_offset`/`end_offset` no banco para evoluir depois para trecho/palavra)
- [x] Nota no MVP: vinculada a **um ou mais versículos** do mesmo capítulo, seguidos ou não

---

## Fase 3 — Execução (Implementação do MVP)

### Marco 1 — Leitura básica
- [x] Implementar `BibleDatabase` carregando `bible.db` corretamente no app
- [x] Tela de **Seletor de Livro e Capítulo** (AT / NT)
- [x] Tela do **Leitor** exibindo o capítulo com `AnnotatedString` (número sobrescrito + texto)
- [x] Navegação para capítulo anterior e próximo
- [x] Persistir e restaurar **último livro/capítulo lido**

### Marco 2 — Grifos
- [x] Seleção de versículo(s) no leitor
- [x] Bottom sheet / barra de ações com escolha de cor de grifo
- [x] Renderização dos grifos salvos diretamente no `AnnotatedString`
- [x] Remoção e troca de cor do grifo

### Marco 3 — Anotações
- [x] Criar/editar/excluir anotação a partir de versículo(s) selecionado(s)
- [x] Indicador visual no leitor para versículos com nota + abertura rápida ao tocar
- [x] Tela **Meus Estudos** listando grifos e anotações com filtro por cor e atalho para a passagem

### Marco 4 — Busca textual
- [x] Tela de **Busca** usando `verses_fts` (ignora acentos e maiúsculas/minúsculas)
- [x] Tratamento de entrada do usuário (sanitização de caracteres especiais da query FTS4)
- [x] Abrir o capítulo exato ao tocar em um resultado (destacando temporariamente o versículo)

### Marco 5 — Conforto de leitura e acabamento
- [x] Controle de **tamanho de fonte**, **espaço entre linhas** e **tema** (Claro / Escuro / Sépia)
- [x] Capa de abertura e ícone em corino preto e dourado
- [x] Tela **Sobre** com a versão, o repositório, o contato e o crédito da Bíblia Livre
- [ ] Revisão de acessibilidade (contraste, `contentDescription`, suporte à fonte do sistema)
- [x] Testes unitários (repositório, sanitização FTS4, formatação de referências)
- [ ] Testes em dispositivo real / emulador (rotação de tela, app em segundo plano, performance em capítulos longos como Salmos 119)
- [x] Validar build `release` com otimização/R8 (`keepRules` do Room se necessário)

---

## Backlog (Pós-MVP)
- [ ] Adicionar segunda tradução de domínio público (ex.: `TB` — Tradução Brasileira) e seletor de versão
- [ ] Grifo parcial dentro do versículo (`start_offset` / `end_offset`)
- [x] Exportar e importar backup de grifos e anotações em JSON via *Storage Access Framework* (continua sem permissões especiais)
- [ ] Favoritos / marcadores rápidos
- [ ] Tags/categorias para anotações
- [ ] Filtro por livro em Meus Estudos
- [x] Compartilhar versículo(s) como imagem, com quatro modelos (`design/modelos-versiculo.svg`)
- [ ] Compartilhar versículo(s) como texto formatado
