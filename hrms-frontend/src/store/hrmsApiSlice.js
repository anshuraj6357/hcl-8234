import { createAsyncThunk } from '@reduxjs/toolkit';
import { createApi, fetchBaseQuery } from '@reduxjs/toolkit/query/react';

const HOSTED_GATEWAY_URL = 'http://3.26.229.94:8082';
export const API_BASE = import.meta.env.VITE_API_BASE_URL || HOSTED_GATEWAY_URL;

export const SERVICE_ENDPOINTS = {
  gateway: API_BASE,
  eureka: import.meta.env.VITE_EUREKA_URL || 'http://3.26.229.94:8761',
};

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

export const downloadSalarySlipPdfThunk = createAsyncThunk(
  'hrmsApi/downloadSalarySlipPdf',
  async ({ slipId, slipNumber }, { rejectWithValue }) => {
    try {
      const res = await fetch(`${API_BASE}/api/salary-slips/${slipId}/pdf`);
      if (!res.ok) {
        const msg = await res.text().catch(() => `Request failed (${res.status})`);
        return rejectWithValue(msg || `Request failed (${res.status})`);
      }
      const blob = await res.blob();
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = `${slipNumber}.pdf`;
      document.body.appendChild(a);
      a.click();
      a.remove();
      URL.revokeObjectURL(url);
      return slipNumber;
    } catch (err) {
      return rejectWithValue(err.message || 'Failed to download PDF');
    }
  },
);

