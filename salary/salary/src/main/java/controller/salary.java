package controller;

import com.hrms.salary.entity.SalaryComponentModel;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import service.salaryComponentService;

import java.util.List;

@RestController
@RequestMapping("/api/salary-components")
@RequiredArgsConstructor
public class salary {

    private final salaryComponentService salaryComponentService;

    // CREATE
    @PostMapping
    public ResponseEntity<SalaryComponentModel> createSalaryComponent(
            @RequestBody SalaryComponentModel salaryComponent) {

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(salaryComponentService
                        .createSalaryComponent(salaryComponent));
    }

    // GET ALL
    @GetMapping
    public ResponseEntity<List<SalaryComponentModel>> getAll() {

        return ResponseEntity.ok(
                salaryComponentService.getAllSalaryComponents());
    }

    // GET BY ID
    @GetMapping("/{id}")
    public ResponseEntity<SalaryComponentModel> getById(
            @PathVariable Long id) {

        return ResponseEntity.ok(
                salaryComponentService.getSalaryComponentById(id));
    }

    // UPDATE
    @PutMapping("/{id}")
    public ResponseEntity<SalaryComponentModel> update(
            @PathVariable Long id,
            @RequestBody SalaryComponentModel salaryComponent) {

        return ResponseEntity.ok(
                salaryComponentService.updateSalaryComponent(
                        id, salaryComponent));
    }

    // DELETE
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(
            @PathVariable Long id) {

        salaryComponentService.deleteSalaryComponent(id);

        return ResponseEntity.noContent().build();
    }

    // FILTER BY TYPE
    @GetMapping("/type/{type}")
    public ResponseEntity<List<SalaryComponentModel>> getByType(
            @PathVariable String type) {

        return ResponseEntity.ok(
                salaryComponentService.getComponentsByType(type));
    }

    // ACTIVE COMPONENTS
    @GetMapping("/active")
    public ResponseEntity<List<SalaryComponentModel>> getActive() {

        return ResponseEntity.ok(
                salaryComponentService.getActiveComponents());
    }

    @PatchMapping("/{id}/activate")
    public ResponseEntity<SalaryComponentModel> activate(@PathVariable Long id) {
        return ResponseEntity.ok(salaryComponentService.activateComponent(id));
    }

    @PatchMapping("/{id}/deactivate")
    public ResponseEntity<SalaryComponentModel> deactivate(@PathVariable Long id) {
        return ResponseEntity.ok(salaryComponentService.deactivateComponent(id));
    }
}
