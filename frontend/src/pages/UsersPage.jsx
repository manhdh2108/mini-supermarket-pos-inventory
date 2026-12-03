import { useEffect, useState } from 'react';
import { Lock, Unlock, UserPlus, Users, X } from 'lucide-react';
import { createUserApi, listUsersApi, updateUserStatusApi } from '../api/userApi';
import { useAuth } from '../auth/AuthContext';
import { ErrorBanner, LoadingState } from '../components/StatusState';
import { formatDateTimeVi } from '../utils/format';

const ROLE_LABELS = {
  CASHIER: 'Thu ngân',
  WAREHOUSE: 'Nhân viên kho',
  MANAGER: 'Quản lý'
};

const ROLE_BADGE_CLASSES = {
  CASHIER: 'bg-sky-50 text-sky-700 ring-sky-200',
  WAREHOUSE: 'bg-amber-50 text-amber-700 ring-amber-200',
  MANAGER: 'bg-emerald-50 text-emerald-700 ring-emerald-200'
};

const INITIAL_FORM = {
  username: '',
  fullName: '',
  password: '',
  role: 'CASHIER'
};

// Màn hình quản lý tài khoản nhân viên (chỉ dành cho Quản lý)
export default function UsersPage() {
  const { user: currentUser } = useAuth();
  const [users, setUsers] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [successMsg, setSuccessMsg] = useState('');

  const [showForm, setShowForm] = useState(false);
  const [form, setForm] = useState(INITIAL_FORM);
  const [submitting, setSubmitting] = useState(false);
  const [formError, setFormError] = useState('');
  const [togglingId, setTogglingId] = useState(null);

  async function loadUsers() {
    setLoading(true);
    setError('');
    try {
      const data = await listUsersApi();
      setUsers(Array.isArray(data) ? data : []);
    } catch (err) {
      setError(err?.response?.data?.message || 'Không tải được danh sách nhân viên');
    } finally {
      setLoading(false);
    }
  }

  useEffect(() => {
    loadUsers();
  }, []);

  async function handleCreateSubmit(e) {
    e.preventDefault();
    setFormError('');
    setSuccessMsg('');
    setSubmitting(true);
    try {
      const created = await createUserApi({
        username: form.username.trim(),
        fullName: form.fullName.trim(),
        password: form.password,
        role: form.role
      });
      setUsers((prev) => [...prev, created]);
      setForm(INITIAL_FORM);
      setShowForm(false);
      setSuccessMsg(`Đã tạo tài khoản "${created.username}" (${ROLE_LABELS[created.role] || created.role}).`);
    } catch (err) {
      const data = err?.response?.data;
      if (data?.details?.length) {
        setFormError(data.details.map((d) => d.reason || d.message).join(' • '));
      } else {
        setFormError(data?.message || 'Không thể tạo tài khoản');
      }
    } finally {
      setSubmitting(false);
    }
  }

  async function handleToggleStatus(target) {
    setError('');
    setSuccessMsg('');
    setTogglingId(target.id);
    try {
      const updated = await updateUserStatusApi(target.id, !target.isActive);
      setUsers((prev) => prev.map((u) => (u.id === updated.id ? updated : u)));
      setSuccessMsg(
        updated.isActive
          ? `Đã mở khóa tài khoản "${updated.username}".`
          : `Đã khóa tài khoản "${updated.username}".`
      );
    } catch (err) {
      const data = err?.response?.data;
      setError(data?.details?.[0]?.reason || data?.message || 'Không cập nhật được trạng thái tài khoản');
    } finally {
      setTogglingId(null);
    }
  }

  return (
    <div className="space-y-6">
      {/* Header */}
      <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="flex items-center gap-2 text-xl font-bold text-slate-900">
            <Users className="h-5 w-5 text-emerald-600" />
            Quản lý tài khoản nhân viên
          </h1>
          <p className="mt-0.5 text-sm text-slate-500">
            Quản lý cấp tài khoản nội bộ theo vai trò (Thu ngân, Nhân viên kho, Quản lý) và khóa tài khoản khi cần.
          </p>
        </div>
        <button
          type="button"
          onClick={() => {
            setShowForm((prev) => !prev);
            setFormError('');
          }}
          className="inline-flex items-center justify-center gap-2 rounded-xl bg-emerald-600 px-4 py-2.5 text-sm font-semibold text-white shadow-sm transition hover:bg-emerald-700"
        >
          {showForm ? <X className="h-4 w-4" /> : <UserPlus className="h-4 w-4" />}
          {showForm ? 'Đóng biểu mẫu' : 'Tạo tài khoản nhân viên'}
        </button>
      </div>

      {error && <ErrorBanner message={error} />}
      {successMsg && (
        <div className="rounded-xl border border-emerald-200 bg-emerald-50 px-4 py-3 text-sm font-medium text-emerald-800">
          {successMsg}
        </div>
      )}

      {/* Biểu mẫu tạo tài khoản mới */}
      {showForm && (
        <form
          onSubmit={handleCreateSubmit}
          className="rounded-2xl border border-slate-200 bg-white p-5 shadow-sm"
        >
          <h2 className="text-base font-semibold text-slate-900">Thông tin tài khoản mới</h2>
          {formError && (
            <div className="mt-3 rounded-xl border border-rose-200 bg-rose-50 px-3.5 py-2.5 text-sm text-rose-700">
              {formError}
            </div>
          )}

          <div className="mt-4 grid gap-4 sm:grid-cols-2">
            <div>
              <label className="mb-1 block text-xs font-semibold text-slate-700">
                Tên đăng nhập <span className="text-rose-500">*</span>
              </label>
              <input
                type="text"
                required
                minLength={3}
                maxLength={50}
                value={form.username}
                onChange={(e) => setForm({ ...form, username: e.target.value })}
                placeholder="VD: thungan03"
                className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm focus:border-emerald-500 focus:outline-none focus:ring-2 focus:ring-emerald-500/20"
              />
            </div>

            <div>
              <label className="mb-1 block text-xs font-semibold text-slate-700">
                Họ và tên <span className="text-rose-500">*</span>
              </label>
              <input
                type="text"
                required
                maxLength={100}
                value={form.fullName}
                onChange={(e) => setForm({ ...form, fullName: e.target.value })}
                placeholder="VD: Nguyễn Văn A"
                className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm focus:border-emerald-500 focus:outline-none focus:ring-2 focus:ring-emerald-500/20"
              />
            </div>

            <div>
              <label className="mb-1 block text-xs font-semibold text-slate-700">
                Mật khẩu ban đầu <span className="text-rose-500">*</span>
              </label>
              <input
                type="password"
                required
                minLength={6}
                maxLength={100}
                value={form.password}
                onChange={(e) => setForm({ ...form, password: e.target.value })}
                placeholder="Tối thiểu 6 ký tự"
                className="w-full rounded-xl border border-slate-300 px-3.5 py-2 text-sm focus:border-emerald-500 focus:outline-none focus:ring-2 focus:ring-emerald-500/20"
              />
            </div>

            <div>
              <label className="mb-1 block text-xs font-semibold text-slate-700">
                Vai trò <span className="text-rose-500">*</span>
              </label>
              <select
                value={form.role}
                onChange={(e) => setForm({ ...form, role: e.target.value })}
                className="w-full rounded-xl border border-slate-300 bg-white px-3.5 py-2 text-sm focus:border-emerald-500 focus:outline-none focus:ring-2 focus:ring-emerald-500/20"
              >
                <option value="CASHIER">Thu ngân (CASHIER)</option>
                <option value="WAREHOUSE">Nhân viên kho (WAREHOUSE)</option>
                <option value="MANAGER">Quản lý (MANAGER)</option>
              </select>
            </div>
          </div>

          <div className="mt-5 flex justify-end gap-2">
            <button
              type="button"
              onClick={() => {
                setShowForm(false);
                setForm(INITIAL_FORM);
                setFormError('');
              }}
              className="rounded-xl border border-slate-300 bg-white px-4 py-2 text-sm font-medium text-slate-700 hover:bg-slate-50"
            >
              Hủy
            </button>
            <button
              type="submit"
              disabled={submitting}
              className="rounded-xl bg-emerald-600 px-4 py-2 text-sm font-semibold text-white hover:bg-emerald-700 disabled:opacity-60"
            >
              {submitting ? 'Đang tạo...' : 'Lưu tài khoản'}
            </button>
          </div>
        </form>
      )}

      {/* Bảng danh sách nhân viên */}
      {loading ? (
        <LoadingState label="Đang tải danh sách nhân viên..." />
      ) : (
        <div className="overflow-hidden rounded-2xl border border-slate-200 bg-white shadow-sm">
          <div className="overflow-x-auto">
            <table className="min-w-full divide-y divide-slate-200 text-sm">
              <thead className="bg-slate-50 text-left text-xs font-semibold uppercase tracking-wide text-slate-500">
                <tr>
                  <th className="px-4 py-3">ID</th>
                  <th className="px-4 py-3">Tên đăng nhập</th>
                  <th className="px-4 py-3">Họ và tên</th>
                  <th className="px-4 py-3">Vai trò</th>
                  <th className="px-4 py-3">Trạng thái</th>
                  <th className="px-4 py-3">Ngày tạo</th>
                  <th className="px-4 py-3 text-right">Thao tác</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {users.map((u) => {
                  const isSelf = currentUser && currentUser.id === u.id;
                  return (
                    <tr key={u.id} className="hover:bg-slate-50/70">
                      <td className="px-4 py-3 font-mono text-xs text-slate-500">#{u.id}</td>
                      <td className="px-4 py-3 font-semibold text-slate-900">{u.username}</td>
                      <td className="px-4 py-3 text-slate-700">{u.fullName}</td>
                      <td className="px-4 py-3">
                        <span
                          className={`inline-flex rounded-full px-2.5 py-0.5 text-xs font-semibold ring-1 ring-inset ${
                            ROLE_BADGE_CLASSES[u.role] || 'bg-slate-100 text-slate-700 ring-slate-200'
                          }`}
                        >
                          {ROLE_LABELS[u.role] || u.role}
                        </span>
                      </td>
                      <td className="px-4 py-3">
                        {u.isActive ? (
                          <span className="inline-flex items-center gap-1.5 rounded-full bg-emerald-50 px-2.5 py-0.5 text-xs font-semibold text-emerald-700">
                            <span className="h-1.5 w-1.5 rounded-full bg-emerald-500" />
                            Đang hoạt động
                          </span>
                        ) : (
                          <span className="inline-flex items-center gap-1.5 rounded-full bg-rose-50 px-2.5 py-0.5 text-xs font-semibold text-rose-700">
                            <span className="h-1.5 w-1.5 rounded-full bg-rose-500" />
                            Đã khóa
                          </span>
                        )}
                      </td>
                      <td className="px-4 py-3 text-xs text-slate-500">{formatDateTimeVi(u.createdAt)}</td>
                      <td className="px-4 py-3 text-right">
                        {isSelf ? (
                          <span className="text-xs italic text-slate-400">Đang đăng nhập</span>
                        ) : (
                          <button
                            type="button"
                            disabled={togglingId === u.id}
                            onClick={() => handleToggleStatus(u)}
                            className={`inline-flex items-center gap-1.5 rounded-lg border px-3 py-1.5 text-xs font-semibold transition disabled:opacity-50 ${
                              u.isActive
                                ? 'border-rose-200 bg-rose-50 text-rose-700 hover:bg-rose-100'
                                : 'border-emerald-200 bg-emerald-50 text-emerald-700 hover:bg-emerald-100'
                            }`}
                          >
                            {u.isActive ? <Lock className="h-3.5 w-3.5" /> : <Unlock className="h-3.5 w-3.5" />}
                            {u.isActive ? 'Khóa' : 'Mở khóa'}
                          </button>
                        )}
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        </div>
      )}
    </div>
  );
}
