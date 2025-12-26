<template>
  <div class="offline-view">
    <el-card shadow="hover">
      <template #header>
        <div class="card-header">
          <span>离线告警</span>
          <el-button type="primary" @click="handleRefresh">
            <el-icon><Refresh /></el-icon>
            刷新
          </el-button>
        </div>
      </template>

      <el-empty v-if="!loading && offlineClients.length === 0" description="暂无离线客户端" />

      <el-table
        v-else
        :data="offlineClients"
        v-loading="loading"
        stripe
        style="margin-top: 20px"
      >
        <el-table-column prop="ip" label="IP地址" width="200" />
        <el-table-column prop="name" label="名称" width="200" />
        <el-table-column label="状态" width="100">
          <template #default>
            <el-tag type="danger" effect="dark">离线</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200">
          <template #default="{ row }">
            <el-button size="small" type="success" @click="handleBoot(row)">
              <el-icon><Switch /></el-icon>
              开机
            </el-button>
            <el-button size="small" type="danger" @click="handleDelete(row)">
              <el-icon><Delete /></el-icon>
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 统计信息 -->
      <el-alert
        v-if="offlineClients.length > 0"
        :title="`当前有 ${offlineClients.length} 个客户端离线`"
        type="warning"
        :closable="false"
        show-icon
        style="margin-top: 20px"
      />
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getOfflineClients, deleteClient, controlClient } from '../api'

const emit = defineEmits(['refresh'])

const loading = ref(false)
const offlineClients = ref([])

// 刷新
const handleRefresh = () => {
  emit('refresh')
}

// 加载离线客户端
const loadOfflineClients = async () => {
  loading.value = true
  try {
    const res = await getOfflineClients()
    offlineClients.value = res.data
  } catch (error) {
    ElMessage.error('加载失败: ' + error.message)
  } finally {
    loading.value = false
  }
}

// 开机
const handleBoot = async (client) => {
  try {
    await ElMessageBox.confirm(
      `确定要开机客户端 ${client.name} (${client.ip}) 吗？`,
      '确认开机',
      { type: 'warning' }
    )
    await controlClient(client.ip, 'on')
    ElMessage.success('开机命令已发送')
    loadOfflineClients()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('开机失败: ' + error.message)
    }
  }
}

// 删除
const handleDelete = async (client) => {
  try {
    await ElMessageBox.confirm(
      `确定要删除客户端 ${client.name} (${client.ip}) 吗？`,
      '确认删除',
      { type: 'error' }
    )
    await deleteClient(client.name)
    ElMessage.success('删除成功')
    loadOfflineClients()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error('删除失败: ' + error.message)
    }
  }
}

onMounted(() => {
  loadOfflineClients()
})
</script>

<style scoped>
.offline-view {
  height: 100%;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-weight: bold;
}
</style>
