# Development Progress

Living document — updated at the end of each session.

---

## Current Branch: `feature/auth` — ready to push

### Done
- `User` entity + `V1__create_users_table.sql` migration
- `UserRepository` — returns `Optional<User>` for `findByEmail`
- `UserDetailsServiceImpl` — loads user by email, wraps in Spring's `UserDetails`
- `JwtService` — generates access token (HMAC-SHA, key from config), extracts email, validates token; `isAccessTokenValid()` catches `JwtException` and returns false (dead code fixed)
- `JwtAuthFilter` — `OncePerRequestFilter`, reads `Authorization: Bearer` header, validates JWT, sets `SecurityContextHolder`
- `SecurityConfig` — stateless, CSRF disabled, `DaoAuthenticationProvider` wired, `JwtAuthFilter` before `UsernamePasswordAuthenticationFilter`, custom `AuthenticationEntryPoint` returning 401
- `AuthController` + `AuthService` — `/register`, `/login`, `/refresh` working
- `UserSession` entity + `V2__create_user_sessions_table.sql`
- `UserSessionRepository` — `findByRefreshTokenHash`, `deleteByRefreshTokenHash`, `deleteByUserId`; delete methods annotated `@Transactional`
- Session creation wired into `register()` and `login()` — raw refresh token returned in `AuthResponse`
- `POST /auth/refresh` — hashes incoming token, looks up session, checks `expiresAt`, rotates (delete + insert new session), returns new access + refresh token
- Token generation — `SecureRandom` 256-bit, Base64url; SHA-256 hashed before DB insert
- `AuthResponse` updated — includes `refreshToken` field
- `RefreshRequest` DTO — `refreshToken` field
- DTOs — `LoginRequest`, `RegisterRequest` (Lombok: `@Getter`, `@Setter`, `@NoArgsConstructor`, `@AllArgsConstructor`, `@Builder`)

### Deferred out of this branch

- `POST /auth/logout` + `POST /auth/logout-all` — not implemented; `deleteByRefreshTokenHash` and `deleteByUserId` are in the repository and ready. Add to `feature/users` branch alongside the authenticated user context.
- `GlobalExceptionHandler` (`@RestControllerAdvice`) — deferred intentionally; better built once after a few more domains exist so all error cases are handled in one place. All `RuntimeException`s currently map to 500.

---

## Next Branch: `feature/users`

Based on `api.md` and `ux-flows.md`:
- `GET /users/me` — current user profile
- `PATCH /users/me` — update display name, timezone
- `POST /users/me/metrics` — log body measurement
- `GET /users/me/metrics` — metrics history
- `POST /auth/logout` + `POST /auth/logout-all` — carry over from auth branch
- `GlobalExceptionHandler` — build here, covers both auth and user errors
- Entities: `BodyMetrics`
- Migrations: `V3__create_body_metrics_table.sql`
- Resolves the register + body_metrics design gap (register stays minimal; body metrics collected as a separate onboarding step via `POST /users/me/metrics`)

After that: dietary constraints, nutrition goals, then foods + food logs (the core product loop).

---

## Open Decisions

| Decision | Options | Status |
|---|---|---|
| Register includes body metrics? | Deferred — body metrics collected via `POST /users/me/metrics` in onboarding | **Resolved: defer** |
| `isAccessTokenValid` error contract | Catch `JwtException`, return false | **Resolved** |
| Logout in auth branch? | Deferred to `feature/users` — repository methods already in place | **Resolved: defer** |

---

## Config Notes
- JWT secret in `application.yaml` must be ≥ 64 hex chars (32 bytes) for HMAC-SHA256
- `app.jwt.expiration-ms`: 900000 (15 min)
- `app.jwt.refresh-expiration-ms`: 604800000 (7 days) — used as `UserSession.expiresAt` TTL
