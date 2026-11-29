<script setup>
import { ref, computed, onMounted } from 'vue'
import { reportService } from '@/api'
import {
  MONTH_LABELS,
  MONTH_NAMES,
  buildChartGeometry,
  seriesColor,
} from '@/utils/reportChart'

const CHART_WIDTH = 1000
const CHART_HEIGHT = 420

const currentYear = new Date().getFullYear()
// Del anio siguiente a 5 anios atras (las citas se agendan por adelantado)
const yearOptions = Array.from({ length: 7 }, (_, index) => currentYear + 1 - index)

const selectedYear = ref(currentYear)
const reportYear = ref(null)
const report = ref(null)
const isLoading = ref(false)
const errorMessage = ref('')

const professionals = computed(() => report.value?.professionals ?? [])
const hasData = computed(() => (report.value?.total ?? 0) > 0)

const geometry = computed(() =>
  buildChartGeometry({
    professionals: professionals.value,
    width: CHART_WIDTH,
    height: CHART_HEIGHT,
  }),
)

async function loadReport() {
  errorMessage.value = ''
  isLoading.value = true
  try {
    const data = await reportService.getMonthlyAppointments(selectedYear.value)
    report.value = data
    reportYear.value = data.year
  } catch (error) {
    report.value = null
    errorMessage.value = error.message || 'No se pudo generar el reporte.'
  } finally {
    isLoading.value = false
  }
}

function visibleBars(group) {
  return group.bars.filter((bar) => bar.value > 0)
}

function barTooltip(bar) {
  return `${bar.name} — ${MONTH_NAMES[bar.month]}: ${bar.value} ${bar.value === 1 ? 'cita' : 'citas'}`
}

onMounted(loadReport)
</script>

<template>
  <div class="page-container">
    <div class="page-header">
      <h1>Reportes de Citas</h1>
      <p class="page-subtitle">
        Cantidad de citas por mes y por médico/terapista. Las citas canceladas no se cuentan.
      </p>
    </div>

    <!-- Filtros: tipo de reporte y año (el año es obligatorio y se puede elegir) -->
    <div class="card">
      <form class="filter-form" @submit.prevent="loadReport">
        <div class="form-group">
          <label for="reportType">Tipo</label>
          <select id="reportType" disabled>
            <option>Por mes y médico</option>
          </select>
        </div>

        <div class="form-group">
          <label for="reportYear">Año</label>
          <select id="reportYear" v-model="selectedYear" :disabled="isLoading">
            <option v-for="year in yearOptions" :key="year" :value="year">
              {{ year }}
            </option>
          </select>
        </div>

        <button type="submit" class="btn btn-primary" :disabled="isLoading">
          {{ isLoading ? 'Generando...' : 'Buscar' }}
        </button>
      </form>
    </div>

    <div v-if="errorMessage" class="alert alert-error" role="alert">
      {{ errorMessage }}
    </div>

    <div v-if="isLoading && !report" class="card state-card">Generando reporte...</div>

    <template v-else-if="report">
      <div class="card">
        <h2 class="chart-title">
          Cantidad de Citas por Mes y Médico en {{ reportYear }}
        </h2>
        <p class="chart-total">
          Total del año: <strong>{{ report.total }}</strong>
          {{ report.total === 1 ? 'cita' : 'citas' }}
        </p>

        <div v-if="!hasData" class="state-card">
          No hay citas registradas en {{ reportYear }}.
        </div>

        <template v-else>
          <!-- Leyenda: un color por médico/terapista -->
          <ul class="legend" aria-label="Leyenda de médicos">
            <li v-for="(professional, index) in professionals" :key="professional.professionalId">
              <span class="legend-swatch" :style="{ background: seriesColor(index) }"></span>
              {{ professional.professionalName }}
            </li>
          </ul>

          <div class="chart-scroll">
            <svg
              class="chart-svg"
              :viewBox="`0 0 ${geometry.width} ${geometry.height}`"
              role="img"
              :aria-label="`Gráfico de barras con la cantidad de citas por mes y médico en ${reportYear}`"
            >
              <!-- Cuadrícula y eje Y -->
              <g v-for="tick in geometry.yTicks" :key="tick.value">
                <line
                  class="grid-line"
                  :x1="geometry.margin.left"
                  :x2="geometry.width - geometry.margin.right"
                  :y1="tick.y"
                  :y2="tick.y"
                />
                <text
                  class="axis-text"
                  :x="geometry.margin.left - 10"
                  :y="tick.y + 4"
                  text-anchor="end"
                >
                  {{ tick.value }}
                </text>
              </g>

              <!-- Barras agrupadas por mes -->
              <g v-for="group in geometry.groups" :key="group.month">
                <rect
                  v-for="bar in visibleBars(group)"
                  :key="bar.seriesIndex"
                  :x="bar.x"
                  :y="bar.y"
                  :width="bar.width"
                  :height="bar.height"
                  :fill="bar.color"
                  rx="2"
                >
                  <title>{{ barTooltip(bar) }}</title>
                </rect>
                <text
                  class="axis-text"
                  :x="group.centerX"
                  :y="geometry.baseY + 20"
                  text-anchor="middle"
                >
                  {{ group.label }}
                </text>
              </g>

              <!-- Títulos de los ejes -->
              <text
                class="axis-title"
                :x="geometry.margin.left + geometry.innerWidth / 2"
                :y="geometry.height - 6"
                text-anchor="middle"
              >
                Mes
              </text>
              <text
                class="axis-title"
                transform="rotate(-90)"
                :x="-(geometry.margin.top + geometry.innerHeight / 2)"
                y="16"
                text-anchor="middle"
              >
                Cantidad
              </text>
            </svg>
          </div>
        </template>
      </div>

      <!-- Mismos datos en tabla -->
      <div v-if="hasData" class="card">
        <h3 class="table-title">Detalle por mes</h3>
        <div class="table-wrapper">
          <table class="report-table">
            <thead>
              <tr>
                <th>Médico / Terapista</th>
                <th v-for="label in MONTH_LABELS" :key="label" class="num">{{ label }}</th>
                <th class="num">Total</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="(professional, index) in professionals" :key="professional.professionalId">
                <td>
                  <span class="legend-swatch" :style="{ background: seriesColor(index) }"></span>
                  <strong>{{ professional.professionalName }}</strong>
                  <div v-if="professional.specialtyName" class="muted">
                    {{ professional.specialtyName }}
                  </div>
                </td>
                <td
                  v-for="(count, month) in professional.monthlyCounts"
                  :key="month"
                  class="num"
                  :class="{ zero: count === 0 }"
                >
                  {{ count }}
                </td>
                <td class="num total-cell">{{ professional.total }}</td>
              </tr>
            </tbody>
            <tfoot>
              <tr>
                <th>Total</th>
                <th v-for="(count, month) in report.monthlyTotals" :key="month" class="num">
                  {{ count }}
                </th>
                <th class="num">{{ report.total }}</th>
              </tr>
            </tfoot>
          </table>
        </div>
      </div>
    </template>
  </div>
