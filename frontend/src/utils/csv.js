/**
 * Utilidades para exportar el listado de citas a un CSV compatible con hojas de calculo.
 *
 * - Separador ";" y BOM UTF-8: Excel con configuracion regional en espanol separa las
 *   columnas con punto y coma y necesita el BOM para mostrar bien las tildes.
 * - Los datos escritos por usuarios (nombres) se neutralizan contra inyeccion de formulas
 *   (celdas que empiezan con = + - @), un riesgo conocido de OWASP al abrir CSV en Excel.
 */

export const CSV_SEPARATOR = ';'

const FORMULA_PREFIXES = ['=', '+', '-', '@', '\t', '\r']

const STATUS_LABELS = {
  SCHEDULED: 'PROGRAMADA',
  COMPLETED: 'ATENDIDA',
  ATENDIDA: 'ATENDIDA',
  CANCELLED: 'CANCELADA',
  CANCELED: 'CANCELADA',
  CANCELADA: 'CANCELADA',
}

export const APPOINTMENT_CSV_HEADERS = [
  'Fecha',
  'Hora inicio',
  'Hora fin',
  'Paciente',
  'Documento',
  'Celular',
  'Profesional',
  'Especialidad',
  'Estado',
]

/** "08:00:00" -> "08:00" */
export function formatCsvTime(time) {
  return time ? String(time).substring(0, 5) : ''
}

/** Estado de la cita en espanol para el archivo. */
export function formatAppointmentStatus(status) {
  if (!status) return ''
  const key = String(status).toUpperCase()
  return STATUS_LABELS[key] || key
}

/**
 * Escapa una celda de texto: neutraliza formulas y encierra entre comillas
 * si contiene separador, comillas o saltos de linea.
 */
export function escapeCsvCell(value) {
  if (value === null || value === undefined) return ''
  let text = String(value)

  if (text.length > 0 && FORMULA_PREFIXES.includes(text[0])) {
    text = `'${text}`
  }

  if (/[;,"\r\n]/.test(text)) {
    return `"${text.replace(/"/g, '""')}"`
  }
  return text
}

/**
 * Celda para documentos y celulares: si son solo digitos se fuerzan como texto para que
 * Excel no los pase a notacion cientifica ni pierda ceros a la izquierda.
 */
export function csvTextCell(value) {
  if (value === null || value === undefined || value === '') return ''
  const text = String(value).trim()
  if (/^\d+$/.test(text)) {
    return `"=""${text}"""`
  }
  return escapeCsvCell(text)
}

/**
 * Arma el contenido del CSV a partir de las filas devueltas por /api/appointments/list.
 * @param {Array<Object>} items
 * @returns {string}
 */
export function buildAppointmentsCsv(items) {
  const header = APPOINTMENT_CSV_HEADERS.join(CSV_SEPARATOR)

  const rows = (items || []).map(item =>
    [
      escapeCsvCell(item.appointmentDate),
      escapeCsvCell(formatCsvTime(item.startTime)),
      escapeCsvCell(formatCsvTime(item.endTime)),
      escapeCsvCell(item.patientName || `Paciente #${item.patientId}`),
      csvTextCell(item.documentNumber),
      csvTextCell(item.patientPhone),
      escapeCsvCell(item.professionalName),
      escapeCsvCell(item.specialtyName),
      escapeCsvCell(formatAppointmentStatus(item.status)),
    ].join(CSV_SEPARATOR)
  )

  return [header, ...rows].join('\r\n')
}

/**
 * Nombre del archivo: citas_<profesional>_<fecha>.csv (sin tildes ni espacios).
 */
export function buildCsvFileName(professionalName, date) {
  const slug =
    String(professionalName || '')
      .normalize('NFD')
      .replace(/[\u0300-\u036f]/g, '')
      .toLowerCase()
      .replace(/[^a-z0-9]+/g, '-')
      .replace(/^-+|-+$/g, '') || 'profesional'

  return `citas_${slug}_${date}.csv`
}

/**
 * Dispara la descarga del archivo en el navegador (con BOM UTF-8 para Excel).
 */
export function downloadCsv(fileName, csvContent) {
  const blob = new Blob(['\uFEFF' + csvContent], { type: 'text/csv;charset=utf-8;' })
  const url = URL.createObjectURL(blob)
  const link = document.createElement('a')
  link.href = url
  link.setAttribute('download', fileName)
  document.body.appendChild(link)
  link.click()
  document.body.removeChild(link)
  URL.revokeObjectURL(url)
}
