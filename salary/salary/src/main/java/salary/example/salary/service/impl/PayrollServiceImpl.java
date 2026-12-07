package salary.example.salary.service.impl;

import com.hrms.salary.entity.SalaryComponentModel;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import salary.example.salary.client.AttendanceClient;
import salary.example.salary.client.AttendanceSummaryInfo;
import salary.example.salary.client.EmployeeClient;
import salary.example.salary.client.EmployeeInfo;
import salary.example.salary.config.PayrollProperties;
import salary.example.salary.entity.*;
import salary.example.salary.exception.BadRequestException;
import salary.example.salary.exception.DuplicateResourceException;
import salary.example.salary.exception.ForbiddenException;
import salary.example.salary.exception.ResourceNotFoundException;
import salary.example.salary.repository.EmployeeSalaryAssignmentRepository;
import salary.example.salary.repository.PayrollAuditLogRepository;
import salary.example.salary.repository.PayrollRecordRepository;
import salary.example.salary.service.PayrollService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.List;
import java.util.Set;

/**
 * Computes monthly payroll using BigDecimal arithmetic only.
 * Rules:
 * 1. Percentage-based BASIC component is computed as % of EmployeeSalaryAssignment.baseSalary.
 * 2. Other percentage-based components (e.g., HRA, PF) are computed as % of calculated BASIC
 *    (or baseSalary if no BASIC component is attached).
 * 3. Per-day gross rate = baseGrossSalary / divisorDays, where divisorDays is either actual month
 *    days (CALENDAR_DAYS) or fixedMonthDays (FIXED_30_DAYS).
 * 4. Unpaid leave deduction = perDayGross * unpaidLeaves (when enabled).
 * 5. Half-day deduction = perDayGross * halfDays * (1 - halfDayWeight).
 * 6. Absent deduction = perDayGross * absentDays (when enabled).
 */
@Service
@RequiredArgsConstructor
@Transactional
public class PayrollServiceImpl implements PayrollService {

    private static final Set<String> AUTHORIZED_ROLES = Set.of("HR", "ADMIN");
    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private final PayrollRecordRepository payrollRepository;
    private final PayrollAuditLogRepository auditLogRepository;
    private final EmployeeSalaryAssignmentRepository assignmentRepository;
    private final EmployeeClient employeeClient;
    private final AttendanceClient attendanceClient;
    private final PayrollProperties properties;

    @Override
    public PayrollRecord generateMonthlyPayroll(
            Long employeeId, int year, int month, String processedBy, String remarks) {
        validatePeriod(year, month);
        if (employeeId == null) {
            throw new BadRequestException("Employee ID is required");
        }
        if (payrollRepository.existsByEmployeeIdAndPayrollYearAndPayrollMonth(employeeId, year, month)) {
            throw new DuplicateResourceException(
                    "Payroll already processed for employee " + employeeId + " for " + year + "-" + month);
        }

        EmployeeInfo employee = employeeClient.getAndValidateEmployee(employeeId, true);
        EmployeeSalaryAssignment assignment = resolveAssignmentForPeriod(employeeId, year, month);
        AttendanceSummaryInfo attendance = attendanceClient.getMonthlySummary(employeeId, year, month);

        PayrollRecord record = new PayrollRecord();
        record.setEmployeeId(employeeId);
        record.setPayrollYear(year);
        record.setPayrollMonth(month);
        record.setStatus(PayrollStatus.PROCESSED);
        record.setVersion(1);
        record.setProcessedBy(processedBy != null && !processedBy.isBlank() ? processedBy : "SYSTEM");
        record.setRemarks(remarks);

        populateCalculatedPayroll(record, employee, assignment, attendance, year, month);
        PayrollRecord saved = payrollRepository.save(record);

        recordAudit(saved.getId(), "GENERATED", null, saved.getNetSalary(),
                saved.getProcessedBy(), remarks != null ? remarks : "Initial monthly payroll run");

        return saved;
    }

