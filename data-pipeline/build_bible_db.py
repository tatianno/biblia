#!/usr/bin/env python3
"""Build a validated SQLite database (bible.db) from canonical JSON translations.

Reads translation folders from data-pipeline/raw/<CODE>/ (containing meta.json
and the 66 canonical book JSON files) and writes an optimized, read-only SQLite
database ready to be bundled in app/src/main/assets/databases/bible.db.

Uses only the Python standard library.
"""

from __future__ import annotations

import argparse
import json
import re
import sqlite3
import sys
from pathlib import Path

# Aumente a cada mudança no conteúdo ou no esquema, junto com a versão de BibleDatabase.kt:
# é isso que faz o app trocar o banco em quem já o tem instalado.
SCHEMA_VERSION = 3
EXPECTED_BOOKS = 66
OLD_TESTAMENT_MAX_ID = 39
MULTISPACE_RE = re.compile(r"\s+")
# A fonte perdeu alguns espaços após a pontuação (ex.: "Cafe:Minha alma").
MISSING_SPACE_RE = re.compile(r"([,;:.!?])(?=[^\W\d_])")

SCHEMA_SQL = """
CREATE TABLE translations (
    id TEXT NOT NULL PRIMARY KEY,
    name TEXT NOT NULL,
    language TEXT NOT NULL,
    year INTEGER,
    license TEXT
);

CREATE TABLE books (
    id INTEGER NOT NULL PRIMARY KEY,
    code TEXT NOT NULL,
    name TEXT NOT NULL,
    abbrev TEXT NOT NULL,
    testament TEXT NOT NULL,
    chapters_count INTEGER NOT NULL
);

CREATE UNIQUE INDEX idx_books_code
    ON books(code);

CREATE TABLE verses (
    id INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
    translation_id TEXT NOT NULL,
    book_id INTEGER NOT NULL,
    chapter INTEGER NOT NULL,
    verse INTEGER NOT NULL,
    text TEXT NOT NULL,
    FOREIGN KEY (translation_id) REFERENCES translations(id) ON DELETE CASCADE,
    FOREIGN KEY (book_id) REFERENCES books(id) ON DELETE CASCADE
);

CREATE UNIQUE INDEX idx_verses_unique
    ON verses(translation_id, book_id, chapter, verse);

CREATE INDEX idx_verses_lookup
    ON verses(translation_id, book_id, chapter);

-- FTS4 com tokenize=unicode61: compativel com Android API 24+ (minSdk = 24)
-- e com @Fts4(contentEntity = VerseEntity::class) do Room, ignorando
-- maiusculas/minusculas e acentos sem duplicar o texto dos versiculos.
CREATE VIRTUAL TABLE `verses_fts` USING FTS4(
    `text` TEXT NOT NULL,
    tokenize=unicode61,
    content=`verses`
);
"""

# Versículos que a fonte traz colados ao anterior: (tradução, livro, capítulo, versículo)
# em que estão, e o começo do versículo seguinte.
GLUED_VERSES = {
    ("BLIVRE", "PSA", 46, 2): "Ainda que suas águas",
}


def normalize_text(raw: str) -> str:
    spaced = MISSING_SPACE_RE.sub(r"\1 ", raw)
    return MULTISPACE_RE.sub(" ", spaced).strip()



def split_glued_verses(
    translation: str, book: str, chapter: int, verses: list[dict]
) -> list[dict]:
    result = []
    for verse in verses:
        number = int(verse["number"])
        next_start = GLUED_VERSES.get((translation, book, chapter, number))
        if next_start is None:
            result.append(verse)
            continue
        before, found, after = str(verse["text"]).partition(next_start)
        if not found or any(int(v["number"]) == number + 1 for v in verses):
            raise ValueError(
                f"{translation} {book} {chapter}:{number}: a fonte mudou, revise GLUED_VERSES."
            )
        result.append({"number": number, "text": before})
        result.append({"number": number + 1, "text": found + after})
    return result


