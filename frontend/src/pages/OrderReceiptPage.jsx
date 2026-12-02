import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { getOrderReceiptApi } from '../api/posApi';
import { useAuth } from '../auth/AuthContext';
import { EmptyState, ErrorBanner, LoadingState } from '../components/StatusState';
import { formatDateTimeVi, formatDateVi, formatVnd } from '../utils/format';

// Màn 3: Xem hóa đơn và in bằng window.print() (@page 80mm auto)
export default function OrderReceiptPage() {
  const { id } = useParams();
  const { user } = useAuth();

  const [receipt, setReceipt] = useState(null);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  useEffect(() => {
    let active = true;
    setLoading(true);
    setError(null);
    getOrderReceiptApi(id)
      .then((res) => {
        if (active) setReceipt(res);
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
  }, [id]);

  if (loading) return <LoadingState />;
  if (error) return <ErrorBanner error={error} />;
  if (!receipt) return <EmptyState />;

  return (
    <div className="mx-auto max-w-lg space-y-4">
      <div className="no-print flex items-center justify-between">
        {user?.role === 'CASHIER' ? (
          <Link to="/pos" className="text-sm text-emerald-700 hover:underline">
            ← Quay lại bán hàng POS
          </Link>
        ) : (
          <span />
        )}
        <button
          type="button"
          onClick={() => window.print()}
          className="rounded-md bg-slate-800 px-4 py-2 text-sm font-medium text-white hover:bg-slate-900"
        >
          In hóa đơn
        </button>
      </div>

      <div className="rounded-lg border border-slate-200 bg-white p-6 text-sm shadow-sm">
        <div className="border-b border-dashed border-slate-300 pb-4 text-center">
          <h1 className="text-lg font-bold text-slate-900">{receipt.storeName}</h1>
          <p className="mt-1 text-xs font-semibold uppercase tracking-wide text-slate-600">Hóa đơn bán lẻ</p>
          <p className="mt-1 font-mono text-xs text-slate-700">{receipt.orderCode}</p>
        </div>

        <div className="space-y-1 border-b border-dashed border-slate-300 py-3 text-xs text-slate-600">
          <div className="flex justify-between">
            <span>Ngày bán:</span>
            <span>{formatDateTimeVi(receipt.createdAt)}</span>
          </div>
          <div className="flex justify-between">
            <span>Thu ngân:</span>
            <span>{receipt.cashier?.fullName}</span>
          </div>
          <div className="flex justify-between">
            <span>Thanh toán:</span>
            <span>Tiền mặt ({receipt.paymentMethod})</span>
          </div>
        </div>

        <div className="divide-y divide-slate-100 border-b border-dashed border-slate-300 py-2">
          {(receipt.items || []).map((item) => (
            <div key={item.lineNo} className="py-2">
              <div className="flex justify-between font-medium text-slate-800">
                <span>
                  {item.lineNo}. {item.productName} ({item.unitName})
                </span>
                <span>{formatVnd(item.lineTotal)}</span>
              </div>
              <div className="flex justify-between text-xs text-slate-500">
                <span>
                  {item.quantity} × {formatVnd(item.unitPrice)} (VAT {item.taxRate}%)
                </span>
                <span>
                  Lô:{' '}
                  {(item.lots || [])
                    .map((l) => `${l.batchCode}(${l.baseQty}${l.expiryDate ? `, ${formatDateVi(l.expiryDate)}` : ''})`)
                    .join(', ')}
                </span>
              </div>
            </div>
          ))}
        </div>

        <div className="space-y-1.5 py-3 text-sm">
          <div className="flex justify-between text-slate-600">
            <span>Tiền hàng (chưa VAT)</span>
            <span>{formatVnd(receipt.subtotal)}</span>
          </div>
          <div className="flex justify-between text-slate-600">
            <span>Thuế VAT</span>
            <span>{formatVnd(receipt.taxAmount)}</span>
          </div>
          <div className="flex justify-between text-base font-bold text-slate-900">
            <span>Tổng cộng</span>
            <span>{formatVnd(receipt.totalAmount)}</span>
          </div>
          <div className="flex justify-between text-slate-600">
            <span>Tiền khách đưa</span>
            <span>{formatVnd(receipt.cashReceived)}</span>
          </div>
          <div className="flex justify-between font-semibold text-emerald-700">
            <span>Tiền thừa</span>
            <span>{formatVnd(receipt.changeAmount)}</span>
          </div>
        </div>

        <div className="border-t border-dashed border-slate-300 pt-3 text-center text-[11px] text-slate-500">
          In lúc: {formatDateTimeVi(receipt.printedAt)} · Cảm ơn quý khách!
        </div>
      </div>
    </div>
  );
}
