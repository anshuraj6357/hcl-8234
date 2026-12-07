# HRMS Microservices Platform

A complete Spring Boot Microservices Human Resource Management System (HRMS) with Service Discovery, API Gateway, Employee Management, Attendance Tracking, and Payroll / Salary Slip Processing.

## Architecture

```text
Client
  |
  v
HRMS API Gateway (HRMSAPIGATEWAY : 8082)
  |
  |---- /api/employees/**, /api/departments/**, /api/designations/** ---> EMPLOYEE-SERVICE (:8083) -> MySQL (employeedb)
  |
  |---- /api/attendance/** ---------------------------------------------> ATTENDANCE-SERVICE (:8085) -> MySQL (attendancedb)
  |                                                                         \-- Eureka RestClient --> EMPLOYEE-SERVICE
  |
  |---- /api/salaries/**, /api/salary-components/**,
        /api/salary-structures/**, /api/employee-salaries/**,
        /api/payroll/**, /api/salary-slips/** --------------------------> SALARY-SERVICE (:8084) -> MySQL (salarydb)
                                                                            |-- Eureka RestClient --> EMPLOYEE-SERVICE
                                                                            \-- Eureka RestClient --> ATTENDANCE-SERVICE
  v
Eureka Service Discovery (EUREKA-SERVER : 8761)
```

## Prerequisites & Versions

- **Java**: JDK 21+ (tested with Oracle JDK 24 targeting Java 21)
- **Build Tool**: Maven 3.9+ / Maven Wrapper (`mvnw.cmd`)
- **Spring Boot**: `4.2.0`
- **Spring Cloud**: `2026.0.0`
- **Database**: MySQL 8.0+

## Service Ports & Databases

| Service | Folder | Application Name | Port | Database |
| :--- | :--- | :--- | :--- | :--- |
| Eureka Server | `eurekaServer/eurekaServer` | `EUREKA-SERVER` | `8761` | None |
| API Gateway | `hrmsApiGateway/hrmsApiGateway` | `HRMSAPIGATEWAY` | `8082` | None |
| Employee Service | `employee/employee` | `EMPLOYEE-SERVICE` | `8083` | `employeedb` |
| Salary Service | `salary/salary` | `SALARY-SERVICE` | `8084` | `salarydb` |
| Attendance Service | `attenadance/attenadance` | `ATTENDANCE-SERVICE` | `8085` | `attendancedb` |

## Database Setup

Ensure MySQL 8.0 is running on `localhost:3306` and the three separate databases exist:

```sql
CREATE DATABASE IF NOT EXISTS employeedb;
CREATE DATABASE IF NOT EXISTS attendancedb;
CREATE DATABASE IF NOT EXISTS salarydb;
```

Hibernate (`spring.jpa.hibernate.ddl-auto=update`) manages schema creation/updates per service.

## Environment Variables

Database credentials are never hardcoded in `application.properties`. Set these environment variables before starting `employee`, `attenadance`, and `salary`:

| Variable | Default | Description |
| :--- | :--- | :--- |
| `DB_HOST` | `localhost` | MySQL host |
| `DB_PORT` | `3306` | MySQL port |
| `DB_USERNAME` | `root` | MySQL username |
| `DB_PASSWORD` | *(required)* | MySQL password |
| `EUREKA_URL` | `http://localhost:8761/eureka/` | Eureka Server registration URL |
| `CORS_ALLOWED_ORIGINS` | `*` | Allowed CORS origins on API Gateway |

PowerShell example:
```powershell
$env:DB_USERNAME = "root"
$env:DB_PASSWORD = "<your-mysql-password>"
```

## Build & Test Commands

Run from each service directory (or pass `-f <service>/pom.xml`):

```powershell
# Compile & run unit/integration tests for each service
mvn -f eurekaServer/eurekaServer/pom.xml test
mvn -f hrmsApiGateway/hrmsApiGateway/pom.xml test
mvn -f employee/employee/pom.xml test
mvn -f attenadance/attenadance/pom.xml test
mvn -f salary/salary/pom.xml test
```

## Startup Order

1. Start **MySQL** on port `3306`.
2. Start **Eureka Server** (`8761`):
   ```powershell
   mvn -f eurekaServer/eurekaServer/pom.xml spring-boot:run
   ```
