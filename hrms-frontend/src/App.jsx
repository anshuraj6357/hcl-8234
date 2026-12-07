import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AppProvider } from './context/RoleContext';
import Layout from './components/Layout';
import DashboardPage from './pages/DashboardPage';
import EmployeesPage from './pages/EmployeesPage';
import OrganizationPage from './pages/OrganizationPage';
import AttendancePage from './pages/AttendancePage';
import SalarySetupPage from './pages/SalarySetupPage';
import PayrollPage from './pages/PayrollPage';

export default function App() {
  return (
    <AppProvider>
      <BrowserRouter>
        <Routes>
          <Route element={<Layout />}>
            <Route path="/" element={<DashboardPage />} />
            <Route path="/employees" element={<EmployeesPage />} />
            <Route path="/organization" element={<OrganizationPage />} />
            <Route path="/attendance" element={<AttendancePage />} />
            <Route path="/salary-setup" element={<SalarySetupPage />} />
            <Route path="/payroll" element={<PayrollPage />} />
            <Route path="*" element={<Navigate to="/" replace />} />
          </Route>
        </Routes>
      </BrowserRouter>
    </AppProvider>
  );
}
