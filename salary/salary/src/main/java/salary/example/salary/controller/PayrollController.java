package salary.example.salary.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import salary.example.salary.entity.PayrollAuditLog;
import salary.example.salary.entity.PayrollRecord;
import salary.example.salary.service.PayrollService;

import java.util.List;

@RestController
@RequestMapping("/api/payroll")
@RequiredArgsConstructor
public class PayrollController {

    private final PayrollService payrollService;

    @PostMapping("/generate")
    public ResponseEntity<PayrollRecord> generate(
            @RequestParam Long employeeId,
            @RequestParam int year,
            @RequestParam int month,
            @RequestParam(required = false) String processedBy,
            @RequestParam(required = false) String remarks) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(payrollService.generateMonthlyPayroll(employeeId, year, month, processedBy, remarks));
    }

    @PostMapping("/{id}/recalculate")
    public ResponseEntity<PayrollRecord> recalculate(
            @PathVariable Long id,
            @RequestHeader(value = "X-User-Role", required = false) String userRole,
            @RequestParam(required = false) String reason) {
        return ResponseEntity.ok(payrollService.recalculatePayroll(id, userRole, reason));
    }

    @GetMapping("/{id}")
    public ResponseEntity<PayrollRecord> getById(@PathVariable Long id) {
        return ResponseEntity.ok(payrollService.getPayrollById(id));
    }

    @GetMapping("/employee/{employeeId}")
    public ResponseEntity<List<PayrollRecord>> getByEmployee(@PathVariable Long employeeId) {
        return ResponseEntity.ok(payrollService.getEmployeePayrollHistory(employeeId));
    }

    @GetMapping("/monthly")
    public ResponseEntity<List<PayrollRecord>> getMonthly(
            @RequestParam int year,
            @RequestParam int month) {
        return ResponseEntity.ok(payrollService.getMonthlyPayroll(year, month));
    }

    @GetMapping("/{id}/audit")
    public ResponseEntity<List<PayrollAuditLog>> getAuditLogs(@PathVariable Long id) {
        return ResponseEntity.ok(payrollService.getAuditLogs(id));
    }
}
