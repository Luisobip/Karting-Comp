import { useMemo, useState } from 'react'
import { bestLapRankOf, byKart, byRacePos, racedEnough } from '../lib/derive'
import { formatLap } from '../lib/format'
import { SectionHead } from './SectionHead'

type SortKey = 'kart' | 'best' | 'race'

export function KartView() {
  const [sort, setSort] = useState<SortKey>('kart')
  const rows = useMemo(() => {
    const list = [...byKart]
    if (sort === 'best') {
      list.sort((a, b) => (racedEnough(b) ? 1 : 0) - (racedEnough(a) ? 1 : 0) || (a.race.bestMs ?? 1e9) - (b.race.bestMs ?? 1e9))
    }
    if (sort === 'race') list.sort((a, b) => a.race.pos - b.race.pos)
    return list
  }, [sort])
  const paceKarts = byRacePos
    .filter(racedEnough)
    .sort((a, b) => a.race.bestMs! - b.race.bestMs!)
    .slice(0, 5)

  return (
    <section className="section" id="karts" aria-labelledby="kart-h">
      <SectionHead index="05" title="Kart view" />

      <aside className="caveat" role="note">
        <span className="caveat__mark" aria-hidden="true">
          !
        </span>
        <div>
          <p className="caveat__title" id="kart-h">
            In this block, each kart maps to exactly one driver.
          </p>
          <p>
            Every driver kept the same kart for Qualy 1 and Race 1, so a fast kart here is simply that driver&rsquo;s pace. The table below is the driver data keyed by
            kart number. It cannot rank the hardware yet.
          </p>
        </div>
      </aside>

      <div className="sortbar" role="group" aria-label="Sort karts">
        <span>Sort by</span>
        {(
          [
            ['kart', 'Kart number'],
            ['best', 'Race best lap'],
            ['race', 'Race position'],
          ] as [SortKey, string][]
        ).map(([key, label]) => (
          <button key={key} type="button" className={sort === key ? 'is-on' : ''} aria-pressed={sort === key} onClick={() => setSort(key)}>
            {label}
          </button>
        ))}
      </div>

      <div className="table-wrap" role="region" aria-label="Kart table" tabIndex={0}>
        <table className="data data--kart">
          <thead>
            <tr>
              <th className="num sticky-a">Kart</th>
              <th className="sticky-b2">Driver (only one this block)</th>
              <th className="num">Qualy</th>
              <th className="num">Qualy best</th>
              <th className="num">Race</th>
              <th className="num">Laps</th>
              <th className="num">Race best</th>
              <th className="num">Best rank</th>
              <th className="num">Clean avg</th>
              <th className="num">Std dev</th>
              <th className="num">Penalty</th>
            </tr>
          </thead>
          <tbody>
            {rows.map((d) => {
              const rank = bestLapRankOf(d)
              const enough = racedEnough(d)
              return (
                <tr key={d.kart} className={d.race.status === 'dns' ? 'row--muted' : undefined}>
                  <td className="num sticky-a kart">{d.kart}</td>
                  <td className="driver sticky-b2">{d.driver}</td>
                  <td className="num mono">{d.qualy.status === 'dns' ? 'DNS' : d.qualy.pos}</td>
                  <td className="num mono">{formatLap(d.qualy.bestMs)}</td>
                  <td className="num mono">{d.race.status === 'dns' ? 'DNS' : d.race.pos}</td>
                  <td className="num mono">{d.race.laps}</td>
                  <td className="num mono">{enough ? formatLap(d.race.bestMs) : <span className="dim">n/a</span>}</td>
                  <td className="num mono">{rank ?? <span className="dim">–</span>}</td>
                  <td className="num mono">{d.race.cleanAvgMs != null ? formatLap(d.race.cleanAvgMs) : <span className="dim">–</span>}</td>
                  <td className="num mono">{d.race.stdevMs != null ? (d.race.stdevMs / 1000).toFixed(3) : <span className="dim">–</span>}</td>
                  <td className="num mono">{d.race.penaltyS > 0 ? <span className="pen">+{d.race.penaltyS} s</span> : <span className="dim">–</span>}</td>
                </tr>
              )
            })}
          </tbody>
        </table>
      </div>

      <p className="footnote">
        Fastest karts by race best lap (five or more laps): {paceKarts.map((d) => `#${d.kart} (${formatLap(d.race.bestMs)})`).join(', ')}. Their drivers also qualified
        P1 to P7, so this says nothing about the karts themselves.
      </p>

      <div className="unlock">
        <h3 className="subhead">What more uploads will unlock</h3>
        <ul>
          <li>Karts are reassigned every block, so a kart seen with several drivers, and a driver seen in several karts, lets the app separate kart effect from driver effect.</li>
          <li>Trends across a day, several qualy and race pairs per driver, and free practice.</li>
          <li>+85 against +95, other venues, and stable driver identity across events.</li>
        </ul>
      </div>
    </section>
  )
}
