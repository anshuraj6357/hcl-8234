const TONE_MAP = {
  ACTIVE: 'badge-success',
  PRESENT: 'badge-success',
  PAID: 'badge-success',
  EARNING: 'badge-success',
  PROCESSED: 'badge-info',
  PROCESSING: 'badge-info',
  PROBATION: 'badge-info',
  HALF_DAY: 'badge-warning',
  ON_LEAVE: 'badge-warning',
  LEAVE: 'badge-warning',
  PENDING: 'badge-warning',
  RECALCULATED: 'badge-primary',
  WEEK_OFF: 'badge-neutral',
  HOLIDAY: 'badge-primary',
  INACTIVE: 'badge-neutral',
  RESIGNED: 'badge-neutral',
  TERMINATED: 'badge-danger',
  ABSENT: 'badge-danger',
  FAILED: 'badge-danger',
  CANCELLED: 'badge-danger',
  DEDUCTION: 'badge-danger',
  UNPAID_LEAVE: 'badge-danger',
  PAID_LEAVE: 'badge-info',
};

export default function StatusBadge({ value }) {
  if (!value && value !== false) return <span className="badge badge-neutral">-</span>;
  const label = typeof value === 'boolean' ? (value ? 'ACTIVE' : 'INACTIVE') : String(value);
  const cls = TONE_MAP[label.toUpperCase()] || 'badge-neutral';
  return <span className={`badge ${cls}`}>{label.replace(/_/g, ' ')}</span>;
}
