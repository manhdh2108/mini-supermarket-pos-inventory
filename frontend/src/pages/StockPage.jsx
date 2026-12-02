import { useEffect, useState } from 'react';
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
    <div className="space-y-4">
      <h1 className="text-xl font-bold text-slate-800">Tồn kho theo lô &amp; lớp nhập</h1>

      <form onSubmit={handleSearch} className="flex flex-wrap items-center gap-3 rounded-lg border border-slate-200 bg-white p-4">
        <input
          type="text"
          value={keyword}
          onChange={(e) => setKeyword(e.target.value)}
          placeholder="Tìm theo tên sản phẩm hoặc SKU..."
          className="min-w-[260px] flex-1 rounded-md border border-slate-300 px-3 py-2 text-sm"
        />
        <label className="flex items-center gap-2 text-sm text-slate-700">
          <input
            type="checkbox"
            checked={includeEmpty}
            onChange={(e) => setIncludeEmpty(e.target.checked)}
          />
          Hiện cả lớp đã hết tồn
        </label>
        <button
          type="submit"
          className="rounded-md bg-slate-800 px-4 py-2 text-sm font-medium text-white hover:bg-slate-900"
        >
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
          {stockList.map((product) => (
            <div key={product.productId} className="overflow-hidden rounded-lg border border-slate-200 bg-white">
              <div className="flex flex-wrap items-center justify-between gap-2 border-b border-slate-200 bg-slate-50 px-4 py-3">
                <div>
                  <span className="font-mono font-bold text-slate-800">{product.sku}</span> ·{' '}
                  <span className="font-semibold text-slate-900">{product.name}</span>{' '}
                  <span className="text-xs text-slate-500">({product.baseUnit})</span>
                </div>
                <div className="flex flex-wrap gap-4 text-xs">
                  <span>
                    Tồn vật lý: <strong className="text-slate-900">{product.physicalQty}</strong>
                  </span>
                  <span>
                    Tồn bán được (ATP): <strong className="text-emerald-700">{product.sellableQty}</strong>
                  </span>
                  <span>
                    Ngưỡng tối thiểu:{' '}
                    <strong>{product.minStockThreshold != null ? product.minStockThreshold : 'Chưa đặt'}</strong>
                  </span>
                </div>
              </div>

              {!product.batches || product.batches.length === 0 ? (
                <div className="p-4 text-xs text-slate-400">Chưa có lớp tồn nào.</div>
              ) : (
                <div className="overflow-x-auto">
                  <table className="min-w-full divide-y divide-slate-200 text-xs">
                    <thead className="bg-white text-left uppercase text-slate-500">
                      <tr>
                        <th className="px-4 py-2">Lô</th>
                        <th className="px-4 py-2">HSD</th>
                        <th className="px-4 py-2">Phiếu nhập</th>
                        <th className="px-4 py-2">Ngày nhập</th>
                        <th className="px-4 py-2 text-right">Giá vốn/ĐVCS</th>
                        <th className="px-4 py-2 text-right">Ban đầu</th>
                        <th className="px-4 py-2 text-right">Còn lại</th>
                        {isManager && <th className="px-4 py-2 text-right">Thao tác</th>}
                      </tr>
                    </thead>
                    <tbody className="divide-y divide-slate-100">
                      {product.batches.flatMap((batch) => {
                        const isExpired = !batch.sellable || (batch.daysToExpiry != null && batch.daysToExpiry < 0);
                        return (batch.layers || []).map((layer) => (
                          <tr
                            key={layer.importLayerId}
                            className={isExpired ? 'bg-slate-100 text-slate-400' : ''}
                          >
                            <td className="px-4 py-2 font-mono font-medium">
                              {batch.batchCode}
                              {isExpired && (
                                <span className="ml-1 rounded bg-slate-200 px-1.5 py-0.5 text-[10px] text-slate-600">
                                  Hết hạn
                                </span>
                              )}
                            </td>
                            <td className="px-4 py-2">
                              {batch.expiryDate ? `${formatDateVi(batch.expiryDate)} (${batch.daysToExpiry}d)` : 'Không HSD'}
                            </td>
                            <td className="px-4 py-2 font-mono">{layer.receiptCode}</td>
                            <td className="px-4 py-2">{formatDateTimeVi(layer.receivedAt)}</td>
                            <td className="px-4 py-2 text-right">{formatVnd(layer.unitCost)}</td>
                            <td className="px-4 py-2 text-right">{layer.initialQty}</td>
                            <td className="px-4 py-2 text-right font-semibold">{layer.availableQty}</td>
                            {isManager && (
                              <td className="px-4 py-2 text-right">
                                <button
                                  type="button"
                                  onClick={() => setAdjustTarget({ product, batch, layer })}
                                  className="rounded border border-slate-300 bg-white px-2.5 py-1 text-xs font-medium text-slate-700 hover:bg-slate-50"
                                >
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
          ))}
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
