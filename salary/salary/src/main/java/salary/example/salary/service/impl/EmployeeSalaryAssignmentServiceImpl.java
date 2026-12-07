package salary.example.salary.service.impl;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import salary.example.salary.client.EmployeeClient;
import salary.example.salary.entity.EmployeeSalaryAssignment;
import salary.example.salary.entity.SalaryStructure;
import salary.example.salary.exception.BadRequestException;
import salary.example.salary.exception.DuplicateResourceException;
import salary.example.salary.exception.ResourceNotFoundException;
import salary.example.salary.repository.EmployeeSalaryAssignmentRepository;
import salary.example.salary.repository.SalaryStructureRepository;
import salary.example.salary.service.EmployeeSalaryAssignmentService;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class EmployeeSalaryAssignmentServiceImpl implements EmployeeSalaryAssignmentService {

    private final EmployeeSalaryAssignmentRepository assignmentRepository;
    private final SalaryStructureRepository structureRepository;
    private final EmployeeClient employeeClient;

    @Override
    public EmployeeSalaryAssignment assignSalaryStructure(EmployeeSalaryAssignment assignment) {
        if (assignment == null || assignment.getEmployeeId() == null) {
            throw new BadRequestException("Employee ID is required");
        }
        employeeClient.getAndValidateEmployee(assignment.getEmployeeId(), true);

        SalaryStructure structure = resolveAndValidateStructure(assignment.getSalaryStructure());
        validateAssignmentDates(assignment.getEffectiveFrom(), assignment.getEffectiveTo());

        List<EmployeeSalaryAssignment> history = assignmentRepository
                .findByEmployeeIdOrderByRevisionNumberDescEffectiveFromDesc(assignment.getEmployeeId());

        for (EmployeeSalaryAssignment existing : history) {
            if (!Boolean.TRUE.equals(existing.getActive())) {
                continue;
            }
            // If an ongoing active assignment started strictly before the new revision's effectiveFrom,
            // close it cleanly on the day before the new revision takes effect.
            if (existing.getEffectiveTo() == null
                    && assignment.getEffectiveFrom().isAfter(existing.getEffectiveFrom())) {
                existing.setEffectiveTo(assignment.getEffectiveFrom().minusDays(1));
                existing.setActive(false);
                assignmentRepository.save(existing);
                continue;
            }
            if (rangesOverlap(
                    existing.getEffectiveFrom(), existing.getEffectiveTo(),
                    assignment.getEffectiveFrom(), assignment.getEffectiveTo())) {
                throw new DuplicateResourceException(
                        "Overlapping active salary assignment exists for employee "
                                + assignment.getEmployeeId());
            }
        }

        int maxRevision = assignmentRepository.findMaxRevisionNumber(assignment.getEmployeeId());
        assignment.setSalaryStructure(structure);
        assignment.setRevisionNumber(maxRevision + 1);
        assignment.setActive(true);
        return assignmentRepository.save(assignment);
    }

    @Override
    public EmployeeSalaryAssignment updateAssignment(Long id, EmployeeSalaryAssignment updated) {
        EmployeeSalaryAssignment existing = getAssignmentById(id);

        if (updated.getSalaryStructure() != null && updated.getSalaryStructure().getId() != null) {
            existing.setSalaryStructure(resolveAndValidateStructure(updated.getSalaryStructure()));
        }
        if (updated.getBaseSalary() != null) {
            if (updated.getBaseSalary().signum() <= 0) {
                throw new BadRequestException("Base salary must be positive");
            }
            existing.setBaseSalary(updated.getBaseSalary());
        }
        LocalDate newFrom = updated.getEffectiveFrom() != null
                ? updated.getEffectiveFrom() : existing.getEffectiveFrom();
        LocalDate newTo = updated.getEffectiveTo();
        validateAssignmentDates(newFrom, newTo);

        boolean willBeActive = updated.getActive() != null ? updated.getActive() : existing.getActive();
        if (willBeActive) {
            List<EmployeeSalaryAssignment> others = assignmentRepository
                    .findByEmployeeIdOrderByRevisionNumberDescEffectiveFromDesc(existing.getEmployeeId());
            for (EmployeeSalaryAssignment other : others) {
                if (other.getId().equals(id) || !Boolean.TRUE.equals(other.getActive())) {
                    continue;
                }
                if (rangesOverlap(other.getEffectiveFrom(), other.getEffectiveTo(), newFrom, newTo)) {
                    throw new DuplicateResourceException(
                            "Updated dates overlap with another active salary assignment");
                }
            }
        }

        existing.setEffectiveFrom(newFrom);
        existing.setEffectiveTo(newTo);
        existing.setActive(willBeActive);
        if (updated.getRevisionReason() != null) {
            existing.setRevisionReason(updated.getRevisionReason());
        }

        return assignmentRepository.save(existing);
    }

    @Override
    @Transactional(readOnly = true)
    public EmployeeSalaryAssignment getAssignmentById(Long id) {
        return assignmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Salary assignment not found with ID: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public EmployeeSalaryAssignment getActiveAssignmentForEmployee(Long employeeId) {
        return assignmentRepository.findFirstByEmployeeIdAndActiveTrueOrderByEffectiveFromDesc(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No active salary assignment found for employee ID: " + employeeId));
    }

    @Override
    @Transactional(readOnly = true)
    public List<EmployeeSalaryAssignment> getRevisionHistory(Long employeeId) {
        return assignmentRepository.findByEmployeeIdOrderByRevisionNumberDescEffectiveFromDesc(employeeId);
    }

    private SalaryStructure resolveAndValidateStructure(SalaryStructure structureRef) {
        if (structureRef == null || structureRef.getId() == null) {
            throw new BadRequestException("Salary structure ID is required");
        }
        SalaryStructure structure = structureRepository.findById(structureRef.getId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Salary structure not found with ID: " + structureRef.getId()));
        if (Boolean.FALSE.equals(structure.getActive())) {
            throw new BadRequestException("Cannot assign inactive salary structure: " + structure.getCode());
        }
        if (structure.getComponents() == null || structure.getComponents().isEmpty()) {
            throw new BadRequestException("Salary structure has no components: " + structure.getCode());
        }
        return structure;
    }

    private void validateAssignmentDates(LocalDate from, LocalDate to) {
        if (from == null) {
            throw new BadRequestException("Effective from date is required");
        }
        if (to != null && to.isBefore(from)) {
            throw new BadRequestException("Effective to date cannot be before effective from date");
        }
    }

    private boolean rangesOverlap(LocalDate aStart, LocalDate aEnd, LocalDate bStart, LocalDate bEnd) {
        LocalDate maxAEnd = aEnd != null ? aEnd : LocalDate.of(9999, 12, 31);
        LocalDate maxBEnd = bEnd != null ? bEnd : LocalDate.of(9999, 12, 31);
        return !aStart.isAfter(maxBEnd) && !bStart.isAfter(maxAEnd);
    }
}
