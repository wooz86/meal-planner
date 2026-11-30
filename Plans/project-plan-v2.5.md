# Meal planner: project plan (v2.5)

Updated 2026-11-29 after a review of the domain model. The terms are defined in [`CONTEXT.md`](../CONTEXT.md) and the technology choice in [ADR 0001](../docs/adr/0001-java-instead-of-go.md). The starting point is the same as before. The app should work in everyday life as early as possible. It runs locally at home, is backed up to Google Drive and is reached from the phone's browser over the local network. AI, RAG and agent tools are built on top of a base that already works, not before it.

*Superseded by [v2.6](./project-plan-v2.6.md).*

## Changes since v2.4

- **Batches:** a recipe is cooked in a batch that can cover several menu days. A batch covers only days of the same day type and always lies within one weekly menu. The shopping list is computed per batch. Only recipes tagged **keeps** can be in a batch that covers more than one day.
- **Day decisions:** every menu day is exactly one of *Recipe*, *Leftovers day* or *No dinner*. The word "leftovers" is replaced by leftovers day, and "skip" by no dinner.
- **Eaters and serving count:** recipes get a serving count. The number of eaters follows the day type, 3 on a child day and 1 on a child-free day, and can be changed for a single day.
- **Child-free days:** they choose only from recipes tagged **light**. By default, a light batch that covers several days is planned.
- **Child days:** they choose only from recipes tagged **child-friendly**, and light recipes may be included. The category target is exactly one fish batch per weekly menu. Themes apply only on child days.
- **Custody patterns:** the pattern is general (2-2-3, 5-2-5-2 or 7-7) and has an effective date. A new pattern can therefore replace the old one when the children grow older.
- **Shopping day and weekly menu:** the shopping day is set by the pattern's shopping rule. For 2-2-3 it is Sunday, or Monday if the Sunday is a child day. A weekly menu runs from one shopping day to the day before the next, and under 2-2-3 it alternates between 6 and 8 days. The shopping day can be moved by hand for a single week.
- **Item register:** every ingredient points at an item. The shopping list merges the ingredients per item, but amounts in pieces and in grams are kept apart.
- **The staples list:** it moves from Phase 3 to Phase 1B and is now T1-13.
- **Leftovers day (T3-7):** it shrinks, since leftovers day already exists as a day decision in M1. What remains in Phase 3 is for the app to suggest leftovers days automatically.
- **The import (T1-8):** it reads two Markdown formats and sets 4 servings with a flag when the serving count is missing. Only recipes tagged `huvudrätt` (main course) can be chosen for a menu.
- **Children's choice:** the children make one shared choice per weekly menu. It preferably goes on a child day without a theme and wins over the theme if they fall on the same day.
- **Frequent schedule changes have been considered.** Child days change at short notice about once a month. That is handled with overrides, swapping recipes, emergency meals, leftovers days and no dinner, so the model does not change for it.

## Decisions from the interviews

### Planning state and time

- **Current state:** nothing is built yet, so everything starts in Phase 0.
- **Time:** about 1–2 hours a week. The plan therefore consists of small steps that can be finished in an evening.
- **Biggest pain:** the weekly menu and the shopping list. Those are what v1 should solve.
- **MVP:** recipes, a weekly menu that follows the household schedule and themes, and a merged shopping list. It runs on the laptop first (M1).
- **Order after the MVP:** first the children's choice, emergency meals and the staples list (Phase 1B), then operations and backup (Phase 2), and only then the pantry and AI.
- **AI/LLM/RAG:** waits until after M2. No early LLM spike.
- **The shopping list in the shop (B-2):** in v1 it is enough to copy or share the list as text.
- **Recipe library:** the existing recipes are Markdown files in `./import` and are imported with a script (T1-8).

### Technology choices (2026-11-28, see ADR 0001)

- **Backend:** Java instead of Go.
- **Frontend:** React as a Vite app (SPA). Caddy serves the built files in production.
- **Defaults that can change in T0-1:** Spring Boot, Maven or Gradle, Flyway and JUnit 5.

### Domain model (2026-11-29)

