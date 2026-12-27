import { useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import RequestState from '../components/RequestState.jsx'
import useAdminReports from '../hooks/useAdminReports.js'
import { formatDate } from '../utils/formatDate.js'

const filters = ['all', 'received', 'inProgress', 'resolved']

function StatusBadge({ status, text }) {
  return (
    <span className={`report-status report-status-${status}`}>
      <span className="status-dot" aria-hidden="true" />
      {text.dashboard.statuses[status]}
    </span>
  )
}

export default function AdminReportsPage({ text, language }) {
  const [activeFilter, setActiveFilter] = useState('all')
  const [query, setQuery] = useState('')
  const { reports, status, retry } = useAdminReports()

  const filteredReports = useMemo(() => {
    const searchTerm = query.trim().toLocaleLowerCase(language)
    return reports.filter((report) => {
      const matchesStatus = activeFilter === 'all' || report.status === activeFilter
      const category = text.dashboard.categories[report.category]?.label ?? report.category
      const searchableText = [
        report.reportId,
        report.description,
        report.location,
        report.citizenPhoneNumber,
        category,
      ].join(' ').toLocaleLowerCase(language)
      return matchesStatus && searchableText.includes(searchTerm)
    })
  }, [activeFilter, language, query, reports, text])

  if (status === 'loading') {
    return (
      <main className="citizen-page section-wrap">
        <RequestState message={text.admin.loading} />
      </main>
    )
  }

  if (status === 'error') {
    return (
      <main className="citizen-page section-wrap">
        <RequestState
          message={text.admin.loadError}
          actionLabel={text.session.retry}
          onAction={retry}
        />
      </main>
    )
  }

  return (
    <main className="citizen-page section-wrap admin-page">
      <div className="admin-page-switch" aria-label={text.admin.eyebrow}>
        <Link to="/admin">{text.admin.title}</Link>
        <span aria-hidden="true">/</span>
        <span>{text.admin.queue}</span>
      </div>

      <section className="citizen-page-heading admin-queue-heading">
        <div>
          <span className="eyebrow">{text.admin.eyebrow}</span>
          <h1>{text.admin.queue}</h1>
          <p>{text.admin.queueDescription}</p>
        </div>
        <span className="map-result-count">{text.reports.count(filteredReports.length)}</span>
      </section>

      <section className="reports-panel admin-reports-panel" aria-label={text.admin.queue}>
        <div className="reports-tools">
          <label className="reports-search">
            <svg viewBox="0 0 24 24" fill="none" aria-hidden="true">
              <circle cx="10.8" cy="10.8" r="6.8" />
              <path d="m16 16 4.5 4.5" />
            </svg>
            <span className="visually-hidden">{text.admin.searchLabel}</span>
            <input
              type="search"
              value={query}
              onChange={(event) => setQuery(event.target.value)}
              placeholder={text.admin.searchPlaceholder}
            />
          </label>
          <span className="reports-count">{text.reports.count(filteredReports.length)}</span>
        </div>

        <div className="reports-filters" role="group" aria-label={text.admin.filterLabel}>
          {filters.map((filter) => (
            <button
              className={`reports-filter${activeFilter === filter ? ' is-active' : ''}`}
              type="button"
              key={filter}
              onClick={() => setActiveFilter(filter)}
              aria-pressed={activeFilter === filter}
            >
              {text.admin.filters[filter]}
              <span>
                {filter === 'all'
                  ? reports.length
                  : reports.filter((report) => report.status === filter).length}
              </span>
            </button>
          ))}
        </div>

        {filteredReports.length ? (
          <div className="admin-reports-list">
            {filteredReports.map((report) => (
              <article className="admin-report-card" key={report.reportId}>
                <div className={`report-type-icon report-type-${report.category}`} aria-hidden="true">
                  {text.dashboard.categories[report.category]?.icon}
                </div>
                <div className="admin-report-card-copy">
                  <div className="report-list-title">
                    <h2>{report.description}</h2>
                    <span className="report-id">{report.reportId}</span>
                  </div>
                  <p>{report.location}</p>
                  <p className="admin-reporter">
                    {text.admin.reporter}: {report.citizenPhoneNumber}
                  </p>
                  <div className="admin-report-card-meta">
                    <StatusBadge status={report.status} text={text} />
                    <span>
                      {text.admin.updated}{' '}
                      {formatDate(report.updatedAt, language, { day: 'numeric', month: 'short' })}
                    </span>
                  </div>
                </div>
                <Link
                  className="button admin-review-button"
                  to={`/admin/reports/${encodeURIComponent(report.reportId)}`}
                >
                  {text.admin.review}
                  <svg viewBox="0 0 20 20" fill="none" aria-hidden="true">
                    <path d="M3.5 10h12m-5-5 5 5-5 5" />
                  </svg>
                </Link>
              </article>
            ))}
          </div>
        ) : (
          <div className="reports-empty" role="status">
            <h2>{reports.length ? text.admin.emptyTitle : text.admin.noReportsTitle}</h2>
            <p>{reports.length ? text.admin.emptyDescription : text.admin.noReportsDescription}</p>
          </div>
        )}
      </section>
    </main>
  )
}
