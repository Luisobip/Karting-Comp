import { formatDate } from '../lib/format'
import { report, qualyOneLapCount, raceFullLapsCount, byRacePos } from '../lib/derive'
import { SectionHead } from './SectionHead'

export function EventHeader() {
  const { meta } = report
  const entries = byRacePos.length
  return (
    <section className="section" id="event" aria-labelledby="event-title">
      <SectionHead index="01" title="Event" />
      <div className="event">
        <div className="event__format">
          <p className="eyebrow">Format</p>
          <h3 id="event-title" className="event__name">
            {meta.format}
          </h3>
          <p className="event__explain">One timed qualifying lap, then a short race of about ten minutes.</p>
        </div>
        <dl className="event__facts">
          <div>
            <dt>Category</dt>
            <dd>
              <span className="badge badge--category">{meta.category}</span>
              <small>weight class</small>
            </dd>
          </div>
          <div>
            <dt>Venue</dt>
            <dd>{meta.venue}</dd>
          </div>
          <div>
            <dt>Event</dt>
            <dd>{meta.event}</dd>
          </div>
          <div>
            <dt>Date</dt>
            <dd>{formatDate(meta.date)}</dd>
          </div>
          <div>
            <dt>Heat</dt>
            <dd>{meta.heat}</dd>
          </div>
          <div>
            <dt>Entries</dt>
            <dd>{entries} drivers, same kart in both sessions</dd>
          </div>
          <div>
            <dt>{meta.qualy.session}</dt>
            <dd>
              {meta.qualy.duration} <small>{qualyOneLapCount} of {entries} set one timed lap</small>
            </dd>
          </div>
          <div>
            <dt>{meta.race.session}</dt>
            <dd>
              {meta.race.duration} <small>leader completed {byRacePos[0].race.laps} laps; {raceFullLapsCount} finished on the lead lap</small>
            </dd>
          </div>
        </dl>
      </div>
    </section>
  )
}
