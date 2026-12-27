import { useEffect, useState } from 'react'
import { Link, Navigate, useParams } from 'react-router-dom'
import NeighborhoodMap from '../components/NeighborhoodMap.jsx'
import RequestState from '../components/RequestState.jsx'
import { sampleReports } from '../data/sampleReports.js'
import { ApiError, getReport } from '../services/api.js'
import { formatDate } from '../utils/formatDate.js'

function StatusBadge({ status, text }) {
  return (
    <span className={`report-status report-status-${status}`}>
      <span className="status-dot" aria-hidden="true" />
      {text.dashboard.statuses[status]}
    </span>
  )
}

export default function ReportDetailsPage({
  text,
  language,
  user,
  sessionStatus,
  retrySession,
}) {
  const { reportId } = useParams()
  const [loadedReport, setLoadedReport] = useState(null)
  const [reloadVersion, setReloadVersion] = useState(0)

  useEffect(() => {
    if (sessionStatus !== 'authenticated' || !user) {
      return undefined
    }

    let active = true

    getReport(reportId)
      .then((report) => {
        if (active) {
          setLoadedReport({
            status: 'ready',
            report,
            reportId,
            userId: user.id,
            reloadVersion,
          })
        }
      })
      .catch((error) => {
        if (active) {
          setLoadedReport({
            status: error instanceof ApiError && error.status === 404
              ? 'notFound'
              : 'error',
            reportId,
            userId: user.id,
            reloadVersion,
          })
        }
      })

    return () => {
      active = false
    }
  }, [reloadVersion, reportId, sessionStatus, user])

  const isLoadedReportCurrent = loadedReport?.reportId === reportId
    && loadedReport.userId === user?.id
    && loadedReport.reloadVersion === reloadVersion
  const requestState = sessionStatus === 'checking'
    ? 'checking'
    : sessionStatus === 'unavailable'
      ? 'sessionUnavailable'
      : !user
        ? 'preview'
        : isLoadedReportCurrent
          ? loadedReport.status
          : 'loading'
  const apiReport = isLoadedReportCurrent ? loadedReport.report : null

  if (requestState === 'checking' || requestState === 'loading') {
    return (
      <main className="citizen-page section-wrap">
        <RequestState message={text.reportDetails.loading} />
      </main>
    )
  }

  if (requestState === 'sessionUnavailable') {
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

  if (requestState === 'error') {
    return (
      <main className="citizen-page section-wrap">
        <RequestState
          message={text.reportDetails.loadError}
          actionLabel={text.session.retry}
          onAction={() => setReloadVersion((version) => version + 1)}
        />
      </main>
    )
  }

  const isPreview = requestState === 'preview'
  const previewReport = isPreview
    ? sampleReports.find((item) => item.id === reportId)
    : null

  if (isPreview && !previewReport) {
    return <Navigate to="/reports" replace />
  }

  if (requestState === 'notFound') {
    return (
      <main className="citizen-page section-wrap">
        <Link className="back-link" to="/reports">
          {text.reportDetails.back}
        </Link>
        <RequestState
          title={text.reportDetails.notFoundTitle}
          message={text.reportDetails.notFoundDescription}
        />
      </main>
    )
  }

  const report = isPreview ? previewReport : apiReport
  const reportKey = report.reportId ?? report.id
  const sample = text.dashboard.examples[reportKey]
  const category = text.dashboard.categories[report.category]
  const title = sample?.title ?? report.description
  const description = sample?.description ?? report.description
  const location = sample?.location ?? report.location
  const timeline = report.timeline ?? []
  const reportedAt = report.createdAt ?? timeline[0]?.date

  return (
    <main className="citizen-page section-wrap report-details-page">
      <Link className="back-link" to="/reports">
        <svg viewBox="0 0 20 20" fill="none" aria-hidden="true">
          <path d="M16.5 10h-13m5 5-5-5 5-5" />
        </svg>
        {text.reportDetails.back}
      </Link>

      {isPreview && (
        <div className="preview-notice" role="note">
          <span className="preview-notice-dot" aria-hidden="true" />
          {text.reportDetails.previewNotice}
        </div>
      )}

      <section className="detail-heading-card">
        <div className={`report-type-icon report-type-${report.category}`} aria-hidden="true">
          {category?.icon ?? '•'}
        </div>
        <div className="detail-heading-copy">
          <span className="report-id">{text.reportDetails.reported} · {reportKey}</span>
          <h1>{title}</h1>
          <div className="detail-heading-meta">
            <StatusBadge status={report.status} text={text} />
            {reportedAt && (
              <span>
                {text.reportDetails.reportedOn}{' '}
                {formatDate(reportedAt, language)}
              </span>
            )}
          </div>
        </div>
      </section>

      <div className="report-details-grid">
        <div className="report-detail-main">
          <section className="detail-panel">
            <h2>{text.reportDetails.description}</h2>
            <p className="detail-description">{description}</p>
            <div className="detail-location">
              <span className="detail-location-icon" aria-hidden="true">
                <svg viewBox="0 0 20 20" fill="none">
                  <path d="M16 8.5c0 4.1-6 9-6 9s-6-4.9-6-9a6 6 0 1 1 12 0Z" />
                  <circle cx="10" cy="8.5" r="2" />
                </svg>
              </span>
              <div>
                <span>{text.reportDetails.location}</span>
                <strong>{location}</strong>
              </div>
            </div>
          </section>

          {report.photos?.length > 0 && (
            <section className="detail-panel report-photos-panel">
              <h2>{text.reportDetails.photos}</h2>
              <div className="report-photo-gallery">
                {report.photos.map((photo) => (
                  <img
                    key={photo.photoId ?? photo.src}
                    src={isPreview ? photo.src : photo.url}
                    alt={
                      isPreview
                        ? text.reportDetails.photoAlts[photo.altKey]
                        : text.reportDetails.userPhotoAlt
                    }
                    loading="lazy"
                  />
                ))}
              </div>
            </section>
          )}

          <section className="detail-panel timeline-panel">
            <div className="timeline-heading">
              <h2>{text.reportDetails.timeline}</h2>
              <span>{text.reportDetails.latestUpdate}</span>
            </div>
            {timeline.length ? (
              <ol className="report-timeline">
                {timeline.map((event, index) => {
                  const content = text.reportDetails.events[event.key]
                  const eventTitle = content?.title ?? event.message ?? text.reportDetails.update
                  const eventBody = event.message ?? content?.body ?? ''
                  const isLatest = index === timeline.length - 1
                  return (
                    <li
                      className={`timeline-event${isLatest ? ' is-latest' : ''}`}
                      key={`${event.key}-${event.date}`}
                    >
                      <span className="timeline-marker" aria-hidden="true">
                        {index < timeline.length - 1 ? '✓' : ''}
                      </span>
                      <div className="timeline-event-copy">
                        <div className="timeline-event-title">
                          <h3>{eventTitle}</h3>
                          <time dateTime={event.date}>
                            {formatDate(event.date, language, { day: 'numeric', month: 'short' })}
                          </time>
                        </div>
                        <p>{eventBody}</p>
                        {event.photoUrl && (
                          <img
                            className="resolution-evidence-photo"
                            src={event.photoUrl}
                            alt={text.reportDetails.resolutionPhotoAlt}
                          />
                        )}
                      </div>
                    </li>
                  )
                })}
              </ol>
            ) : (
              <p className="detail-description">{text.reportDetails.noUpdates}</p>
            )}
          </section>
        </div>

        <aside className="detail-panel detail-map-panel">
          {isPreview ? (
            <>
              <h2>{text.reportDetails.mapPreview}</h2>
              <NeighborhoodMap
                compact
                reports={[report]}
                selectedReportId={report.id}
                text={text.map}
                examples={text.dashboard.examples}
              />
              <p>{text.reportDetails.mapHint}</p>
            </>
          ) : (
            <>
              <h2>{text.reportDetails.coordinates}</h2>
              <p className="detail-description">
                {report.latitude.toFixed(5)}, {report.longitude.toFixed(5)}
              </p>
              <p>{text.reportDetails.accuracy}: ± {Math.round(report.accuracy)} m</p>
            </>
          )}
        </aside>
      </div>
    </main>
  )
}
