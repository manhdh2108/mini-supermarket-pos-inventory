import httpClient, { USE_MOCK } from './httpClient';

export async function getRevenueReportApi(from, to) {
  if (USE_MOCK) {
    return { from, to, orderCount: 0, netRevenue: 0, taxAmount: 0, grossSales: 0, costOfGoods: 0, grossProfit: 0, days: [] };
  }
  const { data } = await httpClient.get('/reports/revenue', { params: { from, to } });
  return data;
}

export async function getStockMovementReportApi(from, to) {
  if (USE_MOCK) {
    return { from, to, rows: [] };
  }
  const { data } = await httpClient.get('/reports/stock-movement', { params: { from, to } });
  return data;
}
