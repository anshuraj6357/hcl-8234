package salary.example.salary.service;

import salary.example.salary.entity.EmployeeSalaryAssignment;

import java.util.List;

public interface EmployeeSalaryAssignmentService {

    EmployeeSalaryAssignment assignSalaryStructure(EmployeeSalaryAssignment assignment);

    EmployeeSalaryAssignment updateAssignment(Long id, EmployeeSalaryAssignment assignment);

    EmployeeSalaryAssignment getAssignmentById(Long id);

    EmployeeSalaryAssignment getActiveAssignmentForEmployee(Long employeeId);

    List<EmployeeSalaryAssignment> getRevisionHistory(Long employeeId);
}