export const hrmsApiSlice = createApi({
  reducerPath: 'hrmsApi',
  baseQuery: fetchBaseQuery({
    baseUrl: API_BASE,
    prepareHeaders: (headers, { getState }) => {
      const role = getState()?.app?.role;
      if (role) {
        headers.set('X-User-Role', role);
      }
      return headers;
    },
  }),
  tagTypes: [
    'Department',
    'Designation',
    'Employee',
    'Attendance',
    'SalaryComponent',
    'SalaryStructure',
    'SalaryAssignment',
    'Payroll',
    'SalarySlip',
  ],
  endpoints: (builder) => ({
    // Departments
    getDepartments: builder.query({
      query: () => '/api/departments',
      providesTags: ['Department'],
    }),
    createDepartment: builder.mutation({
      query: (body) => ({ url: '/api/departments', method: 'POST', body }),
      invalidatesTags: ['Department'],
    }),
    updateDepartment: builder.mutation({
      query: ({ id, data }) => ({ url: `/api/departments/${id}`, method: 'PUT', body: data }),
      invalidatesTags: ['Department', 'Employee'],
    }),
    deleteDepartment: builder.mutation({
      query: (id) => ({ url: `/api/departments/${id}`, method: 'DELETE' }),
      invalidatesTags: ['Department'],
    }),

    // Designations
    getDesignations: builder.query({
      query: () => '/api/designations',
      providesTags: ['Designation'],
    }),
    createDesignation: builder.mutation({
      query: (body) => ({ url: '/api/designations', method: 'POST', body }),
      invalidatesTags: ['Designation'],
    }),
    updateDesignation: builder.mutation({
      query: ({ id, data }) => ({ url: `/api/designations/${id}`, method: 'PUT', body: data }),
      invalidatesTags: ['Designation', 'Employee'],
    }),
    deleteDesignation: builder.mutation({
      query: (id) => ({ url: `/api/designations/${id}`, method: 'DELETE' }),
      invalidatesTags: ['Designation'],
    }),

    // Employees
    getEmployeesPage: builder.query({
      query: (params) => `/api/employees${qs(params)}`,
      providesTags: ['Employee'],
    }),
    getAllEmployees: builder.query({
      query: () => '/api/employees/all',
      providesTags: ['Employee'],
    }),
    searchEmployees: builder.query({
      query: (params) => `/api/employees/search${qs(params)}`,
      providesTags: ['Employee'],
    }),
    createEmployee: builder.mutation({
      query: (body) => ({ url: '/api/employees', method: 'POST', body }),
      invalidatesTags: ['Employee'],
    }),
    updateEmployee: builder.mutation({
      query: ({ id, data }) => ({ url: `/api/employees/${id}`, method: 'PUT', body: data }),
      invalidatesTags: ['Employee'],
    }),
    deleteEmployee: builder.mutation({
      query: (id) => ({ url: `/api/employees/${id}`, method: 'DELETE' }),
      invalidatesTags: ['Employee'],
    }),
    updateEmployeeStatus: builder.mutation({
      query: ({ id, status }) => ({ url: `/api/employees/${id}/status${qs({ status })}`, method: 'PATCH' }),
      invalidatesTags: ['Employee'],
    }),
    activateEmployee: builder.mutation({
      query: (id) => ({ url: `/api/employees/${id}/activate`, method: 'PATCH' }),
      invalidatesTags: ['Employee'],
    }),
    deactivateEmployee: builder.mutation({
      query: (id) => ({ url: `/api/employees/${id}/deactivate`, method: 'PATCH' }),
      invalidatesTags: ['Employee'],
    }),

    // Attendance
    getDailyAttendance: builder.query({
      query: (date) => `/api/attendance/daily${qs({ date })}`,
      providesTags: ['Attendance'],
    }),
    getMonthlyAttendance: builder.query({
      query: (params) => `/api/attendance/monthly${qs(params)}`,
      providesTags: ['Attendance'],
    }),
    getMonthlyAttendanceSummary: builder.query({
      query: ({ employeeId, year, month }) => `/api/attendance/summary/${employeeId}${qs({ year, month })}`,
      providesTags: ['Attendance'],
    }),
    getAllAttendance: builder.query({
      query: (params) => `/api/attendance${qs(params)}`,
      providesTags: ['Attendance'],
    }),
    checkIn: builder.mutation({
      query: (body) => ({ url: '/api/attendance/check-in', method: 'POST', body }),
      invalidatesTags: ['Attendance'],
    }),
    checkOut: builder.mutation({
      query: (body) => ({ url: '/api/attendance/check-out', method: 'POST', body }),
      invalidatesTags: ['Attendance'],
    }),
    markManualAttendance: builder.mutation({
      query: (body) => ({ url: '/api/attendance/manual', method: 'POST', body }),
      invalidatesTags: ['Attendance'],
    }),
    updateAttendance: builder.mutation({
      query: ({ id, data }) => ({ url: `/api/attendance/${id}`, method: 'PUT', body: data }),
      invalidatesTags: ['Attendance'],
    }),
    deleteAttendance: builder.mutation({
      query: (id) => ({ url: `/api/attendance/${id}`, method: 'DELETE' }),
      invalidatesTags: ['Attendance'],
    }),

    // Salary Components
    getSalaryComponents: builder.query({
      query: (type) => (type && type !== 'ALL' ? `/api/salary-components/type/${type}` : '/api/salary-components'),
      providesTags: ['SalaryComponent'],
    }),
    createSalaryComponent: builder.mutation({
      query: (body) => ({ url: '/api/salary-components', method: 'POST', body }),
      invalidatesTags: ['SalaryComponent'],
    }),
    updateSalaryComponent: builder.mutation({
      query: ({ id, data }) => ({ url: `/api/salary-components/${id}`, method: 'PUT', body: data }),
      invalidatesTags: ['SalaryComponent', 'SalaryStructure'],
    }),
    deleteSalaryComponent: builder.mutation({
      query: (id) => ({ url: `/api/salary-components/${id}`, method: 'DELETE' }),
      invalidatesTags: ['SalaryComponent'],
    }),
    activateSalaryComponent: builder.mutation({
      query: (id) => ({ url: `/api/salary-components/${id}/activate`, method: 'PATCH' }),
      invalidatesTags: ['SalaryComponent'],
    }),
    deactivateSalaryComponent: builder.mutation({
      query: (id) => ({ url: `/api/salary-components/${id}/deactivate`, method: 'PATCH' }),
      invalidatesTags: ['SalaryComponent'],
    }),

    // Salary Structures
    getSalaryStructures: builder.query({
      query: () => '/api/salary-structures',
      providesTags: ['SalaryStructure'],
    }),
    createSalaryStructure: builder.mutation({
      query: (body) => ({ url: '/api/salary-structures', method: 'POST', body }),
      invalidatesTags: ['SalaryStructure'],
    }),
    updateSalaryStructure: builder.mutation({
      query: ({ id, data }) => ({ url: `/api/salary-structures/${id}`, method: 'PUT', body: data }),
      invalidatesTags: ['SalaryStructure'],
    }),
    addStructureComponent: builder.mutation({
      query: ({ structureId, data }) => ({
        url: `/api/salary-structures/${structureId}/components`,
        method: 'POST',
        body: data,
      }),
      invalidatesTags: ['SalaryStructure'],
    }),
    removeStructureComponent: builder.mutation({
      query: ({ structureId, componentId }) => ({
        url: `/api/salary-structures/${structureId}/components/${componentId}`,
        method: 'DELETE',
      }),
      invalidatesTags: ['SalaryStructure'],
    }),
    activateSalaryStructure: builder.mutation({
      query: (id) => ({ url: `/api/salary-structures/${id}/activate`, method: 'PATCH' }),
      invalidatesTags: ['SalaryStructure'],
    }),
    deactivateSalaryStructure: builder.mutation({
      query: (id) => ({ url: `/api/salary-structures/${id}/deactivate`, method: 'PATCH' }),
      invalidatesTags: ['SalaryStructure'],
    }),

    // Employee Salary Assignments
    getEmployeeActiveSalary: builder.query({
      query: (employeeId) => `/api/employee-salaries/employee/${employeeId}`,
      providesTags: ['SalaryAssignment'],
    }),
    getEmployeeSalaryHistory: builder.query({
      query: (employeeId) => `/api/employee-salaries/employee/${employeeId}/history`,
      providesTags: ['SalaryAssignment'],
    }),
    assignSalaryStructure: builder.mutation({
      query: (body) => ({ url: '/api/employee-salaries', method: 'POST', body }),
      invalidatesTags: ['SalaryAssignment'],
    }),

    // Payroll
    getMonthlyPayrolls: builder.query({
      query: ({ year, month }) => `/api/payroll/monthly${qs({ year, month })}`,
      providesTags: ['Payroll'],
    }),
    getPayrollAuditLogs: builder.query({
      query: (id) => `/api/payroll/${id}/audit`,
      providesTags: ['Payroll'],
    }),
    generatePayroll: builder.mutation({
      query: (params) => ({ url: `/api/payroll/generate${qs(params)}`, method: 'POST' }),
      invalidatesTags: ['Payroll'],
    }),
    recalculatePayroll: builder.mutation({
      query: ({ id, reason }) => ({ url: `/api/payroll/${id}/recalculate${qs({ reason })}`, method: 'POST' }),
      invalidatesTags: ['Payroll'],
    }),

    // Salary Slips
    getSalarySlipsByEmployee: builder.query({
      query: (employeeId) => `/api/salary-slips/employee/${employeeId}`,
      providesTags: ['SalarySlip'],
    }),
    generateSalarySlip: builder.mutation({
      query: (payrollRecordId) => ({ url: `/api/salary-slips/generate/${payrollRecordId}`, method: 'POST' }),
      invalidatesTags: ['SalarySlip', 'Payroll'],
    }),
    updateSlipPaymentStatus: builder.mutation({
      query: ({ id, paymentStatus, paymentReference }) => ({
        url: `/api/salary-slips/${id}/payment-status${qs({ paymentStatus, paymentReference })}`,
        method: 'PATCH',
      }),
      invalidatesTags: ['SalarySlip', 'Payroll'],
    }),
  }),
});

