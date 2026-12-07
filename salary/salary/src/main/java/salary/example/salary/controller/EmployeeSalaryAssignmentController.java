package salary.example.salary.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import salary.example.salary.entity.EmployeeSalaryAssignment;
import salary.example.salary.service.EmployeeSalaryAssignmentService;

import java.util.List;

@RestController
@RequestMapping({"/api/employee-salaries", "/api/salaries"})
@RequiredArgsConstructor
public class EmployeeSalaryAssignmentController {

    private final EmployeeSalaryAssignmentService assignmentService;

    @PostMapping
    public ResponseEntity<EmployeeSalaryAssignment> assign(
            @Valid @RequestBody EmployeeSalaryAssignment assignment) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(assignmentService.assignSalaryStructure(assignment));
    }

    @PutMapping("/{id}")
    public ResponseEntity<EmployeeSalaryAssignment> update(
            @PathVariable Long id,
            @RequestBody EmployeeSalaryAssignment assignment) {
        return ResponseEntity.ok(assignmentService.updateAssignment(id, assignment));
    }

    @GetMapping("/{id}")
    public ResponseEntity<EmployeeSalaryAssignment> getById(@PathVariable Long id) {
        return ResponseEntity.ok(assignmentService.getAssignmentById(id));
    }

    @GetMapping("/employee/{employeeId}")
    public ResponseEntity<EmployeeSalaryAssignment> getActiveByEmployee(@PathVariable Long employeeId) {
        return ResponseEntity.ok(assignmentService.getActiveAssignmentForEmployee(employeeId));
    }

    @GetMapping("/employee/{employeeId}/history")
    public ResponseEntity<List<EmployeeSalaryAssignment>> getHistory(@PathVariable Long employeeId) {
        return ResponseEntity.ok(assignmentService.getRevisionHistory(employeeId));
    }
}
