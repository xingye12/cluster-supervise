# 分布式机群监管系统 - 前端

这是分布式机群监管系统的前端部分，基于 Vue 3 + Element Plus + ECharts 实现。

## 功能特性

### 核心功能
- **监控面板**: 实时显示客户端统计信息、在线率、状态分布饼图
- **站点树**: 按IP段分组展示客户端树形结构
- **客户端列表**: 显示所有客户端，支持搜索、筛选、排序
- **离线告警**: 查看离线客户端，支持开机和删除操作
- **客户端详情**: 查看客户端详细信息和历史状态数据
- **数据可视化**: CPU和内存使用率趋势图、状态分布饼图
- **实时推送**: WebSocket连接，实时接收客户端上下线消息

### 管理功能
- **开关机控制**: 远程控制客户端开机/关机
- **重命名**: 修改客户端名称
- **数据查询**: 按时间范围查询客户端历史状态
- **报表导出**: 支持导出Excel和PDF格式报表

## 技术栈

- **框架**: Vue 3 (Composition API)
- **UI组件**: Element Plus
- **图表**: ECharts 5
- **HTTP客户端**: Axios
- **WebSocket**: 原生WebSocket API
- **构建工具**: Vite
- **报表导出**: XLSX, jsPDF, jsPDF-AutoTable

## 目录结构

```
frontend/
├── src/
│   ├── components/         # Vue组件
│   │   ├── DashboardView.vue   # 监控面板
│   │   ├── ClientsView.vue     # 客户端列表
│   │   ├── OfflineView.vue     # 离线告警
│   │   └── ClientDetail.vue    # 客户端详情
│   ├── api/               # API接口
│   │   └── index.js            # API封装
│   ├── utils/             # 工具函数
│   │   ├── websocket.js        # WebSocket客户端
│   │   └── export.js           # 导出功能
│   ├── App.vue            # 根组件
│   └── main.js            # 入口文件
├── public/                # 静态资源
├── index.html             # HTML模板
├── vite.config.js         # Vite配置
└── package.json           # 依赖配置
```

## 安装和运行

### 1. 安装依赖

```bash
cd frontend
npm install
```

### 2. 启动开发服务器

```bash
npm run dev
```

前端服务将在 http://localhost:5173 启动

### 3. 启动后端服务

在两个终端中分别启动：

```bash
# 终端1: 启动WebServer (HTTP + WebSocket)
cd WebServer
mvn spring-boot:run

# 终端2: 启动SocketServer
cd SocketServer
mvn spring-boot:run
```

### 4. 访问系统

打开浏览器访问: http://localhost:5173

## API接口配置

前端的API代理配置在 `vite.config.js`:

```javascript
proxy: {
  '/api': {
    target: 'http://localhost:10641',  // WebServer端口
    changeOrigin: true,
    rewrite: (path) => path.replace(/^\/api/, '')
  }
}
```

WebSocket连接地址在 `src/App.vue` 中配置:

```javascript
wsClient.value = new WebSocketClient(
  'ws://localhost:9092/ws',  // WebSocket地址
  ...
)
```

## 使用说明

### 监控面板
- 显示总客户端数、在线数、离线数、在线率
- 饼图展示客户端状态分布
- 树形结构展示所有客户端

### 客户端列表
- 搜索：支持按IP或名称搜索
- 筛选：按在线/离线状态筛选
- 排序：点击列标题排序
- 操作：
  - 详情：查看客户端详细信息和历史数据
  - 重命名：修改客户端名称
  - 开关机：远程控制客户端

### 离线告警
- 显示所有离线客户端
- 支持开机和删除操作

### 客户端详情
- 查看客户端基本信息
- 选择时间范围查询历史数据
- 查看CPU和内存使用率趋势图
- 导出历史数据到Excel

### 报表导出
- **Excel导出**: 导出客户端列表、历史数据
- **PDF导出**: 导出统计报表、客户端列表

## 开发说明

### 添加新功能

1. 在 `src/api/index.js` 添加API接口
2. 创建新的Vue组件
3. 在 `App.vue` 中注册路由和菜单

### 样式定制

Element Plus主题色可以在 `src/main.js` 中配置：

```javascript
app.use(ElementPlus, {
  locale: zhCn,
  // 可以添加主题配置
})
```

### WebSocket消息格式

服务器推送的WebSocket消息格式：

```json
{
  "ip": "192.168.3.5",
  "name": "5OKYIGNR",
  "type": "CLIENT_ONLINE"  // 或 "OFF_LINE"
}
```

## 构建生产版本

```bash
npm run build
```

构建产物在 `dist/` 目录，可以部署到任何静态文件服务器。

## 故障排除

### WebSocket连接失败
- 检查WebServer是否启动
- 确认WebSocket端口9092未被占用
- 检查浏览器控制台的错误信息

### API请求失败
- 检查后端服务是否启动在10641端口
- 检查浏览器控制台的网络请求
- 确认Vite代理配置正确

### 图表不显示
- 检查ECharts是否正确加载
- 确认数据格式正确
- 检查浏览器控制台是否有错误

## 浏览器兼容性

- Chrome/Edge: 推荐
- Firefox: 支持
- Safari: 支持

建议使用现代浏览器以获得最佳体验。
