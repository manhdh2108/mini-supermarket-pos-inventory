import { useEffect, useState } from 'react';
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
    <div className="space-y-4">
      <h1 className="text-xl font-bold text-slate-800">Lập phiếu nhập kho</h1>

      <ErrorBanner error={error} />

      {result && (
        <div className="space-y-2 rounded-lg border border-emerald-200 bg-emerald-50 p-4 text-sm text-emerald-800">
          <div className="font-semibold">
            Nhập kho thành công — Mã phiếu: <span className="font-mono">{result.receiptCode}</span>
          </div>
          <ul className="list-disc pl-5 text-xs">
            {(result.lines || []).map((line) => (
              <li key={line.lineNo}>
                Dòng {line.lineNo}: Lô <span className="font-mono">{line.batchCode}</span> · SL cơ sở:{' '}
                <strong>{line.baseQuantity}</strong> · Giá vốn cơ sở: <strong>{formatVnd(line.unitCostBase)}</strong>
                {line.expiryDate ? ` · HSD ${formatDateVi(line.expiryDate)}` : ''}
              </li>
            ))}
          </ul>
          {result.warnings && result.warnings.length > 0 && (
            <div className="rounded border border-amber-300 bg-amber-50 p-2 text-xs text-amber-800">
              <strong>Cảnh báo:</strong>{' '}
              {result.warnings.map((w) => `Dòng ${w.lineNo} (${w.reason})`).join('; ')}
            </div>
          )}
        </div>
      )}

      <form onSubmit={handleSubmit} className="space-y-4 rounded-lg border border-slate-200 bg-white p-5">
        <div className="max-w-md">
          <label className="block text-sm font-medium text-slate-700">Nhà cung cấp</label>
          <input
            type="text"
            value={supplierName}
            onChange={(e) => setSupplierName(e.target.value)}
            placeholder="Ví dụ: Công ty Phân phối A"
            className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm"
          />
        </div>

        <div className="flex items-center justify-between">
          <h2 className="text-sm font-semibold text-slate-800">Chi tiết dòng nhập</h2>
          <button
            type="button"
            onClick={addLine}
            className="rounded border border-emerald-600 px-3 py-1 text-xs font-medium text-emerald-700 hover:bg-emerald-50"
          >
            + Thêm dòng
          </button>
        </div>

        <div className="overflow-x-auto">
          <table className="min-w-full divide-y divide-slate-200 text-sm">
            <thead className="bg-slate-50 text-left text-xs uppercase text-slate-600">
              <tr>
                <th className="px-2 py-2">#</th>
                <th className="px-2 py-2">Sản phẩm *</th>
                <th className="px-2 py-2">Đơn vị *</th>
                <th className="px-2 py-2">SL *</th>
                <th className="px-2 py-2">Giá nhập/ĐV *</th>
                <th className="px-2 py-2">Mã lô</th>
                <th className="px-2 py-2">NSX</th>
                <th className="px-2 py-2">HSD</th>
                <th className="px-2 py-2" />
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {lines.map((line, idx) => {
                const lineNo = idx + 1;
                const product = products.find((p) => String(p.productId) === line.productId);
                const hasExpiry = line.productId ? hasExpiryMap[line.productId] !== false : true;
                const lineErrs = errorsByLineNo[lineNo] || [];

                return (
                  <tr key={idx} className={lineErrs.length > 0 ? 'bg-red-50' : ''}>
                    <td className="px-2 py-2 text-xs font-semibold text-slate-500">{lineNo}</td>
                    <td className="px-2 py-2">
                      <select
                        value={line.productId}
                        onChange={(e) => handleProductChange(idx, e.target.value)}
                        required
                        className="w-48 rounded border border-slate-300 px-2 py-1 text-sm"
                      >
                        <option value="">-- Chọn sản phẩm --</option>
                        {products.map((p) => (
                          <option key={p.productId} value={p.productId}>
                            {p.sku} – {p.name}
                          </option>
                        ))}
                      </select>
                      {lineErrs.length > 0 && (
                        <div className="mt-1 text-xs font-medium text-red-600">{lineErrs.join(' · ')}</div>
                      )}
                    </td>
                    <td className="px-2 py-2">
                      <select
                        value={line.unitId}
                        onChange={(e) => updateLine(idx, 'unitId', e.target.value)}
                        required
                        className="w-28 rounded border border-slate-300 px-2 py-1 text-sm"
                      >
                        <option value="">-- ĐV --</option>
                        {(product?.units || []).map((u) => (
                          <option key={u.unitId} value={u.unitId}>
                            {u.unitName} (×{u.conversionFactor})
                          </option>
                        ))}
                      </select>
                    </td>
                    <td className="px-2 py-2">
                      <input
                        type="number"
                        step="0.001"
                        min="0.001"
                        value={line.quantity}
                        onChange={(e) => updateLine(idx, 'quantity', e.target.value)}
                        required
                        className="w-20 rounded border border-slate-300 px-2 py-1 text-sm"
                      />
                    </td>
                    <td className="px-2 py-2">
                      <input
                        type="number"
                        step="1"
                        min="0"
                        value={line.unitCost}
                        onChange={(e) => updateLine(idx, 'unitCost', e.target.value)}
                        required
                        className="w-28 rounded border border-slate-300 px-2 py-1 text-sm"
                      />
                    </td>
                    {hasExpiry ? (
                      <>
                        <td className="px-2 py-2">
                          <input
                            type="text"
                            value={line.batchCode}
                            onChange={(e) => updateLine(idx, 'batchCode', e.target.value)}
                            placeholder="VD: L-2612"
                            className="w-28 rounded border border-slate-300 px-2 py-1 font-mono text-sm"
                          />
                        </td>
                        <td className="px-2 py-2">
                          <input
                            type="date"
                            value={line.mfgDate}
                            onChange={(e) => updateLine(idx, 'mfgDate', e.target.value)}
                            className="rounded border border-slate-300 px-2 py-1 text-xs"
                          />
                        </td>
                        <td className="px-2 py-2">
                          <input
                            type="date"
                            value={line.expiryDate}
                            onChange={(e) => updateLine(idx, 'expiryDate', e.target.value)}
                            className="rounded border border-slate-300 px-2 py-1 text-xs"
                          />
                        </td>
                      </>
                    ) : (
                      <td colSpan={3} className="px-2 py-2 text-center text-xs italic text-slate-400">
                        Hàng không quản lý HSD (tự sinh mã lô theo phiếu)
                      </td>
                    )}
                    <td className="px-2 py-2 text-right">
                      {lines.length > 1 && (
                        <button
                          type="button"
                          onClick={() => removeLine(idx)}
                          className="text-xs text-red-600 hover:underline"
                        >
                          Xóa
                        </button>
                      )}
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        </div>

        <div className="flex justify-end">
          <button
            type="submit"
            disabled={submitting}
            className="rounded-md bg-emerald-600 px-5 py-2 text-sm font-semibold text-white hover:bg-emerald-700 disabled:opacity-60"
          >
            {submitting ? 'Đang ghi phiếu...' : 'Lưu phiếu nhập kho'}
          </button>
        </div>
      </form>
    </div>
  );
}
