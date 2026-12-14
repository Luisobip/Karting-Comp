import { useRef, useState, type DragEvent, type FormEvent } from 'react'
import { Arrow, Crumbs, EmptyState, PageHead, Shell } from '../components/ui'
import { report } from '../lib/derive'
import { formatDate } from '../lib/format'
import { Link, navigate } from '../lib/router'
import {
  CATEGORIES,
  SAMPLE_CATEGORY,
  SESSION_LABEL,
  addComment,
  addUpload,
  attachSample,
  deleteRace,
  inferCategory,
  inferSession,
  isSampleFile,
  markUploadAsSample,
  raceHasSample,
  removeComment,
  removeUpload,
  useStore,
  type Category,
  type CommentKind,
  type Race,
  type SessionType,
} from '../lib/store'
import { NotFound } from './NotFound'

const KIND_LABEL: Record<CommentKind, string> = { penalty: 'Penalty', warning: 'Warning', note: 'Note' }

function size(bytes: number) {
  if (bytes <= 0) return 'bundled sample'
  if (bytes < 1024 * 1024) return `${Math.max(1, Math.round(bytes / 1024))} KB`
  return `${(bytes / 1024 / 1024).toFixed(1)} MB`
}

export function RacePage({ championshipId, raceId }: { championshipId: string | null; raceId: string }) {
  const { championships, races } = useStore()
  const race = races.find((r) => r.id === raceId && r.championshipId === championshipId)
  const championship = championships.find((c) => c.id === championshipId)
  const [category, setCategory] = useState<Category>(race?.uploads[0]?.category ?? '+85')
  if (!race || (championshipId && !championship)) return <NotFound what="race" />

  const back = championship ? `/c/${championship.id}` : '/free'
  const remove = () => {
    if (window.confirm(`Delete "${race.name}" and its uploads and notes?`)) {
      deleteRace(race.id)
      navigate(back)
    }
  }

  return (
    <Shell active={championship ? 'championships' : 'free'}>
      <Crumbs
        items={[
          { label: 'Home', to: '/' },
          championship ? { label: 'Championships', to: '/championships' } : { label: 'Free races', to: '/free' },
          ...(championship ? [{ label: championship.name, to: `/c/${championship.id}` }] : []),
          { label: race.name },
        ]}
      />
      <PageHead
        eyebrow={championship ? 'Race' : 'Free race'}
        title={race.name}
        lede={
          <>
            {formatDate(race.date)}
            {race.venue ? ` · ${race.venue}` : ''}
          </>
        }
      />

      <div className="seg" role="tablist" aria-label="Category">
        {CATEGORIES.map((cat) => {
          const n = race.uploads.filter((u) => u.category === cat).length
          return (
            <button
              key={cat}
              type="button"
              role="tab"
              id={`tab-${cat}`}
              aria-selected={category === cat}
              aria-controls="category-panel"
              className="seg__item"
              onClick={() => setCategory(cat)}
            >
              <span className="seg__label">{cat}</span>
              <span className="seg__count mono">{n === 0 ? 'empty' : `${n} PDF${n === 1 ? '' : 's'}`}</span>
            </button>
          )
        })}
      </div>

      <div id="category-panel" role="tabpanel" aria-labelledby={`tab-${category}`} key={category} className="panel">
        <Results race={race} category={category} onCategory={setCategory} />
        <Comments race={race} category={category} />
      </div>

      <p className="danger-zone">
        <button type="button" className="textlink textlink--danger" onClick={remove}>
          Delete this race
        </button>
      </p>
    </Shell>
  )
}

