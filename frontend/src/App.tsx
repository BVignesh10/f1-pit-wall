import { useEffect, useState } from 'react'
import { getDrivers, getSessions } from './api'
import { Header } from './components/Header'
import { Leaderboard } from './components/Leaderboard'
import { ReplayPanel } from './components/ReplayPanel'
import { StatCards } from './components/StatCards'
import { WeatherCard } from './components/WeatherCard'
import { useLiveSnapshot } from './hooks/useLiveSnapshot'
import type { DriverInfo, SessionInfo } from './types'

const DEFAULT_SESSION = 9912

interface DashboardProps {
  session: SessionInfo
  sessions: SessionInfo[]
  onSelect: (sessionKey: number) => void
}

function Dashboard({ session, sessions, onSelect }: DashboardProps) {
  const { snapshot, status, moves } = useLiveSnapshot(session.sessionKey)
  const [drivers, setDrivers] = useState<Map<number, DriverInfo>>(new Map())

  useEffect(() => {
    getDrivers(session.sessionKey)
      .then((list) => setDrivers(new Map(list.map((driver) => [driver.driverNumber, driver]))))
      .catch(() => setDrivers(new Map()))
  }, [session.sessionKey])

  const entries = snapshot?.leaderboard ?? []

  return (
    <>
      <Header sessions={sessions} session={session} status={status} onSelect={onSelect} />
      <StatCards entries={entries} drivers={drivers} />
      <div className="row">
        <ReplayPanel session={session} replay={snapshot?.replay ?? null} />
        <WeatherCard weather={snapshot?.weather ?? null} />
      </div>
      <Leaderboard entries={entries} drivers={drivers} moves={moves} />
    </>
  )
}

export default function App() {
  const [sessions, setSessions] = useState<SessionInfo[]>([])
  const [selected, setSelected] = useState<number | null>(null)
  const [error, setError] = useState<string | null>(null)

  useEffect(() => {
    getSessions()
      .then((list) => {
        const races = list.filter((item) => item.sessionName === 'Race')
        setSessions(races)
        setSelected((races.find((item) => item.sessionKey === DEFAULT_SESSION) ?? races[0])?.sessionKey ?? null)
      })
      .catch((failure: Error) => setError(failure.message))
  }, [])

  const session = sessions.find((item) => item.sessionKey === selected) ?? null

  return (
    <div className="app">
      {error && (
        <p className="error banner">
          Cannot reach the backend ({error}). Start it with .\scripts\dev.ps1 start
        </p>
      )}
      {!session && !error && <p className="empty">Loading races...</p>}
      {session && <Dashboard key={session.sessionKey} session={session} sessions={sessions} onSelect={setSelected} />}
    </div>
  )
}