import { useEffect, useState } from 'react';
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
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <h1 className="text-xl font-bold text-slate-800">Báo cáo Nhập – Xuất – Tồn</h1>
        {report && (
          <span className="text-xs text-slate-500">
            Kỳ: {formatDateVi(report.from)} – {formatDateVi(report.to)}
          </span>
        )}
      </div>

      <form onSubmit={handleSubmit} className="flex flex-wrap items-end gap-3 rounded-lg border border-slate-200 bg-white p-4">
        <div>
          <label className="block text-xs font-medium text-slate-600">Từ ngày</label>
          <input
            type="date"
            value={from}
            onChange={(e) => setFrom(e.target.value)}
            required
            className="mt-1 rounded-md border border-slate-300 px-3 py-1.5 text-sm"
          />
        </div>
        <div>
          <label className="block text-xs font-medium text-slate-600">Đến ngày</label>
          <input
            type="date"
            value={to}
            onChange={(e) => setTo(e.target.value)}
            required
            className="mt-1 rounded-md border border-slate-300 px-3 py-1.5 text-sm"
          />
        </div>
        <button
          type="submit"
          className="rounded-md bg-emerald-600 px-4 py-2 text-sm font-medium text-white hover:bg-emerald-700"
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
        <div className="overflow-x-auto rounded-lg border border-slate-200 bg-white">
          <table className="min-w-full divide-y divide-slate-200 text-sm">
            <thead className="bg-slate-50 text-left text-xs uppercase text-slate-600">
              <tr>
                <th className="px-4 py-3">SKU</th>
                <th className="px-4 py-3">Sản phẩm</th>
                <th className="px-4 py-3">ĐVT</th>
                <th className="px-4 py-3 text-right">Đầu kỳ</th>
                <th className="px-4 py-3 text-right">Nhập</th>
                <th className="px-4 py-3 text-right">Xuất bán</th>
                <th className="px-4 py-3 text-right">ĐC tăng</th>
                <th className="px-4 py-3 text-right">ĐC giảm</th>
                <th className="px-4 py-3 text-right">Cuối kỳ</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {rows.map((row) => (
                <tr key={row.productId}>
                  <td className="px-4 py-3 font-mono font-medium">{row.sku}</td>
                  <td className="px-4 py-3 font-medium text-slate-800">{row.name}</td>
                  <td className="px-4 py-3 text-slate-600">{row.baseUnit}</td>
                  <td className="px-4 py-3 text-right">{row.openingQty}</td>
                  <td className="px-4 py-3 text-right text-emerald-700">{row.receiptQty}</td>
                  <td className="px-4 py-3 text-right text-blue-700">{row.saleQty}</td>
                  <td className="px-4 py-3 text-right">{row.adjustInQty}</td>
                  <td className="px-4 py-3 text-right text-red-600">{row.adjustOutQty}</td>
                  <td className="px-4 py-3 text-right font-bold text-slate-900">{row.closingQty}</td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}
    </div>
  );
}
