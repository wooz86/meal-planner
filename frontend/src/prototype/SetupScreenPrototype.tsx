// PROTOTYPE — throwaway. The setup screen (custody pattern, shopping rule, preschool lunch, colour) with a live
// preview of the coming weeks. Three layouts, switchable via ?variant=A|B|C. Q20: how do you enter the pattern and
// check it's right? Day types are computed here in the browser only for the prototype; the real app asks the backend.
import { useEffect, useMemo, useState } from 'react'

type Cat = 'vegetarian' | 'fish' | 'meat' | 'chicken' | ''
const CAT_LABEL: Record<Exclude<Cat, ''>, string> = { vegetarian: 'Vegetariskt', fish: 'Fisk', meat: 'Kött', chicken: 'Kyckling' }
const WEEKDAYS = ['Måndag', 'Tisdag', 'Onsdag', 'Torsdag', 'Fredag', 'Lördag', 'Söndag']
const SHORT = ['mån', 'tis', 'ons', 'tor', 'fre', 'lör', 'sön']
const MONTHS = ['jan', 'feb', 'mar', 'apr', 'maj', 'jun', 'jul', 'aug', 'sep', 'okt', 'nov', 'dec']

interface Form {
  pattern: string
  firstChildDay: string
  effectiveFrom: string
  preferred: number // 0 = Monday
  fallback: number
  lunch: Cat[] // Mon..Fri
  colour: string
}

const initial: Form = {
  pattern: '2-2-3',
  firstChildDay: '2026-11-30',
  effectiveFrom: '2026-12-13',
  preferred: 6,
  fallback: 0,
  lunch: ['vegetarian', '', 'fish', 'vegetarian', ''],
  colour: '#1f4fa3',
}

// ---------- prototype-only schedule maths ----------

const parseDate = (s: string) => new Date(`${s}T12:00:00`)
const iso = (d: Date) => d.toISOString().slice(0, 10)
const addDays = (d: Date, n: number) => new Date(d.getTime() + n * 86400000)
const weekdayIndex = (d: Date) => (d.getDay() + 6) % 7

function parseBlocks(p: string): number[] | null {
  const parts = p.split(/[-–\s,]+/).filter(Boolean).map(Number)
  return parts.length > 0 && parts.every((n) => Number.isInteger(n) && n > 0) ? parts : null
}

function childDay(blocks: number[], start: string, date: Date) {
  const cycle: boolean[] = []
  const passes = blocks.length % 2 === 0 ? 1 : 2
  let child = true
  for (let p = 0; p < passes; p++)
    for (const b of blocks) {
      for (let i = 0; i < b; i++) cycle.push(child)
      child = !child
    }
  const offset = Math.round((date.getTime() - parseDate(start).getTime()) / 86400000)
  return cycle[((offset % cycle.length) + cycle.length) % cycle.length]
}

interface PreviewDay {
  date: Date
  child: boolean
  shopping: boolean
  lunch: Cat
}

function preview(f: Form, weeks = 4): PreviewDay[] | null {
  const blocks = parseBlocks(f.pattern)
  if (!blocks || !f.firstChildDay) return null
  const from = parseDate(f.effectiveFrom || f.firstChildDay)
  const monday = addDays(from, -weekdayIndex(from))
  const days: PreviewDay[] = []
  for (let i = 0; i < weeks * 7; i++) {
    const date = addDays(monday, i)
    days.push({ date, child: childDay(blocks, f.firstChildDay, date), shopping: false, lunch: weekdayIndex(date) < 5 ? f.lunch[weekdayIndex(date)] : '' })
  }
  // one shopping day per week: the preferred weekday unless it is a child day, else the fallback
  for (let w = 0; w < weeks; w++) {
    const pref = days.find((d, i) => Math.floor(i / 7) === w && weekdayIndex(d.date) === f.preferred)!
    if (!pref.child) pref.shopping = true
    else {
      const prefIdx = days.indexOf(pref)
      const fb = days.slice(prefIdx).find((d) => weekdayIndex(d.date) === f.fallback)
      if (fb) fb.shopping = true
    }
  }
  return days
}

// ---------- colour handling (the real app derives these the same way) ----------

