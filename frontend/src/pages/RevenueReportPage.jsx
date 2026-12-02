import { useEffect, useState } from 'react';
import { getRevenueReportApi } from '../api/reportApi';
import { EmptyState, ErrorBanner, LoadingState } from '../components/StatusState';
import { formatDateVi, formatVnd, getCurrentMonthRange } from '../utils/format';

// Màn 11: Báo cáo Doanh thu (chỉ Quản lý; bảng theo ngày và dòng tổng)
export default function RevenueReportPage() {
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
    getRevenueReportApi(queryRange.from, queryRange.to)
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

  const days = report?.days || [];

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <h1 className="text-xl font-bold text-slate-800">Báo cáo Doanh thu &amp; Lợi nhuận gộp</h1>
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
      ) : !report || days.length === 0 ? (
        <EmptyState />
      ) : (
        <>
          <div className="grid grid-cols-2 gap-3 md:grid-cols-5">
            <SummaryCard label="Số đơn" value={String(report.orderCount)} />
            <SummaryCard label="Doanh thu thuần" value={formatVnd(report.netRevenue)} />
            <SummaryCard label="Thuế VAT" value={formatVnd(report.taxAmount)} />
            <SummaryCard label="Giá vốn (COGS)" value={formatVnd(report.costOfGoods)} />
            <SummaryCard label="Lợi nhuận gộp" value={formatVnd(report.grossProfit)} highlight />
          </div>

          <div className="overflow-x-auto rounded-lg border border-slate-200 bg-white">
            <table className="min-w-full divide-y divide-slate-200 text-sm">
              <thead className="bg-slate-50 text-left text-xs uppercase text-slate-600">
                <tr>
                  <th className="px-4 py-3">Ngày</th>
                  <th className="px-4 py-3 text-right">Số đơn</th>
                  <th className="px-4 py-3 text-right">Doanh thu thuần</th>
                  <th className="px-4 py-3 text-right">Giá vốn</th>
                  <th className="px-4 py-3 text-right">Lợi nhuận gộp</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {days.map((day) => (
                  <tr key={day.date}>
                    <td className="px-4 py-2.5 font-mono">{formatDateVi(day.date)}</td>
                    <td className="px-4 py-2.5 text-right">{day.orderCount}</td>
                    <td className="px-4 py-2.5 text-right">{formatVnd(day.netRevenue)}</td>
                    <td className="px-4 py-2.5 text-right">{formatVnd(day.costOfGoods)}</td>
                    <td className="px-4 py-2.5 text-right font-semibold text-emerald-700">
                      {formatVnd(day.grossProfit)}
                    </td>
                  </tr>
                ))}
              </tbody>
              <tfoot className="border-t-2 border-slate-300 bg-slate-50 font-bold text-slate-900">
                <tr>
                  <td className="px-4 py-3">Tổng cộng (Tổng thu: {formatVnd(report.grossSales)})</td>
                  <td className="px-4 py-3 text-right">{report.orderCount}</td>
                  <td className="px-4 py-3 text-right">{formatVnd(report.netRevenue)}</td>
                  <td className="px-4 py-3 text-right">{formatVnd(report.costOfGoods)}</td>
                  <td className="px-4 py-3 text-right text-emerald-700">{formatVnd(report.grossProfit)}</td>
                </tr>
              </tfoot>
            </table>
          </div>
        </>
      )}
    </div>
  );
}

function SummaryCard({ label, value, highlight = false }) {
  return (
    <div className="rounded-lg border border-slate-200 bg-white p-4">
      <div className="text-xs text-slate-500">{label}</div>
      <div className={`mt-1 text-lg font-bold ${highlight ? 'text-emerald-700' : 'text-slate-900'}`}>
        {value}
      </div>
    </div>
  );
}