</template>

<style scoped>
.page-container {
  max-width: 1200px;
  margin: 0 auto;
  padding: 2rem 1.5rem;
}

.page-header h1 {
  margin: 0;
  font-size: 1.75rem;
  color: #2f0968;
}

.page-subtitle {
  margin: 0.35rem 0 1.5rem;
  color: #64748b;
}

.card {
  background: white;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  padding: 1.5rem;
  margin-bottom: 1.5rem;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.05);
}

.filter-form {
  display: flex;
  align-items: flex-end;
  gap: 1rem;
  flex-wrap: wrap;
}

.form-group {
  display: flex;
  flex-direction: column;
  gap: 0.35rem;
}

.form-group label {
  font-size: 0.85rem;
  font-weight: 600;
  color: #334155;
}

select {
  min-width: 11rem;
  padding: 0.6rem 0.75rem;
  border: 1px solid #cbd5e1;
  border-radius: 8px;
  background: white;
  font: inherit;
}

select:disabled {
  background: #f1f5f9;
  color: #64748b;
}

.btn {
  padding: 0.65rem 1.25rem;
  border: none;
  border-radius: 8px;
  font: inherit;
  font-weight: 600;
  cursor: pointer;
}

.btn-primary {
  background: #4d1d93;
  color: white;
}

.btn-primary:hover:not(:disabled) {
  background: #4d2785;
}

.btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.alert-error {
  background: #fee2e2;
  color: #991b1b;
  border: 1px solid #fca5a5;
  border-radius: 8px;
  padding: 0.85rem 1rem;
  margin-bottom: 1.5rem;
}

.state-card {
  text-align: center;
  color: #64748b;
  padding: 2rem 1rem;
}

.chart-title {
  margin: 0;
  text-align: center;
  font-size: 1.25rem;
  color: #1e293b;
}

.chart-total {
  margin: 0.35rem 0 1rem;
  text-align: center;
  color: #64748b;
}

.legend {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 0.5rem 1.25rem;
  list-style: none;
  margin: 0 0 1rem;
  padding: 0;
  font-size: 0.9rem;
  color: #334155;
}

.legend-swatch {
  display: inline-block;
  width: 0.8rem;
  height: 0.8rem;
  margin-right: 0.4rem;
  border-radius: 2px;
  vertical-align: middle;
}

.chart-scroll {
  overflow-x: auto;
}

.chart-svg {
  display: block;
  width: 100%;
  min-width: 640px;
  height: auto;
}

.grid-line {
  stroke: #e2e8f0;
  stroke-width: 1;
}

.axis-text {
  font-size: 12px;
  fill: #475569;
}

.axis-title {
  font-size: 13px;
  font-weight: 600;
  fill: #334155;
}

.table-title {
  margin: 0 0 1rem;
  color: #1e293b;
}

.table-wrapper {
  overflow-x: auto;
}

.report-table {
  width: 100%;
  border-collapse: collapse;
  font-size: 0.875rem;
}

.report-table th,
.report-table td {
  padding: 0.55rem 0.6rem;
  border-bottom: 1px solid #e2e8f0;
  text-align: left;
  white-space: nowrap;
}

.report-table thead th {
  background: #f8fafc;
  color: #334155;
}

.report-table .num {
  text-align: right;
}

.report-table .zero {
  color: #cbd5e1;
}

.report-table .total-cell {
  font-weight: 700;
}

.report-table tfoot th {
  background: #f3e8ff;
  color: #4d1d93;
}

.muted {
  font-size: 0.75rem;
  color: #64748b;
}
</style>
