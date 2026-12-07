package employee.example.employee.service.impl;

import employee.example.employee.entity.Department;
import employee.example.employee.entity.Designation;
import employee.example.employee.entity.Employee;
import employee.example.employee.entity.EmployeeStatus;
import employee.example.employee.entity.EmploymentType;
import employee.example.employee.exception.BadRequestException;
import employee.example.employee.exception.DuplicateResourceException;
import employee.example.employee.exception.ResourceNotFoundException;
import employee.example.employee.repository.DepartmentRepository;
import employee.example.employee.repository.DesignationRepository;
import employee.example.employee.repository.EmployeeRepository;
import employee.example.employee.service.EmployeeService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class EmployeeServiceImpl implements EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final DesignationRepository designationRepository;

    @Override
    public Employee createEmployee(Employee employee) {
        String code = employee.getEmployeeCode().trim().toUpperCase();
        String email = employee.getEmail().trim().toLowerCase();

        if (employeeRepository.existsByEmployeeCodeIgnoreCase(code)) {
            throw new DuplicateResourceException("Employee already exists with code: " + code);
        }
        if (employeeRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("Employee already exists with email: " + email);
        }

        validateDates(employee);
        employee.setEmployeeCode(code);
        employee.setEmail(email);
        employee.setFirstName(employee.getFirstName().trim());
        employee.setLastName(employee.getLastName().trim());
        employee.setPhone(employee.getPhone().trim());

        employee.setDepartment(resolveDepartment(employee.getDepartment()));
        employee.setDesignation(resolveDesignation(employee.getDesignation()));
        validateReportingManager(null, employee.getReportingManagerId());

        if (employee.getStatus() == null) {
            employee.setStatus(EmployeeStatus.ACTIVE);
        }
        if (employee.getEmploymentType() == null) {
            employee.setEmploymentType(EmploymentType.FULL_TIME);
        }
        employee.setActive(Employee.isOperationalStatus(employee.getStatus()));

        return employeeRepository.save(employee);
    }

    @Override
    public Employee updateEmployee(Long id, Employee employee) {
        Employee existing = getEmployeeById(id);

        String code = employee.getEmployeeCode().trim().toUpperCase();
        String email = employee.getEmail().trim().toLowerCase();

        employeeRepository.findByEmployeeCodeIgnoreCase(code).ifPresent(found -> {
            if (!found.getId().equals(id)) {
                throw new DuplicateResourceException("Employee code already exists: " + code);
            }
        });

        employeeRepository.findByEmailIgnoreCase(email).ifPresent(found -> {
            if (!found.getId().equals(id)) {
                throw new DuplicateResourceException("Employee email already exists: " + email);
            }
        });

        validateDates(employee);
        validateReportingManager(id, employee.getReportingManagerId());

        existing.setEmployeeCode(code);
        existing.setFirstName(employee.getFirstName().trim());
        existing.setLastName(employee.getLastName().trim());
        existing.setEmail(email);
        existing.setPhone(employee.getPhone().trim());
        existing.setAddress(employee.getAddress());
        existing.setCity(employee.getCity());
        existing.setState(employee.getState());
        existing.setPostalCode(employee.getPostalCode());
        existing.setCountry(employee.getCountry());
        existing.setEmergencyContactName(employee.getEmergencyContactName());
        existing.setEmergencyContactPhone(employee.getEmergencyContactPhone());
        existing.setDateOfBirth(employee.getDateOfBirth());
        existing.setJoiningDate(employee.getJoiningDate());
        existing.setExitDate(employee.getExitDate());
        existing.setWorkLocation(employee.getWorkLocation());
        existing.setReportingManagerId(employee.getReportingManagerId());

        if (employee.getDepartment() != null) {
            existing.setDepartment(resolveDepartment(employee.getDepartment()));
        }
        if (employee.getDesignation() != null) {
            existing.setDesignation(resolveDesignation(employee.getDesignation()));
        }
        if (employee.getEmploymentType() != null) {
            existing.setEmploymentType(employee.getEmploymentType());
        }
        if (employee.getStatus() != null) {
            existing.setStatus(employee.getStatus());
            existing.setActive(Employee.isOperationalStatus(employee.getStatus()));
        }
        if (employee.getActive() != null) {
            existing.setActive(employee.getActive());
        }

        return employeeRepository.save(existing);
    }

    @Override
    public void deleteEmployee(Long id) {
        Employee existing = getEmployeeById(id);
        employeeRepository.delete(existing);
    }

    @Override
    @Transactional(readOnly = true)
    public Employee getEmployeeById(Long id) {
        return employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found with ID: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public Employee getEmployeeByCode(String employeeCode) {
        return employeeRepository.findByEmployeeCodeIgnoreCase(employeeCode.trim())
                .orElseThrow(() -> new ResourceNotFoundException("Employee not found with code: " + employeeCode));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Employee> getAllEmployees(Pageable pageable) {
        return employeeRepository.findAll(pageable);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Employee> getAllEmployeesList() {
        return employeeRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public Page<Employee> searchEmployees(
            String keyword,
            EmployeeStatus status,
            Long departmentId,
            Boolean active,
            Pageable pageable) {
        String normalizedKeyword = keyword != null ? keyword.trim() : null;
        return employeeRepository.searchEmployees(normalizedKeyword, status, departmentId, active, pageable);
    }

    @Override
    public Employee updateEmployeeStatus(Long id, EmployeeStatus status) {
        if (status == null) {
            throw new BadRequestException("Employee status must not be null");
        }
        Employee existing = getEmployeeById(id);
        existing.setStatus(status);
        existing.setActive(Employee.isOperationalStatus(status));
        return employeeRepository.save(existing);
    }

    @Override
    public Employee activateEmployee(Long id) {
        Employee existing = getEmployeeById(id);
        existing.setActive(true);
        if (!Employee.isOperationalStatus(existing.getStatus())) {
            existing.setStatus(EmployeeStatus.ACTIVE);
        }
        return employeeRepository.save(existing);
    }

    @Override
    public Employee deactivateEmployee(Long id) {
        Employee existing = getEmployeeById(id);
        existing.setActive(false);
        if (Employee.isOperationalStatus(existing.getStatus())) {
            existing.setStatus(EmployeeStatus.INACTIVE);
        }
        return employeeRepository.save(existing);
    }

    private Department resolveDepartment(Department departmentRef) {
        if (departmentRef == null || departmentRef.getId() == null) {
            return null;
        }
        Department dept = departmentRepository.findById(departmentRef.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Department not found with ID: " + departmentRef.getId()));
        if (Boolean.FALSE.equals(dept.getActive())) {
            throw new BadRequestException("Department is inactive: " + dept.getCode());
        }
        return dept;
    }

    private Designation resolveDesignation(Designation designationRef) {
        if (designationRef == null || designationRef.getId() == null) {
            return null;
        }
        Designation desig = designationRepository.findById(designationRef.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Designation not found with ID: " + designationRef.getId()));
        if (Boolean.FALSE.equals(desig.getActive())) {
            throw new BadRequestException("Designation is inactive: " + desig.getCode());
        }
        return desig;
    }

    private void validateReportingManager(Long currentEmployeeId, Long managerId) {
        if (managerId == null) {
            return;
        }
        if (currentEmployeeId != null && currentEmployeeId.equals(managerId)) {
            throw new BadRequestException("Employee cannot be their own reporting manager");
        }
        if (!employeeRepository.existsById(managerId)) {
            throw new ResourceNotFoundException("Reporting manager not found with ID: " + managerId);
        }
    }

    private void validateDates(Employee employee) {
        if (employee.getExitDate() != null && employee.getJoiningDate() != null
                && employee.getExitDate().isBefore(employee.getJoiningDate())) {
            throw new BadRequestException("Exit date cannot be before joining date");
        }
        if (employee.getDateOfBirth() != null && employee.getJoiningDate() != null
                && !employee.getDateOfBirth().isBefore(employee.getJoiningDate())) {
            throw new BadRequestException("Date of birth must be before joining date");
        }
    }
}