All terms are defined in [`CONTEXT.md`](../CONTEXT.md). The most important rules:

| Day type | Eaters | Chooses from | Default | Themes | Category target |
|---|---|---|---|---|---|
| Child day | 3 | Child-friendly main courses | Recipe | Yes | Exactly 1 fish per weekly menu, other targets configurable |
| Child-free day | 1 | Light main courses | Light batch covering several days | No | Own, configurable |

### Out of scope

- **Freezer inventory**, meaning portions, dates and a link to the menu, is left out entirely. The double-batch tip (B-4) is only a flag on the recipe.
- **Nutrition scoring:** the system varies the categories, but it does not judge how nutritious a recipe is.
- **The children as people:** the children's choice is made jointly, and the children are not modelled as individual people.

## Time realism (to flag)

Before M1 there are about 18 tickets (Phase 0: 6, Phase 1: 12). After that come 3 in Phase 1B and 9 in Phase 2. With 1–2 hours a week, that is roughly 3–4 months to M1 and 6–7 months to M2. The estimate is very uncertain.

Batches, the shopping rule and scaling by eaters make T1-2b, T1-3 and T1-5 bigger than in v2.4. T1-2b and T1-3 now count as M. Switching to Java should shorten single tickets, but that has not been measured.

- Phase 0 is slimmed down, and Caddy only arrives in Phase 2.
- M1 is the first time the family can use the app.
- Backup and the restore test (T2-5–T2-7) must not be cut.
- **If M1 drags on, T1-3b (themes) moves to Phase 1B first.** After that, the category targets can be simplified to apply only to fish on child days.

**Checkpoint:** after T1-3 (the weekly menu), re-estimate the pace and adjust the scope.

## Prerequisites

- **Stack:** Java backend and React frontend (Vite).
- **Database:** Postgres with pgvector, locally in Docker with a volume on the host.
- **Operations:** the NUC (Proxmox) after the MVP (Phase 2). Development happens on the laptop.
- **Access:** Caddy is the only entry point on the home network, from Phase 2. It serves the React build and forwards /api to the Java API.
- **Backup:** a nightly pg_dump that rclone sends to Google Drive. The restore is tested.
- **LLM:** Anthropic API. Embeddings come from an external API (T5-1). Without network or key, the app falls back to the rule-based menu.
- **Memory:** the JVM's memory is capped explicitly in Compose (T2-1).

## Target architecture

```
Phone (browser) ──► Caddy :80 ──┬─► React build (static files)
                                └─► Java API (/api) ──► Postgres + pgvector (local volume)
                                             │
Backup job (cron) ── pg_dump ── rclone ──► Google Drive
(later, outgoing calls) Anthropic API · embeddings API · Open-Meteo
```

## Assumptions to confirm

- "Local" means the NUC at home, which is always on.
- The household uses the app on the home wifi. In the shop, the copied shopping list (T1-10) is used.
- The app is not reachable from outside, and no port is opened to the internet.
- When AI features are used, recipe data is sent to external APIs, and every call costs money.
- The custody pattern is regular and can be described with a start date. Exceptions are handled with overrides. Child days change at short notice about once a month.
- The NUC's virtual machine has enough RAM for the JVM and Postgres. Checked in T2-1.

## Milestones

- **M1 (end of Phase 1, MVP):** the whole base flow works on the laptop and is tested at mobile width. The recipes are imported. The menu follows the household schedule, the shopping rule, the batches and the themes. The first real weekly menu and shopping list can be made.
- **M1B (end of Phase 1B):** the children's choice, emergency meals and the staples list work.
- **M2 (end of Phase 2):** v1 is used for real. It runs on the NUC, is reached from the phone, and the backup to Google Drive is restore-tested.

## Priority order

1. Phase 0 (slimmed down) → Phase 1 → M1
2. Phase 1B → M1B
3. Phase 2 → M2
4. Phase 3 (pantry, preferences, history, suggested leftovers days)
5. Phases 4–6 (LLM, RAG, agents)
6. Backlog (B-1 – B-4)

---

## Phase 0: foundation (slimmed down)

