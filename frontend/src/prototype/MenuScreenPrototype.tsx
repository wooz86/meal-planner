// PROTOTYPE — throwaway. The weekly menu screen: layout D (day list + side panel on desktop, sheet on the phone).
// Third visual pass for Q13. State is in memory only; nothing talks to the backend.
import { useEffect, useState } from 'react'
import { alternativesFor, dayNum, initialMenu, sv, type Day, type Decision, type Menu } from './mockMenu'


// ---------- in-memory menu state ----------

function useMenu() {
  const [menu, setMenu] = useState<Menu>(initialMenu)
  const [edited, setEdited] = useState(false)
  const update = (date: string, f: (d: Day, all: Day[]) => Day[]) => {
    setEdited(true)
    setMenu((m) => {
      const day = m.days.find((d) => d.date === date)!
      return { ...m, days: f(day, m.days) }
    })
  }
  const swap = (date: string, recipeId?: number) =>
    update(date, (day, all) => {
      const alts = alternativesFor(day)
      const pick = recipeId != null ? alts.find((a) => a.recipe.id === recipeId)! : alts.filter((a) => !a.onCooldown)[0]
      const nextBatch = Math.max(...all.map((d) => d.batch ?? 0)) + 1
      return all.map((d, i) => {
        if (d.date === date)
          return { ...d, recipe: pick.recipe, decision: 'RECIPE', batch: nextBatch, cookingDay: true, markers: pick.onCooldown ? ['REPEATED_FROM_LAST_WEEK'] : [] }
        const prev = all[i - 1]
        if (day.cookingDay && day.batch != null && d.batch === day.batch && prev?.date === date) return { ...d, cookingDay: true }
        return d
      })
    })
  const decide = (date: string, decision: Decision) =>
    update(date, (_, all) =>
      all.map((d) => (d.date === date ? { ...d, decision, recipe: decision === 'RECIPE' ? d.recipe : null, batch: decision === 'RECIPE' ? d.batch : null, cookingDay: decision === 'RECIPE' && d.cookingDay } : d)),
    )
  const eaters = (date: string, n: number) => update(date, (_, all) => all.map((d) => (d.date === date ? { ...d, eaters: Math.max(0, n) } : d)))
  const toggleDayType = (date: string) =>
    update(date, (_, all) =>
      all.map((d) =>
        d.date === date ? { ...d, dayType: d.dayType === 'CHILD_DAY' ? 'CHILD_FREE' : 'CHILD_DAY', overridden: !d.overridden, eaters: d.dayType === 'CHILD_DAY' ? 1 : 3 } : d,
      ),
    )
  const togglePreschoolFree = (date: string) => update(date, (_, all) => all.map((d) => (d.date === date ? { ...d, preschoolFree: !d.preschoolFree } : d)))
  const accept = () => setMenu((m) => ({ ...m, status: 'ACCEPTED' }))
  const regenerate = () => {
    if (edited && !confirm('Du har ändrat menyn för hand. Generera ett nytt förslag ändå?')) return
    setMenu(initialMenu)
    setEdited(false)
  }
  return { menu, swap, decide, eaters, toggleDayType, togglePreschoolFree, accept, regenerate }
}
type MenuState = ReturnType<typeof useMenu>

function useWide() {
  const q = '(min-width: 1024px)'
  const [wide, setWide] = useState(() => matchMedia(q).matches)
  useEffect(() => {
    const m = matchMedia(q)
    const h = () => setWide(m.matches)
    m.addEventListener('change', h)
    return () => m.removeEventListener('change', h)
  }, [])
  return wide
}


/* VOICE  everyday, for a household
   IDEA   the weekly menu sheet on the fridge: one printed week, a cook's mark in the margin for each batch
   PICTURE the week itself, large day numbers, tomato brackets joining a batch's days
   COLOUR white sheet, near-black ink, tomato for cooking and the header band, yolk tint for child days
   TYPE   Familjen Grotesk (a Stockholm grotesk) throughout, heavy for numbers and titles
   LAYOUT desktop: tomato band, week left, the chosen day on the right; phone: band, week, day in a sheet */

