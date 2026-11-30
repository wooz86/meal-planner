# Spec: M1 core of the weekly menu

Label: `ready-for-agent`
Covers plan tickets: T1-2b, T1-2c, T1-3, T1-3c, T1-3d, T1-4, T1-5, T1-9b (see `Plans/project-plan-v2.6.md`).
Vocabulary: [`CONTEXT.md`](../../CONTEXT.md). This spec uses the glossary's term names, and the glossary is the source of truth for meaning.
Respects: [ADR 0001](../adr/0001-java-instead-of-go.md), so the backend is Java (Spring Boot by default).

## Problem Statement

A single parent shares custody of two preschool children on a 2-2-3 pattern. Every week they have to decide what to cook for dinner, and then write a shopping list for it. The decision depends on several things:

- which days the children eat dinner at home
- what the preschool served for lunch that day
- what was eaten last week
- the parent's own wish to eat light food when alone
- the wish to cook as rarely as possible

Today all of this is worked out in the parent's head and redone every week. It is the biggest everyday pain point. The parent has about 1–2 hours a week to build the tool, so the first version has to remove this pain without extra features.

## Solution

The system generates a **weekly menu proposal** for the period between two **shopping days**. It does this from the household's custody pattern, the preschool lunch schedule, the recipe library and the previously accepted menu.

The proposal groups dinners into **batches**, meaning one cooking session that covers one or more days:

- **Child days** in a row are cooked as exactly one batch.
- **Child-free days** get as few light batches as possible.

The proposal follows these rules:

- Fish appears once per menu for the children. Preschool fish counts towards this.
- The proposal avoids repeating the preschool's lunch category.
- The proposal does not repeat last menu's recipes. This is the **cooldown**.
- **Child favourites**, **weekend food** and Friday taco get a boost.

The parent can adjust single days, swap recipes and mark days as **leftovers day** or **no dinner**. Then the parent accepts the menu, or it accepts itself the day after the shopping day.

A merged **shopping list**, scaled to how many people eat each batch, always follows the current menu. A compact dashboard endpoint lets Home Assistant show today's and tomorrow's dinner.

## User Stories

### Schedule and periods

1. As the parent, I want to describe my custody arrangement as a repeating **custody pattern**, such as 2-2-3, with a start date, so that I don't have to enter child days by hand.
2. As the parent, I want "child day" to mean "the children eat dinner at home that day", so that handover days are classified by dinner and not by where the children sleep.
3. As the parent, I want to add a new custody pattern with an effective-from date, such as 7-7 when the children are older, so that the change applies from that date without rewriting history.
4. As the parent, I want past menus to stay correct after a pattern change, so that history still makes sense.
5. As the parent, I want to override the day type of a single day, so that holidays, swaps and last-minute changes are reflected.
6. As the parent, I want an override to win over the pattern, so that the actual situation always applies.
7. As the parent, I want each custody pattern to carry a **shopping rule**, meaning a preferred weekday plus a fallback day used when the preferred day is a child day, so that the shopping day fits each arrangement.
8. As the parent, under 2-2-3, I want to shop on Sunday, or on Monday when that Sunday is a child day, so that I never have to shop with the children.
9. As the parent, I want to move the shopping day for a single week, so that one-off changes are possible.
10. As the parent, I want a weekly menu to run from one shopping day to the day before the next one, so that one shopping list matches one shopping trip, even when that means 6 or 8 days.
11. As the parent, I want to see the day type for any date range, so that I can check that the schedule is right.
12. As the parent, I want invalid patterns or dates rejected with a clear message, so that I don't silently get a wrong schedule.

### Preschool lunch

13. As the parent, I want to set the **preschool lunch** category per weekday (Mon vegetarian, Wed fish, Thu vegetarian), so that dinner doesn't repeat what the children ate for lunch.
14. As the parent, I want to leave a weekday empty when the preschool serves several possible categories (for example Tue chicken or meat, Fri vegetarian or meat), so that uncertain days don't restrict dinner.
15. As the parent, I want to mark a single weekday as a **preschool-free day**, for example during holidays or when I'm home with a sick child, so that the preschool lunch isn't counted that day.
16. As the parent, I want preschool lunch to apply only on child days, so that weeks with the other parent don't affect my menu.

### Batches and day decisions