def discover_translations(raw_dir: Path, selected: list[str] | None) -> list[Path]:
    if selected:
        dirs = []
        for code in selected:
            candidate = raw_dir / code
            if not (candidate / "meta.json").is_file():
                raise FileNotFoundError(
                    f"Tradução '{code}' não encontrada em {raw_dir} (faltando meta.json)."
                )
            dirs.append(candidate)
        return dirs

    dirs = sorted(
        p for p in raw_dir.iterdir() if p.is_dir() and (p / "meta.json").is_file()
    )
    if not dirs:
        raise FileNotFoundError(
            f"Nenhuma pasta de tradução com meta.json encontrada em {raw_dir}."
        )
    return dirs


def load_translation(
    translation_dir: Path,
) -> tuple[dict, list[dict], list[tuple], list[str]]:
    meta = json.loads((translation_dir / "meta.json").read_text(encoding="utf-8"))
    translation_id = str(meta["code"]).lower()

    book_files = sorted(
        p for p in translation_dir.glob("*.json") if p.name != "meta.json"
    )
    if len(book_files) != EXPECTED_BOOKS:
        raise ValueError(
            f"{meta['code']}: esperados {EXPECTED_BOOKS} livros, encontrados {len(book_files)}."
        )

    books: list[dict] = []
    verses: list[tuple] = []
    warnings: list[str] = []
    seen_ids: set[int] = set()
    seen_codes: set[str] = set()

    for path in book_files:
        data = json.loads(path.read_text(encoding="utf-8"))
        book_id = int(data["id"])
        code = str(data["code"])
        name = normalize_text(str(data["name"]))
        abbrev = normalize_text(str(data["abbrev"]))
        chapters = data["chapters"]

        if book_id in seen_ids:
            raise ValueError(f"{meta['code']}: book_id duplicado ({book_id}).")
        if code in seen_codes:
            raise ValueError(f"{meta['code']}: code duplicado ({code}).")
        seen_ids.add(book_id)
        seen_codes.add(code)

        if not chapters:
            raise ValueError(f"{meta['code']} {code}: sem capítulos.")

        chapter_numbers = [int(ch["number"]) for ch in chapters]
        if chapter_numbers != list(range(1, len(chapter_numbers) + 1)):
            warnings.append(
                f"{meta['code']} {code}: numeração de capítulos fora da sequência esperada."
            )

        for ch in chapters:
            chapter_num = int(ch["number"])
            raw_verses = split_glued_verses(
                str(meta["code"]), code, chapter_num, ch["verses"]
            )
            if not raw_verses:
                raise ValueError(
                    f"{meta['code']} {code} {chapter_num}: capítulo vazio."
                )

            verse_numbers = [int(v["number"]) for v in raw_verses]
            if len(verse_numbers) != len(set(verse_numbers)):
                raise ValueError(
                    f"{meta['code']} {code} {chapter_num}: versículos duplicados."
                )
            expected_range = list(range(1, max(verse_numbers) + 1))
            if verse_numbers != expected_range:
                missing = sorted(set(expected_range) - set(verse_numbers))
                if missing:
                    warnings.append(
                        f"{meta['code']} {code} {chapter_num}: versículo(s) ausente(s) na numeração: {missing}"
                    )
                else:
                    warnings.append(
                        f"{meta['code']} {code} {chapter_num}: versículos fora de ordem."
                    )

            for v in raw_verses:
                verse_num = int(v["number"])
                text = normalize_text(str(v["text"]))
                if not text:
                    raise ValueError(
                        f"{meta['code']} {code} {chapter_num}:{verse_num}: texto vazio."
                    )
                verses.append((translation_id, book_id, chapter_num, verse_num, text))

        books.append(
            {
                "id": book_id,
                "code": code,
                "name": name,
                "abbrev": abbrev,
                "testament": "AT" if book_id <= OLD_TESTAMENT_MAX_ID else "NT",
                "chapters_count": len(chapters),
            }
        )

    books.sort(key=lambda b: b["id"])
    if [b["id"] for b in books] != list(range(1, EXPECTED_BOOKS + 1)):
        raise ValueError(f"{meta['code']}: IDs de livros não cobrem 1..66.")

    translation_row = {
        "id": translation_id,
        "name": normalize_text(str(meta["name"])),
        "language": str(meta.get("language", "pt-BR")),
        "year": meta.get("year"),
        "license": meta.get("license"),
    }
    return translation_row, books, verses, warnings


