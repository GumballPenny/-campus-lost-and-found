## Rating 2

- Lab 4 REST: register a lost item with POST and read it by UUID with GET. Includes 201 with Location, 400, 404 and 409, Swagger, dev/prod configuration and health.
- Lab 5 Security: BCrypt login, 15-minute HS256 JWT and FINDER/CUSTODIAN. The locked action requires CUSTODIAN and returns 401 or 403 on unauthorized requests.
- Lab 6 Integration: required external check before REPORTED → FOUND. Failure returns 503 or 422 and leaves the item unchanged. Completed transitions do not make another outbound POST.
- Observability: one correlation ID across requests, responses, errors, the downstream POST and the log; internal HTTP client metrics.
- Delivery: non-root Java 21 image, local health 200 with host PostgreSQL, and GitHub Actions Maven verify against PostgreSQL 16.
- Consolidated the domain types in `LostItem.java`. The local PostgreSQL verification passed all 48 tests.
- Added a Render Blueprint for the Docker service and PostgreSQL.
- Combined the HTTP error handlers, authentication setup, downstream client setup, and domain tests. All 48 tests still pass against PostgreSQL.
- Frozen: bug fixes only until the defense.
