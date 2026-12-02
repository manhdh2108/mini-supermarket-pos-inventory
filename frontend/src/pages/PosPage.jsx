import { useEffect, useRef, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { completeOrderApi, quoteOrderApi } from '../api/posApi';
import { getProductsApi, lookupProductApi } from '../api/productApi';
import { ErrorBanner } from '../components/StatusState';
import { formatDateVi, formatVnd } from '../utils/format';

function generateIdemKey() {
  return crypto.randomUUID();
}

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
    setCart((prev) => prev.map((item) => (item.unitId === unitId ? { ...item, quantity: num } : item)));
    setInsufficientUnitIds((prev) => prev.filter((id) => id !== unitId));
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

  return (
    <div className="grid grid-cols-1 gap-6 lg:grid-cols-3">
      {/* Cột trái: Quét mã + Giỏ hàng */}
      <div className="space-y-4 lg:col-span-2">
        <div className="rounded-lg border border-slate-200 bg-white p-4">
          <form onSubmit={handleBarcodeSubmit} className="flex gap-2">
            <input
              ref={barcodeInputRef}
              type="text"
              value={barcode}
              onChange={(e) => setBarcode(e.target.value)}
              placeholder="Quét mã vạch (HID) rồi nhấn Enter..."
              className="flex-1 rounded-md border border-slate-300 px-3 py-2 font-mono text-sm focus:border-emerald-500 focus:outline-none focus:ring-1 focus:ring-emerald-500"
            />
            <button
              type="submit"
              className="rounded-md bg-emerald-600 px-4 py-2 text-sm font-medium text-white hover:bg-emerald-700"
            >
              Thêm
            </button>
            <button
              type="button"
              onClick={() => setShowNameSearch((v) => !v)}
              className="rounded-md border border-slate-300 px-3 py-2 text-sm text-slate-700 hover:bg-slate-50"
            >
              Tìm theo tên
            </button>
          </form>

          {scanError && (
            <div className="mt-3">
              <ErrorBanner error={scanError} />
            </div>
          )}

          {showNameSearch && (
            <div className="mt-3 space-y-2 rounded-md border border-slate-200 bg-slate-50 p-3">
              <form onSubmit={handleSearchByName} className="flex gap-2">
                <input
                  type="text"
                  value={nameKeyword}
                  onChange={(e) => setNameKeyword(e.target.value)}
                  placeholder="Nhập tên sản phẩm hoặc SKU..."
                  className="flex-1 rounded border border-slate-300 bg-white px-3 py-1.5 text-sm"
                />
                <button
                  type="submit"
                  disabled={searchingName}
                  className="rounded bg-slate-800 px-3 py-1.5 text-xs font-medium text-white"
                >
                  {searchingName ? 'Đang tìm...' : 'Tìm'}
                </button>
              </form>
              {searchResults.length > 0 && (
                <div className="max-h-48 divide-y divide-slate-200 overflow-y-auto rounded border border-slate-200 bg-white text-xs">
                  {searchResults.map((p) => (
                    <div key={p.productId} className="flex flex-wrap items-center justify-between gap-2 p-2">
                      <div>
                        <span className="font-mono font-medium">{p.sku}</span> – {p.name}
                      </div>
                      <div className="flex flex-wrap gap-1">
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
                              className="rounded border border-emerald-600 px-2 py-0.5 text-emerald-700 hover:bg-emerald-50"
                            >
                              + {u.unitName} ({formatVnd(u.salePrice)})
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

        <div className="overflow-x-auto rounded-lg border border-slate-200 bg-white">
          <div className="flex items-center justify-between border-b border-slate-200 px-4 py-3">
            <h2 className="font-semibold text-slate-800">Giỏ hàng ({cart.length} dòng)</h2>
            <button
              type="button"
              onClick={handleNewCart}
              className="rounded border border-slate-300 px-3 py-1 text-xs font-medium text-slate-700 hover:bg-slate-100"
            >
              Giỏ mới
            </button>
          </div>

          {cart.length === 0 ? (
            <div className="p-8 text-center text-sm text-slate-500">Không có dữ liệu — hãy quét mã vạch để thêm hàng</div>
          ) : (
            <table className="min-w-full divide-y divide-slate-200 text-sm">
              <thead className="bg-slate-50 text-left text-xs uppercase text-slate-600">
                <tr>
                  <th className="px-3 py-2">Hàng hóa</th>
                  <th className="px-3 py-2">Số lượng</th>
                  <th className="px-3 py-2 text-right">Đơn giá</th>
                  <th className="px-3 py-2 text-right">Thành tiền</th>
                  <th className="px-3 py-2">Lô đề nghị</th>
                  <th className="px-3 py-2" />
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {cart.map((item) => {
                  const qLine = quoteLineByUnitId.get(item.unitId);
                  const isShortage =
                    insufficientUnitIds.includes(item.unitId) || (qLine && !qLine.enoughStock);

                  return (
                    <tr key={item.unitId} className={isShortage ? 'bg-red-50' : ''}>
                      <td className="px-3 py-2">
                        <div className="font-medium text-slate-800">{item.productName}</div>
                        <div className="text-xs text-slate-500">
                          {item.sku} · {item.unitName}
                        </div>
                        {isShortage && (
                          <div className="mt-1 text-xs font-semibold text-red-600">Không đủ tồn bán hợp lệ</div>
                        )}
                      </td>
                      <td className="px-3 py-2">
                        <input
                          type="number"
                          min={item.isDiscrete ? '1' : '0.001'}
                          step={item.isDiscrete ? '1' : '0.1'}
                          value={item.quantity}
                          onChange={(e) => updateQuantity(item.unitId, e.target.value)}
                          className="w-20 rounded border border-slate-300 px-2 py-1 text-sm"
                        />
                      </td>
                      <td className="px-3 py-2 text-right">
                        {qLine ? formatVnd(qLine.unitPrice) : '…'}
                      </td>
                      <td className="px-3 py-2 text-right font-semibold">
                        {qLine ? formatVnd(qLine.lineTotal) : '…'}
                      </td>
                      <td className="px-3 py-2 text-xs text-slate-600">
                        {qLine?.lots?.map((l, idx) => (
                          <div key={idx}>
                            {l.batchCode} ({l.baseQty}) {l.expiryDate ? `· HSD ${formatDateVi(l.expiryDate)}` : ''}
                          </div>
                        ))}
                      </td>
                      <td className="px-3 py-2 text-right">
                        <button
                          type="button"
                          onClick={() => removeLine(item.unitId)}
                          className="text-xs text-red-600 hover:underline"
                        >
                          Xóa
                        </button>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          )}
        </div>
      </div>

      {/* Cột phải: Thanh toán tiền mặt */}
      <div className="space-y-4">
        <div className="rounded-lg border border-slate-200 bg-white p-5 space-y-4">
          <h2 className="text-base font-bold text-slate-800">Thanh toán tiền mặt</h2>

          <div className="space-y-2 border-y border-slate-200 py-3 text-sm">
            <div className="flex justify-between">
              <span className="text-slate-600">Tiền hàng (chưa VAT)</span>
              <span className="font-medium">{quoting ? 'Đang tính...' : formatVnd(quote?.subtotal || 0)}</span>
            </div>
            <div className="flex justify-between">
              <span className="text-slate-600">Thuế VAT</span>
              <span className="font-medium">{quoting ? 'Đang tính...' : formatVnd(quote?.taxAmount || 0)}</span>
            </div>
            <div className="flex justify-between text-base font-bold text-emerald-700">
              <span>Tổng thanh toán</span>
              <span>{quoting ? 'Đang tính...' : formatVnd(quote?.totalAmount || 0)}</span>
            </div>
          </div>

          <div>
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
              className={`mt-1 w-full rounded-md border px-3 py-2 text-sm focus:outline-none ${
                cashNotEnough
                  ? 'border-red-500 bg-red-50 focus:border-red-600'
                  : 'border-slate-300 focus:border-emerald-500'
              }`}
            />
          </div>

          {priceChangedTotal != null && (
            <div className="rounded-md border border-amber-300 bg-amber-50 p-3 text-xs text-amber-800">
              Giá vừa thay đổi. Tổng tiền mới: <strong>{formatVnd(priceChangedTotal)}</strong>. Vui lòng kiểm tra lại và bấm Hoàn tất để xác nhận.
            </div>
          )}

          <ErrorBanner error={completeError} />

          {canRetrySameKey ? (
            <button
              type="button"
              disabled={completing}
              onClick={handleComplete}
              className="w-full rounded-md bg-amber-600 px-4 py-2.5 text-sm font-semibold text-white hover:bg-amber-700 disabled:opacity-60"
            >
              {completing ? 'Đang gửi lại...' : 'Gửi lại (giữ nguyên mã đơn)'}
            </button>
          ) : (
            <button
              type="button"
              disabled={completing || quoting || !quote || cart.length === 0 || hasShortageInQuote}
              onClick={handleComplete}
              className="w-full rounded-md bg-emerald-600 px-4 py-2.5 text-sm font-semibold text-white hover:bg-emerald-700 disabled:opacity-50"
            >
              {completing ? 'Đang chốt đơn...' : 'Hoàn tất đơn hàng'}
            </button>
          )}

          <div className="text-[11px] text-slate-400">
            Idempotency-Key: <span className="font-mono">{idemKey}</span>
          </div>
        </div>
      </div>
    </div>
  );
}
