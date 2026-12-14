import raw from '../data/sample.json'
import type { Driver, ReportData } from '../types'

export const report = raw as ReportData

const MIN_PACE_LAPS = 5
const MIN_CONSISTENCY_LAPS = 6

export const byRacePos: Driver[] = [...report.drivers].sort((a, b) => a.race.pos - b.race.pos)
export const byQualyPos: Driver[] = [...report.drivers].sort((a, b) => a.qualy.pos - b.qualy.pos)
export const byKart: Driver[] = [...report.drivers].sort((a, b) => a.kart - b.kart)

const poleMs = byQualyPos[0].qualy.bestMs ?? 0
export const qualyGapMs = (d: Driver): number | null =>
  d.qualy.bestMs == null ? null : d.qualy.bestMs - poleMs

const winner = byRacePos[0]
export const winnerTotalMs = winner.race.totalRawMs ?? 0
export const raceGapMs = (d: Driver): number | null =>
  d.race.totalRawMs == null || d.race.laps !== winner.race.laps ? null : d.race.totalRawMs - winnerTotalMs

export const adjustedTotalMs = (d: Driver): number | null =>
  d.race.totalRawMs == null || d.race.penaltyS === 0 ? null : d.race.totalRawMs + d.race.penaltyS * 1000

export const racedEnough = (d: Driver): boolean => d.race.laps >= MIN_PACE_LAPS && d.race.bestMs != null

const paceDrivers = byRacePos.filter(racedEnough)
const bestLapRank = new Map<number, number>(
  [...paceDrivers].sort((a, b) => a.race.bestMs! - b.race.bestMs!).map((d, i) => [d.kart, i + 1]),
)
export const bestLapRankOf = (d: Driver): number | null => bestLapRank.get(d.kart) ?? null

export const fastestLap = [...paceDrivers].sort((a, b) => a.race.bestMs! - b.race.bestMs!)[0]
export const winnerBestLapDelta = (winner.race.bestMs ?? 0) - (fastestLap.race.bestMs ?? 0)

function extremes(score: (d: Driver) => number, direction: 'max' | 'min') {
  const values = report.drivers.map(score)
  const target = direction === 'max' ? Math.max(...values) : Math.min(...values)
  return { value: target, drivers: report.drivers.filter((d) => score(d) === target) }
}

const startedBoth = report.drivers.filter((d) => d.race.status !== 'dns')

export const biggestGridGain = extremes((d) => d.race.gridDelta, 'max')
export const biggestGridLoss = extremes((d) => d.race.gridDelta, 'min')

const qualyToRace = (d: Driver) => d.qualy.pos - d.race.pos
function extremesStarted(direction: 'max' | 'min') {
  const values = startedBoth.map(qualyToRace)
  const target = direction === 'max' ? Math.max(...values) : Math.min(...values)
  return { value: target, drivers: startedBoth.filter((d) => qualyToRace(d) === target) }
}
export const biggestQualyToRaceGain = extremesStarted('max')
export const biggestQualyToRaceDrop = extremesStarted('min')

export const penalised = byRacePos.filter((d) => d.race.penaltyS > 0)
export const positionsLostToPenalty = (d: Driver) => d.race.pos - d.race.rawPos

export const consistency = byRacePos.filter(
  (d) => d.race.cleanN != null && d.race.cleanN >= 1 && (d.race.lapTimesMs.length >= MIN_CONSISTENCY_LAPS) && d.race.cleanAvgMs != null,
)
const winnerClean = winner.race.cleanAvgMs ?? 0
export const cleanDeltaToWinnerMs = (d: Driver) => (d.race.cleanAvgMs ?? 0) - winnerClean
export const mostConsistent = [...consistency]
  .filter((d) => (d.race.cleanN ?? 0) >= 10)
  .sort((a, b) => (a.race.stdevMs ?? 0) - (b.race.stdevMs ?? 0))[0]
export const bestCleanPace = [...consistency].sort((a, b) => (a.race.cleanAvgMs ?? 0) - (b.race.cleanAvgMs ?? 0))

export const dnsDrivers = report.drivers.filter((d) => d.race.status === 'dns')
export const stoppedDriver = report.drivers.find((d) => d.race.laps > 0 && d.race.laps < 5)
export const lappedDrivers = byRacePos.filter((d) => d.race.laps >= 5 && d.race.laps < winner.race.laps)
export const multiLapQualy = report.drivers.filter((d) => d.qualy.laps > 1)

export const qualyOneLapCount = report.drivers.filter((d) => d.qualy.laps === 1).length
export const raceFullLapsCount = report.drivers.filter((d) => d.race.laps === winner.race.laps).length