function Results({ race, category, onCategory }: { race: Race; category: Category; onCategory: (c: Category) => void }) {
  const [session, setSession] = useState<SessionType | 'auto'>('auto')
  const [over, setOver] = useState(false)
  const input = useRef<HTMLInputElement>(null)
  const uploads = race.uploads.filter((u) => u.category === category)
  const hasSample = raceHasSample(race, category)
  const reviewTo = `/report/sample?race=${race.id}&cat=${encodeURIComponent(category)}`

  const take = (files: FileList | File[]) => {
    const list = [...files]
    let landIn: Category = category
    for (const f of list) {
      const sample = isSampleFile(f.name)
      const cat = sample ? SAMPLE_CATEGORY : (inferCategory(f.name) ?? category)
      landIn = cat
      addUpload(race.id, {
        category: cat,
        session: session === 'auto' ? inferSession(f.name) : session,
        fileName: f.name,
        fileSize: f.size,
        sample,
      })
    }
    if (landIn !== category) onCategory(landIn)
    if (input.current) input.current.value = ''
  }

  const onDrop = (e: DragEvent) => {
    e.preventDefault()
    setOver(false)
    if (e.dataTransfer.files.length) take(e.dataTransfer.files)
  }

  return (
    <section className="block" aria-labelledby="results-h">
      <h2 id="results-h" className="block__title">
        Add results
      </h2>

      <div
        className={`drop ${over ? 'drop--over' : ''}`}
        onDragOver={(e) => {
          e.preventDefault()
          setOver(true)
        }}
        onDragLeave={() => setOver(false)}
        onDrop={onDrop}
      >
        <svg className="drop__icon" viewBox="0 0 48 48" width="44" height="44" aria-hidden="true" focusable="false">
          <path d="M24 34V10M14 20l10-10 10 10M8 38h32" fill="none" stroke="currentColor" strokeWidth="3" strokeLinecap="square" />
        </svg>
        <div className="drop__copy">
          <p className="drop__title">Drop the {category} results PDF here</p>
          <p className="drop__hint">Qualy, race or free session. Category and session are guessed from the filename when it says so.</p>
        </div>
        <div className="drop__actions">
          <label className="field-inline">
            <span className="sr-only">Session type</span>
            <select className="field field--select" value={session} onChange={(e) => setSession(e.target.value as SessionType | 'auto')}>
              <option value="auto">Session: auto</option>
              <option value="qualy">Qualifying</option>
              <option value="race">Race</option>
              <option value="free">Free / training</option>
            </select>
          </label>
          <button type="button" className="btn btn--primary" onClick={() => input.current?.click()}>
            Choose PDF
          </button>
          <input
            ref={input}
            type="file"
            accept="application/pdf,.pdf"
            multiple
            hidden
            onChange={(e) => e.target.files && take(e.target.files)}
          />
        </div>
      </div>

      <p className="footnote">
        The PDF parser is not built yet. Files are noted by name and size and the PDF itself is not kept. Use the sample to see how a parsed result
        reads.
      </p>
      {category === SAMPLE_CATEGORY && !hasSample ? (
        <p className="sample-offer">
          <button type="button" className="btn btn--lime" onClick={() => attachSample(race.id)}>
            Use the Superpole sample
          </button>
          <span className="dim">
            {report.meta.format} · {report.meta.category} · {report.meta.venue}
          </span>
        </p>
      ) : null}

      {uploads.length === 0 ? (
        <EmptyState
          title={`No ${category} results yet`}
          body="Upload the first PDF for this category. It will show here with its session and a way to review it."
        />
      ) : (
        <ul className="uploads">
          {uploads.map((u) => (
            <li key={u.id} className="upload">
              <span className="upload__file">
                <span className="upload__name">{u.fileName}</span>
                <span className="upload__meta">
                  {SESSION_LABEL[u.session]} · {size(u.fileSize)}
                </span>
              </span>
              {u.sample ? <span className="tag tag--pole">Parsed (sample data)</span> : <span className="tag">Stored, not parsed</span>}
              <span className="upload__actions">
                {u.sample ? (
                  <Link to={reviewTo} className="btn btn--small btn--lime">
                    Review
                  </Link>
                ) : u.category === SAMPLE_CATEGORY ? (
                  <button type="button" className="btn btn--small btn--ghost" onClick={() => markUploadAsSample(race.id, u.id)}>
                    Attach sample data
                  </button>
                ) : null}
                <button type="button" className="textlink textlink--danger" onClick={() => removeUpload(race.id, u.id)}>
                  Remove
                </button>
              </span>
            </li>
          ))}
        </ul>
      )}

      {hasSample ? (
        <Link to={reviewTo} className="review-cta">
          <span className="review-cta__label">Results review</span>
          <span className="review-cta__title">Open the {category} report</span>
          <Arrow />
        </Link>
      ) : null}
    </section>
  )
}

