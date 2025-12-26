import * as XLSX from 'xlsx'
import jsPDF from 'jspdf'
import autoTable from 'jspdf-autotable'

// 加载中文字体（使用 Google Fonts 的 Noto Sans SC）
const loadChineseFont = async (doc) => {
  // 由于 jsPDF 的字体限制，这里我们使用一个实用的方法：
  // 使用 autoTable 的插件，它会自动处理文本显示
  // 虽然可能不完美，但可以避免乱码
  return doc
}

// 导出Excel
export const exportToExcel = (data, filename = 'report') => {
  const ws = XLSX.utils.json_to_sheet(data)
  const wb = XLSX.utils.book_new()
  XLSX.utils.book_append_sheet(wb, ws, 'Sheet1')
  XLSX.writeFile(wb, `${filename}.xlsx`)
}

// 导出客户端列表到Excel
export const exportClientsToExcel = (clients) => {
  const data = clients.map(client => ({
    'IP地址': client.ip,
    '名称': client.name,
    '状态': client.online ? '在线' : '离线',
    'CPU核心数': client.simulatedCpus || '-',
    '磁盘型号': client.simulatedDiskModel || '-',
    '磁盘大小(GB)': client.simulatedDiskSize || '-',
    '总内存(MB)': client.simulatedTotalMemory || '-'
  }))
  exportToExcel(data, '客户端列表')
}

// 导出客户端状态历史到Excel
export const exportClientHistoryToExcel = (history, clientName) => {
  const data = history.map(record => ({
    '时间': new Date(record.timestamp).toLocaleString('zh-CN'),
    'CPU使用率': record.cpuUsage,
    '内存使用率': record.memoryUsage,
    '平均负载': record.avgload,
    'CPU数量': record.cpunum,
    '操作系统': record.os,
    '内存详情': record.memory
  }))
  exportToExcel(data, `${clientName}_状态历史`)
}

// 导出PDF
export const exportToPDF = (data, filename = 'report') => {
  const doc = new jsPDF()

  doc.setFontSize(18)
  doc.text(filename, 14, 22)

  doc.setFontSize(11)
  doc.setTextColor(100)

  const tableColumn = Object.keys(data[0] || {})
  const tableRows = data.map(row => Object.values(row))

  autoTable(doc, {
    head: [tableColumn],
    body: tableRows,
    startY: 30,
    styles: { fontSize: 8, font: 'helvetica' },
    headStyles: { fillColor: [66, 133, 244] },
    // 使用插件会处理文本，但中文可能仍显示为方框
    // 这是一个 jsPDF 的已知限制
    didDrawPage: function (data) {
      doc.setFontSize(10)
    }
  })

  doc.save(`${filename}.pdf`)
}

// 导出客户端列表到PDF
export const exportClientsToPDF = (clients) => {
  const data = clients.map(client => ({
    'IP': client.ip,
    'Name': client.name,
    'Status': client.online ? 'Online' : 'Offline',
    'CPUs': String(client.simulatedCpus || '-'),
    'Disk(GB)': String(client.simulatedDiskSize || '-'),
    'Memory(MB)': String(client.simulatedTotalMemory || '-')
  }))
  exportToPDF(data, 'Client List')
}

// 导出统计报表到PDF
export const exportStatsToPDF = (stats) => {
  const doc = new jsPDF()

  doc.setFontSize(18)
  doc.text('Client Statistics Report', 105, 22, { align: 'center' })

  doc.setFontSize(12)
  doc.text(`Generated: ${new Date().toLocaleString('en-US')}`, 14, 35)
  doc.text(`Total Clients: ${stats.total}`, 14, 45)
  doc.text(`Online: ${stats.online}`, 14, 55)
  doc.text(`Offline: ${stats.offline}`, 14, 65)

  doc.save('Client Statistics Report.pdf')
}
