<template>
  <div class="client-detail">
    <!-- 基本信息 -->
    <el-descriptions title="基本信息" :column="2" border>
      <el-descriptions-item label="IP地址">{{ client.ip }}</el-descriptions-item>
      <el-descriptions-item label="名称">{{ client.name }}</el-descriptions-item>
      <el-descriptions-item label="状态">
        <el-tag :type="client.online ? 'success' : 'danger'">
          {{ client.online ? '在线' : '离线' }}
        </el-tag>
      </el-descriptions-item>
      <el-descriptions-item label="CPU核心数">{{ client.simulatedCpus }}</el-descriptions-item>
      <el-descriptions-item label="总内存">{{ client.simulatedTotalMemory }} MB</el-descriptions-item>
      <el-descriptions-item label="磁盘大小">{{ client.simulatedDiskSize }} GB</el-descriptions-item>
      <el-descriptions-item label="磁盘型号" :span="2">{{ client.simulatedDiskModel }}</el-descriptions-item>
    </el-descriptions>

    <!-- 时间范围选择 -->
    <div style="margin-top: 20px">
      <el-date-picker
        v-model="timeRange"
        type="datetimerange"
        range-separator="至"
        start-placeholder="开始时间"
        end-placeholder="结束时间"
        @change="handleTimeChange"
      />
      <el-button type="primary" @click="loadHistory" :loading="loading" style="margin-left: 10px">
        查询
      </el-button>
      <el-button @click="exportHistory" :disabled="history.length === 0">
        <el-icon><Download /></el-icon>
        导出历史
      </el-button>
    </div>

    <!-- 历史数据表格 -->
    <el-table
      :data="history"
      v-loading="loading"
      stripe
      style="margin-top: 20px"
      max-height="400"
    >
      <el-table-column label="时间" width="180">
        <template #default="{ row }">
          {{ new Date(row.timestamp).toLocaleString('zh-CN') }}
        </template>
      </el-table-column>
      <el-table-column prop="cpuUsage" label="CPU使用率" width="120" />
      <el-table-column prop="memoryUsage" label="内存使用率" width="120" />
      <el-table-column prop="cpunum" label="CPU数量" width="100" />
      <el-table-column prop="avgload" label="平均负载" width="100" />
      <el-table-column prop="os" label="操作系统" min-width="200" show-overflow-tooltip />
      <el-table-column prop="memory" label="内存详情" min-width="200" show-overflow-tooltip />
      <el-table-column prop="diskStorage" label="磁盘信息" min-width="300" show-overflow-tooltip />
    </el-table>

    <!-- 图表 -->
    <div v-if="history.length > 0" style="margin-top: 20px">
      <el-card shadow="hover">
        <template #header>
          <span>CPU和内存使用率趋势</span>
        </template>
        <div ref="chartRef" style="height: 400px"></div>
      </el-card>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted, onUnmounted } from 'vue'
import { ElMessage } from 'element-plus'
import * as echarts from 'echarts'
import { getClientStatus } from '../api'
import { exportClientHistoryToExcel } from '../utils/export'

const props = defineProps({
  client: {
    type: Object,
    required: true
  }
})

const loading = ref(false)
const timeRange = ref([])
const history = ref([])
const chartRef = ref(null)
let chart = null

// 默认时间范围：最近1小时
const defaultTimeRange = () => {
  const end = Date.now()
  const start = end - 60 * 60 * 1000  // 改为1小时
  return [start, end]
}

// 处理时间变化
const handleTimeChange = (value) => {
  if (value) {
    timeRange.value = value
  }
}

// 加载历史数据
const loadHistory = async () => {
  if (!timeRange.value || timeRange.value.length !== 2) {
    ElMessage.warning('请选择时间范围')
    return
  }

  loading.value = true
  try {
    const [start, end] = timeRange.value
    const starttime = new Date(start).getTime()
    const endtime = new Date(end).getTime()

    console.log('查询历史数据:', { name: props.client.name, starttime, endtime })

    const res = await getClientStatus(props.client.name, starttime, endtime)
    history.value = res.data.reverse()

    console.log('返回的历史数据:', history.value)
    console.log('数据长度:', history.value.length)

    if (history.value.length > 0) {
      console.log('第一条数据:', history.value[0])
      initChart()
    } else {
      ElMessage.warning('暂无数据')
    }
  } catch (error) {
    console.error('加载历史数据失败:', error)
    ElMessage.error('加载历史数据失败: ' + error.message)
  } finally {
    loading.value = false
  }
}

// 导出历史
const exportHistory = () => {
  if (history.value.length === 0) {
    ElMessage.warning('暂无历史数据')
    return
  }
  exportClientHistoryToExcel(history.value, props.client.name)
  ElMessage.success('导出成功')
}

// 初始化图表
const initChart = () => {
  console.log('initChart 被调用')
  console.log('chartRef.value:', chartRef.value)

  if (!chartRef.value) {
    console.error('chartRef.value 为空，无法初始化图表')
    return
  }

  if (!chart) {
    console.log('创建新的 ECharts 实例')
    chart = echarts.init(chartRef.value)
  } else {
    console.log('使用已存在的 ECharts 实例')
  }

  const times = history.value.map(item =>
    new Date(item.timestamp).toLocaleTimeString('zh-CN')
  )
  // CPU使用率格式: "45.5%" -> 提取数字部分
  const cpuUsage = history.value.map(item => {
    const match = item.cpuUsage?.match(/(\d+\.?\d*)%/)
    const value = match ? parseFloat(match[1]) : 0
    console.log(`CPU: ${item.cpuUsage} -> ${value}`)
    return value
  })
  // 内存使用率格式: "26624/65536MB (40.6%)" -> 提取括号内的百分比
  const memoryUsage = history.value.map(item => {
    const match = item.memoryUsage?.match(/\((\d+\.?\d*)%\)/)
    const value = match ? parseFloat(match[1]) : 0
    console.log(`Memory: ${item.memoryUsage} -> ${value}`)
    return value
  })

  console.log('图表数据:', { times, cpuUsage, memoryUsage })

  const option = {
    tooltip: {
      trigger: 'axis'
    },
    legend: {
      data: ['CPU使用率', '内存使用率']
    },
    grid: {
      left: '3%',
      right: '4%',
      bottom: '3%',
      containLabel: true
    },
    xAxis: {
      type: 'category',
      boundaryGap: false,
      data: times
    },
    yAxis: {
      type: 'value',
      axisLabel: {
        formatter: '{value}%'
      }
    },
    series: [
      {
        name: 'CPU使用率',
        type: 'line',
        data: cpuUsage,
        smooth: true,
        itemStyle: { color: '#409EFF' }
      },
      {
        name: '内存使用率',
        type: 'line',
        data: memoryUsage,
        smooth: true,
        itemStyle: { color: '#67C23A' }
      }
    ]
  }

  chart.setOption(option)
}

const handleResize = () => {
  chart?.resize()
}

onMounted(() => {
  timeRange.value = defaultTimeRange()
  loadHistory()
  window.addEventListener('resize', handleResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  chart?.dispose()
})
</script>

<style scoped>
.client-detail {
  padding: 10px;
}
</style>
