import { useCallback, useEffect, useState } from 'react'
import { getAdminReports } from '../services/api.js'

export default function useAdminReports() {
  const [reloadVersion, setReloadVersion] = useState(0)
  const [result, setResult] = useState(null)

  useEffect(() => {
    let active = true

    getAdminReports()
      .then((reports) => {
        if (active) {
          setResult({ status: 'ready', reports, reloadVersion })
        }
      })
      .catch(() => {
        if (active) {
          setResult({ status: 'error', reports: [], reloadVersion })
        }
      })

    return () => {
      active = false
    }
  }, [reloadVersion])

  const retry = useCallback(() => {
    setReloadVersion((version) => version + 1)
  }, [])

  if (!result || result.reloadVersion !== reloadVersion) {
    return { status: 'loading', reports: [], retry }
  }

  return { ...result, retry }
}