function Comments({ race, category }: { race: Race; category: Category }) {
  const [kind, setKind] = useState<CommentKind>('penalty')
  const [driver, setDriver] = useState('')
  const [seconds, setSeconds] = useState('')
  const [text, setText] = useState('')
  const comments = race.comments.filter((c) => c.category === category)
  const suggestions = category === SAMPLE_CATEGORY && raceHasSample(race, category) ? report.drivers.map((d) => d.driver) : []

  const submit = (e: FormEvent) => {
    e.preventDefault()
    if (!text.trim()) return
    addComment(race.id, {
      category,
      kind,
      driver: driver.trim(),
      text: text.trim(),
      seconds: kind === 'penalty' && seconds ? Math.max(0, Math.floor(Number(seconds)) || 0) : null,
    })
    setText('')
    setSeconds('')
  }

  return (
    <section className="block" aria-labelledby="comments-h">
      <h2 id="comments-h" className="block__title">
        Penalties and warnings
      </h2>
      <p className="subhead-lede">Timing sheets do not always say why a position changed. Note it here so the reports can.</p>

      <form className="form form--inline" onSubmit={submit}>
        <div className="form__row">
          <div className="form__field">
            <span className="form__label" id="kind-l">
              Type
            </span>
            <div className="mini-seg" role="radiogroup" aria-labelledby="kind-l">
              {(Object.keys(KIND_LABEL) as CommentKind[]).map((k) => (
                <button key={k} type="button" role="radio" aria-checked={kind === k} onClick={() => setKind(k)}>
                  {KIND_LABEL[k]}
                </button>
              ))}
            </div>
          </div>
          <label className="form__field form__field--grow">
            <span className="form__label">Driver or kart</span>
            <input
              className="field"
              value={driver}
              onChange={(e) => setDriver(e.target.value)}
              list="driver-suggestions"
              placeholder="Name or kart number"
              maxLength={80}
            />
            <datalist id="driver-suggestions">
              {suggestions.map((s) => (
                <option key={s} value={s} />
              ))}
            </datalist>
          </label>
          {kind === 'penalty' ? (
            <label className="form__field">
              <span className="form__label">Seconds</span>
              <input
                className="field field--num"
                inputMode="numeric"
                value={seconds}
                onChange={(e) => setSeconds(e.target.value.replace(/\D/g, '').slice(0, 3))}
                placeholder="5"
              />
            </label>
          ) : null}
        </div>
        <label className="form__field">
          <span className="form__label">What happened</span>
          <textarea
            className="field field--area"
            value={text}
            onChange={(e) => setText(e.target.value)}
            rows={3}
            placeholder="e.g. ignored yellow flag in lap 4"
            maxLength={500}
          />
        </label>
        <div className="form__actions">
          <button type="submit" className="btn btn--primary" disabled={!text.trim()}>
            Add note
          </button>
        </div>
      </form>

      {comments.length === 0 ? (
        <p className="dim comments-empty">Nothing noted for {category} yet.</p>
      ) : (
        <ul className="notes">
          {comments.map((c) => (
            <li key={c.id} className={`note note--${c.kind}`}>
              <span className="tag">{KIND_LABEL[c.kind]}</span>
              <span className="note__body">
                {c.driver ? <strong>{c.driver}</strong> : null}
                {c.seconds ? <span className="pen"> +{c.seconds}s</span> : null}
                <span className="note__text">{c.text}</span>
              </span>
              <button type="button" className="textlink textlink--danger" onClick={() => removeComment(race.id, c.id)}>
                Remove
              </button>
            </li>
          ))}
        </ul>
      )}
    </section>
  )
}
