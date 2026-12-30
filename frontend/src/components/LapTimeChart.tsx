import { useState } from 'react'
import {
  CartesianGrid,
  Legend,
  Line,
  LineChart,
  ReferenceLine,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts'
import { formatLapTime, teamColor } from '../format'
import { useDriverLaps } from '../hooks/useDriverLaps'
import type { DriverInfo, LeaderboardEntry, StintInfo } from '../types'

const MAX_DRIVERS = 5
const SLOW_LAP_FACTOR = 1.1 // laps slower than 110% of the typical lap are pit or traffic laps

interface LapTimeChartProps {
  sessionKey: number
  entries: LeaderboardEntry[]
  drivers: Map<number, DriverInfo>
  stints: StintInfo[]
}

function median(values: number[]): number {
  if (values.length === 0) return 0
  const sorted = [...values].sort((a, b) => a - b)
  const middle = Math.floor(sorted.length / 2)
  return sorted.length % 2 ? sorted[middle] : (sorted[middle - 1] + sorted[middle]) / 2
}

export function LapTimeChart({ sessionKey, entries, drivers, stints }: LapTimeChartProps) {
  const [chosen, setChosen] = useState<number[] | null>(null)
  const selected = chosen ?? entries.slice(0, 3).map((entry) => entry.driverNumber)
  const lapsByDriver = useDriverLaps(sessionKey, selected)

  const progress = new Map(entries.map((entry) => [entry.driverNumber, entry.lapsCompleted]))
  const colours = selected.map((driverNumber) => teamColor(drivers.get(driverNumber)?.teamColour))
  const nameOf = (driverNumber: number) => drivers.get(driverNumber)?.nameAcronym ?? `#${driverNumber}`

  const durations = selected.flatMap((driverNumber) =>
    (lapsByDriver[driverNumber] ?? [])
      .map((lap) => lap.lapDuration)
      .filter((value): value is number => value != null),
  )
  const typical = median(durations)
  const lastLap = Math.max(0, ...selected.map((driverNumber) => progress.get(driverNumber) ?? 0))

  const rows = Array.from({ length: lastLap }, (_, index) => {
    const lapNumber = index + 1
    const row: Record<string, number | null> = { lap: lapNumber }
    for (const driverNumber of selected) {
      const point = (lapsByDriver[driverNumber] ?? []).find((lap) => lap.lapNumber === lapNumber)
      const revealed = lapNumber <= (progress.get(driverNumber) ?? 0)
      row[String(driverNumber)] =
        revealed &&
        point?.lapDuration != null &&
        !point.pitOutLap &&
        point.lapDuration <= typical * SLOW_LAP_FACTOR
          ? point.lapDuration
          : null
    }
    return row
  })

  const chipNumbers =
    entries.length > 0
      ? entries.map((entry) => entry.driverNumber)
      : [...drivers.keys()].sort((a, b) => a - b)

  function toggle(driverNumber: number) {
    const base = chosen ?? selected
    const next = base.includes(driverNumber)
      ? base.filter((number) => number !== driverNumber)
      : [...base, driverNumber]
    setChosen(next.slice(-MAX_DRIVERS))
  }

  const isDashed = (index: number) => colours.indexOf(colours[index]) !== index // second driver of the same team

  return (
    <section className="panel">
      <div className="panel-head">
        <h2>Lap time comparison</h2>
        <button type="button" className="btn btn-small" disabled={chosen === null} onClick={() => setChosen(null)}>
          Top 3
        </button>
      </div>

      <div className="chips">
        {chipNumbers.map((driverNumber) => {
          const active = selected.includes(driverNumber)
          const colour = teamColor(drivers.get(driverNumber)?.teamColour)
          return (
            <button
              key={driverNumber}
              type="button"
              className={active ? 'chip active' : 'chip'}
              style={active ? { borderColor: colour } : undefined}
              onClick={() => toggle(driverNumber)}
            >
              <span className="chip-dot" style={{ background: colour }} />
              {nameOf(driverNumber)}
            </button>
          )
        })}
      </div>

      {rows.length === 0 ? (
        <p className="empty">Lap times appear as the race progresses. Start a replay.</p>
      ) : (
        <div className="chart">
          <ResponsiveContainer width="100%" height={320}>
            <LineChart data={rows} margin={{ top: 8, right: 16, bottom: 4, left: 0 }}>
              <CartesianGrid stroke="#272e3f" strokeDasharray="3 3" />
              <XAxis dataKey="lap" stroke="#8b93a7" tick={{ fontSize: 12 }} />
              <YAxis
                stroke="#8b93a7"
                tick={{ fontSize: 12 }}
                width={72}
                domain={['dataMin - 0.3', 'dataMax + 0.3']}
                tickFormatter={(value: number) => formatLapTime(value)}
              />
              <Tooltip
                contentStyle={{ background: '#141821', border: '1px solid #272e3f', borderRadius: 8 }}
                labelFormatter={(label) => `Lap ${String(label)}`}
                formatter={(value) => formatLapTime(Number(value))}
              />
              <Legend />
              {selected.flatMap((driverNumber, index) =>
                stints
                  .filter(
                    (stint) =>
                      stint.driverNumber === driverNumber &&
                      stint.lapEnd != null &&
                      stint.lapEnd <= (progress.get(driverNumber) ?? 0) &&
                      stints.some(
                        (other) => other.driverNumber === driverNumber && other.stintNumber > stint.stintNumber,
                      ),
                  )
                  .map((stint) => (
                    <ReferenceLine
                      key={`pit-${driverNumber}-${stint.stintNumber}`}
                      x={stint.lapEnd as number}
                      stroke={colours[index]}
                      strokeDasharray="2 4"
                      strokeOpacity={0.7}
                    />
                  )),
              )}
              {selected.map((driverNumber, index) => (
                <Line
                  key={driverNumber}
                  type="monotone"
                  dataKey={String(driverNumber)}
                  name={nameOf(driverNumber)}
                  stroke={colours[index]}
                  strokeWidth={2}
                  strokeDasharray={isDashed(index) ? '6 4' : undefined}
                  dot={false}
                  connectNulls={false}
                  isAnimationActive={false}
                />
              ))}
            </LineChart>
          </ResponsiveContainer>
        </div>
      )}
      <p className="muted note">Pit laps and slow laps (traffic) are left out so the pace stays readable. Dotted vertical lines mark pit stops.</p>
    </section>
  )
}