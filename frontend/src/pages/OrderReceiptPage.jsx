import { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ArrowLeft, CheckCircle2, Printer, Store } from 'lucide-react';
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
    <div className="mx-auto max-w-md space-y-4">
      <div className="no-print flex items-center justify-between gap-3">
        {user?.role === 'CASHIER' ? (
          <Link
            to="/pos"
            className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 bg-white px-3.5 py-2 text-sm font-medium text-slate-700 shadow-sm transition hover:bg-slate-50"
          >
            <ArrowLeft className="h-4 w-4" />
            Quay lại bán hàng POS
          </Link>
        ) : (
          <span />
        )}
        <button
          type="button"
          onClick={() => window.print()}
          className="inline-flex items-center gap-2 rounded-xl bg-slate-900 px-4 py-2 text-sm font-semibold text-white shadow-sm transition hover:bg-slate-800"
        >
          <Printer className="h-4 w-4" />
          In hóa đơn
        </button>
      </div>

      {/* Banner trạng thái hoàn tất (ẩn khi in) */}
      <div className="no-print flex items-center gap-2.5 rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm text-emerald-800">
        <CheckCircle2 className="h-5 w-5 shrink-0 text-emerald-600" />
        <span>
          Đơn hàng <strong className="font-mono">{receipt.orderCode}</strong> đã được thanh toán thành công.
        </span>
      </div>

      {/* Khổ hóa đơn nhiệt */}
      <div className="rounded-2xl border border-slate-200/90 bg-white p-6 text-sm shadow-soft print:rounded-none print:border-0 print:p-0 print:shadow-none">
        <div className="border-b border-dashed border-slate-300 pb-4 text-center">
          <div className="no-print mx-auto mb-2 flex h-10 w-10 items-center justify-center rounded-xl bg-emerald-50 text-emerald-700">
            <Store className="h-5 w-5" />
          </div>
          <h1 className="text-lg font-bold tracking-tight text-slate-900">{receipt.storeName}</h1>
          <p className="mt-1 text-xs font-semibold uppercase tracking-widest text-slate-500">
            Hóa đơn bán lẻ
          </p>
          <p className="mt-1.5 inline-block rounded-md bg-slate-100 px-2.5 py-0.5 font-mono text-xs font-semibold text-slate-800 print:bg-transparent">
            {receipt.orderCode}
          </p>
        </div>

        <div className="space-y-1.5 border-b border-dashed border-slate-300 py-3.5 text-xs text-slate-600">
          <div className="flex justify-between">
            <span>Ngày bán:</span>
            <span className="font-medium text-slate-800">{formatDateTimeVi(receipt.createdAt)}</span>
          </div>
          <div className="flex justify-between">
            <span>Thu ngân:</span>
            <span className="font-medium text-slate-800">{receipt.cashier?.fullName}</span>
          </div>
          <div className="flex justify-between">
            <span>Thanh toán:</span>
            <span className="font-medium text-slate-800">Tiền mặt ({receipt.paymentMethod})</span>
          </div>
        </div>

        <div className="divide-y divide-slate-100 border-b border-dashed border-slate-300 py-2">
          {(receipt.items || []).map((item) => (
            <div key={item.lineNo} className="py-2.5">
              <div className="flex justify-between gap-2 font-semibold text-slate-900">
                <span>
                  {item.lineNo}. {item.productName} ({item.unitName})
                </span>
                <span className="shrink-0 tabular-nums">{formatVnd(item.lineTotal)}</span>
              </div>
              <div className="mt-1 flex flex-wrap justify-between gap-1 text-xs text-slate-500">
                <span className="tabular-nums">
                  {item.quantity} × {formatVnd(item.unitPrice)} (VAT {item.taxRate}%)
                </span>
                <span className="font-mono text-[11px]">
                  Lô:{' '}
                  {(item.lots || [])
                    .map((l) => `${l.batchCode}(${l.baseQty}${l.expiryDate ? `, ${formatDateVi(l.expiryDate)}` : ''})`)
                    .join(', ')}
                </span>
              </div>
            </div>
          ))}
        </div>

        <div className="space-y-1.5 py-3.5 text-sm tabular-nums">
          <div className="flex justify-between text-slate-600">
            <span>Tiền hàng (chưa VAT)</span>
            <span>{formatVnd(receipt.subtotal)}</span>
          </div>
          <div className="flex justify-between text-slate-600">
            <span>Thuế VAT</span>
            <span>{formatVnd(receipt.taxAmount)}</span>
          </div>
          <div className="flex justify-between border-t border-slate-100 pt-2 text-base font-bold text-slate-900">
            <span>Tổng cộng</span>
            <span>{formatVnd(receipt.totalAmount)}</span>
          </div>
          <div className="flex justify-between text-slate-600">
            <span>Tiền khách đưa</span>
            <span>{formatVnd(receipt.cashReceived)}</span>
          </div>
          <div className="flex justify-between font-bold text-emerald-700">
            <span>Tiền thừa</span>
            <span>{formatVnd(receipt.changeAmount)}</span>
          </div>
        </div>

        <div className="border-t border-dashed border-slate-300 pt-3.5 text-center text-[11px] text-slate-500">
          In lúc: {formatDateTimeVi(receipt.printedAt)} · Cảm ơn quý khách!
        </div>
      </div>
    </div>
  );
}