const WEEKDAY_LONG: Record<string, string> = { Mån: 'Måndag', Tis: 'Tisdag', Ons: 'Onsdag', Tor: 'Torsdag', Fre: 'Fredag', Lör: 'Lördag', Sön: 'Söndag' }

function dinner(d: Day, all: Day[]): { title: string; note?: string; cooking?: boolean; quiet?: boolean } {
  if (d.decision === 'LEFTOVERS_DAY') return { title: 'Rester', quiet: true }
  if (d.decision === 'NO_DINNER') return { title: 'Ingen middag hemma', quiet: true }
  if (!d.recipe) return { title: 'Inget recept valt', quiet: true }
  if (!d.cookingDay) {
    const cook = all.find((x) => x.batch === d.batch && x.cookingDay)
    return { title: `Rester av ${d.recipe.name.toLowerCase()}`, note: cook ? `lagad ${cook.weekday.toLowerCase()} ${dayNum(cook.date)}` : undefined, quiet: true }
  }
  const portions = all.filter((x) => x.batch === d.batch && x.decision === 'RECIPE').reduce((n, x) => n + x.eaters, 0)
  return { title: d.recipe.name, note: `Laga, ${portions} portioner`, cooking: true }
}

function whoAndPreschool(d: Day) {
  const home = d.dayType === 'CHILD_DAY' ? 'Barnen hemma' : 'Barnfri'
  if (d.dayType !== 'CHILD_DAY' || ['Lör', 'Sön'].includes(d.weekday)) return home
  if (d.preschoolFree) return `${home}, ledig från förskolan`
  if (!d.preschoolLunch) return `${home}, förskolans lunch varierar`
  return `${home}, förskolan har ${sv.category[d.preschoolLunch as keyof typeof sv.category].toLowerCase()}`
}

// ---------- header band ----------

function Band({ s, wide }: { s: MenuState; wide: boolean }) {
  const m = s.menu
  const proposal = m.status === 'PROPOSAL'
  return (
    <header className="bg-tomato text-white">
      <div className="mx-auto max-w-6xl px-4 pt-4 lg:px-8 lg:pt-6">
        <div className="flex items-center justify-between text-[15px]">
          <button className="h-11 pr-3 text-white/85 hover:text-white">← v. 50</button>
          <span className="rounded-[4px] border border-white/70 px-2 py-0.5 text-[13px] font-medium">{proposal ? 'Förslag, inte antagen' : 'Antagen'}</span>
          <span className="flex items-center">
            <button className="h-11 pl-3 text-white/85 hover:text-white">v. 52 →</button>
            <a href="?screen=setup" className="ml-4 flex h-11 items-center text-white/85 hover:text-white">Inställningar</a>
          </span>
        </div>
        <div className="mt-3 flex flex-wrap items-end justify-between gap-x-8 gap-y-4 pb-5">
          <div>
            <h1 className="text-[44px] leading-[1.02] font-[800] tracking-[-0.02em] lg:text-[52px]">Vecka 51</h1>
            <p className="mt-1 text-[17px] text-white/90">
              13–20 december. Handla söndag 13{proposal && <> <button className="underline decoration-white/50 underline-offset-4 hover:decoration-white">flytta</button></>}
            </p>
          </div>
          {wide && proposal && (
            <div className="flex gap-3">
              <button onClick={s.regenerate} className="h-11 rounded-[6px] border border-white/80 px-4 text-[15px] font-semibold hover:bg-white/10">
                Generera nytt
              </button>
              <button onClick={s.accept} className="h-11 rounded-[6px] bg-ink px-5 text-[15px] font-semibold hover:bg-black">
                Anta menyn
              </button>
            </div>
          )}
        </div>
        <nav className="flex gap-6 text-[16px] font-semibold">
          <a className="border-b-[3px] border-white pb-2">Meny</a>
          <a className="border-b-[3px] border-transparent pb-2 text-white/75 hover:text-white">Inköpslista</a>
        </nav>
      </div>
    </header>
  )
}

