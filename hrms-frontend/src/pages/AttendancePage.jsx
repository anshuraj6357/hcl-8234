import { useEffect, useState } from 'react';
import { CalendarPlus, Edit3, LogIn, LogOut, Trash2 } from 'lucide-react';
import { hrmsApi } from '../api/hrmsApi';
import { useApp } from '../context/RoleContext';
import Modal from '../components/Modal';
import StatusBadge from '../components/StatusBadge';
import { formatDateTime, fullName, nowIsoLocalDateTime, todayIsoDate } from '../utils/formatters';

const ATTENDANCE_STATUSES = ['PRESENT', 'ABSENT', 'HALF_DAY', 'LEAVE', 'WEEK_OFF', 'HOLIDAY'];
const LEAVE_TYPES = ['NONE', 'PAID_LEAVE', 'UNPAID_LEAVE'];

export default function AttendancePage() {
  const { role, notify } = useApp();
  const now = new Date();
  const [employees, setEmployees] = useState([]);
  const [tab, setTab] = useState('daily');

  // Quick Check-in/Check-out
  const [quickEmpId, setQuickEmpId] = useState('');
  const [quickDate, setQuickDate] = useState(todayIsoDate());
  const [quickTime, setQuickTime] = useState(nowIsoLocalDateTime().slice(11, 16));
  const [quickRemarks, setQuickRemarks] = useState('');

  // Daily
  const [dailyDate, setDailyDate] = useState(todayIsoDate());
  const [dailyRows, setDailyRows] = useState([]);

  // Monthly & Summary
  const [monthlyEmpId, setMonthlyEmpId] = useState('');
  const [year, setYear] = useState(now.getFullYear());
  const [month, setMonth] = useState(now.getMonth() + 1);
  const [monthlyRows, setMonthlyRows] = useState([]);
  const [summary, setSummary] = useState(null);

  // All paginated
  const [allPage, setAllPage] = useState({ content: [], number: 0, totalPages: 1 });

  // Manual / Edit Modal
  const [modal, setModal] = useState(null); // { mode: 'manual'|'edit', item }
  const [form, setForm] = useState({});

  const loadEmployees = async () => {
    try {
      const list = await hrmsApi.getAllEmployees();
      setEmployees(list || []);
      if (list && list.length > 0) {
        setQuickEmpId((prev) => prev || String(list[0].id));
        setMonthlyEmpId((prev) => prev || String(list[0].id));
      }
    } catch (err) {
      notify(err.message, 'error');
    }
  };

  const loadDaily = async (targetDate = dailyDate) => {
    try {
      const rows = await hrmsApi.getDailyAttendance(targetDate);
      setDailyRows(rows || []);
    } catch (err) {
      notify(err.message, 'error');
    }
  };

  const loadMonthly = async (empId = monthlyEmpId, y = year, m = month) => {
    try {
      const [rows, sum] = await Promise.all([
        hrmsApi.getMonthlyAttendance({ year: y, month: m, employeeId: empId || undefined }),
        empId ? hrmsApi.getMonthlyAttendanceSummary(empId, y, m) : Promise.resolve(null),
      ]);
      setMonthlyRows(rows || []);
      setSummary(sum);
    } catch (err) {
      setSummary(null);
      notify(err.message, 'error');
    }
  };

  const loadAll = async (pageNum = 0) => {
    try {
      const res = await hrmsApi.getAllAttendance({ page: pageNum, size: 15 });
      setAllPage(res || { content: [], number: 0, totalPages: 1 });
    } catch (err) {
      notify(err.message, 'error');
    }
  };

  useEffect(() => {
    loadEmployees();
    loadDaily();
  }, []);

  useEffect(() => {
    if (tab === 'daily') loadDaily();
    else if (tab === 'monthly' && monthlyEmpId) loadMonthly();
    else if (tab === 'all') loadAll(0);
  }, [tab]);

  const empMap = new Map(employees.map((e) => [e.id, e]));

  const refreshActiveTab = () => {
    if (tab === 'daily') loadDaily();
    else if (tab === 'monthly') loadMonthly();
    else loadAll(allPage.number || 0);
  };

  const handleCheckIn = async () => {
    if (!quickEmpId) return notify('Select an employee first', 'error');
    try {
      const dt = `${quickDate}T${quickTime || '09:30'}:00`;
      const res = await hrmsApi.checkIn({
        employeeId: Number(quickEmpId),
        attendanceDate: quickDate,
        checkInTime: dt,
        remarks: quickRemarks || null,
      });
      notify(
        res.lateArrival
          ? `Checked in (Late by ${res.lateMinutes} mins)`
          : 'Checked in on time',
        'success',
      );
      refreshActiveTab();
    } catch (err) {
      notify(err.message, 'error');
    }
  };

  const handleCheckOut = async () => {
    if (!quickEmpId) return notify('Select an employee first', 'error');
    try {
      const dt = `${quickDate}T${quickTime || '18:30'}:00`;
      const res = await hrmsApi.checkOut({
        employeeId: Number(quickEmpId),
        attendanceDate: quickDate,
        checkOutTime: dt,
        remarks: quickRemarks || null,
      });
      notify(`Checked out — Worked ${res.workingHours} hrs (${res.status})`, 'success');
      refreshActiveTab();
    } catch (err) {
      notify(err.message, 'error');
    }
  };

  const openManualModal = () => {
    setForm({
      employeeId: quickEmpId || (employees[0]?.id ? String(employees[0].id) : ''),
      attendanceDate: todayIsoDate(),
      status: 'PRESENT',
      leaveType: 'NONE',
      checkInTime: '',
      checkOutTime: '',
      remarks: '',
    });
    setModal({ mode: 'manual', item: null });
  };

  const openEditModal = (row) => {
    setForm({
      employeeId: String(row.employeeId),
      attendanceDate: row.attendanceDate,
      status: row.status,
      leaveType: row.leaveType || 'NONE',
      checkInTime: row.checkInTime ? String(row.checkInTime).slice(0, 16) : '',
      checkOutTime: row.checkOutTime ? String(row.checkOutTime).slice(0, 16) : '',
      remarks: row.remarks || '',
    });
    setModal({ mode: 'edit', item: row });
  };

  const handleModalSave = async (e) => {
    e.preventDefault();
    try {
      const payload = {
        employeeId: Number(form.employeeId),
        attendanceDate: form.attendanceDate,
        status: form.status,
        leaveType: form.status === 'LEAVE' ? form.leaveType : 'NONE',
        checkInTime: form.checkInTime ? `${form.checkInTime}:00`.slice(0, 19) : null,
        checkOutTime: form.checkOutTime ? `${form.checkOutTime}:00`.slice(0, 19) : null,
        remarks: form.remarks || null,
      };
      if (modal.mode === 'manual') {
        await hrmsApi.markManualAttendance(payload, role);
        notify('Manual attendance marked', 'success');
      } else {
        await hrmsApi.updateAttendance(modal.item.id, payload);
        notify('Attendance record updated', 'success');
      }
      setModal(null);
      refreshActiveTab();
    } catch (err) {
      notify(err.message, 'error');
    }
  };

  const handleDelete = async (row) => {
    if (!window.confirm(`Delete attendance #${row.id} (${row.attendanceDate})?`)) return;
    try {
      await hrmsApi.deleteAttendance(row.id, role);
      notify('Attendance deleted', 'success');
      refreshActiveTab();
    } catch (err) {
      notify(err.message, 'error');
    }
  };

  const renderRows = (rows) => (
    <div className="table-wrap">
      <table>
        <thead>
          <tr>
            <th>Date</th>
            <th>Employee</th>
            <th>Check-In</th>
            <th>Check-Out</th>
            <th>Status</th>
            <th>Late</th>
            <th>Hours</th>
            <th>Remarks</th>
            <th>Actions</th>
          </tr>
        </thead>
        <tbody>
          {rows.length === 0 ? (
            <tr><td colSpan={9} className="empty-state">No attendance records found</td></tr>
          ) : (
            rows.map((r) => (
              <tr key={r.id}>
                <td><strong>{r.attendanceDate}</strong></td>
                <td>{fullName(empMap.get(r.employeeId)) || `#${r.employeeId}`}</td>
                <td>{formatDateTime(r.checkInTime)}</td>
                <td>{formatDateTime(r.checkOutTime)}</td>
                <td>
                  <StatusBadge value={r.status} />
                  {r.status === 'LEAVE' && r.leaveType !== 'NONE' && (
                    <span style={{ marginLeft: 6 }}><StatusBadge value={r.leaveType} /></span>
                  )}
                </td>
                <td>{r.lateArrival ? <span className="badge badge-warning">{r.lateMinutes}m late</span> : 'On time'}</td>
                <td className="num">{r.workingHours ?? 0}</td>
                <td>{r.remarks || '-'}</td>
                <td>
                  <div className="actions-cell">
                    <button type="button" className="btn btn-ghost btn-sm" onClick={() => openEditModal(r)} title="Edit">
                      <Edit3 size={14} />
                    </button>
                    <button type="button" className="btn btn-ghost btn-sm" onClick={() => handleDelete(r)} title="Delete (HR/Admin)">
                      <Trash2 size={14} color="#dc2626" />
                    </button>
                  </div>
                </td>
              </tr>
            ))
          )}
        </tbody>
      </table>
    </div>
  );

  return (
    <>
      <div className="card">
        <div className="section-header">
          <h2 className="section-title">Quick Check-In / Check-Out</h2>
          <button type="button" className="btn btn-primary" onClick={openManualModal}>
            <CalendarPlus size={15} /> HR Manual Mark ({role})
          </button>
        </div>

        <div className="form-grid" style={{ alignItems: 'end' }}>
          <div className="field">
            <label>Employee</label>
            <select className="select" value={quickEmpId} onChange={(e) => setQuickEmpId(e.target.value)}>
              <option value="">-- Select Employee --</option>
              {employees.map((e) => (
                <option key={e.id} value={e.id}>{e.employeeCode} — {fullName(e)}</option>
              ))}
            </select>
          </div>
          <div className="field">
            <label>Date</label>
            <input type="date" className="input" value={quickDate} onChange={(e) => setQuickDate(e.target.value)} />
          </div>
          <div className="field">
            <label>Time</label>
            <input type="time" className="input" value={quickTime} onChange={(e) => setQuickTime(e.target.value)} />
          </div>
          <div className="field">
            <label>Remarks</label>
            <input className="input" placeholder="Optional note" value={quickRemarks} onChange={(e) => setQuickRemarks(e.target.value)} />
          </div>
          <div className="actions-cell" style={{ paddingBottom: 2 }}>
            <button type="button" className="btn btn-success" onClick={handleCheckIn}>
              <LogIn size={14} /> Check In
            </button>
            <button type="button" className="btn btn-secondary" onClick={handleCheckOut}>
              <LogOut size={14} /> Check Out
            </button>
          </div>
        </div>
      </div>

      <div className="card">
        <div className="tabs">
          <button type="button" className={`tab-btn${tab === 'daily' ? ' active' : ''}`} onClick={() => setTab('daily')}>
            Daily Attendance
          </button>
          <button type="button" className={`tab-btn${tab === 'monthly' ? ' active' : ''}`} onClick={() => setTab('monthly')}>
            Monthly &amp; Summary
          </button>
          <button type="button" className={`tab-btn${tab === 'all' ? ' active' : ''}`} onClick={() => setTab('all')}>
            All Records
          </button>
        </div>

        {tab === 'daily' && (
          <>
            <div className="toolbar">
              <input type="date" className="input input-sm" value={dailyDate} onChange={(e) => setDailyDate(e.target.value)} />
              <button type="button" className="btn btn-secondary" onClick={() => loadDaily(dailyDate)}>Load Daily</button>
            </div>
            {renderRows(dailyRows)}
          </>
        )}

        {tab === 'monthly' && (
          <>
            <div className="toolbar">
              <select className="select input-sm" value={monthlyEmpId} onChange={(e) => setMonthlyEmpId(e.target.value)}>
                <option value="">All Employees (no summary)</option>
                {employees.map((e) => (
                  <option key={e.id} value={e.id}>{e.employeeCode} — {fullName(e)}</option>
                ))}
              </select>
              <input type="number" className="input input-sm" style={{ width: 100 }} value={year} onChange={(e) => setYear(Number(e.target.value))} />
              <input type="number" min={1} max={12} className="input input-sm" style={{ width: 85 }} value={month} onChange={(e) => setMonth(Number(e.target.value))} />
              <button type="button" className="btn btn-primary" onClick={() => loadMonthly(monthlyEmpId, year, month)}>
                Fetch Summary
              </button>
            </div>

            {summary && (
              <div className="kpi-grid" style={{ marginBottom: 16 }}>
                <div className="card" style={{ padding: 14 }}>
                  <div className="kpi-label">Payable Days</div>
                  <div className="kpi-value">{summary.payableDays} / {summary.totalDaysInMonth}</div>
                </div>
                <div className="card" style={{ padding: 14 }}>
                  <div className="kpi-label">Present / Half</div>
                  <div className="kpi-value">{summary.presentDays} / {summary.halfDays}</div>
                </div>
                <div className="card" style={{ padding: 14 }}>
                  <div className="kpi-label">Leaves (Paid / Unpaid)</div>
                  <div className="kpi-value">{summary.paidLeaves} / {summary.unpaidLeaves}</div>
                </div>
                <div className="card" style={{ padding: 14 }}>
                  <div className="kpi-label">Absent / Late / Hours</div>
                  <div className="kpi-value" style={{ fontSize: 20 }}>
                    {summary.absentDays} abs · {summary.lateDays} late · {summary.totalWorkingHours}h
                  </div>
                </div>
              </div>
            )}

            {renderRows(monthlyRows)}
          </>
        )}

        {tab === 'all' && (
          <>
            {renderRows(allPage.content || [])}
            <div className="pagination">
              <span>Page {(allPage.number || 0) + 1} of {Math.max(allPage.totalPages || 1, 1)}</span>
              <div className="actions-cell">
                <button type="button" className="btn btn-secondary btn-sm" disabled={(allPage.number || 0) <= 0} onClick={() => loadAll((allPage.number || 0) - 1)}>Previous</button>
                <button type="button" className="btn btn-secondary btn-sm" disabled={(allPage.number || 0) + 1 >= (allPage.totalPages || 1)} onClick={() => loadAll((allPage.number || 0) + 1)}>Next</button>
              </div>
            </div>
          </>
        )}
      </div>

      {modal && (
        <Modal
          title={modal.mode === 'manual' ? `Mark Manual Attendance (Role: ${role})` : `Edit Attendance #${modal.item.id}`}
          onClose={() => setModal(null)}
          maxWidth={600}
          footer={(
            <>
              <button type="button" className="btn btn-secondary" onClick={() => setModal(null)}>Cancel</button>
              <button type="submit" form="att-form" className="btn btn-primary">Save</button>
            </>
          )}
        >
          <form id="att-form" onSubmit={handleModalSave} className="form-grid">
            <div className="field">
              <label>Employee *</label>
              <select className="select" required value={form.employeeId} onChange={(e) => setForm({ ...form, employeeId: e.target.value })}>
                <option value="">-- Select --</option>
                {employees.map((e) => (
                  <option key={e.id} value={e.id}>{e.employeeCode} — {fullName(e)}</option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>Date *</label>
              <input type="date" className="input" required value={form.attendanceDate} onChange={(e) => setForm({ ...form, attendanceDate: e.target.value })} />
            </div>
            <div className="field">
              <label>Status *</label>
              <select className="select" value={form.status} onChange={(e) => setForm({ ...form, status: e.target.value })}>
                {ATTENDANCE_STATUSES.map((s) => <option key={s} value={s}>{s}</option>)}
              </select>
            </div>
            {form.status === 'LEAVE' && (
              <div className="field">
                <label>Leave Type</label>
                <select className="select" value={form.leaveType} onChange={(e) => setForm({ ...form, leaveType: e.target.value })}>
                  {LEAVE_TYPES.map((lt) => <option key={lt} value={lt}>{lt}</option>)}
                </select>
              </div>
            )}
            <div className="field">
              <label>Check-In (optional)</label>
              <input type="datetime-local" className="input" value={form.checkInTime} onChange={(e) => setForm({ ...form, checkInTime: e.target.value })} />
            </div>
            <div className="field">
              <label>Check-Out (optional)</label>
              <input type="datetime-local" className="input" value={form.checkOutTime} onChange={(e) => setForm({ ...form, checkOutTime: e.target.value })} />
            </div>
            <div className="field" style={{ gridColumn: '1 / -1' }}>
              <label>Remarks</label>
              <input className="input" value={form.remarks} onChange={(e) => setForm({ ...form, remarks: e.target.value })} />
            </div>
          </form>
        </Modal>
      )}
    </>
  );
}
