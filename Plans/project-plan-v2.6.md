# Meal planner: project plan (v2.6)

Updated 2026-11-29 after a further review of how recipe proposals should work. The terms are defined in [`CONTEXT.md`](../CONTEXT.md) and the technology choice in [ADR 0001](../docs/adr/0001-java-instead-of-go.md). The previous version is kept as [v2.5](./project-plan-v2.5.md).

The starting point is the same as before. The app should work in everyday life as early as possible. It runs locally at home, is backed up to Google Drive and is reached from the phone's browser over the local network. AI, RAG and agent tools are built on top of a base that already works, not before it.

## Changes since v2.5

- **Child-day blocks:** consecutive child days are cooked as exactly one batch. Child days therefore choose among recipes that are both child-friendly and keep.
- **Weekend blocks and weekday blocks:** the fish batch goes in a weekday block and the children's choice in the weekend block.
- **Taco on Fridays:** when a weekend block that starts on a Friday gets taco, the taco batch covers only the Friday and the rest of the weekend becomes leftovers days.
- **Preschool lunch:** a fixed schedule per weekday (Mon vegetarian, Wed fish, Thu vegetarian). Days on which the preschool may serve several categories (Tue, Fri) do not count. The children's batch avoids the preschool's category on the block's days. Preschool fish counts towards the fish target, which is exactly one fish per weekly menu for the children.
- **Preschool-free day:** during a holiday or a day home with a sick child, a single day is marked, and the preschool lunch does not apply.
- **Accepted menu and cooldown move into M1.** A menu is first a proposal and becomes accepted with a button, or automatically the day after its shopping day. Recipes that were in the previous accepted menu get a cooldown. What counts is the menu when its period ended. The cooldown applies only to proposals, never when the parent or the children choose themselves, and it gives way when nothing else fits.
- **Suggestion weights:** child favourite (child days), weekend food (weekend blocks) and *taco* (weekend blocks that start on a Friday) each get a weight, configurable and 3 by default. The weights add up.
- **Children's choice:** made only in menus with at least two child-day blocks, in the weekend block and never in the fish block. The proposal is chosen among all child-friendly recipes, with the weights taken into account.
- **A recipe appears at most once per weekly menu.**
- **Themes are removed.** T1-3b is dropped. The routine now lies in the fish, the children's choice, the weekend food and the taco weight.
- **T1-3 is split** into T1-3 (batches and day decisions), T1-3c (recipe proposals) and T1-3d (accepted menu and cooldown), so that each ticket can be finished in one or two evenings.
- **T3-5 shrinks** to soft down-weighting beyond the cooldown.

### How the children's batches turn out under 2-2-3 with the current preschool lunch

| Weekly menu | Block | Dinner avoids | Result |
|---|---|---|---|
| Short (Mon–Sat) | Wed–Thu (weekday) | fish (Wed), vegetarian (Thu) | Meat or chicken. The fish target is met by the preschool |
| Long (Sun–Sun) | Mon–Tue (weekday) | vegetarian (Mon) | **Fish** |
| Long (Sun–Sun) | Fri–Sun (weekend) | – | **Children's choice**, with a higher weight for weekend food and taco. Taco gives leftovers days Sat–Sun |

That is 3 cooking sessions for the children in 14 days, and 4 in the weekends that get taco.

## Decisions from the interviews

### Planning state and time

- **Current state:** nothing is built yet, so everything starts in Phase 0.
- **Time:** about 1–2 hours a week, in small steps that can be finished in an evening.
- **Biggest pain:** the weekly menu and the shopping list.
- **MVP:** recipes, a weekly menu that follows the household schedule, the preschool lunch and the history, and a merged shopping list. It runs on the laptop first (M1).
- **Order after the MVP:** first the children's choice, emergency meals and the staples list (Phase 1B), then operations and backup (Phase 2), and only then the pantry and AI.
- **AI/LLM/RAG:** waits until after M2.
- **The shopping list in the shop:** in v1 it is enough to copy or share the list as text (T1-10).
- **Recipe library:** Markdown files in `./import`, imported with a script (T1-8).

### Technology choices (see ADR 0001)

- **Backend:** Java (Spring Boot by default). **Frontend:** React as a Vite SPA. **Defaults:** Flyway and JUnit 5, with Maven or Gradle.

### Domain model in brief

