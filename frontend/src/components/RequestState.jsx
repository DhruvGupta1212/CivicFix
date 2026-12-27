export default function RequestState({
  message,
  title,
  actionLabel,
  onAction,
}) {
  return (
    <div className="reports-empty" role={onAction ? 'alert' : 'status'}>
      {title && <h2>{title}</h2>}
      <p>{message}</p>
      {onAction && (
        <button className="text-button" type="button" onClick={onAction}>
          {actionLabel}
        </button>
      )}
    </div>
  )
}
