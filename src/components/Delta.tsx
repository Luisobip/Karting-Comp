import { formatSigned } from '../lib/format'

export function Delta({ value }: { value: number }) {
  const cls = value > 0 ? 'delta delta--up' : value < 0 ? 'delta delta--down' : 'delta'
  return (
    <span className={cls}>
      {value > 0 ? '▲' : value < 0 ? '▼' : '•'} {formatSigned(value)}
    </span>
  )
}
