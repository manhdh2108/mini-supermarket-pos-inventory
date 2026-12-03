import { useState } from 'react';
import { ArrowRight, Loader2, Minus, Plus, SlidersHorizontal, X } from 'lucide-react';
import { createAdjustmentApi } from '../api/inventoryApi';
import { ErrorBanner } from '../components/StatusState';

// Màn 7: Hộp thoại điều chỉnh tồn (chỉ Quản lý; xem trước tồn sau điều chỉnh; khóa nút Gửi khi đang gửi)
export default function AdjustmentModal({ target, onClose, onSuccess }) {
  const [direction, setDirection] = useState('DECREASE');
  const [amount, setAmount] = useState('');
  const [reason, setReason] = useState('');
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState(null);

  if (!target) return null;

  const { product, batch, layer } = target;
  const numericAmount = Number(amount);
  const signedChange =
    !amount || Number.isNaN(numericAmount) || numericAmount <= 0
      ? 0
      : direction === 'DECREASE'
      ? -numericAmount
      : numericAmount;
  const previewAfter = Number((Number(layer.availableQty) + signedChange).toFixed(3));

  async function handleSubmit(e) {
    e.preventDefault();
    if (submitting) return;
    setError(null);
    setSubmitting(true);

    try {
      const res = await createAdjustmentApi({
        importLayerId: layer.importLayerId,
        qtyChange: signedChange,
        reason: reason.trim()
      });
      onSuccess(res);
    } catch (err) {
      setError(err);
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/50 p-4 backdrop-blur-sm">
      <div className="w-full max-w-lg overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-2xl">
        {/* Header */}
        <div className="flex items-center justify-between border-b border-slate-100 px-6 py-4">
          <div className="flex items-center gap-2.5">
            <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-emerald-50 text-emerald-700">
              <SlidersHorizontal className="h-4 w-4" />
            </div>
            <div>
              <h2 className="text-base font-bold text-slate-900">Điều chỉnh tồn kho</h2>
              <p className="text-xs text-slate-500">Ghi nhận tăng hoặc giảm số lượng lớp nhập</p>
            </div>
          </div>
          <button
            type="button"
            onClick={onClose}
            className="rounded-lg p-1.5 text-slate-400 transition hover:bg-slate-100 hover:text-slate-700"
            aria-label="Đóng"
          >
            <X className="h-4 w-4" />
          </button>
        </div>

        <div className="p-6">
          {/* Context card */}
          <div className="rounded-xl border border-slate-200/80 bg-slate-50 p-3.5 text-xs text-slate-700">
            <div className="flex flex-wrap items-center gap-2">
              <span className="rounded-md bg-white px-2 py-0.5 font-mono font-semibold text-slate-800 ring-1 ring-slate-200">
                {product.sku}
              </span>
              <span className="font-semibold text-slate-900">{product.name}</span>
              <span className="text-slate-500">({product.baseUnit})</span>
            </div>
            <div className="mt-2 flex flex-wrap items-center gap-x-4 gap-y-1 text-slate-600">
              <span>
                Lô: <span className="font-mono font-semibold text-slate-800">{batch.batchCode}</span>
              </span>
              <span>Lớp #{layer.importLayerId}</span>
              <span>
                Tồn hiện tại: <strong className="tabular-nums text-slate-900">{layer.availableQty}</strong>
              </span>
            </div>
          </div>

          <form onSubmit={handleSubmit} className="mt-5 space-y-4">
            <ErrorBanner error={error} />

            {/* Segmented direction selector */}
            <div>
              <span className="block text-xs font-semibold uppercase tracking-wide text-slate-500">
                Loại điều chỉnh
              </span>
              <div className="mt-1.5 grid grid-cols-2 gap-2">
                <button
                  type="button"
                  onClick={() => setDirection('DECREASE')}
                  className={`flex items-center justify-center gap-2 rounded-xl border px-3 py-2.5 text-sm font-semibold transition ${
                    direction === 'DECREASE'
                      ? 'border-rose-300 bg-rose-50 text-rose-700 ring-2 ring-rose-500/15'
                      : 'border-slate-200 bg-white text-slate-600 hover:bg-slate-50'
                  }`}
                >
                  <Minus className="h-4 w-4" />
                  Giảm tồn (−)
                </button>
                <button
                  type="button"
                  onClick={() => setDirection('INCREASE')}
                  className={`flex items-center justify-center gap-2 rounded-xl border px-3 py-2.5 text-sm font-semibold transition ${
                    direction === 'INCREASE'
                      ? 'border-emerald-300 bg-emerald-50 text-emerald-700 ring-2 ring-emerald-500/15'
                      : 'border-slate-200 bg-white text-slate-600 hover:bg-slate-50'
                  }`}
                >
                  <Plus className="h-4 w-4" />
                  Tăng tồn (+)
                </button>
              </div>
            </div>

            <div>
              <label className="block text-sm font-medium text-slate-700">
                Số lượng điều chỉnh ({product.baseUnit}) *
              </label>
              <input
                type="number"
                step={product.isDiscrete ? '1' : '0.001'}
                min={product.isDiscrete ? '1' : '0.001'}
                value={amount}
                onChange={(e) => setAmount(e.target.value)}
                required
                placeholder="Nhập số lượng..."
                className="mt-1.5 w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm tabular-nums focus:border-emerald-500 focus:outline-none focus:ring-2 focus:ring-emerald-500/20"
              />
            </div>

            {/* Visual preview before -> after */}
            <div
              className={`flex items-center justify-between rounded-xl border px-4 py-3 text-sm ${
                previewAfter < 0
                  ? 'border-rose-200 bg-rose-50 text-rose-800'
                  : 'border-emerald-200 bg-emerald-50/70 text-emerald-900'
              }`}
            >
              <span className="font-medium">Tồn sau điều chỉnh</span>
              <div className="flex items-center gap-2 tabular-nums">
                <span className="text-slate-500">{layer.availableQty}</span>
                <ArrowRight className="h-4 w-4 text-slate-400" />
                <strong className={`text-base font-bold ${previewAfter < 0 ? 'text-rose-600' : 'text-emerald-700'}`}>
                  {previewAfter} {product.baseUnit}
                </strong>
              </div>
            </div>

            <div>
              <div className="flex items-center justify-between">
                <label className="block text-sm font-medium text-slate-700">Lý do điều chỉnh *</label>
                <span className="text-xs text-slate-400">{reason.trim().length}/255</span>
              </div>
              <textarea
                rows={3}
                value={reason}
                onChange={(e) => setReason(e.target.value)}
                required
                minLength={5}
                maxLength={255}
                placeholder="Ví dụ: Hàng vỡ khi kiểm kệ (5–255 ký tự)"
                className="mt-1.5 w-full rounded-xl border border-slate-300 px-3.5 py-2.5 text-sm focus:border-emerald-500 focus:outline-none focus:ring-2 focus:ring-emerald-500/20"
              />
            </div>

            <div className="flex justify-end gap-2.5 border-t border-slate-100 pt-4">
              <button
                type="button"
                onClick={onClose}
                disabled={submitting}
                className="rounded-xl border border-slate-300 bg-white px-4 py-2 text-sm font-medium text-slate-700 transition hover:bg-slate-50"
              >
                Hủy
              </button>
              <button
                type="submit"
                disabled={submitting || previewAfter < 0 || signedChange === 0}
                className="flex items-center gap-2 rounded-xl bg-emerald-600 px-5 py-2 text-sm font-semibold text-white shadow-sm transition hover:bg-emerald-700 disabled:cursor-not-allowed disabled:opacity-50"
              >
                {submitting && <Loader2 className="h-4 w-4 animate-spin" />}
                {submitting ? 'Đang gửi...' : 'Xác nhận điều chỉnh'}
              </button>
            </div>
          </form>
        </div>
      </div>
    </div>
  );
}
