import { useEffect, useState } from 'react'
import { Link, useParams } from 'react-router-dom'
import RequestState from '../components/RequestState.jsx'
import {
  addAdminReportActivity,
  getAdminReport,
  getStaffMembers,
  resolveAdminReport,
  updateAdminReport,
} from '../services/api.js'
import { formatDate } from '../utils/formatDate.js'

function StatusBadge({ status, text }) {
  return (
    <span className={`report-status report-status-${status}`}>
      <span className="status-dot" aria-hidden="true" />
      {text.dashboard.statuses[status]}
    </span>
  )
}

export default function AdminReportDetailsPage({ text, language }) {
  const { reportId } = useParams()
  const [reloadVersion, setReloadVersion] = useState(0)
  const [result, setResult] = useState(null)
  const [formState, setFormState] = useState(null)
  const [isSaving, setIsSaving] = useState(false)
  const [saveError, setSaveError] = useState(false)
  const [saved, setSaved] = useState(false)
  const [staff, setStaff] = useState([])
  const [staffLoadError, setStaffLoadError] = useState(false)
  const [activity, setActivity] = useState({ visibility: 'public', message: '' })
  const [activityError, setActivityError] = useState(false)
  const [activitySaved, setActivitySaved] = useState(false)
  const [resolution, setResolution] = useState({ message: '', photo: null })

  useEffect(() => {
    let active = true

    getAdminReport(reportId)
      .then((report) => {
        if (active) {
          setResult({ status: 'ready', reportId, reloadVersion, report })
        }
      })
      .catch((error) => {
        if (active) {
          setResult({
            status: error?.status === 404 ? 'notFound' : 'error',
            reportId,
            reloadVersion,
          })
        }
      })

    return () => {
      active = false
    }
  }, [reportId, reloadVersion])

  useEffect(() => {
    let active = true
    getStaffMembers()
      .then((members) => {
        if (active) {
          setStaff(members)
          setStaffLoadError(false)
        }
      })
      .catch(() => {
        if (active) {
          setStaff([])
          setStaffLoadError(true)
        }
      })
    return () => {
      active = false
    }
  }, [])

  const hasCurrentResult = result?.reportId === reportId
    && result.reloadVersion === reloadVersion
  const requestState = hasCurrentResult ? result.status : 'loading'
  const report = hasCurrentResult ? result.report : null
  const formValues = formState?.reportId === reportId
    ? formState
    : {
      status: report?.status ?? 'received',
      assignedTeam: report?.assignedTeam ?? '',
      assignedStaffId: report?.assignedStaffId ?? '',
    }

  async function saveChanges(event) {
    event.preventDefault()
    setIsSaving(true)
    setSaveError(false)
    setSaved(false)

    try {
      const isNewResolution = formValues.status === 'resolved' && report.status !== 'resolved'
      if (isNewResolution && !resolution.photo) {
        setSaveError(true)
        return
      }
      if (isNewResolution && resolution.message.trim().length < 3) {
        setSaveError(true)
        return
      }
      const updatedReport = isNewResolution
        ? await resolveAdminReport(reportId, {
          ...resolution,
          ...formValues,
        })
        : await updateAdminReport(reportId, formValues)
      setResult({
        status: 'ready',
        reportId,
        reloadVersion,
        report: updatedReport,
      })
      setFormState({
        reportId,
        status: updatedReport.status,
        assignedTeam: updatedReport.assignedTeam ?? '',
        assignedStaffId: updatedReport.assignedStaffId ?? '',
      })
      setResolution({ message: '', photo: null })
      setSaved(true)
    } catch {
      setSaveError(true)
    } finally {
      setIsSaving(false)
    }
  }

  async function saveActivity(event) {
    event.preventDefault()
    setActivityError(false)
    setActivitySaved(false)
    try {
      const updatedReport = await addAdminReportActivity(reportId, activity)
      setResult({ status: 'ready', reportId, reloadVersion, report: updatedReport })
      setActivity({ ...activity, message: '' })
      setActivitySaved(true)
    } catch {
      setActivityError(true)
    }
  }

  if (requestState === 'loading') {
    return (
      <main className="citizen-page section-wrap">
        <RequestState message={text.admin.loading} />
      </main>
    )
  }

  if (requestState === 'error') {
    return (
      <main className="citizen-page section-wrap">
        <RequestState
          message={text.admin.loadError}
          actionLabel={text.session.retry}
          onAction={() => setReloadVersion((version) => version + 1)}
        />
      </main>
    )
  }

  if (requestState === 'notFound') {
    return (
      <main className="citizen-page section-wrap admin-page">
        <Link className="back-link" to="/admin/reports">{text.admin.queue}</Link>
        <RequestState
          title={text.admin.notFoundTitle}
          message={text.admin.notFoundDescription}
        />
      </main>
    )
  }

  const category = text.dashboard.categories[report.category]

  return (
    <main className="citizen-page section-wrap admin-page admin-detail-page">
      <div className="admin-page-switch">
        <Link to="/admin">{text.admin.title}</Link>
        <span aria-hidden="true">/</span>
        <Link to="/admin/reports">{text.admin.queue}</Link>
        <span aria-hidden="true">/</span>
        <span>{report.reportId}</span>
      </div>

      <section className="citizen-page-heading">
        <div>
          <span className="eyebrow">{category?.label} · {report.reportId}</span>
          <h1>{report.description}</h1>
          <p>{report.location}</p>
        </div>
        <StatusBadge status={report.status} text={text} />
      </section>

      <div className="admin-detail-grid">
        <section className="detail-panel admin-citizen-report">
          <span className="eyebrow">{text.admin.citizenReport}</span>
          <p className="admin-reporter">
            {text.admin.reporter}: {report.citizenPhoneNumber}
          </p>
          <h2>{text.reportDetails.description}</h2>
          <p className="detail-description">{report.description}</p>
          <div className="detail-location">
            <span className="detail-location-icon" aria-hidden="true">
              <svg viewBox="0 0 20 20" fill="none">
                <path d="M16 8.5c0 4.1-6 9-6 9s-6-4.9-6-9a6 6 0 1 1 12 0Z" />
                <circle cx="10" cy="8.5" r="2" />
              </svg>
            </span>
            <div>
              <span>{text.reportDetails.location}</span>
              <strong>{report.location}</strong>
            </div>
          </div>
          <div className="admin-report-coordinates">
            <span>{text.admin.coordinates}</span>
            <strong>{report.latitude.toFixed(5)}, {report.longitude.toFixed(5)}</strong>
            <span>{text.reportDetails.accuracy}: ± {Math.round(report.accuracy)} m</span>
          </div>

          {report.photos.length > 0 && (
            <section className="admin-report-photos">
              <h2>{text.reportDetails.photos}</h2>
              <div className="report-photo-gallery">
                {report.photos.map((photo) => (
                  <img
                    key={photo.photoId}
                    src={photo.url}
                    alt={text.reportDetails.userPhotoAlt}
                    loading="lazy"
                  />
                ))}
              </div>
            </section>
          )}

          <section className="admin-report-timeline">
            <h2>{text.reportDetails.timeline}</h2>
            <ol className="report-timeline">
              {report.timeline.map((event, index) => {
                const content = text.reportDetails.events[event.key]
                return (
                  <li
                    className={`timeline-event${index === report.timeline.length - 1 ? ' is-latest' : ''}`}
                    key={`${event.key}-${event.date}`}
                  >
                    <span className="timeline-marker" aria-hidden="true">
                      {index < report.timeline.length - 1 ? '✓' : ''}
                    </span>
                    <div className="timeline-event-copy">
                      <div className="timeline-event-title">
                        <h3>{content?.title ?? event.message ?? text.reportDetails.update}</h3>
                        <time dateTime={event.date}>
                          {formatDate(event.date, language, { day: 'numeric', month: 'short' })}
                        </time>
                      </div>
                      <p>
                        {event.message ?? content?.body ?? ''}
                        {event.actorPhoneNumber ? ` · ${event.actorPhoneNumber}` : ''}
                        {event.visibility === 'internal' ? ` · ${text.admin.internal}` : ''}
                      </p>
                      {event.photoUrl && (
                        <img className="resolution-evidence-photo" src={event.photoUrl} alt={text.admin.resolutionPhoto} />
                      )}
                    </div>
                  </li>
                )
              })}
            </ol>
          </section>
        </section>

        <form className="detail-panel admin-update-form" onSubmit={saveChanges}>
          <span className="eyebrow">{text.admin.detailsTitle}</span>
          <h2>{text.admin.currentStatus}</h2>
          <label className="form-field">
            <span>{text.admin.statusLabel}</span>
            <select
              value={formValues.status}
              onChange={(event) => {
                setFormState({ ...formValues, reportId, status: event.currentTarget.value })
                setSaved(false)
              }}
            >
              {['received', 'inProgress', 'resolved'].map((value) => (
                <option key={value} value={value}>
                  {text.dashboard.statuses[value]}
                </option>
              ))}
            </select>
          </label>
          <label className="form-field">
            <span>{text.admin.assignedOfficer}</span>
            <select
              value={formValues.assignedStaffId}
              onChange={(event) => {
                setFormState({
                  ...formValues,
                  reportId,
                  assignedStaffId: event.currentTarget.value,
                })
                setSaved(false)
              }}
            >
              <option value="">{text.admin.noOfficer}</option>
              {staff.map((member) => (
                <option key={member.id} value={member.id}>{member.phoneNumber}</option>
              ))}
            </select>
          </label>
          {staffLoadError && <p className="form-error" role="alert">{text.admin.staffLoadError}</p>}
          {formValues.status === 'resolved' && report.status !== 'resolved' && (
            <>
              <label className="form-field">
                <span>{text.admin.resolutionDetails}</span>
                <textarea
                  required
                  minLength={3}
                  maxLength={1000}
                  value={resolution.message}
                  onChange={(event) => setResolution({ ...resolution, message: event.target.value })}
                />
              </label>
              <label className="form-field">
                <span>{text.admin.resolutionPhoto} *</span>
                <input
                  required
                  type="file"
                  accept="image/jpeg,image/png"
                  onChange={(event) => setResolution({
                    ...resolution,
                    photo: event.currentTarget.files?.[0] ?? null,
                  })}
                />
              </label>
            </>
          )}
          <label className="form-field">
            <span>{text.admin.assignment}</span>
            <select
              value={formValues.assignedTeam}
              onChange={(event) => {
                setFormState({
                  ...formValues,
                  reportId,
                  assignedTeam: event.currentTarget.value,
                })
                setSaved(false)
              }}
            >
              <option value="">{text.admin.selectTeam}</option>
              {Object.entries(text.admin.teams).map(([key, name]) => (
                <option key={key} value={key}>{name}</option>
              ))}
            </select>
          </label>
          <button className="button button-primary form-submit" type="submit" disabled={isSaving}>
            {isSaving ? text.admin.saving : text.admin.save}
          </button>
          {saveError && <p className="form-error" role="alert">{text.admin.updateError}</p>}
          {saved && <p className="admin-saved-note" role="status">{text.admin.saved}</p>}
        </form>
        <form className="detail-panel admin-update-form" onSubmit={saveActivity}>
          <span className="eyebrow">{text.admin.activityTitle}</span>
          <label className="form-field">
            <span>{text.admin.noteVisibility}</span>
            <select
              value={activity.visibility}
              onChange={(event) => setActivity({ ...activity, visibility: event.currentTarget.value })}
            >
              <option value="public">{text.admin.publicUpdate}</option>
              <option value="internal">{text.admin.internalNote}</option>
            </select>
          </label>
          <label className="form-field">
            <span>{text.admin.updateMessage}</span>
            <textarea
              required
              minLength={3}
              maxLength={1000}
              value={activity.message}
              onChange={(event) => setActivity({ ...activity, message: event.currentTarget.value })}
            />
          </label>
          <button className="button button-primary form-submit" type="submit">
            {text.admin.addUpdate}
          </button>
          {activityError && <p className="form-error" role="alert">{text.admin.activityError}</p>}
          {activitySaved && <p className="admin-saved-note" role="status">{text.admin.activitySaved}</p>}
        </form>
      </div>
    </main>
  )
}
