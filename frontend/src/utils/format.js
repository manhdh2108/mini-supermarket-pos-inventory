// Định dạng tiền VND dạng "46.500 đ" (Mục 9.1)
export function formatVnd(amount) {
  if (amount === null || amount === undefined || Number.isNaN(Number(amount))) {
    return '0 đ';
  }
  const rounded = Math.round(Number(amount));
  return `${rounded.toLocaleString('vi-VN')} đ`;
}

// Hiển thị ngày dd/MM/yyyy từ chuỗi yyyy-MM-dd hoặc ISO timestamp
export function formatDateVi(isoDate) {
  if (!isoDate) return '—';
  const datePart = String(isoDate).slice(0, 10);
  const parts = datePart.split('-');
  if (parts.length !== 3) return isoDate;
  return `${parts[2]}/${parts[1]}/${parts[0]}`;
}

// Hiển thị ngày giờ dd/MM/yyyy HH:mm từ ISO timestamp
export function formatDateTimeVi(isoDateTime) {
  if (!isoDateTime) return '—';
  const dateStr = formatDateVi(isoDateTime);
  const timeMatch = String(isoDateTime).match(/T(\d{2}:\d{2})/);
  return timeMatch ? `${dateStr} ${timeMatch[1]}` : dateStr;
}

// Định dạng đối tượng Date thành yyyy-MM-dd để gửi lên API
export function toApiDate(date) {
  const d = date instanceof Date ? date : new Date(date);
  const y = d.getFullYear();
  const m = String(d.getMonth() + 1).padStart(2, '0');
  const day = String(d.getDate()).padStart(2, '0');
  return `${y}-${m}-${day}`;
}

// Trả về ngày 1 của tháng hiện tại và ngày hôm nay (mặc định cho màn báo cáo)
export function getCurrentMonthRange() {
  const today = new Date();
  const firstDay = new Date(today.getFullYear(), today.getMonth(), 1);
  return { from: toApiDate(firstDay), to: toApiDate(today) };
}
