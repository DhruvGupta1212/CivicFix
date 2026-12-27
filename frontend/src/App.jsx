import { useCallback, useContext, useEffect, useState, createContext } from 'react'
import { Link, Navigate, Route, Routes, useLocation, useNavigate } from 'react-router-dom'
import { messages } from './i18n.js'
import CitizenDashboardPage from './pages/CitizenDashboardPage.jsx'
import AdminDashboardPage from './pages/AdminDashboardPage.jsx'
import AdminReportDetailsPage from './pages/AdminReportDetailsPage.jsx'
import AdminReportsPage from './pages/AdminReportsPage.jsx'
import HomePage from './pages/HomePage.jsx'
import MapPage from './pages/MapPage.jsx'
import PhoneAuthPage from './pages/PhoneAuthPage.jsx'
import ReportPage from './pages/ReportPage.jsx'
import ReportDetailsPage from './pages/ReportDetailsPage.jsx'
import ReportsPage from './pages/ReportsPage.jsx'
import RequestState from './components/RequestState.jsx'
import { getCurrentSession, logout } from './services/api.js'
import './App.css'

const LanguageContext = createContext(null)

function getSavedLanguage() {
  return window.localStorage.getItem('civicfix-language') === 'hi' ? 'hi' : 'en'
}

function BrandMark() {
  return (
    <span className="brand-mark" aria-hidden="true">
      <svg viewBox="0 0 32 32" fill="none">
        <path d="M16 3 28 9.5v13L16 29 4 22.5v-13L16 3Z" />
        <path d="m10.5 16.5 3.5 3.5 8-8" />
      </svg>
    </span>
  )
}

function ProfileMenu({
  user,
  text,
  onLogout,
  isLoggingOut,
  logoutError,
}) {
  const maskedPhoneNumber = `${user.phoneNumber.slice(0, 3)} ••••• ${user.phoneNumber.slice(-4)}`
  const preferredLanguage = user.preferredLanguage === 'hi' ? 'हिन्दी' : 'English'

  return (
    <details className="profile-menu">
      <summary className="profile-trigger">
        <span className="profile-avatar" aria-hidden="true">
          <svg viewBox="0 0 20 20" fill="none">
            <circle cx="10" cy="7" r="3" />
            <path d="M4.5 17c.4-3 2.4-4.5 5.5-4.5s5.1 1.5 5.5 4.5" />
          </svg>
        </span>
        <span className="profile-trigger-label">{text.profile}</span>
        <svg className="profile-chevron" viewBox="0 0 16 16" fill="none" aria-hidden="true">
          <path d="m4 6 4 4 4-4" />
        </svg>
      </summary>
      <div className="profile-popover">
        <p className="profile-popover-title">{text.profile}</p>
        <dl className="profile-info">
          <div>
            <dt>{text.auth.phoneLabel}</dt>
            <dd>{maskedPhoneNumber}</dd>
          </div>
          <div>
            <dt>{text.auth.languageLabel}</dt>
            <dd>{preferredLanguage}</dd>
          </div>
        </dl>
        {logoutError && (
          <p className="profile-logout-error" role="alert">
            {text.logoutError}
          </p>
        )}
        <button
          className="profile-logout-button"
          type="button"
          onClick={onLogout}
          disabled={isLoggingOut}
        >
          {isLoggingOut ? text.loggingOut : text.logout}
        </button>
      </div>
    </details>
  )
}

