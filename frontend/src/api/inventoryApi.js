import httpClient, { USE_MOCK } from './httpClient';
import { MOCK_ALERTS } from './mockData';

export async function createReceiptApi(payload) {
  if (USE_MOCK) {
    return { receiptCode: 'PN-MOCK-001', receivedAt: new Date().toISOString(), lines: [], warnings: [] };
  }
  const { data } = await httpClient.post('/inventory/receipts', payload);
  return data;
}

export async function getStockApi({ productId, keyword, includeEmpty = false } = {}) {
  if (USE_MOCK) return [];
  const { data } = await httpClient.get('/inventory/stock', {
    params: { productId: productId || undefined, keyword: keyword || undefined, includeEmpty }
  });
  return data;
}

export async function getAlertsApi() {
  if (USE_MOCK) return MOCK_ALERTS;
  const { data } = await httpClient.get('/inventory/alerts');
  return data;
}

export async function createAdjustmentApi(payload) {
  if (USE_MOCK) {
    return { voucherCode: 'DC-MOCK-001', ...payload };
  }
  const { data } = await httpClient.post('/inventory/adjustments', payload);
  return data;
}
