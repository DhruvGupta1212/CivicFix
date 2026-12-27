import { Link } from 'react-router-dom'
import RequestState from '../components/RequestState.jsx'
import useCitizenReports from '../hooks/useCitizenReports.js'
import { formatDate } from '../utils/formatDate.js'

function ArrowIcon() {
  return (
    <svg viewBox="0 0 20 20" fill="none" aria-hidden="true">
      <path d="M3.5 10h12m-5-5 5 5-5 5" />
    </svg>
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

function ReportRow({ report, text, language }) {
  const reportId = report.reportId ?? report.id
  const sample = text.dashboard.examples[reportId]
  const date = formatDate(report.updatedAt, language, {
    day: 'numeric',
    month: 'short',
  })

  return (
    <Link className="dashboard-report-row" to={`/reports/${encodeURIComponent(reportId)}`}>
      <span className={`report-type-icon report-type-${report.category}`} aria-hidden="true">
        {text.dashboard.categories[report.category]?.icon}
      </span>
      <div className="dashboard-report-copy">
        <div className="dashboard-report-heading">
          <h3>{sample?.title ?? report.description}</h3>
          <span className="report-id">{reportId}</span>
        </div>
        <p>{sample?.location ?? report.location}</p>
        <span className="report-updated">
          {text.dashboard.updated} {date}
        </span>
      </div>
      <StatusBadge status={report.status} text={text} />
    </Link>
  )
}

function StatIcon({ type }) {
  if (type === 'progress') {
    return (
      <svg viewBox="0 0 24 24" fill="none" aria-hidden="true">
        <circle cx="12" cy="12" r="8.5" />
        <path d="M12 7v5l3 2" />
      </svg>
    )
  }

  if (type === 'resolved') {
    return (
      <svg viewBox="0 0 24 24" fill="none" aria-hidden="true">
        <path d="m5 12.5 4.5 4.5L19 7.5" />
        <circle cx="12" cy="12" r="9" />
      </svg>
    )
  }

  return (
    <svg viewBox="0 0 24 24" fill="none" aria-hidden="true">
      <path d="M5 5h14v14H5zM8.5 9h7m-7 3h7m-7 3h4" />
    </svg>
  )
}

export default function CitizenDashboardPage({
  text,
  language,
  user,
  sessionStatus,
  retrySession,
}) {
  const { reports, status, retry } = useCitizenReports(user, sessionStatus)
  const counts = {
    total: reports.length,
    inProgress: reports.filter((report) => report.status === 'inProgress').length,
    resolved: reports.filter((report) => report.status === 'resolved').length,
  }

  if (status === 'checking' || status === 'loading') {
    return (
      <main className="citizen-page section-wrap">
        <RequestState message={text.dashboard.loading} />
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
          message={text.dashboard.loadError}
          actionLabel={text.session.retry}
          onAction={retry}
        />
      </main>
    )
  }

  const isPreview = status === 'preview'

  return (
    <main className="citizen-page section-wrap">
      {isPreview && (
        <div className="preview-notice" role="note">
          <span className="preview-notice-dot" aria-hidden="true" />
          {text.dashboard.previewNotice}
        </div>
      )}

      <section className="citizen-page-heading">
        <div>
          <span className="eyebrow">{text.dashboard.eyebrow}</span>
          <h1>{text.dashboard.title}</h1>
          <p>{text.dashboard.description}</p>
        </div>
        <Link
          className="button button-primary dashboard-report-action"
          to={user ? '/report' : '/signup'}
        >
          <span>{text.dashboard.reportIssue}</span>
          <ArrowIcon />
        </Link>
      </section>

      <section className="dashboard-stats" aria-label={text.dashboard.summaryLabel}>
        {[
          { key: 'total', icon: 'total', value: counts.total },
          { key: 'inProgress', icon: 'progress', value: counts.inProgress },
          { key: 'resolved', icon: 'resolved', value: counts.resolved },
        ].map((stat) => (
          <article className={`dashboard-stat dashboard-stat-${stat.icon}`} key={stat.key}>
            <span className="dashboard-stat-icon">
              <StatIcon type={stat.icon} />
            </span>
            <div>
              <span className="dashboard-stat-label">{text.dashboard.stats[stat.key]}</span>
              <strong>{stat.value}</strong>
            </div>
          </article>
        ))}
      </section>

      <section className="dashboard-recent">
        <div className="dashboard-section-heading">
          <div>
            <span className="eyebrow">{text.dashboard.activityEyebrow}</span>
            <h2>{text.dashboard.recentTitle}</h2>
          </div>
          <Link className="dashboard-view-all" to="/reports">
            {text.dashboard.viewAll}
            <ArrowIcon />
          </Link>
        </div>

        <div className="dashboard-report-list">
          {reports.length ? (
            reports.slice(0, 3).map((report) => (
              <ReportRow
                key={report.reportId ?? report.id}
                report={report}
                text={text}
                language={language}
              />
            ))
          ) : (
            <div className="reports-empty" role="status">
              <h2>{text.reports.noReportsTitle}</h2>
              <p>{text.reports.noReportsDescription}</p>
              <Link className="text-button" to="/report">
                {text.dashboard.reportIssue}
              </Link>
            </div>
          )}
        </div>
      </section>
    </main>
  )
}
