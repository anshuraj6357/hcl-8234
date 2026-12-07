package employee.example.employee.service;

import employee.example.employee.entity.Employee;
import employee.example.employee.entity.EmployeeStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface EmployeeService {

    Employee createEmployee(Employee employee);

    Employee updateEmployee(Long id, Employee employee);

    void deleteEmployee(Long id);

    Employee getEmployeeById(Long id);

    Employee getEmployeeByCode(String employeeCode);

    Page<Employee> getAllEmployees(Pageable pageable);

    List<Employee> getAllEmployeesList();

    Page<Employee> searchEmployees(
            String keyword,
            EmployeeStatus status,
            Long departmentId,
            Boolean active,
            Pageable pageable);

    Employee updateEmployeeStatus(Long id, EmployeeStatus status);

    Employee activateEmployee(Long id);

    Employee deactivateEmployee(Long id);
}
