import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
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
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-xl font-bold text-slate-800">Danh sách hàng hóa</h1>
        {isManager && (
          <Link
            to="/products/new"
            className="rounded-md bg-emerald-600 px-4 py-2 text-sm font-medium text-white hover:bg-emerald-700"
          >
            + Thêm sản phẩm
          </Link>
        )}
      </div>

      <form onSubmit={handleSearch} className="flex flex-wrap items-center gap-3 rounded-lg border border-slate-200 bg-white p-4">
        <input
          type="text"
          value={keyword}
          onChange={(e) => setKeyword(e.target.value)}
          placeholder="Tìm theo tên hoặc mã SKU..."
          className="min-w-[260px] flex-1 rounded-md border border-slate-300 px-3 py-2 text-sm focus:border-emerald-500 focus:outline-none"
        />
        {isManager && (
          <label className="flex items-center gap-2 text-sm text-slate-700">
            <input
              type="checkbox"
              checked={includeInactive}
              onChange={(e) => {
                setIncludeInactive(e.target.checked);
                setPage(0);
              }}
              className="h-4 w-4 rounded border-slate-300 text-emerald-600"
            />
            Hiện sản phẩm ngừng bán
          </label>
        )}
        <button
          type="submit"
          className="rounded-md bg-slate-800 px-4 py-2 text-sm font-medium text-white hover:bg-slate-900"
        >
          Tìm kiếm
        </button>
      </form>

      <ErrorBanner error={error} />

      {loading ? (
        <LoadingState />
      ) : data.items.length === 0 ? (
        <EmptyState />
      ) : (
        <div className="overflow-x-auto rounded-lg border border-slate-200 bg-white">
          <table className="min-w-full divide-y divide-slate-200 text-sm">
            <thead className="bg-slate-50 text-left text-xs font-semibold uppercase text-slate-600">
              <tr>
                <th className="px-4 py-3">SKU</th>
                <th className="px-4 py-3">Tên hàng hóa</th>
                <th className="px-4 py-3">ĐVT cơ sở</th>
                <th className="px-4 py-3">Đơn vị bán &amp; giá</th>
                <th className="px-4 py-3">Trạng thái</th>
                {isManager && <th className="px-4 py-3 text-right">Thao tác</th>}
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100">
              {data.items.map((item) => (
                <tr key={item.productId} className={!item.isActive ? 'bg-slate-50 text-slate-400' : ''}>
                  <td className="px-4 py-3 font-mono font-medium">{item.sku}</td>
                  <td className="px-4 py-3 font-medium text-slate-800">{item.name}</td>
                  <td className="px-4 py-3">{item.baseUnit}</td>
                  <td className="px-4 py-3">
                    <div className="space-y-1">
                      {(item.units || []).map((u) => (
                        <div key={u.unitId} className="text-xs">
                          <span className="font-medium">{u.unitName}</span> (×{u.conversionFactor}) ·{' '}
                          <span className="font-mono text-slate-500">{u.barcode}</span> ·{' '}
                          <span className="font-semibold text-emerald-700">{formatVnd(u.salePrice)}</span>
                          {!u.isActive && <span className="ml-1 text-red-500">(ngừng)</span>}
                        </div>
                      ))}
                    </div>
                  </td>
                  <td className="px-4 py-3">
                    <span
                      className={`inline-flex rounded-full px-2 py-0.5 text-xs font-medium ${
                        item.isActive ? 'bg-emerald-100 text-emerald-700' : 'bg-slate-200 text-slate-600'
                      }`}
                    >
                      {item.isActive ? 'Đang bán' : 'Ngừng bán'}
                    </span>
                  </td>
                  {isManager && (
                    <td className="px-4 py-3 text-right">
                      <Link
                        to={`/products/${item.productId}/edit`}
                        className="rounded border border-slate-300 px-3 py-1 text-xs font-medium text-slate-700 hover:bg-slate-100"
                      >
                        Sửa
                      </Link>
                    </td>
                  )}
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      )}

      {!loading && data.totalItems > 0 && (
        <div className="flex items-center justify-between text-sm text-slate-600">
          <span>
            Tổng {data.totalItems} sản phẩm · Trang {page + 1}/{totalPages}
          </span>
          <div className="flex gap-2">
            <button
              type="button"
              disabled={page <= 0}
              onClick={() => setPage((p) => p - 1)}
              className="rounded border border-slate-300 bg-white px-3 py-1 disabled:opacity-50"
            >
              Trước
            </button>
            <button
              type="button"
              disabled={page + 1 >= totalPages}
              onClick={() => setPage((p) => p + 1)}
              className="rounded border border-slate-300 bg-white px-3 py-1 disabled:opacity-50"
            >
              Sau
            </button>
          </div>
        </div>
      )}
    </div>
  );
}
