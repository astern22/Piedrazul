import { describe, it, expect } from 'vitest'
import {
  DEFAULT_CANCELLATION_REASONS,
  validateCancellation,
  noticeText,
  validateNoticeHours,
} from './cancellation.js'

describe('CR-01 - motivos de cancelacion de la lista', () => {
  it('la lista tiene Viaje, Salud, Trabajo y Otro', () => {
    expect(DEFAULT_CANCELLATION_REASONS.map(r => r.label)).toEqual(['Viaje', 'Salud', 'Trabajo', 'Otro'])
  })

  it('exige elegir un motivo de la lista', () => {
    expect(validateCancellation({ reason: '' })).toBe('Selecciona el motivo de la cancelación.')
    expect(validateCancellation({ reason: 'INVENTADO' })).toBe('Selecciona el motivo de la cancelación.')
  })

  it('un motivo de la lista no necesita texto', () => {
    expect(validateCancellation({ reason: 'SALUD' })).toBeNull()
  })

  it('«Otro» exige escribir el motivo', () => {
    expect(validateCancellation({ reason: 'OTRO', detail: '   ' })).toMatch(/debes escribir el motivo/)
    expect(validateCancellation({ reason: 'OTRO', detail: 'Calamidad domestica' })).toBeNull()
    expect(validateCancellation({ reason: 'OTRO', detail: 'x'.repeat(201) })).toMatch(/200 caracteres/)
  })
})

describe('CR-01 - plazo de cancelacion', () => {
  it('muestra el plazo vigente al paciente', () => {
    expect(noticeText(48)).toBe('Puedes cancelar tu cita hasta 48 horas antes de que empiece.')
    expect(noticeText(1)).toBe('Puedes cancelar tu cita hasta 1 hora antes de que empiece.')
  })

  it('valida el plazo que configura el administrador', () => {
    expect(validateNoticeHours(24)).toBeNull()
    expect(validateNoticeHours('72')).toBeNull()
    expect(validateNoticeHours('')).toMatch(/obligatorio/)
    expect(validateNoticeHours(0)).toMatch(/entre 1 y 720/)
    expect(validateNoticeHours(721)).toMatch(/entre 1 y 720/)
    expect(validateNoticeHours(2.5)).toMatch(/entero/)
  })
})
