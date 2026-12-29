# Bíblia

Aplicativo Android de leitura e estudo da Bíblia, 100% offline e sem permissões especiais.

**Status:** em desenvolvimento. Já é possível escolher livro e capítulo, ler, reabrir na última leitura, grifar, copiar e anotar versículos, e buscar por palavras. Os ajustes de tema e letra ainda não foram implementados. Veja o [TODO.md](TODO.md) e o [DESIGN.md](DESIGN.md).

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

Bíblia Livre (BLIVRE), fevereiro de 2018. Copyright © Diego Santos, Mario Sérgio e Marco Teles. Distribuída sob licença [Creative Commons Atribuição](https://ebible.org/porbr2018/copyright.htm).

O texto foi obtido de [damarals/biblias](https://github.com/damarals/biblias) e convertido para SQLite, com correção de espaços (inclusive os que faltavam após a pontuação) e separação de Salmos 46:2 e 46:3, que vinham colados.
