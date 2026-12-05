# Лабораторна робота №5 (Java 25 & Kotlin Polyglot Interop)

## Опис проєкту

Загалом реалізовано сервіс аналітики логів серверів, який поєднує код на Java 25 та Kotlin. Основний функціонал розділено між Java-репозиторієм та Kotlin-сервісом:

* `LogChunkRequest` та `LogAnalysisReport` - незмінні Java `record`-моделі, `LogChunkRequest` валідує межі чанків у компактному конструкторі
* `JavaServerLogRepository` - репозиторій на Java, що імітує затримку читання логів (150–250 мс) і позначає можливу відсутність чанка через `@Nullable` (JSpecify, пакет розмічено `@NullMarked`)
* `ServerTelemetryProcessor` - сервіс на Kotlin, який паралельно читає чанки логів за допомогою корутин (`coroutineScope` + `async`) на Virtual Threads, підставляє порожній рядок замість `null` через оператор Елвіса, підраховує `ERROR` і `WARN` та надає зручний API для виклику з Java (`CompletableFuture`, `@JvmOverloads`, `@Throws`)
* `ServerLogExtensionsKt` - extension-функція `clusterBadge()` для `JavaServerLogRepository`, яка викликається з Java як статичний метод

Залежностями в проєкті керує `Gradle` з Version Catalog, байткод збирається під Java 25 (`major version: 69`), а коректність взаємодії між Java та Kotlin підтверджено тестами на `JUnit 5`. Також написано клієнт `HybridApp`, який демонструє роботу всього функціоналу.

## Розрахунок варіанта

$$V = 4 \bmod 3 = 1$$

**Варіант 1:** Аналітика розподілених логів та телеметрії вузлів.

## Інструкція із запуску та тестування

> Для збірки проєкту та виконання тестів потрібна встановлена JDK 25+

Збірка проєкту:

```bash
./gradlew build
```

Результат виконання:

![test](docs/build.jpg)


Запуск юніт-тестів (звіт JaCoCo формується автоматично):

```bash
./gradlew test
```
Результат виконання:

![test](docs/test.jpg)

Запуск Java-клієнта `HybridApp`:

```bash
./gradlew run
```

Результат виконання:

![test](docs/run.jpg)

## Верифікація байткоду Java 25 на Win11

```bash
Get-ChildItem build/classes/kotlin/main/ua/kpi/comsys/polyglot/kotlin/*.class | ForEach-Object { "$($_.Name): " + (javap -v $_.FullName | Select-String "major version") }
```

Усі класи мають `major version: 69` (Java 25):

![javap](docs/javap.jpg)

## Покриття тестами

![Звіт JaCoCo](docs/coverage.jpg)

Покриття перевірялось за допомогою [JaCoCo](https://www.jacoco.org/jacoco/) для Java- і Kotlin-класів:

* Instructions: 100%
* Branches: 100%
* Lines: 100%
* Methods: 100%

Звіт: `build/reports/jacoco/test/html/index.html`