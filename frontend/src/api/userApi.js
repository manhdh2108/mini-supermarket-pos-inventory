import httpClient from './httpClient';

// Lấy danh sách tài khoản nhân viên (chỉ MANAGER)
export async function listUsersApi() {
  const { data } = await httpClient.get('/users');
  return data;
}

// Tạo tài khoản nhân viên mới (chỉ MANAGER)
export async function createUserApi(payload) {
  const { data } = await httpClient.post('/users', payload);
  return data;
}

// Khóa hoặc mở khóa tài khoản nhân viên (chỉ MANAGER)
export async function updateUserStatusApi(userId, isActive) {
  const { data } = await httpClient.patch(`/users/${userId}/status`, { isActive });
  return data;
}
