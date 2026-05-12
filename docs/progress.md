# Development Progress

Living document — updated at the end of each session.

---

## Current Branch: `feature/auth`

### Done
- `User` entity + `V1__create_users_table.sql` migration
- `UserRepository` — returns `Optional<User>` for `findByEmail`
- `UserDetailsServiceImpl` — loads user by email, wraps in Spring's `UserDetails`
- `JwtService` — generates access token (HMAC-SHA, key from config), extracts email, validates token
- `JwtAuthFilter` — `OncePerRequestFilter`, reads `Authorization: Bearer` header, validates JWT, sets `SecurityContextHolder`
- `SecurityConfig` — stateless, CSRF disabled, `DaoAuthenticationProvider` wired, `JwtAuthFilter` before `UsernamePasswordAuthenticationFilter`, custom `AuthenticationEntryPoint` returning 401
- `AuthController` + `AuthService` — `/register` and `/login` working, tested end-to-end with curl
- DTOs — `LoginRequest`, `RegisterRequest`, `AuthResponse` (Lombok: `@Getter`, `@Setter`, `@NoArgsConstructor`, `@AllArgsConstructor`, `@Builder`)
- Throwaway `GET /auth/me` endpoint — verified filter chain works, **remove before merge**

### Remaining (must complete before merge)

#### Refresh token + session management
- [ ] `V2__create_user_sessions_table.sql` — matches `user_sessions` schema in `schema.md`
- [ ] `UserSession` entity in `com.nutrition.auth`
- [ ] `UserSessionRepository` — needs `findByRefreshTokenHash`, `deleteByRefreshTokenHash`, `deleteByUserId`
- [ ] Token generation — raw random token (`SecureRandom`, 256-bit, Base64), SHA-256 hashed before DB insert
- [ ] Wire session creation into `AuthService.register()` and `AuthService.login()` — return raw token in `AuthResponse`
- [ ] `POST /auth/refresh` — hash incoming token, look up session, check `expires_at`, rotate (delete + insert), return new access token
- [ ] `POST /auth/logout` — hash token, delete session row
- [ ] `POST /auth/logout-all` — delete all sessions by `user_id`

#### Known issues to fix
- [ ] `JwtService.isAccessTokenValid()` — expiration check is dead code (`parseSignedClaims` throws `ExpiredJwtException` before it's reached). Decide: catch exception and return false, or remove the check and let exceptions propagate
- [ ] `JwtService.refreshExpirationMs` — currently unused. Will be used as TTL when creating `UserSession.expiresAt`
- [ ] `RuntimeException` throughout `AuthService` maps to 500 — needs `@ControllerAdvice`
- [ ] Remove throwaway `GET /auth/me` from `AuthController`

#### Design gap flagged
- `api.md` says `POST /auth/register` creates user **+ first `body_metrics`** in one request. Current `RegisterRequest` does not include body metrics fields. Two options:
  - **Defer:** keep register minimal (email, password, displayName, timezone), add body metrics as a separate `POST /users/me/metrics` call during onboarding. UX flow supports this — body metrics is a separate onboarding step.
  - **Include now:** add height, weight, DOB, biological sex, activity level to `RegisterRequest` and insert a `body_metrics` row in `AuthService.register()`. Requires building the `body_metrics` entity before this branch closes.
  - **Decision pending.**

---

## Next Branch (after `feature/auth` merges)

Based on `api.md` and `ux-flows.md`, natural next domain is **Users + Body Metrics**:
- `GET /users/me` — move the throwaway `/auth/me` here properly
- `PATCH /users/me` — update display name, timezone
- `POST /users/me/metrics` — log body measurement
- `GET /users/me/metrics` — metrics history
- Entities: `BodyMetrics`
- Migration: `V3__create_body_metrics_table.sql`
- This also resolves the register + body_metrics gap above

After that: dietary constraints, nutrition goals, then foods + food logs (the core product loop).

---

## Open Decisions

| Decision | Options | Status |
|---|---|---|
| Register includes body metrics? | Defer to `/users/me/metrics` vs. include in register payload | **Pending** |
| `isAccessTokenValid` error contract | Return false on expired (catch exception) vs. let it throw | **Pending** |
| Logout included in this branch? | Yes — `logout` + `logout-all` planned | **Yes** |

---

## Config Notes
- JWT secret in `application.yaml` must be ≥ 64 hex chars (32 bytes) for HMAC-SHA256
- `app.jwt.expiration-ms`: 900000 (15 min)
- `app.jwt.refresh-expiration-ms`: 604800000 (7 days) — used as `UserSession.expiresAt` TTL
