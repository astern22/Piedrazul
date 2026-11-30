import { describe, it, expect, vi, beforeEach } from 'vitest'
import { reportService } from './report.service.js'
import apiClient from './client.js'

vi.mock('./client.js', () => ({
  default: {
    get: vi.fn(),
  },
}))

describe('reportService (reporte de citas por mes y medico)', () => {
  beforeEach(() => {
    vi.clearAllMocks()
  })

  it('getMonthlyAppointments: consulta el reporte del anio elegido', async () => {
    const mock = {
      year: 2025,
      total: 3,
      monthlyTotals: [3, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0],
      professionals: [
        {
          professionalId: 2,
          professionalName: 'Dr. Carlos Perez',
          specialtyName: 'Medico',
          monthlyCounts: [3, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0],
          total: 3,
        },
      ],
    }
    apiClient.get.mockResolvedValueOnce({ data: mock })

    const result = await reportService.getMonthlyAppointments(2025)

    expect(apiClient.get).toHaveBeenCalledWith('/api/reports/appointments/monthly', {
      params: { year: 2025 },
    })
    expect(result).toEqual(mock)
  })
})
