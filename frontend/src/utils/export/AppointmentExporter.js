import { buildCsvFileName } from '../csv.js'

/**
 * Estrategia de exportacion (patron Strategy, CR-02). Cada formato es una subclase que solo
 * implementa createBlob(); agregar un formato nuevo no modifica la pantalla ni los demas formatos.
 */
export class AppointmentExporter {
  /** @param {{ format: string, label: string, extension: string, mimeType: string }} options */
  constructor({ format, label, extension, mimeType }) {
    if (new.target === AppointmentExporter) {
      throw new Error('AppointmentExporter es abstracta: usa una estrategia concreta.')
    }
    this.format = format
    this.label = label
    this.extension = extension
    this.mimeType = mimeType
  }

  /**
   * Genera el archivo a partir de las citas del listado.
   * @param {Array<Object>} items filas de GET /api/appointments/list
   * @param {{ professionalName: string, date: string }} meta
   * @returns {Promise<Blob>}
   */
  // eslint-disable-next-line no-unused-vars
  async createBlob(items, meta) {
    throw new Error(`${this.constructor.name} debe implementar createBlob()`)
  }

  /** citas_<profesional>_<fecha>.<extension> */
  fileName(professionalName, date) {
    return buildCsvFileName(professionalName, date).replace(/\.csv$/, `.${this.extension}`)
  }
}