    @Override
    public PayrollRecord recalculatePayroll(Long payrollId, String userRole, String reason) {
        requireHrOrAdmin(userRole);

        PayrollRecord existing = getPayrollById(payrollId);
        if (existing.getStatus() == PayrollStatus.PAID) {
            throw new BadRequestException("Paid payroll cannot be recalculated");
        }
        if (existing.getStatus() == PayrollStatus.CANCELLED) {
            throw new BadRequestException("Cancelled payroll cannot be recalculated");
        }

        BigDecimal previousNet = existing.getNetSalary();
        EmployeeInfo employee = employeeClient.getAndValidateEmployee(existing.getEmployeeId(), false);
        EmployeeSalaryAssignment assignment = resolveAssignmentForPeriod(
                existing.getEmployeeId(), existing.getPayrollYear(), existing.getPayrollMonth());
        AttendanceSummaryInfo attendance = attendanceClient.getMonthlySummary(
                existing.getEmployeeId(), existing.getPayrollYear(), existing.getPayrollMonth());

        existing.getLineItems().clear();
        populateCalculatedPayroll(
                existing, employee, assignment, attendance,
                existing.getPayrollYear(), existing.getPayrollMonth());
        existing.setStatus(PayrollStatus.RECALCULATED);
        existing.setVersion(existing.getVersion() + 1);
        existing.setProcessedBy(userRole.trim().toUpperCase());
        if (reason != null && !reason.isBlank()) {
            existing.setRemarks(reason);
        }

        PayrollRecord saved = payrollRepository.save(existing);
        recordAudit(saved.getId(), "RECALCULATED", previousNet, saved.getNetSalary(),
                userRole.trim().toUpperCase(),
                reason != null && !reason.isBlank() ? reason : "Authorized payroll correction");

        return saved;
    }

