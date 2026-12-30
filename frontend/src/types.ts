export interface SessionInfo {
  sessionKey: number
  meetingKey: number
  sessionName: string
  circuitShortName: string | null
  countryName: string | null
  location: string | null
  year: number
  dateStart: string | null
  dateEnd: string | null
}

export interface DriverInfo {
  driverNumber: number
  nameAcronym: string | null
  fullName: string | null
  teamName: string | null
  teamColour: string | null
}

export interface LeaderboardEntry {
  position: number
  driverNumber: number
  nameAcronym: string | null
  teamName: string | null
  lapsCompleted: number
  gapToLeaderSeconds: number | null
  lapsBehind: number
  lastLapTime: number | null
  bestLapTime: number | null
  pitStops: number
  lastPitLap: number | null
}

export interface LiveWeather {
  recordedAt: string
  airTemperature: number | null
  trackTemperature: number | null
  humidity: number | null
  pressure: number | null
  windSpeed: number | null
  windDirection: number | null
  rainfall: number | null
}

export type ReplayState = 'IDLE' | 'RUNNING' | 'FINISHED' | 'STOPPED' | 'FAILED'

export interface ReplayStatus {
  state: ReplayState
  sessionKey: number | null
  speed: number | null
  totalEvents: number
  publishedEvents: number
  simulatedTime: string | null
}

export interface LiveSnapshot {
  type: 'snapshot'
  sessionKey: number
  replay: ReplayStatus | null
  leaderboard: LeaderboardEntry[]
  weather: LiveWeather | null
}
export interface LapPoint {
  driverNumber: number
  lapNumber: number
  lapDuration: number | null
  pitOutLap: boolean | null
}

export interface PageResponse<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}

export interface StintInfo {
  driverNumber: number
  stintNumber: number
  compound: string | null
  lapStart: number | null
  lapEnd: number | null
  tyreAgeAtStart: number | null
}