function luminance(hex: string) {
  const c = [1, 3, 5].map((i) => parseInt(hex.slice(i, i + 2), 16) / 255).map((v) => (v <= 0.03928 ? v / 12.92 : ((v + 0.055) / 1.055) ** 2.4))
  return 0.2126 * c[0] + 0.7152 * c[1] + 0.0722 * c[2]
}
const contrast = (a: string, b: string) => {
  const [x, y] = [luminance(a), luminance(b)].sort((m, n) => n - m)
  return (x + 0.05) / (y + 0.05)
}
function darken(hex: string, f: number) {
  return '#' + [1, 3, 5].map((i) => Math.round(parseInt(hex.slice(i, i + 2), 16) * f).toString(16).padStart(2, '0')).join('')
}
function themeFrom(colour: string) {
  const bandText = contrast(colour, '#ffffff') >= 4.5 ? '#ffffff' : '#17150f'
  let deep = colour
  for (let f = 1; contrast(deep, '#fff1c2') < 4.5 && f > 0.1; f -= 0.05) deep = darken(colour, f)
  return { main: colour, deep, bandText }
}

// ---------- shared bits ----------

const field = 'h-11 w-full rounded-[6px] border border-rule bg-white px-3 text-[16px] focus:border-ink focus:outline-none'
const label = 'mb-1.5 block text-[14px] font-semibold text-muted'

function Calendar({ days, onPick, firstChildDay }: { days: PreviewDay[] | null; onPick?: (d: string) => void; firstChildDay: string }) {
  if (!days) return <p className="rounded-[6px] border border-dashed border-rule p-6 text-[15px] text-muted">Skriv ett mönster som 2-2-3 eller 7-7 så visas veckorna här.</p>
  return (
    <div>
      <div className="grid grid-cols-7 gap-1 pb-1 text-center text-[13px] text-muted">
        {SHORT.map((s) => (
          <div key={s}>{s}</div>
        ))}
      </div>
      <div className="grid grid-cols-7 gap-1">
        {days.map((d) => {
          const isFirst = iso(d.date) === firstChildDay
          return (
            <button
              key={iso(d.date)}
              type="button"
              onClick={() => onPick?.(iso(d.date))}
              disabled={!onPick}
              className={`relative flex aspect-square flex-col items-center justify-center rounded-[6px] text-[15px] ${d.child ? 'bg-yolk' : 'bg-black/[0.03]'} ${isFirst ? 'ring-2 ring-ink' : ''} ${onPick ? 'hover:ring-2 hover:ring-ink/40' : ''}`}
            >
              <span className="font-semibold tabular-nums">{d.date.getDate()}</span>
              {d.date.getDate() === 1 && <span className="text-[10px] text-muted">{MONTHS[d.date.getMonth()]}</span>}
              {d.shopping && <span className="absolute bottom-1 h-2 w-2 rounded-full bg-tomato" title="Handla" />}
            </button>
          )
        })}
      </div>
      <div className="mt-3 flex flex-wrap gap-x-5 gap-y-1 text-[14px] text-muted">
        <span className="flex items-center gap-2"><span className="h-3.5 w-3.5 rounded-[3px] bg-yolk" /> Barnen hemma</span>
        <span className="flex items-center gap-2"><span className="h-2 w-2 rounded-full bg-tomato" /> Handla</span>
      </div>
    </div>
  )
}

function Summary({ days }: { days: PreviewDay[] | null }) {
  if (!days) return null
  const next = days.find((d) => d.shopping)
  const child = days.slice(0, 14).filter((d) => d.child).length
  return (
    <p className="text-[15px]">
      Barnen är hemma <strong>{child} av 14</strong> dagar de två första veckorna.
      {next && (
        <>
          {' '}Första inköpsdag: <strong>{WEEKDAYS[weekdayIndex(next.date)].toLowerCase()} {next.date.getDate()} {MONTHS[next.date.getMonth()]}</strong>.
        </>
      )}
    </p>
  )
}

function PatternFields({ f, set }: { f: Form; set: (p: Partial<Form>) => void }) {
  const ok = parseBlocks(f.pattern)
  return (
    <div className="grid grid-cols-2 gap-3">
      <div className="col-span-2">
        <label className={label} htmlFor="pattern">Mönster</label>
        <input id="pattern" className={field} value={f.pattern} onChange={(e) => set({ pattern: e.target.value })} inputMode="numeric" />
        {!ok && <p className="mt-1 text-[14px] text-tomato-deep">Skriv antal dagar per block, till exempel 2-2-3.</p>}
      </div>
      <div>
        <label className={label} htmlFor="first">Första barndagen</label>
        <input id="first" type="date" className={field} value={f.firstChildDay} onChange={(e) => set({ firstChildDay: e.target.value })} />
      </div>
      <div>
        <label className={label} htmlFor="from">Gäller från</label>
        <input id="from" type="date" className={field} value={f.effectiveFrom} onChange={(e) => set({ effectiveFrom: e.target.value })} />
      </div>
    </div>
  )
}

