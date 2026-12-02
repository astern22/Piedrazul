import apiClient from './client.js'

/**
 * Servicio de parametros del sistema (/api/settings).
 * Consultar la ventana de agendamiento esta permitido a cualquier usuario autenticado;
 * modificarla solo al administrador.
 */
export const settingsService = {
  /**
   * Ventana de agendamiento vigente.
   * @returns {Promise<{bookingWindowWeeks: number, lastBookableDate: string}>}
   */
  async getBookingWindow() {
    const response = await apiClient.get('/api/settings/booking-window')
    return response.data
  },

  /**
   * Cambia cuantas semanas hacia adelante se habilitan las citas.
   * @param {number|string} weeks - Semanas (1 a 52)
   * @returns {Promise<{bookingWindowWeeks: number, lastBookableDate: string}>}
   */
  async updateBookingWindow(weeks) {
    const response = await apiClient.put('/api/settings/booking-window', {
      bookingWindowWeeks: Number(weeks),
    })
    return response.data
  },

  /**
   * CR-01: plazo minimo de cancelacion y lista de motivos.
   * @returns {Promise<{minNoticeHours: number, reasons: Array<{code: string, label: string, requiresDetail: boolean}>}>}
   */
  async getCancellationPolicy() {
    const response = await apiClient.get('/api/settings/cancellation-policy')
    return response.data
  },

  /**
   * CR-01: el administrador cambia cuantas horas antes se puede cancelar. Aplica de inmediato.
   * @param {number|string} hours - Horas (1 a 720)
   */
  async updateCancellationPolicy(hours) {
    const response = await apiClient.put('/api/settings/cancellation-policy', {
      minNoticeHours: Number(hours),
    })
    return response.data
  },
}

export default settingsService