**T0-1 Java skeleton (S)**: a Spring Boot project (unless you choose something else), folder structure and a health endpoint.
- AC: build and framework choices written down in the README · /api/health answers 200 · the structure is committed
- DoD: the build works · the README describes how to start locally

**T0-2 Compose skeleton (M)**: the services db (pgvector image) and api (Java). The frontend runs with Vite's dev server on the laptop. Configuration lives in .env.
- AC: `docker compose up` starts db and api from a clean checkout · multi-stage build or Jib for api · the JVM's memory is capped · secrets are not in git
- DoD: verified on a clean machine · documented in the README

**T0-3 Local Postgres with pgvector (S)**
- AC: the pgvector extension is enabled · data lives on a named volume and survives down/up · Java reaches the database
- DoD: the connection is verified from Java · a test row survives a restart

**T0-4 Migration tool (S)**: Flyway or equivalent.
- AC: migrations run through the tool, automatically at startup or with one command · on failure, startup stops clearly
- DoD: can be rerun without a crash · documented

**T0-5 Schema for recipes and items (M)**, *changed*. The recipe template has metric units, total_time_min, **serving count**, optional EU nutrition values, category (only for main courses), **tags**, ingredients and instructions. There is an **item register**, and every ingredient points at an item and has a quantity, a unit and an optional note such as "chopped". Recipes entered by hand and recipes generated by an LLM are treated the same.
- AC: the schema is reviewed against the recipe template and `CONTEXT.md` · a test recipe with ingredients pointing at items is created and read via SQL · tags (main course, child-friendly, child favourite, light, keeps, emergency meal, free theme labels) can be added without migrating existing rows · the embeddings column waits until Phase 5
- DoD: the migration has run · the schema is documented

**T0-6 React skeleton (S)**: Vite + React (TypeScript if you like). The dev server proxies /api.
- AC: a page calls /api/health via the proxy and shows the answer
- DoD: the build works · runs against the local Java API

## Phase 1: base features (M1 = MVP)

**T1-1 CRUD endpoints for recipes (M)**
- AC: POST/GET/PUT/DELETE following the recipe template · ingredients are linked to items (a new item is created if missing) · clear error on invalid input
- DoD: unit tests for successful and failing cases · tested by hand · reviewed

**T1-2 Categories and tags (S)**, *changed*.
- AC: the category is limited to meat/chicken/fish/vegetarian and required only for main courses · filtering in the API by category and tag (main course, child-friendly, light, keeps)
- DoD: all four categories and the tags are tested · the migration has run

**T1-2b Household schedule, custody patterns and shopping day (M)**, *changed, was S*. A household setting with one or more **custody patterns**. Each pattern is a repeating sequence of blocks, such as 2-2-3, 5-2-5-2 or 7-7, with an effective date and a **shopping rule** (preferred weekday and a fallback day). Single days can be overridden, and the shopping day can be moved for a single week.
- AC: the API returns the day type (child day/child-free day, defined by where the children eat dinner) for any date range · the pattern that took effect most recently applies · an override wins over the pattern · the API returns the shopping days and the weekly menu periods in a range · a moved shopping day applies · invalid patterns and dates are clearly rejected
- DoD: unit tests over at least four weeks of 2-2-3, including periods of 6 and 8 days, a switch to 7-7 mid-range, an override and a moved shopping day

**T1-3 Rule-based weekly menu with batches (M)**, *changed*. No LLM. The menu covers the period from one shopping day to the day before the next. Every menu day gets a **day decision** (Recipe/Leftovers day/No dinner). The recipes are grouped into **batches**.
- AC: child days choose child-friendly main courses, and child-free days choose light main courses · the number of eaters follows the day type and can be changed per day · a batch covers only consecutive days of the same day type, lies within the menu and covers more than one day only if the recipe keeps · child-free days get as few light batches as possible by default · in a menu longer than seven days, the last day is by default part of a batch cooked the day before · category targets apply per day type, with exactly one fish batch per weekly menu on child days, and are aimed for without failing when the library is sparse · a day can be set to leftovers day or no dinner · the menu is saved and can be read back
- DoD: unit tests for batch building, the category targets and the day types · tested with both a normal and a sparse library and with menus of 6 and 8 days

