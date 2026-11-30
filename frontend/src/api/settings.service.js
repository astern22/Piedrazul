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
}

export default settingsService
