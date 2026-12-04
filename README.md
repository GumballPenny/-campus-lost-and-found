# Campus Lost & Found — Lab 6

CSS-67. Java 21 / Spring Boot 3.4.13. Lab 6 adds the outbound check, request
correlation, local Docker delivery and verification to the same Campus Lost
& Found product. Use branch `lab5-security` for the standalone Lab 5 submission.

## Lab 5 access rules

Product issuer: `campus-lost-and-found`. Junior: **FINDER**. Senior: **CUSTODIAN**.
Locked action: `POST /api/v1/lost-items/{uuid}/found` confirms a found item.

| Action | FINDER | CUSTODIAN | No token |
|---|---|---|---|
| POST `/api/v1/auth/login` | allowed | allowed | allowed |
| Create/read item | allowed | allowed | 401 |
| POST `/api/v1/lost-items/{uuid}/found` | 403, service not called | 200 after successful check | 401 |
| GET `/api/me` | allowed | allowed | 401 |
| GET `/actuator/health` | allowed | allowed | allowed |
| Page/CSS/JS and springdoc | allowed | allowed | allowed |
| Disabled Actuator paths listed below | 404 | 404 | 404 |
| Other routes | 403 | 403 | 401 |

Dev-only usernames: `finder`, `custodian`; classroom password: `campus-dev`
(override `CSS_DEV_PASSWORD`). The manager stores BCrypt hashes. No `{noop}`.
The users and the classroom login are enabled only in dev.

Login returns `{accessToken, tokenType: "Bearer", expiresIn: 900}`. HS256 JWT
contains `iss`, `sub`, `iat`, `exp`, `roles` without `ROLE_`. Spring's converter
adds that prefix to authorities. The decoder checks signature, algorithm,
issuer and timestamps. Token stays in a JavaScript variable, never localStorage,
URL, logs or visible page text. Refresh logs out, PostgreSQL data remains.

| Error | HTTP | code | message |
|---|---|---|---|
| Wrong name or password | 401 | UNAUTHENTICATED | bad username or password |
| Missing/invalid API token | 401 | UNAUTHENTICATED | valid token required |
| Wrong role | 403 | FORBIDDEN | not allowed for your role |

All errors contain only `code`, `message`, `correlationId`. Supplied
`X-Correlation-Id` is echoed if valid, otherwise generated. Narrow senior rule precedes
`/api/v1/**`; service has matching `@PreAuthorize`. Actor comes from
`Authentication.getName()`, never JSON. CSRF, form login and Basic are disabled;
session policy is stateless. Unmatched routes are denied.


## Run the lab

Use your local PostgreSQL with a database named css. The database user must own
the existing tables and be able to run the migrations.

    powershell -ExecutionPolicy Bypass -File scripts/start-dev.ps1

Enter the PostgreSQL user and password. Open http://localhost:8080/.
Log in as finder (password campus-dev), create a lost item with a unique business
key, and try the found action. It returns 403 and the row remains REPORTED.
Start the demo peer below in ok mode, log out and sign in as custodian
(campus-dev). Confirm the same item to get 200 and FOUND.
Log out and click the anonymous request check: 401.

The page, health endpoint and /swagger-ui.html are public.
V1 remains unchanged. V2 creates the item status audit, not an accounts table.
The domain (Id/Key/Status/Rules/Policy) remains plain Java.
Flyway owns migrations and Hibernate validates their result.

## Verify in an isolated PostgreSQL 18 database

    powershell -ExecutionPolicy Bypass -File scripts/verify-isolated.ps1

This script uses a separate instance, not your demo data. Tests cover real token
issue/decode, login, 401/403/senior success, old Lab 4 201/400/404/409, and the
Lab 3 rollback counts 0 and 1. The GitHub workflow runs Maven verify as well.

[Lab 5 PR checklist](docs/PR_LAB5.md)

## Downstream