*Checkpoint: re-estimate the pace after this ticket.*

**T1-3b Themes per weekday (S)**, *changed*. Fixed, optional themes per weekday, pointing at a tag (*taco*, *pasta*) or a category (fish). A theme applies only when the day is a child day.
- AC: a theme is linked to a weekday and can be empty · the menu follows the theme when there is a matching child-friendly recipe, and otherwise uses the normal distribution without failing · themes are ignored on child-free days · themes can be changed without a code change
- DoD: unit tests with and without a matching recipe and for a theme on a child-free day
*If M1 drags on, this ticket can move to Phase 1B. Rotating themes are not included.*

**T1-4 Swap a single recipe in the menu (S)**, *changed*.
- AC: a day can be swapped for another recipe (random or chosen) · only that day leaves its batch · if the cooking day is swapped, the cooking moves to the next day of the batch · the rest of the menu is unchanged
- DoD: unit tests, including swapping the cooking day · tested by hand

**T1-5 Shopping list merged per item (M)**, *changed*.
- AC: ingredients are computed per batch and scaled by eaters divided by the recipe's serving count · merging is per item · metric units are converted (g/kg, dl/l, tbsp/tsp/pinch) · pieces and weight for the same item are kept apart as sub-lines · the list follows the menu as it is now, but ticked items stay · leftovers days and no dinner add no items · the tick state is stored in the database so that all devices see the same list
- DoD: tests with overlapping items (g and kg, pieces and g) and with scaling · unit tests for the logic

**T1-6 UI: recipe list and recipe view (M)**
- AC: list with name, category, time and tags · detail view with ingredients and instructions · empty and loading states are handled · mobile first
- DoD: tested at mobile width · works against the real API

**T1-7 UI: create, edit and delete recipes (M)**
- AC: the form follows the recipe template, including serving count and tags · ingredients choose an item or create a new one · validation is shown clearly · works with a mobile keyboard
- DoD: tested at mobile width · a recipe created, changed and deleted end to end

**T1-8 Import of existing Markdown recipes (M)**, *changed*. The recipes are in `./import`, written in Swedish. There are two formats:
- *Older:* YAML front matter with `tags`, then `**Ingredienser**` with a bullet list, sometimes sub-headings such as "Sås:", and `**Gör såhär**` with a bullet list. The serving count is missing.
- *Newer:* front matter with `tags`, a description, `**N portioner**`, quantities in italics (`- *400 g* spaghetti`) and numbered steps.
- AC: the script reads all .md files in the folder · both formats are parsed · `tags` are mapped to tags (`huvudrätt` → main course, `barnvänligt` → child-friendly, `vegetariskt`/`kött`/… → category) · `favorit` is kept as a free tag · a missing serving count becomes 4 and the recipe is flagged · ingredients are mapped to items · units are normalised (dl, msk, tsk, krm count as metric) and lines that can't be parsed are flagged · recipes that couldn't be parsed are reported instead of being skipped silently · the script can be rerun without duplicates
- DoD: at least about 20 main courses are loaded and all four categories are present · the tags light and keeps are set on relevant recipes · the weekly menu gives varied results
- **Prerequisite:** 64 of the 67 files in `./import` are empty (0 bytes), probably iCloud or Obsidian files that weren't downloaded. They must be copied again.

**T1-9 UI: weekly menu and shopping list (M)**, *changed*.
- AC: the menu shows the period day by day and clearly marks child days and child-free days · the batches are visible, so it is clear which days belong together and which is the cooking day · every day shows its day decision (Recipe/Leftovers day/No dinner) · the day type can be overridden and the shopping day moved · the theme is shown on child days · "generate new" and "swap recipe" work · the shopping list shows grouped items that can be ticked · large touch targets
- DoD: walked through by hand at mobile width: generate menu → open the list → tick

**T1-10 Copy the shopping list as text (S)**
- AC: a button copies the list as plain text, or opens the share sheet, with one item per line, grouped · ticked items are left out
- DoD: tested on the phone by pasting into Notes or Reminders

## Phase 1B: children's choice, emergency meals and the staples list (M1B)

