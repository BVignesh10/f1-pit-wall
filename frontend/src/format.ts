import type { LeaderboardEntry } from './types'

/** 81.1 becomes 1:21.100 */
export function formatLapTime(seconds: number | null | undefined): string {
  if (seconds == null) return '–'
  const minutes = Math.floor(seconds / 60)
  const rest = seconds - minutes * 60
  return `${minutes}:${rest.toFixed(3).padStart(6, '0')}`
}

export function formatGap(entry: LeaderboardEntry): string {
  if (entry.position === 1) return 'Leader'
  if (entry.lapsBehind > 0) return `+${entry.lapsBehind} LAP${entry.lapsBehind > 1 ? 'S' : ''}`
  if (entry.gapToLeaderSeconds == null) return '–'
  return `+${entry.gapToLeaderSeconds.toFixed(3)}`
}

/** 3725 becomes 1:02:05 */
export function formatDuration(totalSeconds: number): string {
  const whole = Math.floor(totalSeconds)
  const hours = Math.floor(whole / 3600)
  const minutes = Math.floor((whole % 3600) / 60)
  const seconds = whole % 60
  return `${hours}:${String(minutes).padStart(2, '0')}:${String(seconds).padStart(2, '0')}`
}

/** Team colours come from the database as hex without '#'. */
export function teamColor(hex: string | null | undefined): string {
  return hex && /^[0-9a-fA-F]{6}$/.test(hex) ? `#${hex}` : '#6b7280'
}