| | Child day | Child-free day |
|---|---|---|
| Eaters | 3 | 1 |
| Chooses from | Main courses that are child-friendly and keep (taco on Fridays excepted) | Light main courses |
| Batches | Exactly one per child-day block | As few light batches as possible, with recipes that keep |
| Category target | Exactly one fish per weekly menu, preschool fish included | Own targets, configurable |
| Preschool lunch | Avoided | No effect |
| Suggestion weights | Child favourite, plus weekend food and taco in the weekend block | None |
| Cooldown | Yes | Yes |

Constraints are relaxed in this order when no recipe fits: **category targets → cooldown**. Light and child-friendly are never relaxed.

### Out of scope

- **Freezer inventory.**
- **Themes per weekday.**
- **Nutrition scoring per recipe:** the system varies the categories and takes the preschool lunch into account, but it does not judge how nutritious a recipe is.
- **The children as individual people.**

## Time realism (to flag)

Before M1 there are about 21 tickets (Phase 0: 6, Phase 1: 15). After that come 3 in Phase 1B and 10 in Phase 2. Phase 1 has two more tickets, since T1-3 is split and preschool lunch and cooldown have been added. T1-3b is dropped. Roughly, that is 3.5–4.5 months to M1 and 6.5–7.5 months to M2. The estimate is very uncertain.

- **If M1 drags on,** the suggestion weights (in T1-3c) and preschool-free days (in T1-2c) are the first to move to Phase 1B.
- Backup and the restore test (T2-5–T2-7) must not be cut.

**Checkpoint:** after T1-3c, re-estimate the pace and adjust the scope.

## Prerequisites

- **Stack:** Java backend and React frontend (Vite).
- **Database:** Postgres with pgvector, locally in Docker with a volume on the host.
- **Operations:** the NUC (Proxmox) from Phase 2. Development happens on the laptop.
- **Access:** Caddy is the only entry point on the home network, from Phase 2.
- **Backup:** a nightly pg_dump that rclone sends to Google Drive. The restore is tested.
- **LLM:** Anthropic API. Without network or key, the app falls back to the rule-based menu.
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
- The household uses the app on the home wifi. In the shop, the copied shopping list is used.
- The app is not reachable from outside, and no port is opened to the internet.
- When AI features are used, recipe data is sent externally, and every call costs money.
- The custody pattern is regular. Child days change at short notice about once a month, and that is handled by hand.
- The preschool menu is roughly fixed per weekday.
- The NUC's virtual machine has enough RAM. Checked in T2-1.

## Milestones

- **M1 (end of Phase 1, MVP):** the whole base flow works on the laptop and is tested at mobile width. The recipes are imported and tagged. The menu follows the household schedule, the shopping rule, the child-day blocks, the preschool lunch, the category targets and the cooldown. The first real weekly menu and shopping list can be made and accepted.
- **M1B (end of Phase 1B):** the children's choice, emergency meals and the staples list work.
- **M2 (end of Phase 2):** v1 is used for real on the NUC, reached from the phone, and the backup is restore-tested.

## Priority order

1. Phase 0 → Phase 1 → M1
2. Phase 1B → M1B
3. Phase 2 → M2
4. Phase 3 (pantry, preferences, soft down-weighting, suggested leftovers days)
5. Phases 4–6 (LLM, RAG, agents)
6. Backlog

---

## Phase 0: foundation (slimmed down)

**T0-1 Java skeleton (S)**: a Spring Boot project, folder structure and a health endpoint.
- AC: build and framework choices written down in the README · /api/health answers 200 · the structure is committed
- DoD: the build works · the README describes how to start locally

**T0-2 Compose skeleton (M)**: the services db (pgvector) and api (Java). Vite's dev server is used on the laptop. Configuration lives in .env.
- AC: `docker compose up` works from a clean checkout · multi-stage build or Jib · the JVM's memory is capped · no secrets in git
- DoD: verified on a clean machine · documented

**T0-3 Local Postgres with pgvector (S)**
- AC: the extension is enabled · the named volume survives down/up · Java reaches the database
- DoD: a test row survives a restart

**T0-4 Migration tool (S)**: Flyway.
- AC: migrations run automatically or with one command · on failure, startup stops clearly
- DoD: can be rerun · documented

