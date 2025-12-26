<template>
  <div class="clients-view">
    <el-card shadow="hover">
      <template #header>
        <div class="card-header">
          <span>客户端列表</span>
          <div class="header-actions">
            <el-button type="primary" @click="exportExcel">
              <el-icon><Download /></el-icon>
              导出Excel
            </el-button>
            <el-button type="success" @click="exportPDF">
              <el-icon><Document /></el-icon>
              导出PDF
            </el-button>
          </div>
        </div>
      </template>

      <!-- 搜索栏 -->
      <div class="search-bar">
        <el-input
          v-model="searchText"
          placeholder="搜索IP或名称"
          clearable
          style="width: 300px"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>
        <el-select v-model="statusFilter" placeholder="状态筛选" clearable style="width: 150px; margin-left: 10px">
          <el-option label="全部" value="" />
          <el-option label="在线" value="online" />
          <el-option label="离线" value="offline" />
        </el-select>
      </div>

      <!-- 表格 -->
      <el-table
        :data="filteredClients"
        v-loading="loading"
        stripe
        style="margin-top: 20px"
        :default-sort="{ prop: 'online', order: 'descending' }"
      >
        <el-table-column prop="ip" label="IP地址" width="150" />
        <el-table-column prop="name" label="名称" width="150">
          <template #default="{ row }">
            <el-link type="primary" @click="handleViewDetail(row)">
              {{ row.name }}
            </el-link>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="100" sortable>
          <template #default="{ row }">
            <el-tag :type="row.online ? 'success' : 'danger'">
              {{ row.online ? '在线' : '离线' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="simulatedCpus" label="CPU核心" width="100" align="center" />
        <el-table-column prop="simulatedTotalMemory" label="内存(MB)" width="120" align="center" />
        <el-table-column prop="simulatedDiskSize" label="磁盘(GB)" width="120" align="center" />
        <el-table-column prop="simulatedDiskModel" label="磁盘型号" min-width="200" show-overflow-tooltip />
        <el-table-column label="操作" width="250" fixed="right">
          <template #default="{ row }">
            <el-button size="small" @click="handleViewDetail(row)">
              <el-icon><View /></el-icon>
              详情
            </el-button>
            <el-button size="small" type="primary" @click="handleRename(row)">
              <el-icon><Edit /></el-icon>
              重命名
            </el-button>
            <el-button
              size="small"
              :type="row.online ? 'warning' : 'success'"
              @click="handleControl(row)"
            >
              <el-icon><Switch /></el-icon>
              {{ row.online ? '关机' : '开机' }}
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <!-- 分页 -->
      <div style="margin-top: 20px; text-align: right">
        <el-pagination
          v-model:current-page="currentPage"
          v-model:page-size="pageSize"
          :page-sizes="[10, 20, 50, 100]"
          :total="filteredClients.length"
          layout="total, sizes, prev, pager, next, jumper"
        />
      </div>
    </el-card>

    <!-- 重命名对话框 -->
    <el-dialog v-model="renameDialogVisible" title="重命名客户端" width="400px">
      <el-form :model="renameForm" label-width="80px">
        <el-form-item label="IP地址">
          <el-input v-model="renameForm.ip" disabled />
        </el-form-item>
        <el-form-item label="原名称">
          <el-input v-model="renameForm.oldName" disabled />
        </el-form-item>
        <el-form-item label="新名称">
          <el-input v-model="renameForm.newName" placeholder="请输入新名称" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="renameDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="confirmRename">确定</el-button>
      </template>
    </el-dialog>

    <!-- 控制确认对话框 -->
    <el-dialog v-model="controlDialogVisible" title="确认操作" width="400px">
      <el-alert
        :title="`确定要${controlAction === 'on' ? '开机' : '关机'}吗？`"
        :type="controlAction === 'on' ? 'success' : 'warning'"
        :closable="false"
        show-icon
      >
        <p>IP: {{ controlForm.ip }}</p>
        <p>名称: {{ controlForm.name }}</p>
      </el-alert>
      <template #footer>
        <el-button @click="controlDialogVisible = false">取消</el-button>
        <el-button :type="controlAction === 'on' ? 'success' : 'warning'" @click="confirmControl">
          确定
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { controlClient, renameClient } from '../api'
import { exportClientsToExcel, exportClientsToPDF } from '../utils/export'

const props = defineProps({
  clients: {
    type: Array,
    default: () => []
  },
  loading: Boolean
})

const emit = defineEmits(['refresh', 'view-detail'])

const searchText = ref('')
const statusFilter = ref('')
const currentPage = ref(1)
const pageSize = ref(20)
const renameDialogVisible = ref(false)
const controlDialogVisible = ref(false)
const renameForm = ref({ ip: '', oldName: '', newName: '' })
const controlForm = ref({ ip: '', name: '' })
const controlAction = ref('on')

// 过滤后的客户端
const filteredClients = computed(() => {
  let result = [...props.clients]

  if (searchText.value) {
    const search = searchText.value.toLowerCase()
    result = result.filter(c =>
      c.ip.toLowerCase().includes(search) ||
      c.name.toLowerCase().includes(search)
    )
  }

  if (statusFilter.value === 'online') {
    result = result.filter(c => c.online)
  } else if (statusFilter.value === 'offline') {
    result = result.filter(c => !c.online)
  }

  return result
})

// 分页后的数据
const paginatedClients = computed(() => {
  const start = (currentPage.value - 1) * pageSize.value
  const end = start + pageSize.value
  return filteredClients.value.slice(start, end)
})

// 查看详情
const handleViewDetail = (client) => {
  emit('view-detail', client)
}

// 重命名
const handleRename = (client) => {
  renameForm.value = {
    ip: client.ip,
    oldName: client.name,
    newName: ''
  }
  renameDialogVisible.value = true
}

// 确认重命名
const confirmRename = async () => {
  if (!renameForm.value.newName.trim()) {
    ElMessage.warning('请输入新名称')
    return
  }

  try {
    await renameClient(renameForm.value.ip, renameForm.value.newName)
    ElMessage.success('重命名成功')
    renameDialogVisible.value = false
    emit('refresh')
  } catch (error) {
    ElMessage.error('重命名失败: ' + error.message)
  }
}

// 控制开关机
const handleControl = (client) => {
  controlForm.value = {
    ip: client.ip,
    name: client.name
  }
  controlAction.value = client.online ? 'off' : 'on'
  controlDialogVisible.value = true
}

// 确认控制
const confirmControl = async () => {
  try {
    await controlClient(controlForm.value.ip, controlAction.value)
    ElMessage.success('操作成功')
    controlDialogVisible.value = false
    emit('refresh')
  } catch (error) {
    ElMessage.error('操作失败: ' + error.message)
  }
}

// 导出Excel
const exportExcel = () => {
  exportClientsToExcel(props.clients)
  ElMessage.success('导出Excel成功')
}

// 导出PDF
const exportPDF = () => {
  exportClientsToPDF(props.clients)
  ElMessage.success('导出PDF成功')
}
</script>

<style scoped>
.clients-view {
  height: 100%;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-weight: bold;
}

.header-actions {
  display: flex;
  gap: 10px;
}

.search-bar {
  display: flex;
  align-items: center;
}
</style>
