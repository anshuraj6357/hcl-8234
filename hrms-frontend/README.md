# HRMS Frontend (React + Vite)

Frontend web portal for the HRMS Spring Boot Microservices backend.

## Features
- **Dashboard**: Live employee count, departments, today's attendance, and current month payroll summary.
- **Employees**: Create, edit, delete, paginate/sort, search/filter, manage employment status, and activate/deactivate employees.
- **Organization**: Manage Departments and Designations.
- **Attendance**: Quick Check-In / Check-Out, HR/Admin Manual Marking (`X-User-Role`), Daily view, Monthly Attendance & Summary breakdown, and All Records pagination.
- **Salary Setup**: Salary Components (`EARNING` / `DEDUCTION`, `FIXED` / `PERCENTAGE`), Salary Structures (attach/remove components with optional override), and Employee Salary Assignments with Revision History.
- **Payroll & Slips**: Generate Monthly Payroll, inspect line-item breakdown & audit logs, HR/Admin Recalculation, Salary Slip generation, Payment Status updates, and PDF Payslip download.

## Running Locally

1. Start the backend services (`EUREKA-SERVER` on `8761`, `EMPLOYEE-SERVICE` on `8083`, `ATTENDANCE-SERVICE` on `8085`, `SALARY-SERVICE` on `8084`, and `HRMSAPIGATEWAY` on `8082`).
2. Install dependencies and start the Vite dev server (proxies `/api/*` to `http://localhost:8082`):

```powershell
cd C:\Users\ASS\Desktop\microservices\hrms-frontend
npm install
npm run dev
```

3. Open `http://localhost:5173` in your browser.

## Build for Production

```powershell
npm run build
```

Optional environment variable if running without the Vite proxy:
```text
VITE_API_BASE_URL=http://localhost:8082
```
