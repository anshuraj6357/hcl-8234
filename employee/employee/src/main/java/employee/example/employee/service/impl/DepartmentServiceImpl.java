package employee.example.employee.service.impl;

import employee.example.employee.entity.Department;
import employee.example.employee.exception.DuplicateResourceException;
import employee.example.employee.exception.ResourceNotFoundException;
import employee.example.employee.repository.DepartmentRepository;
import employee.example.employee.service.DepartmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class DepartmentServiceImpl implements DepartmentService {

    private final DepartmentRepository departmentRepository;

    @Override
    public Department createDepartment(Department department) {
        String code = department.getCode().trim().toUpperCase();
        if (departmentRepository.existsByCodeIgnoreCase(code)) {
            throw new DuplicateResourceException("Department already exists with code: " + code);
        }
        department.setCode(code);
        department.setName(department.getName().trim());
        if (department.getActive() == null) {
            department.setActive(true);
        }
        return departmentRepository.save(department);
    }

    @Override
    public Department updateDepartment(Long id, Department department) {
        Department existing = getDepartmentById(id);
        String code = department.getCode().trim().toUpperCase();
        departmentRepository.findByCodeIgnoreCase(code).ifPresent(found -> {
            if (!found.getId().equals(id)) {
                throw new DuplicateResourceException("Department code already exists: " + code);
            }
        });
        existing.setCode(code);
        existing.setName(department.getName().trim());
        existing.setDescription(department.getDescription());
        if (department.getActive() != null) {
            existing.setActive(department.getActive());
        }
        return departmentRepository.save(existing);
    }

    @Override
    @Transactional(readOnly = true)
    public Department getDepartmentById(Long id) {
        return departmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Department not found with ID: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Department> getAllDepartments() {
        return departmentRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Department> getActiveDepartments() {
        return departmentRepository.findByActiveTrue();
    }

    @Override
    public void deleteDepartment(Long id) {
        Department existing = getDepartmentById(id);
        departmentRepository.delete(existing);
    }
}