function Header({ text, user, onLogout, isLoggingOut, logoutError }) {
  const { language, setLanguage } = useContext(LanguageContext)
  const isAdmin = user?.role === 'ADMIN' || user?.role === 'STAFF'
  const dashboardPath = isAdmin ? '/admin' : '/dashboard'
  const reportsPath = isAdmin ? '/admin/reports' : '/reports'
  const dashboardLabel = isAdmin ? text.admin.title : text.dashboardNav
  const reportsLabel = isAdmin ? text.admin.queue : text.reportsNav

  function changeLanguage(event) {
    setLanguage(event.currentTarget.value)
  }

  return (
    <header className="site-header">
      <Link className="brand" to="/" aria-label="CivicFix home">
        <BrandMark />
        <span>
          Civic<span className="brand-accent">Fix</span>
        </span>
      </Link>

      <nav className="header-actions" aria-label="Account navigation">
        <div className="header-primary">
          <Link
            className="dashboard-nav-link"
            to={dashboardPath}
            aria-label={dashboardLabel}
          >
            <svg viewBox="0 0 20 20" fill="none" aria-hidden="true">
              <path d="m3 9 7-6 7 6v8H4V9m4 8v-5h4v5" />
            </svg>
            <span>{dashboardLabel}</span>
          </Link>
          <Link
            className="dashboard-nav-link"
            to={reportsPath}
            aria-label={reportsLabel}
          >
            <svg viewBox="0 0 20 20" fill="none" aria-hidden="true">
              <path d="M5 4h11v13H5zM8 8h5m-5 3h5m-5 3h3" />
            </svg>
            <span>{reportsLabel}</span>
          </Link>
          <Link className="dashboard-nav-link" to="/map" aria-label={text.mapNav}>
            <svg viewBox="0 0 20 20" fill="none" aria-hidden="true">
              <path d="m3 5 5-2 5 2 4-2v12l-4 2-5-2-5 2V5Z" />
              <path d="M8 3v12m5-10v12" />
            </svg>
            <span>{text.mapNav}</span>
          </Link>
        </div>
        {user ? (
          <Link className="header-link" to="/report">
            {text.reportNav}
          </Link>
        ) : (
          <>
            <Link className="header-link" to="/login">
              {text.signIn}
            </Link>
            <Link className="header-signup" to="/signup">
              {text.signUp}
            </Link>
          </>
        )}
        <label className="language-picker">
          <span>{text.language}</span>
          <select
            aria-label={text.language}
            value={language}
            onChange={changeLanguage}
          >
            <option value="en" lang="en">
              English
            </option>
            <option value="hi" lang="hi">
              हिन्दी
            </option>
          </select>
        </label>
        {user && (
          <ProfileMenu
            user={user}
            text={text}
            onLogout={onLogout}
            isLoggingOut={isLoggingOut}
            logoutError={logoutError}
          />
        )}
      </nav>
    </header>
  )
}

function AdminRoute({ sessionStatus, user, retrySession, text, children }) {
  if (sessionStatus === 'checking') {
    return (
      <main className="citizen-page section-wrap">
        <RequestState message={text.session.checking} />
      </main>
    )
  }

  if (sessionStatus === 'unavailable') {
    return (
      <main className="citizen-page section-wrap">
        <RequestState
          message={text.session.unavailable}
          actionLabel={text.session.retry}
          onAction={retrySession}
        />
      </main>
    )
  }

  if (!user) {
    return <Navigate to="/login" replace />
  }

  if (user.role !== 'ADMIN' && user.role !== 'STAFF') {
    return <Navigate to="/dashboard" replace />
  }

  return children
}

function ProtectedRoute({ status, user, retry, text }) {
  const location = useLocation()

  if (status === 'checking') {
    return (
      <section className="account-page section-wrap" role="status">
        <div className="account-card">
          <p>{text.session.checking}</p>
        </div>
      </section>
    )
  }

  if (status === 'unavailable') {
    return (
      <section className="account-page section-wrap">
        <div className="account-card">
          <p className="form-error" role="alert">
            {text.session.unavailable}
          </p>
          <button className="button button-primary form-submit" onClick={retry}>
            {text.session.retry}
          </button>
        </div>
      </section>
    )
  }

  if (!user) {
    return <Navigate to="/login" state={{ from: location }} replace />
  }

  return <ReportPage text={text} />
}

