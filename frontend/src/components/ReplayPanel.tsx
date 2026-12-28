import { useState } from 'react'
import { startReplay, stopReplay } from '../api'
import { formatDuration } from '../format'
import type { ReplayStatus, SessionInfo } from '../types'

const SPEEDS = [30, 60, 120, 300]

interface ReplayPanelProps {
  session: SessionInfo
  replay: ReplayStatus | null
}

export function ReplayPanel({ session, replay }: ReplayPanelProps) {
  const [speed, setSpeed] = useState(60)
  const [busy, setBusy] = useState(false)
  const [error, setError] = useState<string | null>(null)

  const running = replay?.state === 'RUNNING'
  const progress = replay && replay.totalEvents > 0 ? (replay.publishedEvents / replay.totalEvents) * 100 : 0
  const raceSeconds =
    replay?.simulatedTime && session.dateStart
      ? Math.max(0, (Date.parse(replay.simulatedTime) - Date.parse(session.dateStart)) / 1000)
      : 0

  async function run(action: () => Promise<unknown>) {
    setBusy(true)
    setError(null)
    try {
      await action()
    } catch (failure) {
      setError(failure instanceof Error ? failure.message : 'Request failed')
    } finally {
      setBusy(false)
    }
  }

  return (
    <section className="panel">
      <div className="panel-head">
        <h2>Race replay</h2>
        <span className={`pill pill-${(replay?.state ?? 'IDLE').toLowerCase()}`}>{replay?.state ?? 'IDLE'}</span>
      </div>

      <div className="controls">
        <div className="segmented" role="group" aria-label="Replay speed">
          {SPEEDS.map((value) => (
            <button
              key={value}
              type="button"
              className={value === speed ? 'active' : undefined}
              disabled={running}
              onClick={() => setSpeed(value)}
            >
              {value}x
            </button>
          ))}
        </div>
        <button
          type="button"
          className="btn btn-primary"
          disabled={busy || running}
          onClick={() => run(() => startReplay(session.sessionKey, speed))}
        >
          Start replay
        </button>
        <button type="button" className="btn" disabled={busy || !running} onClick={() => run(stopReplay)}>
          Stop
        </button>
      </div>

      <div className="progress" aria-label="Replay progress">
        <span style={{ width: `${progress}%` }} />
      </div>
      <div className="progress-meta">
        <span>Race time {formatDuration(raceSeconds)}</span>
        <span>
          {replay ? `${replay.publishedEvents} / ${replay.totalEvents} events` : 'No replay running for this race'}
        </span>
      </div>
      {error && <p className="error">{error}</p>}
    </section>
  )
}