import { fastestLap, report } from './derive'
import { pointsFor, type PointsFormat } from './points'
import { CATEGORIES, raceHasSample, type Category, type Race } from './store'

export interface StandingRow {
  driver: string
  points: number
  races: number
  wins: number
  podiums: number
  poles: number
  fastestLaps: number
  bestFinish: number
  karts: number[]
}

export interface DriverRow {
  driver: string
  categories: Category[]
  races: number
  bestFinish: number
  bestLapMs: number | null
  penalties: number
  karts: number[]
}

export interface KartRow {
  kart: number
  drivers: string[]
  races: number
  bestLapMs: number | null
  bestFinish: number
}

/** Races whose results have actually been parsed. Today that only means the attached sample. */
export function parsedRaces(races: Race[], category: Category): Race[] {
  return races.filter((r) => raceHasSample(r, category))
}

export function pendingRaces(races: Race[]): Race[] {
  return races.filter((r) => r.uploads.length > 0 && !raceHasSample(r))
}

export function standings(races: Race[], category: Category, fmt: PointsFormat): StandingRow[] {
  const rows = new Map<string, StandingRow>()
  const raceCount = parsedRaces(races, category).length
  for (let i = 0; i < raceCount; i++) {
    for (const d of report.drivers) {
      const row =
        rows.get(d.driver) ??
        ({
          driver: d.driver,
          points: 0,
          races: 0,
          wins: 0,
          podiums: 0,
          poles: 0,
          fastestLaps: 0,
          bestFinish: Infinity,
          karts: [],
        } satisfies StandingRow)
      rows.set(d.driver, row)
      if (d.race.status === 'dns') continue
      row.races += 1
      row.points += pointsFor(d.race.pos, fmt)
      if (d.race.pos === 1) row.wins += 1
      if (d.race.pos <= 3) row.podiums += 1
      row.bestFinish = Math.min(row.bestFinish, d.race.pos)
      if (d.qualy.pos === 1 && d.qualy.bestMs != null) {
        row.poles += 1
        row.points += fmt.poleBonus
      }
      if (fastestLap && fastestLap.driver === d.driver) {
        row.fastestLaps += 1
        row.points += fmt.fastestLapBonus
      }
      if (!row.karts.includes(d.kart)) row.karts.push(d.kart)
    }
  }
  return [...rows.values()].sort(
    (a, b) => b.points - a.points || b.wins - a.wins || a.bestFinish - b.bestFinish || a.driver.localeCompare(b.driver),
  )
}

export function driverRows(races: Race[]): DriverRow[] {
  const rows = new Map<string, DriverRow>()
  for (const category of CATEGORIES) {
    for (const race of parsedRaces(races, category)) {
      for (const d of report.drivers) {
        const row =
          rows.get(d.driver) ??
          ({ driver: d.driver, categories: [], races: 0, bestFinish: Infinity, bestLapMs: null, penalties: 0, karts: [] } satisfies DriverRow)
        rows.set(d.driver, row)
        if (!row.categories.includes(category)) row.categories.push(category)
        if (d.race.status !== 'dns') {
          row.races += 1
          row.bestFinish = Math.min(row.bestFinish, d.race.pos)
        }
        if (d.race.bestMs != null) row.bestLapMs = Math.min(row.bestLapMs ?? Infinity, d.race.bestMs)
        if (!row.karts.includes(d.kart)) row.karts.push(d.kart)
        row.penalties += report.penalties.filter((p) => p.driver === d.driver).length
        row.penalties += race.comments.filter((c) => c.kind === 'penalty' && c.driver.trim().toLowerCase() === d.driver.toLowerCase()).length
      }
    }
  }
  return [...rows.values()].sort((a, b) => a.driver.localeCompare(b.driver))
}

export function kartRows(races: Race[]): KartRow[] {
  const rows = new Map<number, KartRow>()
  for (const category of CATEGORIES) {
    const raceCount = parsedRaces(races, category).length
    for (let i = 0; i < raceCount; i++) {
      for (const d of report.drivers) {
        const row = rows.get(d.kart) ?? ({ kart: d.kart, drivers: [], races: 0, bestLapMs: null, bestFinish: Infinity } satisfies KartRow)
        rows.set(d.kart, row)
        if (d.race.status !== 'dns') {
          row.races += 1
          row.bestFinish = Math.min(row.bestFinish, d.race.pos)
        }
        if (d.race.bestMs != null) row.bestLapMs = Math.min(row.bestLapMs ?? Infinity, d.race.bestMs)
        if (!row.drivers.includes(d.driver)) row.drivers.push(d.driver)
      }
    }
  }
  return [...rows.values()].sort((a, b) => a.kart - b.kart)
}
