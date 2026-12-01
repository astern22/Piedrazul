import { APPOINTMENT_CSV_HEADERS, formatAppointmentStatus, formatCsvTime } from '../csv.js'

/**
 * Tabla comun a todos los formatos (CR-02): las mismas columnas y los mismos datos que el CSV.
 * Cada estrategia solo decide como escribirla.
 * @param {Array<Object>} items filas de GET /api/appointments/list
 * @returns {{ headers: string[], rows: string[][] }}
 */
export function toAppointmentTable(items) {
  const rows = (items || []).map(item => [
    item.appointmentDate || '',
    formatCsvTime(item.startTime),
    formatCsvTime(item.endTime),
    item.patientName || `Paciente #${item.patientId}`,
    item.documentNumber ? String(item.documentNumber) : '',
    item.patientPhone ? String(item.patientPhone) : '',
    item.professionalName || '',
    item.specialtyName || '',
    formatAppointmentStatus(item.status),
  ])
  return { headers: [...APPOINTMENT_CSV_HEADERS], rows }
}
