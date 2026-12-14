import {
  bestCleanPace,
  biggestGridGain,
  biggestGridLoss,
  biggestQualyToRaceDrop,
  biggestQualyToRaceGain,
  byQualyPos,
  byRacePos,
  cleanDeltaToWinnerMs,
  consistency,
  dnsDrivers,
  fastestLap,
  lappedDrivers,
  mostConsistent,
  penalised,
  positionsLostToPenalty,
  stoppedDriver,
  winnerBestLapDelta,
} from '../lib/derive'
import { formatLap, formatSigned } from '../lib/format'
import type { Driver } from '../types'
import { SectionHead } from './SectionHead'

const names = (ds: Driver[]) => ds.map((d) => `${d.driver} (k${d.kart})`).join(' and ')

export function Highlights() {
  const pole = byQualyPos[0]
  const second = byQualyPos[1]
  const winner = byRacePos[0]
  const runnerUp = byRacePos[1]
  const maxDelta = Math.max(...consistency.map((d) => cleanDeltaToWinnerMs(d)))
  const topPace = bestCleanPace.slice(0, 3)

  return (
    <section className="section" id="drivers" aria-labelledby="drivers-title">
      <SectionHead index="04" title="Driver highlights" />
      <h3 id="drivers-title" className="sr-only">
        Driver highlights
      </h3>

      <div className="headlines">
        <article>
          <p className="eyebrow">Best qualy</p>
          <p className="headline-driver">{pole.driver}</p>
          <p className="headline-value mono">{formatLap(pole.qualy.bestMs)}</p>
          <p className="headline-note">
            Kart {pole.kart}. {second.driver} was {((second.qualy.bestMs! - pole.qualy.bestMs!) / 1000).toFixed(3)} s back.
          </p>
        </article>
        <article>
          <p className="eyebrow">Race winner</p>
          <p className="headline-driver">{winner.driver}</p>
          <p className="headline-value mono">{formatLap(winner.race.totalRawMs)}</p>
          <p className="headline-note">
            Kart {winner.kart}, {winner.race.laps} laps, {((runnerUp.race.totalRawMs! - winner.race.totalRawMs!) / 1000).toFixed(3)} s clear of {runnerUp.driver}.
            Pole and win, from a start on P{winner.startGrid}.
          </p>
        </article>
        <article>
          <p className="eyebrow">Fastest race lap</p>
          <p className="headline-driver">{fastestLap.driver}</p>
          <p className="headline-value mono">{formatLap(fastestLap.race.bestMs)}</p>
          <p className="headline-note">
            Kart {fastestLap.kart}, {(winnerBestLapDelta / 1000).toFixed(3)} s quicker than the winner&rsquo;s best lap.
          </p>
        </article>
        <article>
          <p className="eyebrow">Qualy to race step</p>
          <p className="headline-driver">3 to 5 s quicker</p>
          <p className="headline-value mono">
            {formatLap(pole.qualy.bestMs)} <span className="arrow">→</span> {formatLap(winner.race.bestMs)}
          </p>
          <p className="headline-note">Top-ten race best laps against their single qualy lap. One lap each makes qualy a weak pace reference.</p>
        </article>
      </div>

      <h3 className="subhead">Biggest movers</h3>
      <div className="table-wrap table-wrap--plain">
        <table className="data data--compact">
          <thead>
            <tr>
              <th>Metric</th>
              <th>Driver (kart)</th>
              <th>Move</th>
            </tr>
          </thead>
          <tbody>
            <tr>
              <td>Biggest gain, grid to finish</td>
              <td>{names(biggestGridGain.drivers)}</td>
              <td className="mono up">
                {formatSigned(biggestGridGain.value)} places{' '}
                <small>({biggestGridGain.drivers.map((d) => `P${d.startGrid}→P${d.race.pos}`).join('; ')})</small>
              </td>
            </tr>
            <tr>
              <td>Biggest loss, grid to finish</td>
              <td>{names(biggestGridLoss.drivers)}</td>
              <td className="mono down">
                {formatSigned(biggestGridLoss.value)} places{' '}
                <small>({biggestGridLoss.drivers.map((d) => `P${d.startGrid}→P${d.race.pos}`).join('; ')})</small>
              </td>
            </tr>
            <tr>
              <td>Biggest qualy to race gain</td>
              <td>{names(biggestQualyToRaceGain.drivers)}</td>
              <td className="mono up">
                {formatSigned(biggestQualyToRaceGain.value)}{' '}
                <small>({biggestQualyToRaceGain.drivers.map((d) => `Q${d.qualy.pos}→R${d.race.pos}`).join('; ')})</small>
              </td>
            </tr>
            <tr>
              <td>Biggest qualy to race drop</td>
              <td>{names(biggestQualyToRaceDrop.drivers)}</td>
              <td className="mono down">
                {formatSigned(biggestQualyToRaceDrop.value)}{' '}
                <small>
                  ({biggestQualyToRaceDrop.drivers.map((d) => `Q${d.qualy.pos}→R${d.race.pos}`).join('; ')}; only {biggestQualyToRaceDrop.drivers[0].race.laps} laps)
                </small>
              </td>
            </tr>
            {penalised
              .filter((d) => positionsLostToPenalty(d) > 0)
              .map((d) => (
                <tr key={d.kart}>
                  <td>Penalty impact</td>
                  <td>
                    {d.driver} (k{d.kart})
                  </td>
                  <td className="mono down">
                    {formatSigned(-positionsLostToPenalty(d))} places{' '}
                    <small>
                      (raw P{d.race.rawPos}, {formatLap(d.race.totalRawMs)}; +{d.race.penaltyS} s drops the finish to P{d.race.pos})
                    </small>
                  </td>
                </tr>
              ))}
          </tbody>
        </table>
      </div>
      <p className="footnote">
        The start grid is a fixed per-driver seed in the sheets, not the qualy order, so grid movement is measured from that seed.
      </p>

      <h3 className="subhead">Race consistency</h3>
      <p className="subhead-lede">
        Clean average pace per driver: laps 2 onwards, laps slower than 107% of the driver&rsquo;s own best excluded, at least six laps required. Bars show the
        gap to the winner&rsquo;s clean average; the whisker is the standard deviation.
      </p>
      <ol className="pace" aria-label="Clean average pace relative to the winner">
        {consistency.map((d) => {
          const delta = cleanDeltaToWinnerMs(d)
          const sd = d.race.stdevMs ?? 0
          return (
            <li key={d.kart} className={d.kart === mostConsistent.kart ? 'pace__row pace__row--hl' : 'pace__row'}>
              <span className="pace__pos mono">{d.race.pos}</span>
              <span className="pace__name">
                {d.driver} <small>k{d.kart}</small>
              </span>
              <span className="pace__bar" aria-hidden="true">
                <span className="pace__fill" style={{ width: `${Math.max(1.5, (delta / maxDelta) * 100)}%` }} />
                <span className="pace__sd" style={{ left: `${(delta / maxDelta) * 100}%`, width: `${(sd / maxDelta) * 200}%` }} />
              </span>
              <span className="pace__val mono">
                {formatLap(d.race.cleanAvgMs)} <small>{delta === 0 ? 'ref' : `+${(delta / 1000).toFixed(3)}`}</small>
              </span>
              <span className="pace__sdv mono">±{(sd / 1000).toFixed(3)}</span>
            </li>
          )
        })}
      </ol>
      <ul className="insights">
        <li>
          <strong>Most consistent</strong> (10 or more clean laps): {mostConsistent.driver} (k{mostConsistent.kart}), standard deviation{' '}
          {(mostConsistent.race.stdevMs! / 1000).toFixed(3)} s, who also has the best clean average.
        </li>
        <li>
          <strong>Pace beyond the result:</strong> {topPace.map((d) => `${d.driver} (k${d.kart}, ${formatLap(d.race.cleanAvgMs)})`).join(', ')} hold the best clean
          averages. Kart 14 finished P12 only because +10 s of penalties moved him back from raw P8.
        </li>
        <li>
          <strong>Back of the field:</strong> karts 5, 4 and 22 average 3 to 4 s a lap slower than the winner. With one kart per driver, kart and driver cannot be
          told apart.
        </li>
      </ul>

      <h3 className="subhead">DNS, stops and laps down</h3>
      <ul className="insights">
        {dnsDrivers.map((d) => (
          <li key={d.kart}>
            <strong>{d.driver} (k{d.kart})</strong>: did not start, zero laps in both sessions.
          </li>
        ))}
        {stoppedDriver ? (
          <li>
            <strong>
              {stoppedDriver.driver} (k{stoppedDriver.kart})
            </strong>
            : Q{stoppedDriver.qualy.pos} on {formatLap(stoppedDriver.qualy.bestMs)}, then only {stoppedDriver.race.laps} race laps, classified P{stoppedDriver.race.pos}. The
            sheet has no DNF flag, so a breakdown is an inference. His lap times are left out of pace stats.
          </li>
        ) : null}
        {lappedDrivers.map((d) => (
          <li key={d.kart}>
            <strong>
              {d.driver} (k{d.kart})
            </strong>
            : one lap down on {d.race.laps} laps{d.race.penaltyS > 0 ? `; the +${d.race.penaltyS} s penalty does not change his P${d.race.pos}` : ''}.
          </li>
        ))}
      </ul>
    </section>
  )
}
