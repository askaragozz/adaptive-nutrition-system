# Adaptive Nutrition System

A constraint-aware nutrition tracking and meal planning system. The core differentiator is an adaptive recommendation engine that respects user dietary constraints, preferences, and ingredient availability — not a generic AI chatbot.

## Tech Stack

| Layer | Technology |
|---|---|
| Backend | Java 21 + Spring Boot 3.4 |
| Frontend | React (separate SPA) |
| Database | PostgreSQL 17 |
| ORM | Spring Data JPA + Hibernate |
| Migrations | Flyway |
| Auth | Spring Security + JWT |
| AI | Provider-agnostic adapter (Ollama locally) |

## Architecture Principles

- All nutrition calculations are backend-driven and deterministic
- AI never invents nutrition values — it references food IDs, backend resolves data
- Domain-driven package structure (`food`, `logging`, `meal`, `user`, `nutrition`, `ai`)
- Multi-tenant from day one — every entity scoped to `user_id`
- API-first — frontend is one of potentially many clients

## Project Structure

```
adaptive_nutrition_system/
├── backend/          # Spring Boot API
├── frontend/         # React SPA (coming soon)
├── docs/             # Architecture decisions, schema, API design
│   ├── schema.md     # Living database schema reference
│   ├── api.md        # API endpoint map
│   └── ux-flows.md   # UX flow reference
└── docker-compose.yml
```

## Running Locally

**Prerequisites:** Docker Desktop, Java 21

```bash
# Start Postgres
docker compose up -d

# Run the backend
cd backend
./mvnw spring-boot:run
```

API available at `http://localhost:8080`

## MVP Features

- Searchable nutrition database (USDA FoodData Central + Open Food Facts)
- Food logging with backdate support
- Macro tracking (calories, protein, carbs, fat, fiber)
- Dietary constraints and preferences
- Daily nutrition dashboard
- AI-assisted macro-gap suggestions