function ShoppingFields({ f, set }: { f: Form; set: (p: Partial<Form>) => void }) {
  return (
    <div className="grid grid-cols-2 gap-3">
      <div>
        <label className={label} htmlFor="pref">Handlar helst</label>
        <select id="pref" className={field} value={f.preferred} onChange={(e) => set({ preferred: Number(e.target.value) })}>
          {WEEKDAYS.map((w, i) => <option key={w} value={i}>{w}</option>)}
        </select>
      </div>
      <div>
        <label className={label} htmlFor="fb">Annars, om barnen är hemma</label>
        <select id="fb" className={field} value={f.fallback} onChange={(e) => set({ fallback: Number(e.target.value) })}>
          {WEEKDAYS.map((w, i) => <option key={w} value={i}>{w}</option>)}
        </select>
      </div>
    </div>
  )
}

function LunchFields({ f, set }: { f: Form; set: (p: Partial<Form>) => void }) {
  return (
    <div className="divide-y divide-rule border-y border-rule">
      {WEEKDAYS.slice(0, 5).map((w, i) => (
        <div key={w} className="flex min-h-12 items-center justify-between gap-3">
          <span className="text-[16px]">{w}</span>
          <select
            aria-label={`Förskolelunch ${w}`}
            className="h-10 rounded-[6px] border border-rule bg-white px-2 text-[15px]"
            value={f.lunch[i]}
            onChange={(e) => set({ lunch: f.lunch.map((c, j) => (j === i ? (e.target.value as Cat) : c)) })}
          >
            <option value="">Varierar</option>
            {Object.entries(CAT_LABEL).map(([v, l]) => <option key={v} value={v}>{l}</option>)}
          </select>
        </div>
      ))}
    </div>
  )
}

function ColourField({ f, set }: { f: Form; set: (p: Partial<Form>) => void }) {
  const t = themeFrom(f.colour)
  return (
    <div className="flex items-center gap-4">
      <input type="color" aria-label="Färg" value={f.colour} onChange={(e) => set({ colour: e.target.value })} className="h-12 w-16 cursor-pointer rounded-[6px] border border-rule bg-white p-1" />
      <div className="text-[14px] text-muted">
        Text i fältet blir {t.bandText === '#ffffff' ? 'vit' : 'svart'}. Markeringar på gul botten:{' '}
        <span className="font-semibold" style={{ color: t.deep }}>så här</span>.
      </div>
    </div>
  )
}

function Band({ children }: { children?: React.ReactNode }) {
  return (
    <header className="bg-tomato" style={{ color: 'var(--band-text)' }}>
      <div className="mx-auto max-w-5xl px-4 pt-4 pb-5 lg:px-8">
        <a href="?" className="text-[15px] opacity-85 hover:opacity-100">← Menyn</a>
        <h1 className="mt-2 text-[40px] leading-[1.05] font-[800] tracking-[-0.02em]">Inställningar</h1>
        {children}
      </div>
    </header>
  )
}

function SaveBar({ onSave, saved }: { onSave: () => void; saved: boolean }) {
  return (
    <div className="flex items-center gap-4">
      <button onClick={onSave} className="h-12 rounded-[6px] bg-ink px-6 text-[16px] font-semibold text-white">Spara</button>
      {saved && <span className="text-[15px] text-muted">Sparat. Förslag som berörs görs om.</span>}
    </div>
  )
}

// ---------- A: form left, live calendar right ----------

