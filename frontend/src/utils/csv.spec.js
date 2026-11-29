import { describe, it, expect } from 'vitest'
import {
  CSV_SEPARATOR,
  APPOINTMENT_CSV_HEADERS,
  escapeCsvCell,
  csvTextCell,
  formatAppointmentStatus,
  buildAppointmentsCsv,
  buildCsvFileName,
} from './csv.js'

describe('csv utils (E4-HU02: exportar citas)', () => {
  describe('escapeCsvCell', () => {
    it('deja pasar texto simple y vacia nulos', () => {
      expect(escapeCsvCell('Ana Gomez')).toBe('Ana Gomez')
      expect(escapeCsvCell(null)).toBe('')
      expect(escapeCsvCell(undefined)).toBe('')
    })

    it('encierra entre comillas si hay separador, comillas o saltos de linea', () => {
      expect(escapeCsvCell('a;b')).toBe('"a;b"')
      expect(escapeCsvCell('dijo "hola"')).toBe('"dijo ""hola"""')
      expect(escapeCsvCell('linea1\nlinea2')).toBe('"linea1\nlinea2"')
    })

    it('neutraliza formulas (inyeccion CSV)', () => {
      expect(escapeCsvCell('=1+1')).toBe("'=1+1")
      expect(escapeCsvCell('+57300')).toBe("'+57300")
      expect(escapeCsvCell('@SUM(A1)')).toBe("'@SUM(A1)")
      expect(escapeCsvCell('-5')).toBe("'-5")
    })
  })

  describe('csvTextCell', () => {
    it('fuerza como texto los numeros largos para que Excel no los altere', () => {
      expect(csvTextCell('1061789234')).toBe('"=""1061789234"""')
      expect(csvTextCell('0003001234')).toBe('"=""0003001234"""')
    })

    it('trata como texto normal lo que no es solo digitos', () => {
      expect(csvTextCell('AB-123')).toBe('AB-123')
      expect(csvTextCell('')).toBe('')
      expect(csvTextCell(null)).toBe('')
    })
  })

  describe('formatAppointmentStatus', () => {
    it('traduce los estados al espanol', () => {
      expect(formatAppointmentStatus('SCHEDULED')).toBe('PROGRAMADA')
      expect(formatAppointmentStatus('cancelled')).toBe('CANCELADA')
      expect(formatAppointmentStatus('COMPLETED')).toBe('ATENDIDA')
      expect(formatAppointmentStatus('')).toBe('')
    })
  })

  describe('buildAppointmentsCsv', () => {
    const items = [
      {
        id: 2,
        patientId: 11,
        patientName: 'Beto Ruiz',
        documentNumber: '2222222222',
        patientPhone: '3002222222',
        professionalName: 'Dr. Roberto Casas',
        specialtyName: 'Medicina General',
        appointmentDate: '2026-12-01',
        startTime: '08:00:00',
        endTime: '08:30:00',
        status: 'SCHEDULED',
      },
      {
        id: 3,
        patientId: 12,
        patientName: null,
        documentNumber: null,
        patientPhone: null,
        professionalName: 'Dr. Roberto Casas',
        specialtyName: null,
        appointmentDate: '2026-12-01',
        startTime: '09:00:00',
        endTime: '09:30:00',
        status: 'SCHEDULED',
      },
    ]

    it('genera encabezado y una fila por cita', () => {
      const lines = buildAppointmentsCsv(items).split('\r\n')

      expect(lines).toHaveLength(3)
      expect(lines[0]).toBe(APPOINTMENT_CSV_HEADERS.join(CSV_SEPARATOR))
    })

    it('escribe los datos de la cita en el orden de las columnas', () => {
      const [, first] = buildAppointmentsCsv(items).split('\r\n')

      expect(first).toContain('2026-12-01;08:00;08:30;Beto Ruiz;')
      expect(first).toContain('"=""2222222222"""')
      expect(first).toContain('"=""3002222222"""')
      expect(first.endsWith(';Dr. Roberto Casas;Medicina General;PROGRAMADA')).toBe(true)
    })

    it('usa el id del paciente cuando no hay nombre', () => {
      const [, , second] = buildAppointmentsCsv(items).split('\r\n')

      expect(second).toContain('Paciente #12')
    })

    it('con una lista vacia solo devuelve el encabezado', () => {
      expect(buildAppointmentsCsv([])).toBe(APPOINTMENT_CSV_HEADERS.join(CSV_SEPARATOR))
    })
  })

  describe('buildCsvFileName', () => {
    it('arma citas_<profesional>_<fecha>.csv sin tildes ni espacios', () => {
      expect(buildCsvFileName('Dr. Roberto Casas', '2026-12-01')).toBe(
        'citas_dr-roberto-casas_2026-12-01.csv'
      )
      expect(buildCsvFileName('Dra. María Núñez', '2026-12-01')).toBe(
        'citas_dra-maria-nunez_2026-12-01.csv'
      )
    })

    it('usa un nombre por defecto si no hay profesional', () => {
      expect(buildCsvFileName('', '2026-12-01')).toBe('citas_profesional_2026-12-01.csv')
    })
  })
})