**T1-11 Children's choice (S)**, *changed*.
- AC: recipes can be tagged as child favourite (only child-friendly recipes) · the menu reserves one child day per weekly menu for the children's shared choice, preferably a child day without a theme · if the choice falls on a day with a theme, the choice wins · without child favourites, the menu falls back to a normal day · the choice can be made in the UI before the menu is generated
- DoD: unit tests for the reservation with and without favourites and with and without themes · walked through by hand

**T1-12 Emergency meals (S)**
- AC: recipes can be tagged as emergency meals · a view of their own is one tap away from the menu · a button swaps an emergency meal in for a day, and only that day leaves its batch · an emergency meal never adds anything to the shopping list · the feature does not need the pantry (Phase 3)
- DoD: tested with at least three tagged recipes · walked through by hand, including the case where the children arrive at short notice

**T1-13 Fixed staples list (S)**, *moved from T3-6*. Staples (milk, bread, eggs, fruit and so on) show as a group of their own on the shopping list and can be ticked.
- AC: the staples list can be edited · it shows as a group of its own · it is never merged with the recipes' ingredients, so the same item can appear both there and among the ingredients · its tick state is reset when a new weekly menu starts
- DoD: walked through by hand from the phone

## Phase 2: running at home, network and backup (M2)

**T2-1 Production-ready Compose on the NUC (M)**: Docker in a virtual machine or LXC on Proxmox. Caddy becomes the only entry point.
- AC: the restart policy is unless-stopped · log rotation · health checks · secrets in .env on the host · the database volume is on persistent storage · the JVM's memory is capped and checked against the virtual machine's RAM · Caddy routes according to the target architecture
- DoD: a restart of the virtual machine and a crash of a single container are tested · verified via Caddy · documented

**T2-2 Stable address (S)**: a DHCP reservation and a local name (mDNS, such as mealplanner.local, or router DNS).
- AC: the IP address doesn't change on restart · the name resolves from the phone
- DoD: verified after a restart · documented

**T2-3 Access from the phone (S)**
- AC: the app opens via the name · Caddy is the only exposed port · no port forwarding
- DoD: tested on the phone on the home wifi, also after the phone has been off the network

**T2-4 Simple access protection (S)**
- AC: a shared password via basic auth in Caddy · the decision on separating the guest network is documented
- DoD: access without login gives 401 · the phone can save the login

**T2-5 Google Drive connection for backup (S)**: an rclone remote for a folder of its own, with its own OAuth client in production mode.
- AC: `rclone lsd` against Drive works from the NUC · the token is outside git · the setup is documented
- DoD: still works after at least a week

**T2-6 Nightly database backup (M)**: `pg_dump -Fc`, compression and rclone to Drive.
- AC: the run is scheduled · file names include the date · retention defined (for example 14 daily and 8 weekly) · the decision on encryption is documented
- DoD: a whole scheduled day has run and the file is on Drive

**T2-7 Restore test (S)**
- AC: the latest dump is restored into an empty Postgres · recipes, items, menus with batches, the shopping list and household settings (custody patterns, overrides, themes, category targets, staples list) are there · the steps exist as a runnable routine
- DoD: carried out for real and repeated after every larger schema change

**T2-8 Backup monitoring (S)**
- AC: the time of the last successful backup is visible · a failed run is visible
- DoD: a deliberate failure has been caused and detected
*If time is short, this ticket comes last in Phase 2, but it is not dropped.*

**T2-9 Operations and deployment docs (S)**
- AC: steps for update, rollback and restore · the instructions can be followed without prior knowledge
- DoD: the instructions have been tried once

## Phase 3: pantry, preferences and everyday support

**T3-1 CRUD for the pantry (M)**: the stock is linked to items in the item register.
- AC: POST/GET/PUT/DELETE · the stock can be adjusted without deleting the entry
- DoD: unit tests · tested by hand

**T3-2 UI: pantry (M)**
- AC: list, add and adjust quantity
- DoD: tested at mobile width

**T3-3 Allergy and preference filtering (S)**
- AC: recipes are tagged with allergens and preferences · the menu excludes the matching ones
- DoD: tested with two settings

