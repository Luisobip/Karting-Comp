import { adjustedTotalMs, byRacePos, fastestLap, report } from '../lib/derive'
import { formatLap } from '../lib/format'
import { Delta } from './Delta'
import { SectionHead } from './SectionHead'

export function RaceTable() {
  const winnerLaps = byRacePos[0].race.laps
  return (
    <section className="section" id="race" aria-labelledby="race-h">
      <SectionHead
        index="03"
        title="Race"
        lede={
          <>
            Positions are the official, penalty-adjusted classification. Total time and gap are the raw timing values, so
            penalties show in their own columns.
          </>
        }
      />
      <div className="table-wrap" role="region" aria-label="Race results" tabIndex={0}>
        <table className="data data--race" id="race-h">
          <thead>
            <tr>
              <th className="num sticky-a">Pos</th>
              <th className="num sticky-b">Kart</th>
              <th>Driver</th>
              <th className="num">Grid</th>
              <th className="num">Laps</th>
              <th className="num">Total (raw)</th>
              <th className="num">Penalty</th>
              <th className="num">Adj. total</th>
              <th className="num">Best lap</th>
              <th className="num">Gap (raw)</th>
            </tr>
          </thead>
          <tbody>
            {byRacePos.map((d) => {
              const dns = d.race.status === 'dns'
              const adj = adjustedTotalMs(d)
              const pen = d.race.penaltyS
              const isFastest = fastestLap.kart === d.kart
              const slowBest = d.race.laps > 0 && d.race.laps < 5
              const lapsDown = d.race.laps > 0 && d.race.laps < winnerLaps
              return (
                <tr key={d.kart} className={dns ? 'row--muted' : pen > 0 ? 'row--penalty' : undefined}>
                  <td className="num sticky-a pos">{d.race.pos}</td>
                  <td className="num sticky-b kart">{d.kart}</td>
                  <td className="driver">
                    {d.driver}
                    {dns ? <span className="tag tag--dns">DNS</span> : null}
                    {pen > 0 && d.race.rawPos !== d.race.pos ? (
                      <span className="tag tag--warn" title="Position on raw time before penalties">
                        raw P{d.race.rawPos}
                      </span>
                    ) : null}
                  </td>
                  <td className="num mono">
                    {d.startGrid} <Delta value={d.race.gridDelta} />
                  </td>
                  <td className="num mono">
                    {d.race.laps}
                    {lapsDown && !slowBest ? <span className="tag tag--lap">−{winnerLaps - d.race.laps}</span> : null}
                  </td>
                  <td className="num mono">{formatLap(d.race.totalRawMs)}</td>
                  <td className="num mono">{pen > 0 ? <span className="pen">+{pen} s</span> : <span className="dim">–</span>}</td>
                  <td className="num mono">{adj != null ? formatLap(adj) : <span className="dim">–</span>}</td>
                  <td className={`num mono${isFastest ? ' fastest' : ''}`}>
                    {slowBest ? <span className="dim" title="Not a representative pace lap">{formatLap(d.race.bestMs)}*</span> : formatLap(d.race.bestMs)}
                    {isFastest ? <span className="tag tag--fl">FL</span> : null}
                  </td>
                  <td className="num mono dim">{dns ? '–' : d.race.gapRaw === '-' ? '–' : d.race.gapRaw.replace(/^(\d+\.\d+)$/, '+$1')}</td>
                </tr>
              )
            })}
          </tbody>
        </table>
      </div>
      <p className="footnote">
        Grid shows the start position with places gained or lost to the finishing position. * Not a pace lap: the car stopped after two laps; this reads as a
        breakdown, which is an inference because the sheet carries no DNF flag.
      </p>

      <div className="penalties">
        <h3 className="subhead">Penalties</h3>
        <ul>
          {report.penalties.map((p, i) => (
            <li key={i}>
              <span className="pen">+{p.seconds} s</span>
              <span className="kart-chip">Kart {p.kart}</span>
              <span className="penalties__driver">{p.driver}</span>
              <span className="penalties__reason">{p.reason}</span>
            </li>
          ))}
        </ul>
      </div>
    </section>
  )
}
