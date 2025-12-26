import axios from 'axios'

const api = axios.create({
  baseURL: '/api',
  timeout: 10000
})

// 获取所有客户端
export const getClients = () => {
  return api.get('/clients')
}

// 获取客户端状态历史
export const getClientStatus = (name, start, end) => {
  return api.get('/client', {
    params: { name, start, end }
  })
}

// 获取掉线的客户端
export const getOfflineClients = () => {
  return api.get('/alert')
}

// 删除客户端
export const deleteClient = (name) => {
  return api.get('/delclient', {
    params: { name }
  })
}

// 控制客户端开关机
export const controlClient = (ip, action) => {
  return api.post('/control', null, {
    params: { ip, action }
  })
}

// 重命名客户端
export const renameClient = (ip, name) => {
  return api.post('/rename', null, {
    params: { ip, name }
  })
}

export default api
