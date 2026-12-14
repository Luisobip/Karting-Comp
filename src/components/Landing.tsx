import { Fragment } from 'react'
import { Arrow } from './ui'
import { Link, navigate } from '../lib/router'
import { seedSample, useStore } from '../lib/store'

const TRACK =
  'M -40 640 C 120 640 210 560 300 470 C 390 380 430 250 540 215 C 650 180 700 270 760 330 C 830 400 940 420 1020 350 C 1110 270 1050 130 1160 90 C 1260 55 1340 120 1480 70'

const HEADLINE = ['Every', 'heat.', 'The', 'whole', 'season.']

export function Landing() {
  const { championships, races } = useStore()
  const freeCount = races.filter((r) => r.championshipId === null).length
  const empty = championships.length === 0 && freeCount === 0

  const openSample = () => {
    const { championship, race } = seedSample()
    navigate(`/c/${championship.id}/r/${race.id}`)
  }

  return (
    <header className="hero hero--home" id="top">
      <div className="hero__sky" aria-hidden="true" />
      <svg className="hero__track" viewBox="0 0 1440 800" preserveAspectRatio="xMidYMid slice" aria-hidden="true" focusable="false">
        <path className="track-kerb track-kerb--red" d={TRACK} />
        <path className="track-kerb track-kerb--white" d={TRACK} />
        <path className="track-asphalt" d={TRACK} />
        <path className="track-line" id="racing-line" d={TRACK} pathLength={1} />
        <circle className="track-kart" r="7">
          <animateMotion begin="2.4s" dur="6s" repeatCount="indefinite" rotate="auto" calcMode="linear">
            <mpath href="#racing-line" />
          </animateMotion>
        </circle>
      </svg>
      <div className="hero__grain" aria-hidden="true" />

      <div className="hero__inner">
        <h1 className="hero__brand" aria-label="Karting Companion">
          <span className="hero__brand-top">Karting</span>
          <span className="hero__brand-bottom">Companion</span>
        </h1>

        <div className="hero__copy hero__copy--home">
          <p className="hero__headline">
            {HEADLINE.map((w, i) => (
              <Fragment key={i}>
                <span className="word" style={{ ['--i' as string]: i }}>
                  <span className="word__inner">{w}</span>
                </span>{' '}
              </Fragment>
            ))}
          </p>
          <p className="hero__sub">
            Drop in the timing PDFs as they land. Championships, karts and standings build themselves from there.
          </p>

          <nav className="entries" aria-label="Start here">
            <Link to="/championships" className="entry" style={{ ['--d' as string]: '1.35s' }}>
              <span className="entry__idx">01</span>
              <span className="entry__name">Championships</span>
              <span className="entry__meta">{championships.length === 0 ? 'Start one' : `${championships.length} running`}</span>
              <Arrow />
            </Link>
            <Link to="/free" className="entry" style={{ ['--d' as string]: '1.5s' }}>
              <span className="entry__idx">02</span>
              <span className="entry__name">Free races</span>
              <span className="entry__meta">{freeCount === 0 ? 'One-off sessions' : `${freeCount} logged`}</span>
              <Arrow />
            </Link>
          </nav>

          <p className="hero__aside">
            {empty ? (
              <>
                Nothing here yet.{' '}
                <Link to="/championships/new" className="textlink">
                  Create your first championship
                </Link>{' '}
                or{' '}
              </>
            ) : null}
            <button type="button" className="textlink" onClick={openSample}>
              {empty ? 'load the Superpole sample season' : 'Open the Superpole sample'}
            </button>
            .
          </p>
        </div>
      </div>
    </header>
  )
}
