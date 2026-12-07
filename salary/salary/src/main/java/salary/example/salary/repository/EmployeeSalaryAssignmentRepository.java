package salary.example.salary.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import salary.example.salary.entity.EmployeeSalaryAssignment;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface EmployeeSalaryAssignmentRepository extends JpaRepository<EmployeeSalaryAssignment, Long> {

    List<EmployeeSalaryAssignment> findByEmployeeIdOrderByRevisionNumberDescEffectiveFromDesc(Long employeeId);

    Optional<EmployeeSalaryAssignment> findFirstByEmployeeIdAndActiveTrueOrderByEffectiveFromDesc(Long employeeId);

    @Query("""
            SELECT a FROM EmployeeSalaryAssignment a
            WHERE a.employeeId = :employeeId
              AND a.active = true
              AND a.effectiveFrom <= :asOfDate
              AND (a.effectiveTo IS NULL OR a.effectiveTo >= :asOfDate)
            ORDER BY a.effectiveFrom DESC
            """)
    List<EmployeeSalaryAssignment> findActiveForDate(
            @Param("employeeId") Long employeeId,
            @Param("asOfDate") LocalDate asOfDate);

    @Query("""
            SELECT COALESCE(MAX(a.revisionNumber), 0)
            FROM EmployeeSalaryAssignment a
            WHERE a.employeeId = :employeeId
            """)
    Integer findMaxRevisionNumber(@Param("employeeId") Long employeeId);
}
