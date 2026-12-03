import { useEffect, useState } from 'react';
import {
  AlertTriangle,
  Building2,
  CheckCircle2,
  Loader2,
  PackagePlus,
  Plus,
  Save,
  Trash2
} from 'lucide-react';
import { createReceiptApi } from '../api/inventoryApi';
import { getProductDetailApi, getProductsApi } from '../api/productApi';
import { ErrorBanner, LoadingState } from '../components/StatusState';
import { formatDateVi, formatVnd } from '../utils/format';

function createEmptyLine() {
  return {
    productId: '',
    unitId: '',
    quantity: '1',
    unitCost: '',
    batchCode: '',
    mfgDate: '',
    expiryDate: ''
  };
}

// Màn 4: Nhập kho theo lô (ẩn ô lô/ngày khi hàng không HSD, tô đỏ dòng lỗi theo details[].lineNo, hiện warnings)
export default function ReceiptNewPage() {
  const [products, setProducts] = useState([]);
  const [hasExpiryMap, setHasExpiryMap] = useState({});
  const [isDiscreteMap, setIsDiscreteMap] = useState({});
  const [loadingProducts, setLoadingProducts] = useState(true);

  const [supplierName, setSupplierName] = useState('');
  const [lines, setLines] = useState([createEmptyLine()]);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState(null);
  const [result, setResult] = useState(null);

  useEffect(() => {
    let active = true;
    getProductsApi({ page: 0, size: 100 })
      .then((res) => {
        if (active) setProducts(res.items || []);
      })
      .catch((err) => {
        if (active) setError(err);
      })
      .finally(() => {
        if (active) setLoadingProducts(false);
      });
    return () => {
      active = false;
    };
  }, []);

  async function ensureHasExpiry(productId) {
    if (!productId || hasExpiryMap[productId] !== undefined) return;
    try {
      const detail = await getProductDetailApi(productId);
      setHasExpiryMap((prev) => ({ ...prev, [productId]: Boolean(detail.hasExpiry) }));
      setIsDiscreteMap((prev) => ({ ...prev, [productId]: Boolean(detail.isDiscrete) }));
    } catch {
      // Giữ mặc định nếu không tải được chi tiết
    }
  }

  function handleProductChange(index, productIdStr) {
    const product = products.find((p) => String(p.productId) === productIdStr);
    const defaultUnitId = product?.units?.[0]?.unitId ? String(product.units[0].unitId) : '';
    setLines((prev) =>
      prev.map((l, idx) =>
        idx === index
          ? { ...l, productId: productIdStr, unitId: defaultUnitId, batchCode: '', mfgDate: '', expiryDate: '' }
          : l
      )
    );
    if (productIdStr) {
      ensureHasExpiry(productIdStr);
    }
  }

  function updateLine(index, field, value) {
    setLines((prev) => prev.map((l, idx) => (idx === index ? { ...l, [field]: value } : l)));
  }

  function addLine() {
    setLines((prev) => [...prev, createEmptyLine()]);
  }

  function removeLine(index) {
    setLines((prev) => (prev.length > 1 ? prev.filter((_, idx) => idx !== index) : prev));
  }

  async function handleSubmit(e) {
    e.preventDefault();
    setError(null);
    setResult(null);
    setSubmitting(true);

    const payload = {
      supplierName: supplierName.trim() || null,
      lines: lines.map((l) => {
        const hasExpiry = hasExpiryMap[l.productId] !== false;
        return {
          productId: l.productId ? Number(l.productId) : null,
          unitId: l.unitId ? Number(l.unitId) : null,
          quantity: l.quantity !== '' ? Number(l.quantity) : null,
          unitCost: l.unitCost !== '' ? Number(l.unitCost) : null,
          ...(hasExpiry
            ? {
                batchCode: l.batchCode.trim() || null,
                mfgDate: l.mfgDate || null,
                expiryDate: l.expiryDate || null
              }
            : {})
        };
      })
    };

    try {
      const res = await createReceiptApi(payload);
      setResult(res);
      setSupplierName('');
      setLines([createEmptyLine()]);
    } catch (err) {
      setError(err);
    } finally {
      setSubmitting(false);
    }
  }

  // Gom lỗi theo số thứ tự dòng (1-based) từ details[].lineNo để tô đỏ
  const errorsByLineNo = {};
  if (error?.details) {
    for (const d of error.details) {
      if (d.lineNo) {
        errorsByLineNo[d.lineNo] = [...(errorsByLineNo[d.lineNo] || []), `${d.field}: ${d.reason}`];
      }
    }
  }

  if (loadingProducts) return <LoadingState />;

  return (
    <div className="space-y-5">
      {/* Header */}
      <div className="flex items-center gap-3">
        <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-emerald-50 text-emerald-700 ring-1 ring-emerald-200/70">
          <PackagePlus className="h-5 w-5" />
        </div>
        <div>
          <h1 className="text-xl font-bold tracking-tight text-slate-900">Lập phiếu nhập kho</h1>
          <p className="text-xs text-slate-500">
            Ghi nhận lô hàng nhập mới, giá vốn đơn vị và hạn sử dụng theo từng dòng sản phẩm
          </p>
        </div>
      </div>

      <ErrorBanner error={error} />

      {result && (
        <div className="space-y-3 rounded-2xl border border-emerald-200 bg-emerald-50/90 p-5 text-sm text-emerald-900 shadow-card">
          <div className="flex items-center gap-2 font-bold text-emerald-900">
            <CheckCircle2 className="h-5 w-5 text-emerald-600" />
            <span>
              Nhập kho thành công — Mã phiếu:{' '}
              <span className="rounded bg-white px-2 py-0.5 font-mono text-xs ring-1 ring-emerald-200">
                {result.receiptCode}
              </span>
            </span>
          </div>
          <ul className="list-disc space-y-1 pl-6 text-xs text-emerald-800">
            {(result.lines || []).map((line) => (
              <li key={line.lineNo}>
                Dòng {line.lineNo}: Lô <span className="font-mono font-semibold">{line.batchCode}</span> · SL cơ sở:{' '}
                <strong className="tabular-nums">{line.baseQuantity}</strong> · Giá vốn cơ sở:{' '}
                <strong className="tabular-nums">{formatVnd(line.unitCostBase)}</strong>
                {line.expiryDate ? ` · HSD ${formatDateVi(line.expiryDate)}` : ''}
              </li>
            ))}
          </ul>
          {result.warnings && result.warnings.length > 0 && (
            <div className="flex items-start gap-2 rounded-xl border border-amber-300 bg-amber-50 p-3 text-xs text-amber-900">
              <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0 text-amber-600" />
              <div>
                <strong>Cảnh báo:</strong>{' '}
                {result.warnings.map((w) => `Dòng ${w.lineNo} (${w.reason})`).join('; ')}
              </div>
            </div>
          )}
        </div>
      )}

      <form onSubmit={handleSubmit} className="space-y-5">
        {/* Thông tin nhà cung cấp */}
        <div className="rounded-2xl border border-slate-200/80 bg-white p-5 shadow-card">
          <div className="max-w-md">
            <label className="block text-sm font-medium text-slate-700">Nhà cung cấp</label>
            <div className="relative mt-1.5">
              <Building2 className="pointer-events-none absolute left-3.5 top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400" />
              <input
                type="text"
                value={supplierName}
                onChange={(e) => setSupplierName(e.target.value)}
                placeholder="Ví dụ: Công ty Phân phối A"
                className="w-full rounded-xl border border-slate-300 bg-white py-2 pl-10 pr-3.5 text-sm focus:border-emerald-500 focus:outline-none focus:ring-2 focus:ring-emerald-500/20"
              />
            </div>
          </div>
        </div>

        {/* Chi tiết dòng nhập */}
        <div className="overflow-hidden rounded-2xl border border-slate-200/80 bg-white shadow-card">
          <div className="flex items-center justify-between border-b border-slate-100 px-5 py-4">
            <div>
              <h2 className="text-base font-bold text-slate-900">Chi tiết dòng nhập</h2>
              <p className="text-xs text-slate-500">{lines.length} dòng sản phẩm trong phiếu</p>
            </div>
            <button
              type="button"
              onClick={addLine}
              className="inline-flex items-center gap-1.5 rounded-xl border border-emerald-300 bg-emerald-50 px-3.5 py-2 text-xs font-semibold text-emerald-700 transition hover:bg-emerald-100"
            >
              <Plus className="h-3.5 w-3.5" />
              Thêm dòng
            </button>
          </div>

          <div className="overflow-x-auto">
            <table className="min-w-full divide-y divide-slate-100 text-sm">
              <thead className="bg-slate-50/80 text-left text-[11px] font-semibold uppercase tracking-wider text-slate-500">
                <tr>
                  <th className="px-3 py-3">#</th>
                  <th className="px-3 py-3">Sản phẩm *</th>
                  <th className="px-3 py-3">Đơn vị *</th>
                  <th className="px-3 py-3">SL *</th>
                  <th className="px-3 py-3">Giá nhập/ĐV *</th>
                  <th className="px-3 py-3">Mã lô</th>
                  <th className="px-3 py-3">NSX</th>
                  <th className="px-3 py-3">HSD</th>
                  <th className="px-3 py-3" />
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {lines.map((line, idx) => {
                  const lineNo = idx + 1;
                  const product = products.find((p) => String(p.productId) === line.productId);
                  const hasExpiry = line.productId ? hasExpiryMap[line.productId] !== false : true;
                  const isDiscrete = line.productId ? isDiscreteMap[line.productId] !== false : true;
                  const lineErrs = errorsByLineNo[lineNo] || [];

                  return (
                    <tr key={idx} className={lineErrs.length > 0 ? 'bg-rose-50/80' : 'hover:bg-slate-50/50'}>
                      <td className="px-3 py-3 text-xs font-bold tabular-nums text-slate-400">{lineNo}</td>
                      <td className="px-2 py-3">
                        <select
                          value={line.productId}
                          onChange={(e) => handleProductChange(idx, e.target.value)}
                          required
                          className="w-52 rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-sm focus:border-emerald-500 focus:outline-none focus:ring-2 focus:ring-emerald-500/20"
                        >
                          <option value="">-- Chọn sản phẩm --</option>
                          {products.map((p) => (
                            <option key={p.productId} value={p.productId}>
                              {p.sku} – {p.name}
                            </option>
                          ))}
                        </select>
                        {lineErrs.length > 0 && (
                          <div className="mt-1.5 text-xs font-semibold text-rose-600">{lineErrs.join(' · ')}</div>
                        )}
                      </td>
                      <td className="px-2 py-3">
                        <select
                          value={line.unitId}
                          onChange={(e) => updateLine(idx, 'unitId', e.target.value)}
                          required
                          className="w-32 rounded-lg border border-slate-300 bg-white px-2.5 py-1.5 text-sm focus:border-emerald-500 focus:outline-none focus:ring-2 focus:ring-emerald-500/20"
                        >
                          <option value="">-- ĐV --</option>
                          {(product?.units || []).map((u) => (
                            <option key={u.unitId} value={u.unitId}>
                              {u.unitName} (×{u.conversionFactor})
                            </option>
                          ))}
                        </select>
                      </td>
                      <td className="px-2 py-3">
                        <input
                          type="number"
                          step={isDiscrete ? '1' : 'any'}
                          min={isDiscrete ? '1' : '0.001'}
                          value={line.quantity}
                          onChange={(e) => updateLine(idx, 'quantity', e.target.value)}
                          required
                          className="w-20 rounded-lg border border-slate-300 px-2.5 py-1.5 text-sm tabular-nums focus:border-emerald-500 focus:outline-none focus:ring-2 focus:ring-emerald-500/20"
                        />
                      </td>
                      <td className="px-2 py-3">
                        <input
                          type="number"
                          step="1"
                          min="0"
                          value={line.unitCost}
                          onChange={(e) => updateLine(idx, 'unitCost', e.target.value)}
                          required
                          className="w-28 rounded-lg border border-slate-300 px-2.5 py-1.5 text-sm tabular-nums focus:border-emerald-500 focus:outline-none focus:ring-2 focus:ring-emerald-500/20"
                        />
                      </td>
                      {hasExpiry ? (
                        <>
                          <td className="px-2 py-3">
                            <input
                              type="text"
                              value={line.batchCode}
                              onChange={(e) => updateLine(idx, 'batchCode', e.target.value)}
                              placeholder="VD: L-2612"
                              className="w-28 rounded-lg border border-slate-300 px-2.5 py-1.5 font-mono text-sm focus:border-emerald-500 focus:outline-none focus:ring-2 focus:ring-emerald-500/20"
                            />
                          </td>
                          <td className="px-2 py-3">
                            <input
                              type="date"
                              value={line.mfgDate}
                              onChange={(e) => updateLine(idx, 'mfgDate', e.target.value)}
                              className="rounded-lg border border-slate-300 px-2 py-1.5 text-xs focus:border-emerald-500 focus:outline-none focus:ring-2 focus:ring-emerald-500/20"
                            />
                          </td>
                          <td className="px-2 py-3">
                            <input
                              type="date"
                              value={line.expiryDate}
                              onChange={(e) => updateLine(idx, 'expiryDate', e.target.value)}
                              className="rounded-lg border border-slate-300 px-2 py-1.5 text-xs focus:border-emerald-500 focus:outline-none focus:ring-2 focus:ring-emerald-500/20"
                            />
                          </td>
                        </>
                      ) : (
                        <td colSpan={3} className="px-2 py-3 text-center text-xs italic text-slate-400">
                          Hàng không quản lý HSD (tự sinh mã lô theo phiếu)
                        </td>
                      )}
                      <td className="px-3 py-3 text-right">
                        {lines.length > 1 && (
                          <button
                            type="button"
                            onClick={() => removeLine(idx)}
                            className="rounded-lg p-1.5 text-slate-400 transition hover:bg-rose-50 hover:text-rose-600"
                            aria-label="Xóa dòng"
                          >
                            <Trash2 className="h-4 w-4" />
                          </button>
                        )}
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>

          <div className="flex justify-end border-t border-slate-100 bg-slate-50/50 px-5 py-4">
            <button
              type="submit"
              disabled={submitting}
              className="inline-flex items-center gap-2 rounded-xl bg-emerald-600 px-6 py-2.5 text-sm font-semibold text-white shadow-sm transition hover:bg-emerald-700 disabled:opacity-60"
            >
              {submitting ? <Loader2 className="h-4 w-4 animate-spin" /> : <Save className="h-4 w-4" />}
              {submitting ? 'Đang ghi phiếu...' : 'Lưu phiếu nhập kho'}
            </button>
          </div>
        </div>
      </form>
    </div>
  );
}