// ---------- the week ----------

function Margin({ d, prev, next }: { d: Day; prev?: Day; next?: Day }) {
  const up = d.batch != null && prev?.batch === d.batch
  const down = d.batch != null && next?.batch === d.batch
  return (
    <div className="relative w-5 shrink-0 self-stretch">
      {(up || down) && <span className={`absolute left-[8px] w-[3px] bg-tomato ${up ? 'top-0' : 'top-[26px]'} ${down ? 'bottom-0' : 'h-[26px]'}`} />}
      {d.cookingDay && <span className="absolute top-[18px] left-[2px] h-[15px] w-[15px] rounded-full bg-tomato" />}
      {!d.cookingDay && d.batch == null && d.decision !== 'RECIPE' && <span className="absolute top-[21px] left-[5px] h-[9px] w-[9px] rounded-full border-[1.5px] border-muted/60" />}
    </div>
  )
}

function DayRow({ d, prev, next, all, selected, onOpen }: { d: Day; prev?: Day; next?: Day; all: Day[]; selected: boolean; onOpen: () => void }) {
  const din = dinner(d, all)
  return (
    <li className={`border-b border-rule ${d.dayType === 'CHILD_DAY' ? 'bg-yolk' : 'bg-white'}`}>
      <button
        onClick={onOpen}
        className={`flex w-full items-stretch gap-3 px-4 text-left outline-offset-[-2px] lg:px-5 ${selected ? 'shadow-[inset_4px_0_0_var(--color-ink)]' : ''} hover:bg-black/[0.025]`}
      >
        <div className="w-11 shrink-0 py-3">
          <div className="text-[34px] leading-none font-[800] tracking-[-0.03em] tabular-nums">{dayNum(d.date)}</div>
          <div className="mt-1 text-[14px] text-muted">{d.weekday.toLowerCase()}</div>
        </div>
        <Margin d={d} prev={prev} next={next} />
        <div className="min-w-0 flex-1 py-3.5">
          <div className={din.cooking ? 'text-[19px] leading-snug font-semibold' : 'text-[17px] leading-snug text-muted'}>{din.title}</div>
          {din.note && <div className={`mt-0.5 text-[14px] ${din.cooking ? 'font-semibold text-tomato-deep' : 'text-muted'}`}>{din.note}</div>}
          <div className="mt-1.5 text-[14px] text-muted">
            {whoAndPreschool(d)}
            {d.overridden && <span className="text-ink"> (ändrad)</span>}
          </div>
          {d.markers.includes('REPEATED_FROM_LAST_WEEK') && <div className="mt-1 text-[14px] font-medium text-tomato-deep">Fanns med förra veckan</div>}
        </div>
        <div className="shrink-0 py-3.5 text-right">
          <div className="text-[19px] leading-none font-semibold tabular-nums">{d.eaters}</div>
          <div className="mt-1 text-[13px] text-muted">äter</div>
        </div>
      </button>
    </li>
  )
}

function Week({ s, selected, onOpen }: { s: MenuState; selected: string | null; onOpen: (date: string) => void }) {
  const days = s.menu.days
  return (
    <ul className="border-t border-rule">
      {days.map((d, i) => (
        <DayRow key={d.date} d={d} prev={days[i - 1]} next={days[i + 1]} all={days} selected={d.date === selected} onOpen={() => onOpen(d.date)} />
      ))}
    </ul>
  )
}

// ---------- the chosen day ----------

function Section({ label, children }: { label: string; children: React.ReactNode }) {
  return (
    <section className="border-t border-rule py-4">
      <h3 className="mb-2.5 text-[14px] font-semibold text-muted">{label}</h3>
      {children}
    </section>
  )
}

