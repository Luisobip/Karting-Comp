export interface PointsFormat {
  preset: string
  /** points[0] is awarded for P1, points[1] for P2, and so on. */
  points: number[]
  poleBonus: number
  fastestLapBonus: number
}

export interface PointsPreset {
  id: string
  label: string
  note: string
  points: number[]
}

export const linear = (top: number): number[] => Array.from({ length: top }, (_, i) => top - i)

export const PRESETS: PointsPreset[] = [
  { id: 'f1', label: 'Grand Prix', note: '25-18-15-12-10-8-6-4-2-1', points: [25, 18, 15, 12, 10, 8, 6, 4, 2, 1] },
  { id: 'top10', label: 'Top 10', note: '10 down to 1', points: linear(10) },
  { id: 'club20', label: 'Club 20', note: '20 down to 1', points: linear(20) },
  { id: 'winner', label: 'Podium only', note: '5-3-1', points: [5, 3, 1] },
]

export const CUSTOM = 'custom'

export function formatFromPreset(id: string): PointsFormat {
  const preset = PRESETS.find((p) => p.id === id) ?? PRESETS[0]
  return { preset: preset.id, points: [...preset.points], poleBonus: 0, fastestLapBonus: 0 }
}

export function pointsFor(position: number, fmt: PointsFormat): number {
  return fmt.points[position - 1] ?? 0
}

export function describeFormat(fmt: PointsFormat): string {
  const preset = PRESETS.find((p) => p.id === fmt.preset)
  const head = fmt.points.slice(0, 5).join('-')
  const tail = fmt.points.length > 5 ? '…' : ''
  const bonus = [fmt.poleBonus ? `pole +${fmt.poleBonus}` : '', fmt.fastestLapBonus ? `fastest lap +${fmt.fastestLapBonus}` : '']
    .filter(Boolean)
    .join(', ')
  return `${preset && preset.id === fmt.preset ? preset.label : 'Custom'} · ${head}${tail}${bonus ? ` · ${bonus}` : ''}`
}
