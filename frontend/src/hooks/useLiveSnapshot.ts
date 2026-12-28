import { useEffect, useState } from 'react'
import type { LiveSnapshot } from '../types'

export type ConnectionStatus = 'connecting' | 'open' | 'closed'

const MOVE_HIGHLIGHT_MS = 4000

/** Connects to the live WebSocket, reconnects automatically and tracks recent position changes. */
export function useLiveSnapshot(sessionKey: number) {
  const [snapshot, setSnapshot] = useState<LiveSnapshot | null>(null)
  const [status, setStatus] = useState<ConnectionStatus>('connecting')
  const [moves, setMoves] = useState<Record<number, number>>({})

  useEffect(() => {
    let socket: WebSocket | null = null
    let retryTimer: number | undefined
    let pingTimer: number | undefined
    let attempt = 0
    let disposed = false
    let previous = new Map<number, number>()

    const connect = () => {
      const scheme = window.location.protocol === 'https:' ? 'wss' : 'ws'
      const ws = new WebSocket(`${scheme}://${window.location.host}/ws/live?session=${sessionKey}`)
      socket = ws

      ws.onopen = () => {
        attempt = 0
        setStatus('open')
        pingTimer = window.setInterval(() => {
          if (ws.readyState === WebSocket.OPEN) ws.send('ping')
        }, 25000)
      }

      ws.onmessage = (event) => {
        const message = JSON.parse(event.data as string) as { type?: string }
        if (message.type !== 'snapshot') return
        const next = message as LiveSnapshot

        const current = new Map<number, number>()
        const changed: Record<number, number> = {}
        for (const entry of next.leaderboard) {
          current.set(entry.driverNumber, entry.position)
          const before = previous.get(entry.driverNumber)
          if (before !== undefined && before !== entry.position) {
            changed[entry.driverNumber] = before - entry.position // positive = gained places
          }
        }
        previous = current

        if (Object.keys(changed).length > 0) {
          setMoves((old) => ({ ...old, ...changed }))
          window.setTimeout(() => {
            setMoves((old) => {
              const copy = { ...old }
              for (const key of Object.keys(changed)) delete copy[Number(key)]
              return copy
            })
          }, MOVE_HIGHLIGHT_MS)
        }
        setSnapshot(next)
      }

      ws.onclose = () => {
        window.clearInterval(pingTimer)
        if (disposed) return
        setStatus('closed')
        attempt += 1
        retryTimer = window.setTimeout(() => {
          setStatus('connecting')
          connect()
        }, Math.min(5000, 500 * 2 ** attempt))
      }
    }

    connect()

    return () => {
      disposed = true
      window.clearTimeout(retryTimer)
      window.clearInterval(pingTimer)
      socket?.close()
    }
  }, [sessionKey])

  return { snapshot, status, moves }
}