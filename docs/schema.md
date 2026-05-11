# Database Schema

Living reference — updated as domain model decisions are finalized.

---

## Cross-Cutting Conventions

### Database
| Convention | Detail |
|---|---|
| Primary key | `id` — `BIGSERIAL` (auto-increment) |
| Tenancy | `user_id` — `BIGINT NOT NULL` on every entity except `users` and global food data |
| Timestamps | `created_at TIMESTAMPTZ NOT NULL DEFAULT now()`, `updated_at TIMESTAMPTZ NOT NULL DEFAULT now()` |
| Soft delete | Not used by default — hard delete unless noted |
| Naming | `snake_case` for all table and column names |
| Enums | Stored as `VARCHAR` with a check constraint, mapped to Java enum |
| Units | All nutritional values stored per 100g |

### Java Mapping
| Convention | Detail |
|---|---|
| Primary key | `Long` with `@GeneratedValue(strategy = IDENTITY)` |
| Timestamps | `Instant` (UTC) — formatted for user timezone on the frontend |
| Nutritional values | `BigDecimal` — never `double` or `float` |
| Enums | `@Enumerated(EnumType.STRING)` — never `ORDINAL` |
| Column naming | Handled by Spring's default `snake_case` naming strategy — no manual `@Column(name=...)` needed unless overriding |

---

## Entities

### `users`

| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | `BIGSERIAL` | `PK` | |
| `email` | `VARCHAR(255)` | `NOT NULL UNIQUE` | Login identifier |
| `password_hash` | `VARCHAR(255)` | `NOT NULL` | Bcrypt hash |
| `display_name` | `VARCHAR(100)` | `NOT NULL` | Shown in UI |
| `timezone` | `VARCHAR(50)` | `NOT NULL` | e.g. `Europe/Istanbul` — required for daily boundary calculations |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT now()` | |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT now()` | |

### `body_metrics`
One row per measurement. Full history preserved — active metrics = most recent row. Used to compute TDEE and suggest calorie targets.

| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | `BIGSERIAL` | `PK` | |
| `user_id` | `BIGINT` | `NOT NULL FK → users.id` | |
| `weight_kg` | `DECIMAL(5,2)` | `NOT NULL` | |
| `height_cm` | `DECIMAL(5,2)` | `NOT NULL` | |
| `date_of_birth` | `DATE` | `NOT NULL` | age derived at query time |
| `biological_sex` | `VARCHAR(10)` | `NOT NULL` | `MALE`, `FEMALE` — used for TDEE formula |
| `activity_level` | `VARCHAR(20)` | `NOT NULL` | `SEDENTARY`, `LIGHT`, `MODERATE`, `ACTIVE`, `VERY_ACTIVE` |
| `recorded_at` | `DATE` | `NOT NULL` | date of measurement |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT now()` | |

### `user_sessions`
One row per active session. Supports multiple devices, token rotation, and "log out all devices". Refresh tokens are hashed — never stored raw.

| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | `BIGSERIAL` | `PK` | |
| `user_id` | `BIGINT` | `NOT NULL FK → users.id` | |
| `refresh_token_hash` | `VARCHAR(255)` | `NOT NULL UNIQUE` | hashed — never store raw tokens |
| `expires_at` | `TIMESTAMPTZ` | `NOT NULL` | |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT now()` | |

### `foods`
All nutritional values stored per 100g. Global foods have `user_id = NULL`; custom foods have `user_id` set.

| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | `BIGSERIAL` | `PK` | |
| `source` | `VARCHAR(20)` | `NOT NULL` | `USDA`, `OFF`, `CUSTOM` |
| `source_id` | `VARCHAR(100)` | `NULL` | original ID from USDA/OFF for traceability |
| `user_id` | `BIGINT` | `NULL FK → users.id` | NULL for global foods, set for custom |
| `name` | `VARCHAR(255)` | `NOT NULL` | |
| `brand` | `VARCHAR(255)` | `NULL` | for branded/packaged foods |
| `description` | `TEXT` | `NULL` | longer form text, useful for ES indexing later |
| `calories_per_100g` | `DECIMAL(7,2)` | `NOT NULL` | |
| `protein_per_100g` | `DECIMAL(5,2)` | `NOT NULL` | |
| `carbs_per_100g` | `DECIMAL(5,2)` | `NOT NULL` | |
| `fat_per_100g` | `DECIMAL(5,2)` | `NOT NULL` | |
| `fiber_per_100g` | `DECIMAL(5,2)` | `NULL` | not always available |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT now()` | |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT now()` | |

### `food_categories`
Join table — one row per category per food. Supports multiple categories per food.

| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | `BIGSERIAL` | `PK` | |
| `food_id` | `BIGINT` | `NOT NULL FK → foods.id` | |
| `category` | `VARCHAR(100)` | `NOT NULL` | e.g. `Dairy`, `Legumes`, `Poultry` |

