import { Link } from 'react-router-dom';
import { Building2, CalendarCheck2, CreditCard, RefreshCw, Users } from 'lucide-react';
import {
  useGetAllEmployeesQuery,
  useGetDailyAttendanceQuery,
  useGetDepartmentsQuery,
  useGetMonthlyPayrollsQuery,
} from '../store/hrmsApiSlice';
import { extractApiError } from '../store/appSlice';
import StatusBadge from '../components/StatusBadge';
import { formatCurrency, formatDateTime, fullName, todayIsoDate } from '../utils/formatters';

export default function DashboardPage() {
  const now = new Date();
  const year = now.getFullYear();
  const month = now.getMonth() + 1;
  const today = todayIsoDate();

  const empQ = useGetAllEmployeesQuery();
  const deptQ = useGetDepartmentsQuery();
  const attQ = useGetDailyAttendanceQuery(today);
  const payQ = useGetMonthlyPayrollsQuery({ year, month });

  const employees = empQ.data || [];
  const departments = deptQ.data || [];
  const dailyAttendance = attQ.data || [];
  const monthlyPayrolls = payQ.data || [];

  const serviceWarnings = [
    empQ.isError && `Employee Service: ${extractApiError(empQ.error)}`,
    deptQ.isError && !empQ.isError && `Departments: ${extractApiError(deptQ.error)}`,
    attQ.isError && `Attendance Service: ${extractApiError(attQ.error)}`,
    payQ.isError && `Salary Service: ${extractApiError(payQ.error)}`,
  ].filter(Boolean);

  const loading = empQ.isFetching || deptQ.isFetching || attQ.isFetching || payQ.isFetching;

  const refreshAll = () => {
    empQ.refetch();
    deptQ.refetch();
    attQ.refetch();
    payQ.refetch();
  };

  const activeEmployees = employees.filter((e) => e.active).length;
  const presentToday = dailyAttendance.filter(
    (a) => a.status === 'PRESENT' || a.status === 'HALF_DAY',
  ).length;
  const totalNetPayroll = monthlyPayrolls.reduce(
    (sum, p) => sum + Number(p.netSalary || 0),
    0,
  );
  const empMap = new Map(employees.map((e) => [e.id, e]));

  return (
    <>
      {serviceWarnings.length > 0 && (
        <div className="alert alert-warning">
          <strong>Backend service notice:</strong> {serviceWarnings.join(' | ')}
        </div>
      )}

      <div className="kpi-grid">
        <div className="card kpi-card">
          <div>
            <div className="kpi-label">Total Employees</div>
            <div className="kpi-value">{employees.length}</div>
            <div className="kpi-meta">{activeEmployees} active staff</div>
          </div>
          <div className="kpi-icon"><Users size={20} /></div>
        </div>

        <div className="card kpi-card">
          <div>
            <div className="kpi-label">Departments</div>
            <div className="kpi-value">{departments.length}</div>
            <div className="kpi-meta">Active org units</div>
          </div>
          <div className="kpi-icon"><Building2 size={20} /></div>
        </div>

        <div className="card kpi-card">
          <div>
            <div className="kpi-label">Today&apos;s Attendance</div>
            <div className="kpi-value">{dailyAttendance.length}</div>
            <div className="kpi-meta">{presentToday} present / half-day</div>
          </div>
          <div className="kpi-icon"><CalendarCheck2 size={20} /></div>
        </div>

        <div className="card kpi-card">
          <div>
            <div className="kpi-label">Payroll ({year}-{String(month).padStart(2, '0')})</div>
            <div className="kpi-value">{formatCurrency(totalNetPayroll)}</div>
            <div className="kpi-meta">{monthlyPayrolls.length} payrolls processed</div>
          </div>
          <div className="kpi-icon"><CreditCard size={20} /></div>
        </div>
      </div>

      <div className="card">
        <div className="section-header">
          <h2 className="section-title">Quick Actions</h2>
          <button type="button" className="btn btn-secondary btn-sm" onClick={refreshAll} disabled={loading}>
            <RefreshCw size={14} /> Refresh
          </button>
        </div>
        <div className="toolbar" style={{ marginBottom: 0 }}>
          <Link to="/employees" className="btn btn-primary">Manage Employees</Link>
          <Link to="/organization" className="btn btn-secondary">Departments &amp; Designations</Link>
          <Link to="/attendance" className="btn btn-secondary">Check-In / Attendance</Link>
          <Link to="/salary-setup" className="btn btn-secondary">Salary Structures</Link>
          <Link to="/payroll" className="btn btn-secondary">Run Payroll &amp; PDF Slips</Link>
        </div>
      </div>

      <div className="split-grid">
        <div className="card">
          <div className="section-header">
            <h2 className="section-title">Today&apos;s Attendance ({today})</h2>
            <Link to="/attendance" className="btn btn-ghost btn-sm">View all</Link>
          </div>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Employee</th>
                  <th>Check-In</th>
                  <th>Status</th>
                  <th>Hours</th>
                </tr>
              </thead>
              <tbody>
                {dailyAttendance.length === 0 ? (
                  <tr><td colSpan={4} className="empty-state">No attendance recorded today</td></tr>
                ) : (
                  dailyAttendance.slice(0, 6).map((a) => (
                    <tr key={a.id}>
                      <td>{fullName(empMap.get(a.employeeId)) || `#${a.employeeId}`}</td>
                      <td>{formatDateTime(a.checkInTime)}</td>
                      <td><StatusBadge value={a.status} /></td>
                      <td className="num">{a.workingHours ?? 0}</td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        </div>

        <div className="card">
          <div className="section-header">
            <h2 className="section-title">Monthly Payroll ({year}-{String(month).padStart(2, '0')})</h2>
            <Link to="/payroll" className="btn btn-ghost btn-sm">Open Payroll</Link>
          </div>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Employee</th>
                  <th>Payable Days</th>
                  <th>Net Salary</th>
                  <th>Status</th>
                </tr>
              </thead>
              <tbody>
                {monthlyPayrolls.length === 0 ? (
                  <tr><td colSpan={4} className="empty-state">No payroll generated for this month yet</td></tr>
                ) : (
                  monthlyPayrolls.slice(0, 6).map((p) => (
                    <tr key={p.id}>
                      <td>{p.employeeName || p.employeeCode || `#${p.employeeId}`}</td>
                      <td className="num">{p.payableDays}</td>
                      <td className="num">{formatCurrency(p.netSalary)}</td>
                      <td><StatusBadge value={p.status} /></td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        </div>
      </div>
    </>
  );
}
