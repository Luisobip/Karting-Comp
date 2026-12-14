export function formatLap(ms: number | null | undefined): string {
  if (ms == null) return '–'
  const total = Math.round(ms)
  const minutes = Math.floor(total / 60000)
  const seconds = Math.floor((total % 60000) / 1000)
  const millis = total % 1000
  const sss = String(millis).padStart(3, '0')
  if (minutes === 0) return `${seconds}.${sss}`
  return `${minutes}:${String(seconds).padStart(2, '0')}.${sss}`
}

export function formatGap(ms: number | null | undefined): string {
  if (ms == null) return '–'
  if (ms === 0) return '–'
  return `+${(ms / 1000).toFixed(3)}`
}

export function formatSigned(n: number): string {
  if (n === 0) return '0'
  return n > 0 ? `+${n}` : `−${Math.abs(n)}`
}

export function formatDate(iso: string): string {
  const [y, m, d] = iso.split('-').map(Number)
  const months = ['Jan', 'Feb', 'Mar', 'Apr', 'May', 'Jun', 'Jul', 'Aug', 'Sep', 'Oct', 'Nov', 'Dec']
  return `${d} ${months[m - 1]} ${y}`
}