function Check({ on, onChange, label }: { on: boolean; onChange: () => void; label: string }) {
  return (
    <label className="flex min-h-11 cursor-pointer items-center gap-3 text-[16px]">
      <input type="checkbox" checked={on} onChange={onChange} className="peer sr-only" />
      <span className="grid h-[22px] w-[22px] place-items-center rounded-[4px] border-2 border-ink peer-checked:border-tomato peer-checked:bg-tomato peer-focus-visible:outline-2 peer-focus-visible:outline-offset-2">
        {on && (
          <svg viewBox="0 0 12 10" className="h-2.5 w-3 text-white" fill="none" stroke="currentColor" strokeWidth="2.2">
            <path d="M1 5l3.5 3.5L11 1" />
          </svg>
        )}
      </span>
      {label}
    </label>
  )
}

function DayPanel({ s, d }: { s: MenuState; d: Day }) {
  const [showAlts, setShowAlts] = useState(false)
  const din = dinner(d, s.menu.days)
  const open = s.menu.status === 'PROPOSAL'
  const alts = alternativesFor(d)
  const weekday = ['Lör', 'Sön'].includes(d.weekday) === false
  return (
    <div>
      <div className="pb-4">
        <div className="text-[15px] text-muted">
          {WEEKDAY_LONG[d.weekday]} {dayNum(d.date)} december
        </div>
        <h2 className="mt-1 text-[28px] leading-[1.08] font-[800] tracking-[-0.02em]">{din.title}</h2>
        {din.note && <div className={`mt-1 text-[15px] ${din.cooking ? 'font-semibold text-tomato-deep' : 'text-muted'}`}>{din.note}</div>}
      </div>

      <Section label="Middag">
        <div className="grid grid-cols-3 overflow-hidden rounded-[6px] border border-ink">
          {(['RECIPE', 'LEFTOVERS_DAY', 'NO_DINNER'] as Decision[]).map((x, i) => (
            <button
              key={x}
              onClick={() => s.decide(d.date, x)}
              className={`h-11 text-[15px] font-medium ${i > 0 ? 'border-l border-ink' : ''} ${d.decision === x ? 'bg-ink text-white' : 'hover:bg-black/[0.04]'}`}
            >
              {sv.decision[x]}
            </button>
          ))}
        </div>
      </Section>

      <Section label="Byt recept">
        <div className="flex gap-2">
          <button onClick={() => s.swap(d.date)} className="h-11 flex-1 rounded-[6px] border border-rule bg-white text-[15px] font-semibold hover:border-ink">
            Slumpa ett nytt
          </button>
          <button
            onClick={() => setShowAlts((v) => !v)}
            className={`h-11 flex-1 rounded-[6px] border text-[15px] font-semibold ${showAlts ? 'border-ink' : 'border-rule bg-white hover:border-ink'}`}
          >
            Välj bland {alts.length}
          </button>
        </div>
        {showAlts && (
          <ul className="mt-2 border-t border-rule">
            {alts.map((a) => (
              <li key={a.recipe.id} className="border-b border-rule">
                <button onClick={() => s.swap(d.date, a.recipe.id)} className="flex min-h-12 w-full items-baseline justify-between gap-3 py-2 text-left hover:text-tomato-deep">
                  <span className="text-[16px] font-medium">{a.recipe.name}</span>
                  <span className="shrink-0 text-[13px] text-muted">{a.onCooldown ? 'förra veckan' : sv.category[a.recipe.category].toLowerCase()}</span>
                </button>
              </li>
            ))}
          </ul>
        )}
      </Section>

      <Section label="Antal som äter">
        <div className="flex items-center gap-4">
          <button onClick={() => s.eaters(d.date, d.eaters - 1)} aria-label="Färre" className="h-11 w-11 rounded-[6px] border border-rule bg-white text-[22px] hover:border-ink">
            −
          </button>
          <span className="w-8 text-center text-[28px] font-[800] tabular-nums">{d.eaters}</span>
          <button onClick={() => s.eaters(d.date, d.eaters + 1)} aria-label="Fler" className="h-11 w-11 rounded-[6px] border border-rule bg-white text-[22px] hover:border-ink">
            +
          </button>
        </div>
      </Section>

      {open ? (
        <Section label="Schemat den här dagen">
          <Check on={d.dayType === 'CHILD_DAY'} onChange={() => s.toggleDayType(d.date)} label="Barnen äter middag hemma" />
          {d.dayType === 'CHILD_DAY' && weekday && <Check on={d.preschoolFree} onChange={() => s.togglePreschoolFree(d.date)} label="Ledig från förskolan" />}
          <p className="mt-2 text-[14px] text-muted">En ändring i schemat ger ett nytt förslag för hela veckan.</p>
        </Section>
      ) : (
        <Section label="Schemat den här dagen">
          <p className="text-[15px] text-muted">Menyn är antagen och maten handlad, så schemat ligger fast. Ändra middagen eller antalet ovan i stället.</p>
        </Section>
      )}
    </div>
  )
}

