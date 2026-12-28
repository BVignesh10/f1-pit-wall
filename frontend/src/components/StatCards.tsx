import { formatLapTime } from '../format'
import type { DriverInfo, LeaderboardEntry } from '../types'

interface StatCardsProps {
  entries: LeaderboardEntry[]
  drivers: Map<number, DriverInfo>
}

export function StatCards({ entries, drivers }: StatCardsProps) {
  const leader = entries[0] ?? null
  const fastest = entries.reduce<LeaderboardEntry | null>((best, entry) => {
    if (entry.bestLapTime == null) return best
    return best == null || entry.bestLapTime < (best.bestLapTime ?? Infinity) ? entry : best
  }, null)
  const totalPits = entries.reduce((sum, entry) => sum + entry.pitStops, 0)

  const nameOf = (entry: LeaderboardEntry | null) =>
    entry ? (drivers.get(entry.driverNumber)?.fullName ?? entry.nameAcronym ?? `#${entry.driverNumber}`) : '–'

  return (
    <div className="stats">
      <div className="stat">
        <span className="stat-label">Race leader</span>
        <strong>{nameOf(leader)}</strong>
        <span className="stat-sub">{leader?.teamName ?? ' '}</span>
      </div>
      <div className="stat">
        <span className="stat-label">Leader lap</span>
        <strong>{leader?.lapsCompleted ?? '–'}</strong>
        <span className="stat-sub">laps completed</span>
      </div>
      <div className="stat">
        <span className="stat-label">Fastest lap</span>
        <strong className="fastest">{formatLapTime(fastest?.bestLapTime)}</strong>
        <span className="stat-sub">{nameOf(fastest)}</span>
      </div>
      <div className="stat">
        <span className="stat-label">Pit stops</span>
        <strong>{totalPits}</strong>
        <span className="stat-sub">{entries.length} cars on track</span>
      </div>
    </div>
  )
}