import { useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import RequestState from '../components/RequestState.jsx'
import useCitizenReports from '../hooks/useCitizenReports.js'
import { formatDate } from '../utils/formatDate.js'

const filters = ['all', 'received', 'inProgress', 'resolved']

function ReportIcon({ category }) {
  return (
    <span className={`report-type-icon report-type-${category}`} aria-hidden="true">
      {category === 'roads' ? '↗' : category === 'waste' ? '▤' : category === 'light' ? '◉' : '⌁'}
    </span>
  )
}

function StatusBadge({ status, text }) {
  return (
    <span className={`report-status report-status-${status}`}>
      <span className="status-dot" aria-hidden="true" />
      {text.dashboard.statuses[status]}
    </span>
  )
}

export default function ReportsPage({
  text,
  language,
  user,
  sessionStatus,
  retrySession,
}) {
  const [activeFilter, setActiveFilter] = useState('all')
  const [query, setQuery] = useState('')
  const { reports, status, retry } = useCitizenReports(user, sessionStatus)

  const filteredReports = useMemo(() => {
    const normalizedQuery = query.trim().toLocaleLowerCase(language)
    return reports.filter((report) => {
      const matchesStatus = activeFilter === 'all' || report.status === activeFilter
      const reportId = report.reportId ?? report.id
      const sample = text.dashboard.examples[reportId]
      const searchableText = `${reportId} ${sample?.title ?? ''} ${report.description} ${report.location}`
        .toLocaleLowerCase(language)
      return matchesStatus && searchableText.includes(normalizedQuery)
    })
  }, [activeFilter, language, query, reports, text])

  if (status === 'checking' || status === 'loading') {
    return (
      <main className="citizen-page section-wrap">
        <RequestState message={text.reports.loading} />
      </main>
    )
  }

  if (status === 'sessionUnavailable') {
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

  if (status === 'error') {
    return (
      <main className="citizen-page section-wrap">
        <RequestState
          message={text.reports.loadError}
          actionLabel={text.session.retry}
          onAction={retry}
        />
      </main>
    )
  }

  const isPreview = status === 'preview'

  return (
    <main className="citizen-page section-wrap reports-page">
      {isPreview && (
        <div className="preview-notice" role="note">
          <span className="preview-notice-dot" aria-hidden="true" />
          {text.dashboard.previewNotice}
        </div>
      )}

      <section className="citizen-page-heading reports-page-heading">
        <div>
          <span className="eyebrow">{text.reports.eyebrow}</span>
          <h1>{text.reports.title}</h1>
          <p>{text.reports.description}</p>
        </div>
        <Link
          className="button button-primary dashboard-report-action"
          to={user ? '/report' : '/signup'}
        >
          <span>{text.dashboard.reportIssue}</span>
          <svg viewBox="0 0 20 20" fill="none" aria-hidden="true">
            <path d="M3.5 10h12m-5-5 5 5-5 5" />
          </svg>
        </Link>
      </section>

      <section className="reports-panel" aria-label={text.reports.listLabel}>
        <div className="reports-tools">
          <label className="reports-search">
            <svg viewBox="0 0 24 24" fill="none" aria-hidden="true">
              <circle cx="10.8" cy="10.8" r="6.8" />
              <path d="m16 16 4.5 4.5" />
            </svg>
            <span className="visually-hidden">{text.reports.searchLabel}</span>
            <input
              type="search"
              value={query}
              onChange={(event) => setQuery(event.target.value)}
              placeholder={text.reports.searchPlaceholder}
            />
          </label>
          <span className="reports-count">
            {text.reports.count(filteredReports.length)}
          </span>
        </div>

        <div className="reports-filters" role="group" aria-label={text.reports.filterLabel}>
          {filters.map((filter) => (
            <button
              className={`reports-filter${activeFilter === filter ? ' is-active' : ''}`}
              type="button"
              key={filter}
              onClick={() => setActiveFilter(filter)}
              aria-pressed={activeFilter === filter}
            >
              {text.reports.filters[filter]}
              <span>
                {filter === 'all'
                  ? reports.length
                  : reports.filter((report) => report.status === filter).length}
              </span>
            </button>
          ))}
        </div>

        {filteredReports.length ? (
          <div className="reports-list">
            {filteredReports.map((report) => {
              const reportId = report.reportId ?? report.id
              const sample = text.dashboard.examples[reportId]
              const date = formatDate(report.updatedAt, language, {
                day: 'numeric',
                month: 'short',
                year: 'numeric',
              })

              return (
                <Link
                  className="report-list-card"
                  key={reportId}
                  to={`/reports/${encodeURIComponent(reportId)}`}
                >
                  <ReportIcon category={report.category} />
                  <div className="report-list-main">
                    <div className="report-list-title">
                      <h2>{sample?.title ?? report.description}</h2>
                      <span className="report-id">{reportId}</span>
                    </div>
                    <p className="report-list-location">
                      <svg viewBox="0 0 20 20" fill="none" aria-hidden="true">
                        <path d="M16 8.5c0 4.1-6 9-6 9s-6-4.9-6-9a6 6 0 1 1 12 0Z" />
                        <circle cx="10" cy="8.5" r="2" />
                      </svg>
                      {sample?.location ?? report.location}
                    </p>
                    <div className="report-list-meta">
                      <StatusBadge status={report.status} text={text} />
                      <span>{text.reports.updated} {date}</span>
                    </div>
                  </div>
                </Link>
              )
            })}
          </div>
        ) : (
          <div className="reports-empty" role="status">
            <span className="reports-empty-icon" aria-hidden="true">
              <svg viewBox="0 0 32 32" fill="none">
                <path d="M7 6.5h18v20H7zM11 12h10m-10 5h10m-10 5h6" />
              </svg>
            </span>
            <h2>
              {!isPreview && reports.length === 0
                ? text.reports.noReportsTitle
                : text.reports.emptyTitle}
            </h2>
            <p>
              {!isPreview && reports.length === 0
                ? text.reports.noReportsDescription
                : text.reports.emptyDescription}
            </p>
            {!isPreview && reports.length === 0 && (
              <Link className="text-button" to="/report">
                {text.dashboard.reportIssue}
              </Link>
            )}
            {query && (
              <button className="text-button" type="button" onClick={() => setQuery('')}>
                {text.reports.clearSearch}
              </button>
            )}
          </div>
        )}
      </section>
    </main>
  )
}
