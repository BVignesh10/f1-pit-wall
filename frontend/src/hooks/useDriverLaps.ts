import { useEffect, useRef, useState } from 'react'
import { getLaps } from '../api'
import type { LapPoint } from '../types'

/** Loads the lap times of the requested drivers once and caches them. */
export function useDriverLaps(sessionKey: number, driverNumbers: number[]) {
  const [laps, setLaps] = useState<Record<number, LapPoint[]>>({})
  const requested = useRef(new Set<number>())
  const key = driverNumbers.join(',')

  useEffect(() => {
    const numbers = key === '' ? [] : key.split(',').map(Number)
    for (const driverNumber of numbers) {
      if (requested.current.has(driverNumber)) continue
      requested.current.add(driverNumber)
      getLaps(sessionKey, driverNumber)
        .then((page) => setLaps((old) => ({ ...old, [driverNumber]: page.content })))
        .catch(() => requested.current.delete(driverNumber))
    }
  }, [sessionKey, key])

  return laps
}