17. As the parent, I want every **menu day** to have exactly one **day decision**: Recipe, Leftovers day or No dinner, so that the plan is unambiguous.
18. As the parent, I want each run of consecutive child days, a **child-day block**, to be cooked as exactly one batch, so that I cook as rarely as possible when the children are with me.
19. As the parent, I want child-free days to get as few batches as possible, so that I cook rarely when I'm alone too.
20. As the parent, I want a batch to cover several days only if the recipe is marked **keeps**, so that I don't eat reheated food that tastes bad.
21. As the parent, I want a batch never to cross from child days into child-free days, or into the next menu, so that the children's food and my light food stay separate.
22. As the parent, I want the first day of a batch to be shown as its **cooking day**, so that I know when to cook.
23. As the parent, I want the number of **eaters** to default to 3 on child days and 1 on child-free days, and to be changeable per day, so that quantities are right.
24. As the parent, I want to set any day to Leftovers day or No dinner, so that I can adapt the plan to real life.

### Recipe proposals

25. As the parent, I want child-day batches to be chosen only from main courses that are **child-friendly** and keep, so that the children eat the food and it lasts the whole block.
26. As the parent, I want child-free batches to be chosen only from **light** main courses, so that I eat low-calorie food when alone.
27. As the parent, I want a child-day batch to avoid the preschool lunch category of every day in its block, so that the children get variety.
28. As the parent, I want exactly one fish per menu for the children, with preschool fish on the menu's child days counted towards it, so that the children get fish without me cooking it more than needed.
29. As the parent, I want a fish batch, when one is needed, to go into a **weekday block**, so that the weekend stays free for nicer food.
30. As the parent, I want separate **category targets** for child-free days, so that my own food varies too.
31. As the parent, I want a recipe to appear at most once per menu, so that I don't eat the children's stew again on my own days.
32. As the parent, I want child favourites to have a higher chance of being proposed on child days, controlled by a **suggestion weight**, so that the children are happier.
33. As the parent, I want weekend-food recipes to get a higher chance in a **weekend block**, so that weekends with the children feel special.
34. As the parent, I want taco recipes to get a higher chance in a weekend block that starts on a Friday, so that taco Friday happens more often.
35. As the parent, I want each suggestion weight to be configurable, defaulting to 3, and weights to add up when a recipe has several of the tagged labels, so that I can tune how often things show up.
36. As the parent, when taco is chosen for a weekend block that starts on Friday, I want the taco batch to cover only Friday and the rest of the block to become Leftovers day, so that we don't eat taco for three days.
37. As the parent, I want the proposal never to fail when the library is sparse, so that I always get a menu.
38. As the parent, when nothing fits, I want constraints relaxed in a fixed order (category targets first, then cooldown) while child-friendly and light are never relaxed, so that the result stays acceptable.

### Acceptance and cooldown

39. As the parent, I want a menu to start as a **proposal** that I can regenerate and edit freely, so that I can experiment.
40. As the parent, I want to accept a menu with a button, so that it counts as decided.
41. As the parent, I want an unaccepted menu to be accepted automatically the day after the shopping day, so that history works even if I forget.
42. As the parent, I want recipes in the previously **accepted menu**, as it looked when its period ended, to be under cooldown in the next proposal, so that the same recipes don't repeat week after week.
43. As the parent, I want a recipe that was swapped out before it was cooked to get no cooldown, so that recipes we never ate can come back.
44. As the parent, I want cooldown to apply only to the system's proposals, never to recipes I pick myself, so that I keep the final say.
45. As the parent, I want a proposal that had to break cooldown to be marked "repeated from last week", so that I know I should tag more recipes.

### Swapping recipes

46. As the parent, I want to swap the recipe on a single day, either picked at random or chosen by me, so that I can fix a proposal I don't like.
47. As the parent, I want only the swapped day to leave its batch, so that the rest of the plan stays intact.
48. As the parent, I want the cooking moved to the next day of the batch when I swap the cooking day, so that the batch can still be cooked.
49. As the parent, I want recipes under cooldown to be visible but selectable when I choose a recipe myself, so that I make an informed choice.

### Shopping list