**T0-5 Schema for recipes and items (M)**: the recipe template has metric units, total_time_min, serving count, optional nutrition values, category (for main courses), tags, ingredients and instructions. The item register: every ingredient points at an item and has a quantity, a unit and an optional note.
- AC: the schema is reviewed against `CONTEXT.md` · the tags (main course, child-friendly, child favourite, light, keeps, weekend food, emergency meal, free labels such as *taco*) can be added without a migration · embeddings wait until Phase 5
- DoD: the migration has run · the schema is documented

**T0-6 React skeleton (S)**: Vite + React. The dev server proxies /api.
- AC: a page shows the answer from /api/health
- DoD: the build works

## Phase 1: base features (M1 = MVP)

**T1-1 CRUD endpoints for recipes (M)**
- AC: POST/GET/PUT/DELETE · ingredients are linked to items, and a new item is created if it is missing · clear error on invalid input
- DoD: unit tests · tested by hand

**T1-2 Categories and tags (S)**
- AC: the category is limited to meat/chicken/fish/vegetarian and required for main courses · the API filters by category and tag
- DoD: all categories and tags are tested

**T1-2b Household schedule, custody patterns and shopping day (M)**: one or more custody patterns (2-2-3, 5-2-5-2, 7-7), each with an effective date and a shopping rule. Overrides per day and a moved shopping day per week.
- AC: the API returns the day type (by where the children eat dinner) for a date range · the pattern that took effect most recently applies · an override wins over the pattern · the API returns the shopping days, the menu periods and the child-day blocks (weekend or weekday blocks) · invalid input is rejected
- DoD: unit tests over at least four weeks of 2-2-3 (periods of 6 and 8 days), a switch to 7-7, an override and a moved shopping day

**T1-2c Preschool lunch and preschool-free days (S)**, *new*. A household setting gives the preschool lunch per weekday, as a category or none. Single weekdays can be marked as preschool-free.
- AC: the preschool lunch can be set and cleared per weekday · the API returns the preschool lunch for a date range, and preschool-free days and weekends give none · changes need no code change
- DoD: unit tests with a preschool-free day and a weekend

**T1-3 Weekly menu: periods, blocks, batches and day decisions (M)**, *split*. This is the menu's skeleton, without choosing the recipes.
- AC: the menu covers the period from one shopping day to the day before the next · every menu day has a day decision (Recipe/Leftovers day/No dinner) · every child-day block becomes exactly one batch · child-free stretches get as few batches as possible · a recipe that doesn't keep gives a one-day batch · the number of eaters follows the day type and can be changed per day · the menu is saved as a proposal and can be read back
- DoD: unit tests for batch building with menus of 6 and 8 days, consecutive blocks and days changed by hand

**T1-3c Recipe proposals (M)**, *new*. Chooses recipes for the batches from T1-3.
- AC: children's batches choose among main courses that are child-friendly and keep · child-free batches choose light main courses · the children's batch avoids the preschool's category on the block's days · exactly one fish per weekly menu for the children, preschool fish included, and any fish batch goes in a weekday block · the category targets for child-free days are followed · a recipe appears at most once per menu · the suggestion weights (child favourite, weekend food, taco in weekend blocks that start on a Friday) are configurable, 3 by default · when nothing fits, constraints are relaxed in the order category targets → cooldown, and light and child-friendly are never relaxed · the taco rule: when a weekend block that starts on a Friday gets taco, it covers the Friday and the rest of the block becomes leftovers days
- DoD: unit tests for every rule · tested with a normal and a sparse library · a statistical test shows that the weights give more favourites
*Checkpoint: re-estimate the pace after this ticket.*

**T1-3d Accepted menu and cooldown (S)**, *new*.
- AC: a menu can be accepted with a button · a menu that hasn't been accepted is accepted automatically the day after its shopping day · recipes in the previous accepted menu, as it was when its period ended, get a cooldown in proposals · the cooldown never applies to manual choices · a proposal that breaks the cooldown is marked "repeated from last week"
- DoD: unit tests for automatic acceptance, cooldown, a recipe that was swapped out and a cooldown that gives way

**T1-4 Swap a single recipe in the menu (S)**
- AC: a day can be swapped for another recipe, random or chosen, and recipes under cooldown are shown but can be chosen · only that day leaves its batch · if the cooking day is swapped, the cooking moves to the next day
- DoD: unit tests · tested by hand

**T1-5 Shopping list merged per item (M)**
- AC: ingredients are computed per batch and scaled by eaters divided by serving count · merged per item · metric units are converted, and pieces and weights are kept apart · the list follows the menu, and a ticked line (already at home) is remembered if it leaves and comes back · leftovers days and no dinner add no items · the tick state is stored in the database
- DoD: tests with overlapping items and with scaling

