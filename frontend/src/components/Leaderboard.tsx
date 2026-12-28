import { formatGap, formatLapTime, teamColor } from '../format'
import type { DriverInfo, LeaderboardEntry } from '../types'

interface LeaderboardProps {
  entries: LeaderboardEntry[]
  drivers: Map<number, DriverInfo>
  moves: Record<number, number>
}

export function Leaderboard({ entries, drivers, moves }: LeaderboardProps) {
  if (entries.length === 0) {
    return (
      <section className="panel">
        <div className="panel-head">
          <h2>Live timing</h2>
        </div>
        <p className="empty">No live data yet. Press "Start replay" to watch this race unfold.</p>
      </section>
    )
  }

  const maxGap = Math.max(0, ...entries.map((entry) => entry.gapToLeaderSeconds ?? 0))
  const fastest = Math.min(...entries.map((entry) => entry.bestLapTime ?? Infinity))

  return (
    <section className="panel">
      <div className="panel-head">
        <h2>Live timing</h2>
        <span className="muted">{entries.length} cars</span>
      </div>
      <div className="table-wrap">
        <table className="board">
          <thead>
            <tr>
              <th>Pos</th>
              <th>Driver</th>
              <th className="right">Laps</th>
              <th>Gap to leader</th>
              <th>Last lap</th>
              <th>Best lap</th>
              <th>Pit</th>
            </tr>
          </thead>
          <tbody>
            {entries.map((entry) => {
              const info = drivers.get(entry.driverNumber)
              const colour = teamColor(info?.teamColour)
              const move = moves[entry.driverNumber] ?? 0
              const gapWidth =
                entry.gapToLeaderSeconds != null && maxGap > 0
                  ? Math.min(100, (entry.gapToLeaderSeconds / maxGap) * 100)
                  : 0
              const isFastest = entry.bestLapTime != null && entry.bestLapTime === fastest
              const rowClass = move > 0 ? 'row-up' : move < 0 ? 'row-down' : undefined

              return (
                <tr key={entry.driverNumber} className={rowClass}>
                  <td className="pos" style={{ borderLeftColor: colour }}>
                    <span className="pos-number">{entry.position}</span>
                    {move !== 0 && (
                      <span className={move > 0 ? 'move up' : 'move down'}>
                        {move > 0 ? '▲' : '▼'}
                        {Math.abs(move)}
                      </span>
                    )}
                  </td>
                  <td>
                    <div className="driver">
                      <span className="acronym">{entry.nameAcronym ?? `#${entry.driverNumber}`}</span>
                      <span className="team">{entry.teamName ?? info?.teamName ?? ''}</span>
                    </div>
                  </td>
                  <td className="num right">{entry.lapsCompleted}</td>
                  <td className="gap">
                    <div className="gap-bar" style={{ width: `${gapWidth}%`, background: colour }} />
                    <span>{formatGap(entry)}</span>
                  </td>
                  <td className="mono">{formatLapTime(entry.lastLapTime)}</td>
                  <td className={isFastest ? 'mono fastest' : 'mono'}>{formatLapTime(entry.bestLapTime)}</td>
                  <td>
                    {entry.pitStops > 0 ? <span className="pit-badge">PIT {entry.pitStops}</span> : <span className="muted">–</span>}
                  </td>
                </tr>
              )
            })}
          </tbody>
        </table>
      </div>
    </section>
  )
}