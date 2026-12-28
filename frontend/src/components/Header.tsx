import type { ConnectionStatus } from '../hooks/useLiveSnapshot'
import type { SessionInfo } from '../types'

interface HeaderProps {
  sessions: SessionInfo[]
  session: SessionInfo
  status: ConnectionStatus
  onSelect: (sessionKey: number) => void
}

const STATUS_LABEL: Record<ConnectionStatus, string> = {
  open: 'LIVE',
  connecting: 'CONNECTING',
  closed: 'RECONNECTING',
}

export function Header({ sessions, session, status, onSelect }: HeaderProps) {
  return (
    <header className="header">
      <div className="brand">
        <span className="brand-mark" aria-hidden="true" />
        <div>
          <h1>F1 PIT WALL</h1>
          <p>Race strategy and live timing</p>
        </div>
      </div>
      <div className="header-right">
        <label className="select-label">
          Race
          <select value={session.sessionKey} onChange={(event) => onSelect(Number(event.target.value))}>
            {sessions.map((item) => (
              <option key={item.sessionKey} value={item.sessionKey}>
                {item.year} {item.circuitShortName ?? item.location ?? item.sessionKey}
              </option>
            ))}
          </select>
        </label>
        <span className={`badge badge-${status}`}>
          <span className="dot" />
          {STATUS_LABEL[status]}
        </span>
      </div>
    </header>
  )
}