function VariantA({ f, set, days, save, saved }: VariantProps) {
  return (
    <>
      <Band />
      <main className="mx-auto grid max-w-5xl gap-10 px-4 py-8 lg:grid-cols-[minmax(0,1fr)_minmax(0,420px)] lg:px-8">
        <div className="space-y-8">
          <section>
            <h2 className="mb-3 text-[22px] font-[800] tracking-[-0.01em]">Barnschema</h2>
            <PatternFields f={f} set={set} />
          </section>
          <section>
            <h2 className="mb-3 text-[22px] font-[800] tracking-[-0.01em]">Inköpsdag</h2>
            <ShoppingFields f={f} set={set} />
          </section>
          <section>
            <h2 className="mb-1 text-[22px] font-[800] tracking-[-0.01em]">Förskolans lunch</h2>
            <p className="mb-3 text-[15px] text-muted">Middagen undviker samma sorts mat som barnen ätit till lunch.</p>
            <LunchFields f={f} set={set} />
          </section>
          <section>
            <h2 className="mb-3 text-[22px] font-[800] tracking-[-0.01em]">Färg</h2>
            <ColourField f={f} set={set} />
          </section>
          <SaveBar onSave={save} saved={saved} />
        </div>
        <aside className="space-y-4 lg:sticky lg:top-6 lg:self-start">
          <h2 className="text-[22px] font-[800] tracking-[-0.01em]">Så blir de kommande veckorna</h2>
          <Calendar days={days} firstChildDay={f.firstChildDay} onPick={(d) => set({ firstChildDay: d })} />
          <p className="text-[14px] text-muted">Tryck på en dag när barnen kommer till dig för att flytta schemat.</p>
          <Summary days={days} />
        </aside>
      </main>
    </>
  )
}

// ---------- B: calendar first, tap the first child day ----------

function VariantB({ f, set, days, save, saved }: VariantProps) {
  return (
    <>
      <Band />
      <main className="mx-auto max-w-2xl space-y-8 px-4 py-8 lg:px-8">
        <section className="space-y-4">
          <div>
            <h2 className="text-[22px] font-[800] tracking-[-0.01em]">Barnschema</h2>
            <p className="text-[15px] text-muted">Skriv mönstret och tryck sedan på en dag då barnen kommer till dig.</p>
          </div>
          <div className="max-w-40">
            <label className={label} htmlFor="pattern-b">Mönster</label>
            <input id="pattern-b" className={field} value={f.pattern} onChange={(e) => set({ pattern: e.target.value })} />
          </div>
          <Calendar days={days} firstChildDay={f.firstChildDay} onPick={(d) => set({ firstChildDay: d })} />
          <Summary days={days} />
          <details className="text-[15px]">
            <summary className="cursor-pointer text-muted">Gäller från {f.effectiveFrom}</summary>
            <input type="date" className={`${field} mt-2 max-w-60`} value={f.effectiveFrom} onChange={(e) => set({ effectiveFrom: e.target.value })} />
          </details>
        </section>
        <section className="space-y-3 border-t border-rule pt-6">
          <h2 className="text-[22px] font-[800] tracking-[-0.01em]">Inköpsdag</h2>
          <ShoppingFields f={f} set={set} />
        </section>
        <section className="space-y-3 border-t border-rule pt-6">
          <h2 className="text-[22px] font-[800] tracking-[-0.01em]">Förskolans lunch</h2>
          <LunchFields f={f} set={set} />
        </section>
        <section className="space-y-3 border-t border-rule pt-6">
          <h2 className="text-[22px] font-[800] tracking-[-0.01em]">Färg</h2>
          <ColourField f={f} set={set} />
        </section>
        <SaveBar onSave={save} saved={saved} />
      </main>
    </>
  )
}

// ---------- C: one question per step ----------

function VariantC({ f, set, days, save, saved }: VariantProps) {
  const [step, setStep] = useState(0)
  const steps = [
    { title: 'Hur ser barnschemat ut?', body: <><PatternFields f={f} set={set} /><div className="mt-6"><Calendar days={days} firstChildDay={f.firstChildDay} onPick={(d) => set({ firstChildDay: d })} /></div></> },
    { title: 'När handlar du?', body: <><ShoppingFields f={f} set={set} /><div className="mt-6"><Calendar days={days} firstChildDay={f.firstChildDay} /></div><div className="mt-3"><Summary days={days} /></div></> },
    { title: 'Vad äter barnen på förskolan?', body: <LunchFields f={f} set={set} /> },
    { title: 'Vilken färg vill du ha?', body: <ColourField f={f} set={set} /> },
  ]
  return (
    <>
      <Band>
        <div className="mt-4 flex gap-1.5">
          {steps.map((_, i) => (
            <span key={i} className={`h-1.5 flex-1 rounded-full ${i <= step ? 'bg-current' : 'bg-current opacity-30'}`} />
          ))}
        </div>
      </Band>
      <main className="mx-auto max-w-xl px-4 py-8">
        <p className="text-[14px] text-muted">Steg {step + 1} av {steps.length}</p>
        <h2 className="mt-1 mb-5 text-[26px] leading-tight font-[800] tracking-[-0.02em]">{steps[step].title}</h2>
        {steps[step].body}
        <div className="mt-8 flex gap-3">
          {step > 0 && <button onClick={() => setStep(step - 1)} className="h-12 rounded-[6px] border border-ink px-5 text-[16px] font-semibold">Tillbaka</button>}
          {step < steps.length - 1 ? (
            <button onClick={() => setStep(step + 1)} className="h-12 rounded-[6px] bg-ink px-6 text-[16px] font-semibold text-white">Nästa</button>
          ) : (
            <SaveBar onSave={save} saved={saved} />
          )}
        </div>
      </main>
    </>
  )
}

