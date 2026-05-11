# UX Flows

Soft reference — key user journeys sketched as prose. Screen-level details defined during implementation.

---

## 1. Onboarding

First time a user opens the app. Goal: collect minimum viable data to be useful on day one.

**Steps:**
1. **Register** — email, password, display name
2. **Body metrics** — height, weight, date of birth, biological sex, activity level
3. **Dietary constraints** — checklist of common allergens and restrictions (gluten, dairy, nuts, pork, vegan, etc.). Skippable.
4. **Goal setup** — backend computes a TDEE-based calorie suggestion. User confirms or adjusts. Macro targets optional.
5. **Done** — land on daily dashboard

**Principles:**
- Linear flow, no branching
- Steps 3 and 4 are skippable — user can configure later in profile
- Progress indicator visible throughout
- No account verification email for MVP — straight to app after register

---

## 2. Daily Logging — Core Loop

The most frequent interaction. Must be fast.

**Happy path (familiar food):**
1. User opens app → lands on daily dashboard
2. Taps "Log food"
3. Searches for food by name
4. Selects food from results
5. Enters quantity in grams
6. Optionally selects meal slot (Breakfast / Lunch / Dinner / Snack)
7. Confirms → log entry created, dashboard updates

**Backdating:**
- From the dashboard, user can navigate to a past date
- Logging flow is identical — `logged_date` is set to the selected date, not today

**Key friction points to avoid:**
- Search must return results fast — no loading spinner on first keystroke
- Quantity field defaults to 100g — most common mental unit
- Meal slot is optional — never block logging because of missing grouping

---

## 3. Food Search

Triggered from the logging flow.

**Flow:**
1. User types in search box
2. Results appear as user types (debounced)
3. Results show: food name, brand (if any), calories per 100g
4. User taps a result → goes to quantity entry
5. Quantity entered → log confirmed

**Edge cases:**
- No results → show "Food not found" with a note that custom foods are coming
- Slow connection → show loading state, not blank screen

---

## 4. Daily Dashboard

The home screen. Answers: "How am I doing today?"

**Sections:**
1. **Date navigator** — today's date, arrows to go back/forward
2. **Macro summary** — calories consumed vs. target, progress bars for protein / carbs / fat (only shown if targets set)
3. **Log entries** — grouped by meal slot if meal_time set, otherwise chronological. Each entry shows food name, quantity, calories.
4. **AI suggestions button** — "What should I eat?" — triggers `/dashboard/suggestions`

**Principles:**
- Backend computes all totals — frontend only renders
- If no goal set, show totals only (no progress bars)
- Navigating to a past date shows historical data, not today's

---

## 5. Goal Setup

Accessible from onboarding and from profile settings.

**Flow:**
1. Backend computes TDEE from current body metrics
2. User sees suggested calorie target with brief explanation ("Based on your stats, we suggest X kcal/day")
3. User can accept suggestion or enter a custom value
4. Optionally set macro targets (protein / carbs / fat in grams) — each independent, all optional
5. `effective_from` defaults to today — user can set a future date if planning ahead
6. Save → new nutrition_goal row created

**Principles:**
- Never block goal creation if macros are not set — calories only is valid
- Show what the macro split looks like as percentages if all three are set (informational only)
