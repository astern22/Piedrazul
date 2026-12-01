// @vitest-environment node
import { describe, it, expect } from 'vitest'
import ExcelJS from 'exceljs'
import { APPOINTMENT_CSV_HEADERS, buildAppointmentsCsv } from '../csv.js'
import { exporterFactory, ExporterFactory, AppointmentExporter, toAppointmentTable } from './index.js'
import { CsvExporter } from './CsvExporter.js'

const items = [
  {
    id: 1,
    patientId: 10,
    patientName: 'Juan Perez',
    documentNumber: '0010617001',
    patientPhone: '3001234567',
    professionalName: 'Dr. Carlos Perez',
    specialtyName: 'Medicina General',
    appointmentDate: '2026-12-07',
    startTime: '08:00:00',
    endTime: '08:30:00',
    status: 'SCHEDULED',
  },
  {
    id: 2,
    patientId: 11,
    patientName: '=HYPERLINK("http://malo")',
    documentNumber: '1061700102',
    patientPhone: null,
    professionalName: 'Dr. Carlos Perez',
    specialtyName: 'Medicina General',
    appointmentDate: '2026-12-07',
    startTime: '08:30:00',
    endTime: '09:00:00',
    status: 'SCHEDULED',
  },
]
const meta = { professionalName: 'Dr. Carlos Perez', date: '2026-12-07' }

async function blobText(blob, encoding = 'utf8') {
  return Buffer.from(await blob.arrayBuffer()).toString(encoding)
}

describe('CR-02 - fabrica de estrategias de exportacion', () => {
  it('CA1: ofrece CSV, Excel y PDF', () => {
    expect(exporterFactory.availableFormats()).toEqual([
      { format: 'csv', label: 'CSV' },
      { format: 'xlsx', label: 'Excel (.xlsx)' },
      { format: 'pdf', label: 'PDF' },
    ])
  })

  it('un formato desconocido se rechaza', () => {
    expect(() => exporterFactory.create('docx')).toThrow(/no soportado/)
  })

  it('agregar un formato es agregar una clase y registrarla, sin tocar las demas', async () => {
    class JsonExporter extends AppointmentExporter {
      constructor() {
        super({ format: 'json', label: 'JSON', extension: 'json', mimeType: 'application/json' })
      }

      async createBlob(rows) {
        return new Blob([JSON.stringify(toAppointmentTable(rows))], { type: this.mimeType })
      }
    }
    const factory = new ExporterFactory([new CsvExporter()]).register(new JsonExporter())

    const exporter = factory.create('json')
    expect(exporter.fileName(meta.professionalName, meta.date)).toBe('citas_dr-carlos-perez_2026-12-07.json')
    expect(JSON.parse(await blobText(await exporter.createBlob(items))).rows).toHaveLength(2)
  })

  it('la clase base es abstracta', () => {
    expect(() => new AppointmentExporter({ format: 'x' })).toThrow(/abstracta/)
  })

  it('el nombre del archivo usa la extension de cada formato', () => {
    expect(exporterFactory.create('xlsx').fileName(meta.professionalName, meta.date)).toBe(
      'citas_dr-carlos-perez_2026-12-07.xlsx',
    )
    expect(exporterFactory.create('pdf').fileName(meta.professionalName, meta.date)).toBe(
      'citas_dr-carlos-perez_2026-12-07.pdf',
    )
  })
})

describe('CR-02 - cada formato trae las mismas columnas y datos', () => {
  it('CA3: el CSV es identico al de antes', async () => {
    const blob = await exporterFactory.create('csv').createBlob(items, meta)
    expect(await blobText(blob)).toBe('﻿' + buildAppointmentsCsv(items))
  })

  it('CA2: el Excel tiene las columnas y filas del CSV', async () => {
    const blob = await exporterFactory.create('xlsx').createBlob(items, meta)
    const workbook = new ExcelJS.Workbook()
    await workbook.xlsx.load(Buffer.from(await blob.arrayBuffer()))
    const sheet = workbook.getWorksheet('Citas')

    expect(sheet.getRow(1).values.slice(1)).toEqual(APPOINTMENT_CSV_HEADERS)
    expect(sheet.rowCount).toBe(3)
    expect(sheet.getRow(2).values.slice(1)).toEqual(toAppointmentTable(items).rows[0])
    // El documento conserva el cero inicial
    expect(sheet.getRow(2).getCell(5).value).toBe('0010617001')
  })

  it('CA2: el PDF es un documento valido con el listado', async () => {
    const blob = await exporterFactory.create('pdf').createBlob(items, meta)
    const text = await blobText(blob, 'latin1')

    expect(blob.type).toBe('application/pdf')
    expect(text.startsWith('%PDF-')).toBe(true)
    expect(text).toContain('Juan Perez')
    expect(text).toContain('Documento')
  })
})
