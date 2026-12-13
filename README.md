# Стартовый проект «Учебный магазин»

## Проверенная локальная среда

13 декабря 2026 года проект собран на macOS 26.6.2 (arm64) с OpenJDK 21.0.12.1 и Maven 3.9.16. Playwright 1.56.0 запустил Chromium 141.0.7390.37. Все три проверки preflight прошли, отчет Allure 2.29.0 открылся в Chromium. Команды подготовки приведены ниже.

## Подготовка — до начала 6–8 часов

Нужны JDK 21 и Maven 3.9+ (`java -version`, `mvn -version`). Python, Node.js,
Docker и внешний сервер БД для локальной работы не нужны. Интернет требуется
при первой загрузке зависимостей, Chromium и генератора Allure.

Из этой папки выполните:

```bash
mvn -B -ntp test-compile
mvn -B -ntp exec:java -Dexec.mainClass=com.microsoft.playwright.CLI -Dexec.args="install chromium"
java tools/RunChecks.java preflight
```

Linux: вместо `install chromium` используется `install --with-deps chromium`;
системные пакеты устанавливает преподаватель/администратор заранее. CLI берётся
из закреплённого Playwright 1.56.0 в pom.xml. Не устанавливайте произвольную
другую версию через npm. Версии остальных библиотек также закреплены в POM.

Preflight должен выполнить три технические проверки без пропусков и построить
Allure. Откройте `artifacts/preflight_.../summary.properties`, а отчёт — командой
`mvn allure:serve` (остановка Ctrl+C). HTML-артефакт также сохраняется в
`artifacts/preflight_.../site/allure-maven-plugin/`. Просмотр отчёта может требовать
локального HTTP-сервера; готовая команда serve предусмотрена плагином.

## Приложение

```bash
mvn compile exec:java -Dexec.mainClass=ru.mts.itmo.finalwork.App
```

Откройте http://127.0.0.1:8080. Остановка — Ctrl+C. Для другого порта добавьте
`-Dapp.port=8090`. Приложение доступно только с этого компьютера. H2 находится
в памяти: перезапуск очищает заказы. В каждой автоматической проверке TestSupport
поднимает собственный сервер на случайном порту и новую БД; ручной процесс не нужен.

## Тесты

Откройте `src/test/java/ru/mts/itmo/finalwork/`. В UnitStudentTest,
ApiStudentTest, DbStudentTest и UiStudentTest находятся десять TODO. Сохраните
префиксы методов UT01…UI02, снимите Disabled и реализуйте проверки. Дополнительные
сценарии разрешены. TestSupport используйте через `try (TestSupport t = new TestSupport())`.
Метод `request` отправляет настоящий HTTP, `page` открывает настоящий Chromium.
БД доступна через `t.app.database().connection()`.

```bash
mvn test -Dtest=UnitStudentTest
java tools/RunChecks.java full
java tools/RunChecks.java smoke
java tools/RunChecks.java failure
```

Первый `full` в исходной заготовке **обязан вернуть ненулевой exit code**: десять
сценариев пропущены. Smoke тоже не готов, пока вы не выбрали и не пометили три
сценария. В `failure` намеренно падает только технический pipelineSignal через
свойство demo.fail; это отрицательное доказательство, оно не меняет исходники.
Следующий `full` снова выполняется без инъекции ошибки.

RunChecks делает clean, запускает тесты, проверяет ID/пропуски/ошибки, строит
Allure даже после падения, копирует исходные результаты в отдельный каталог
artifacts и возвращает ненулевой код при любой неуспешной проверке. Смотрите
maven.log, allure.log и summary.properties. При ошибке загрузки Allure тестовый
результат сохраняется, а общий прогон не помечается успешным. Bare `mvn test`
полезен для отладки, но сам по себе не проверяет полноту сдачи.

Если тесты вообще не запускались, например при пустом отборе, Allure HTML может
отсутствовать; причину смотрите в maven.log и summary.properties.

## CI

Поместите содержимое starter в корень своего учебного репозитория GitLab,
включая `.gitlab-ci.yml`. Преподаватель должен заранее выдать рабочий runner,
поддерживающий контейнер Maven/JDK 21 и установку Chromium в job. Pipeline
использует тот же RunChecks. Обычный CHECK_MODE=full; отдельный запуск с
CHECK_MODE=failure должен стать красным с доступными артефактами. Не ставьте
allow_failure и не заменяйте ошибку на `|| true`. Для отдельной проверки среды
можно запускать CHECK_MODE=preflight, но это не зачётный pipeline.

Локальный RunChecks подтверждает команды и сохранение файлов, а не факт работы
GitLab runner. При timeout/отмене загрузка артефактов не гарантируется. Если
ошибка произошла в before_script, до тестов, это проблема подготовки среды,
а не демонстрация падения теста.

## Нагрузка — второй терминал при запущенном приложении

```bash
java tools/LoadProbe.java http://127.0.0.1:8080 100 2
```

Пять прогревочных GET /api/orders исключены из результатов. Затем два пользователя
делают до 100 запросов с паузой 100 мс после каждого ответа. Допустимо 10–200
запросов и 1–4 пользователя; окно измерения ограничено 30 сек, запрос — 3 сек.
Это закрытый профиль, не фиксированные RPS. Исходные длительности/статусы и
summary сохраняются в `artifacts/load_...`. p95 считается nearest-rank по всем
измеренным запросам, включая ошибки. Нарастания нагрузки нет — это один небольшой
уровень. Не используйте для вывода о production-ёмкости или пределе H2.

## Источники и особенности среды

- [Playwright Java: установка](https://playwright.dev/java/docs/intro)
- [Playwright: CI](https://playwright.dev/java/docs/ci)
- [GitLab: artifacts](https://docs.gitlab.com/ci/yaml/#artifactswhen)

Необязательные переменные для администратора: PLAYWRIGHT_BROWSERS_PATH — место
установки браузера; WORKSHOP_MAVEN_REPO — изолированный Maven-кэш для RunChecks;
WORKSHOP_BROWSER — явный executable только для диагностики совместимости.
Стандартный проверяемый маршрут использует браузер закреплённой версии без
WORKSHOP_BROWSER. Не применяйте настройки этих переменных глобально.
