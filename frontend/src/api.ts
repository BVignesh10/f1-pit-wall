import type { DriverInfo, LapPoint, PageResponse, ReplayStatus, SessionInfo, StintInfo } from './types'

async function request<T>(url: string, init?: RequestInit): Promise<T> {
  const response = await fetch(url, init)
  if (!response.ok) {
    let message = `${response.status} ${response.statusText}`
    if (response.status === 409) {
      message = 'A replay is already running. Stop it first.'
    } else {
      try {
        const body = (await response.json()) as { detail?: string }
        if (body.detail) message = body.detail
      } catch {
        // the response had no JSON body
      }
    }
    throw new Error(message)
  }
  return (await response.json()) as T
}

export const getSessions = () => request<SessionInfo[]>('/api/sessions')

export const getDrivers = (sessionKey: number) =>
  request<DriverInfo[]>(`/api/sessions/${sessionKey}/drivers`)

export const getLaps = (sessionKey: number, driverNumber: number) =>
  request<PageResponse<LapPoint>>(`/api/sessions/${sessionKey}/drivers/${driverNumber}/laps?size=100`)

export const getStints = (sessionKey: number) => request<StintInfo[]>(`/api/sessions/${sessionKey}/stints`)

export const startReplay = (sessionKey: number, speed: number) =>
  request<ReplayStatus>(`/api/replay/sessions/${sessionKey}/start?speed=${speed}`, { method: 'POST' })

export const stopReplay = () => request<ReplayStatus>('/api/replay/stop', { method: 'POST' })