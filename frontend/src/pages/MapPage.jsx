import { lazy, Suspense, useMemo, useState } from 'react'
import RequestState from '../components/RequestState.jsx'
import usePublicMapReports from '../hooks/usePublicMapReports.js'

const LiveReportsMap = lazy(() => import('../components/LiveReportsMap.jsx'))

const categories = ['all', 'roads', 'waste', 'light', 'water']

function StatusBadge({ status, text }) {
  return (
    <span className={`report-status report-status-${status}`}>
      <span className="status-dot" aria-hidden="true" />
      {text.dashboard.statuses[status]}
    </span>
  )
}

export default function MapPage({ text }) {
  const [activeCategory, setActiveCategory] = useState('all')
  const [selectedReportId, setSelectedReportId] = useState('')
  const [bounds, setBounds] = useState(null)
  const { reports, status, truncated, retry } = usePublicMapReports(bounds)
  const filteredReports = useMemo(
    () =>
      activeCategory === 'all'
        ? reports
        : reports.filter((report) => report.category === activeCategory),
    [activeCategory, reports],
  )
  const selectedReport = filteredReports.find((report) => report.reportId === selectedReportId)
    ?? filteredReports[0]
  const categoryLabels = Object.fromEntries(
    categories
      .filter((category) => category !== 'all')
      .map((category) => [category, text.dashboard.categories[category].label]),
  )

  return (
    <main className="citizen-page section-wrap map-page">
      <div className="preview-notice" role="note">
        <span className="preview-notice-dot" aria-hidden="true" />
        {text.map.privacyNotice}
      </div>

      <section className="citizen-page-heading">
        <div>
          <span className="eyebrow">{text.map.eyebrow}</span>
          <h1>{text.map.title}</h1>
          <p>{text.map.description}</p>
        </div>
        <span className="map-result-count">
          {text.map.resultCount(status === 'ready' ? filteredReports.length : 0)}
        </span>
      </section>

      <div className="map-filter-bar" role="group" aria-label={text.map.filtersLabel}>
        {categories.map((category) => (
          <button
            className={`map-filter${activeCategory === category ? ' is-active' : ''}`}
            type="button"
            key={category}
            onClick={() => {
              setActiveCategory(category)
            }}
            aria-pressed={activeCategory === category}
          >
            {category === 'all'
              ? text.map.allIssues
              : text.dashboard.categories[category].label}
          </button>
        ))}
      </div>

      <section className="map-explorer">
        <div className="map-canvas">
          <Suspense fallback={<div className="live-reports-map" role="status">{text.map.loading}</div>}>
            <LiveReportsMap
              reports={filteredReports}
              selectedReportId={selectedReport?.reportId}
              onSelect={setSelectedReportId}
              onBoundsChange={setBounds}
              categoryLabels={categoryLabels}
              statuses={text.dashboard.statuses}
              mapLabel={text.map.mapLabel}
            />
          </Suspense>
          <div className="map-legend" role="group" aria-label={text.map.filtersLabel}>
            {[
              { category: 'roads', name: text.dashboard.categories.roads.label },
              { category: 'waste', name: text.dashboard.categories.waste.label },
              { category: 'light', name: text.dashboard.categories.light.label },
              { category: 'water', name: text.dashboard.categories.water.label },
            ].map((item) => (
              <span key={item.category}>
                <i className={`map-legend-dot report-type-${item.category}`} />
                {item.name}
              </span>
            ))}
          </div>
        </div>

        <aside className="map-report-panel">
          <div className="map-list-heading">
            <h2>{text.map.resultsTitle}</h2>
            <span>{text.map.resultCount(status === 'ready' ? filteredReports.length : 0)}</span>
          </div>
          <p className="map-select-hint">{text.map.selectHint}</p>
          {status === 'loading' && (
            <RequestState message={text.map.loading} />
          )}
          {status === 'error' && (
            <RequestState
              message={text.map.loadError}
              actionLabel={text.map.retry}
              onAction={retry}
            />
          )}
          {status === 'ready' && truncated && (
            <p className="map-select-hint" role="status">{text.map.truncated}</p>
          )}
          {status === 'ready' && selectedReport ? (
            <div className="map-selected-report">
              <div className={`report-type-icon report-type-${selectedReport.category}`} aria-hidden="true">
                {text.dashboard.categories[selectedReport.category].icon}
              </div>
              <span className="report-id">
                {text.map.reportReference} {selectedReport.reportId.slice(0, 8)}
              </span>
              <h3>{categoryLabels[selectedReport.category]}</h3>
              <p>{text.map.approximateLocation}</p>
              <StatusBadge status={selectedReport.status} text={text} />
            </div>
          ) : status === 'ready' ? (
            <p className="map-no-results" role="status">{text.map.noResults}</p>
          ) : null}

          <div className="map-report-list">
            {status === 'ready' && filteredReports.map((report) => (
              <button
                className={`map-report-option${selectedReport?.reportId === report.reportId ? ' is-selected' : ''}`}
                type="button"
                key={report.reportId}
                onClick={() => setSelectedReportId(report.reportId)}
                aria-pressed={selectedReport?.reportId === report.reportId}
              >
                <span className={`map-list-dot report-type-${report.category}`} />
                <span>
                  {categoryLabels[report.category]} · {text.dashboard.statuses[report.status]}
                </span>
              </button>
            ))}
          </div>
        </aside>
      </section>
    </main>
  )
}
