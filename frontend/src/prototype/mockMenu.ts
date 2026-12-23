// PROTOTYPE — throwaway mock data for the menu screen layout prototype. Not used by the real app.
// Period 13–20 Dec 2026 under 2-2-3 (same as the backend's LONG_MENU fixture).

export type DayType = 'CHILD_DAY' | 'CHILD_FREE'
export type Decision = 'RECIPE' | 'LEFTOVERS_DAY' | 'NO_DINNER'

export interface Recipe {
  id: number
  name: string
  category: 'meat' | 'chicken' | 'fish' | 'vegetarian'
  tags: string[]
}

export interface Day {
  date: string
  weekday: string
  dayType: DayType
  preschoolLunch: string | null
  preschoolFree: boolean
  overridden: boolean
  decision: Decision
  recipe: Recipe | null
  batch: number | null
  cookingDay: boolean
  eaters: number
  markers: string[]
}

export interface Menu {
  id: number
  start: string
  end: string
  shoppingDay: string
  status: 'PROPOSAL' | 'ACCEPTED'
  days: Day[]
}

export const recipes: Recipe[] = [
  { id: 1, name: 'Linsgryta med kokosmjölk', category: 'vegetarian', tags: ['light', 'keeps'] },
  { id: 2, name: 'Fiskgratäng', category: 'fish', tags: ['child-friendly', 'keeps'] },
  { id: 3, name: 'Kycklingwok med sesam', category: 'chicken', tags: ['light', 'keeps'] },
  { id: 4, name: 'Tacos', category: 'meat', tags: ['child-friendly', 'taco', 'weekend-food'] },
  { id: 5, name: 'Köttfärssås med pasta', category: 'meat', tags: ['child-friendly', 'keeps', 'child-favourite'] },
  { id: 6, name: 'Kycklingpaj med broccoli', category: 'chicken', tags: ['child-friendly', 'keeps'] },
  { id: 7, name: 'Krämig laxlasagne med spenat', category: 'fish', tags: ['child-friendly', 'keeps'] },
  { id: 8, name: 'Gulaschsoppa', category: 'meat', tags: ['child-friendly', 'keeps', 'weekend-food'] },
  { id: 9, name: 'Halloumistroganoff', category: 'vegetarian', tags: ['light', 'keeps'] },
]

const r = (id: number) => recipes.find((x) => x.id === id)!

export const alternativesFor = (day: Day) =>
  recipes
    .filter((x) => x.id !== day.recipe?.id)
    .filter((x) => (day.dayType === 'CHILD_DAY' ? x.tags.includes('child-friendly') : x.tags.includes('light')))
    .map((x) => ({ recipe: x, onCooldown: x.id === 5 || x.id === 9 }))

export const initialMenu: Menu = {
  id: 42,
  start: '2026-12-13',
  end: '2026-12-20',
  shoppingDay: '2026-12-13',
  status: 'PROPOSAL',
  days: [
    { date: '2026-12-13', weekday: 'Sön', dayType: 'CHILD_FREE', preschoolLunch: null, preschoolFree: false, overridden: false, decision: 'RECIPE', recipe: r(1), batch: 1, cookingDay: true, eaters: 1, markers: [] },
    { date: '2026-12-14', weekday: 'Mån', dayType: 'CHILD_DAY', preschoolLunch: 'vegetarian', preschoolFree: false, overridden: false, decision: 'RECIPE', recipe: r(2), batch: 2, cookingDay: true, eaters: 3, markers: [] },
    { date: '2026-12-15', weekday: 'Tis', dayType: 'CHILD_DAY', preschoolLunch: null, preschoolFree: false, overridden: false, decision: 'RECIPE', recipe: r(2), batch: 2, cookingDay: false, eaters: 3, markers: [] },
    { date: '2026-12-16', weekday: 'Ons', dayType: 'CHILD_FREE', preschoolLunch: null, preschoolFree: false, overridden: false, decision: 'RECIPE', recipe: r(3), batch: 3, cookingDay: true, eaters: 1, markers: ['REPEATED_FROM_LAST_WEEK'] },
    { date: '2026-12-17', weekday: 'Tor', dayType: 'CHILD_FREE', preschoolLunch: null, preschoolFree: false, overridden: false, decision: 'RECIPE', recipe: r(3), batch: 3, cookingDay: false, eaters: 1, markers: [] },
    { date: '2026-12-18', weekday: 'Fre', dayType: 'CHILD_DAY', preschoolLunch: null, preschoolFree: false, overridden: false, decision: 'RECIPE', recipe: r(4), batch: 4, cookingDay: true, eaters: 3, markers: [] },
    { date: '2026-12-19', weekday: 'Lör', dayType: 'CHILD_DAY', preschoolLunch: null, preschoolFree: false, overridden: false, decision: 'LEFTOVERS_DAY', recipe: null, batch: null, cookingDay: false, eaters: 3, markers: [] },
    { date: '2026-12-20', weekday: 'Sön', dayType: 'CHILD_DAY', preschoolLunch: null, preschoolFree: false, overridden: false, decision: 'LEFTOVERS_DAY', recipe: null, batch: null, cookingDay: false, eaters: 3, markers: [] },
  ],
}

export const sv = {
  dayType: { CHILD_DAY: 'Barndag', CHILD_FREE: 'Barnfri' },
  category: { meat: 'Kött', chicken: 'Kyckling', fish: 'Fisk', vegetarian: 'Vegetariskt' },
  status: { PROPOSAL: 'Förslag', ACCEPTED: 'Antagen' },
  decision: { RECIPE: 'Recept', LEFTOVERS_DAY: 'Rester', NO_DINNER: 'Ingen middag' },
}

export const dayNum = (date: string) => Number(date.slice(8))
