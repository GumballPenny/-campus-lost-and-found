# Campus Lost & Found

## Product

Бюро находок кампуса. Пользователь регистрирует потерянную вещь и отслеживает её статус.

Задачи команды ведутся на [доске Campus Lost & Found в Jira](https://diplom-narxoz1928374.atlassian.net/jira/software/projects/CSS/boards/2).

## Core item

Вещь имеет UUID, уникальный бизнес-ключ, название и статус. FINDER создаёт и читает заявки. CUSTODIAN подтверждает находку.

## Status table

| Из | В | Результат |
| --- | --- | --- |
| REPORTED | FOUND | Разрешён |
| FOUND | RETURNED | Разрешён |
| REPORTED | RETURNED | Запрещён |
| RETURNED | FOUND | Запрещён |

## Forbidden — why

- REPORTED → RETURNED. Сначала нужно подтвердить находку.
- RETURNED → FOUND. У возвращённой вещи жизненный цикл завершён.

## Архитектура

Модульный монолит на Java 21 и Spring Boot 3.4. `domain` содержит модель и правила. `app` запускает HTTP, сайт и хранит данные в одной PostgreSQL. Внешняя проверка получает только UUID вещи. Если у проверки появятся свой владелец и отдельный жизненный цикл, её можно развивать независимо от бюро находок.

```text
браузер → handler / dto → сервис в config → domain
                      PostgreSQL ← persistence ↗
               внешняя проверка ← client ↗
```

Flyway применяет V1 для `lost_item` и V2 для `lost_item_event`. Hibernate проверяет схему в режиме `validate`. X-Correlation-Id передаётся клиенту, внешней проверке и в журнал через MDC. Метрики HTTP-клиента собираются внутри процесса. Публичный Actuator отдаёт только health и info.

## API и права

| Действие | FINDER | CUSTODIAN | Без токена |
| --- | --- | --- | --- |
| POST `/api/v1/lost-items` | 201 | 201 | 401 |
| GET `/api/v1/lost-items/{uuid}` | 200 | 200 | 401 |
| POST `/api/v1/lost-items/{uuid}/found` | 403 | 200 после проверки | 401 |

Создание возвращает `Location`. Неверные данные дают 400, неизвестный UUID — 404, повтор бизнес-ключа — 409. Ошибка содержит `code`, `message`, `correlationId`. Swagger открывается по `/swagger-ui.html`.

Вход по `POST /api/v1/auth/login` возвращает JWT на 15 минут. `GET /api/me` возвращает имя и роли. В профиле dev логины `finder` и `custodian` используют пароль, заданный при запуске. В prod пароли задаются отдельно через окружение и хешируются BCrypt при старте.

## Downstream

Перед переходом в FOUND приложение отправляет один POST `/found-item-checks` через RestClient. Таймаут подключения и чтения берётся из YAML, значение dev — 2 секунды.

| Ответ внешней проверки | HTTP приложения | Строка |
| --- | --- | --- |
| 2xx | 200 | FOUND и одно событие |
| Таймаут, ошибка соединения, 429 или 5xx | 503 DOWNSTREAM | REPORTED |
| Остальные 4xx | 422 DOWNSTREAM_REJECTED | REPORTED |
| Повторное подтверждение уже найденной вещи | 200 | FOUND без повторного POST |

## Запуск и проверка

Нужны Java 21, Maven и PostgreSQL с базой `css`. На Windows выполни из корня репозитория:

```powershell
powershell -ExecutionPolicy Bypass -File scripts/start-dev.ps1
```

Открой [сайт](http://localhost:8080/). Для внешней проверки во втором терминале запусти:

```powershell
powershell -ExecutionPolicy Bypass -File scripts/demo-downstream.ps1 ok
```

Режимы `slow`, `reject` и `unavailable` проверяют ветки интеграции. Локальный сервер проверки входит в тестовый сценарий и не включается в образ приложения.

```powershell
powershell -ExecutionPolicy Bypass -File scripts/verify-isolated.ps1
docker build -t campus-lost-and-found .
```

## Сервер

На Render разворачиваются один Docker Web Service и одна PostgreSQL. В корне находится [Blueprint](render.yaml). Он выбирает профиль `prod`, передаёт приложению параметры подключения к PostgreSQL и генерирует `CSS_JWT_SECRET`.

1. В Render выбери **New → Blueprint**, подключи репозиторий и выбери ветку `main`. Приложение и база должны быть в одном регионе.
2. Введи разные пароли для `CSS_FINDER_PASSWORD` и `CSS_CUSTODIAN_PASSWORD`. В `APP_DOWNSTREAM_BASEURL` укажи адрес доступной из Render проверки, которая принимает `POST /found-item-checks`.
3. Проверь `/actuator/health`, главную страницу, вход и переход вещи в `FOUND` под `custodian`.

При ручном запуске задавай `CSS_DB_URL` в формате `jdbc:postgresql://<host>:5432/<database>`. Для Docker с локальной PostgreSQL используй `host.docker.internal` как хост базы. Порт приложения приходит от Render через `PORT`.

При подключении GitHub Actions установи Auto-Deploy в Off. URL deploy hook передаётся только через секрет `RENDER_DEPLOY_HOOK_URL`. Workflow запускает деплой проверенного коммита только при push в `main` после успешного Maven verify. [Настройка Render](https://render.com/docs/deploy-hooks)

- [Публичный сайт Campus Lost & Found](https://campus-lost-and-found-0iwj.onrender.com/)
- [Проверка состояния API](https://campus-lost-and-found-0iwj.onrender.com/actuator/health)
- PostgreSQL на Render создана 14 декабря 2026 года в 03:09 (UTC+05:00).

## Rating 2

- REST, JWT, две роли и сайт в одном процессе.
- Профили dev и prod, health и info.
- Таймаут, единый ID запроса, Docker и CI. CD подключается к развёрнутому серверу.
- После публичной проверки health — только исправления до сдачи.