3. Start **Employee Service** (`8083`):
   ```powershell
   mvn -f employee/employee/pom.xml spring-boot:run
   ```
4. Start **Attendance Service** (`8085`):
   ```powershell
   mvn -f attenadance/attenadance/pom.xml spring-boot:run
   ```
5. Start **Salary Service** (`8084`):
   ```powershell
   mvn -f salary/salary/pom.xml spring-boot:run
   ```
6. Start **HRMS API Gateway** (`8082`):
   ```powershell
   mvn -f hrmsApiGateway/hrmsApiGateway/pom.xml spring-boot:run
   ```

- **Eureka Dashboard**: `http://localhost:8761`
- **API Gateway Base URL**: `http://localhost:8082`
- **React Frontend (`hrms-frontend`)**: `http://localhost:5173` (`cd hrms-frontend; npm install; npm run dev`)

## Configurable Business Rules

### Attendance Rules (`attenadance/attenadance/src/main/resources/application.properties`)
- `attendance.rules.office-start-time=09:30`
- `attendance.rules.office-end-time=18:30`
- `attendance.rules.grace-minutes=15`
- `attendance.rules.standard-working-hours=8.0`
- `attendance.rules.half-day-threshold-hours=4.0`

### Payroll Rules (`salary/salary/src/main/resources/application.properties`)
- `salary.rules.proration-basis=CALENDAR_DAYS` (`CALENDAR_DAYS` or `FIXED_30_DAYS`)
- `salary.rules.fixed-month-days=30`
- `salary.rules.half-day-weight=0.50`
- `salary.rules.unpaid-leave-deduction-enabled=true`
- `salary.rules.absent-deduction-enabled=true`
- Percentage `BASIC` is computed from `EmployeeSalaryAssignment.baseSalary`; other `PERCENTAGE` components are computed from `BASIC` (or `baseSalary` if `BASIC` is absent). All money calculations use `BigDecimal`.

## Role Header for Protected Operations

Currently, full Spring Security / JWT authentication is not enabled; see [SECURITY_PLAN.md](SECURITY_PLAN.md) for the production security roadmap. HR/Admin-restricted endpoints require the request header:

```text
X-User-Role: HR   (or ADMIN)
```

Protected endpoints:
- `POST /api/attendance/manual`
- `DELETE /api/attendance/{id}`
- `POST /api/payroll/{id}/recalculate`
- `PATCH /api/salary-slips/{id}/payment-status`

## API Endpoints (via API Gateway `http://localhost:8082`)

### Employee Service (`/api/employees`, `/api/departments`, `/api/designations`)
- `POST /api/departments`, `GET /api/departments`, `GET /api/departments/{id}`, `PUT /api/departments/{id}`, `DELETE /api/departments/{id}`
- `POST /api/designations`, `GET /api/designations`, `GET /api/designations/{id}`, `PUT /api/designations/{id}`, `DELETE /api/designations/{id}`
- `POST /api/employees` — Create employee
- `PUT /api/employees/{id}` — Update employee
- `DELETE /api/employees/{id}` — Delete employee
- `GET /api/employees/{id}` — Get employee by ID
- `GET /api/employees/code/{employeeCode}` — Get employee by code
- `GET /api/employees?page=0&size=20&sortBy=id&sortDir=asc` — Paginated list
- `GET /api/employees/search?keyword=...&status=...&departmentId=...&active=...` — Search & filter
- `PATCH /api/employees/{id}/status?status=ACTIVE` — Update status (`ACTIVE`, `INACTIVE`, `PROBATION`, `ON_LEAVE`, `RESIGNED`, `TERMINATED`)
- `PATCH /api/employees/{id}/activate` | `PATCH /api/employees/{id}/deactivate`

### Attendance Service (`/api/attendance`)
- `POST /api/attendance/check-in` — Employee check-in (computes late arrival)
- `POST /api/attendance/check-out` — Employee check-out (computes working hours & half-day threshold)
- `POST /api/attendance/manual` *(Header: `X-User-Role: HR|ADMIN`)* — Manual attendance marking
- `PUT /api/attendance/{id}` — Update attendance record
- `GET /api/attendance/{id}` | `GET /api/attendance?page=0&size=20`
- `GET /api/attendance/employee/{employeeId}` | `GET /api/attendance/employee/{employeeId}/range?startDate=...&endDate=...`
- `GET /api/attendance/daily?date=2026-12-06`
- `GET /api/attendance/monthly?year=2026&month=12&employeeId=1`
- `GET /api/attendance/summary/{employeeId}?year=2026&month=12`
- `DELETE /api/attendance/{id}` *(Header: `X-User-Role: HR|ADMIN`)*

