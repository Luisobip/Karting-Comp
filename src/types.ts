export interface QualyResult {
  pos: number
  bestMs: number | null
  laps: number
  gapRaw: string
  status: string
}

export interface RaceResult {
  pos: number
  gridDelta: number
  laps: number
  totalRawMs: number | null
  gapRaw: string
  penaltyS: number
  bestMs: number | null
  status: string
  rawPos: number
  cleanAvgMs: number | null
  stdevMs: number | null
  cleanN: number | null
  excluded: number | null
  lapTimesMs: number[]
}

export interface Driver {
  kart: number
  driver: string
  startGrid: number
  qualy: QualyResult
  race: RaceResult
}

export interface Penalty {
  kart: number
  driver: string
  seconds: number
  reason: string
}

export interface ReportData {
  meta: {
    event: string
    date: string
    heat: string
    category: string
    venue: string
    format: string
    qualy: { session: string; duration: string; source: string }
    race: { session: string; duration: string; declaredLaps: number; source: string }
  }
  penalties: Penalty[]
  drivers: Driver[]
}
