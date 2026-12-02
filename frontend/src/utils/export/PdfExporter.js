import { AppointmentExporter } from './AppointmentExporter.js'
import { toAppointmentTable } from './appointmentTable.js'

/** PDF horizontal con el listado de la jornada, listo para imprimir. */
export class PdfExporter extends AppointmentExporter {
  constructor() {
    super({ format: 'pdf', label: 'PDF', extension: 'pdf', mimeType: 'application/pdf' })
  }

  async createBlob(items, meta) {
    // Carga diferida de las librerias de PDF
    const [{ jsPDF }, { autoTable }] = await Promise.all([import('jspdf'), import('jspdf-autotable')])
    const table = toAppointmentTable(items)
    const doc = new jsPDF({ orientation: 'landscape', unit: 'pt', format: 'a4' })

    doc.setFontSize(14)
    doc.text(`Citas de ${meta?.professionalName || 'profesional'} - ${meta?.date || ''}`, 40, 40)
    doc.setFontSize(10)
    doc.text(`Total de citas: ${table.rows.length}`, 40, 58)

    autoTable(doc, {
      head: [table.headers],
      body: table.rows,
      startY: 70,
      styles: { fontSize: 9, cellPadding: 4 },
      headStyles: { fillColor: [30, 64, 175] },
    })

    return doc.output('blob')
  }
}
