import { Fragment } from 'react'

const TRACK =
  'M -40 640 C 120 640 210 560 300 470 C 390 380 430 250 540 215 C 650 180 700 270 760 330 C 830 400 940 420 1020 350 C 1110 270 1050 130 1160 90 C 1260 55 1340 120 1480 70'

export function Hero() {
  return (
    <header className="hero" id="top">
      <div className="hero__sky" aria-hidden="true" />
      <svg
        className="hero__track"
        viewBox="0 0 1440 800"
        preserveAspectRatio="xMidYMid slice"
        aria-hidden="true"
        focusable="false"
      >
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
        <p className="hero__brand" aria-label="Karting Companion">
          <span className="hero__brand-top">Karting</span>
          <span className="hero__brand-bottom">Companion</span>
        </p>

        <div className="hero__copy">
          <h1 className="hero__headline">
            {['One', 'lap', 'sets', 'the', 'tone.', 'Read', 'the', 'whole', 'heat.'].map((w, i) => (
              <Fragment key={i}>
                <span className="word" style={{ ['--i' as string]: i }}>
                  <span className="word__inner">{w}</span>
                </span>{' '}
              </Fragment>
            ))}
          </h1>
          <p className="hero__sub">
            A Superpole heat from GO-KART PORRIÑO, decoded from the timing sheets into a report you can read in a minute.
          </p>
          <a className="cta" href="#report">
            <span>Open the report</span>
            <svg className="cta__arrow" viewBox="0 0 24 24" width="22" height="22" aria-hidden="true">
              <path d="M12 4v14M5 12l7 7 7-7" fill="none" stroke="currentColor" strokeWidth="2.4" strokeLinecap="square" />
            </svg>
          </a>
        </div>
      </div>
    </header>
  )
}
