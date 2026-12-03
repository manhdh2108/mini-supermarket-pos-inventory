import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import { ArrowLeft, Loader2, Lock, Package, Plus, Save, Trash2 } from 'lucide-react';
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

  const inputClass =
    'mt-1.5 w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2 text-sm text-slate-900 transition focus:border-emerald-500 focus:outline-none focus:ring-2 focus:ring-emerald-500/20 disabled:cursor-not-allowed disabled:bg-slate-100 disabled:text-slate-500';

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div className="flex items-center gap-3">
          <div className="flex h-10 w-10 items-center justify-center rounded-xl bg-emerald-50 text-emerald-700 ring-1 ring-emerald-200/70">
            <Package className="h-5 w-5" />
          </div>
          <div>
            <h1 className="text-xl font-bold tracking-tight text-slate-900">
              {isEdit ? 'Cập nhật sản phẩm' : 'Thêm sản phẩm mới'}
            </h1>
            <p className="text-xs text-slate-500">
              Thiết lập thông tin cơ bản, cấu hình thuế, cảnh báo kho và các đơn vị bán
            </p>
          </div>
        </div>
        <Link
          to="/products"
          className="inline-flex items-center gap-1.5 rounded-xl border border-slate-200 bg-white px-3.5 py-2 text-sm font-medium text-slate-700 shadow-sm transition hover:bg-slate-50"
        >
          <ArrowLeft className="h-4 w-4" />
          Quay lại danh sách
        </Link>
      </div>

      {isEdit && hasLayers && (
        <div className="flex items-start gap-2.5 rounded-xl border border-amber-200 bg-amber-50 p-3.5 text-xs text-amber-900">
          <Lock className="mt-0.5 h-4 w-4 shrink-0 text-amber-600" />
          <div>
            Sản phẩm đã có lớp nhập kho: các trường <strong>SKU</strong>, <strong>Đơn vị cơ sở</strong>,{' '}
            <strong>Quản lý HSD</strong> và <strong>Hàng đếm rời</strong> được khóa (FIELD_LOCKED).
          </div>
        </div>
      )}

      <ErrorBanner error={error} />

      <form onSubmit={handleSubmit} className="space-y-6">
        {/* Thông tin chung & Kiểm soát kho */}
        <div className="rounded-2xl border border-slate-200/80 bg-white p-6 shadow-card">
          <h2 className="text-base font-bold text-slate-900">Thông tin sản phẩm</h2>
          <p className="mt-0.5 text-xs text-slate-500">Thông số định danh, thuế VAT và ngưỡng cảnh báo tồn</p>

          <div className="mt-5 grid grid-cols-1 gap-4 md:grid-cols-2">
            <div>
              <label className="block text-sm font-medium text-slate-700">Mã SKU *</label>
              <input
                type="text"
                value={form.sku}
                onChange={(e) => updateField('sku', e.target.value)}
                disabled={isEdit && hasLayers}
                required
                className={`${inputClass} font-mono`}
              />
            </div>
            <div>
              <label className="block text-sm font-medium text-slate-700">Tên sản phẩm *</label>
              <input
                type="text"
                value={form.name}
                onChange={(e) => updateField('name', e.target.value)}
                required
                className={inputClass}
              />
            </div>
            <div>
              <label className="block text-sm font-medium text-slate-700">Nhóm hàng</label>
              <input
                type="text"
                value={form.category}
                onChange={(e) => updateField('category', e.target.value)}
                placeholder="Ví dụ: Đồ uống, Sữa, Thực phẩm khô..."
                className={inputClass}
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
                placeholder="Ví dụ: Chai, Hộp, Gói, Kg"
                className={inputClass}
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
                className={`${inputClass} tabular-nums`}
              />
            </div>
            <div>
              <label className="block text-sm font-medium text-slate-700">
                Ngưỡng tồn tối thiểu <span className="font-normal text-slate-400">(trống = chưa đặt)</span>
              </label>
              <input
                type="number"
                step="0.001"
                min="0"
                value={form.minStockThreshold}
                onChange={(e) => updateField('minStockThreshold', e.target.value)}
                className={`${inputClass} tabular-nums`}
              />
            </div>
            <div>
              <label className="block text-sm font-medium text-slate-700">
                Số ngày cảnh báo cận hạn <span className="font-normal text-slate-400">(trống = mặc định)</span>
              </label>
              <input
                type="number"
                min="0"
                value={form.expiryWarnDays}
                onChange={(e) => updateField('expiryWarnDays', e.target.value)}
                className={`${inputClass} tabular-nums`}
              />
            </div>

            <div className="flex flex-wrap items-center gap-3 pt-2 md:pt-7">
              <label className="flex cursor-pointer items-center gap-2 rounded-xl border border-slate-200 bg-slate-50/70 px-3 py-2 text-xs font-medium text-slate-700">
                <input
                  type="checkbox"
                  checked={form.isTaxInclusive}
                  onChange={(e) => updateField('isTaxInclusive', e.target.checked)}
                  className="h-4 w-4 rounded border-slate-300 text-emerald-600 focus:ring-emerald-500"
                />
                Giá đã gồm VAT
              </label>
              <label className="flex cursor-pointer items-center gap-2 rounded-xl border border-slate-200 bg-slate-50/70 px-3 py-2 text-xs font-medium text-slate-700">
                <input
                  type="checkbox"
                  checked={form.hasExpiry}
                  disabled={isEdit && hasLayers}
                  onChange={(e) => updateField('hasExpiry', e.target.checked)}
                  className="h-4 w-4 rounded border-slate-300 text-emerald-600 focus:ring-emerald-500"
                />
                Có hạn sử dụng
              </label>
              <label className="flex cursor-pointer items-center gap-2 rounded-xl border border-slate-200 bg-slate-50/70 px-3 py-2 text-xs font-medium text-slate-700">
                <input
                  type="checkbox"
                  checked={form.isDiscrete}
                  disabled={isEdit && hasLayers}
                  onChange={(e) => updateField('isDiscrete', e.target.checked)}
                  className="h-4 w-4 rounded border-slate-300 text-emerald-600 focus:ring-emerald-500"
                />
                Hàng đếm rời
              </label>
              {isEdit && (
                <label className="flex cursor-pointer items-center gap-2 rounded-xl border border-emerald-200 bg-emerald-50/70 px-3 py-2 text-xs font-semibold text-emerald-800">
                  <input
                    type="checkbox"
                    checked={form.isActive}
                    onChange={(e) => updateField('isActive', e.target.checked)}
                    className="h-4 w-4 rounded border-emerald-300 text-emerald-600 focus:ring-emerald-500"
                  />
                  Đang bán
                </label>
              )}
            </div>
          </div>
        </div>

        {/* Đơn vị bán */}
        <div className="overflow-hidden rounded-2xl border border-slate-200/80 bg-white shadow-card">
          <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-100 px-6 py-4">
            <div>
              <h2 className="text-base font-bold text-slate-900">Đơn vị bán &amp; Bảng giá</h2>
              <p className="text-xs text-slate-500">
                Mỗi đơn vị bán có mã vạch, hệ số quy đổi về ĐVT cơ sở và giá bán riêng
              </p>
            </div>
            <button
              type="button"
              onClick={addUnitRow}
              className="inline-flex items-center gap-1.5 rounded-xl border border-emerald-300 bg-emerald-50 px-3.5 py-2 text-xs font-semibold text-emerald-700 transition hover:bg-emerald-100"
            >
              <Plus className="h-3.5 w-3.5" />
              Thêm đơn vị
            </button>
          </div>

          <div className="overflow-x-auto">
            <table className="min-w-full divide-y divide-slate-100 text-sm">
              <thead className="bg-slate-50/80 text-left text-[11px] font-semibold uppercase tracking-wider text-slate-500">
                <tr>
                  <th className="px-4 py-3">Tên đơn vị *</th>
                  <th className="px-4 py-3">Mã vạch *</th>
                  <th className="px-4 py-3">Hệ số quy đổi *</th>
                  <th className="px-4 py-3">Giá bán (VND) *</th>
                  <th className="px-4 py-3 text-center">Cơ sở</th>
                  {isEdit && <th className="px-4 py-3 text-center">Đang dùng</th>}
                  <th className="px-3 py-3" />
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {form.units.map((u, idx) => (
                  <tr key={u.unitId ?? `new-${idx}`} className="hover:bg-slate-50/50">
                    <td className="px-3 py-2.5">
                      <input
                        type="text"
                        value={u.unitName}
                        onChange={(e) => updateUnit(idx, 'unitName', e.target.value)}
                        required
                        className="w-full rounded-lg border border-slate-300 px-2.5 py-1.5 text-sm focus:border-emerald-500 focus:outline-none focus:ring-2 focus:ring-emerald-500/20"
                      />
                    </td>
                    <td className="px-3 py-2.5">
                      <input
                        type="text"
                        value={u.barcode}
                        onChange={(e) => updateUnit(idx, 'barcode', e.target.value)}
                        required
                        className="w-full rounded-lg border border-slate-300 px-2.5 py-1.5 font-mono text-sm focus:border-emerald-500 focus:outline-none focus:ring-2 focus:ring-emerald-500/20"
                      />
                    </td>
                    <td className="px-3 py-2.5">
                      <input
                        type="number"
                        step="0.001"
                        min="0.001"
                        value={u.conversionFactor}
                        disabled={u.hasSales}
                        onChange={(e) => updateUnit(idx, 'conversionFactor', e.target.value)}
                        required
                        className="w-28 rounded-lg border border-slate-300 px-2.5 py-1.5 text-sm tabular-nums focus:border-emerald-500 focus:outline-none focus:ring-2 focus:ring-emerald-500/20 disabled:bg-slate-100"
                      />
                      {u.hasSales && (
                        <div className="mt-1 text-[11px] font-medium text-amber-700">Đã phát sinh bán</div>
                      )}
                    </td>
                    <td className="px-3 py-2.5">
                      <input
                        type="number"
                        step="1"
                        min="0"
                        value={u.salePrice}
                        onChange={(e) => updateUnit(idx, 'salePrice', e.target.value)}
                        required
                        className="w-32 rounded-lg border border-slate-300 px-2.5 py-1.5 text-sm tabular-nums focus:border-emerald-500 focus:outline-none focus:ring-2 focus:ring-emerald-500/20"
                      />
                    </td>
                    <td className="px-3 py-2.5 text-center">
                      <input
                        type="radio"
                        name="baseUnitRadio"
                        checked={u.isBase}
                        onChange={() => updateUnit(idx, 'isBase', true)}
                        className="h-4 w-4 text-emerald-600 focus:ring-emerald-500"
                      />
                    </td>
                    {isEdit && (
                      <td className="px-3 py-2.5 text-center">
                        <input
                          type="checkbox"
                          checked={u.isActive}
                          onChange={(e) => updateUnit(idx, 'isActive', e.target.checked)}
                          className="h-4 w-4 rounded border-slate-300 text-emerald-600 focus:ring-emerald-500"
                        />
                      </td>
                    )}
                    <td className="px-3 py-2.5 text-right">
                      {u.unitId == null && form.units.length > 1 && (
                        <button
                          type="button"
                          onClick={() => removeUnsavedUnit(idx)}
                          className="rounded-lg p-1.5 text-slate-400 transition hover:bg-rose-50 hover:text-rose-600"
                          aria-label="Xóa đơn vị"
                        >
                          <Trash2 className="h-4 w-4" />
                        </button>
                      )}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>

        {/* Footer actions */}
        <div className="flex justify-end gap-3">
          <Link
            to="/products"
            className="rounded-xl border border-slate-300 bg-white px-5 py-2.5 text-sm font-medium text-slate-700 transition hover:bg-slate-50"
          >
            Hủy
          </Link>
          <button
            type="submit"
            disabled={submitting}
            className="inline-flex items-center gap-2 rounded-xl bg-emerald-600 px-6 py-2.5 text-sm font-semibold text-white shadow-sm transition hover:bg-emerald-700 disabled:opacity-60"
          >
            {submitting ? <Loader2 className="h-4 w-4 animate-spin" /> : <Save className="h-4 w-4" />}
            {submitting ? 'Đang lưu...' : isEdit ? 'Lưu thay đổi' : 'Tạo sản phẩm'}
          </button>
        </div>
      </form>
    </div>
  );
}
