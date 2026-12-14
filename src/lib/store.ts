import { useSyncExternalStore } from 'react'
import { report } from './derive'
import { formatFromPreset, type PointsFormat } from './points'

export type Category = '+85' | '+95'
export const CATEGORIES: Category[] = ['+85', '+95']

export type SessionType = 'qualy' | 'race' | 'free'
export const SESSION_LABEL: Record<SessionType, string> = {
  qualy: 'Qualifying',
  race: 'Race',
  free: 'Free / training',
}

export type CommentKind = 'penalty' | 'warning' | 'note'

export interface ResultUpload {
  id: string
  category: Category
  session: SessionType
  fileName: string
  fileSize: number
  addedAt: number
  /** True when the hard-coded Superpole +95 sample data is attached as this upload's parsed result. */
  sample: boolean
}

export interface RaceComment {
  id: string
  category: Category
  kind: CommentKind
  driver: string
  text: string
  seconds: number | null
  addedAt: number
}

export interface Race {
  id: string
  championshipId: string | null
  name: string
  date: string
  venue: string
  uploads: ResultUpload[]
  comments: RaceComment[]
  createdAt: number
}

export interface Championship {
  id: string
  name: string
  season: string
  points: PointsFormat
  createdAt: number
}

interface State {
  version: 1
  championships: Championship[]
  races: Race[]
}

const KEY = 'karting-companion:v1'
const EMPTY: State = { version: 1, championships: [], races: [] }

export const SAMPLE_FILES = {
  qualy: report.meta.qualy.source,
  race: report.meta.race.source,
}
export const SAMPLE_CATEGORY: Category = '+95'
export const SAMPLE_CHAMPIONSHIP = 'Superpole Series (sample)'

function load(): State {
  try {
    const raw = window.localStorage.getItem(KEY)
    if (!raw) return EMPTY
    const parsed = JSON.parse(raw) as State
    if (parsed.version !== 1) return EMPTY
    return parsed
  } catch {
    return EMPTY
  }
}

let state: State = load()
const listeners = new Set<() => void>()

function commit(next: State) {
  state = next
  try {
    window.localStorage.setItem(KEY, JSON.stringify(state))
  } catch {
    // Storage full or blocked: the prototype keeps working in memory for this session.
  }
  listeners.forEach((l) => l())
}

export function useStore(): State {
  return useSyncExternalStore(
    (cb) => {
      listeners.add(cb)
      return () => listeners.delete(cb)
    },
    () => state,
  )
}

const uid = () => Math.random().toString(36).slice(2, 9) + Date.now().toString(36).slice(-3)
const today = () => new Date().toISOString().slice(0, 10)

export function inferSession(fileName: string): SessionType {
  const n = fileName.toLowerCase()
  if (/free|libre|train|practice|entren/.test(n)) return 'free'
  if (/(^|[^a-z])q\d|qualy|quali|clasif|split/.test(n)) return 'qualy'
  return 'race'
}

export function inferCategory(fileName: string): Category | null {
  if (fileName.includes('+85')) return '+85'
  if (fileName.includes('+95')) return '+95'
  return null
}

export function isSampleFile(fileName: string): boolean {
  const n = fileName.trim().toLowerCase()
  return n === SAMPLE_FILES.qualy.toLowerCase() || n === SAMPLE_FILES.race.toLowerCase()
}

export function createChampionship(input: { name: string; season: string; points: PointsFormat }): Championship {
  const c: Championship = { id: uid(), createdAt: Date.now(), ...input }
  commit({ ...state, championships: [c, ...state.championships] })
  return c
}

export function updateChampionshipPoints(id: string, points: PointsFormat) {
  commit({ ...state, championships: state.championships.map((c) => (c.id === id ? { ...c, points } : c)) })
}

export function deleteChampionship(id: string) {
  commit({
    ...state,
    championships: state.championships.filter((c) => c.id !== id),
    races: state.races.filter((r) => r.championshipId !== id),
  })
}

export function createRace(input: { championshipId: string | null; name: string; date?: string; venue?: string }): Race {
  const r: Race = {
    id: uid(),
    championshipId: input.championshipId,
    name: input.name,
    date: input.date || today(),
    venue: input.venue ?? '',
    uploads: [],
    comments: [],
    createdAt: Date.now(),
  }
  commit({ ...state, races: [r, ...state.races] })
  return r
}

export function deleteRace(id: string) {
  commit({ ...state, races: state.races.filter((r) => r.id !== id) })
}

function patchRace(id: string, fn: (r: Race) => Race) {
  commit({ ...state, races: state.races.map((r) => (r.id === id ? fn(r) : r)) })
}

export function addUpload(
  raceId: string,
  input: { category: Category; session: SessionType; fileName: string; fileSize: number; sample: boolean },
) {
  const upload: ResultUpload = { id: uid(), addedAt: Date.now(), ...input }
  patchRace(raceId, (r) => ({ ...r, uploads: [...r.uploads, upload] }))
}

/** Stub for the missing PDF parser: attaches the hard-coded Superpole +95 qualy and race as parsed results. */
export function attachSample(raceId: string) {
  const now = Date.now()
  patchRace(raceId, (r) => {
    const have = new Set(r.uploads.filter((u) => u.sample).map((u) => u.session))
    const fresh: ResultUpload[] = (['qualy', 'race'] as const)
      .filter((s) => !have.has(s))
      .map((session) => ({
        id: uid(),
        category: SAMPLE_CATEGORY,
        session,
        fileName: SAMPLE_FILES[session],
        fileSize: 0,
        addedAt: now,
        sample: true,
      }))
    return { ...r, uploads: [...r.uploads, ...fresh] }
  })
}

export function markUploadAsSample(raceId: string, uploadId: string) {
  patchRace(raceId, (r) => ({
    ...r,
    uploads: r.uploads.map((u) => (u.id === uploadId ? { ...u, sample: true, category: SAMPLE_CATEGORY } : u)),
  }))
}

export function removeUpload(raceId: string, uploadId: string) {
  patchRace(raceId, (r) => ({ ...r, uploads: r.uploads.filter((u) => u.id !== uploadId) }))
}

export function addComment(
  raceId: string,
  input: { category: Category; kind: CommentKind; driver: string; text: string; seconds: number | null },
) {
  const c: RaceComment = { id: uid(), addedAt: Date.now(), ...input }
  patchRace(raceId, (r) => ({ ...r, comments: [...r.comments, c] }))
}

export function removeComment(raceId: string, commentId: string) {
  patchRace(raceId, (r) => ({ ...r, comments: r.comments.filter((c) => c.id !== commentId) }))
}

/** Seeds one championship holding the Superpole sample so the report UI is reachable from the shell. */
export function seedSample(): { championship: Championship; race: Race } {
  const existing = state.championships.find((c) => c.name === SAMPLE_CHAMPIONSHIP)
  if (existing) {
    const race = state.races.find((r) => r.championshipId === existing.id)
    if (race) return { championship: existing, race }
  }
  const championship = createChampionship({
    name: SAMPLE_CHAMPIONSHIP,
    season: '2026',
    points: { ...formatFromPreset('top10'), poleBonus: 1, fastestLapBonus: 1 },
  })
  const race = createRace({
    championshipId: championship.id,
    name: report.meta.event,
    date: report.meta.date,
    venue: report.meta.venue,
  })
  attachSample(race.id)
  return { championship, race }
}


export function raceHasSample(race: Race, category?: Category): boolean {
  return race.uploads.some((u) => u.sample && (!category || u.category === category))
}
