import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { createProductApi, getProductDetailApi, updateProductApi } from '../api/productApi';
import { ErrorBanner, LoadingState } from '../components/StatusState';

function createEmptyUnit(isBase = false) {
  return {
    unitId: null,
    unitName: '',
    barcode: '',
    conversionFactor: isBase ? '1' : '',
    salePrice: '',
    isBase,
    isActive: true,
    hasSales: false
  };
}

// Màn 9: Thêm / sửa sản phẩm (chỉ Quản lý; khóa trường theo hasLayers và hasSales)
export default function ProductFormPage() {
  const { id } = useParams();
  const isEdit = Boolean(id);
  const navigate = useNavigate();

  const [loading, setLoading] = useState(isEdit);
  const [submitting, setSubmitting] = useState(false);
  const [error, setError] = useState(null);

  const [hasLayers, setHasLayers] = useState(false);
  const [form, setForm] = useState({
    sku: '',
    name: '',
    category: '',
    baseUnit: '',
    taxRate: '8',
    isTaxInclusive: true,
    hasExpiry: true,
    isDiscrete: true,
    minStockThreshold: '',
    expiryWarnDays: '',
    isActive: true,
    units: [createEmptyUnit(true)]
  });

  useEffect(() => {
    if (!isEdit) return;
    let active = true;
    setLoading(true);
    getProductDetailApi(id)
      .then((detail) => {
        if (!active) return;
        setHasLayers(Boolean(detail.hasLayers));
        setForm({
          sku: detail.sku || '',
          name: detail.name || '',
          category: detail.category || '',
          baseUnit: detail.baseUnit || '',
          taxRate: detail.taxRate != null ? String(detail.taxRate) : '0',
          isTaxInclusive: Boolean(detail.isTaxInclusive),
          hasExpiry: Boolean(detail.hasExpiry),
          isDiscrete: Boolean(detail.isDiscrete),
          minStockThreshold: detail.minStockThreshold != null ? String(detail.minStockThreshold) : '',
          expiryWarnDays: detail.expiryWarnDays != null ? String(detail.expiryWarnDays) : '',
          isActive: Boolean(detail.isActive),
          units: (detail.units || []).map((u) => ({
            unitId: u.unitId,
            unitName: u.unitName || '',
            barcode: u.barcode || '',
            conversionFactor: String(u.conversionFactor ?? ''),
            salePrice: String(u.salePrice ?? ''),
            isBase: Boolean(u.isBase),
            isActive: Boolean(u.isActive),
            hasSales: Boolean(u.hasSales)
          }))
        });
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
  }, [id, isEdit]);

  function updateField(field, value) {
    setForm((prev) => ({ ...prev, [field]: value }));
  }

  function updateUnit(index, field, value) {
    setForm((prev) => {
      const nextUnits = prev.units.map((u, idx) => {
        if (field === 'isBase' && value === true) {
          return idx === index
            ? { ...u, isBase: true, conversionFactor: '1' }
            : { ...u, isBase: false };
        }
        return idx === index ? { ...u, [field]: value } : u;
      });
      return { ...prev, units: nextUnits };
    });
  }

  function addUnitRow() {
    setForm((prev) => ({ ...prev, units: [...prev.units, createEmptyUnit(false)] }));
  }

  function removeUnsavedUnit(index) {
    setForm((prev) => ({
      ...prev,
      units: prev.units.filter((u, idx) => idx !== index || u.unitId !== null)
    }));
  }

  async function handleSubmit(e) {
    e.preventDefault();
    setError(null);
    setSubmitting(true);

    const payload = {
      sku: form.sku.trim(),
      name: form.name.trim(),
      category: form.category.trim() || null,
      baseUnit: form.baseUnit.trim(),
      taxRate: Number(form.taxRate),
      isTaxInclusive: form.isTaxInclusive,
      hasExpiry: form.hasExpiry,
      isDiscrete: form.isDiscrete,
      minStockThreshold: form.minStockThreshold === '' ? null : Number(form.minStockThreshold),
      expiryWarnDays: form.expiryWarnDays === '' ? null : Number(form.expiryWarnDays),
      ...(isEdit ? { isActive: form.isActive } : {}),
      units: form.units.map((u) => ({
        ...(isEdit && u.unitId != null ? { unitId: u.unitId } : {}),
        unitName: u.unitName.trim(),
        barcode: u.barcode.trim(),
        conversionFactor: Number(u.conversionFactor),
        salePrice: Number(u.salePrice),
        isBase: u.isBase,
        ...(isEdit ? { isActive: u.isActive } : {})
      }))
    };

    try {
      if (isEdit) {
        await updateProductApi(id, payload);
      } else {
        await createProductApi(payload);
      }
      navigate('/products');
    } catch (err) {
      setError(err);
    } finally {
      setSubmitting(false);
    }
  }

  if (loading) return <LoadingState />;

  return (
    <div className="space-y-4">
      <div className="flex items-center justify-between">
        <h1 className="text-xl font-bold text-slate-800">
          {isEdit ? 'Cập nhật sản phẩm' : 'Thêm sản phẩm mới'}
        </h1>
        <Link to="/products" className="text-sm text-slate-600 hover:underline">
          ← Quay lại danh sách
        </Link>
      </div>

      {isEdit && hasLayers && (
        <div className="rounded-lg border border-amber-200 bg-amber-50 p-3 text-xs text-amber-800">
          Sản phẩm đã có lớp nhập kho: các trường <strong>SKU</strong>, <strong>Đơn vị cơ sở</strong>,{' '}
          <strong>Quản lý HSD</strong> và <strong>Hàng đếm rời</strong> được khóa (FIELD_LOCKED).
        </div>
      )}

      <ErrorBanner error={error} />

      <form onSubmit={handleSubmit} className="space-y-6 rounded-lg border border-slate-200 bg-white p-6">
        <div className="grid grid-cols-1 gap-4 md:grid-cols-2">
          <div>
            <label className="block text-sm font-medium text-slate-700">Mã SKU *</label>
            <input
              type="text"
              value={form.sku}
              onChange={(e) => updateField('sku', e.target.value)}
              disabled={isEdit && hasLayers}
              required
              className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm disabled:bg-slate-100"
            />
          </div>
          <div>
            <label className="block text-sm font-medium text-slate-700">Tên sản phẩm *</label>
            <input
              type="text"
              value={form.name}
              onChange={(e) => updateField('name', e.target.value)}
              required
              className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm"
            />
          </div>
          <div>
            <label className="block text-sm font-medium text-slate-700">Nhóm hàng</label>
            <input
              type="text"
              value={form.category}
              onChange={(e) => updateField('category', e.target.value)}
              className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm"
            />
          </div>
          <div>
            <label className="block text-sm font-medium text-slate-700">Đơn vị cơ sở *</label>
            <input
              type="text"
              value={form.baseUnit}
              onChange={(e) => updateField('baseUnit', e.target.value)}
              disabled={isEdit && hasLayers}
              required
              className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm disabled:bg-slate-100"
            />
          </div>
          <div>
            <label className="block text-sm font-medium text-slate-700">Thuế VAT (%) *</label>
            <input
              type="number"
              step="0.01"
              min="0"
              max="100"
              value={form.taxRate}
              onChange={(e) => updateField('taxRate', e.target.value)}
              required
              className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm"
            />
          </div>
          <div>
            <label className="block text-sm font-medium text-slate-700">
              Ngưỡng tồn tối thiểu (để trống = chưa thiết lập)
            </label>
            <input
              type="number"
              step="0.001"
              min="0"
              value={form.minStockThreshold}
              onChange={(e) => updateField('minStockThreshold', e.target.value)}
              className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm"
            />
          </div>
          <div>
            <label className="block text-sm font-medium text-slate-700">
              Số ngày cảnh báo cận hạn (để trống = dùng mặc định)
            </label>
            <input
              type="number"
              min="0"
              value={form.expiryWarnDays}
              onChange={(e) => updateField('expiryWarnDays', e.target.value)}
              className="mt-1 w-full rounded-md border border-slate-300 px-3 py-2 text-sm"
            />
          </div>
          <div className="flex flex-wrap items-center gap-5 pt-6 text-sm">
            <label className="flex items-center gap-2">
              <input
                type="checkbox"
                checked={form.isTaxInclusive}
                onChange={(e) => updateField('isTaxInclusive', e.target.checked)}
              />
              Giá đã gồm VAT
            </label>
            <label className="flex items-center gap-2">
              <input
                type="checkbox"
                checked={form.hasExpiry}
                disabled={isEdit && hasLayers}
                onChange={(e) => updateField('hasExpiry', e.target.checked)}
              />
              Có hạn sử dụng
            </label>
            <label className="flex items-center gap-2">
              <input
                type="checkbox"
                checked={form.isDiscrete}
                disabled={isEdit && hasLayers}
                onChange={(e) => updateField('isDiscrete', e.target.checked)}
              />
              Hàng đếm rời
            </label>
            {isEdit && (
              <label className="flex items-center gap-2">
                <input
                  type="checkbox"
                  checked={form.isActive}
                  onChange={(e) => updateField('isActive', e.target.checked)}
                />
                Đang bán
              </label>
            )}
          </div>
        </div>

        <div className="space-y-3">
          <div className="flex items-center justify-between">
            <h2 className="text-base font-semibold text-slate-800">Đơn vị bán</h2>
            <button
              type="button"
              onClick={addUnitRow}
              className="rounded border border-emerald-600 px-3 py-1 text-xs font-medium text-emerald-700 hover:bg-emerald-50"
            >
              + Thêm đơn vị
            </button>
          </div>

          <div className="overflow-x-auto">
            <table className="min-w-full divide-y divide-slate-200 text-sm">
              <thead className="bg-slate-50 text-left text-xs uppercase text-slate-600">
                <tr>
                  <th className="px-3 py-2">Tên đơn vị *</th>
                  <th className="px-3 py-2">Mã vạch *</th>
                  <th className="px-3 py-2">Hệ số quy đổi *</th>
                  <th className="px-3 py-2">Giá bán (VND) *</th>
                  <th className="px-3 py-2 text-center">Cơ sở</th>
                  {isEdit && <th className="px-3 py-2 text-center">Đang dùng</th>}
                  <th className="px-3 py-2" />
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {form.units.map((u, idx) => (
                  <tr key={u.unitId ?? `new-${idx}`}>
                    <td className="px-2 py-2">
                      <input
                        type="text"
                        value={u.unitName}
                        onChange={(e) => updateUnit(idx, 'unitName', e.target.value)}
                        required
                        className="w-full rounded border border-slate-300 px-2 py-1 text-sm"
                      />
                    </td>
                    <td className="px-2 py-2">
                      <input
                        type="text"
                        value={u.barcode}
                        onChange={(e) => updateUnit(idx, 'barcode', e.target.value)}
                        required
                        className="w-full rounded border border-slate-300 px-2 py-1 font-mono text-sm"
                      />
                    </td>
                    <td className="px-2 py-2">
                      <input
                        type="number"
                        step="0.001"
                        min="0.001"
                        value={u.conversionFactor}
                        disabled={u.hasSales}
                        onChange={(e) => updateUnit(idx, 'conversionFactor', e.target.value)}
                        required
                        className="w-28 rounded border border-slate-300 px-2 py-1 text-sm disabled:bg-slate-100"
                      />
                      {u.hasSales && <div className="text-[11px] text-amber-700">Đã phát sinh bán</div>}
                    </td>
                    <td className="px-2 py-2">
                      <input
                        type="number"
                        step="1"
                        min="0"
                        value={u.salePrice}
                        onChange={(e) => updateUnit(idx, 'salePrice', e.target.value)}
                        required
                        className="w-32 rounded border border-slate-300 px-2 py-1 text-sm"
                      />
                    </td>
                    <td className="px-2 py-2 text-center">
                      <input
                        type="radio"
                        name="baseUnitRadio"
                        checked={u.isBase}
                        onChange={() => updateUnit(idx, 'isBase', true)}
                      />
                    </td>
                    {isEdit && (
                      <td className="px-2 py-2 text-center">
                        <input
                          type="checkbox"
                          checked={u.isActive}
                          onChange={(e) => updateUnit(idx, 'isActive', e.target.checked)}
                        />
                      </td>
                    )}
                    <td className="px-2 py-2 text-right">
                      {u.unitId == null && form.units.length > 1 && (
                        <button
                          type="button"
                          onClick={() => removeUnsavedUnit(idx)}
                          className="text-xs text-red-600 hover:underline"
                        >
                          Xóa
                        </button>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>

        <div className="flex justify-end gap-3">
          <Link
            to="/products"
            className="rounded-md border border-slate-300 px-4 py-2 text-sm text-slate-700 hover:bg-slate-50"
          >
            Hủy
          </Link>
          <button
            type="submit"
            disabled={submitting}
            className="rounded-md bg-emerald-600 px-5 py-2 text-sm font-semibold text-white hover:bg-emerald-700 disabled:opacity-60"
          >
            {submitting ? 'Đang lưu...' : isEdit ? 'Lưu thay đổi' : 'Tạo sản phẩm'}
          </button>
        </div>
      </form>
    </div>
  );
}
