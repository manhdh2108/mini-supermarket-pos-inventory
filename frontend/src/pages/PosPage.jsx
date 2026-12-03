import { useEffect, useRef, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import {
  AlertTriangle,
  Banknote,
  CheckCircle2,
  Loader2,
  Minus,
  Plus,
  RefreshCw,
  RotateCcw,
  ScanBarcode,
  Search,
  ShoppingCart,
  Trash2,
  X
} from 'lucide-react';
import { completeOrderApi, quoteOrderApi } from '../api/posApi';
import { getProductsApi, lookupProductApi } from '../api/productApi';
import { ErrorBanner } from '../components/StatusState';
import { formatDateVi, formatVnd } from '../utils/format';

function generateIdemKey() {
  return crypto.randomUUID();
}

const QUICK_CASH_AMOUNTS = [50000, 100000, 200000, 500000];

// Màn 2: Bán hàng POS tiền mặt (Mục 9.3, R-17: không tự tính tiền, lấy tổng từ API quote)
export default function PosPage() {
  const navigate = useNavigate();
  const barcodeInputRef = useRef(null);

  const [barcode, setBarcode] = useState('');
  const [scanError, setScanError] = useState(null);
  const [showNameSearch, setShowNameSearch] = useState(false);
  const [nameKeyword, setNameKeyword] = useState('');
  const [searchResults, setSearchResults] = useState([]);
  const [searchingName, setSearchingName] = useState(false);

  // Giỏ hàng giữ ở state: [{ unitId, productName, sku, unitName, isDiscrete, quantity }]
  const [cart, setCart] = useState([]);
  const [idemKey, setIdemKey] = useState(() => generateIdemKey());
  const [quote, setQuote] = useState(null);
  const [quoting, setQuoting] = useState(false);
  const [quoteError, setQuoteError] = useState(null);

  const [cashReceived, setCashReceived] = useState('');
  const [completing, setCompleting] = useState(false);
  const [completeError, setCompleteError] = useState(null);
  const [canRetrySameKey, setCanRetrySameKey] = useState(false);
  const [priceChangedTotal, setPriceChangedTotal] = useState(null);
  const [insufficientUnitIds, setInsufficientUnitIds] = useState([]);
  const [cashNotEnough, setCashNotEnough] = useState(false);

  // Ô quét mã luôn có tiêu điểm khi mở màn
  useEffect(() => {
    barcodeInputRef.current?.focus();
  }, []);

  // Debounce 300 ms mỗi khi giỏ thay đổi rồi gọi API 12 (quote)
  useEffect(() => {
    if (cart.length === 0) {
      setQuote(null);
      setQuoteError(null);
      setInsufficientUnitIds([]);
      return;
    }

    const timer = setTimeout(() => {
      runQuote(cart);
    }, 300);

    return () => clearTimeout(timer);
  }, [cart]);

  async function runQuote(currentCart) {
    setQuoting(true);
    setQuoteError(null);
    try {
      const items = currentCart.map((c) => ({ unitId: c.unitId, quantity: c.quantity }));
      const res = await quoteOrderApi(items);
      setQuote(res);
    } catch (err) {
      setQuoteError(err);
    } finally {
      setQuoting(false);
    }
  }

  function addUnitToCart(unitInfo) {
    setCart((prev) => {
      const existing = prev.find((item) => item.unitId === unitInfo.unitId);
      if (existing) {
        return prev.map((item) =>
          item.unitId === unitInfo.unitId
            ? { ...item, quantity: Number((item.quantity + 1).toFixed(3)) }
            : item
        );
      }
      return [...prev, { ...unitInfo, quantity: 1 }];
    });
    setCompleteError(null);
    setPriceChangedTotal(null);
    setCanRetrySameKey(false);
    setInsufficientUnitIds([]);
    barcodeInputRef.current?.focus();
  }

  async function handleBarcodeSubmit(e) {
    e.preventDefault();
    const code = barcode.trim();
    if (!code) return;
    setScanError(null);
    try {
      const res = await lookupProductApi(code, 1);
      addUnitToCart({
        unitId: res.unit.unitId,
        sku: res.sku,
        productName: res.name,
        unitName: res.unit.unitName,
        isDiscrete: res.isDiscrete
      });
      setBarcode('');
      setShowNameSearch(false);
    } catch (err) {
      setScanError(err);
      if (err.code === 'PRODUCT_NOT_FOUND') {
        setShowNameSearch(true);
        setNameKeyword(code);
      }
    } finally {
      barcodeInputRef.current?.focus();
    }
  }

  async function handleSearchByName(e) {
    e.preventDefault();
    setSearchingName(true);
    try {
      const res = await getProductsApi({ keyword: nameKeyword.trim(), page: 0, size: 10 });
      setSearchResults(res.items || []);
    } catch (err) {
      setScanError(err);
    } finally {
      setSearchingName(false);
    }
  }

  function updateQuantity(unitId, newQty) {
    const num = Number(newQty);
    if (Number.isNaN(num) || num <= 0) return;
    setCart((prev) =>
      prev.map((item) => (item.unitId === unitId ? { ...item, quantity: Number(num.toFixed(3)) } : item))
    );
    setInsufficientUnitIds((prev) => prev.filter((id) => id !== unitId));
  }

  function stepQuantity(item, delta) {
    const step = item.isDiscrete ? 1 : 0.1;
    const next = Number((item.quantity + delta * step).toFixed(3));
    if (next <= 0) return;
    updateQuantity(item.unitId, next);
  }

  function removeLine(unitId) {
    setCart((prev) => prev.filter((item) => item.unitId !== unitId));
    setInsufficientUnitIds((prev) => prev.filter((id) => id !== unitId));
    barcodeInputRef.current?.focus();
  }

  // Nút Giỏ mới: tạo giỏ trắng và sinh Idempotency-Key mới
  function handleNewCart() {
    setCart([]);
    setQuote(null);
    setCashReceived('');
    setIdemKey(generateIdemKey());
    setCompleteError(null);
    setCanRetrySameKey(false);
    setPriceChangedTotal(null);
    setInsufficientUnitIds([]);
    setCashNotEnough(false);
    setScanError(null);
    barcodeInputRef.current?.focus();
  }

  async function handleComplete() {
    if (!quote || cart.length === 0 || completing) return;
    setCompleting(true);
    setCompleteError(null);
    setCanRetrySameKey(false);
    setPriceChangedTotal(null);
    setInsufficientUnitIds([]);
    setCashNotEnough(false);

    const payload = {
      paymentMethod: 'CASH',
      cashReceived: Number(cashReceived || 0),
      expectedTotal: quote.totalAmount,
      items: cart.map((c) => ({ unitId: c.unitId, quantity: c.quantity }))
    };

    try {
      const order = await completeOrderApi(payload, idemKey);
      // 201 hoặc 200: tạo giỏ mới và chuyển sang màn Hóa đơn
      setCart([]);
      setQuote(null);
      setCashReceived('');
      setIdemKey(generateIdemKey());
      navigate(`/pos/orders/${order.orderId}`);
    } catch (err) {
      if (err.code === 'NETWORK_ERROR') {
        setCompleteError({
          code: 'NETWORK_ERROR',
          message: 'Chưa rõ kết quả do mất mạng hoặc hết thời gian chờ. Bấm "Gửi lại" để giữ nguyên mã đơn.',
          details: []
        });
        setCanRetrySameKey(true);
      } else if (err.code === 'STOCK_BUSY') {
        setCompleteError(err);
        setCanRetrySameKey(true);
      } else if (err.code === 'PRICE_CHANGED') {
        const newTotal = err.details?.[0]?.newTotal;
        setPriceChangedTotal(newTotal ?? null);
        setCompleteError(err);
        // Tự động quote lại để thu ngân thấy tổng mới và xác nhận
        runQuote(cart);
      } else if (err.code === 'INSUFFICIENT_STOCK') {
        const badIds = (err.details || []).map((d) => d.unitId);
        setInsufficientUnitIds(badIds);
        setCompleteError(err);
      } else if (err.code === 'CASH_NOT_ENOUGH') {
        setCashNotEnough(true);
        setCompleteError(err);
      } else {
        setCompleteError(err);
      }
    } finally {
      setCompleting(false);
    }
  }

  const quoteLineByUnitId = new Map((quote?.items || []).map((line) => [line.unitId, line]));
  const hasShortageInQuote = (quote?.items || []).some((line) => !line.enoughStock);
  const cashNum = Number(cashReceived || 0);
  const estimatedChange =
    quote && cashReceived !== '' && !Number.isNaN(cashNum) && cashNum >= quote.totalAmount
      ? cashNum - quote.totalAmount
      : null;

  return (
    <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
      {/* Cột trái: Quét mã + Giỏ hàng */}
      <div className="space-y-4 lg:col-span-8">
        {/* Thanh quét mã vạch nổi bật */}
        <div className="rounded-2xl border border-slate-200/80 bg-white p-4 shadow-card">
          <form onSubmit={handleBarcodeSubmit} className="flex flex-col gap-2.5 sm:flex-row">
            <div className="relative flex-1">
              <ScanBarcode className="pointer-events-none absolute left-3.5 top-1/2 h-5 w-5 -translate-y-1/2 text-emerald-600" />
              <input
                ref={barcodeInputRef}
                type="text"
                value={barcode}
                onChange={(e) => setBarcode(e.target.value)}
                placeholder="Quét mã vạch (HID) hoặc nhập mã rồi nhấn Enter..."
                className="w-full rounded-xl border border-slate-300 bg-slate-50/50 py-2.5 pl-11 pr-3.5 font-mono text-sm text-slate-900 placeholder:font-sans placeholder:text-slate-400 transition focus:border-emerald-500 focus:bg-white focus:outline-none focus:ring-2 focus:ring-emerald-500/20"
              />
            </div>
            <div className="flex gap-2">
              <button
                type="submit"
                className="flex flex-1 items-center justify-center gap-1.5 rounded-xl bg-emerald-600 px-5 py-2.5 text-sm font-semibold text-white shadow-sm transition hover:bg-emerald-700 sm:flex-none"
              >
                <Plus className="h-4 w-4" />
                Thêm
              </button>
              <button
                type="button"
                onClick={() => setShowNameSearch((v) => !v)}
                className={`flex flex-1 items-center justify-center gap-1.5 rounded-xl border px-3.5 py-2.5 text-sm font-medium transition sm:flex-none ${
                  showNameSearch
                    ? 'border-emerald-300 bg-emerald-50 text-emerald-700'
                    : 'border-slate-300 bg-white text-slate-700 hover:bg-slate-50'
                }`}
              >
                <Search className="h-4 w-4" />
                Tìm theo tên
              </button>
            </div>
          </form>

          {scanError && (
            <div className="mt-3">
              <ErrorBanner error={scanError} />
            </div>
          )}

          {showNameSearch && (
            <div className="mt-3 space-y-3 rounded-xl border border-slate-200 bg-slate-50/80 p-3.5">
              <div className="flex items-center justify-between">
                <span className="text-xs font-semibold uppercase tracking-wide text-slate-500">
                  Tìm nhanh sản phẩm theo tên / SKU
                </span>
                <button
                  type="button"
                  onClick={() => setShowNameSearch(false)}
                  className="rounded-md p-1 text-slate-400 hover:bg-slate-200/70 hover:text-slate-700"
                >
                  <X className="h-3.5 w-3.5" />
                </button>
              </div>
              <form onSubmit={handleSearchByName} className="flex gap-2">
                <input
                  type="text"
                  value={nameKeyword}
                  onChange={(e) => setNameKeyword(e.target.value)}
                  placeholder="Nhập tên sản phẩm hoặc SKU..."
                  className="flex-1 rounded-xl border border-slate-300 bg-white px-3.5 py-2 text-sm focus:border-emerald-500 focus:outline-none focus:ring-2 focus:ring-emerald-500/20"
                />
                <button
                  type="submit"
                  disabled={searchingName}
                  className="flex items-center gap-1.5 rounded-xl bg-slate-900 px-4 py-2 text-xs font-semibold text-white transition hover:bg-slate-800 disabled:opacity-60"
                >
                  {searchingName && <Loader2 className="h-3.5 w-3.5 animate-spin" />}
                  {searchingName ? 'Đang tìm...' : 'Tìm'}
                </button>
              </form>
              {searchResults.length > 0 && (
                <div className="max-h-56 divide-y divide-slate-100 overflow-y-auto rounded-xl border border-slate-200 bg-white">
                  {searchResults.map((p) => (
                    <div key={p.productId} className="flex flex-wrap items-center justify-between gap-2 px-3.5 py-2.5 text-xs">
                      <div className="flex items-center gap-2">
                        <span className="rounded bg-slate-100 px-1.5 py-0.5 font-mono font-semibold text-slate-700">
                          {p.sku}
                        </span>
                        <span className="font-medium text-slate-800">{p.name}</span>
                      </div>
                      <div className="flex flex-wrap gap-1.5">
                        {(p.units || [])
                          .filter((u) => u.isActive)
                          .map((u) => (
                            <button
                              key={u.unitId}
                              type="button"
                              onClick={() =>
                                addUnitToCart({
                                  unitId: u.unitId,
                                  sku: p.sku,
                                  productName: p.name,
                                  unitName: u.unitName,
                                  isDiscrete: true
                                })
                              }
                              className="inline-flex items-center gap-1 rounded-lg border border-emerald-200 bg-emerald-50/70 px-2.5 py-1 font-medium text-emerald-700 transition hover:bg-emerald-600 hover:text-white"
                            >
                              <Plus className="h-3 w-3" />
                              {u.unitName} · <span className="tabular-nums font-semibold">{formatVnd(u.salePrice)}</span>
                            </button>
                          ))}
                      </div>
                    </div>
                  ))}
                </div>
              )}
            </div>
          )}
        </div>

        <ErrorBanner error={quoteError} />

        {/* Bảng giỏ hàng */}
        <div className="overflow-hidden rounded-2xl border border-slate-200/80 bg-white shadow-card">
          <div className="flex items-center justify-between border-b border-slate-100 px-5 py-3.5">
            <div className="flex items-center gap-2.5">
              <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-emerald-50 text-emerald-700">
                <ShoppingCart className="h-4 w-4" />
              </div>
              <h2 className="text-base font-bold text-slate-900">Giỏ hàng</h2>
              <span className="rounded-full bg-slate-100 px-2.5 py-0.5 text-xs font-semibold text-slate-600 tabular-nums">
                {cart.length} dòng
              </span>
            </div>
            <button
              type="button"
              onClick={handleNewCart}
              className="inline-flex items-center gap-1.5 rounded-lg border border-slate-200 bg-white px-3 py-1.5 text-xs font-medium text-slate-700 transition hover:bg-slate-50"
            >
              <RotateCcw className="h-3.5 w-3.5" />
              Giỏ mới
            </button>
          </div>

          {cart.length === 0 ? (
            <div className="flex flex-col items-center justify-center gap-2.5 px-6 py-16 text-center">
              <div className="flex h-12 w-12 items-center justify-center rounded-2xl bg-slate-100 text-slate-400">
                <ScanBarcode className="h-6 w-6" />
              </div>
              <p className="text-sm font-semibold text-slate-700">Giỏ hàng đang trống</p>
              <p className="text-xs text-slate-500">
                Quét mã vạch sản phẩm hoặc bấm &ldquo;Tìm theo tên&rdquo; để thêm vào đơn hàng.
              </p>
            </div>
          ) : (
            <div className="overflow-x-auto">
              <table className="min-w-full divide-y divide-slate-100 text-sm">
                <thead className="bg-slate-50/80 text-left text-[11px] font-semibold uppercase tracking-wider text-slate-500">
                  <tr>
                    <th className="px-4 py-3">Hàng hóa</th>
                    <th className="px-4 py-3">Số lượng</th>
                    <th className="px-4 py-3 text-right">Đơn giá</th>
                    <th className="px-4 py-3 text-right">Thành tiền</th>
                    <th className="px-4 py-3">Lô đề nghị (FEFO)</th>
                    <th className="px-3 py-3" />
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {cart.map((item) => {
                    const qLine = quoteLineByUnitId.get(item.unitId);
                    const isShortage =
                      insufficientUnitIds.includes(item.unitId) || (qLine && !qLine.enoughStock);

                    return (
                      <tr
                        key={item.unitId}
                        className={`transition-colors ${
                          isShortage ? 'bg-rose-50/80' : 'hover:bg-slate-50/60'
                        }`}
                      >
                        <td className="px-4 py-3.5">
                          <div className="font-semibold text-slate-900">{item.productName}</div>
                          <div className="mt-0.5 flex items-center gap-1.5 text-xs text-slate-500">
                            <span className="font-mono">{item.sku}</span>
                            <span>·</span>
                            <span className="rounded bg-slate-100 px-1.5 py-0.5 font-medium text-slate-700">
                              {item.unitName}
                            </span>
                          </div>
                          {isShortage && (
                            <div className="mt-1.5 inline-flex items-center gap-1 rounded-md bg-rose-100 px-2 py-0.5 text-xs font-semibold text-rose-700">
                              <AlertTriangle className="h-3 w-3" />
                              Không đủ tồn bán hợp lệ
                            </div>
                          )}
                        </td>
                        <td className="px-4 py-3.5">
                          <div className="inline-flex items-center rounded-xl border border-slate-200 bg-white p-0.5 shadow-sm">
                            <button
                              type="button"
                              onClick={() => stepQuantity(item, -1)}
                              className="flex h-7 w-7 items-center justify-center rounded-lg text-slate-500 transition hover:bg-slate-100 hover:text-slate-900"
                              aria-label="Giảm số lượng"
                            >
                              <Minus className="h-3.5 w-3.5" />
                            </button>
                            <input
                              type="number"
                              min={item.isDiscrete ? '1' : '0.001'}
                              step={item.isDiscrete ? '1' : '0.1'}
                              value={item.quantity}
                              onChange={(e) => updateQuantity(item.unitId, e.target.value)}
                              className="w-16 border-0 bg-transparent px-1 py-1 text-center text-sm font-semibold tabular-nums text-slate-900 focus:outline-none"
                            />
                            <button
                              type="button"
                              onClick={() => stepQuantity(item, 1)}
                              className="flex h-7 w-7 items-center justify-center rounded-lg text-slate-500 transition hover:bg-slate-100 hover:text-slate-900"
                              aria-label="Tăng số lượng"
                            >
                              <Plus className="h-3.5 w-3.5" />
                            </button>
                          </div>
                        </td>
                        <td className="px-4 py-3.5 text-right tabular-nums text-slate-600">
                          {qLine ? formatVnd(qLine.unitPrice) : '…'}
                        </td>
                        <td className="px-4 py-3.5 text-right font-bold tabular-nums text-slate-900">
                          {qLine ? formatVnd(qLine.lineTotal) : '…'}
                        </td>
                        <td className="px-4 py-3.5">
                          <div className="flex flex-wrap gap-1">
                            {qLine?.lots?.map((l, idx) => (
                              <span
                                key={idx}
                                className="inline-flex items-center rounded-md bg-slate-100 px-2 py-0.5 font-mono text-[11px] text-slate-700"
                              >
                                {l.batchCode} ({l.baseQty})
                                {l.expiryDate ? ` · ${formatDateVi(l.expiryDate)}` : ''}
                              </span>
                            ))}
                          </div>
                        </td>
                        <td className="px-3 py-3.5 text-right">
                          <button
                            type="button"
                            onClick={() => removeLine(item.unitId)}
                            className="rounded-lg p-1.5 text-slate-400 transition hover:bg-rose-50 hover:text-rose-600"
                            aria-label="Xóa dòng"
                          >
                            <Trash2 className="h-4 w-4" />
                          </button>
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
          )}
        </div>
      </div>

      {/* Cột phải: Bảng thanh toán tiền mặt */}
      <div className="lg:col-span-4">
        <div className="sticky top-20 space-y-5 rounded-2xl border border-slate-200/80 bg-white p-5 shadow-card">
          <div className="flex items-center justify-between">
            <div className="flex items-center gap-2.5">
              <div className="flex h-8 w-8 items-center justify-center rounded-lg bg-emerald-50 text-emerald-700">
                <Banknote className="h-4 w-4" />
              </div>
              <h2 className="text-base font-bold text-slate-900">Thanh toán tiền mặt</h2>
            </div>
            {quoting && (
              <span className="inline-flex items-center gap-1 text-xs font-medium text-emerald-600">
                <Loader2 className="h-3.5 w-3.5 animate-spin" />
                Đang tính
              </span>
            )}
          </div>

          {/* Tổng tiền nổi bật */}
          <div className="rounded-2xl bg-slate-950 p-4 text-white">
            <div className="space-y-1.5 border-b border-slate-800 pb-3 text-xs text-slate-300">
              <div className="flex justify-between">
                <span>Tiền hàng (chưa VAT)</span>
                <span className="font-medium tabular-nums text-white">
                  {quoting ? 'Đang tính...' : formatVnd(quote?.subtotal || 0)}
                </span>
              </div>
              <div className="flex justify-between">
                <span>Thuế VAT</span>
                <span className="font-medium tabular-nums text-white">
                  {quoting ? 'Đang tính...' : formatVnd(quote?.taxAmount || 0)}
                </span>
              </div>
            </div>
            <div className="mt-3 flex items-baseline justify-between">
              <span className="text-xs font-medium uppercase tracking-wider text-slate-400">
                Tổng thanh toán
              </span>
              <span className="text-2xl font-bold tracking-tight tabular-nums text-emerald-400">
                {quoting ? '…' : formatVnd(quote?.totalAmount || 0)}
              </span>
            </div>
          </div>

          {/* Nhập tiền khách đưa + mệnh giá nhanh */}
          <div className="space-y-2.5">
            <label className="block text-sm font-medium text-slate-700" htmlFor="cashReceived">
              Tiền khách đưa (VND)
            </label>
            <input
              id="cashReceived"
              type="number"
              min="0"
              step="1000"
              value={cashReceived}
              onChange={(e) => {
                setCashReceived(e.target.value);
                setCashNotEnough(false);
              }}
              placeholder="Nhập số tiền khách đưa"
              className={`w-full rounded-xl border px-3.5 py-2.5 text-base font-semibold tabular-nums transition focus:outline-none focus:ring-2 ${
                cashNotEnough
                  ? 'border-rose-400 bg-rose-50 text-rose-900 focus:border-rose-500 focus:ring-rose-500/20'
                  : 'border-slate-300 text-slate-900 focus:border-emerald-500 focus:ring-emerald-500/20'
              }`}
            />

            {/* Nút chọn nhanh mệnh giá */}
            <div className="flex flex-wrap gap-1.5">
              {quote && quote.totalAmount > 0 && (
                <button
                  type="button"
                  onClick={() => {
                    setCashReceived(String(quote.totalAmount));
                    setCashNotEnough(false);
                  }}
                  className="rounded-lg border border-emerald-200 bg-emerald-50 px-2.5 py-1 text-xs font-semibold text-emerald-700 transition hover:bg-emerald-100"
                >
                  Đúng tiền
                </button>
              )}
              {QUICK_CASH_AMOUNTS.map((amt) => (
                <button
                  key={amt}
                  type="button"
                  onClick={() => {
                    setCashReceived(String(amt));
                    setCashNotEnough(false);
                  }}
                  className="rounded-lg border border-slate-200 bg-slate-50 px-2.5 py-1 text-xs font-medium tabular-nums text-slate-700 transition hover:bg-slate-100"
                >
                  {amt / 1000}k
                </button>
              ))}
            </div>

            {estimatedChange !== null && (
              <div className="flex items-center justify-between rounded-xl bg-emerald-50/80 px-3.5 py-2 text-xs text-emerald-800 ring-1 ring-emerald-200/70">
                <span className="font-medium">Tiền thừa dự kiến</span>
                <span className="text-sm font-bold tabular-nums text-emerald-700">
                  {formatVnd(estimatedChange)}
                </span>
              </div>
            )}
          </div>

          {priceChangedTotal != null && (
            <div className="flex items-start gap-2.5 rounded-xl border border-amber-300 bg-amber-50 p-3 text-xs text-amber-900">
              <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0 text-amber-600" />
              <div>
                Giá vừa thay đổi. Tổng tiền mới: <strong className="tabular-nums">{formatVnd(priceChangedTotal)}</strong>. Vui lòng kiểm tra lại và bấm Hoàn tất để xác nhận.
              </div>
            </div>
          )}

          <ErrorBanner error={completeError} />

          {canRetrySameKey ? (
            <button
              type="button"
              disabled={completing}
              onClick={handleComplete}
              className="flex w-full items-center justify-center gap-2 rounded-xl bg-amber-600 px-4 py-3 text-sm font-semibold text-white shadow-sm transition hover:bg-amber-700 disabled:opacity-60"
            >
              {completing ? <Loader2 className="h-4 w-4 animate-spin" /> : <RefreshCw className="h-4 w-4" />}
              {completing ? 'Đang gửi lại...' : 'Gửi lại (giữ nguyên mã đơn)'}
            </button>
          ) : (
            <button
              type="button"
              disabled={completing || quoting || !quote || cart.length === 0 || hasShortageInQuote}
              onClick={handleComplete}
              className="flex w-full items-center justify-center gap-2 rounded-xl bg-emerald-600 px-4 py-3 text-sm font-semibold text-white shadow-sm transition hover:bg-emerald-700 disabled:cursor-not-allowed disabled:opacity-50"
            >
              {completing ? <Loader2 className="h-4 w-4 animate-spin" /> : <CheckCircle2 className="h-4 w-4" />}
              {completing ? 'Đang chốt đơn...' : 'Hoàn tất đơn hàng'}
            </button>
          )}

          <div className="border-t border-slate-100 pt-3 text-[11px] text-slate-400">
            Idempotency-Key: <span className="font-mono break-all">{idemKey}</span>
          </div>
        </div>
      </div>
    </div>
  );
}
