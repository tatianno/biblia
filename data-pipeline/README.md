# Pipeline de Dados da Bíblia

Converte os JSONs canônicos de [damarals/biblias](https://github.com/damarals/biblias) (`data/canonical/<SIGLA>/`) em um banco SQLite validado e otimizado para o app Android (`assets/databases/bible.db`).

## Estrutura
- `raw/BLIVRE/` — JSONs canônicos da **Bíblia Livre** (Creative Commons Atribuição, créditos no [README principal](../README.md); 66 livros + `meta.json`).
- `build_bible_db.py` — valida livros/capítulos/versículos, normaliza espaços, cria índices + busca textual **FTS4** (`unicode61`) e gera `app/src/main/assets/databases/bible.db`.

## Como gerar o banco
Na raiz do projeto:

```bash
python3 data-pipeline/build_bible_db.py
```

Para incluir novas traduções depois, basta copiar outra pasta canônica para `data-pipeline/raw/<SIGLA>/` e rodar o mesmo comando (ou filtrar com `--translations BLIVRE TB`).

## Tabelas geradas
- `translations` — traduções disponíveis (`id`, `name`, `language`, `year`, `license`).
- `books` — os 66 livros canônicos (`id`, `code`, `name`, `abbrev`, `testament`, `chapters_count`).
- `verses` — versículos com chave única `(translation_id, book_id, chapter, verse)`.
- `verses_fts` — tabela virtual **FTS4** (`content='verses'`, `tokenize=unicode61`) compatível com Android API 24+ e Room `@Fts4`.

## Ao mudar o conteúdo
Aumente `SCHEMA_VERSION` em `build_bible_db.py` e a `version` de `BibleDatabase.kt` juntos. Sem isso, quem já tem o app continua com o banco antigo.