function Sheet({ s, date, onClose }: { s: MenuState; date: string | null; onClose: () => void }) {
  const d = s.menu.days.find((x) => x.date === date)
  if (!d) return null
  return (
    <div className="fixed inset-0 z-30 flex items-end bg-ink/40" onClick={onClose}>
      <div className="max-h-[90vh] w-full overflow-auto rounded-t-[12px] bg-white px-4 pb-20" onClick={(e) => e.stopPropagation()}>
        <div className="sticky top-0 flex justify-end bg-white pt-2">
          <button onClick={onClose} className="h-11 px-1 text-[16px] font-semibold text-tomato-deep">
            Stäng
          </button>
        </div>
        <DayPanel key={d.date} s={s} d={d} />
      </div>
    </div>
  )
}

// ---------- the screen ----------

// PROTOTYPE: candidate colours for the band and the cooking marks (they override the tomato variables).
const PALETTES = {
  porslin: { name: 'Porslinsblå', main: '#1f4fa3', deep: '#173f86' },
  basilika: { name: 'Basilika', main: '#2e7a4c', deep: '#1f5c37' },
  aubergine: { name: 'Aubergine', main: '#5a2b52', deep: '#4b2044' },
  grafit: { name: 'Grafit', main: '#2b2925', deep: '#2b2925' },
  tomat: { name: 'Tomat', main: '#e0442b', deep: '#b8301b' },
} as const
type PaletteKey = keyof typeof PALETTES

// PROTOTYPE: candidate typefaces.
const FONTS = {
  inter: { name: 'Inter', family: '"Inter Variable"' },
  figtree: { name: 'Figtree', family: '"Figtree Variable"' },
  dmsans: { name: 'DM Sans', family: '"DM Sans Variable"' },
  manrope: { name: 'Manrope', family: '"Manrope Variable"' },
  system: { name: 'System', family: 'system-ui, -apple-system, "Segoe UI"' },
  familjen: { name: 'Familjen', family: '"Familjen Grotesk Variable"' },
} as const
type FontKey = keyof typeof FONTS

function useParam<K extends string>(name: string, keys: readonly K[], fallback: K): [K, (k: K) => void] {
  const read = new URLSearchParams(location.search).get(name) as K
  const [v, setV] = useState<K>(keys.includes(read) ? read : fallback)
  const set = (k: K) => {
    const q = new URLSearchParams(location.search)
    q.set(name, k)
    history.replaceState(null, '', `?${q}`)
    setV(k)
  }
  return [v, set]
}

function usePalette(): [PaletteKey, (k: PaletteKey) => void] {
  const read = () => new URLSearchParams(location.search).get('farg') as PaletteKey
  const [p, setP] = useState<PaletteKey>(read() in PALETTES ? read() : 'porslin')
  const set = (k: PaletteKey) => {
    const q = new URLSearchParams(location.search)
    q.set('farg', k)
    history.replaceState(null, '', `?${q}`)
    setP(k)
  }
  return [p, set]
}