**T3-4 Pantry-aware menu and shopping list (M)**
- AC: recipes covered by the pantry are preferred · the shopping list subtracts what is already there · works with an empty pantry
- DoD: tested with a full and an empty pantry

**T3-5 Two weeks of history with soft down-weighting (M)**
- AC: 14 days of use are tracked · recently used recipes are weighted down but not excluded · a prerequisite for rotating themes
- DoD: tested with a sparse library

**T3-7 Suggested leftovers days (S)**, *changed*. Leftovers day already exists as a day decision. Here, the app adds leftovers days automatically based on the household schedule, for example before a handover.
- AC: a setting gives which day becomes a leftovers day, relative to the schedule, or turns the feature off · the leftovers day is added as a day decision when the menu is generated
- DoD: unit tests with and without a leftovers day

## Phase 4: LLM (via API) and weather

Phase 4 starts only after M2.

**T4-1 Claude as LLM provider (S)**: a provider interface in Java with an implementation for Anthropic and a mock. The model is chosen in configuration when the work starts.
- AC: the key is in an environment variable · timeout and retry · responses are parsed into the recipe structure · costs are logged
- DoD: tested against the real API · the cost per menu generation is documented

**T4-2 Menu generation via LLM (M)**: follows day types, batches, light and child-friendly, category targets, themes and the children's choice.
- AC: can be switched against the rule-based menu · on failure, the rule-based menu is used · generated recipes are validated before they are saved
- DoD: the failure scenarios are tested

**T4-3 Weather from Open-Meteo (M)**
- AC: the weather is used as a signal · a missing response is not critical
- DoD: tested with two weather situations

**T4-4 Evaluate menu quality (S)**
- AC: at least 5 cases are documented · a recommendation is written down
- DoD: the decision on the default mode is documented

## Phase 5: RAG

**T5-1 Choose an embedding model (S)**
- AC: the decision and reasoning are written down · the dimension is fixed
- DoD: the migration for the vector column and index has run

**T5-2 Embeddings for recipes (M)**
- AC: all recipes get embeddings · the run can be repeated without duplicates · on API failure, it retries later
- DoD: the count is verified

**T5-3 Semantic recipe search (M)**
- AC: the endpoint returns the most similar recipes · the results are reasonably relevant for three test queries
- DoD: tests · a search box in the UI

## Phase 6: agent tools

**T6-1 Tool: import_recipe_from_url (M)**
- AC: the recipe is structured according to the template · three sites' structures are handled
- DoD: tested against three real URLs

**T6-2 Spike: the shopping list to Apple Reminders (S)**
- AC: an approach is chosen and justified · a working proof of concept exists
- DoD: the decision is documented

**T6-3 Export to Reminders (M)**
- AC: every item becomes an entry of its own · no duplicates
- DoD: verified by hand

**T6-4 Agent orchestration (L)**
- AC: menu → merging → export end to end · failures are reported clearly
- DoD: an end-to-end test and a failure scenario are carried out

**T6-5 Update the architecture diagram (S)**
- AC: the diagram reflects operations, backup and the external APIs
- DoD: saved in an editable format

## Backlog

**B-1 Barcode scanning via Open Food Facts (M)**
**B-2 Access from outside the home (M)**, *postponed*: for example Tailscale or a PWA with an offline cache.
**B-3 HTTPS on the home network and installing as an app (S)**
**B-4 Double-batch tip (S)**: a flag for recipes that suit doubling and freezing, without stock keeping. Not to be confused with batch or keeps.

## Open questions

- **Java framework and build tool (T0-1):** Spring Boot? Maven or Gradle?
- **Category targets (T1-3):** which numbers should apply, beyond exactly one fish batch on child days? For example at least one vegetarian batch on child-free days?
- **Themes (T1-3b):** which themes per weekday do you want to start with?
- **The import (T1-8):** copy the 64 empty recipe files again.
- **RAM in the NUC's virtual machine:** decides the JVM settings in T2-1.
- **Pace:** follow up after T1-3.

Sizes: S = small, M = medium, L = large.
