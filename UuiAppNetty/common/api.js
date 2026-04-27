// common/api.js
// 后端 Spring Boot 监控接口基础地址（开发环境）
const BASE_URL = 'http://192.168.0.5:8080'; // 请改成你电脑局域网 IP（或 localhost）

/**
 * 封装请求
 */
function request(url, method = 'GET', data = null) {
	return new Promise((resolve, reject) => {
		uni.request({
			url: BASE_URL + url,
			method,
			data,
			success: (res) => {
				if (res.statusCode === 200) {
					resolve(res.data);
				} else {
					reject(res.data);
				}
			},
			fail: (err) => reject(err)
		});
	});
}

/**
 * 获取登录 Token
 * @param {string} userId 用户 ID（企业请以 ent_ 开头）
 * @param {string} type   USER 或 ENTERPRISE
 * @returns {Promise<string>} token
 */
export function getToken(userId, type) {
	return request(`/monitor/token?userId=${userId}&type=${type}&expireMs=86400000`);
}