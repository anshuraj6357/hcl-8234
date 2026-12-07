package salary.example.salary.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import salary.example.salary.entity.SalarySlip;

import java.util.List;
import java.util.Optional;

public interface SalarySlipRepository extends JpaRepository<SalarySlip, Long> {

    Optional<SalarySlip> findByPayrollRecordId(Long payrollRecordId);

    boolean existsByPayrollRecordId(Long payrollRecordId);

    List<SalarySlip> findByEmployeeIdOrderByPayrollYearDescPayrollMonthDesc(Long employeeId);

    Optional<SalarySlip> findByEmployeeIdAndPayrollYearAndPayrollMonth(
            Long employeeId, Integer payrollYear, Integer payrollMonth);
}