**T1-6 UI: recipe list and recipe view (M)**
- AC: list with name, category, time and tags · detail view · mobile first
- DoD: tested at mobile width

**T1-7 UI: create, edit and delete recipes (M)**
- AC: the form follows the recipe template, with serving count and tags · ingredients choose an item or create a new one · works with a mobile keyboard
- DoD: a recipe created, changed and deleted end to end

**T1-8 Import of existing Markdown recipes (M)**: two formats (the older one with `**Ingredienser**`/`**Gör såhär**`, the newer one with `**N portioner**` and italic quantities). The recipe files are in Swedish, so the importer reads Swedish headings, tags and units.
- AC: both formats are parsed · `tags` are mapped to tags and category · a missing serving count becomes 4 and the recipe is flagged · ingredients are mapped to items · lines that can't be parsed are flagged · the run can be repeated without duplicates
- DoD: at least about 20 main courses are loaded · the tags light, keeps, child-friendly and weekend food are set · there are **at least 2 fish recipes that are child-friendly and keep**, and enough child-friendly meat or chicken recipes that keep for the short menu
- **Prerequisite:** 64 of the 67 files in `./import` are empty and must be copied again.

**T1-9 UI: weekly menu and shopping list (M)**
- AC: the period is shown day by day, with child day or child-free day and the preschool lunch · the batches and the cooking day are visible · a day decision per day · the day type can be overridden, the shopping day moved and preschool-free days marked · the buttons "generate new", "swap recipe" and "accept menu" work · the menu shows whether it is a proposal or accepted · lines already at home can be ticked · large touch targets
- DoD: walked through at mobile width: generate → accept → open the list → tick what is at home → export

**T1-9b Dashboard endpoint (S)**, *new*. A compact endpoint, such as `/api/dashboard/today`, that Home Assistant can read (see T2-10).
- AC: the endpoint returns today's and tomorrow's dinner (recipe, leftovers day or no dinner), the day type, whether it is a cooking day and whether the menu is accepted · a short summary fits in at most 255 characters, and the details are separate fields · the server works out "today" in the household's time zone
- DoD: unit tests for date boundaries (midnight, shopping day, between two menus)

**T1-10 Copy the shopping list as text (S)**
- AC: the list is copied or shared as plain text, sorted alphabetically (Reminders and the shop apps sort it themselves), without ticked items (they are already at home), ready for Apple Reminders or a grocery chain's app
- DoD: tested on the phone

## Phase 1B: children's choice, emergency meals and the staples list (M1B)

**T1-11 Children's choice (S)**
- AC: the children's choice is made only in menus with at least two child-day blocks, in the weekend block and never in the fish block · the menu proposes a child-friendly recipe without cooldown, using the suggestion weights · the children can choose any child-friendly recipe, even one under cooldown · the choice can be made before or after the menu is generated
- DoD: unit tests for placement and for a choice that breaks the cooldown · walked through by hand

**T1-12 Emergency meals (S)**
- AC: recipes can be tagged as emergency meals · a view of their own is one tap away · an emergency meal can be swapped in for a day, and only that day leaves its batch · an emergency meal never adds anything to the shopping list
- DoD: tested with at least three tagged recipes, including the case where the children arrive at short notice

**T1-13 Fixed staples list (S)**
- AC: the staples list can be edited · it shows as a group of its own and is never merged with the recipes' ingredients · its tick state is reset when a new weekly menu starts
- DoD: walked through from the phone

## Phase 2: running at home, network and backup (M2)

**T2-1 Production-ready Compose on the NUC (M)**
- AC: the restart policy is unless-stopped · log rotation · health checks · secrets in .env on the host · a persistent volume · the JVM's memory is checked against the RAM · Caddy routes according to the architecture
- DoD: restart and crash are tested · documented

**T2-2 Stable address (S)**: a DHCP reservation and a local name.
- AC: the IP address is stable · the name resolves from the phone
- DoD: verified after a restart

**T2-3 Access from the phone (S)**
- AC: the app opens via the name · only Caddy is exposed
- DoD: tested on the home wifi

**T2-4 Simple access protection (S)**
- AC: a shared password via basic auth · the decision on a guest network is documented
- DoD: access without login gives 401

