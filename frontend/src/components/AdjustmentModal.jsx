import { useState } from 'react';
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
      await createAdjustmentApi({
        importLayerId: layer.importLayerId,
        qtyChange: signedChange,
        reason: reason.trim()
      });
      onSuccess();
    } catch (err) {
      setError(err);
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4">
      <div className="w-full max-w-md rounded-xl bg-white p-6 shadow-xl">
        <div className="flex items-center justify-between border-b border-slate-200 pb-3">
          <h2 className="text-lg font-bold text-slate-800">Điều chỉnh tồn kho</h2>
          <button type="button" onClick={onClose} className="text-sm text-slate-500 hover:text-slate-800">
            ✕
          </button>
        </div>

        <div className="mt-3 rounded-md bg-slate-50 p-3 text-xs text-slate-700 space-y-1">
          <div>
            <strong>{product.sku}</strong> – {product.name} ({product.baseUnit})
          </div>
          <div>
            Lô: <span className="font-mono">{batch.batchCode}</span> · Lớp #{layer.importLayerId} · Tồn hiện tại:{' '}
            <strong>{layer.availableQty}</strong>
          </div>
        </div>

        <form onSubmit={handleSubmit} className="mt-4 space-y-4">
          <ErrorBanner error={error} />

          <div className="flex gap-4 text-sm">
            <label className="flex items-center gap-2">
              <input
                type="radio"
                checked={direction === 'DECREASE'}
                onChange={() => setDirection('DECREASE')}
              />
              Giảm (−)
            </label>
            <label className="flex items-center gap-2">
              <input
                type="radio"
                checked={direction === 'INCREASE'}
                onChange={() => setDirection('INCREASE')}
              />
              Tăng (+)
            </label>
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
              className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm"
            />
          </div>

          <div className="rounded-md border border-slate-200 bg-slate-50 px-3 py-2 text-sm">
            Tồn sau điều chỉnh:{' '}
            <strong className={previewAfter < 0 ? 'text-red-600' : 'text-emerald-700'}>
              {previewAfter} {product.baseUnit}
            </strong>
          </div>

          <div>
            <label className="block text-sm font-medium text-slate-700">Lý do điều chỉnh (5–255 ký tự) *</label>
            <textarea
              rows={3}
              value={reason}
              onChange={(e) => setReason(e.target.value)}
              required
              minLength={5}
              maxLength={255}
              placeholder="Ví dụ: Hàng vỡ khi kiểm kệ"
              className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm"
            />
          </div>

          <div className="flex justify-end gap-2 pt-2">
            <button
              type="button"
              onClick={onClose}
              disabled={submitting}
              className="rounded-md border border-slate-300 px-4 py-2 text-sm text-slate-700"
            >
              Hủy
            </button>
            <button
              type="submit"
              disabled={submitting || previewAfter < 0 || signedChange === 0}
              className="rounded-md bg-emerald-600 px-4 py-2 text-sm font-semibold text-white hover:bg-emerald-700 disabled:opacity-50"
            >
              {submitting ? 'Đang gửi...' : 'Xác nhận điều chỉnh'}
            </button>
          </div>
        </form>
      </div>
    </div>
  );
}
