const API_BASE = import.meta.env.VITE_API_BASE_URL || '';

async function request(path, { method = 'GET', body, role, responseType = 'json' } = {}) {
  const headers = {};
  if (body !== undefined && body !== null) {
    headers['Content-Type'] = 'application/json';
  }
  if (role) {
    headers['X-User-Role'] = role;
  }

  const res = await fetch(`${API_BASE}${path}`, {
    method,
    headers,
    body: body !== undefined && body !== null ? JSON.stringify(body) : undefined,
  });

  if (!res.ok) {
    let message = `Request failed (${res.status})`;
    try {
      const errJson = await res.json();
      if (errJson.validationErrors) {
        const details = Object.entries(errJson.validationErrors)
          .map(([field, msg]) => `${field}: ${msg}`)
          .join('; ');
        message = `${errJson.message || 'Validation failed'} — ${details}`;
      } else if (errJson.message) {
        message = errJson.message;
      }
    } catch {
      const text = await res.text().catch(() => '');
      if (text) message = text;
    }
    const error = new Error(message);
    error.status = res.status;
    throw error;
  }

  if (res.status === 204) return null;
  if (responseType === 'blob') return res.blob();
  const text = await res.text();
  return text ? JSON.parse(text) : null;
}

function qs(params) {
  const sp = new URLSearchParams();
  Object.entries(params || {}).forEach(([k, v]) => {
    if (v !== undefined && v !== null && v !== '') {
      sp.set(k, String(v));
    }
  });
  const str = sp.toString();
  return str ? `?${str}` : '';
}

