import { useCallback, useEffect, useState } from 'react'
import { getPublicMapReports } from '../services/api.js'

export default function usePublicMapReports(bounds) {
  const [reloadVersion, setReloadVersion] = useState(0)
  const [result, setResult] = useState(null)

  useEffect(() => {
    if (!bounds) {
      return undefined
    }

    let active = true
    const timeoutId = window.setTimeout(() => {
      getPublicMapReports(bounds)
        .then(({ reports, truncated }) => {
          if (active) {
            setResult({ bounds, status: 'ready', reports, truncated })
          }
        })
        .catch(() => {
          if (active) {
            setResult({ bounds, status: 'error', reports: [], truncated: false })
          }
        })
    }, 200)

    return () => {
      active = false
      window.clearTimeout(timeoutId)
    }
  }, [bounds, reloadVersion])

  const retry = useCallback(() => {
    setReloadVersion((version) => version + 1)
  }, [])

  if (!bounds || !result || result.bounds !== bounds) {
    return { status: 'loading', reports: [], truncated: false, retry }
  }

  return { ...result, retry }
}