### `food_logs`
Historical record of what a user ate. Macros snapshotted at log time — not recomputed retroactively.

| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | `BIGSERIAL` | `PK` | |
| `user_id` | `BIGINT` | `NOT NULL FK → users.id` | |
| `food_id` | `BIGINT` | `NOT NULL FK → foods.id` | |
| `meal_id` | `BIGINT` | `NULL FK → meals.id` | optional — free logging supported |
| `logged_date` | `DATE` | `NOT NULL` | date in user's timezone, can be backdated |
| `meal_time` | `VARCHAR(20)` | `NULL` | `BREAKFAST`, `LUNCH`, `DINNER`, `SNACK` |
| `quantity_g` | `DECIMAL(7,2)` | `NOT NULL` | |
| `calories` | `DECIMAL(7,2)` | `NOT NULL` | snapshotted at log time |
| `protein_g` | `DECIMAL(5,2)` | `NOT NULL` | snapshotted at log time |
| `carbs_g` | `DECIMAL(5,2)` | `NOT NULL` | snapshotted at log time |
| `fat_g` | `DECIMAL(5,2)` | `NOT NULL` | snapshotted at log time |
| `fiber_g` | `DECIMAL(5,2)` | `NULL` | snapshotted at log time |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT now()` | |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT now()` | |

### `meals`
Groups food log entries on a specific date and slot. Lightweight container — not a template.

| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | `BIGSERIAL` | `PK` | |
| `user_id` | `BIGINT` | `NOT NULL FK → users.id` | |
| `name` | `VARCHAR(255)` | `NULL` | e.g. "Post-workout meal" |
| `logged_date` | `DATE` | `NOT NULL` | date in user's timezone |
| `meal_time` | `VARCHAR(20)` | `NULL` | `BREAKFAST`, `LUNCH`, `DINNER`, `SNACK` |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT now()` | |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT now()` | |

### `meal_templates`
Reusable named collections of foods. No date, no macro snapshot — a draft container.

| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | `BIGSERIAL` | `PK` | |
| `user_id` | `BIGINT` | `NOT NULL FK → users.id` | |
| `name` | `VARCHAR(255)` | `NOT NULL` | e.g. "My usual breakfast" |
| `description` | `TEXT` | `NULL` | |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT now()` | |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT now()` | |

### `meal_template_items`
Foods inside a meal template with their quantities. No macros snapshotted — computed at log time when template is used.

| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | `BIGSERIAL` | `PK` | |
| `meal_template_id` | `BIGINT` | `NOT NULL FK → meal_templates.id` | |
| `food_id` | `BIGINT` | `NOT NULL FK → foods.id` | |
| `quantity_g` | `DECIMAL(7,2)` | `NOT NULL` | |

### `dietary_constraints`
One row per constraint per user. Controlled vocabulary — values backed by Java enums. Added via onboarding checklist, managed later in profile settings.

| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | `BIGSERIAL` | `PK` | |
| `user_id` | `BIGINT` | `NOT NULL FK → users.id` | |
| `constraint_type` | `VARCHAR(30)` | `NOT NULL` | `ALLERGY`, `INTOLERANCE`, `RELIGIOUS`, `ETHICAL`, `DISLIKE` |
| `value` | `VARCHAR(100)` | `NOT NULL` | e.g. `GLUTEN`, `PORK`, `VEGAN`, `SHELLFISH` |
| `is_hard` | `BOOLEAN` | `NOT NULL DEFAULT true` | hard = never suggest, soft = warn only |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT now()` | |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT now()` | |

### `user_food_preferences` _(deferred — planned near-term feature)_
Per-user food pool flags. Lets users define what's actually accessible to them (economical, geographical constraints) for more practical AI suggestions.
Flags: `BLACKLISTED`, `PREFERRED`, `EASY_ACCESS`.
Simple join table between `users` and `foods` — add when AI suggestion layer is being built.

### `nutrition_goals`
One row per goal change. Active goal = highest `effective_from` ≤ target date.

| Column | Type | Constraints | Notes |
|---|---|---|---|
| `id` | `BIGSERIAL` | `PK` | |
| `user_id` | `BIGINT` | `NOT NULL FK → users.id` | |
| `calories` | `DECIMAL(7,2)` | `NOT NULL` | kcal/day — minimum required target |
| `protein_g` | `DECIMAL(5,2)` | `NULL` | optional |
| `carbs_g` | `DECIMAL(5,2)` | `NULL` | optional |
| `fat_g` | `DECIMAL(5,2)` | `NULL` | optional |
| `fiber_g` | `DECIMAL(5,2)` | `NULL` | optional |
| `effective_from` | `DATE` | `NOT NULL` | when this goal becomes active |
| `created_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT now()` | |
| `updated_at` | `TIMESTAMPTZ` | `NOT NULL DEFAULT now()` | |
