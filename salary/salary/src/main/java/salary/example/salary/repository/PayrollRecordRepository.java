package salary.example.salary.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import salary.example.salary.entity.PayrollRecord;

import java.util.List;
import java.util.Optional;

public interface PayrollRecordRepository extends JpaRepository<PayrollRecord, Long> {

    Optional<PayrollRecord> findByEmployeeIdAndPayrollYearAndPayrollMonth(
            Long employeeId, Integer payrollYear, Integer payrollMonth);

    boolean existsByEmployeeIdAndPayrollYearAndPayrollMonth(
            Long employeeId, Integer payrollYear, Integer payrollMonth);

    List<PayrollRecord> findByEmployeeIdOrderByPayrollYearDescPayrollMonthDesc(Long employeeId);

    List<PayrollRecord> findByPayrollYearAndPayrollMonthOrderByEmployeeIdAsc(
            Integer payrollYear, Integer payrollMonth);
}