The existing found action requires an external verification. After authorization
and status validation, RestClient sends one POST to /found-item-checks at the
configured app.downstream.base-url. The JSON contains only the item UUID in
itemId. The caller's X-Correlation-Id is forwarded.

| Check result | API reply | Stored result |
|---|---|---|
| 2xx | 200 with FOUND | FOUND and one audit event |
| Timeout, connection error, 429 or 5xx | 503 DOWNSTREAM | REPORTED, no event |
| Other 4xx | 422 DOWNSTREAM_REJECTED | REPORTED, no event |
| Repeated confirmation of FOUND | 200 with existing FOUND | No second outgoing request or audit event |

A timeout **fails** the action. The message is downstream unavailable.
A rejection says downstream rejected the request. Both connection and read
timeouts use DownstreamProperties.timeout. Dev still uses 2s, and only the
socket test uses 200ms. A database row lock serializes simultaneous status
changes. There is no retry around the POST and no read to retry. A later user
request may retry an unsuccessful check because the item is still REPORTED.

To demonstrate the outbound call, run

    powershell -ExecutionPolicy Bypass -File scripts/demo-downstream.ps1 slow

in a separate terminal. Use slow for a three-second delay, reject for 400,
unavailable for 503, and ok for 204. This local test fixture is outside the
application and is not packaged into the image.

## Observability

- Logs carry correlationId= from MDC. One ID appears in the response header,
  error JSON, outgoing header and failure log. Logs omit credentials, titles
  and tokens from the downstream error.
- Metrics are collected in-process as http.client.requests through Boot's
  observed RestClient.Builder. Actuator exposes only health and info, and
  GET /actuator/metrics, /actuator/env and /actuator/heapdump return 404.

## Docker on the laptop

Start PostgreSQL on the host first. Supply the existing database credentials
at runtime. If your database uses another name or port, edit CSS_DB_URL.

    docker build -t campus-lost-and-found:local .
    $env:SPRING_PROFILES_ACTIVE='prod'
    $env:CSS_DB_URL='jdbc:postgresql://host.docker.internal:5432/css'
    $env:CSS_DB_USER=Read-Host 'PostgreSQL user'
    $dbPassword=Read-Host 'PostgreSQL password' -AsSecureString
    $env:CSS_DB_PASSWORD=[System.Net.NetworkCredential]::new('', $dbPassword).Password
    $env:CSS_JWT_SECRET=[guid]::NewGuid().ToString('N') + [guid]::NewGuid().ToString('N')
    $env:CSS_DOWNSTREAM_BASE_URL='http://host.docker.internal:9090'
    docker run --rm --name campus-lab6 -p 127.0.0.1:8080:8080 -e SPRING_PROFILES_ACTIVE -e CSS_DB_URL -e CSS_DB_USER -e CSS_DB_PASSWORD -e CSS_JWT_SECRET -e CSS_DOWNSTREAM_BASE_URL campus-lost-and-found:local

In a second terminal:

    curl.exe -i http://localhost:8080/actuator/health
    curl.exe -i http://localhost:8080/actuator/env
    docker exec campus-lab6 id -u

Expect health 200 with {"status":"UP"}, env 404 and UID 10001.
Stop a running IDE launch before using port 8080. Use the dev launch for the
login and role demonstration. The prod container is for the delivery check.

Verified on Windows Docker Desktop against a temporary PostgreSQL 18 instance
running on the host. The container applied the unchanged Flyway V1 and V2.
Health was 200, env/metrics/heapdump were 404, and the application had UID 10001.

## CI and defense

GitHub Actions runs mvn -B -ntp verify on Temurin 21 with PostgreSQL 16.
[Successful verify](https://github.com/GumballPenny/-campus-lost-and-found/actions/runs/47409951255)
ran the application tests against the PostgreSQL service. The local isolated
Maven verify passed 48 tests with no failures or skips.
See [defense and Lab 4/5 audit](docs/DEFENSE_LABS_4_5_6_RU.md) and
[the Rating 2 changelog](CHANGELOG.md).
