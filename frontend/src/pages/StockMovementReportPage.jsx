import { useEffect, useState } from 'react';
import { ArrowLeftRight, Calendar } from 'lucide-react';
import { getStockMovementReportApi } from '../api/reportApi';
import { EmptyState, ErrorBanner, LoadingState } from '../components/StatusState';
import { formatDateVi, getCurrentMonthRange } from '../utils/format';

// Màn 10: Báo cáo Nhập–Xuất–Tồn (mặc định từ ngày 1 của tháng đến hôm nay)
export default function StockMovementReportPage() {
  const defaultRange = getCurrentMonthRange();
  const [from, setFrom] = useState(defaultRange.from);
  const [to, setTo] = useState(defaultRange.to);
  const [queryRange, setQueryRange] = useState(defaultRange);

  const [report, setReport] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  useEffect(() => {
    let active = true;
    setLoading(true);
    setError(null);
    getStockMovementReportApi(queryRange.from, queryRange.to)
      .then((res) => {
        if (active) setReport(res);
      })
      .catch((err) => {
        if (active) {
          setError(err);
          setReport(null);
        }
      })
      .finally(() => {
        if (active) setLoading(false);
      });
    return () => {
      active = false;
    };
  }, [queryRange]);

  function handleSubmit(e) {
    e.preventDefault();
    setQueryRange({ from, to });
  }

  const rows = report?.rows || [];

  return (
    <div className="space-y-5">
      {/* Header */}
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex items-center gap-3">
          <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-emerald-50 text-emerald-700 ring-1 ring-emerald-200/70">
            <ArrowLeftRight className="h-5 w-5" />
          </div>
          <div>
            <h1 className="text-xl font-bold tracking-tight text-slate-900">Báo cáo Nhập – Xuất – Tồn</h1>
            <p className="text-xs text-slate-500">
              Theo dõi biến động tồn đầu kỳ, nhập kho, xuất bán, điều chỉnh và tồn cuối kỳ
            </p>
          </div>
        </div>
        {report && (
          <div className="inline-flex items-center gap-1.5 rounded-full bg-white px-3.5 py-1.5 text-xs font-medium text-slate-600 ring-1 ring-slate-200">
            <Calendar className="h-3.5 w-3.5 text-slate-400" />
            Kỳ: <strong className="text-slate-900">{formatDateVi(report.from)} – {formatDateVi(report.to)}</strong>
          </div>
        )}
      </div>

      {/* Date filter */}
      <form
        onSubmit={handleSubmit}
        className="flex flex-wrap items-end gap-3 rounded-2xl border border-slate-200/80 bg-white p-4 shadow-card"
      >
        <div>
          <label className="block text-xs font-semibold text-slate-600">Từ ngày</label>
          <input
            type="date"
            value={from}
            onChange={(e) => setFrom(e.target.value)}
            required
            className="mt-1.5 rounded-xl border border-slate-300 px-3 py-2 text-sm focus:border-emerald-500 focus:outline-none focus:ring-2 focus:ring-emerald-500/20"
          />
        </div>
        <div>
          <label className="block text-xs font-semibold text-slate-600">Đến ngày</label>
          <input
            type="date"
            value={to}
            onChange={(e) => setTo(e.target.value)}
            required
            className="mt-1.5 rounded-xl border border-slate-300 px-3 py-2 text-sm focus:border-emerald-500 focus:outline-none focus:ring-2 focus:ring-emerald-500/20"
          />
        </div>
        <button
          type="submit"
          className="rounded-xl bg-emerald-600 px-5 py-2 text-sm font-semibold text-white shadow-sm transition hover:bg-emerald-700"
        >
          Xem báo cáo
        </button>
      </form>

      <ErrorBanner error={error} />

      {loading ? (
        <LoadingState />
      ) : rows.length === 0 ? (
        <EmptyState />
      ) : (
        <div className="overflow-hidden rounded-2xl border border-slate-200/80 bg-white shadow-card">
          <div className="overflow-x-auto">
            <table className="min-w-full divide-y divide-slate-100 text-sm">
              <thead className="bg-slate-50/80 text-left text-[11px] font-semibold uppercase tracking-wider text-slate-500">
                <tr>
                  <th className="px-4 py-3.5">SKU</th>
                  <th className="px-4 py-3.5">Sản phẩm</th>
                  <th className="px-4 py-3.5">ĐVT</th>
                  <th className="px-4 py-3.5 text-right">Đầu kỳ</th>
                  <th className="px-4 py-3.5 text-right">Nhập</th>
                  <th className="px-4 py-3.5 text-right">Xuất bán</th>
                  <th className="px-4 py-3.5 text-right">ĐC tăng</th>
                  <th className="px-4 py-3.5 text-right">ĐC giảm</th>
                  <th className="px-4 py-3.5 text-right">Cuối kỳ</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 tabular-nums">
                {rows.map((row) => (
                  <tr key={row.productId} className="hover:bg-slate-50/60">
                    <td className="px-4 py-3">
                      <span className="rounded-md bg-slate-100 px-2 py-0.5 font-mono text-xs font-semibold text-slate-700">
                        {row.sku}
                      </span>
                    </td>
                    <td className="px-4 py-3 font-semibold text-slate-900">{row.name}</td>
                    <td className="px-4 py-3 text-slate-500">{row.baseUnit}</td>
                    <td className="px-4 py-3 text-right text-slate-700">{row.openingQty}</td>
                    <td className="px-4 py-3 text-right font-semibold text-emerald-700">
                      {row.receiptQty}
                    </td>
                    <td className="px-4 py-3 text-right font-semibold text-sky-700">
                      {row.saleQty}
                    </td>
                    <td className="px-4 py-3 text-right text-slate-700">{row.adjustInQty}</td>
                    <td className="px-4 py-3 text-right font-semibold text-rose-600">
                      {row.adjustOutQty}
                    </td>
                    <td className="px-4 py-3 text-right font-bold text-slate-900">
                      {row.closingQty}
                    </td>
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