export const {
  useGetDepartmentsQuery,
  useCreateDepartmentMutation,
  useUpdateDepartmentMutation,
  useDeleteDepartmentMutation,
  useGetDesignationsQuery,
  useCreateDesignationMutation,
  useUpdateDesignationMutation,
  useDeleteDesignationMutation,
  useGetEmployeesPageQuery,
  useGetAllEmployeesQuery,
  useSearchEmployeesQuery,
  useCreateEmployeeMutation,
  useUpdateEmployeeMutation,
  useDeleteEmployeeMutation,
  useUpdateEmployeeStatusMutation,
  useActivateEmployeeMutation,
  useDeactivateEmployeeMutation,
  useGetDailyAttendanceQuery,
  useGetMonthlyAttendanceQuery,
  useGetMonthlyAttendanceSummaryQuery,
  useGetAllAttendanceQuery,
  useCheckInMutation,
  useCheckOutMutation,
  useMarkManualAttendanceMutation,
  useUpdateAttendanceMutation,
  useDeleteAttendanceMutation,
  useGetSalaryComponentsQuery,
  useCreateSalaryComponentMutation,
  useUpdateSalaryComponentMutation,
  useDeleteSalaryComponentMutation,
  useActivateSalaryComponentMutation,
  useDeactivateSalaryComponentMutation,
  useGetSalaryStructuresQuery,
  useCreateSalaryStructureMutation,
  useUpdateSalaryStructureMutation,
  useAddStructureComponentMutation,
  useRemoveStructureComponentMutation,
  useActivateSalaryStructureMutation,
  useDeactivateSalaryStructureMutation,
  useGetEmployeeActiveSalaryQuery,
  useGetEmployeeSalaryHistoryQuery,
  useAssignSalaryStructureMutation,
  useGetMonthlyPayrollsQuery,
  useLazyGetPayrollAuditLogsQuery,
  useGeneratePayrollMutation,
  useRecalculatePayrollMutation,
  useLazyGetSalarySlipsByEmployeeQuery,
  useGenerateSalarySlipMutation,
  useUpdateSlipPaymentStatusMutation,
} = hrmsApiSlice;
