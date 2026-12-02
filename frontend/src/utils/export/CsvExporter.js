import { AppointmentExporter } from './AppointmentExporter.js'
import { buildAppointmentsCsv } from '../csv.js'

/** El CSV de siempre (";" y BOM UTF-8 para Excel en espanol): reutiliza el generador original. */
export class CsvExporter extends AppointmentExporter {
  constructor() {
    super({ format: 'csv', label: 'CSV', extension: 'csv', mimeType: 'text/csv;charset=utf-8;' })
  }

  async createBlob(items) {
    return new Blob(['﻿' + buildAppointmentsCsv(items)], { type: this.mimeType })
  }
}
