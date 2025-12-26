export class WebSocketClient {
  constructor(url, onMessage, onError, onOpen, onClose) {
    this.url = url
    this.ws = null
    this.reconnectTimer = null
    this.onMessage = onMessage
    this.onError = onError
    this.onOpen = onOpen
    this.onClose = onClose
    this.reconnectDelay = 3000
    this.isManualClose = false
  }

  connect() {
    try {
      this.ws = new WebSocket(this.url)

      this.ws.onopen = () => {
        console.log('WebSocket 连接成功')
        if (this.onOpen) this.onOpen()
        this.clearReconnectTimer()
      }

      this.ws.onmessage = (event) => {
        try {
          const data = JSON.parse(event.data)
          if (this.onMessage) this.onMessage(data)
        } catch (error) {
          console.error('解析消息失败:', error)
        }
      }

      this.ws.onerror = (error) => {
        console.error('WebSocket 错误:', error)
        if (this.onError) this.onError(error)
      }

      this.ws.onclose = () => {
        console.log('WebSocket 连接关闭')
        if (this.onClose) this.onClose()
        this.scheduleReconnect()
      }
    } catch (error) {
      console.error('WebSocket 连接失败:', error)
      if (this.onError) this.onError(error)
      this.scheduleReconnect()
    }
  }

  send(data) {
    if (this.ws && this.ws.readyState === WebSocket.OPEN) {
      this.ws.send(JSON.stringify(data))
    }
  }

  close() {
    this.isManualClose = true
    this.clearReconnectTimer()
    if (this.ws) {
      this.ws.close()
    }
  }

  scheduleReconnect() {
    if (!this.isManualClose && !this.reconnectTimer) {
      this.reconnectTimer = setTimeout(() => {
        console.log('尝试重新连接 WebSocket...')
        this.connect()
      }, this.reconnectDelay)
    }
  }

  clearReconnectTimer() {
    if (this.reconnectTimer) {
      clearTimeout(this.reconnectTimer)
      this.reconnectTimer = null
    }
  }
}
