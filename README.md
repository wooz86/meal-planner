# meal-planner

Meal planner for my family, to help us live a hassle-free and healthy food life.

Domain language: [`CONTEXT.md`](CONTEXT.md). Plan: [`Plans/`](Plans/). Decisions: [`docs/adr/`](docs/adr/).

## Stack

Java 21, Spring Boot, Maven, Postgres (with pgvector) and Flyway. See ADR 0001 for why Java.

## Run locally

```sh
docker compose up -d db        # Postgres on localhost:5432
mvn spring-boot:run            # API on http://localhost:8080
curl localhost:8080/api/health
```

Database credentials default to `mealplanner`/`mealplanner` and can be overridden with `DB_USER` and `DB_PASSWORD`.

## Test

```sh
mvn test
```

Tests need a running Docker daemon: API tests start their own Postgres with Testcontainers.
