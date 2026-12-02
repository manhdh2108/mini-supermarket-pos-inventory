import { useEffect, useState } from 'react';
import { getAlertsApi } from '../api/inventoryApi';
import { EmptyState, ErrorBanner, LoadingState } from '../components/StatusState';
import { formatDateVi } from '../utils/format';

// Màn 6: Cảnh báo kho với 4 tab (Thiếu hàng, Cận hạn, Hết hạn, Chưa thiết lập ngưỡng)
export default function AlertsPage() {
  const [alerts, setAlerts] = useState(null);
  const [activeTab, setActiveTab] = useState('lowStock');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  useEffect(() => {
    let active = true;
    setLoading(true);
    setError(null);
    getAlertsApi()
      .then((res) => {
        if (active) setAlerts(res);
      })
      .catch((err) => {
        if (active) setError(err);
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, []);

  if (loading) return <LoadingState />;
  if (error) return <ErrorBanner error={error} />;
  if (!alerts) return <EmptyState />;

  const tabs = [
    { key: 'lowStock', label: 'Thiếu hàng', count: alerts.lowStock?.length || 0 },
    { key: 'nearExpiry', label: 'Cận hạn', count: alerts.nearExpiry?.length || 0 },
    { key: 'expired', label: 'Hết hạn', count: alerts.expired?.length || 0 },
    { key: 'thresholdNotSet', label: 'Chưa thiết lập ngưỡng', count: alerts.thresholdNotSet?.length || 0 }
  ];

  const currentList = alerts[activeTab] || [];

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <h1 className="text-xl font-bold text-slate-800">Cảnh báo tồn kho</h1>
        <span className="text-xs text-slate-500">Ngày nghiệp vụ: {formatDateVi(alerts.businessDate)}</span>
      </div>

      <div className="flex flex-wrap gap-2 border-b border-slate-200 pb-2">
        {tabs.map((tab) => (
          <button
            key={tab.key}
            type="button"
            onClick={() => setActiveTab(tab.key)}
            className={`rounded-md px-4 py-2 text-sm font-medium transition ${
              activeTab === tab.key
                ? 'bg-emerald-600 text-white'
                : 'bg-white text-slate-700 hover:bg-slate-100'
            }`}
          >
            {tab.label}{' '}
            <span
              className={`ml-1 rounded-full px-2 py-0.5 text-xs ${
                activeTab === tab.key ? 'bg-emerald-700 text-white' : 'bg-slate-200 text-slate-700'
              }`}
            >
              {tab.count}
            </span>
          </button>
        ))}
      </div>

      {currentList.length === 0 ? (
        <EmptyState />
      ) : (
        <div className="overflow-x-auto rounded-lg border border-slate-200 bg-white">
          <table className="min-w-full divide-y divide-slate-200 text-sm">
            <thead className="bg-slate-50 text-left text-xs uppercase text-slate-600">
              {activeTab === 'lowStock' && (
                <tr>
                  <th className="px-4 py-3">SKU</th>
                  <th className="px-4 py-3">Sản phẩm</th>
                  <th className="px-4 py-3 text-right">Tồn bán được</th>
                  <th className="px-4 py-3 text-right">Ngưỡng tối thiểu</th>
                </tr>
              )}
              {activeTab === 'nearExpiry' && (
                <tr>
                  <th className="px-4 py-3">SKU</th>
                  <th className="px-4 py-3">Mã lô</th>
                  <th className="px-4 py-3">Hạn sử dụng</th>
                  <th className="px-4 py-3 text-right">Còn (ngày)</th>
                  <th className="px-4 py-3 text-right">Tồn còn lại</th>
                </tr>
              )}
              {activeTab === 'expired' && (
                <tr>
                  <th className="px-4 py-3">SKU</th>
                  <th className="px-4 py-3">Mã lô</th>
                  <th className="px-4 py-3">Hạn sử dụng</th>
                  <th className="px-4 py-3 text-right">Quá hạn (ngày)</th>
                  <th className="px-4 py-3 text-right">Tồn còn lại</th>
                </tr>
              )}
              {activeTab === 'thresholdNotSet' && (
                <tr>
                  <th className="px-4 py-3">SKU</th>
                  <th className="px-4 py-3">Sản phẩm</th>
                </tr>
              )}
            </thead>
            <tbody className="divide-y divide-slate-100">
              {activeTab === 'lowStock' &&
                currentList.map((item) => (
                  <tr key={item.productId}>
                    <td className="px-4 py-3 font-mono">{item.sku}</td>
                    <td className="px-4 py-3 font-medium">{item.name}</td>
                    <td className="px-4 py-3 text-right font-semibold text-red-600">{item.sellableQty}</td>
                    <td className="px-4 py-3 text-right">{item.minStockThreshold}</td>
                  </tr>
                ))}

              {activeTab === 'nearExpiry' &&
                currentList.map((item) => (
                  <tr key={item.batchId}>
                    <td className="px-4 py-3 font-mono">{item.sku}</td>
                    <td className="px-4 py-3 font-mono font-medium">{item.batchCode}</td>
                    <td className="px-4 py-3">{formatDateVi(item.expiryDate)}</td>
                    <td className="px-4 py-3 text-right font-semibold text-amber-700">{item.daysToExpiry}</td>
                    <td className="px-4 py-3 text-right">{item.qty}</td>
                  </tr>
                ))}

              {activeTab === 'expired' &&
                currentList.map((item) => (
                  <tr key={item.batchId} className="bg-red-50/40">
                    <td className="px-4 py-3 font-mono">{item.sku}</td>
                    <td className="px-4 py-3 font-mono font-medium">{item.batchCode}</td>
                    <td className="px-4 py-3">{formatDateVi(item.expiryDate)}</td>
                    <td className="px-4 py-3 text-right font-semibold text-red-600">{item.daysToExpiry}</td>
                    <td className="px-4 py-3 text-right">{item.qty}</td>
                  </tr>
                ))}

              {activeTab === 'thresholdNotSet' &&
                currentList.map((item) => (
                  <tr key={item.productId}>
                    <td className="px-4 py-3 font-mono">{item.sku}</td>
                    <td className="px-4 py-3 font-medium">{item.name}</td>
                  </tr>
                ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