export default function MenuScreenPrototype() {
  const s = useMenu()
  const wide = useWide()
  const [sheet, setSheet] = useState<string | null>(null)
  const [selected, setSelected] = useState(s.menu.days[1].date)
  const [showState, setShowState] = useState(false)
  const d = s.menu.days.find((x) => x.date === selected)!
  const [palette, setPalette] = usePalette()
  const pal = PALETTES[palette]
  const [font, setFont] = useParam<FontKey>('font', Object.keys(FONTS) as FontKey[], 'system')

  return (
    <div
      className="min-h-screen bg-white font-sans text-ink antialiased"
      style={{ '--color-tomato': pal.main, '--color-tomato-deep': pal.deep, fontFamily: `${FONTS[font].family}, system-ui, sans-serif` } as React.CSSProperties}
    >
      <Band s={s} wide={wide} />
      {wide ? (
        <main className="mx-auto grid max-w-6xl grid-cols-[minmax(0,1fr)_380px] gap-10 px-8 pt-8 pb-16">
          <Week s={s} selected={selected} onOpen={setSelected} />
          <aside className="sticky top-6 self-start">
            <DayPanel key={d.date} s={s} d={d} />
          </aside>
        </main>
      ) : (
        <main className="pb-36">
          <Week s={s} selected={null} onOpen={setSheet} />
        </main>
      )}
      {!wide && s.menu.status === 'PROPOSAL' && (
        <footer className="fixed inset-x-0 bottom-0 z-20 flex gap-3 border-t border-rule bg-white px-4 pt-3 pb-14">
          <button onClick={s.regenerate} className="h-12 flex-1 rounded-[6px] border border-ink text-[16px] font-semibold">
            Generera nytt
          </button>
          <button onClick={s.accept} className="h-12 flex-1 rounded-[6px] bg-tomato text-[16px] font-semibold text-white">
            Anta menyn
          </button>
        </footer>
      )}
      {!wide && <Sheet s={s} date={sheet} onClose={() => setSheet(null)} />}

      {import.meta.env.DEV && (
        <div className="fixed bottom-2 left-1/2 z-50 flex w-max max-w-[96vw] -translate-x-1/2 flex-wrap items-center justify-center gap-1 rounded-2xl bg-fuchsia-700 p-1 text-xs text-white shadow-lg">
          {(Object.keys(PALETTES) as PaletteKey[]).map((k) => (
            <button key={k} onClick={() => setPalette(k)} className={`flex h-8 items-center gap-1.5 rounded-full px-2.5 ${k === palette ? 'bg-white text-fuchsia-800' : ''}`}>
              <span className="h-3 w-3 rounded-full border border-white/60" style={{ background: PALETTES[k].main }} />
              {PALETTES[k].name}
            </button>
          ))}
          <span className="basis-full" />
          {(Object.keys(FONTS) as FontKey[]).map((k) => (
            <button key={k} onClick={() => setFont(k)} style={{ fontFamily: FONTS[k].family }} className={`h-8 rounded-full px-2.5 text-[13px] ${k === font ? 'bg-white text-fuchsia-800' : ''}`}>
              {FONTS[k].name}
            </button>
          ))}
          <button onClick={() => setShowState((x) => !x)} className="h-8 rounded-full bg-fuchsia-900 px-2.5">state</button>
        </div>
      )}
      {showState && (
        <pre className="fixed inset-x-2 top-2 z-40 max-h-[60vh] overflow-auto rounded-lg bg-black/85 p-3 text-[10px] text-green-300">
          {JSON.stringify({ status: s.menu.status, days: s.menu.days.map((x) => ({ d: x.date, type: x.dayType, dec: x.decision, recipe: x.recipe?.name, batch: x.batch, cook: x.cookingDay, eaters: x.eaters, pf: x.preschoolFree, m: x.markers })) }, null, 1)}
        </pre>
      )}
    </div>
  )
}