### Salary Service (`/api/salary-components`, `/api/salary-structures`, `/api/employee-salaries`, `/api/payroll`, `/api/salary-slips`)
- **Components**: `POST /api/salary-components`, `GET /api/salary-components`, `GET /api/salary-components/{id}`, `PUT /api/salary-components/{id}`, `DELETE /api/salary-components/{id}`, `GET /api/salary-components/type/{EARNING|DEDUCTION}`, `GET /api/salary-components/active`, `PATCH /api/salary-components/{id}/activate`, `PATCH /api/salary-components/{id}/deactivate`
- **Structures**: `POST /api/salary-structures`, `PUT /api/salary-structures/{id}`, `GET /api/salary-structures/{id}`, `GET /api/salary-structures`, `GET /api/salary-structures/active`, `POST /api/salary-structures/{id}/components`, `DELETE /api/salary-structures/{id}/components/{componentId}`, `PATCH /api/salary-structures/{id}/activate`, `PATCH /api/salary-structures/{id}/deactivate`
- **Assignments**: `POST /api/employee-salaries` (also `/api/salaries`), `PUT /api/employee-salaries/{id}`, `GET /api/employee-salaries/{id}`, `GET /api/employee-salaries/employee/{employeeId}`, `GET /api/employee-salaries/employee/{employeeId}/history`
- **Payroll**: `POST /api/payroll/generate?employeeId=1&year=2026&month=12`, `POST /api/payroll/{id}/recalculate` *(Header: `X-User-Role: HR|ADMIN`)*, `GET /api/payroll/{id}`, `GET /api/payroll/employee/{employeeId}`, `GET /api/payroll/monthly?year=2026&month=12`, `GET /api/payroll/{id}/audit`
- **Salary Slips**: `POST /api/salary-slips/generate/{payrollRecordId}`, `GET /api/salary-slips/{id}`, `GET /api/salary-slips/employee/{employeeId}`, `GET /api/salary-slips/employee/{employeeId}/monthly?year=2026&month=12`, `PATCH /api/salary-slips/{id}/payment-status` *(Header: `X-User-Role: HR|ADMIN`)*, `GET /api/salary-slips/{id}/pdf`

## Postman / Curl Testing Examples (via Gateway `http://localhost:8082`)

```bash
# 1. Create Department & Employee
curl -X POST http://localhost:8082/api/departments \
  -H "Content-Type: application/json" \
  -d '{"code":"ENG","name":"Engineering"}'

curl -X POST http://localhost:8082/api/employees \
  -H "Content-Type: application/json" \
  -d '{"employeeCode":"EMP001","firstName":"Aarav","lastName":"Sharma","email":"aarav@company.com","phone":"9876543210","joiningDate":"2025-01-15","department":{"id":1}}'

# 2. Check-in & Check-out
curl -X POST http://localhost:8082/api/attendance/check-in \
  -H "Content-Type: application/json" \
  -d '{"employeeId":1,"attendanceDate":"2026-12-01","checkInTime":"2026-12-01T09:30:00"}'

curl -X POST http://localhost:8082/api/attendance/check-out \
  -H "Content-Type: application/json" \
  -d '{"employeeId":1,"attendanceDate":"2026-12-01","checkOutTime":"2026-12-01T18:30:00"}'

# 3. Create Salary Component, Structure, Assignment, Payroll & PDF Slip
curl -X POST http://localhost:8082/api/salary-components \
  -H "Content-Type: application/json" \
  -d '{"salaryComponent_Code":"BASIC","salaryComponent_Name":"Basic Pay","salaryComponent_Type":"EARNING","salaryComponent_CalculationType":"PERCENTAGE","salaryComponent_Value":50}'

curl -X POST "http://localhost:8082/api/payroll/generate?employeeId=1&year=2026&month=12"
curl -X POST http://localhost:8082/api/salary-slips/generate/1
curl -o slip.pdf http://localhost:8082/api/salary-slips/1/pdf
```
