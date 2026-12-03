import { useEffect, useState } from 'react';
import {
  AlertOctagon,
  AlertTriangle,
  Calendar,
  Clock,
  HelpCircle,
  PackageX
} from 'lucide-react';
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
    {
      key: 'lowStock',
      label: 'Thiếu hàng',
      desc: 'Dưới ngưỡng tối thiểu',
      count: alerts.lowStock?.length || 0,
      icon: PackageX,
      tone: 'rose'
    },
    {
      key: 'nearExpiry',
      label: 'Cận hạn',
      desc: 'Sắp hết hạn sử dụng',
      count: alerts.nearExpiry?.length || 0,
      icon: Clock,
      tone: 'amber'
    },
    {
      key: 'expired',
      label: 'Hết hạn',
      desc: 'Không thể bán trên POS',
      count: alerts.expired?.length || 0,
      icon: AlertOctagon,
      tone: 'red'
    },
    {
      key: 'thresholdNotSet',
      label: 'Chưa đặt ngưỡng',
      desc: 'Chưa cấu hình tối thiểu',
      count: alerts.thresholdNotSet?.length || 0,
      icon: HelpCircle,
      tone: 'slate'
    }
  ];

  const TONE_STYLES = {
    rose: {
      active: 'border-rose-400 bg-rose-50/90 ring-2 ring-rose-500/15',
      icon: 'bg-rose-100 text-rose-600',
      count: 'text-rose-700'
    },
    amber: {
      active: 'border-amber-400 bg-amber-50/90 ring-2 ring-amber-500/15',
      icon: 'bg-amber-100 text-amber-700',
      count: 'text-amber-700'
    },
    red: {
      active: 'border-red-400 bg-red-50/90 ring-2 ring-red-500/15',
      icon: 'bg-red-100 text-red-700',
      count: 'text-red-700'
    },
    slate: {
      active: 'border-slate-400 bg-slate-100/90 ring-2 ring-slate-500/15',
      icon: 'bg-slate-200/80 text-slate-700',
      count: 'text-slate-900'
    }
  };

  const currentList = alerts[activeTab] || [];

  return (
    <div className="space-y-5">
      {/* Header */}
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex items-center gap-3">
          <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-amber-50 text-amber-700 ring-1 ring-amber-200/70">
            <AlertTriangle className="h-5 w-5" />
          </div>
          <div>
            <h1 className="text-xl font-bold tracking-tight text-slate-900">Cảnh báo tồn kho</h1>
            <p className="text-xs text-slate-500">
              Giám sát sản phẩm thiếu hàng, lô cận hạn và lô đã quá hạn sử dụng
            </p>
          </div>
        </div>
        <div className="inline-flex items-center gap-1.5 rounded-full bg-white px-3.5 py-1.5 text-xs font-medium text-slate-600 ring-1 ring-slate-200">
          <Calendar className="h-3.5 w-3.5 text-slate-400" />
          Ngày nghiệp vụ: <strong className="text-slate-900">{formatDateVi(alerts.businessDate)}</strong>
        </div>
      </div>

      {/* 4 KPI Tab Cards */}
      <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-4">
        {tabs.map((tab) => {
          const Icon = tab.icon;
          const isActive = activeTab === tab.key;
          const tone = TONE_STYLES[tab.tone];
          return (
            <button
              key={tab.key}
              type="button"
              onClick={() => setActiveTab(tab.key)}
              className={`flex items-start justify-between rounded-2xl border p-4 text-left transition ${
                isActive
                  ? tone.active
                  : 'border-slate-200/80 bg-white shadow-card hover:border-slate-300 hover:bg-slate-50/50'
              }`}
            >
              <div>
                <div className="text-xs font-semibold text-slate-600">{tab.label}</div>
                <div className={`mt-1.5 text-2xl font-bold tabular-nums ${tone.count}`}>{tab.count}</div>
                <div className="mt-1 text-[11px] text-slate-500">{tab.desc}</div>
              </div>
              <div className={`flex h-9 w-9 shrink-0 items-center justify-center rounded-xl ${tone.icon}`}>
                <Icon className="h-4 w-4" />
              </div>
            </button>
          );
        })}
      </div>

      {/* Table */}
      {currentList.length === 0 ? (
        <EmptyState message="Không có cảnh báo nào trong mục này" />
      ) : (
        <div className="overflow-hidden rounded-2xl border border-slate-200/80 bg-white shadow-card">
          <div className="overflow-x-auto">
            <table className="min-w-full divide-y divide-slate-100 text-sm">
              <thead className="bg-slate-50/80 text-left text-[11px] font-semibold uppercase tracking-wider text-slate-500">
                {activeTab === 'lowStock' && (
                  <tr>
                    <th className="px-4 py-3.5">SKU</th>
                    <th className="px-4 py-3.5">Sản phẩm</th>
                    <th className="px-4 py-3.5 text-right">Tồn bán được</th>
                    <th className="px-4 py-3.5 text-right">Ngưỡng tối thiểu</th>
                  </tr>
                )}
                {activeTab === 'nearExpiry' && (
                  <tr>
                    <th className="px-4 py-3.5">SKU</th>
                    <th className="px-4 py-3.5">Mã lô</th>
                    <th className="px-4 py-3.5">Hạn sử dụng</th>
                    <th className="px-4 py-3.5 text-right">Còn (ngày)</th>
                    <th className="px-4 py-3.5 text-right">Tồn còn lại</th>
                  </tr>
                )}
                {activeTab === 'expired' && (
                  <tr>
                    <th className="px-4 py-3.5">SKU</th>
                    <th className="px-4 py-3.5">Mã lô</th>
                    <th className="px-4 py-3.5">Hạn sử dụng</th>
                    <th className="px-4 py-3.5 text-right">Quá hạn (ngày)</th>
                    <th className="px-4 py-3.5 text-right">Tồn còn lại</th>
                  </tr>
                )}
                {activeTab === 'thresholdNotSet' && (
                  <tr>
                    <th className="px-4 py-3.5">SKU</th>
                    <th className="px-4 py-3.5">Sản phẩm</th>
                  </tr>
                )}
              </thead>
              <tbody className="divide-y divide-slate-100">
                {activeTab === 'lowStock' &&
                  currentList.map((item) => (
                    <tr key={item.productId} className="hover:bg-slate-50/60">
                      <td className="px-4 py-3.5">
                        <span className="rounded-md bg-slate-100 px-2 py-0.5 font-mono text-xs font-semibold text-slate-700">
                          {item.sku}
                        </span>
                      </td>
                      <td className="px-4 py-3.5 font-semibold text-slate-900">{item.name}</td>
                      <td className="px-4 py-3.5 text-right font-bold tabular-nums text-rose-600">
                        {item.sellableQty}
                      </td>
                      <td className="px-4 py-3.5 text-right tabular-nums text-slate-600">
                        {item.minStockThreshold}
                      </td>
                    </tr>
                  ))}

                {activeTab === 'nearExpiry' &&
                  currentList.map((item) => (
                    <tr key={item.batchId} className="hover:bg-slate-50/60">
                      <td className="px-4 py-3.5">
                        <span className="rounded-md bg-slate-100 px-2 py-0.5 font-mono text-xs font-semibold text-slate-700">
                          {item.sku}
                        </span>
                      </td>
                      <td className="px-4 py-3.5 font-mono font-semibold text-slate-800">{item.batchCode}</td>
                      <td className="px-4 py-3.5 tabular-nums text-slate-700">{formatDateVi(item.expiryDate)}</td>
                      <td className="px-4 py-3.5 text-right">
                        <span className="inline-flex rounded-full bg-amber-100 px-2.5 py-0.5 text-xs font-bold tabular-nums text-amber-800">
                          {item.daysToExpiry} ngày
                        </span>
                      </td>
                      <td className="px-4 py-3.5 text-right font-semibold tabular-nums text-slate-900">
                        {item.qty}
                      </td>
                    </tr>
                  ))}

                {activeTab === 'expired' &&
                  currentList.map((item) => (
                    <tr key={item.batchId} className="bg-rose-50/40 hover:bg-rose-50/70">
                      <td className="px-4 py-3.5">
                        <span className="rounded-md bg-white px-2 py-0.5 font-mono text-xs font-semibold text-slate-700 ring-1 ring-slate-200">
                          {item.sku}
                        </span>
                      </td>
                      <td className="px-4 py-3.5 font-mono font-semibold text-slate-800">{item.batchCode}</td>
                      <td className="px-4 py-3.5 tabular-nums text-slate-700">{formatDateVi(item.expiryDate)}</td>
                      <td className="px-4 py-3.5 text-right">
                        <span className="inline-flex rounded-full bg-rose-100 px-2.5 py-0.5 text-xs font-bold tabular-nums text-rose-700">
                          {item.daysToExpiry} ngày
                        </span>
                      </td>
                      <td className="px-4 py-3.5 text-right font-semibold tabular-nums text-slate-900">
                        {item.qty}
                      </td>
                    </tr>
                  ))}

                {activeTab === 'thresholdNotSet' &&
                  currentList.map((item) => (
                    <tr key={item.productId} className="hover:bg-slate-50/60">
                      <td className="px-4 py-3.5">
                        <span className="rounded-md bg-slate-100 px-2 py-0.5 font-mono text-xs font-semibold text-slate-700">
                          {item.sku}
                        </span>
                      </td>
                      <td className="px-4 py-3.5 font-semibold text-slate-900">{item.name}</td>
                    </tr>
                  ))}
              </tbody>
            </table>
          </div>
        </div>
      )}
    </div>
  );
}