// ---------- switcher ----------

interface VariantProps {
  f: Form
  set: (p: Partial<Form>) => void
  days: PreviewDay[] | null
  save: () => void
  saved: boolean
}

const VARIANTS = { A: 'Formulär + kalender', B: 'Tryck i kalendern', C: 'Steg för steg' } as const
type Key = keyof typeof VARIANTS
const KEYS = Object.keys(VARIANTS) as Key[]

export default function SetupScreenPrototype() {
  const [f, setF] = useState<Form>(initial)
  const [saved, setSaved] = useState(false)
  const [showState, setShowState] = useState(false)
  const readVariant = () => new URLSearchParams(location.search).get('variant') as Key
  const [variant, setVariantState] = useState<Key>(KEYS.includes(readVariant()) ? readVariant() : 'A')
  const setVariant = (k: Key) => {
    const q = new URLSearchParams(location.search)
    q.set('variant', k)
    history.replaceState(null, '', `?${q}`)
    setVariantState(k)
  }
  const set = (p: Partial<Form>) => {
    setSaved(false)
    setF((x) => ({ ...x, ...p }))
  }
  const days = useMemo(() => preview(f), [f])
  const theme = themeFrom(f.colour)
  const props: VariantProps = { f, set, days, save: () => setSaved(true), saved }

  useEffect(() => {
    const h = (e: KeyboardEvent) => {
      if ((e.target as HTMLElement).closest('input,textarea,select,[contenteditable]')) return
      const i = KEYS.indexOf(variant)
      if (e.key === 'ArrowLeft') setVariant(KEYS[(i + KEYS.length - 1) % KEYS.length])
      if (e.key === 'ArrowRight') setVariant(KEYS[(i + 1) % KEYS.length])
    }
    window.addEventListener('keydown', h)
    return () => window.removeEventListener('keydown', h)
  })

  return (
    <div
      className="min-h-screen bg-white pb-20 text-ink antialiased"
      style={{ fontFamily: 'system-ui, -apple-system, "Segoe UI", sans-serif', '--color-tomato': theme.main, '--color-tomato-deep': theme.deep, '--band-text': theme.bandText } as React.CSSProperties}
    >
      {variant === 'A' && <VariantA {...props} />}
      {variant === 'B' && <VariantB {...props} />}
      {variant === 'C' && <VariantC {...props} />}
      {import.meta.env.DEV && (
        <div className="fixed bottom-2 left-1/2 z-50 flex -translate-x-1/2 items-center gap-1 rounded-full bg-fuchsia-700 px-2 py-1 text-sm text-white shadow-lg">
          <button onClick={() => setVariant(KEYS[(KEYS.indexOf(variant) + KEYS.length - 1) % KEYS.length])} className="h-9 w-9">←</button>
          <span className="whitespace-nowrap">{variant} ({VARIANTS[variant]})</span>
          <button onClick={() => setVariant(KEYS[(KEYS.indexOf(variant) + 1) % KEYS.length])} className="h-9 w-9">→</button>
          <button onClick={() => setShowState((x) => !x)} className="ml-1 h-8 rounded-full bg-fuchsia-900 px-3 text-xs">state</button>
        </div>
      )}
      {showState && (
        <pre className="fixed inset-x-2 top-2 z-40 max-h-[60vh] overflow-auto rounded-lg bg-black/85 p-3 text-[11px] text-green-300">
          {JSON.stringify({ form: f, theme, preview: days?.map((d) => `${iso(d.date)} ${d.child ? 'barn' : '----'}${d.shopping ? ' HANDLA' : ''}`) }, null, 1)}
        </pre>
      )}
    </div>
  )
}