    @Override
    @Transactional(readOnly = true)
    public PayrollRecord getPayrollById(Long id) {
        return payrollRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Payroll record not found with ID: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<PayrollRecord> getEmployeePayrollHistory(Long employeeId) {
        return payrollRepository.findByEmployeeIdOrderByPayrollYearDescPayrollMonthDesc(employeeId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PayrollRecord> getMonthlyPayroll(int year, int month) {
        validatePeriod(year, month);
        return payrollRepository.findByPayrollYearAndPayrollMonthOrderByEmployeeIdAsc(year, month);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PayrollAuditLog> getAuditLogs(Long payrollId) {
        getPayrollById(payrollId);
        return auditLogRepository.findByPayrollRecordIdOrderByPerformedAtDesc(payrollId);
    }

    private void populateCalculatedPayroll(
            PayrollRecord record,
            EmployeeInfo employee,
            EmployeeSalaryAssignment assignment,
            AttendanceSummaryInfo attendance,
            int year,
            int month) {

        SalaryStructure structure = assignment.getSalaryStructure();
        if (structure == null || structure.getComponents() == null || structure.getComponents().isEmpty()) {
            throw new BadRequestException("Assigned salary structure has no components");
        }

        String fullName = ((employee.getFirstName() != null ? employee.getFirstName() : "") + " "
                + (employee.getLastName() != null ? employee.getLastName() : "")).trim();
        record.setEmployeeCode(employee.getEmployeeCode());
        record.setEmployeeName(fullName);
        record.setAssignmentId(assignment.getId());
        record.setStructureName(structure.getName());

        BigDecimal baseSalary = assignment.getBaseSalary();
        BigDecimal basicAmount = resolveBasicAmount(structure, baseSalary);

        BigDecimal baseGrossSalary = BigDecimal.ZERO;
        BigDecimal componentDeductions = BigDecimal.ZERO;

        for (SalaryStructureComponent ssc : structure.getComponents()) {
            SalaryComponentModel comp = ssc.getSalaryComponent();
            if (Boolean.FALSE.equals(comp.getActive())) {
                continue;
            }
            BigDecimal value = ssc.getOverrideValue() != null
                    ? ssc.getOverrideValue()
                    : comp.getSalaryComponent_Value();

            validateComponentValue(comp.getSalaryComponent_Code(), comp.getSalaryComponent_CalculationType(), value);

            BigDecimal amount;
            if ("FIXED".equalsIgnoreCase(comp.getSalaryComponent_CalculationType())) {
                amount = value.setScale(2, RoundingMode.HALF_UP);
            } else {
                BigDecimal baseForPct = "BASIC".equalsIgnoreCase(comp.getSalaryComponent_Code())
                        ? baseSalary
                        : basicAmount;
                amount = baseForPct.multiply(value).divide(HUNDRED, 2, RoundingMode.HALF_UP);
            }

            PayrollLineItem lineItem = new PayrollLineItem();
            lineItem.setPayrollRecord(record);
            lineItem.setComponentCode(comp.getSalaryComponent_Code());
            lineItem.setComponentName(comp.getSalaryComponent_Name());
            lineItem.setComponentType(comp.getSalaryComponent_Type().toUpperCase());
            lineItem.setCalculationType(comp.getSalaryComponent_CalculationType().toUpperCase());
            lineItem.setConfiguredValue(value.setScale(2, RoundingMode.HALF_UP));
            lineItem.setCalculatedAmount(amount);
            record.getLineItems().add(lineItem);

            if ("EARNING".equalsIgnoreCase(comp.getSalaryComponent_Type())) {
                baseGrossSalary = baseGrossSalary.add(amount);
            } else {
                componentDeductions = componentDeductions.add(amount);
            }
        }

        if (baseGrossSalary.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BadRequestException("Salary structure must produce positive gross earnings");
        }

        YearMonth ym = YearMonth.of(year, month);
        int daysInMonth = attendance.getTotalDaysInMonth() > 0
                ? attendance.getTotalDaysInMonth()
                : ym.lengthOfMonth();
        int divisorDays = "FIXED_30_DAYS".equalsIgnoreCase(properties.getProrationBasis())
                ? Math.max(properties.getFixedMonthDays(), 1)
                : daysInMonth;

        BigDecimal perDayGross = baseGrossSalary.divide(
                BigDecimal.valueOf(divisorDays), 6, RoundingMode.HALF_UP);

        BigDecimal unpaidLeaveDeduction = properties.isUnpaidLeaveDeductionEnabled()
                ? perDayGross.multiply(BigDecimal.valueOf(Math.max(attendance.getUnpaidLeaves(), 0)))
                .setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        BigDecimal halfDayDeductionFactor = BigDecimal.ONE.subtract(properties.getHalfDayWeight())
                .max(BigDecimal.ZERO);
        BigDecimal halfDayDeduction = perDayGross
                .multiply(BigDecimal.valueOf(Math.max(attendance.getHalfDays(), 0)))
                .multiply(halfDayDeductionFactor)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal absentDeduction = properties.isAbsentDeductionEnabled()
                ? perDayGross.multiply(BigDecimal.valueOf(Math.max(attendance.getAbsentDays(), 0)))
                .setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        BigDecimal attendanceDeductions = unpaidLeaveDeduction
                .add(halfDayDeduction)
                .add(absentDeduction);
        BigDecimal proratedGross = baseGrossSalary.subtract(attendanceDeductions)
                .max(BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);

        BigDecimal totalDeductions = componentDeductions
                .add(attendanceDeductions)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal netSalary = baseGrossSalary.subtract(totalDeductions)
                .max(BigDecimal.ZERO)
                .setScale(2, RoundingMode.HALF_UP);

        record.setTotalDaysInMonth(daysInMonth);
        record.setPresentDays(attendance.getPresentDays());
        record.setAbsentDays(attendance.getAbsentDays());
        record.setHalfDays(attendance.getHalfDays());
        record.setPaidLeaves(attendance.getPaidLeaves());
        record.setUnpaidLeaves(attendance.getUnpaidLeaves());
        record.setHolidays(attendance.getHolidays());
        record.setWeekOffs(attendance.getWeekOffs());
        record.setPayableDays(attendance.getPayableDays() != null
                ? attendance.getPayableDays().setScale(2, RoundingMode.HALF_UP)
                : BigDecimal.ZERO);
        record.setBaseGrossSalary(baseGrossSalary.setScale(2, RoundingMode.HALF_UP));
        record.setProratedGrossSalary(proratedGross);
        record.setUnpaidLeaveDeduction(unpaidLeaveDeduction);
        record.setHalfDayDeduction(halfDayDeduction);
        record.setAbsentDeduction(absentDeduction);
        record.setComponentDeductions(componentDeductions.setScale(2, RoundingMode.HALF_UP));
        record.setTotalDeductions(totalDeductions);
        record.setNetSalary(netSalary);
    }

    private BigDecimal resolveBasicAmount(SalaryStructure structure, BigDecimal baseSalary) {
        for (SalaryStructureComponent ssc : structure.getComponents()) {
            SalaryComponentModel comp = ssc.getSalaryComponent();
            if ("BASIC".equalsIgnoreCase(comp.getSalaryComponent_Code()) && Boolean.TRUE.equals(comp.getActive())) {
                BigDecimal val = ssc.getOverrideValue() != null
                        ? ssc.getOverrideValue()
                        : comp.getSalaryComponent_Value();
                if ("FIXED".equalsIgnoreCase(comp.getSalaryComponent_CalculationType())) {
                    return val.setScale(2, RoundingMode.HALF_UP);
                }
                return baseSalary.multiply(val).divide(HUNDRED, 2, RoundingMode.HALF_UP);
            }
        }
        return baseSalary.setScale(2, RoundingMode.HALF_UP);
    }

    private EmployeeSalaryAssignment resolveAssignmentForPeriod(Long employeeId, int year, int month) {
        YearMonth ym = YearMonth.of(year, month);
        List<EmployeeSalaryAssignment> matching = assignmentRepository.findActiveForDate(employeeId, ym.atEndOfMonth());
        if (!matching.isEmpty()) {
            return matching.getFirst();
        }
        return assignmentRepository.findFirstByEmployeeIdAndActiveTrueOrderByEffectiveFromDesc(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No active salary assignment found for employee ID: " + employeeId));
    }

    private void validateComponentValue(String code, String calcType, BigDecimal value) {
        if (value == null || value.signum() < 0) {
            throw new BadRequestException("Component value cannot be negative for " + code);
        }
        if ("PERCENTAGE".equalsIgnoreCase(calcType) && value.compareTo(HUNDRED) > 0) {
            throw new BadRequestException("Percentage cannot exceed 100 for " + code);
        }
    }

    private void validatePeriod(int year, int month) {
        if (year < 2000 || year > 2100 || month < 1 || month > 12) {
            throw new BadRequestException("Invalid payroll period: " + year + "-" + month);
        }
    }

    private void requireHrOrAdmin(String userRole) {
        if (userRole == null || !AUTHORIZED_ROLES.contains(userRole.trim().toUpperCase())) {
            throw new ForbiddenException("Payroll correction requires HR or ADMIN role in X-User-Role header");
        }
    }

    private void recordAudit(
            Long payrollRecordId,
            String action,
            BigDecimal prevNet,
            BigDecimal newNet,
            String performedBy,
            String reason) {
        PayrollAuditLog log = new PayrollAuditLog();
        log.setPayrollRecordId(payrollRecordId);
        log.setAction(action);
        log.setPreviousNetSalary(prevNet);
        log.setNewNetSalary(newNet);
        log.setPerformedBy(performedBy);
        log.setReason(reason);
        auditLogRepository.save(log);
    }
}
