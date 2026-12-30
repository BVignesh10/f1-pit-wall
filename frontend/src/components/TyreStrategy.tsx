import { compoundStyle } from '../compounds'
import { teamColor } from '../format'
import type { DriverInfo, LeaderboardEntry, StintInfo } from '../types'

interface TyreStrategyProps {
  stints: StintInfo[]
  entries: LeaderboardEntry[]
  drivers: Map<number, DriverInfo>
}

const LEGEND = ['SOFT', 'MEDIUM', 'HARD']

export function TyreStrategy({ stints, entries, drivers }: TyreStrategyProps) {
  if (stints.length === 0 || entries.length === 0) {
    return (
      <section className="panel">
        <div className="panel-head">
          <h2>Tyre strategy</h2>
        </div>
        <p className="empty">Tyre strategy appears once the race starts. Start a replay.</p>
      </section>
    )
  }

  const totalLaps = Math.max(1, ...stints.map((stint) => stint.lapEnd ?? stint.lapStart ?? 0))
  const byDriver = new Map<number, StintInfo[]>()
  for (const stint of stints) {
    byDriver.set(stint.driverNumber, [...(byDriver.get(stint.driverNumber) ?? []), stint])
  }
  const ticks = Array.from({ length: Math.floor(totalLaps / 10) + 1 }, (_, index) => index * 10)

  return (
    <section className="panel">
      <div className="panel-head">
        <h2>Tyre strategy</h2>
      </div>
      <div className="legend">
        {LEGEND.map((compound) => (
          <span key={compound} className="legend-item">
            <span className="legend-swatch" style={{ background: compoundStyle(compound).background }} />
            {compound.charAt(0) + compound.slice(1).toLowerCase()}
          </span>
        ))}
        <span className="legend-item">Colour change = pit stop</span>
      </div>

      <div className="strategy">
        {entries.map((entry) => {
          const colour = teamColor(drivers.get(entry.driverNumber)?.teamColour)
          const driverStints = [...(byDriver.get(entry.driverNumber) ?? [])].sort(
            (a, b) => a.stintNumber - b.stintNumber,
          )
          return (
            <div className="strategy-row" key={entry.driverNumber}>
              <span className="strategy-driver" style={{ borderLeftColor: colour }}>
                {entry.nameAcronym ?? entry.driverNumber}
              </span>
              <div className="strategy-track">
                {driverStints.map((stint) => {
                  const start = stint.lapStart ?? 1
                  const end = Math.min(stint.lapEnd ?? totalLaps, entry.lapsCompleted)
                  if (end < start) return null
                  const style = compoundStyle(stint.compound)
                  const width = ((end - start + 1) / totalLaps) * 100
                  return (
                    <div
                      key={stint.stintNumber}
                      className="segment"
                      title={`${stint.compound ?? 'Unknown'}: laps ${start}-${end} (${end - start + 1} laps)`}
                      style={{
                        left: `${((start - 1) / totalLaps) * 100}%`,
                        width: `${width}%`,
                        background: style.background,
                        color: style.color,
                      }}
                    >
                      {width > 6 ? (stint.compound ?? '?').charAt(0) : ''}
                    </div>
                  )
                })}
              </div>
            </div>
          )
        })}
        <div className="strategy-row">
          <span />
          <div className="strategy-axis">
            {ticks.map((tick) => (
              <span key={tick} style={{ left: `${(tick / totalLaps) * 100}%` }}>
                {tick}
              </span>
            ))}
          </div>
        </div>
      </div>
    </section>
  )
}