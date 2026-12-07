import { NavLink, Outlet, useLocation } from 'react-router-dom';
import { useDispatch, useSelector } from 'react-redux';
import {
  Building2,
  CalendarCheck2,
  CreditCard,
  LayoutDashboard,
  Layers,
  ShieldCheck,
  Users,
} from 'lucide-react';
import { setRole } from '../store/appSlice';
import { SERVICE_ENDPOINTS } from '../store/hrmsApiSlice';
import ToastStack from './ToastStack';

const NAV_ITEMS = [
  { to: '/', label: 'Dashboard', icon: LayoutDashboard, end: true },
  { to: '/employees', label: 'Employees', icon: Users },
  { to: '/organization', label: 'Organization', icon: Building2 },
  { to: '/attendance', label: 'Attendance', icon: CalendarCheck2 },
  { to: '/salary-setup', label: 'Salary Setup', icon: Layers },
  { to: '/payroll', label: 'Payroll & Slips', icon: CreditCard },
];

const TITLES = {
  '/': { title: 'HRMS Overview', subtitle: 'Live metrics across Employee, Attendance, and Salary microservices' },
  '/employees': { title: 'Employee Directory', subtitle: 'Manage profiles, contact info, employment status, and activation' },
  '/organization': { title: 'Organization Master', subtitle: 'Departments and Designations management' },
  '/attendance': { title: 'Attendance & Time Tracking', subtitle: 'Check-in/out, HR manual marking, daily & monthly summaries' },
  '/salary-setup': { title: 'Salary Setup', subtitle: 'Components, salary structures, and employee salary revisions' },
  '/payroll': { title: 'Payroll & Salary Slips', subtitle: 'Monthly payroll calculation, recalculation audit, and PDF payslips' },
};

export default function Layout() {
  const dispatch = useDispatch();
  const role = useSelector((state) => state.app.role);
  const location = useLocation();
  const meta = TITLES[location.pathname] || TITLES['/'];

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div className="brand">
          <div className="brand-icon">HR</div>
          <div>
            <div className="brand-title">HRMS Portal</div>
            <div className="brand-sub">Redux Toolkit UI</div>
          </div>
        </div>

        <nav className="nav-list">
          {NAV_ITEMS.map(({ to, label, icon: Icon, end }) => (
            <NavLink
              key={to}
              to={to}
              end={end}
              className={({ isActive }) => `nav-link${isActive ? ' active' : ''}`}
            >
              <Icon size={17} />
              <span>{label}</span>
            </NavLink>
          ))}
        </nav>

        <div className="sidebar-footer">
          <a href={SERVICE_ENDPOINTS.gateway} target="_blank" rel="noreferrer" style={{ color: '#cbd5e1', textDecoration: 'none' }}>
            Gateway: 3.26.229.94:8082
          </a>
          <a href={SERVICE_ENDPOINTS.eureka} target="_blank" rel="noreferrer" style={{ color: '#cbd5e1', textDecoration: 'none' }}>
            Eureka: 3.26.229.94:8761
          </a>
          <span>All APIs via Gateway :8082</span>
        </div>
      </aside>

      <div className="main-area">
        <header className="topbar">
          <div>
            <h1 className="topbar-title">{meta.title}</h1>
            <p className="topbar-subtitle">{meta.subtitle}</p>
          </div>
          <div className="topbar-actions">
            <div className="role-switcher" title="Sent as X-User-Role header for HR/Admin protected operations">
              <ShieldCheck size={16} color="#4f46e5" />
              <span>Active Role:</span>
              <select
                value={role}
                onChange={(e) => dispatch(setRole(e.target.value))}
                aria-label="Active Role"
              >
                <option value="HR">HR</option>
                <option value="ADMIN">ADMIN</option>
                <option value="EMPLOYEE">EMPLOYEE</option>
              </select>
            </div>
          </div>
        </header>

        <main className="content">
          <Outlet />
        </main>
      </div>

      <ToastStack />
    </div>
  );
}