export default function App() {
  const navigate = useNavigate()
  const [language, setLanguageState] = useState(getSavedLanguage)
  const [user, setUser] = useState(null)
  const [sessionStatus, setSessionStatus] = useState('checking')
  const [isLoggingOut, setIsLoggingOut] = useState(false)
  const [logoutError, setLogoutError] = useState(false)
  const text = messages[language]

  const setLanguage = useCallback((nextLanguage) => {
    window.localStorage.setItem('civicfix-language', nextLanguage)
    setLanguageState(nextLanguage)
  }, [])

  const refreshSession = useCallback(async () => {
    try {
      const currentUser = await getCurrentSession()
      setUser(currentUser)
      setSessionStatus(currentUser ? 'authenticated' : 'anonymous')
    } catch {
      setUser(null)
      setSessionStatus('unavailable')
    }
  }, [])

  useEffect(() => {
    let active = true

    getCurrentSession()
      .then((currentUser) => {
        if (!active) {
          return
        }

        setUser(currentUser)
        setSessionStatus(currentUser ? 'authenticated' : 'anonymous')
      })
      .catch(() => {
        if (!active) {
          return
        }

        setUser(null)
        setSessionStatus('unavailable')
      })

    return () => {
      active = false
    }
  }, [])

  function handleAuthenticated(authenticatedUser) {
    setUser(authenticatedUser)
    setSessionStatus('authenticated')
    setLogoutError(false)
  }

  async function handleLogout() {
    setIsLoggingOut(true)
    setLogoutError(false)

    try {
      await logout()
      setUser(null)
      setSessionStatus('anonymous')
      navigate('/', { replace: true })
    } catch {
      setLogoutError(true)
    } finally {
      setIsLoggingOut(false)
    }
  }

  function retrySession() {
    setSessionStatus('checking')
    refreshSession()
  }

  return (
    <LanguageContext.Provider value={{ language, setLanguage }}>
      <div className="site-shell" lang={language}>
        <Header
          text={text}
          user={user}
          onLogout={handleLogout}
          isLoggingOut={isLoggingOut}
          logoutError={logoutError}
        />
        <Routes>
          <Route path="/" element={<HomePage text={text} />} />
          <Route
            path="/dashboard"
            element={user?.role === 'ADMIN' || user?.role === 'STAFF'
              ? <Navigate to="/admin" replace />
              : (
              <CitizenDashboardPage
                text={text}
                language={language}
                user={user}
                sessionStatus={sessionStatus}
                retrySession={retrySession}
              />
              )}
          />
          <Route
            path="/reports"
            element={
              <ReportsPage
                text={text}
                language={language}
                user={user}
                sessionStatus={sessionStatus}
                retrySession={retrySession}
              />
            }
          />
          <Route
            path="/reports/:reportId"
            element={
              <ReportDetailsPage
                text={text}
                language={language}
                user={user}
                sessionStatus={sessionStatus}
                retrySession={retrySession}
              />
            }
          />
          <Route path="/map" element={<MapPage text={text} />} />
          <Route
            path="/admin"
            element={
              <AdminRoute
                sessionStatus={sessionStatus}
                user={user}
                retrySession={retrySession}
                text={text}
              >
                <AdminDashboardPage text={text} language={language} />
              </AdminRoute>
            }
          />
          <Route
            path="/admin/reports"
            element={
              <AdminRoute
                sessionStatus={sessionStatus}
                user={user}
                retrySession={retrySession}
                text={text}
              >
                <AdminReportsPage text={text} language={language} />
              </AdminRoute>
            }
          />
          <Route
            path="/admin/reports/:reportId"
            element={
              <AdminRoute
                sessionStatus={sessionStatus}
                user={user}
                retrySession={retrySession}
                text={text}
              >
                <AdminReportDetailsPage text={text} />
              </AdminRoute>
            }
          />
          <Route
            path="/signup"
            element={
              <PhoneAuthPage
                mode="signup"
                text={text}
                language={language}
                onLanguageChange={setLanguage}
                onAuthenticated={handleAuthenticated}
              />
            }
          />
          <Route
            path="/login"
            element={
              <PhoneAuthPage
                mode="login"
                text={text}
                language={language}
                onLanguageChange={setLanguage}
                onAuthenticated={handleAuthenticated}
              />
            }
          />
          <Route
            path="/report"
            element={
              <ProtectedRoute
                status={sessionStatus}
                user={user}
                retry={retrySession}
                text={text}
              />
            }
          />
          <Route
            path="/report-preview"
            element={<ReportPage text={text} previewOnly />}
          />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Routes>
      </div>
    </LanguageContext.Provider>
  )
}
