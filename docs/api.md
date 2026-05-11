# API Design

Soft design — high-level endpoint map. Request/response shapes defined feature by feature during implementation.

---

## Conventions

| Convention | Detail |
|---|---|
| Base path | `/api/v1` |
| Auth | All endpoints require `Authorization: Bearer <access_token>` unless marked `[public]` |
| Updates | `PATCH` for partial updates — only send fields you want to change |
| Dates | `DATE` params in `YYYY-MM-DD` format, always in user's timezone |
| Pagination | Query params: `page` (0-indexed), `size` (default 20) |
| Errors | Consistent error envelope — TBD during implementation |

---

## Endpoints

### Auth — `/api/v1/auth`

| Method | Path | Notes |
|---|---|---|
| `POST` | `/auth/register` | `[public]` — creates user + first body_metrics in one request |
| `POST` | `/auth/login` | `[public]` — returns access token + refresh token |
| `POST` | `/auth/refresh` | `[public]` — exchanges refresh token for new access token |
| `POST` | `/auth/logout` | Invalidates current session |
| `POST` | `/auth/logout-all` | Invalidates all sessions for the user |

---

### Users — `/api/v1/users`

| Method | Path | Notes |
|---|---|---|
| `GET` | `/users/me` | Returns current user profile |
| `PATCH` | `/users/me` | Update display name, timezone |
| `GET` | `/users/me/metrics` | Body metrics history |
| `POST` | `/users/me/metrics` | Log a new measurement |
| `GET` | `/users/me/constraints` | List dietary constraints |
| `POST` | `/users/me/constraints` | Add a constraint |
| `DELETE` | `/users/me/constraints/{id}` | Remove a constraint |

---

### Foods — `/api/v1/foods`

| Method | Path | Notes |
|---|---|---|
| `GET` | `/foods/search` | Query params: `q`, `category`, `page`, `size` |
| `GET` | `/foods/{id}` | Single food detail |

---

### Food Logs — `/api/v1/logs`

| Method | Path | Notes |
|---|---|---|
| `GET` | `/logs` | Query params: `date`, `meal_time` |
| `POST` | `/logs` | Log a food entry |
| `PATCH` | `/logs/{id}` | Update quantity or meal_time |
| `DELETE` | `/logs/{id}` | Remove a log entry |

---

### Meals — `/api/v1/meals`

| Method | Path | Notes |
|---|---|---|
| `GET` | `/meals` | Query params: `date` |
| `POST` | `/meals` | Create a meal container |
| `DELETE` | `/meals/{id}` | Delete meal and its log entries |
| `GET` | `/meals/templates` | List user's meal templates |
| `POST` | `/meals/templates` | Create a meal template |
| `GET` | `/meals/templates/{id}` | Template detail with items |
| `POST` | `/meals/templates/{id}/log` | Log a full template for a date |
| `DELETE` | `/meals/templates/{id}` | Delete a template |

---

### Nutrition Goals — `/api/v1/goals`

| Method | Path | Notes |
|---|---|---|
| `GET` | `/goals` | Returns active goal for today |
| `GET` | `/goals/history` | Full goal history |
| `POST` | `/goals` | Create a new goal (with effective_from) |

---

### Dashboard — `/api/v1/dashboard`

| Method | Path | Notes |
|---|---|---|
| `GET` | `/dashboard/daily` | Query param: `date` — returns macro totals, goal progress, and logs for the day. Backend computes everything. |
| `GET` | `/dashboard/suggestions` | Query param: `date` — AI macro-gap suggestions. Request/response shape TBD during AI layer implementation. |
