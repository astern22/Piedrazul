/**
 * CR-01: motivos de cancelacion de la lista y validaciones del formulario.
 * El backend entrega la lista vigente en GET /api/settings/cancellation-policy; esta copia
 * se usa si esa consulta falla (el backend valida igualmente).
 */
export const DEFAULT_CANCELLATION_REASONS = [
  { code: 'VIAJE', label: 'Viaje', requiresDetail: false },
  { code: 'SALUD', label: 'Salud', requiresDetail: false },
  { code: 'TRABAJO', label: 'Trabajo', requiresDetail: false },
  { code: 'OTRO', label: 'Otro', requiresDetail: true },
]

export const DEFAULT_NOTICE_HOURS = 48
export const MIN_NOTICE_HOURS = 1
export const MAX_NOTICE_HOURS = 720
export const MAX_DETAIL_LENGTH = 200

/** Valida el motivo elegido. Devuelve el mensaje de error o null. */
export function validateCancellation({ reason, detail, reasons = DEFAULT_CANCELLATION_REASONS }) {
  const selected = reasons.find(item => item.code === reason)
  if (!selected) {
    return 'Selecciona el motivo de la cancelación.'
  }
  const text = (detail || '').trim()
  if (selected.requiresDetail && !text) {
    return 'Si eliges «Otro» debes escribir el motivo de la cancelación.'
  }
  if (text.length > MAX_DETAIL_LENGTH) {
    return `El motivo no debe exceder ${MAX_DETAIL_LENGTH} caracteres.`
  }
  return null
}

/** Texto del plazo vigente que ve el paciente. */
export function noticeText(hours) {
  const value = Number(hours) || DEFAULT_NOTICE_HOURS
  return `Puedes cancelar tu cita hasta ${value} ${value === 1 ? 'hora' : 'horas'} antes de que empiece.`
}

/** Valida el plazo que configura el administrador. Devuelve el mensaje de error o null. */
export function validateNoticeHours(value) {
  if (value === '' || value === null || value === undefined) {
    return 'El plazo de cancelación es obligatorio.'
  }
  const number = Number(value)
  if (!Number.isInteger(number) || number < MIN_NOTICE_HOURS || number > MAX_NOTICE_HOURS) {
    return `El plazo debe ser un número entero de horas entre ${MIN_NOTICE_HOURS} y ${MAX_NOTICE_HOURS}.`
  }
  return null
}
