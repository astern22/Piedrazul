import apiClient from './client.js'

/**
 * Servicio de reportes estadisticos (/api/reports).
 * Solo accesible para medicos/terapistas (PROFESSIONAL) y administradores.
 */
export const reportService = {
  /**
   * Cantidad de citas por mes y medico en un anio (las canceladas no cuentan).
   * @param {number|string} year - Anio a procesar (2000 a 2100)
   * @returns {Promise<{
   *   year: number,
   *   total: number,
   *   monthlyTotals: number[],
   *   professionals: Array<{
   *     professionalId: number,
   *     professionalName: string,
   *     specialtyName: string|null,
   *     monthlyCounts: number[],
   *     total: number
   *   }>
   * }>}
   */
  async getMonthlyAppointments(year) {
    const response = await apiClient.get('/api/reports/appointments/monthly', {
      params: { year },
    })
    return response.data
  },
}

export default reportService
