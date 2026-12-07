package employee.example.employee.service;

import employee.example.employee.entity.Department;

import java.util.List;

public interface DepartmentService {

    Department createDepartment(Department department);

    Department updateDepartment(Long id, Department department);

    Department getDepartmentById(Long id);

    List<Department> getAllDepartments();

    List<Department> getActiveDepartments();

    void deleteDepartment(Long id);
}
