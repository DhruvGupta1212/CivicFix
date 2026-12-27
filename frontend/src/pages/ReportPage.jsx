import { useMemo, useState } from 'react'
import { useForm, useWatch } from 'react-hook-form'
import { z } from 'zod'
import { zodResolver } from '@hookform/resolvers/zod'
import { Link } from 'react-router-dom'
import { ApiError, submitReport } from '../services/api.js'

const MAX_PHOTOS = 5

function getErrorMessage(error, messages) {
  if (!(error instanceof ApiError)) {
    return messages.generic
  }

  if (error.code === 'network') {
    return messages.network
  }

  if (error.status === 413) {
    return messages.photoSize
  }

  if (error.status === 503) {
    return messages.serviceUnavailable
  }

  return messages.requestFailed
}

export default function ReportPage({ text, previewOnly = false }) {
  const [error, setError] = useState('')
  const [previewFeedback, setPreviewFeedback] = useState('')
  const [reportId, setReportId] = useState('')
  const [isSubmitting, setIsSubmitting] = useState(false)
  const [isLocating, setIsLocating] = useState(false)
  const [locationError, setLocationError] = useState('')
  const [photoLimitReached, setPhotoLimitReached] = useState(false)

  const schema = useMemo(
    () =>
      z.object({
        category: z
          .string()
          .refine(
            (value) => text.home.categories.some((category) => category.id === value),
            text.report.errors.category,
          ),
        description: z
          .string()
          .trim()
          .min(10, text.report.errors.descriptionShort)
          .max(1000, text.report.errors.descriptionLong),
        location: z
          .string()
          .trim()
          .min(4, text.report.errors.locationShort)
          .max(200, text.report.errors.locationShort),
        coordinates: z
          .object({
            latitude: z.number().min(-90).max(90),
            longitude: z.number().min(-180).max(180),
            accuracy: z.number().positive(),
          })
          .nullable()
          .refine((value) => value !== null, text.report.errors.exactLocationRequired),
        photos: z
          .array(z.any())
          .max(MAX_PHOTOS, text.report.errors.photoCount)
          .refine(
            (files) => files.every((file) => ['image/jpeg', 'image/png'].includes(file.type)),
            text.report.errors.photoType,
          )
          .refine(
            (files) => files.every((file) => file.size <= 5 * 1024 * 1024),
            text.report.errors.photoSize,
          ),
      }),
    [text],
  )

  const {
    register,
    handleSubmit,
    getValues,
    setValue,
    control,
    formState: { errors },
  } = useForm({
    resolver: zodResolver(schema),
    defaultValues: {
      category: '',
      description: '',
      location: '',
      coordinates: null,
      photos: [],
    },
  })

  const coordinates = useWatch({ control, name: 'coordinates' })
  const photos = useWatch({ control, name: 'photos' }) ?? []

  function captureExactLocation() {
    setLocationError('')
    setPreviewFeedback('')
    setValue('coordinates', null, { shouldDirty: true })

    if (!navigator.geolocation) {
      setLocationError(text.report.errors.geolocationUnavailable)
      return
    }

    setIsLocating(true)
    navigator.geolocation.getCurrentPosition(
      ({ coords }) => {
        const nextCoordinates = {
          latitude: coords.latitude,
          longitude: coords.longitude,
          accuracy: coords.accuracy,
        }

        if (
          !Number.isFinite(nextCoordinates.latitude) ||
          !Number.isFinite(nextCoordinates.longitude) ||
          !Number.isFinite(nextCoordinates.accuracy) ||
          nextCoordinates.accuracy <= 0
        ) {
          setLocationError(text.report.errors.locationUnavailable)
        } else {
          setValue('coordinates', nextCoordinates, {
            shouldDirty: true,
            shouldValidate: true,
          })
          setLocationError('')
        }
        setIsLocating(false)
      },
      (geolocationError) => {
        const message = {
          1: text.report.errors.locationPermission,
          2: text.report.errors.locationUnavailable,
          3: text.report.errors.locationTimeout,
        }[geolocationError.code] ?? text.report.errors.locationUnavailable
        setLocationError(message)
        setIsLocating(false)
      },
      { enableHighAccuracy: true, maximumAge: 0, timeout: 15000 },
    )
  }

  function addSelectedPhotos(event) {
    const newPhotos = Array.from(event.currentTarget.files ?? [])
    const currentPhotos = getValues('photos') ?? []
    const uniquePhotos = [...currentPhotos, ...newPhotos].filter(
      (photo, index, list) =>
        list.findIndex(
          (candidate) =>
            candidate.name === photo.name &&
            candidate.size === photo.size &&
            candidate.lastModified === photo.lastModified,
        ) === index,
    )
    const exceededLimit = uniquePhotos.length > MAX_PHOTOS

    setPhotoLimitReached(exceededLimit)
    setValue('photos', uniquePhotos.slice(0, MAX_PHOTOS), {
      shouldDirty: true,
      shouldValidate: true,
    })
    event.currentTarget.value = ''
  }

  function removePhoto(photoIndex) {
    setPhotoLimitReached(false)
    setValue(
      'photos',
      photos.filter((_, index) => index !== photoIndex),
      { shouldDirty: true, shouldValidate: true },
    )
  }

  async function onSubmit(values) {
    setError('')
    setPreviewFeedback('')
    if (previewOnly) {
      setPreviewFeedback(text.report.previewSubmitNotice)
      return
    }

    setIsSubmitting(true)

    const formData = new FormData()
    formData.append('category', values.category)
    formData.append('description', values.description)
    formData.append('location', values.location)
    values.photos.forEach((photo) => formData.append('photos', photo))
    formData.append('latitude', String(values.coordinates.latitude))
    formData.append('longitude', String(values.coordinates.longitude))
    formData.append('accuracy', String(values.coordinates.accuracy))

    try {
      const id = await submitReport(formData)
      setReportId(id)
    } catch (submitError) {
      setError(getErrorMessage(submitError, text.report.errors))
    } finally {
      setIsSubmitting(false)
    }
  }

  if (reportId) {
    return (
      <section className="account-page section-wrap">
        <div className="account-card report-result">
          <span className="result-check" aria-hidden="true">
            ✓
          </span>
          <h1>{text.report.sentTitle}</h1>
          <p>{text.report.sentText}</p>
          <strong className="report-number">{reportId}</strong>
          <Link className="button button-primary form-submit" to="/dashboard">
            {text.report.backHome}
          </Link>
        </div>
      </section>
    )
  }

  return (
    <section className="account-page section-wrap">
      <div className="account-card report-card">
        <h1>{text.report.title}</h1>
        {previewOnly && (
          <p className="preview-notice" role="note">
            <span className="preview-notice-dot" aria-hidden="true" />
            {text.report.previewNotice}
          </p>
        )}
        <form className="account-form" onSubmit={handleSubmit(onSubmit)} noValidate>
          <label className="form-field">
            <span>{text.report.category}</span>
            <select {...register('category')} aria-invalid={Boolean(errors.category)}>
              <option value="">{text.report.chooseCategory}</option>
              {text.home.categories.map((category) => (
                <option key={category.id} value={category.id}>
                  {category.label}
                </option>
              ))}
            </select>
            {errors.category && (
              <span className="field-error">{errors.category.message}</span>
            )}
          </label>

          <label className="form-field">
            <span>{text.report.description}</span>
            <textarea
              {...register('description')}
              rows={4}
              maxLength={1000}
              placeholder={text.report.descriptionHint}
              aria-invalid={Boolean(errors.description)}
            />
            {errors.description && (
              <span className="field-error">{errors.description.message}</span>
            )}
          </label>

          <label className="form-field">
            <span>
              {text.report.location}
              <span className="required-label"> · {text.report.required}</span>
            </span>
            <input
              {...register('location')}
              type="text"
              maxLength={200}
              placeholder={text.report.locationHint}
              aria-invalid={Boolean(errors.location)}
            />
            {errors.location && (
              <span className="field-error">{errors.location.message}</span>
            )}
          </label>

          <div className="form-field exact-location-field">
            <span>
              {text.report.exactLocation}
              <span className="required-label"> · {text.report.required}</span>
            </span>
            <p className="field-hint">{text.report.exactLocationHint}</p>
            <button
              className={`location-button${coordinates ? ' is-captured' : ''}`}
              type="button"
              onClick={captureExactLocation}
              disabled={isLocating}
              aria-describedby="exact-location-status"
            >
              <svg viewBox="0 0 20 20" fill="none" aria-hidden="true">
                <path d="M16 8.5c0 4.1-6 9-6 9s-6-4.9-6-9a6 6 0 1 1 12 0Z" />
                <circle cx="10" cy="8.5" r="2" />
              </svg>
              {isLocating ? text.report.locating : text.report.useExactLocation}
            </button>
            <div className="location-result" id="exact-location-status" aria-live="polite">
              {coordinates && (
                <>
                  <span className="location-result-check" aria-hidden="true">✓</span>
                  <span>
                    <strong>
                      {coordinates.latitude.toFixed(5)}, {coordinates.longitude.toFixed(5)}
                    </strong>
                    <span className="field-hint">
                      {text.report.locationAccuracy} ± {Math.round(coordinates.accuracy)} m
                    </span>
                  </span>
                </>
              )}
            </div>
            {errors.coordinates && (
              <span className="field-error">{errors.coordinates.message}</span>
            )}
            {locationError && (
              <span className="field-error" role="alert">{locationError}</span>
            )}
          </div>

          <label className="form-field">
            <span>{text.report.photo}</span>
            <input
              type="file"
              name="photos"
              accept="image/jpeg,image/png"
              multiple
              onChange={addSelectedPhotos}
              aria-invalid={Boolean(errors.photos)}
              aria-describedby="photo-hint"
            />
            <span className="field-hint" id="photo-hint">
              {text.report.photoHint}
            </span>
            {photos.length > 0 && (
              <span className="field-hint">
                {text.report.selectedPhotoCount(photos.length)}
              </span>
            )}
            {errors.photos && (
              <span className="field-error">{errors.photos.message}</span>
            )}
            {photoLimitReached && (
              <span className="field-error">{text.report.errors.photoCount}</span>
            )}
            {photos.length > 0 && (
              <ul className="selected-photo-list">
                {photos.map((photo, index) => (
                  <li key={`${photo.name}-${photo.lastModified}-${index}`}>
                    <span className="selected-photo-name">{photo.name}</span>
                    <span className="selected-photo-size">
                      {(photo.size / (1024 * 1024)).toFixed(1)} MB
                    </span>
                    <button
                      className="remove-photo-button"
                      type="button"
                      onClick={() => removePhoto(index)}
                      aria-label={`${text.report.removePhoto}: ${photo.name}`}
                    >
                      {text.report.removePhoto}
                    </button>
                  </li>
                ))}
              </ul>
            )}
          </label>

          {error && (
            <p className="form-error" role="alert">
              {error}
            </p>
          )}
          {previewFeedback && (
            <p className="report-preview-feedback" role="status">
              {previewFeedback}
            </p>
          )}

          <button
            className="button button-primary form-submit"
            type="submit"
            disabled={isSubmitting}
          >
            {previewOnly
              ? text.report.previewSubmit
              : isSubmitting
                ? text.report.submitting
                : text.report.submit}
          </button>
        </form>
      </div>
    </section>
  )
}
