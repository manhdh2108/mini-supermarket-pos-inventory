import { useEffect, useState } from 'react';
import { Boxes, Filter, Search, SlidersHorizontal } from 'lucide-react';
import { getStockApi } from '../api/inventoryApi';
import { useAuth } from '../auth/AuthContext';
import AdjustmentModal from '../components/AdjustmentModal';
import { EmptyState, ErrorBanner, LoadingState } from '../components/StatusState';
import { formatDateTimeVi, formatDateVi, formatVnd } from '../utils/format';

// Màn 5: Tra tồn kho (hiện physicalQty & sellableQty; lô hết hạn tô xám; nút Điều chỉnh chỉ Quản lý thấy)
export default function StockPage() {
  const { user } = useAuth();
  const isManager = user?.role === 'MANAGER';

  const [keyword, setKeyword] = useState('');
  const [appliedKeyword, setAppliedKeyword] = useState('');
  const [includeEmpty, setIncludeEmpty] = useState(false);
  const [reloadTick, setReloadTick] = useState(0);

  const [stockList, setStockList] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);
  const [adjustTarget, setAdjustTarget] = useState(null);

  useEffect(() => {
    let active = true;
    setLoading(true);
    setError(null);
    getStockApi({ keyword: appliedKeyword, includeEmpty })
      .then((res) => {
        if (active) setStockList(res || []);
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
  }, [appliedKeyword, includeEmpty, reloadTick]);

  function handleSearch(e) {
    e.preventDefault();
    setAppliedKeyword(keyword.trim());
  }

  return (
    <div className="space-y-5">
      {/* Header */}
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex items-center gap-3">
          <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-emerald-50 text-emerald-700 ring-1 ring-emerald-200/70">
            <Boxes className="h-5 w-5" />
          </div>
          <div>
            <h1 className="text-xl font-bold tracking-tight text-slate-900">Tồn kho theo lô &amp; lớp nhập</h1>
            <p className="text-xs text-slate-500">
              Theo dõi tồn vật lý, tồn bán được (ATP), hạn sử dụng và giá vốn từng lớp nhập
            </p>
          </div>
        </div>
        {!loading && stockList.length > 0 && (
          <span className="rounded-full bg-white px-3.5 py-1.5 text-xs font-semibold text-slate-600 ring-1 ring-slate-200">
            {stockList.length} mặt hàng
          </span>
        )}
      </div>

      {/* Filter bar */}
      <form
        onSubmit={handleSearch}
        className="flex flex-wrap items-center gap-3 rounded-2xl border border-slate-200/80 bg-white p-4 shadow-card"
      >
        <div className="relative min-w-[260px] flex-1">
          <Search className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
          <input
            type="text"
            value={keyword}
            onChange={(e) => setKeyword(e.target.value)}
            placeholder="Tìm theo tên sản phẩm hoặc mã SKU..."
            className="w-full rounded-xl border border-slate-300 bg-slate-50/50 py-2 pl-10 pr-3.5 text-sm text-slate-900 placeholder:text-slate-400 transition focus:border-emerald-500 focus:bg-white focus:outline-none focus:ring-2 focus:ring-emerald-500/20"
          />
        </div>
        <label className="flex cursor-pointer items-center gap-2 rounded-xl border border-slate-200 bg-slate-50/70 px-3.5 py-2 text-sm text-slate-700 transition hover:bg-slate-100">
          <input
            type="checkbox"
            checked={includeEmpty}
            onChange={(e) => setIncludeEmpty(e.target.checked)}
            className="h-4 w-4 rounded border-slate-300 text-emerald-600 focus:ring-emerald-500"
          />
          Hiện cả lớp đã hết tồn
        </label>
        <button
          type="submit"
          className="inline-flex items-center gap-1.5 rounded-xl bg-slate-900 px-4 py-2 text-sm font-semibold text-white transition hover:bg-slate-800"
        >
          <Filter className="h-4 w-4" />
          Lọc
        </button>
      </form>

      <ErrorBanner error={error} />

      {loading ? (
        <LoadingState />
      ) : stockList.length === 0 ? (
        <EmptyState />
      ) : (
        <div className="space-y-4">
          {stockList.map((product) => {
            const isLow =
              product.minStockThreshold != null && Number(product.sellableQty) <= Number(product.minStockThreshold);
            return (
              <div
                key={product.productId}
                className="overflow-hidden rounded-2xl border border-slate-200/80 bg-white shadow-card"
              >
                {/* Product summary header */}
                <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-100 bg-slate-50/70 px-5 py-3.5">
                  <div className="flex flex-wrap items-center gap-2">
                    <span className="rounded-md bg-white px-2 py-0.5 font-mono text-xs font-bold text-slate-800 ring-1 ring-slate-200">
                      {product.sku}
                    </span>
                    <span className="text-sm font-bold text-slate-900">{product.name}</span>
                    <span className="rounded-full bg-slate-200/70 px-2 py-0.5 text-[11px] font-medium text-slate-600">
                      {product.baseUnit}
                    </span>
                  </div>

                  <div className="flex flex-wrap items-center gap-2 text-xs tabular-nums">
                    <span className="rounded-lg bg-white px-2.5 py-1 text-slate-600 ring-1 ring-slate-200">
                      Tồn vật lý: <strong className="text-slate-900">{product.physicalQty}</strong>
                    </span>
                    <span
                      className={`rounded-lg px-2.5 py-1 ring-1 ${
                        isLow
                          ? 'bg-rose-50 text-rose-700 ring-rose-200'
                          : 'bg-emerald-50 text-emerald-800 ring-emerald-200'
                      }`}
                    >
                      Tồn bán (ATP): <strong>{product.sellableQty}</strong>
                    </span>
                    <span className="rounded-lg bg-white px-2.5 py-1 text-slate-600 ring-1 ring-slate-200">
                      Ngưỡng tối thiểu:{' '}
                      <strong className="text-slate-800">
                        {product.minStockThreshold != null ? product.minStockThreshold : 'Chưa đặt'}
                      </strong>
                    </span>
                  </div>
                </div>

                {!product.batches || product.batches.length === 0 ? (
                  <div className="px-5 py-4 text-xs text-slate-400">Chưa có lớp tồn nào.</div>
                ) : (
                  <div className="overflow-x-auto">
                    <table className="min-w-full divide-y divide-slate-100 text-xs">
                      <thead className="bg-white text-left text-[11px] font-semibold uppercase tracking-wider text-slate-400">
                        <tr>
                          <th className="px-5 py-2.5">Lô</th>
                          <th className="px-4 py-2.5">Hạn sử dụng</th>
                          <th className="px-4 py-2.5">Phiếu nhập</th>
                          <th className="px-4 py-2.5">Ngày nhập</th>
                          <th className="px-4 py-2.5 text-right">Giá vốn/ĐVCS</th>
                          <th className="px-4 py-2.5 text-right">Ban đầu</th>
                          <th className="px-4 py-2.5 text-right">Còn lại</th>
                          {isManager && <th className="px-5 py-2.5 text-right">Thao tác</th>}
                        </tr>
                      </thead>
                      <tbody className="divide-y divide-slate-100">
                        {product.batches.flatMap((batch) => {
                          const isExpired = !batch.sellable || (batch.daysToExpiry != null && batch.daysToExpiry < 0);
                          const isNearExpiry =
                            !isExpired && batch.daysToExpiry != null && batch.daysToExpiry <= 15;
                          return (batch.layers || []).map((layer) => (
                            <tr
                              key={layer.importLayerId}
                              className={
                                isExpired
                                  ? 'bg-slate-100/80 text-slate-400'
                                  : 'transition-colors hover:bg-slate-50/70'
                              }
                            >
                              <td className="px-5 py-3 font-mono font-semibold text-slate-800">
                                <div className="flex items-center gap-1.5">
                                  <span className={isExpired ? 'text-slate-500' : ''}>{batch.batchCode}</span>
                                  {isExpired && (
                                    <span className="rounded-md bg-slate-200 px-1.5 py-0.5 font-sans text-[10px] font-semibold text-slate-600">
                                      Hết hạn
                                    </span>
                                  )}
                                  {isNearExpiry && (
                                    <span className="rounded-md bg-amber-100 px-1.5 py-0.5 font-sans text-[10px] font-semibold text-amber-800">
                                      Cận hạn
                                    </span>
                                  )}
                                </div>
                              </td>
                              <td className="px-4 py-3 tabular-nums">
                                {batch.expiryDate ? (
                                  <span>
                                    {formatDateVi(batch.expiryDate)}{' '}
                                    <span
                                      className={`font-semibold ${
                                        isExpired
                                          ? 'text-slate-500'
                                          : isNearExpiry
                                          ? 'text-amber-700'
                                          : 'text-slate-500'
                                      }`}
                                    >
                                      ({batch.daysToExpiry}d)
                                    </span>
                                  </span>
                                ) : (
                                  <span className="text-slate-400">Không HSD</span>
                                )}
                              </td>
                              <td className="px-4 py-3 font-mono text-slate-600">{layer.receiptCode}</td>
                              <td className="px-4 py-3 text-slate-500">{formatDateTimeVi(layer.receivedAt)}</td>
                              <td className="px-4 py-3 text-right tabular-nums text-slate-700">
                                {formatVnd(layer.unitCost)}
                              </td>
                              <td className="px-4 py-3 text-right tabular-nums text-slate-500">
                                {layer.initialQty}
                              </td>
                              <td className="px-4 py-3 text-right font-bold tabular-nums text-slate-900">
                                {layer.availableQty}
                              </td>
                              {isManager && (
                                <td className="px-5 py-3 text-right">
                                  <button
                                    type="button"
                                    onClick={() => setAdjustTarget({ product, batch, layer })}
                                    className="inline-flex items-center gap-1 rounded-lg border border-slate-200 bg-white px-2.5 py-1 text-xs font-semibold text-slate-700 transition hover:border-emerald-300 hover:bg-emerald-50 hover:text-emerald-700"
                                  >
                                    <SlidersHorizontal className="h-3 w-3" />
                                    Điều chỉnh
                                  </button>
                                </td>
                              )}
                            </tr>
                          ));
                        })}
                      </tbody>
                    </table>
                  </div>
                )}
              </div>
            );
          })}
        </div>
      )}

      {adjustTarget && (
        <AdjustmentModal
          target={adjustTarget}
          onClose={() => setAdjustTarget(null)}
          onSuccess={() => {
            setAdjustTarget(null);
            setReloadTick((t) => t + 1);
          }}
        />
      )}
    </div>
  );
}
