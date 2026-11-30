import { describe, it, expect } from 'vitest'
import { validateBookingWindowWeeks } from './validators.js'

describe('validateBookingWindowWeeks (E3-HU01-CA02/CA03)', () => {
  it('acepta enteros entre 1 y 52', () => {
    expect(validateBookingWindowWeeks(1)).toBeNull()
    expect(validateBookingWindowWeeks('4')).toBeNull()
    expect(validateBookingWindowWeeks(52)).toBeNull()
  })

  it('exige un valor (campo obligatorio)', () => {
    expect(validateBookingWindowWeeks('')).toBe('La ventana de agendamiento es obligatorio.')
    expect(validateBookingWindowWeeks(null)).toContain('obligatorio')
    expect(validateBookingWindowWeeks(undefined)).toContain('obligatorio')
  })

  it('rechaza cero y negativos indicando el rango permitido', () => {
    expect(validateBookingWindowWeeks(0)).toContain('entre 1 y 52')
    expect(validateBookingWindowWeeks(-2)).toContain('entre 1 y 52')
  })

  it('rechaza valores por encima de 52 y decimales o texto', () => {
    expect(validateBookingWindowWeeks(53)).toContain('entre 1 y 52')
    expect(validateBookingWindowWeeks('2.5')).toContain('entre 1 y 52')
    expect(validateBookingWindowWeeks('abc')).toContain('entre 1 y 52')
  })
})
