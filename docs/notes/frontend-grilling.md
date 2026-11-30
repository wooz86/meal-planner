# Frontend grilling: decisions so far

Working notes from the /grill-with-docs session on the React frontend (2026-11-30 to 2026-12-23).
Glossary changes are in CONTEXT.md. The UI prototype is on the throwaway branch `prototype/frontend-ui`
(`frontend/src/prototype/`, run with `pnpm dev`, then `?screen=setup` for the setup screen).

## Scope and stack

- This round: T0-6 skeleton, T1-9 weekly menu + shopping list, T1-10 copy list as text, plus a minimal
  setup screen (custody pattern, shopping rule, preschool lunch, theme colour). Recipe UI (T1-6/T1-7) later.
- `frontend/`, pnpm, TypeScript, Vite, React, TanStack Query, React Router, Tailwind v4 + shadcn/ui.
- Tests: Vitest + RTL + MSW per behaviour, plus one Playwright happy path at phone width against the real
  backend (empty database → setup → first menu → accept → tick → export).
- UI text in Swedish, one strings file with English keys (docs/agents/domain.md).
- Deployment (Q23): Maven runs `pnpm build` into the Spring Boot jar's `static/`; one container, one port.
  A Maven profile skips the frontend for backend-only test runs. Plan T0-2/T0-6 to update.

## Menu screen

- Layout D: day list + side panel on desktop (≥1024px), bottom sheet on phone. White sheet, system font,
  round cooking dots joined by a line in the margin, yolk tint on child days, coloured top band.
  Rejected: iOS look, tomato red, Familjen Grotesk.
- Theme colour: free colour picker stored in household settings; band text white or ink by contrast,
  darker shade derived for marks on white and yolk.
- Dark mode follows the system (Q18).
- Start screen: the menu covering today; from the day before the next shopping day, the next period.
- Status box in the band shows Förslag / Godkänd / Handlad and holds the "Handlat" button, on every tab,
  when the menu is Accepted (Q25).
- Day panel schedule controls per state (Q24):
  - Proposal: all shown; a change makes a new proposal; confirm only if swaps exist
    ("Förslaget görs om och dina byten försvinner. Godkänn först om du vill behålla dem.").
  - Accepted: all shown; a change touches that day only; toast "Ny rätt för torsdag".
  - Shopped: only "Barnen äter middag hemma" on child days (untick only); the rest hidden.

## Menu states (Q7, revised)

Proposal / Accepted / Shopped, defined in CONTEXT.md.
- Proposal: a schedule change regenerates the whole proposal.
- Accepted: no regenerate-all; a schedule change touches only the changed days (they leave their batch and
  get a new suggestion); a moved shopping day resizes the period.
- Shopped: via "Handlat" or automatically the day after the shopping day. Only child day → child-free day
  is allowed; the day keeps its dinner with fewer eaters. Everything else 409.
- Backend: new SHOPPED status; auto-accept becomes auto-shopped; spec and plan to update.

## Spare portions in a shopped menu (Q26–Q28)

- The batch is still cooked in full (research: many dishes freeze badly; "cook only what's needed" and a
  freezing tag were rejected).
- The app suggests a day for the spare portions (nearest day within how long the dish keeps: next day if
  Keeps, else same day), e.g. "4 portioner fiskgratäng över – ät dem fredag?". The user confirms or picks
  another day, which becomes a Leftovers day.
- The bumped dinner becomes a Carried-over recipe: early in the next weekly menu, its shopping lines
  pre-ticked. If the bumped day is one day of a longer batch, the swap rule applies instead.

## Shopping list

- Prepared at home, exported to Apple Reminders / Hemköp / ICA app. A ticked line means "already at home"
  and is left out of the export. Alphabetical, no shop sections (Q17).
- Built: `GET /api/menus/{id}/shopping-list/export`, `GET /api/shopping-list/export/next` (plain text).
- Copy over plain HTTP falls back to execCommand plus a "Visa som text" link; Share only when supported (Q19).

## Setup screen

- Prototype variant A: form left, live 4-week calendar right (stacked on phone); tapping a calendar day sets
  the first child day (Q20). Calendar from a backend pattern preview endpoint (to build).
- First launch with no custody pattern → straight to setup with "Börja med att fylla i barnschemat";
  after save, to the menu (Q21).
- "Gäller från" defaults to the day after the accepted menu ends; locked days greyed out
  ("Menyn är redan godkänd"), Spara disabled if the start falls inside; a 409 still shows a fallback message
  with a "start the day after" button. The preview endpoint must report locked days (Q22).

## Defaults proposed in the wrap-up (not yet confirmed)

1. Shopped menu's shopping list is read-only; export still works.
2. Skeleton rows while loading; "Kan inte nå servern" + "Försök igen" when offline; no offline mode.
3. No login (home network only).
4. Before the frontend: update spec and plan, then backend changes test-first, then the frontend.

## Backend work agreed but not built

- SHOPPED status and per-state schedule-change rules.
- GET custody patterns; pattern preview endpoint with locked days.
- Theme colour in household settings.
- Spare portions suggestion and carried-over recipes.

## Open

- Q29: how firmly a carried-over recipe is held in the next proposal. Recommended: pinned to the first
  fitting day, survives regenerate, can be swapped by hand (then its lines stop being pre-ticked). If the
  next proposal already exists, update it in place; if the next menu is already Accepted, only a note.
- Then re-confirm the wrap-up summary before building.
