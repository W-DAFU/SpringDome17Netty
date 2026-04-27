<template>
	<view class="chat-container">
		<!-- 顶部工具栏 -->
		<view class="toolbar">
			<text class="user-info">{{ loginInfo.userId }}（{{ loginInfo.userType }}）</text>
			<button size="mini" type="warn" @tap="logout">退出</button>
		</view>

		<!-- 消息记录区域 -->
		<scroll-view class="msg-list" scroll-y :scroll-top="scrollTop" @scrolltoupper="scrollTop=0">
			<view v-for="(item, index) in messages" :key="index" class="msg-item">
				<view :class="['bubble', item.from === loginInfo.userId ? 'self' : 'other']">
					<text class="sender">{{ item.from }}:</text>
					<!-- 文本消息 -->
					<text v-if="item.contentType === 'TEXT'" class="content">{{ item.content }}</text>
					<!-- 图片消息 -->
					<image v-if="item.contentType === 'IMAGE'" :src="item.content" mode="widthFix" style="width:200rpx;"/>
					<!-- 视频消息 -->
					<video v-if="item.contentType === 'VIDEO'" :src="item.content" style="width:300rpx;height:200rpx;"/>
					<!-- 卡片消息 -->
					<view v-if="item.contentType === 'CARD'" class="card">卡片内容...</view>
				</view>
				<text class="time">{{ formatTime(item.timestamp) }}</text>
			</view>
		</scroll-view>

		<!-- 发送消息区域 -->
		<view class="send-area">
			<!-- 仅平台管理员可见广播按钮 -->
			<view v-if="loginInfo.userType === 'PLATFORM'" class="broadcast-btns">
				<button size="mini" type="default" @tap="sendBroadcast('BROADCAST_USER')">通知用户</button>
				<button size="mini" type="default" @tap="sendBroadcast('BROADCAST_ENTERPRISE')">通知企业</button>
				<button size="mini" type="primary" @tap="sendBroadcast('BROADCAST_ALL')">通知所有人</button>
			</view>

			<!-- 点对点聊天输入 -->
			<view class="input-row">
				<input class="target-id" v-model="targetId" placeholder="对方ID（ent_xxx或user_id）" />
				<input class="input-msg" v-model="inputMsg" placeholder="输入消息..." confirm-type="send" @confirm="sendSingle" />
				<button size="mini" type="primary" @tap="sendSingle">发送</button>
			</view>
		</view>
	</view>
</template>

