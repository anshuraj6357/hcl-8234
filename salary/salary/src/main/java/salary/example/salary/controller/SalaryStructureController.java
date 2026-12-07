package salary.example.salary.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import salary.example.salary.entity.SalaryStructure;
import salary.example.salary.entity.SalaryStructureComponent;
import salary.example.salary.service.SalaryStructureService;

import java.util.List;

@RestController
@RequestMapping("/api/salary-structures")
@RequiredArgsConstructor
public class SalaryStructureController {

    private final SalaryStructureService structureService;

    @PostMapping
    public ResponseEntity<SalaryStructure> create(@Valid @RequestBody SalaryStructure structure) {
        return ResponseEntity.status(HttpStatus.CREATED).body(structureService.createStructure(structure));
    }

    @PutMapping("/{id}")
    public ResponseEntity<SalaryStructure> update(
            @PathVariable Long id,
            @Valid @RequestBody SalaryStructure structure) {
        return ResponseEntity.ok(structureService.updateStructure(id, structure));
    }

    @GetMapping("/{id}")
    public ResponseEntity<SalaryStructure> getById(@PathVariable Long id) {
        return ResponseEntity.ok(structureService.getStructureById(id));
    }

    @GetMapping
    public ResponseEntity<List<SalaryStructure>> getAll() {
        return ResponseEntity.ok(structureService.getAllStructures());
    }

    @GetMapping("/active")
    public ResponseEntity<List<SalaryStructure>> getActive() {
        return ResponseEntity.ok(structureService.getActiveStructures());
    }

    @PostMapping("/{id}/components")
    public ResponseEntity<SalaryStructure> addComponent(
            @PathVariable Long id,
            @RequestBody SalaryStructureComponent componentItem) {
        return ResponseEntity.ok(structureService.addComponentToStructure(id, componentItem));
    }

    @DeleteMapping("/{id}/components/{componentId}")
    public ResponseEntity<SalaryStructure> removeComponent(
            @PathVariable Long id,
            @PathVariable Long componentId) {
        return ResponseEntity.ok(structureService.removeComponentFromStructure(id, componentId));
    }

    @PatchMapping("/{id}/activate")
    public ResponseEntity<SalaryStructure> activate(@PathVariable Long id) {
        return ResponseEntity.ok(structureService.activateStructure(id));
    }

    @PatchMapping("/{id}/deactivate")
    public ResponseEntity<SalaryStructure> deactivate(@PathVariable Long id) {
        return ResponseEntity.ok(structureService.deactivateStructure(id));
    }
}
