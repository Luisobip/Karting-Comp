import { useState } from 'react'
import { CUSTOM, PRESETS, formatFromPreset, linear, type PointsFormat } from '../lib/points'

function toInt(value: string, fallback = 0) {
  const n = Math.floor(Number(value))
  return Number.isFinite(n) && n >= 0 ? Math.min(n, 999) : fallback
}

export function PointsEditor({ value, onChange }: { value: PointsFormat; onChange: (next: PointsFormat) => void }) {
  const [top, setTop] = useState('12')

  const edit = (patch: Partial<PointsFormat>) => onChange({ ...value, preset: CUSTOM, ...patch })
  const setAt = (i: number, raw: string) => {
    const points = [...value.points]
    points[i] = toInt(raw)
    edit({ points })
  }

  return (
    <div className="points">
      <div className="points__presets" role="group" aria-label="Points presets">
        {PRESETS.map((p) => (
          <button
            key={p.id}
            type="button"
            className="chip"
            aria-pressed={value.preset === p.id}
            onClick={() => onChange({ ...formatFromPreset(p.id), poleBonus: value.poleBonus, fastestLapBonus: value.fastestLapBonus })}
          >
            <strong>{p.label}</strong>
            <small>{p.note}</small>
          </button>
        ))}
        <button type="button" className="chip" aria-pressed={value.preset === CUSTOM} onClick={() => edit({})}>
          <strong>Custom</strong>
          <small>edit every place</small>
        </button>
      </div>

      <ol className="points__grid" aria-label="Points per finishing position">
        {value.points.map((pts, i) => (
          <li key={i}>
            <label>
              <span className="points__pos">P{i + 1}</span>
              <input
                className="field field--num"
                inputMode="numeric"
                value={pts}
                onChange={(e) => setAt(i, e.target.value)}
                aria-label={`Points for P${i + 1}`}
              />
            </label>
          </li>
        ))}
        <li className="points__ctl">
          <button
            type="button"
            className="btn btn--ghost"
            onClick={() => edit({ points: [...value.points, Math.max(0, (value.points.at(-1) ?? 1) - 1)] })}
            disabled={value.points.length >= 40}
          >
            + Place
          </button>
          <button
            type="button"
            className="btn btn--ghost"
            onClick={() => edit({ points: value.points.slice(0, -1) })}
            disabled={value.points.length <= 1}
          >
            − Place
          </button>
        </li>
      </ol>

      <div className="points__tools">
        <label className="points__inline">
          <span>P1 = N, then −1 each place. N</span>
          <input
            className="field field--num"
            inputMode="numeric"
            value={top}
            onChange={(e) => setTop(e.target.value.replace(/\D/g, '').slice(0, 2))}
            aria-label="Points for first place"
          />
        </label>
        <button type="button" className="btn btn--ghost" onClick={() => edit({ points: linear(Math.max(1, toInt(top, 10))) })}>
          Fill
        </button>
      </div>

      <div className="points__bonus">
        <label>
          <span>Pole bonus</span>
          <input className="field field--num" inputMode="numeric" value={value.poleBonus} onChange={(e) => onChange({ ...value, poleBonus: toInt(e.target.value) })} />
        </label>
        <label>
          <span>Fastest lap bonus</span>
          <input
            className="field field--num"
            inputMode="numeric"
            value={value.fastestLapBonus}
            onChange={(e) => onChange({ ...value, fastestLapBonus: toInt(e.target.value) })}
          />
        </label>
      </div>
    </div>
  )
}
