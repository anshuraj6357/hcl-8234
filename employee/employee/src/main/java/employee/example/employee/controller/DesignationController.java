package employee.example.employee.controller;

import employee.example.employee.entity.Designation;
import employee.example.employee.service.DesignationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/designations")
@RequiredArgsConstructor
public class DesignationController {

    private final DesignationService designationService;

    @PostMapping
    public ResponseEntity<Designation> create(@Valid @RequestBody Designation designation) {
        return ResponseEntity.status(HttpStatus.CREATED).body(designationService.createDesignation(designation));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Designation> update(@PathVariable Long id, @Valid @RequestBody Designation designation) {
        return ResponseEntity.ok(designationService.updateDesignation(id, designation));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Designation> getById(@PathVariable Long id) {
        return ResponseEntity.ok(designationService.getDesignationById(id));
    }

    @GetMapping
    public ResponseEntity<List<Designation>> getAll() {
        return ResponseEntity.ok(designationService.getAllDesignations());
    }

    @GetMapping("/active")
    public ResponseEntity<List<Designation>> getActive() {
        return ResponseEntity.ok(designationService.getActiveDesignations());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        designationService.deleteDesignation(id);
        return ResponseEntity.noContent().build();
    }
}
