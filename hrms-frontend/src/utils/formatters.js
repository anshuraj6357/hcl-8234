export function formatCurrency(value) {
  if (value === null || value === undefined || value === '') return '₹0.00';
  const num = Number(value);
  if (Number.isNaN(num)) return String(value);
  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  }).format(num);
}

export function formatDateTime(dt) {
  if (!dt) return '-';
  return String(dt).replace('T', ' ').slice(0, 16);
}

export function todayIsoDate() {
  const now = new Date();
  const offsetMs = now.getTimezoneOffset() * 60000;
  return new Date(now.getTime() - offsetMs).toISOString().slice(0, 10);
}

export function nowIsoLocalDateTime() {
  const now = new Date();
  const offsetMs = now.getTimezoneOffset() * 60000;
  return new Date(now.getTime() - offsetMs).toISOString().slice(0, 19);
}

export function fullName(emp) {
  if (!emp) return '-';
  return `${emp.firstName || ''} ${emp.lastName || ''}`.trim() || emp.employeeCode || '-';
}
