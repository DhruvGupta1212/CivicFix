import { useCallback, useEffect, useState } from 'react'
import { sampleReports } from '../data/sampleReports.js'
import { getMyReports } from '../services/api.js'

export default function useCitizenReports(user, sessionStatus) {
  const [reloadVersion, setReloadVersion] = useState(0)
  const [result, setResult] = useState({
    status: 'loading',
    reports: [],
    userId: null,
    reloadVersion: -1,
  })

  useEffect(() => {
    if (sessionStatus !== 'authenticated' || !user) {
      return undefined
    }

    let active = true

    getMyReports()
      .then((reports) => {
        if (active) {
          setResult({
            status: 'ready',
            reports,
            userId: user.id,
            reloadVersion,
          })
        }
      })
      .catch(() => {
        if (active) {
          setResult({
            status: 'error',
            reports: [],
            userId: user.id,
            reloadVersion,
          })
        }
      })

    return () => {
      active = false
    }
  }, [reloadVersion, sessionStatus, user])

  const retry = useCallback(() => {
    setReloadVersion((version) => version + 1)
  }, [])

  if (sessionStatus === 'checking') {
    return { status: 'checking', reports: [], retry }
  }

  if (sessionStatus === 'unavailable') {
    return { status: 'sessionUnavailable', reports: [], retry }
  }

  if (!user) {
    return { status: 'preview', reports: sampleReports, retry }
  }

  if (result.userId !== user.id || result.reloadVersion !== reloadVersion) {
    return { status: 'loading', reports: [], retry }
  }

  return { ...result, retry }
}
