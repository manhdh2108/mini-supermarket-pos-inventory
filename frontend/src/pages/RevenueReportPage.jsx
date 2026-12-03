import { useEffect, useState } from 'react';
import {
  BarChart3,
  Calendar,
  Coins,
  Receipt,
  ShoppingBag,
  TrendingUp,
  Wallet
} from 'lucide-react';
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
  const maxDayRevenue = Math.max(1, ...days.map((d) => Number(d.netRevenue || 0)));

  return (
    <div className="space-y-5">
      {/* Header */}
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex items-center gap-3">
          <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-emerald-50 text-emerald-700 ring-1 ring-emerald-200/70">
            <BarChart3 className="h-5 w-5" />
          </div>
          <div>
            <h1 className="text-xl font-bold tracking-tight text-slate-900">
              Báo cáo Doanh thu &amp; Lợi nhuận gộp
            </h1>
            <p className="text-xs text-slate-500">
              Tổng hợp đơn hàng, doanh thu thuần, giá vốn COGS và lợi nhuận gộp theo ngày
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
      ) : !report || days.length === 0 ? (
        <EmptyState />
      ) : (
        <>
          {/* 5 KPI Cards */}
          <div className="grid grid-cols-1 gap-3 sm:grid-cols-2 lg:grid-cols-5">
            <SummaryCard label="Số đơn" value={String(report.orderCount)} icon={ShoppingBag} />
            <SummaryCard label="Doanh thu thuần" value={formatVnd(report.netRevenue)} icon={Wallet} />
            <SummaryCard label="Thuế VAT" value={formatVnd(report.taxAmount)} icon={Receipt} />
            <SummaryCard label="Giá vốn (COGS)" value={formatVnd(report.costOfGoods)} icon={Coins} />
            <SummaryCard
              label="Lợi nhuận gộp"
              value={formatVnd(report.grossProfit)}
              icon={TrendingUp}
              highlight
            />
          </div>

          {/* Biểu đồ cột doanh thu & lợi nhuận theo ngày */}
          <div className="rounded-2xl border border-slate-200/80 bg-white p-5 shadow-card">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <h2 className="text-sm font-bold text-slate-900">Biểu đồ doanh thu thuần theo ngày</h2>
              <div className="flex items-center gap-4 text-xs text-slate-500">
                <span className="inline-flex items-center gap-1.5">
                  <span className="h-2.5 w-2.5 rounded-sm bg-slate-800" />
                  Doanh thu thuần
                </span>
                <span className="inline-flex items-center gap-1.5">
                  <span className="h-2.5 w-2.5 rounded-sm bg-emerald-500" />
                  Lợi nhuận gộp
                </span>
              </div>
            </div>
            <div className="mt-4 flex h-40 items-end gap-2 overflow-x-auto pb-1">
              {days.map((day) => {
                const revPct = Math.max(4, Math.round((Number(day.netRevenue || 0) / maxDayRevenue) * 100));
                const profPct = Math.max(
                  0,
                  Math.min(100, Math.round((Number(day.grossProfit || 0) / maxDayRevenue) * 100))
                );
                return (
                  <div
                    key={day.date}
                    title={`${formatDateVi(day.date)} · DT: ${formatVnd(day.netRevenue)} · LN: ${formatVnd(day.grossProfit)}`}
                    className="group flex min-w-[44px] flex-1 flex-col items-center gap-1.5"
                  >
                    <div className="flex h-28 w-full items-end justify-center gap-1">
                      <div
                        style={{ height: `${revPct}%` }}
                        className="w-3.5 rounded-t-md bg-slate-800 transition-opacity group-hover:opacity-85"
                      />
                      <div
                        style={{ height: `${profPct}%` }}
                        className="w-3.5 rounded-t-md bg-emerald-500 transition-opacity group-hover:opacity-85"
                      />
                    </div>
                    <span className="font-mono text-[10px] text-slate-500">
                      {formatDateVi(day.date).slice(0, 5)}
                    </span>
                  </div>
                );
              })}
            </div>
          </div>

          {/* Bảng chi tiết theo ngày */}
          <div className="overflow-hidden rounded-2xl border border-slate-200/80 bg-white shadow-card">
            <div className="overflow-x-auto">
              <table className="min-w-full divide-y divide-slate-100 text-sm">
                <thead className="bg-slate-50/80 text-left text-[11px] font-semibold uppercase tracking-wider text-slate-500">
                  <tr>
                    <th className="px-4 py-3.5">Ngày</th>
                    <th className="px-4 py-3.5 text-right">Số đơn</th>
                    <th className="px-4 py-3.5 text-right">Doanh thu thuần</th>
                    <th className="px-4 py-3.5 text-right">Giá vốn</th>
                    <th className="px-4 py-3.5 text-right">Lợi nhuận gộp</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100 tabular-nums">
                  {days.map((day) => (
                    <tr key={day.date} className="hover:bg-slate-50/60">
                      <td className="px-4 py-3 font-mono font-medium text-slate-800">
                        {formatDateVi(day.date)}
                      </td>
                      <td className="px-4 py-3 text-right text-slate-700">{day.orderCount}</td>
                      <td className="px-4 py-3 text-right font-medium text-slate-900">
                        {formatVnd(day.netRevenue)}
                      </td>
                      <td className="px-4 py-3 text-right text-slate-600">{formatVnd(day.costOfGoods)}</td>
                      <td className="px-4 py-3 text-right font-bold text-emerald-700">
                        {formatVnd(day.grossProfit)}
                      </td>
                    </tr>
                  ))}
                </tbody>
                <tfoot className="border-t-2 border-slate-200 bg-slate-50/90 font-bold tabular-nums text-slate-900">
                  <tr>
                    <td className="px-4 py-3.5">
                      Tổng cộng{' '}
                      <span className="font-normal text-slate-500">
                        (Tổng thu: {formatVnd(report.grossSales)})
                      </span>
                    </td>
                    <td className="px-4 py-3.5 text-right">{report.orderCount}</td>
                    <td className="px-4 py-3.5 text-right">{formatVnd(report.netRevenue)}</td>
                    <td className="px-4 py-3.5 text-right">{formatVnd(report.costOfGoods)}</td>
                    <td className="px-4 py-3.5 text-right text-emerald-700">
                      {formatVnd(report.grossProfit)}
                    </td>
                  </tr>
                </tfoot>
              </table>
            </div>
          </div>
        </>
      )}
    </div>
  );
}

function SummaryCard({ label, value, icon: Icon, highlight = false }) {
  return (
    <div
      className={`rounded-2xl border p-4 shadow-card ${
        highlight
          ? 'border-emerald-200 bg-emerald-50/70'
          : 'border-slate-200/80 bg-white'
      }`}
    >
      <div className="flex items-center justify-between">
        <span className={`text-xs font-semibold ${highlight ? 'text-emerald-800' : 'text-slate-500'}`}>
          {label}
        </span>
        <div
          className={`flex h-7 w-7 items-center justify-center rounded-lg ${
            highlight ? 'bg-emerald-600 text-white' : 'bg-slate-100 text-slate-500'
          }`}
        >
          <Icon className="h-3.5 w-3.5" />
        </div>
      </div>
      <div
        className={`mt-2 text-lg font-bold tracking-tight tabular-nums ${
          highlight ? 'text-emerald-700' : 'text-slate-900'
        }`}
      >
        {value}
      </div>
    </div>
  );
}
