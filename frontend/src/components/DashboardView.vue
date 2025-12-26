<template>
  <div class="dashboard">
    <!-- 统计卡片 -->
    <el-row :gutter="20" style="margin-bottom: 20px">
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-content">
            <div class="stat-icon total">
              <el-icon><Monitor /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ stats.total }}</div>
              <div class="stat-label">总客户端</div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-content">
            <div class="stat-icon online">
              <el-icon><CircleCheck /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ stats.online }}</div>
              <div class="stat-label">在线</div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-content">
            <div class="stat-icon offline">
              <el-icon><CircleClose /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ stats.offline }}</div>
              <div class="stat-label">离线</div>
            </div>
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-content">
            <div class="stat-icon rate">
              <el-icon><DataLine /></el-icon>
            </div>
            <div class="stat-info">
              <div class="stat-value">{{ onlineRate }}%</div>
              <div class="stat-label">在线率</div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- 图表区域 -->
    <el-row :gutter="20">
      <el-col :span="12">
        <el-card shadow="hover">
          <template #header>
            <div class="card-header">
              <span>客户端状态分布</span>
              <el-button text @click="exportPDF">导出PDF</el-button>
            </div>
          </template>
          <div ref="pieChartRef" style="height: 400px"></div>
        </el-card>
      </el-col>
      <el-col :span="12">
        <el-card shadow="hover">
          <template #header>
            <div class="card-header">
              <span>站点树</span>
            </div>
          </template>
          <div class="site-tree">
            <el-tree
              :data="treeData"
              :props="treeProps"
              default-expand-all
              :expand-on-click-node="false"
            >
              <template #default="{ node, data }">
                <span class="tree-node">
                  <el-icon v-if="data.type === 'client'">
                    <Monitor :style="{ color: data.online ? '#67C23A' : '#F56C6C' }" />
                  </el-icon>
                  <span>{{ node.label }}</span>
                  <el-tag v-if="data.type === 'client'" :type="data.online ? 'success' : 'danger'" size="small">
                    {{ data.online ? '在线' : '离线' }}
                  </el-tag>
                </span>
              </template>
            </el-tree>
          </div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import * as echarts from 'echarts'
import { exportStatsToPDF } from '../utils/export'

const props = defineProps({
  clients: {
    type: Array,
    default: () => []
  },
  loading: Boolean
})

const emit = defineEmits(['refresh'])

const pieChartRef = ref(null)
let pieChart = null

// 统计数据
const stats = computed(() => {
  const total = props.clients.length
  const online = props.clients.filter(c => c.online).length
  const offline = total - online
  return { total, online, offline }
})

// 在线率
const onlineRate = computed(() => {
  if (stats.value.total === 0) return 0
  return ((stats.value.online / stats.value.total) * 100).toFixed(1)
})

// 树形数据
const treeData = computed(() => {
  // 按IP前三段分组
  const groups = {}
  props.clients.forEach(client => {
    const prefix = client.ip.substring(0, client.ip.lastIndexOf('.'))
    if (!groups[prefix]) {
      groups[prefix] = []
    }
    groups[prefix].push(client)
  })

  return Object.keys(groups).map(prefix => ({
    label: `${prefix}.x`,
    type: 'group',
    children: groups[prefix].map(client => ({
      label: `${client.ip} (${client.name})`,
      type: 'client',
      online: client.online,
      ...client
    }))
  }))
})

const treeProps = {
  children: 'children',
  label: 'label'
}

// 初始化饼图
const initPieChart = () => {
  if (!pieChartRef.value) return

  pieChart = echarts.init(pieChartRef.value)
  updatePieChart()

  window.addEventListener('resize', () => {
    pieChart?.resize()
  })
}

// 更新饼图
const updatePieChart = () => {
  if (!pieChart) return

  const option = {
    tooltip: {
      trigger: 'item',
      formatter: '{a} <br/>{b}: {c} ({d}%)'
    },
    legend: {
      orient: 'vertical',
      left: 'left'
    },
    series: [
      {
        name: '客户端状态',
        type: 'pie',
        radius: ['40%', '70%'],
        avoidLabelOverlap: false,
        itemStyle: {
          borderRadius: 10,
          borderColor: '#fff',
          borderWidth: 2
        },
        label: {
          show: true,
          formatter: '{b}: {c} ({d}%)'
        },
        emphasis: {
          label: {
            show: true,
            fontSize: 20,
            fontWeight: 'bold'
          }
        },
        data: [
          { value: stats.value.online, name: '在线', itemStyle: { color: '#67C23A' } },
          { value: stats.value.offline, name: '离线', itemStyle: { color: '#F56C6C' } }
        ]
      }
    ]
  }

  pieChart.setOption(option)
}

// 导出PDF
const exportPDF = () => {
  exportStatsToPDF(stats.value)
}

// 监听clients变化
watch(() => props.clients, () => {
  updatePieChart()
}, { deep: true })

onMounted(() => {
  initPieChart()
})
</script>

<style scoped>
.dashboard {
  padding: 0;
}

.stat-card {
  border-radius: 8px;
}

.stat-content {
  display: flex;
  align-items: center;
  gap: 20px;
}

.stat-icon {
  width: 60px;
  height: 60px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 28px;
  color: #fff;
}

.stat-icon.total {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}

.stat-icon.online {
  background: linear-gradient(135deg, #84fab0 0%, #8fd3f4 100%);
}

.stat-icon.offline {
  background: linear-gradient(135deg, #ff9a9e 0%, #fecfef 100%);
}

.stat-icon.rate {
  background: linear-gradient(135deg, #f6d365 0%, #fda085 100%);
}

.stat-info {
  flex: 1;
}

.stat-value {
  font-size: 32px;
  font-weight: bold;
  color: #303133;
  margin-bottom: 5px;
}

.stat-label {
  font-size: 14px;
  color: #909399;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-weight: bold;
}

.site-tree {
  height: 400px;
  overflow-y: auto;
}

.tree-node {
  display: flex;
  align-items: center;
  gap: 8px;
  flex: 1;
}
</style>
