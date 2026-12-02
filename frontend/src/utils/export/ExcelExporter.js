import { AppointmentExporter } from './AppointmentExporter.js'
import { toAppointmentTable } from './appointmentTable.js'

/** Libro de Excel (.xlsx) con una hoja "Citas" para abrir directamente en Excel. */
export class ExcelExporter extends AppointmentExporter {
  constructor() {
    super({
      format: 'xlsx',
      label: 'Excel (.xlsx)',
      extension: 'xlsx',
      mimeType: 'application/vnd.openxmlformats-officedocument.spreadsheetml.sheet',
    })
  }

  async createBlob(items) {
    // Carga diferida: la libreria solo se descarga cuando alguien exporta a Excel
    const { default: ExcelJS } = await import('exceljs')
    const table = toAppointmentTable(items)
    const workbook = new ExcelJS.Workbook()
    workbook.creator = 'Piedra Azul'
    const sheet = workbook.addWorksheet('Citas', { views: [{ state: 'frozen', ySplit: 1 }] })

    sheet.columns = table.headers.map(header => ({ header, key: header }))
    // Todo como texto: el documento y el celular conservan sus ceros y no pasan a notacion cientifica
    table.rows.forEach(row => sheet.addRow(row))

    const headerRow = sheet.getRow(1)
    headerRow.font = { bold: true, color: { argb: 'FFFFFFFF' } }
    headerRow.fill = { type: 'pattern', pattern: 'solid', fgColor: { argb: 'FF1E40AF' } }
    sheet.columns.forEach((column, index) => {
      const longest = Math.max(table.headers[index].length, ...table.rows.map(row => row[index].length))
      column.width = Math.min(40, longest + 2)
    })

    const buffer = await workbook.xlsx.writeBuffer()
    return new Blob([buffer], { type: this.mimeType })
  }
}
