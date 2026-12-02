import httpClient, { USE_MOCK } from './httpClient';
import { MOCK_USERS } from './mockData';

export async function loginApi(username, password) {
  if (USE_MOCK) {
    const user = MOCK_USERS[username] || MOCK_USERS.quanly01;
    return { accessToken: 'mock-jwt-token', tokenType: 'Bearer', expiresIn: 28800, user };
  }
  const { data } = await httpClient.post('/auth/login', { username, password });
  return data;
}

export async function getMeApi() {
  if (USE_MOCK) {
    return MOCK_USERS.quanly01;
  }
  const { data } = await httpClient.get('/auth/me');
  return data;
}
