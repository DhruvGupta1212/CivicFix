import { Link } from 'react-router-dom'
import RequestState from '../components/RequestState.jsx'
import useAdminReports from '../hooks/useAdminReports.js'
import { formatDate } from '../utils/formatDate.js'

function StatusBadge({ status, text }) {
  return (
    <span className={`report-status report-status-${status}`}>
      <span className="status-dot" aria-hidden="true" />
      {text.dashboard.statuses[status]}
    </span>
  )
}

export default function AdminDashboardPage({ text, language }) {
  const { reports, status, retry } = useAdminReports()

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

  const counts = {
    total: reports.length,
    received: reports.filter((report) => report.status === 'received').length,
    inProgress: reports.filter((report) => report.status === 'inProgress').length,
    resolved: reports.filter((report) => report.status === 'resolved').length,
  }
  const needsAttention = reports.filter((report) => report.status !== 'resolved')

  return (
    <main className="citizen-page section-wrap admin-page">
      <section className="citizen-page-heading">
        <div>
          <span className="eyebrow">{text.admin.eyebrow}</span>
          <h1>{text.admin.title}</h1>
          <p>{text.admin.description}</p>
        </div>
        <Link className="button button-primary dashboard-report-action" to="/admin/reports">
          <span>{text.admin.queue}</span>
          <svg viewBox="0 0 20 20" fill="none" aria-hidden="true">
            <path d="M3.5 10h12m-5-5 5 5-5 5" />
          </svg>
        </Link>
      </section>

      <section className="dashboard-stats admin-stats" aria-label={text.admin.summaryLabel}>
        {['total', 'received', 'inProgress', 'resolved'].map((key) => (
          <article className={`dashboard-stat admin-stat-${key}`} key={key}>
            <span className="dashboard-stat-icon">
              <span aria-hidden="true">
                {key === 'total' ? '▤' : key === 'received' ? '!' : key === 'inProgress' ? '◷' : '✓'}
              </span>
            </span>
            <div>
              <span className="dashboard-stat-label">{text.admin.stats[key]}</span>
              <strong>{counts[key]}</strong>
            </div>
          </article>
        ))}
      </section>

      <section className="admin-queue-preview">
        <div className="dashboard-section-heading">
          <div>
            <span className="eyebrow">{text.admin.eyebrow}</span>
            <h2>{text.admin.queueTitle}</h2>
          </div>
          <Link className="dashboard-view-all" to="/admin/reports">
            {text.admin.allReports}
            <svg viewBox="0 0 20 20" fill="none" aria-hidden="true">
              <path d="M3.5 10h12m-5-5 5 5-5 5" />
            </svg>
          </Link>
        </div>

        <div className="admin-queue-list">
          {needsAttention.length ? (
            needsAttention.slice(0, 3).map((report) => (
              <article className="admin-queue-row" key={report.reportId}>
                <div className={`report-type-icon report-type-${report.category}`} aria-hidden="true">
                  {text.dashboard.categories[report.category]?.icon}
                </div>
                <div className="admin-queue-copy">
                  <span className="report-id">{report.reportId}</span>
                  <h3>{report.description}</h3>
                  <p>{report.location}</p>
                </div>
                <StatusBadge status={report.status} text={text} />
                <Link
                  className="admin-review-link"
                  to={`/admin/reports/${encodeURIComponent(report.reportId)}`}
                  aria-label={`${text.admin.review}: ${report.reportId}`}
                >
                  {text.admin.review}
                  <span>
                    {formatDate(report.updatedAt, language, { day: 'numeric', month: 'short' })}
                  </span>
                </Link>
              </article>
            ))
          ) : (
            <div className="reports-empty" role="status">
              <h2>{text.admin.noAttentionTitle}</h2>
              <p>{text.admin.noAttentionDescription}</p>
            </div>
          )}
        </div>
      </section>

      <div className="admin-page-switch">
        <Link to="/admin/reports">{text.admin.queue}</Link>
        <Link to="/map">{text.map.map}</Link>
      </div>
    </main>
  )
}
