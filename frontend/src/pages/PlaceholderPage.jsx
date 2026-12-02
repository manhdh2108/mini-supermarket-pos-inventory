// Trang tạm giữ chỗ cho các màn hình POS, Kho, Báo cáo sẽ triển khai ở T-17, T-18, T-20
export default function PlaceholderPage({ title }) {
  return (
    <div className="rounded-lg border border-slate-200 bg-white p-8">
      <h1 className="text-xl font-semibold text-slate-800">{title}</h1>
      <p className="mt-2 text-sm text-slate-500">Màn hình này sẽ được hoàn thiện ở task tương ứng.</p>
    </div>
  );
}
