import { useState } from 'react'
import { Link, useNavigate } from 'react-router-dom'
import { ApiError, requestOtp, verifyOtp } from '../services/api.js'

function getErrorMessage(error, messages, phase) {
  if (!(error instanceof ApiError)) {
    return messages.generic
  }

  if (error.code === 'network') {
    return messages.network
  }

  if (error.code === 'invalid-response') {
    return messages.invalidResponse
  }

  if (error.status === 429) {
    return messages.rateLimit
  }

  if (error.status === 503) {
    return messages.serviceUnavailable
  }

  if (error.status === 409) {
    return messages.accountExists
  }

  if (phase === 'request' && error.status === 404) {
    return messages.accountNotFound
  }

  if (phase === 'verify' && [400, 401].includes(error.status)) {
    return messages.invalidCode
  }

  return messages.requestFailed
}

export default function PhoneAuthPage({
  mode,
  text,
  language,
  onLanguageChange,
  onAuthenticated,
}) {
  const navigate = useNavigate()
  const isSignup = mode === 'signup'
  const [phone, setPhone] = useState('')
  const [preferredLanguage, setPreferredLanguage] = useState(null)
  const [challengeId, setChallengeId] = useState('')
  const [isDevelopmentOtp, setIsDevelopmentOtp] = useState(false)
  const [code, setCode] = useState('')
  const [isBusy, setIsBusy] = useState(false)
  const [error, setError] = useState('')
  const [notice, setNotice] = useState('')

  const title = isSignup ? text.auth.signupTitle : text.auth.loginTitle
  const description = isSignup
    ? text.auth.signupDescription
    : text.auth.loginDescription
  const selectedLanguage = preferredLanguage ?? language

  async function sendCode(event) {
    event.preventDefault()
    setError('')
    setNotice('')
    setIsBusy(true)

    try {
      const { challengeId: requestId, developmentMode } = await requestOtp({
        phoneNumber: `+91${phone}`,
        purpose: mode,
        preferredLanguage: isSignup ? selectedLanguage : undefined,
      })
      setChallengeId(requestId)
      setIsDevelopmentOtp(developmentMode)
      setNotice(developmentMode ? text.auth.devOtpSent : text.auth.otpSent)
    } catch (requestError) {
      setError(getErrorMessage(requestError, text.auth.errors, 'request'))
    } finally {
      setIsBusy(false)
    }
  }

  async function verifyCode(event) {
    event.preventDefault()
    setError('')
    setNotice('')
    setIsBusy(true)

    try {
      const user = await verifyOtp({
        challengeId,
        phoneNumber: `+91${phone}`,
        code,
        purpose: mode,
      })
      onAuthenticated(user)
      navigate(user.role === 'ADMIN' || user.role === 'STAFF' ? '/admin' : '/dashboard', { replace: true })
    } catch (verificationError) {
      setError(getErrorMessage(verificationError, text.auth.errors, 'verify'))
    } finally {
      setIsBusy(false)
    }
  }

  function changeNumber() {
    setChallengeId('')
    setIsDevelopmentOtp(false)
    setCode('')
    setError('')
    setNotice('')
  }

  return (
    <section className="account-page section-wrap">
      <div className="account-card">
        <h1>{title}</h1>
        <p className="account-description">{description}</p>

        {!challengeId ? (
          <form className="account-form" onSubmit={sendCode}>
            <label className="form-field">
              <span>{text.auth.phoneLabel}</span>
              <div className="phone-input">
                <span aria-hidden="true">+91</span>
                <input
                  type="tel"
                  name="phone"
                  value={phone}
                  onChange={(event) => setPhone(event.target.value)}
                  autoComplete="tel-national"
                  inputMode="numeric"
                  pattern="[6-9][0-9]{9}"
                  maxLength={10}
                  placeholder="98765 43210"
                  required
                  aria-describedby="phone-hint"
                />
              </div>
              <span className="field-hint" id="phone-hint">
                {text.auth.phoneHint}
              </span>
            </label>

            {isSignup && (
              <label className="form-field">
                <span>{text.auth.languageLabel}</span>
                <select
                  value={selectedLanguage}
                  onChange={(event) => {
                    setPreferredLanguage(event.target.value)
                    onLanguageChange(event)
                  }}
                >
                  <option value="en" lang="en">
                    English
                  </option>
                  <option value="hi" lang="hi">
                    हिन्दी
                  </option>
                </select>
              </label>
            )}

            <button className="button button-primary form-submit" disabled={isBusy}>
              {isBusy ? text.auth.sendingCode : text.auth.sendCode}
            </button>
          </form>
        ) : (
          <form className="account-form" onSubmit={verifyCode}>
            <p className="otp-sent" role="status">
              {notice}
            </p>
            <p className="otp-destination">+91 {phone}</p>
            <label className="form-field">
              <span>{text.auth.codeLabel}</span>
              <input
                type="text"
                name="code"
                value={code}
                onChange={(event) => setCode(event.target.value)}
                autoComplete="one-time-code"
                inputMode="numeric"
                pattern="[0-9]{6}"
                maxLength={6}
                placeholder="••••••"
                required
                aria-describedby="otp-hint"
              />
              <span className="field-hint" id="otp-hint">
                {isDevelopmentOtp ? text.auth.devCodeHint : text.auth.codeHint}
              </span>
            </label>
            <button className="button button-primary form-submit" disabled={isBusy}>
              {isBusy ? text.auth.verifyingCode : text.auth.verifyCode}
            </button>
            <div className="otp-actions">
              <button
                className="text-button"
                type="button"
                onClick={sendCode}
                disabled={isBusy}
              >
                {text.auth.resendCode}
              </button>
              <button
                className="text-button"
                type="button"
                onClick={changeNumber}
                disabled={isBusy}
              >
                {text.auth.changeNumber}
              </button>
            </div>
          </form>
        )}

        {error && (
          <p className="form-error" role="alert">
            {error}
          </p>
        )}

        <p className="account-switch">
          {isSignup ? text.auth.hasAccount : text.auth.noAccount}{' '}
          <Link to={isSignup ? '/login' : '/signup'}>
            {isSignup ? text.auth.signIn : text.auth.createAccount}
          </Link>
        </p>
      </div>
    </section>
  )
}