def build_database(raw_dir: Path, output_path: Path, selected: list[str] | None) -> int:
    translation_dirs = discover_translations(raw_dir, selected)
    output_path.parent.mkdir(parents=True, exist_ok=True)
    tmp_path = output_path.with_suffix(output_path.suffix + ".tmp")
    if tmp_path.exists():
        tmp_path.unlink()

    all_warnings: list[str] = []
    books_inserted = False
    conn = sqlite3.connect(tmp_path)
    try:
        conn.execute("PRAGMA foreign_keys = ON;")
        conn.executescript(SCHEMA_SQL)

        total_verses = 0
        for tdir in translation_dirs:
            translation_row, books, verses, warnings = load_translation(tdir)
            all_warnings.extend(warnings)

            conn.execute(
                """
                INSERT INTO translations (id, name, language, year, license)
                VALUES (:id, :name, :language, :year, :license)
                """,
                translation_row,
            )

            if not books_inserted:
                conn.executemany(
                    """
                    INSERT INTO books (id, code, name, abbrev, testament, chapters_count)
                    VALUES (:id, :code, :name, :abbrev, :testament, :chapters_count)
                    """,
                    books,
                )
                books_inserted = True

            conn.executemany(
                """
                INSERT INTO verses (translation_id, book_id, chapter, verse, text)
                VALUES (?, ?, ?, ?, ?)
                """,
                verses,
            )
            total_verses += len(verses)
            print(
                f"OK  {translation_row['id']}: {len(books)} livros, {len(verses)} versículos"
            )

        conn.execute("INSERT INTO verses_fts(verses_fts) VALUES('rebuild');")
        conn.execute(f"PRAGMA user_version = {SCHEMA_VERSION};")
        conn.commit()

        integrity = conn.execute("PRAGMA integrity_check;").fetchone()[0]
        if integrity != "ok":
            raise RuntimeError(f"Falha no integrity_check: {integrity}")

        conn.execute("ANALYZE;")
        conn.execute("VACUUM;")
    except Exception:
        conn.close()
        if tmp_path.exists():
            tmp_path.unlink()
        raise
    else:
        conn.close()

    tmp_path.replace(output_path)
    size_mb = output_path.stat().st_size / (1024 * 1024)
    print(f"DB  {output_path} ({size_mb:.2f} MB, {total_verses} versículos no total)")

    if all_warnings:
        print(f"\nAvisos ({len(all_warnings)}):")
        for w in all_warnings:
            print(f"  - {w}")
    return 0


def parse_args() -> argparse.Namespace:
    pipeline_dir = Path(__file__).resolve().parent
    project_root = pipeline_dir.parent
    parser = argparse.ArgumentParser(
        description="Gera o bible.db a partir dos JSONs canônicos em data-pipeline/raw/."
    )
    parser.add_argument(
        "--raw-dir",
        type=Path,
        default=pipeline_dir / "raw",
        help="Pasta contendo subpastas das traduções (padrão: data-pipeline/raw).",
    )
    parser.add_argument(
        "--output",
        type=Path,
        default=project_root / "app" / "src" / "main" / "assets" / "databases" / "bible.db",
        help="Caminho do arquivo SQLite de saída.",
    )
    parser.add_argument(
        "--translations",
        nargs="+",
        default=None,
        help="Códigos das traduções a incluir (ex.: BLIVRE TB). Padrão: todas em raw/.",
    )
    return parser.parse_args()


def main() -> int:
    args = parse_args()
    try:
        return build_database(args.raw_dir, args.output, args.translations)
    except Exception as exc:
        print(f"ERRO: {exc}", file=sys.stderr)
        return 1


if __name__ == "__main__":
    raise SystemExit(main())