50. As the parent, I want the shopping list computed per batch and scaled by eaters divided by the recipe's **serving count**, so that I buy the right amounts.
51. As the parent, I want ingredients merged per **item**, so that "1 yellow onion" and "150 g chopped onion" appear together.
52. As the parent, I want metric units converted (g/kg, dl/l, tbsp/tsp/pinch), so that quantities add up.
53. As the parent, I want piece counts and weights for the same item kept as separate sub-lines, so that nothing is converted incorrectly.
54. As the parent, I want Leftovers day and No dinner to add nothing to the list, so that I don't overbuy.
55. As the parent, I want the list to always follow the current menu, so that swaps show up immediately.
56. As the parent, I want to tick the lines I already have at home, and have a tick remembered when a swap removes the line and later brings it back, so that I only export what I need to buy. (Revised: the list is prepared at home and exported to Apple Reminders or a grocery chain's app, never used in the shop.)
57. As the parent, I want tick state stored on the server, so that all devices see the same list.
57b. As the parent, I want the lines still to buy exported as plain text, one line per item, so that I can paste or send them to Apple Reminders or a grocery chain's app.
57c. As the parent, I want an export for the next shopping trip that needs no menu id (today's on a shopping day, otherwise the next shopping day's), so that a phone shortcut can fetch it in one step.

### Dashboard

58. As the parent, I want an endpoint that returns today's and tomorrow's dinner, the day type, whether it is a cooking day and whether the menu is accepted, so that Home Assistant can show it.
59. As the parent, I want a short summary of at most 255 characters with details in separate fields, so that it fits a Home Assistant sensor state.
60. As the parent, I want "today" computed by the server in the household's time zone, so that the dashboard is correct around midnight and between menus.

## Implementation Decisions

### Modules

- **Household schedule module.** It is a deep module with a small interface. Given a date range, it returns for each date:
  - the day type
  - the preschool lunch category, or none
  - whether the day is preschool-free

  It also returns the menu periods (shopping day to the day before the next one), each with its child-day blocks classified as weekend or weekday blocks. Internally it handles multiple custody patterns with effective-from dates, shopping rules, day overrides, moved shopping days and preschool-free days. It is pure apart from the settings it is given.
- **Menu planner module.** This is the primary seam. It is pure and in-memory. Input:
  - the period and blocks from the schedule module
  - the recipe library, meaning main courses with categories and tags
  - the household settings: category targets for child-free days, suggestion weights and default eaters
  - the previously accepted menu
  - an injected random source

  Output: a proposed weekly menu with menu days, day decisions, batches, cooking days, eaters and markers such as "repeated from last week".

  Swapping a recipe is also an operation here. It takes a menu and a day plus an optional chosen recipe, and returns the new menu.

  Constraint relaxation order: category targets, then cooldown. Child-friendly and light are never relaxed. Preschool-lunch avoidance applies only to single-category weekdays.
- **Shopping list module.** Pure. Input: a menu and the recipes with ingredients pointing at items. Output: merged lines per item, scaled per batch. Persisted tick state is merged in by the application layer. A tick is remembered per item and unit, but only lines the current menu needs are shown.
- **Menu lifecycle (application layer).** It stores proposals and accepted menus, handles the accept action, runs a daily job that auto-accepts a menu the day after its shopping day, and records the end-of-period menu that cooldown uses. The clock is injected.
- **HTTP API.** REST over JSON under `/api`. It is the secondary seam.

### Rules encoded (from the domain model)

- One batch per child-day block. The batch spans the whole block if the recipe keeps, and otherwise only one day.
- Child-free blocks get as few batches as possible.
- A batch never crosses day types or the menu boundary.
- Fish target for children: exactly one per menu, where single-category preschool fish on the menu's child days counts. If no fish is needed, no fish batch is planned. If one is needed, it goes into a weekday block when there is one.
- **Children's choice** is Fas 1B and is not built here, but the planner must leave room for it. The rules are: only in menus with two or more child-day blocks, placed in the weekend block, never in the fish block.
- Taco rule: a weekend block starting on Friday that gets a recipe tagged *taco* has a one-day batch on Friday, and the remaining block days become Leftovers day. Taco then does not need to keep.
- Suggestion weights for Child favourite (child days), Weekend food (weekend block) and *taco* (weekend block starting on Friday) default to 3 and add up when a recipe has several. No weights apply on child-free days.
- One recipe per menu at most.
- Cooldown is based on the previous accepted menu as it was when its period ended. It applies only to system proposals.

### Schema (conceptual)

- Recipe: name, category (for main courses), serving count (default 4 with an import flag), total time, instructions and tags. The tags are main course, child-friendly, child favourite, light, keeps, weekend food, emergency meal and free tags such as *taco*.
- Item registry, and ingredients that reference an item with quantity, unit and an optional note.
- Household settings:
  - custody patterns, each with block sequence, start date, effective-from date and shopping rule (preferred weekday and fallback)
  - day overrides, moved shopping days, preschool lunch per weekday and preschool-free days
  - category targets for child-free days, suggestion weights, default eaters per day type, time zone
- Weekly menu: period, status (proposal or accepted) with the acceptance timestamp and how it was accepted (manual or automatic), menu days (date, day decision, eaters, batch reference), batches (recipe, cooking day, days covered) and per-day markers.
- Shopping list tick state per menu and item line.

### API contract (shape, not final names)

- Schedule: read day types, periods and blocks for a range. Create, update and delete patterns, overrides, moved shopping days, preschool lunch and preschool-free days.
- Menus: generate a proposal for the next period, regenerate, read, set the day decision or eaters for a day, swap a recipe (random or chosen), accept.
- Shopping list: read it for a menu, tick and untick lines, and export the unticked lines as plain text, for a given menu or for the next shopping trip.
- Dashboard: a single read endpoint returning `summary` (at most 255 characters), `today` and `tomorrow` (each with day decision, recipe name if any, day type and whether it is a cooking day) and `menuStatus`.

## Testing Decisions

- **Good tests check behaviour through the public interface of a seam, never internals.** A test states inputs in domain terms (a pattern, a library, a previous menu) and asserts on the resulting menu or list. No test reaches into private helpers or asserts on intermediate data structures.
- **Seam 1, the menu planner and the schedule in memory, is primary.** It covers every rule above:
  - periods of 6 and 8 days under 2-2-3, a pattern change to 7-7, overrides and moved shopping days
  - block batching, keeps or does not keep, and eaters
  - preschool-lunch avoidance, including ignored multi-category days and preschool-free days
  - fish target with and without preschool fish, and fish placed in a weekday block
  - one-recipe-per-menu, cooldown with relaxation and the "repeated" marker
  - the taco rule
  - category targets for child-free days, and a sparse library that never fails

  Randomness is injected, so most tests are deterministic. The weight tests run many seeded generations and check relative frequencies with a tolerance. The schedule module and the shopping list module are exercised through this seam and through seam 2, not tested as separate units, unless a bug needs a regression test at a lower level.
- **Seam 2, the HTTP API against a real Postgres in Testcontainers, is secondary.** It has few but broad tests:
  - generate, persist, read
  - accept by button
  - automatic acceptance the day after the shopping day, with the clock injected
  - cooldown based on the end-of-period menu, including a recipe swapped out before it was cooked
  - the shopping list recomputing after a swap, with ticks remembered
  - the dashboard endpoint around midnight, on the shopping day and between menus
- **Prior art:** none, because the repo has no code yet. This spec sets the pattern, with JUnit 5, Testcontainers for Postgres and Spring Boot's HTTP test support.

## Out of Scope

- Children's choice (T1-11), emergency meals UI and flow (T1-12) and the staples list (T1-13), which belong to Fas 1B. The planner must not block them.
- All UI (T1-6, T1-7, T1-9) and copy-as-text (T1-10).
- Markdown import (T1-8). Tests use fixture libraries.
- Home Assistant configuration itself (T2-10). Only the endpoint is in scope.
- Deployment, Caddy, authentication and backup (Fas 2).
- Pantry, allergies, soft down-weighting beyond cooldown, and suggested leftovers days (Fas 3).
- Themes per weekday, freezer inventory, nutrition scoring, and children as individual people. All of these were explicitly rejected.
- LLM, RAG and agents (Fas 4–6).

## Further Notes

- **Open question:** should preschool-lunch avoidance be relaxable when nothing fits, and if so, where in the order? The default in this spec is that it is not relaxed, but it only applies to single-category weekdays. Revisit after the first real menus.
- **Open question:** the actual category targets for child-free days, such as at least one vegetarian, are configurable. Pick initial values when the library is imported.
- **Library prerequisite:** the planner needs at least 2 fish main courses that are child-friendly and keep, and enough child-friendly meat or chicken recipes that keep. Otherwise cooldown will relax nearly every week.
- **Recommended build order inside this spec:**
  1. the schedule module (T1-2b, T1-2c)
  2. the menu skeleton with batches (T1-3)
  3. proposals (T1-3c)
  4. lifecycle and cooldown (T1-3d)
  5. swap (T1-4)
  6. shopping list (T1-5)
  7. dashboard (T1-9b)

  Re-estimate pace after step 3.
