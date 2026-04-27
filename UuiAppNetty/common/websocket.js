// common/websocket.js
/**
 * WebSocket 管理类
 * 负责连接、心跳、消息收发、重连等
 */
class WebSocketManager {
	constructor() {
		this.socketTask = null;       // uni.connectSocket 返回的 SocketTask
		this.url = '';               // WebSocket 地址
		this.isConnected = false;    // 连接状态
		this.heartbeatTimer = null;  // 心跳定时器
		this.reconnectTimer = null;  // 重连定时器
		this.reconnectAttempts = 0;  // 重连次数
		this.maxReconnect = 10;      // 最大重连次数
		this.listeners = {};         // 自定义事件监听
	}

	/**
	 * 连接 WebSocket
	 * @param {string} token JWT 令牌
	 */
	connect(token) {
		// 拼接带 token 的 WebSocket 地址（注意：后端端口是 9090，路径 /ws）
		this.url = `ws://192.168.0.5:9090/ws?token=${token}`; // 请修改为实际地址

		// 关闭旧连接
		if (this.socketTask) {
			this.socketTask.close();
			this.socketTask = null;
		}

		// 创建连接
		this.socketTask = uni.connectSocket({
			url: this.url,
			success: () => console.log('WebSocket 创建中...'),
			fail: (err) => {
				console.error('WebSocket 创建失败', err);
				this.reconnect();
			}
		});

		// 监听连接打开
		this.socketTask.onOpen(() => {
			console.log('WebSocket 已连接');
			this.isConnected = true;
			this.reconnectAttempts = 0;
			this.startHeartbeat();
			this.emit('connected');
		});

		// 监听消息
		this.socketTask.onMessage((res) => {
			console.log('收到消息:', res.data);
			try {
				const msg = JSON.parse(res.data);
				this.emit('message', msg);
			} catch (e) {
				console.warn('非 JSON 消息，忽略');
			}
		});

		// 监听关闭
		this.socketTask.onClose(() => {
			console.log('WebSocket 连接关闭');
			this.isConnected = false;
			this.stopHeartbeat();
			this.socketTask = null;
			this.emit('disconnected');
			// 被动关闭才重连（主动关闭不重连）
			if (this.reconnectAttempts < this.maxReconnect) {
				this.reconnect();
			}
		});

		// 监听错误
		this.socketTask.onError((err) => {
			console.error('WebSocket 错误:', err);
			this.isConnected = false;
			this.stopHeartbeat();
			this.emit('error', err);
		});
	}

	/**
	 * 发送消息（JSON 字符串）
	 */
	send(data) {
		if (this.isConnected && this.socketTask) {
			const json = JSON.stringify(data);
			this.socketTask.send({
				data: json,
				success: () => {
					console.log('发送成功:', json);
				},
				fail: (err) => {
					console.error('发送失败', err);
					uni.showToast({ title: '发送失败', icon: 'none' });
				}
			});
		} else {
			uni.showToast({ title: '未连接', icon: 'none' });
		}
	}

	/**
	 * 主动关闭连接（用户退出时调用）
	 */
	close() {
		this.reconnectAttempts = this.maxReconnect; // 阻止重连
		this.stopHeartbeat();
		if (this.socketTask) {
			this.socketTask.close();
			this.socketTask = null;
		}
		this.isConnected = false;
	}

	/**
	 * 重连逻辑
	 */
	reconnect() {
		if (this.reconnectTimer) return;
		this.reconnectTimer = setTimeout(() => {
			this.reconnectTimer = null;
			if (!this.isConnected && this.reconnectAttempts < this.maxReconnect) {
				this.reconnectAttempts++;
				console.log(`尝试重连 ${this.reconnectAttempts}/${this.maxReconnect}`);
				this.connect(this.url.split('token=')[1]); // 重新用 token 连接
			}
		}, 3000);
	}

	/**
	 * 心跳保活（每 2 分钟发一个 PING 帧，保持读空闲不超时）
	 */
	startHeartbeat() {
		this.stopHeartbeat();
		this.heartbeatTimer = setInterval(() => {
			if (this.isConnected) {
				// 发送应用层心跳（后端可忽略）
				this.send({ type: 'PING' });
			}
		}, 120000);
	}

	stopHeartbeat() {
		if (this.heartbeatTimer) {
			clearInterval(this.heartbeatTimer);
			this.heartbeatTimer = null;
		}
	}

	/**
	 * 事件监听
	 */
	on(event, callback) {
		if (!this.listeners[event]) this.listeners[event] = [];
		this.listeners[event].push(callback);
	}

	emit(event, data) {
		if (this.listeners[event]) {
			this.listeners[event].forEach(cb => cb(data));
		}
	}
}

// 单例导出
export default new WebSocketManager();