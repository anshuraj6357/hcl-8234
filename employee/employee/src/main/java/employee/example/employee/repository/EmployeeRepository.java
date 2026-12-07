package employee.example.employee.repository;

import employee.example.employee.entity.Employee;
import employee.example.employee.entity.EmployeeStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface EmployeeRepository extends JpaRepository<Employee, Long> {

    Optional<Employee> findByEmployeeCodeIgnoreCase(String employeeCode);

    Optional<Employee> findByEmailIgnoreCase(String email);

    boolean existsByEmployeeCodeIgnoreCase(String employeeCode);

    boolean existsByEmailIgnoreCase(String email);

    List<Employee> findByActiveTrue();

    Page<Employee> findByStatus(EmployeeStatus status, Pageable pageable);

    @Query("""
            SELECT e FROM Employee e
            LEFT JOIN e.department d
            LEFT JOIN e.designation g
            WHERE (:keyword IS NULL OR :keyword = '' OR
                   LOWER(e.employeeCode) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
                   LOWER(e.firstName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
                   LOWER(e.lastName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
                   LOWER(e.email) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
                   LOWER(COALESCE(d.name, '')) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
                   LOWER(COALESCE(g.title, '')) LIKE LOWER(CONCAT('%', :keyword, '%')))
              AND (:status IS NULL OR e.status = :status)
              AND (:departmentId IS NULL OR d.id = :departmentId)
              AND (:active IS NULL OR e.active = :active)
            """)
    Page<Employee> searchEmployees(
            @Param("keyword") String keyword,
            @Param("status") EmployeeStatus status,
            @Param("departmentId") Long departmentId,
            @Param("active") Boolean active,
            Pageable pageable);
}
