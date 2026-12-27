export function formatDate(value, language, options = { day: 'numeric', month: 'long', year: 'numeric' }) {
  const date = /^\d{4}-\d{2}-\d{2}$/.test(value)
    ? new Date(`${value}T00:00:00`)
    : new Date(value)
  return new Intl.DateTimeFormat(language === 'hi' ? 'hi-IN' : 'en-IN', options).format(date)
}
