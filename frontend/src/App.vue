<template>
  <div id="app">
    <el-container style="height: 100vh">
      <!-- 侧边栏 -->
      <el-aside width="250px" style="background: #304156; color: #fff">
        <div class="logo">
          <el-icon><Monitor /></el-icon>
          <span>机群监管系统</span>
        </div>
        <el-menu
          :default-active="activeMenu"
          background-color="#304156"
          text-color="#bfcbd9"
          active-text-color="#409EFF"
          @select="handleMenuSelect"
        >
          <el-menu-item index="dashboard">
            <el-icon><DataAnalysis /></el-icon>
            <span>监控面板</span>
          </el-menu-item>
          <el-menu-item index="clients">
            <el-icon><Monitor /></el-icon>
            <span>客户端列表</span>
          </el-menu-item>
          <el-menu-item index="offline">
            <el-icon><Warning /></el-icon>
            <span>离线告警</span>
          </el-menu-item>
        </el-menu>
      </el-aside>

      <!-- 主内容区 -->
      <el-container>
        <!-- 顶部导航 -->
        <el-header style="background: #fff; border-bottom: 1px solid #e6e6e6; display: flex; align-items: center; justify-content: space-between">
          <div style="font-size: 18px; font-weight: bold">{{ pageTitle }}</div>
          <div style="display: flex; align-items: center; gap: 20px">
            <el-tag :type="wsConnected ? 'success' : 'danger'" effect="dark">
              {{ wsConnected ? '已连接' : '未连接' }}
            </el-tag>
            <el-button @click="refreshData" :loading="loading">
              <el-icon><Refresh /></el-icon>
              刷新
            </el-button>
          </div>
        </el-header>

        <!-- 内容区 -->
        <el-main style="padding: 20px; background: #f0f2f5">
          <dashboard-view
            v-if="activeMenu === 'dashboard'"
            :clients="clients"
            :loading="loading"
            @refresh="refreshData"
          />
          <clients-view
            v-if="activeMenu === 'clients'"
            :clients="clients"
            :loading="loading"
            @refresh="refreshData"
            @view-detail="viewClientDetail"
          />
          <offline-view
            v-if="activeMenu === 'offline'"
            :loading="loading"
            @refresh="refreshOfflineClients"
          />
        </el-main>
      </el-container>
    </el-container>

    <!-- 客户端详情对话框 -->
    <el-dialog
      v-model="detailDialogVisible"
      :title="`客户端详情 - ${selectedClient?.name}`"
      width="80%"
      @close="closeDetailDialog"
    >
      <client-detail
        v-if="selectedClient"
        :client="selectedClient"
      />
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getClients, getOfflineClients } from './api'
import { WebSocketClient } from './utils/websocket'
import DashboardView from './components/DashboardView.vue'
import ClientsView from './components/ClientsView.vue'
import OfflineView from './components/OfflineView.vue'
import ClientDetail from './components/ClientDetail.vue'

const activeMenu = ref('dashboard')
const clients = ref([])
const offlineClients = ref([])
const loading = ref(false)
const wsConnected = ref(false)
const wsClient = ref(null)
const detailDialogVisible = ref(false)
const selectedClient = ref(null)

const pageTitle = computed(() => {
  const titles = {
    dashboard: '监控面板',
    clients: '客户端列表',
    offline: '离线告警'
  }
  return titles[activeMenu.value]
})

// 菜单选择
const handleMenuSelect = (index) => {
  activeMenu.value = index
}

// 刷新数据
const refreshData = async () => {
  loading.value = true
  try {
    const [clientsRes, offlineRes] = await Promise.all([
      getClients(),
      getOfflineClients()
    ])
    clients.value = clientsRes.data
    offlineClients.value = offlineRes.data
    ElMessage.success('数据刷新成功')
  } catch (error) {
    ElMessage.error('数据刷新失败: ' + error.message)
  } finally {
    loading.value = false
  }
}

// 刷新离线客户端
const refreshOfflineClients = async () => {
  loading.value = true
  try {
    const res = await getOfflineClients()
    offlineClients.value = res.data
    ElMessage.success('数据刷新成功')
  } catch (error) {
    ElMessage.error('数据刷新失败: ' + error.message)
  } finally {
    loading.value = false
  }
}

// 查看客户端详情
const viewClientDetail = (client) => {
  selectedClient.value = client
  detailDialogVisible.value = true
}

// 关闭详情对话框
const closeDetailDialog = () => {
  detailDialogVisible.value = false
  selectedClient.value = null
}

// WebSocket消息处理
const handleWSMessage = (data) => {
  console.log('收到WebSocket消息:', data)

  if (data.type === 'CLIENT_ONLINE') {
    ElMessage.success(`客户端 ${data.name} 上线`)
    refreshData()
  } else if (data.type === 'OFF_LINE') {
    ElMessage.warning(`客户端 ${data.name} 下线`)
    refreshData()
  }
}

// 初始化WebSocket
const initWebSocket = () => {
  wsClient.value = new WebSocketClient(
    'ws://localhost:9092/ws',
    handleWSMessage,
    (error) => {
      console.error('WebSocket错误:', error)
      wsConnected.value = false
    },
    () => {
      wsConnected.value = true
      ElMessage.success('WebSocket连接成功')
    },
    () => {
      wsConnected.value = false
      ElMessage.warning('WebSocket连接断开')
    }
  )

  wsClient.value.connect()
}

// 组件挂载
onMounted(() => {
  refreshData()
  initWebSocket()
})

// 组件卸载
onUnmounted(() => {
  if (wsClient.value) {
    wsClient.value.close()
  }
})
</script>

<style scoped>
#app {
  font-family: 'Microsoft YaHei', Arial, sans-serif;
}

.logo {
  height: 60px;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
  font-weight: bold;
  gap: 10px;
  border-bottom: 1px solid #1f2d3d;
}

.logo .el-icon {
  font-size: 24px;
}

:deep(.el-menu) {
  border-right: none;
}

:deep(.el-main) {
  overflow-y: auto;
}
</style>
