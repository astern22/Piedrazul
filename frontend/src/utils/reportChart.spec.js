import { describe, it, expect } from 'vitest'
import {
  MONTH_LABELS,
  MONTH_NAMES,
  SERIES_COLORS,
  MAX_BAR_WIDTH,
  buildYAxis,
  buildChartGeometry,
  seriesColor,
} from './reportChart.js'

const MARGIN = { top: 20, right: 20, bottom: 40, left: 60 }
const monthly = (...values) => [...values, ...Array(12 - values.length).fill(0)]

describe('reportChart (reporte de citas por mes y medico)', () => {
  describe('etiquetas', () => {
    it('tiene los 12 meses abreviados y completos', () => {
      expect(MONTH_LABELS).toHaveLength(12)
      expect(MONTH_NAMES).toHaveLength(12)
      expect(MONTH_LABELS[0]).toBe('Ene')
      expect(MONTH_NAMES[11]).toBe('Diciembre')
    })

    it('reutiliza los colores cuando hay mas medicos que colores', () => {
      expect(seriesColor(0)).toBe(SERIES_COLORS[0])
      expect(seriesColor(SERIES_COLORS.length)).toBe(SERIES_COLORS[0])
    })
  })

  describe('buildYAxis', () => {
    it('elige un maximo redondo para valores grandes', () => {
      const axis = buildYAxis(1450)
      expect(axis.top).toBe(1500)
      expect(axis.step).toBe(500)
      expect(axis.ticks).toEqual([0, 500, 1000, 1500])
    })

    it('usa pasos pequenos para pocos datos', () => {
      expect(buildYAxis(7)).toEqual({ top: 8, step: 2, ticks: [0, 2, 4, 6, 8] })
      expect(buildYAxis(10).top).toBe(10)
      expect(buildYAxis(52).ticks).toEqual([0, 20, 40, 60])
    })

    it('nunca usa pasos decimales (se cuentan citas)', () => {
      expect(buildYAxis(1)).toEqual({ top: 1, step: 1, ticks: [0, 1] })
      expect(buildYAxis(3)).toEqual({ top: 3, step: 1, ticks: [0, 1, 2, 3] })
    })

    it('sin datos devuelve un eje de 0 a 5', () => {
      expect(buildYAxis(0)).toEqual({ top: 5, step: 1, ticks: [0, 1, 2, 3, 4, 5] })
      expect(buildYAxis(undefined).top).toBe(5)
    })
  })

  describe('buildChartGeometry', () => {
    const base = { width: 720, height: 400, margin: MARGIN }

    it('crea 12 grupos aunque no haya medicos', () => {
      const geometry = buildChartGeometry({ ...base, professionals: [] })

      expect(geometry.groups).toHaveLength(12)
      expect(geometry.groups.every(group => group.bars.length === 0)).toBe(true)
      expect(geometry.yAxis.top).toBe(5)
    })

    it('calcula la altura de cada barra segun su cantidad', () => {
      const geometry = buildChartGeometry({
        ...base,
        professionals: [
          { professionalId: 1, professionalName: 'Dr. Carlos Perez', monthlyCounts: monthly(10, 5) },
        ],
      })

      // Area util: 400 - 20 - 40 = 340 px; maximo 10 => eje 0..10
      expect(geometry.innerHeight).toBe(340)
      const [january, february, march] = geometry.groups

      expect(january.bars[0].height).toBe(340)
      expect(january.bars[0].y).toBe(20)
      expect(february.bars[0].height).toBe(170)
      expect(february.bars[0].y).toBe(190)
      expect(march.bars[0].height).toBe(0)
      expect(march.bars[0].value).toBe(0)
    })

    it('ubica las marcas del eje Y de abajo hacia arriba', () => {
      const geometry = buildChartGeometry({
        ...base,
        professionals: [{ professionalId: 1, professionalName: 'A', monthlyCounts: monthly(10) }],
      })

      const first = geometry.yTicks[0]
      const last = geometry.yTicks[geometry.yTicks.length - 1]

      expect(first).toEqual({ value: 0, y: 360 })
      expect(last).toEqual({ value: 10, y: 20 })
    })

    it('pone una barra por medico en cada mes, una al lado de la otra', () => {
      const geometry = buildChartGeometry({
        ...base,
        professionals: [
          { professionalId: 1, professionalName: 'A', monthlyCounts: monthly(4) },
          { professionalId: 2, professionalName: 'B', monthlyCounts: monthly(8) },
        ],
      })

      const january = geometry.groups[0]
      expect(january.bars).toHaveLength(2)
      expect(january.bars[0].x).toBeLessThan(january.bars[1].x)
      expect(january.bars[0].color).not.toBe(january.bars[1].color)
      expect(january.bars[1].name).toBe('B')
      // Ambas barras caben dentro de su grupo de mes
      const groupWidth = geometry.innerWidth / 12
      const last = january.bars[1]
      expect(last.x + last.width).toBeLessThanOrEqual(january.x + groupWidth)
    })

    it('limita el ancho de la barra cuando hay un solo medico', () => {
      const geometry = buildChartGeometry({
        ...base,
        professionals: [{ professionalId: 1, professionalName: 'A', monthlyCounts: monthly(1) }],
      })

      expect(geometry.groups[0].bars[0].width).toBeLessThanOrEqual(MAX_BAR_WIDTH)
    })

    it('centra las barras en su mes', () => {
      const geometry = buildChartGeometry({
        ...base,
        professionals: [{ professionalId: 1, professionalName: 'A', monthlyCounts: monthly(1) }],
      })

      const january = geometry.groups[0]
      const bar = january.bars[0]
      expect(bar.x + bar.width / 2).toBeCloseTo(january.centerX, 0)
    })

    it('tolera medicos sin arreglo de cantidades', () => {
      const geometry = buildChartGeometry({
        ...base,
        professionals: [{ professionalId: 1, professionalName: 'A' }],
      })

      expect(geometry.groups[0].bars[0].value).toBe(0)
      expect(geometry.groups[0].bars[0].height).toBe(0)
    })
  })
})
