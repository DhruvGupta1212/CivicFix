export default function NeighborhoodMap({
  reports,
  selectedReportId,
  onSelect,
  text,
  examples,
  compact = false,
}) {
  return (
    <div
      className={`neighborhood-map${compact ? ' neighborhood-map-compact' : ''}`}
      role="group"
      aria-label={text.mapLabel}
    >
      <span className="neighborhood-map-label map-area-ward">{text.areaLabels[0]}</span>
      <span className="neighborhood-map-label map-area-road">{text.areaLabels[1]}</span>
      <span className="neighborhood-map-label map-area-park">{text.areaLabels[2]}</span>
      <span className="neighborhood-park neighborhood-park-one" aria-hidden="true" />
      <span className="neighborhood-park neighborhood-park-two" aria-hidden="true" />
      <svg
        className="neighborhood-streets"
        viewBox="0 0 640 440"
        preserveAspectRatio="none"
        aria-hidden="true"
      >
        <path d="M-25 91 649 365M-22 250 648 72M118-25l190 490M398-18 205 466M-20 390 638 141" />
        <path d="M-10 173 641 286M299-18 392 462M18 322 560 11" />
      </svg>
      {reports.map((report) => {
        const sample = examples[report.id]
        const isSelected = selectedReportId === report.id
        const markerClass = `neighborhood-pin neighborhood-pin-${report.category}${isSelected ? ' is-selected' : ''}`
        const markerStyle = {
          left: `${report.mapPosition.x}%`,
          top: `${report.mapPosition.y}%`,
        }

        if (!onSelect) {
          return (
            <span
              className={markerClass}
              key={report.id}
              style={markerStyle}
              role="img"
              aria-label={`${sample.title}, ${sample.location}`}
            />
          )
        }

        return (
          <button
            className={markerClass}
            key={report.id}
            style={markerStyle}
            type="button"
            aria-label={`${sample.title}, ${sample.location}`}
            aria-pressed={isSelected}
            onClick={() => onSelect(report.id)}
          >
            <span className="visually-hidden">{report.id}</span>
          </button>
        )
      })}
      <span className="neighborhood-map-caption">{text.map}</span>
    </div>
  )
}
