import { EmptyState, Shell } from '../components/ui'
import { Link } from '../lib/router'

export function NotFound({ what = 'page' }: { what?: string }) {
  return (
    <Shell active={null}>
      <EmptyState
        title={`That ${what} isn't here`}
        body="It may have been deleted, or it was saved in a different browser. Data lives in this browser only."
        actions={
          <Link to="/" className="btn btn--primary">
            Back to start
          </Link>
        }
      />
    </Shell>
  )
}