export const hrmsApi = {
  // Departments
  getDepartments: () => request('/api/departments'),
  getActiveDepartments: () => request('/api/departments/active'),
  createDepartment: (data) => request('/api/departments', { method: 'POST', body: data }),
  updateDepartment: (id, data) => request(`/api/departments/${id}`, { method: 'PUT', body: data }),
  deleteDepartment: (id) => request(`/api/departments/${id}`, { method: 'DELETE' }),

  // Designations
  getDesignations: () => request('/api/designations'),
  getActiveDesignations: () => request('/api/designations/active'),
  createDesignation: (data) => request('/api/designations', { method: 'POST', body: data }),
  updateDesignation: (id, data) => request(`/api/designations/${id}`, { method: 'PUT', body: data }),
  deleteDesignation: (id) => request(`/api/designations/${id}`, { method: 'DELETE' }),

  // Employees
  getEmployeesPage: (params) => request(`/api/employees${qs(params)}`),
  getAllEmployees: () => request('/api/employees/all'),
  searchEmployees: (params) => request(`/api/employees/search${qs(params)}`),
  getEmployeeById: (id) => request(`/api/employees/${id}`),
  getEmployeeByCode: (code) => request(`/api/employees/code/${encodeURIComponent(code)}`),
  createEmployee: (data) => request('/api/employees', { method: 'POST', body: data }),
  updateEmployee: (id, data) => request(`/api/employees/${id}`, { method: 'PUT', body: data }),
  deleteEmployee: (id) => request(`/api/employees/${id}`, { method: 'DELETE' }),
  updateEmployeeStatus: (id, status) =>
    request(`/api/employees/${id}/status${qs({ status })}`, { method: 'PATCH' }),
  activateEmployee: (id) => request(`/api/employees/${id}/activate`, { method: 'PATCH' }),
  deactivateEmployee: (id) => request(`/api/employees/${id}/deactivate`, { method: 'PATCH' }),

  // Attendance
  checkIn: (data) => request('/api/attendance/check-in', { method: 'POST', body: data }),
  checkOut: (data) => request('/api/attendance/check-out', { method: 'POST', body: data }),
  markManualAttendance: (data, role) =>
    request('/api/attendance/manual', { method: 'POST', body: data, role }),
  updateAttendance: (id, data) => request(`/api/attendance/${id}`, { method: 'PUT', body: data }),
  deleteAttendance: (id, role) => request(`/api/attendance/${id}`, { method: 'DELETE', role }),
  getAllAttendance: (params) => request(`/api/attendance${qs(params)}`),
  getEmployeeAttendance: (employeeId, params) =>
    request(`/api/attendance/employee/${employeeId}${qs(params)}`),
  getDailyAttendance: (date) => request(`/api/attendance/daily${qs({ date })}`),
  getMonthlyAttendance: (params) => request(`/api/attendance/monthly${qs(params)}`),
  getMonthlyAttendanceSummary: (employeeId, year, month) =>
    request(`/api/attendance/summary/${employeeId}${qs({ year, month })}`),

  // Salary Components
  getSalaryComponents: () => request('/api/salary-components'),
  getActiveSalaryComponents: () => request('/api/salary-components/active'),
  getSalaryComponentsByType: (type) => request(`/api/salary-components/type/${type}`),
  createSalaryComponent: (data) => request('/api/salary-components', { method: 'POST', body: data }),
  updateSalaryComponent: (id, data) =>
    request(`/api/salary-components/${id}`, { method: 'PUT', body: data }),
  deleteSalaryComponent: (id) => request(`/api/salary-components/${id}`, { method: 'DELETE' }),
  activateSalaryComponent: (id) =>
    request(`/api/salary-components/${id}/activate`, { method: 'PATCH' }),
  deactivateSalaryComponent: (id) =>
    request(`/api/salary-components/${id}/deactivate`, { method: 'PATCH' }),

  // Salary Structures
  getSalaryStructures: () => request('/api/salary-structures'),
  getActiveSalaryStructures: () => request('/api/salary-structures/active'),
  createSalaryStructure: (data) => request('/api/salary-structures', { method: 'POST', body: data }),
  updateSalaryStructure: (id, data) =>
    request(`/api/salary-structures/${id}`, { method: 'PUT', body: data }),
  addStructureComponent: (structureId, data) =>
    request(`/api/salary-structures/${structureId}/components`, { method: 'POST', body: data }),
  removeStructureComponent: (structureId, componentId) =>
    request(`/api/salary-structures/${structureId}/components/${componentId}`, { method: 'DELETE' }),
  activateSalaryStructure: (id) =>
    request(`/api/salary-structures/${id}/activate`, { method: 'PATCH' }),
  deactivateSalaryStructure: (id) =>
    request(`/api/salary-structures/${id}/deactivate`, { method: 'PATCH' }),

  // Employee Salary Assignments
  assignSalaryStructure: (data) => request('/api/employee-salaries', { method: 'POST', body: data }),
  updateSalaryAssignment: (id, data) =>
    request(`/api/employee-salaries/${id}`, { method: 'PUT', body: data }),
  getEmployeeActiveSalary: (employeeId) =>
    request(`/api/employee-salaries/employee/${employeeId}`),
  getEmployeeSalaryHistory: (employeeId) =>
    request(`/api/employee-salaries/employee/${employeeId}/history`),

  // Payroll
  generatePayroll: (params) => request(`/api/payroll/generate${qs(params)}`, { method: 'POST' }),
  recalculatePayroll: (id, reason, role) =>
    request(`/api/payroll/${id}/recalculate${qs({ reason })}`, { method: 'POST', role }),
  getPayrollById: (id) => request(`/api/payroll/${id}`),
  getEmployeePayrolls: (employeeId) => request(`/api/payroll/employee/${employeeId}`),
  getMonthlyPayrolls: (year, month) => request(`/api/payroll/monthly${qs({ year, month })}`),
  getPayrollAuditLogs: (id) => request(`/api/payroll/${id}/audit`),

  // Salary Slips
  generateSalarySlip: (payrollRecordId) =>
    request(`/api/salary-slips/generate/${payrollRecordId}`, { method: 'POST' }),
  getSalarySlipsByEmployee: (employeeId) => request(`/api/salary-slips/employee/${employeeId}`),
  getMonthlySalarySlip: (employeeId, year, month) =>
    request(`/api/salary-slips/employee/${employeeId}/monthly${qs({ year, month })}`),
  updateSlipPaymentStatus: (id, paymentStatus, paymentReference, role) =>
    request(`/api/salary-slips/${id}/payment-status${qs({ paymentStatus, paymentReference })}`, {
      method: 'PATCH',
      role,
    }),
  downloadSalarySlipPdf: (id) => request(`/api/salary-slips/${id}/pdf`, { responseType: 'blob' }),
};
