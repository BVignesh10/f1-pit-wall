import { useEffect, useState } from 'react'
import { getDrivers, getSessions, getStints } from './api'
import { Header } from './components/Header'
import { LapTimeChart } from './components/LapTimeChart'
import { Leaderboard } from './components/Leaderboard'
import { ReplayPanel } from './components/ReplayPanel'
import { StatCards } from './components/StatCards'
import { TyreStrategy } from './components/TyreStrategy'
import { WeatherCard } from './components/WeatherCard'
import { useLiveSnapshot } from './hooks/useLiveSnapshot'
import type { DriverInfo, SessionInfo, StintInfo } from './types'

const DEFAULT_SESSION = 9912

interface DashboardProps {
  session: SessionInfo
  sessions: SessionInfo[]
  onSelect: (sessionKey: number) => void
}

function Dashboard({ session, sessions, onSelect }: DashboardProps) {
  const { snapshot, status, moves } = useLiveSnapshot(session.sessionKey)
  const [drivers, setDrivers] = useState<Map<number, DriverInfo>>(new Map())
  const [stints, setStints] = useState<StintInfo[]>([])

  useEffect(() => {
    getDrivers(session.sessionKey)
      .then((list) => setDrivers(new Map(list.map((driver) => [driver.driverNumber, driver]))))
      .catch(() => setDrivers(new Map()))
    getStints(session.sessionKey)
      .then(setStints)
      .catch(() => setStints([]))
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
      <div className="stack">
        <Leaderboard entries={entries} drivers={drivers} moves={moves} />
        <LapTimeChart sessionKey={session.sessionKey} entries={entries} drivers={drivers} stints={stints} />
        <TyreStrategy stints={stints} entries={entries} drivers={drivers} />
      </div>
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