<script>
	import wsManager from '@/common/websocket.js';

	export default {
		data() {
			return {
				loginInfo: null,      // 当前登录用户信息
				targetId: '',         // 聊天目标 ID
				inputMsg: '',         // 输入的消息
				messages: [],         // 历史消息
				scrollTop: 0,         // 滚动位置
			};
		},
		onLoad() {
			// 获取登录信息
			this.loginInfo = uni.getStorageSync('loginInfo');
			if (!this.loginInfo || !this.loginInfo.token) {
				uni.redirectTo({ url: '/pages/login/login' });
				return;
			}
			// 初始化 WebSocket 连接
			this.initWebSocket();
		},
		onUnload() {
			// 页面卸载时主动关闭 WebSocket
			wsManager.close();
		},
		methods: {
			/**
			 * 初始化 WebSocket 并设置事件监听
			 */
			initWebSocket() {
				// 连接 WebSocket
				wsManager.connect(this.loginInfo.token);

				// 监听收到新消息
				wsManager.on('message', (msg) => {
					// 所有聊天消息（SINGLE / BROADCAST_*）都展示
					if (msg.type === 'SINGLE' || 
					    msg.type === 'BROADCAST_ENTERPRISE' || 
					    msg.type === 'BROADCAST_USER' || 
					    msg.type === 'BROADCAST_ALL') {
						this.messages.push(msg);
						// 滚动到底部
						this.$nextTick(() => {
							this.scrollTop = 99999;
						});
					} else if (msg.type === 'PING') {
						// 心跳回包，忽略
					}
				});

				// 连接成功提示
				wsManager.on('connected', () => {
					uni.showToast({ title: 'WebSocket 已连接', icon: 'success' });
				});

				// 连接断开提示
				wsManager.on('disconnected', () => {
					uni.showToast({ title: '连接断开', icon: 'none' });
				});
			},

			/**
			 * 点对点发送
			 */
			sendSingle() {
				if (!this.targetId.trim() || !this.inputMsg.trim()) {
					uni.showToast({ title: '请输入目标ID和消息', icon: 'none' });
					return;
				}
				const msg = {
					type: 'SINGLE',
					from: this.loginInfo.userId,
					to: this.targetId,
					contentType: 'TEXT',
					content: this.inputMsg,
					timestamp: Date.now()
				};
				wsManager.send(msg);
				// 将自己的消息加入列表（本地回显）
				this.messages.push(msg);
				this.inputMsg = '';
				this.$nextTick(() => {
					this.scrollTop = 99999;
				});
			},

			/**
			 * 平台管理员广播
			 * @param {string} broadcastType BROADCAST_USER / BROADCAST_ENTERPRISE / BROADCAST_ALL
			 */
			sendBroadcast(broadcastType) {
				if (!this.inputMsg.trim()) {
					uni.showToast({ title: '请输入广播内容', icon: 'none' });
					return;
				}
				const msg = {
					type: broadcastType,
					from: this.loginInfo.userId,
					contentType: 'TEXT',
					content: this.inputMsg,
					timestamp: Date.now()
				};
				wsManager.send(msg);
				// 本地回显自己的广播
				this.messages.push(msg);
				this.inputMsg = '';
				this.$nextTick(() => {
					this.scrollTop = 99999;
				});
			},

			/**
			 * 退出登录
			 */
			logout() {
				wsManager.close();
				uni.removeStorageSync('loginInfo');
				uni.redirectTo({ url: '/pages/login/login' });
			},

			/**
			 * 格式化时间戳
			 */
			formatTime(ts) {
				if (!ts) return '';
				const date = new Date(ts);
				const h = String(date.getHours()).padStart(2, '0');
				const m = String(date.getMinutes()).padStart(2, '0');
				const s = String(date.getSeconds()).padStart(2, '0');
				return `${h}:${m}:${s}`;
			}
		}
	};
</script>

<style>
	.chat-container {
		display: flex;
		flex-direction: column;
		height: 100vh;
	}
	.toolbar {
		display: flex;
		justify-content: space-between;
		align-items: center;
		padding: 20rpx;
		background-color: #fff;
		border-bottom: 1px solid #eee;
	}
	.user-info {
		font-size: 28rpx;
		font-weight: bold;
	}
	.msg-list {
		flex: 1;
		padding: 20rpx;
		background-color: #f3f3f3;
	}
	.msg-item {
		margin-bottom: 30rpx;
	}
	.bubble {
		max-width: 70%;
		padding: 15rpx 20rpx;
		border-radius: 15rpx;
		display: inline-block;
	}
	.self {
		background-color: #007aff;
		color: #fff;
		float: right;
	}
	.other {
		background-color: #fff;
		float: left;
	}
	.sender {
		font-size: 24rpx;
		color: #999;
		display: block;
	}
	.content {
		font-size: 30rpx;
	}
	.time {
		font-size: 20rpx;
		color: #aaa;
		clear: both;
		display: block;
		text-align: center;
	}
	.send-area {
		background-color: #fff;
		padding: 20rpx;
		border-top: 1px solid #eee;
	}
	.broadcast-btns {
		margin-bottom: 10rpx;
		display: flex;
		justify-content: space-around;
		flex-wrap: wrap;
	}
	.input-row {
		display: flex;
		align-items: center;
	}
	.target-id {
		width: 180rpx;
		height: 60rpx;
		border: 1px solid #ddd;
		border-radius: 8rpx;
		padding: 0 10rpx;
		font-size: 26rpx;
		margin-right: 10rpx;
	}
	.input-msg {
		flex: 1;
		height: 60rpx;
		border: 1px solid #ddd;
		border-radius: 8rpx;
		padding: 0 10rpx;
		font-size: 28rpx;
	}
	button {
		margin-left: 10rpx;
	}
</style>