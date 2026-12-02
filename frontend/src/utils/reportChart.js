/**
 * Calculos para dibujar el grafico de barras agrupadas "Cantidad de citas por mes y medico"
 * (Figura 6 del documento del proyecto) como SVG, sin depender de librerias externas.
 *
 * Se mantienen como funciones puras para poder probarlas sin navegador.
 */

export const MONTH_LABELS = ['Ene', 'Feb', 'Mar', 'Abr', 'May', 'Jun', 'Jul', 'Ago', 'Sep', 'Oct', 'Nov', 'Dic']

export const MONTH_NAMES = [
  'Enero',
  'Febrero',
  'Marzo',
  'Abril',
  'Mayo',
  'Junio',
  'Julio',
  'Agosto',
  'Septiembre',
  'Octubre',
  'Noviembre',
  'Diciembre',
]

/** Un color por medico; se reutilizan en orden si hay mas medicos que colores. */
export const SERIES_COLORS = [
  '#7c3aed',
  '#2563eb',
  '#16a34a',
  '#f59e0b',
  '#db2777',
  '#0891b2',
  '#dc2626',
  '#65a30d',
  '#9333ea',
  '#ea580c',
]

export const DEFAULT_MARGIN = { top: 20, right: 20, bottom: 44, left: 64 }
export const MAX_BAR_WIDTH = 28
const BAR_GAP = 1

const round = value => Math.round(value * 100) / 100

export function seriesColor(index) {
  return SERIES_COLORS[index % SERIES_COLORS.length]
}

/**
 * Eje Y con valores "redondos" (pasos de 1, 2 o 5 por potencias de 10) y siempre enteros,
 * porque se cuentan citas.
 * @param {number} maxValue - Mayor cantidad a graficar
 * @param {number} [targetTicks=5] - Cantidad aproximada de divisiones
 * @returns {{ top: number, step: number, ticks: number[] }}
 */
export function buildYAxis(maxValue, targetTicks = 5) {
  if (!maxValue || maxValue <= 0) {
    return { top: 5, step: 1, ticks: [0, 1, 2, 3, 4, 5] }
  }

  const raw = maxValue / targetTicks
  const exponent = Math.floor(Math.log10(raw))
  const base = Math.pow(10, exponent)
  const fraction = raw / base

  let multiplier
  if (fraction <= 1) multiplier = 1
  else if (fraction <= 2) multiplier = 2
  else if (fraction <= 5) multiplier = 5
  else multiplier = 10

  const step = Math.max(1, multiplier * base)
  const top = Math.ceil(maxValue / step) * step

  const ticks = []
  for (let value = 0; value <= top; value += step) {
    ticks.push(value)
  }

  return { top, step, ticks }
}

/**
 * Posiciona todas las barras del grafico dentro de un lienzo de width x height.
 *
 * @param {Object} options
 * @param {Array<{professionalId: number, professionalName: string, monthlyCounts: number[]}>} options.professionals
 * @param {number} [options.width=1000]
 * @param {number} [options.height=420]
 * @param {{top:number,right:number,bottom:number,left:number}} [options.margin]
 */
export function buildChartGeometry({
  professionals = [],
  width = 1000,
  height = 420,
  margin = DEFAULT_MARGIN,
} = {}) {
  const innerWidth = width - margin.left - margin.right
  const innerHeight = height - margin.top - margin.bottom
  const baseY = margin.top + innerHeight

  let maxValue = 0
  professionals.forEach(professional => {
    ;(professional.monthlyCounts || []).forEach(value => {
      if (value > maxValue) maxValue = value
    })
  })

  const yAxis = buildYAxis(maxValue)

  const yTicks = yAxis.ticks.map(value => ({
    value,
    y: round(baseY - (value / yAxis.top) * innerHeight),
  }))

  const groupWidth = innerWidth / MONTH_LABELS.length
  const seriesCount = professionals.length
  const usableWidth = groupWidth * 0.8
  const slotWidth = seriesCount > 0 ? Math.min(usableWidth / seriesCount, MAX_BAR_WIDTH) : 0
  const offset = (groupWidth - slotWidth * seriesCount) / 2

  const groups = MONTH_LABELS.map((label, month) => {
    const groupX = margin.left + month * groupWidth

    const bars = professionals.map((professional, seriesIndex) => {
      const value = (professional.monthlyCounts && professional.monthlyCounts[month]) || 0
      const barHeight = (value / yAxis.top) * innerHeight

      return {
        seriesIndex,
        professionalId: professional.professionalId,
        name: professional.professionalName,
        month,
        value,
        x: round(groupX + offset + seriesIndex * slotWidth + BAR_GAP / 2),
        y: round(baseY - barHeight),
        width: round(Math.max(slotWidth - BAR_GAP, 1)),
        height: round(barHeight),
        color: seriesColor(seriesIndex),
      }
    })

    return {
      month,
      label,
      x: round(groupX),
      centerX: round(groupX + groupWidth / 2),
      bars,
    }
  })

  return { width, height, margin, innerWidth, innerHeight, baseY, yAxis, yTicks, groups }
}
