import httpClient, { USE_MOCK } from './httpClient';
import { MOCK_QUOTE } from './mockData';

export async function quoteOrderApi(items) {
  if (USE_MOCK) return MOCK_QUOTE;
  const { data } = await httpClient.post('/pos/orders/quote', { items });
  return data;
}

export async function completeOrderApi(payload, idempotencyKey) {
  if (USE_MOCK) {
    return { orderId: 1, orderCode: 'HD-MOCK-000001', ...MOCK_QUOTE };
  }
  const { data } = await httpClient.post('/pos/orders/complete', payload, {
    headers: { 'Idempotency-Key': idempotencyKey }
  });
  return data;
}

export async function getOrderReceiptApi(orderId) {
  if (USE_MOCK) {
    return { storeName: 'Siêu thị Mini PSE', printedAt: new Date().toISOString(), orderId: Number(orderId), ...MOCK_QUOTE };
  }
  const { data } = await httpClient.get(`/pos/orders/${orderId}/receipt`);
  return data;
}