**T2-5 Google Drive connection for backup (S)**
- AC: rclone works from the NUC · the token is outside git · the OAuth app is in production mode
- DoD: still works after a week

**T2-6 Nightly database backup (M)**
- AC: scheduled · file names with dates · retention defined · the decision on encryption is documented
- DoD: a whole day has run and the file is on Drive

**T2-7 Restore test (S)**
- AC: restore into an empty Postgres · recipes, items, menus (proposals and accepted) with batches, the shopping list and the household settings (custody patterns, overrides, preschool lunch, preschool-free days, category targets, suggestion weights, staples list) are all there · a runnable routine
- DoD: carried out for real

**T2-8 Backup monitoring (S)**
- AC: the time of the last successful backup is visible · a failure is visible
- DoD: a deliberately caused failure has been detected

**T2-9 Operations and deployment docs (S)**
- AC: update, rollback and restore · can be followed without prior knowledge
- DoD: tried once

**T2-10 The weekly menu in Home Assistant (S)**, *new*. A REST sensor in Home Assistant reads T1-9b and shows the menu on a dashboard at home. The integration only shows the menu, and nothing is controlled from HA.
- AC: HA reads the endpoint via Caddy · login is solved without opening the rest of the app, for example with a token of its own for that endpoint or by letting only HA's IP address through · the decision is documented together with T2-4 · a dashboard card shows today's and tomorrow's dinner and day type
- DoD: the card shows in HA, and the sensor survives restarts of both the app and HA
- *Note:* an iframe card is not included. It needs HTTPS (B-3) if HA is reached via HTTPS.

## Phase 3: pantry, preferences and everyday support

**T3-1 CRUD for the pantry (M)**, linked to the item register.
**T3-2 UI: pantry (M)**
**T3-3 Allergy and preference filtering (S)**
**T3-4 Pantry-aware menu and shopping list (M)**
**T3-5 Soft down-weighting beyond the cooldown (S)**, *changed*. Recipes used in the last few weeks, beyond the previous menu, get a lower weight but are not excluded. Builds on the history of accepted menus from T1-3d.
**T3-7 Suggested leftovers days (S)**: the app adds leftovers days automatically based on the household schedule.
**T3-8 Holiday periods (S)**, *new, optional*: preschool-free periods are entered in advance, if marking the days one by one gets tedious.

## Phase 4: LLM (via API) and weather

Starts after M2.

**T4-1 Claude as LLM provider (S)**: a provider interface with an implementation for Anthropic and a mock. Costs are logged.
**T4-2 Menu generation via LLM (M)**: follows the same rules as T1-3–T1-3d and T1-11, and falls back on the rule-based menu.
**T4-3 Weather from Open-Meteo (M)**
**T4-4 Evaluate menu quality (S)**

## Phase 5: RAG

**T5-1 Choose an embedding model (S)** · **T5-2 Embeddings for recipes (M)** · **T5-3 Semantic recipe search (M)**

## Phase 6: agent tools

**T6-1 import_recipe_from_url (M)** · **T6-2 Spike: Apple Reminders (S)** · **T6-3 Export to Reminders (M)** · **T6-4 Agent orchestration (L)** · **T6-5 Architecture diagram (S)**

AC and DoD for Phases 3–6 are unchanged since [v2.5](./project-plan-v2.5.md), except where marked *changed* or *new*.

## Backlog

- **B-1 Barcode scanning via Open Food Facts (M)**
- **B-2 Access from outside the home (M)**, postponed
- **B-3 HTTPS on the home network and installing as an app (S)**
- **B-4 Double-batch tip (S)**: a flag for freezing, not to be confused with batch or keeps
- **B-5 The shopping list as a to-do list in Home Assistant (M)**: the app syncs the shopping list to a to-do list in HA. With remote access to HA it could replace B-2 and T6-2–T6-3. It becomes relevant if the HA integration should do more than show the menu.

## Open questions

- **Preschool lunch as a hard or soft constraint:** should avoiding the preschool's category be able to give way when no recipe fits, and if so, where in the order?
- **Category targets for child-free days:** which numbers should apply, for example at least one vegetarian batch?
- **Java framework and build tool (T0-1).**
- **The import (T1-8):** copy the 64 empty recipe files again.
- **RAM in the NUC's virtual machine (T2-1).**
- **Pace:** follow up after T1-3c.

Sizes: S = small, M = medium, L = large.
