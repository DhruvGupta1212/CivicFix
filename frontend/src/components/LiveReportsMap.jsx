import { useCallback, useEffect } from 'react'
import { CircleMarker, MapContainer, Popup, TileLayer, useMap, useMapEvents } from 'react-leaflet'
import 'leaflet/dist/leaflet.css'

const categoryColors = {
  roads: '#ca7152',
  waste: '#b28a4b',
  light: '#d49c45',
  water: '#5e8790',
}

function MapBoundsReporter({ onBoundsChange }) {
  const map = useMap()
  const publishBounds = useCallback(() => {
    const bounds = map.getBounds()
    onBoundsChange({
      south: bounds.getSouth(),
      west: bounds.getWest(),
      north: bounds.getNorth(),
      east: bounds.getEast(),
    })
  }, [map, onBoundsChange])

  useMapEvents({ moveend: publishBounds })

  useEffect(() => {
    publishBounds()
  }, [publishBounds])

  return null
}

export default function LiveReportsMap({
  reports,
  selectedReportId,
  onSelect,
  onBoundsChange,
  categoryLabels,
  statuses,
  mapLabel,
}) {
  return (
    <MapContainer
      className="live-reports-map"
      center={[20.5937, 78.9629]}
      zoom={5}
      minZoom={3}
      maxZoom={19}
      scrollWheelZoom={false}
      aria-label={mapLabel}
    >
      <TileLayer
        attribution='&copy; <a href="https://www.openstreetmap.org/copyright">OpenStreetMap</a> contributors'
        url="https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png"
      />
      <MapBoundsReporter onBoundsChange={onBoundsChange} />
      {reports.map((report) => {
        const categoryLabel = categoryLabels[report.category]
        const isSelected = selectedReportId === report.reportId

        return (
          <CircleMarker
            key={report.reportId}
            center={[report.latitude, report.longitude]}
            radius={isSelected ? 9 : 7}
            pathOptions={{
              color: '#ffffff',
              fillColor: categoryColors[report.category],
              fillOpacity: 0.95,
              weight: isSelected ? 3 : 2,
            }}
            eventHandlers={{ click: () => onSelect(report.reportId) }}
          >
            <Popup>
              <strong>{categoryLabel}</strong>
              <br />
              {statuses[report.status]}
            </Popup>
          </CircleMarker>
        )
      })}
    </MapContainer>
  )
}
