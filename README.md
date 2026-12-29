# Bíblia

Aplicativo Android de leitura e estudo da Bíblia, 100% offline e sem permissões especiais.

**Status:** em desenvolvimento. Já é possível escolher livro e capítulo, ler, reabrir na última leitura, grifar, copiar e anotar versículos, buscar por palavras, ajustar tema, letra e espaço entre linhas, compartilhar versículos como imagem, e exportar ou importar grifos e anotações em um arquivo JSON. Veja o [TODO.md](TODO.md) e o [DESIGN.md](DESIGN.md).

## Tecnologias

Kotlin, Jetpack Compose, Material 3 e Room (SQLite com busca FTS4). `minSdk` 24.

## Compilar e testar

```bash
./gradlew assembleDebug
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest   # com emulador ou celular conectado
```

O banco `bible.db` já acompanha o projeto. Para gerá-lo novamente, veja [data-pipeline/README.md](data-pipeline/README.md).

## Texto bíblico

Bíblia Livre (BLIVRE), fevereiro de 2018. Copyright © Diego Santos, Mario Sérgio e Marco Teles, <http://sites.google.com/site/biblialivre/>. Licença [Creative Commons Atribuição 3.0 Brasil](http://creativecommons.org/licenses/by/3.0/br/) ([página de direitos autorais](https://ebible.org/porbr2018/copyright.htm)).

O texto foi obtido de [damarals/biblias](https://github.com/damarals/biblias) e convertido para SQLite, com correção de espaços (inclusive os que faltavam após a pontuação) e separação de Salmos 46:2 e 46:3, que vinham colados.

## Fonte

As imagens de versículos usam a EB Garamond, de Georg A. Duffner e Siva Kalyan, sob a [SIL Open Font License 1.1](licenses/EBGaramond-OFL.txt), reduzida às letras do português.
