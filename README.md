# F1 Pit Wall

Real-time F1 race strategy platform: ingests race data, predicts tyre degradation and pit stop strategy with ML, and streams live race state to a dashboard.

> Status: in active development (ingestion and REST API done, ML, streaming and dashboard in progress)

## Tech stack

| Layer | Technology |
|---|---|
| Backend | Java 21, Spring Boot 4, Spring Data JPA, Flyway |
| Database | PostgreSQL |
| Cache and streaming | Redis, Apache Kafka |
| ML service | Python, FastAPI (planned) |
| Frontend | React (planned) |
| Infra | Docker Compose |

## Architecture

```
OpenF1 API -> core-service (Spring Boot) -> PostgreSQL
                    |
                    +-> Kafka -> Redis -> WebSocket -> React dashboard   (planned)
                    +-> ml-service (FastAPI) pit stop prediction         (planned)
```

## Run locally

1. Start infrastructure:
   ```
   cd infra
   copy .env.example .env      (then set your own values)
   docker compose up -d
   ```
2. Start the backend:
   ```
   cd core-service
   .\mvnw.cmd spring-boot:run
   ```
3. Load a race (Monza 2025):
   ```
   curl.exe -X POST http://localhost:8080/api/ingest/sessions/9912
   ```

## API

| Method | Endpoint | Description |
|---|---|---|
| POST | `/api/ingest/sessions/{sessionKey}` | Load a race from OpenF1 (idempotent) |
| GET | `/api/sessions` | List sessions (`?year=`) |
| GET | `/api/sessions/{sessionKey}` | Session details |
| GET | `/api/sessions/{sessionKey}/drivers` | Drivers |
| GET | `/api/sessions/{sessionKey}/drivers/{n}/laps` | Laps (paginated: `page`, `size`) |
| GET | `/api/sessions/{sessionKey}/drivers/{n}/stints` | Tyre stints |
| GET | `/api/sessions/{sessionKey}/pit-stops` | Pit stops |
| GET | `/api/sessions/{sessionKey}/weather` | Weather readings |

Errors use the standard RFC 7807 problem format (404 for unknown resources, 400 for invalid input).

## Data source

Race data comes from the free [OpenF1 API](https://openf1.org).

## Roadmap

- [x] Project setup, Docker infra
- [x] Database schema (Flyway) and JPA entities
- [x] OpenF1 ingestion
- [x] REST API with pagination, validation, error handling
- [ ] ML tyre degradation and pit stop model (FastAPI)
- [ ] Kafka streaming and replay mode
- [ ] WebSocket and React live dashboard
- [ ] JWT auth, CI/CD