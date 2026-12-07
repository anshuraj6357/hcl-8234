package salary.example.salary.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import salary.example.salary.entity.PayrollAuditLog;

import java.util.List;

public interface PayrollAuditLogRepository extends JpaRepository<PayrollAuditLog, Long> {

    List<PayrollAuditLog> findByPayrollRecordIdOrderByPerformedAtDesc(Long payrollRecordId);
}
