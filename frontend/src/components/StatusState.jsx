// Thành phần hiển thị 3 trạng thái chuẩn (đang tải, rỗng, lỗi) cho mọi màn hình (Mục 9.1)
export function LoadingState({ message = 'Đang tải dữ liệu...' }) {
  return (
    <div className="rounded-lg border border-slate-200 bg-white p-8 text-center text-slate-500">
      {message}
    </div>
  );
}

export function EmptyState({ message = 'Không có dữ liệu' }) {
  return (
    <div className="rounded-lg border border-dashed border-slate-300 bg-white p-8 text-center text-slate-500">
      {message}
    </div>
  );
}

export function ErrorBanner({ error }) {
  if (!error) return null;
  const message = typeof error === 'string' ? error : error.message || 'Đã xảy ra lỗi';
  const details = typeof error === 'object' && Array.isArray(error.details) ? error.details : [];

  return (
    <div className="rounded-lg border border-red-200 bg-red-50 p-4 text-sm text-red-700">
      <p className="font-medium">{message}</p>
      {details.length > 0 && (
        <ul className="mt-2 list-disc space-y-1 pl-5 text-xs">
          {details.map((d, idx) => (
            <li key={idx}>
              {d.field ? `${d.field}: ` : ''}
              {d.reason || JSON.stringify(d)}
            </li>
          ))}
        </ul>
      )}
    </div>
  );
}
