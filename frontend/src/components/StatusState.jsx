import { AlertCircle, Inbox, Loader2 } from 'lucide-react';

// Thành phần hiển thị 3 trạng thái chuẩn (đang tải, rỗng, lỗi) cho mọi màn hình (Mục 9.1)
export function LoadingState({ message = 'Đang tải dữ liệu...' }) {
  return (
    <div className="flex flex-col items-center justify-center gap-3 rounded-2xl border border-slate-200/80 bg-white px-6 py-12 text-center shadow-card">
      <div className="flex h-10 w-10 items-center justify-center rounded-full bg-emerald-50 text-emerald-600">
        <Loader2 className="h-5 w-5 animate-spin" />
      </div>
      <p className="text-sm font-medium text-slate-600">{message}</p>
    </div>
  );
}

export function EmptyState({ message = 'Không có dữ liệu' }) {
  return (
    <div className="flex flex-col items-center justify-center gap-2.5 rounded-2xl border border-dashed border-slate-300 bg-white px-6 py-12 text-center">
      <div className="flex h-11 w-11 items-center justify-center rounded-xl bg-slate-100 text-slate-400">
        <Inbox className="h-5 w-5" />
      </div>
      <p className="text-sm font-medium text-slate-600">{message}</p>
    </div>
  );
}

export function ErrorBanner({ error }) {
  if (!error) return null;
  const message = typeof error === 'string' ? error : error.message || 'Đã xảy ra lỗi';
  const details = typeof error === 'object' && Array.isArray(error.details) ? error.details : [];

  return (
    <div
      role="alert"
      className="flex items-start gap-3 rounded-xl border border-rose-200 bg-rose-50/90 p-4 text-sm text-rose-800"
    >
      <AlertCircle className="mt-0.5 h-5 w-5 shrink-0 text-rose-600" />
      <div className="min-w-0 flex-1">
        <p className="font-semibold text-rose-900">{message}</p>
        {details.length > 0 && (
          <ul className="mt-2 list-disc space-y-1 pl-4 text-xs text-rose-700">
            {details.map((d, idx) => (
              <li key={idx}>
                {d.field ? <span className="font-semibold">{d.field}: </span> : ''}
                {d.reason || JSON.stringify(d)}
              </li>
            ))}
          </ul>
        )}
      </div>
    </div>
  );
}
