package salary.example.salary.service;

import salary.example.salary.entity.PayrollAuditLog;
import salary.example.salary.entity.PayrollRecord;

import java.util.List;

public interface PayrollService {

    PayrollRecord generateMonthlyPayroll(
            Long employeeId, int year, int month, String processedBy, String remarks);

    PayrollRecord recalculatePayroll(Long payrollId, String userRole, String reason);

    PayrollRecord getPayrollById(Long id);

    List<PayrollRecord> getEmployeePayrollHistory(Long employeeId);

    List<PayrollRecord> getMonthlyPayroll(int year, int month);

    List<PayrollAuditLog> getAuditLogs(Long payrollId);
}
