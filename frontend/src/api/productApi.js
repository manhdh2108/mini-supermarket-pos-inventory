import httpClient, { USE_MOCK } from './httpClient';
import { MOCK_LOOKUP, MOCK_PRODUCTS } from './mockData';

export async function lookupProductApi(barcode, quantity = 1) {
  if (USE_MOCK) return MOCK_LOOKUP;
  const { data } = await httpClient.get('/products/lookup', { params: { barcode, quantity } });
  return data;
}

export async function getProductsApi({ keyword = '', page = 0, size = 20, includeInactive = false } = {}) {
  if (USE_MOCK) {
    return { items: MOCK_PRODUCTS, page, size, totalItems: MOCK_PRODUCTS.length };
  }
  const { data } = await httpClient.get('/products', {
    params: { keyword: keyword || undefined, page, size, includeInactive }
  });
  return data;
}

export async function getProductDetailApi(id) {
  if (USE_MOCK) {
    return MOCK_PRODUCTS.find((p) => p.productId === Number(id)) || MOCK_PRODUCTS[0];
  }
  const { data } = await httpClient.get(`/products/${id}`);
  return data;
}

export async function createProductApi(payload) {
  if (USE_MOCK) {
    return { ...payload, productId: Date.now(), isActive: true, hasLayers: false };
  }
  const { data } = await httpClient.post('/products', payload);
  return data;
}

export async function updateProductApi(id, payload) {
  if (USE_MOCK) {
    return { ...payload, productId: Number(id), hasLayers: true };
  }
  const { data } = await httpClient.put(`/products/${id}`, payload);
  return data;
}
