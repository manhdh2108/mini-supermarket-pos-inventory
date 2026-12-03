import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { ChevronLeft, ChevronRight, Package, Pencil, Plus, Search } from 'lucide-react';
import { getProductsApi } from '../api/productApi';
import { useAuth } from '../auth/AuthContext';
import { EmptyState, ErrorBanner, LoadingState } from '../components/StatusState';
import { formatVnd } from '../utils/format';

// Màn 8: Danh sách sản phẩm (tìm kiếm, phân trang; Quản lý có thêm Thêm, Sửa và lọc ngừng bán)
export default function ProductListPage() {
  const { user } = useAuth();
  const isManager = user?.role === 'MANAGER';

  const [keyword, setKeyword] = useState('');
  const [appliedKeyword, setAppliedKeyword] = useState('');
  const [includeInactive, setIncludeInactive] = useState(false);
  const [page, setPage] = useState(0);
  const pageSize = 20;

  const [data, setData] = useState({ items: [], totalItems: 0 });
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  useEffect(() => {
    let active = true;
    setLoading(true);
    setError(null);

    getProductsApi({
      keyword: appliedKeyword,
      page,
      size: pageSize,
      includeInactive: isManager && includeInactive
    })
      .then((res) => {
        if (active) setData(res);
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
  }, [appliedKeyword, includeInactive, page, isManager]);

  function handleSearch(e) {
    e.preventDefault();
    setPage(0);
    setAppliedKeyword(keyword.trim());
  }

  const totalPages = Math.max(1, Math.ceil((data.totalItems || 0) / pageSize));

  return (
    <div className="space-y-5">
      {/* Header */}
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div className="flex items-center gap-3">
          <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-emerald-50 text-emerald-700 ring-1 ring-emerald-200/70">
            <Package className="h-5 w-5" />
          </div>
          <div>
            <h1 className="text-xl font-bold tracking-tight text-slate-900">Danh sách hàng hóa</h1>
            <p className="text-xs text-slate-500">
              Quản lý mã SKU, đơn vị quy đổi, mã vạch và bảng giá bán lẻ
            </p>
          </div>
        </div>
        {isManager && (
          <Link
            to="/products/new"
            className="inline-flex items-center gap-1.5 rounded-xl bg-emerald-600 px-4 py-2.5 text-sm font-semibold text-white shadow-sm transition hover:bg-emerald-700"
          >
            <Plus className="h-4 w-4" />
            Thêm sản phẩm
          </Link>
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
        {isManager && (
          <label className="flex cursor-pointer items-center gap-2 rounded-xl border border-slate-200 bg-slate-50/70 px-3.5 py-2 text-sm text-slate-700 transition hover:bg-slate-100">
            <input
              type="checkbox"
              checked={includeInactive}
              onChange={(e) => {
                setIncludeInactive(e.target.checked);
                setPage(0);
              }}
              className="h-4 w-4 rounded border-slate-300 text-emerald-600 focus:ring-emerald-500"
            />
            Hiện sản phẩm ngừng bán
          </label>
        )}
        <button
          type="submit"
          className="inline-flex items-center gap-1.5 rounded-xl bg-slate-900 px-4 py-2 text-sm font-semibold text-white transition hover:bg-slate-800"
        >
          <Search className="h-4 w-4" />
          Tìm kiếm
        </button>
      </form>

      <ErrorBanner error={error} />

      {loading ? (
        <LoadingState />
      ) : data.items.length === 0 ? (
        <EmptyState />
      ) : (
        <div className="overflow-hidden rounded-2xl border border-slate-200/80 bg-white shadow-card">
          <div className="overflow-x-auto">
            <table className="min-w-full divide-y divide-slate-100 text-sm">
              <thead className="bg-slate-50/80 text-left text-[11px] font-semibold uppercase tracking-wider text-slate-500">
                <tr>
                  <th className="px-4 py-3.5">SKU</th>
                  <th className="px-4 py-3.5">Tên hàng hóa</th>
                  <th className="px-4 py-3.5">ĐVT cơ sở</th>
                  <th className="px-4 py-3.5">Đơn vị bán &amp; giá</th>
                  <th className="px-4 py-3.5">Trạng thái</th>
                  {isManager && <th className="px-4 py-3.5 text-right">Thao tác</th>}
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {data.items.map((item) => (
                  <tr
                    key={item.productId}
                    className={`transition-colors ${
                      !item.isActive ? 'bg-slate-50/70 text-slate-400' : 'hover:bg-slate-50/60'
                    }`}
                  >
                    <td className="px-4 py-3.5">
                      <span className="inline-flex rounded-md bg-slate-100 px-2 py-0.5 font-mono text-xs font-semibold text-slate-700">
                        {item.sku}
                      </span>
                    </td>
                    <td className="px-4 py-3.5 font-semibold text-slate-900">{item.name}</td>
                    <td className="px-4 py-3.5 text-slate-600">{item.baseUnit}</td>
                    <td className="px-4 py-3.5">
                      <div className="flex flex-col gap-1.5">
                        {(item.units || []).map((u) => (
                          <div
                            key={u.unitId}
                            className="inline-flex flex-wrap items-center gap-1.5 text-xs"
                          >
                            <span className="rounded-md bg-slate-100 px-2 py-0.5 font-semibold text-slate-700">
                              {u.unitName}
                            </span>
                            <span className="text-slate-400">(×{u.conversionFactor})</span>
                            <span className="font-mono text-slate-500">{u.barcode}</span>
                            <span className="font-bold tabular-nums text-emerald-700">
                              {formatVnd(u.salePrice)}
                            </span>
                            {!u.isActive && (
                              <span className="rounded bg-rose-50 px-1.5 py-0.5 text-[10px] font-semibold text-rose-600">
                                ngừng
                              </span>
                            )}
                          </div>
                        ))}
                      </div>
                    </td>
                    <td className="px-4 py-3.5">
                      <span
                        className={`inline-flex items-center gap-1.5 rounded-full px-2.5 py-0.5 text-xs font-semibold ${
                          item.isActive
                            ? 'bg-emerald-50 text-emerald-700 ring-1 ring-inset ring-emerald-200'
                            : 'bg-slate-100 text-slate-600 ring-1 ring-inset ring-slate-200'
                        }`}
                      >
                        <span
                          className={`h-1.5 w-1.5 rounded-full ${
                            item.isActive ? 'bg-emerald-500' : 'bg-slate-400'
                          }`}
                        />
                        {item.isActive ? 'Đang bán' : 'Ngừng bán'}
                      </span>
                    </td>
                    {isManager && (
                      <td className="px-4 py-3.5 text-right">
                        <Link
                          to={`/products/${item.productId}/edit`}
                          className="inline-flex items-center gap-1.5 rounded-lg border border-slate-200 bg-white px-3 py-1.5 text-xs font-semibold text-slate-700 transition hover:border-emerald-300 hover:bg-emerald-50 hover:text-emerald-700"
                        >
                          <Pencil className="h-3.5 w-3.5" />
                          Sửa
                        </Link>
                      </td>
                    )}
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {!loading && data.totalItems > 0 && (
        <div className="flex flex-wrap items-center justify-between gap-3 rounded-2xl border border-slate-200/80 bg-white px-4 py-3 text-sm text-slate-600 shadow-card">
          <span className="tabular-nums">
            Tổng <strong className="text-slate-900">{data.totalItems}</strong> sản phẩm · Trang{' '}
            <strong className="text-slate-900">{page + 1}</strong>/{totalPages}
          </span>
          <div className="flex gap-2">
            <button
              type="button"
              disabled={page <= 0}
              onClick={() => setPage((p) => p - 1)}
              className="inline-flex items-center gap-1 rounded-xl border border-slate-200 bg-white px-3 py-1.5 text-xs font-semibold text-slate-700 transition hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-40"
            >
              <ChevronLeft className="h-3.5 w-3.5" />
              Trước
            </button>
            <button
              type="button"
              disabled={page + 1 >= totalPages}
              onClick={() => setPage((p) => p + 1)}
              className="inline-flex items-center gap-1 rounded-xl border border-slate-200 bg-white px-3 py-1.5 text-xs font-semibold text-slate-700 transition hover:bg-slate-50 disabled:cursor-not-allowed disabled:opacity-40"
            >
              Sau
              <ChevronRight className="h-3.5 w-3.5" />
            </button>
          </div>
        </div>
      )}
    </div>
  );
}
