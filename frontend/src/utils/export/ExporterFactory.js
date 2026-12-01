import { CsvExporter } from './CsvExporter.js'
import { ExcelExporter } from './ExcelExporter.js'
import { PdfExporter } from './PdfExporter.js'

/**
 * Fabrica de estrategias de exportacion (patron Factory con registro, CR-02).
 * Para un formato nuevo basta con crear su clase y registrarla aqui: la pantalla de citas
 * y los demas formatos no cambian (principio abierto/cerrado).
 */
export class ExporterFactory {
  constructor(exporters = []) {
    this.exporters = new Map()
    exporters.forEach(exporter => this.register(exporter))
  }

  register(exporter) {
    this.exporters.set(exporter.format, exporter)
    return this
  }

  /** @returns {import('./AppointmentExporter.js').AppointmentExporter} */
  create(format) {
    const exporter = this.exporters.get(format)
    if (!exporter) {
      throw new Error(`Formato de exportación no soportado: ${format}`)
    }
    return exporter
  }

  /** Opciones para el selector de formato de la pantalla. */
  availableFormats() {
    return [...this.exporters.values()].map(({ format, label }) => ({ format, label }))
  }
}

export const exporterFactory = new ExporterFactory([new CsvExporter(), new ExcelExporter(), new PdfExporter()])
