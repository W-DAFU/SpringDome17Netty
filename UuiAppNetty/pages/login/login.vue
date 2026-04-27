<template>
	<view class="container">
		<view class="login-box">
			<text class="title">🔐 登录聊天系统</text>

			<view class="form-item">
				<text class="label">用户 ID</text>
				<input class="input" v-model="userId" placeholder="例如：user001 或 ent_abc 或 admin001" />
				<text class="tip">企业 ID 请以 ent_ 开头，管理员无特殊前缀要求</text>
			</view>

			<view class="form-item">
				<text class="label">身份类型</text>
				<radio-group @change="onTypeChange">
					<label class="radio"><radio value="USER" :checked="userType === 'USER'" /> 普通用户</label>
					<label class="radio"><radio value="ENTERPRISE" :checked="userType === 'ENTERPRISE'" /> 企业</label>
					<label class="radio"><radio value="PLATFORM" :checked="userType === 'PLATFORM'" /> 平台管理员</label>
				</radio-group>
			</view>

			<button class="btn" @tap="doLogin" :disabled="!userId">登录并连接</button>
			<text class="error" v-if="errorMsg">{{ errorMsg }}</text>
		</view>
	</view>
</template>

<script>
	import { getToken } from '@/common/api.js';

	export default {
		data() {
			return {
				userId: '',
				userType: 'USER',
				errorMsg: ''
			};
		},
		methods: {
			onTypeChange(e) {
				this.userType = e.detail.value;
			},
			async doLogin() {
				if (!this.userId.trim()) {
					this.errorMsg = '请输入用户 ID';
					return;
				}
				// 企业 ID 校验
				if (this.userType === 'ENTERPRISE' && !this.userId.startsWith('ent_')) {
					this.errorMsg = '企业 ID 必须以 ent_ 开头';
					return;
				}
				uni.showLoading({ title: '登录中...' });
				try {
					const token = await getToken(this.userId, this.userType);
					console.log('获取 Token 成功:', token);
					uni.setStorageSync('loginInfo', {
						userId: this.userId,
						userType: this.userType,
						token
					});
					uni.hideLoading();
					uni.redirectTo({ url: '/pages/chat/chat' });
				} catch (e) {
					uni.hideLoading();
					this.errorMsg = '登录失败，请检查网络或身份';
					console.error(e);
				}
			}
		}
	};
</script>

 

<style>
	.container {
		display: flex;
		flex-direction: column;
		align-items: center;
		justify-content: center;
		height: 100vh;
		background-color: #f0f2f5;
	}
	.login-box {
		width: 650rpx;
		background-color: #fff;
		padding: 40rpx;
		border-radius: 20rpx;
		box-shadow: 0 4rpx 12rpx rgba(0,0,0,0.1);
	}
	.title {
		font-size: 40rpx;
		font-weight: bold;
		text-align: center;
		margin-bottom: 40rpx;
	}
	.form-item {
		margin-bottom: 30rpx;
	}
	.label {
		font-size: 28rpx;
		color: #333;
		margin-bottom: 10rpx;
		display: block;
	}
	.input {
		height: 80rpx;
		border: 1px solid #ddd;
		border-radius: 10rpx;
		padding: 0 20rpx;
		font-size: 30rpx;
	}
	.tip {
		font-size: 24rpx;
		color: #999;
	}
	.radio {
		margin-right: 30rpx;
		font-size: 28rpx;
	}
	.btn {
		background-color: #007aff;
		color: #fff;
		font-size: 32rpx;
		border-radius: 10rpx;
		margin-top: 20rpx;
	}
	.error {
		color: red;
		font-size: 26rpx;
		margin-top: 10rpx;
		display: block;
		text-align: center;
	}
</style>