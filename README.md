# Learning CI/CD

Небольшой HTTP-сервер на Java 21 без runtime-зависимостей.

## Сборка и запуск

Нужен JDK 21; `JAVA_HOME` должен указывать на него. Maven Wrapper загружает Maven 3.9.9.
На macOS можно выбрать JDK командой `export JAVA_HOME=$(/usr/libexec/java_home -v 21)`.

```sh
./mvnw clean verify
java -jar target/app.jar
curl --fail http://localhost:8081/health
```

На Windows используйте `mvnw.cmd`. Ответ `/health`: `Сервер работает`.
Корневой путь `/` возвращает 404; методы кроме GET на `/health` — 405.

Порт по умолчанию — 8081, задан в `src/main/resources/application.properties`.
Переменная `PORT` имеет приоритет; допустимы значения от 1 до 65535:

```sh
PORT=9090 java -jar target/app.jar
```

## Docker

```sh
docker build -t leaning-cicd .
docker run --rm -p 8081:8081 leaning-cicd
```

С другим портом:

```sh
docker run --rm -e PORT=9090 -p 9090:9090 leaning-cicd
```

Docker-сборка выполняет `verify`, включая тесты, SpotBugs и проверку покрытия.
Финальный образ содержит JRE и `app.jar`, работает от непривилегированного пользователя.
`EXPOSE` документирует порт; публикация порта выполняется через `-p`.

Проверка образа с портом по умолчанию и переопределённым портом
(требуются Docker, Bash и curl; архитектура должна поддерживаться Docker):

```sh
./scripts/smoke-test.sh leaning-cicd linux/arm64
```

Для x86-64 используйте `linux/amd64`.

## API и проверки

GET /convert?celsius=36.6 возвращает 97.88 (°F). Вход — до шести цифр целой части и до трёх дробной, разделитель точка. Неверный ввод даёт 400. Внешних сервисов нет. E2E проверяет ошибку, последующую конвертацию и /health на обоих портах.

## GitHub Actions

PR в main или develop запускает Semgrep, Trivy по Maven CycloneDX (включая транзитивные и тестовые зависимости), Gitleaks по истории и Maven verify с JaCoCo (70%) и SpotBugs. После них запускаются multistage build и E2E для amd64 и arm64. Результаты видны в Actions, отчёты доступны в Artifacts. Gitleaks сообщает только статус во избежание утечек.

Push в develop и main публикует сохранённые после тестов образы в ghcr.io/ermolaevsd/leaningcicd с тегом sha-<полный SHA> и обновляет один общий учебный сервер. Только main обновляет latest. Теги v1.2.3 публикуют также 1.2.3 и 1.2 без деплоя. Для ручного запуска workflow должен находиться в основной ветке.

## Подготовка сервера

Нужны отдельная Linux VM с Python 3 и requests, Docker Engine, SSH на 22 порту с доступом из GitHub Actions и исходящий доступ к GHCR. Пользователю нужен доступ к Docker без sudo. Порт 8081 должен быть свободен или принадлежать управляемому контейнеру leaning-cicd. Ограничьте входящий доступ к 8081 необходимыми клиентами.

В Settings → Secrets and variables → Actions создайте repository secrets:

- DEPLOY_HOST — DNS-имя или IP без схемы и порта.
- DEPLOY_USER — SSH-пользователь.
- DEPLOY_SSH_KEY — отдельный приватный ключ OpenSSH без парольной фразы. Публичный ключ установите в authorized_keys.
- DEPLOY_KNOWN_HOSTS — строка known_hosts для этого адреса, проверенная по отпечатку из консоли VM.

Registry использует временный GITHUB_TOKEN. Для существующего пакета разрешите этому репозиторию чтение и запись в настройках GHCR. Защитите обе ветки от недоверенных изменений. PR не получает шаги публикации и деплоя.

Ansible разворачивает digest, проверяет API на самой VM и повторяет playbook. На втором проходе требуется changed=0. При отсутствии секретов job завершается ошибкой. После их добавления выберите Re-run failed jobs. Скачайте submission/report.pdf из Artifacts успешного запуска. В нём есть ссылка на запуск, результаты и идентификатор образа.
