package salary.example.salary.service.impl;

import com.hrms.salary.entity.SalaryComponentModel;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import repository.SalaryComponentRepository;
import salary.example.salary.entity.SalaryStructure;
import salary.example.salary.entity.SalaryStructureComponent;
import salary.example.salary.exception.BadRequestException;
import salary.example.salary.exception.DuplicateResourceException;
import salary.example.salary.exception.ResourceNotFoundException;
import salary.example.salary.repository.SalaryStructureRepository;
import salary.example.salary.service.SalaryStructureService;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional
public class SalaryStructureServiceImpl implements SalaryStructureService {

    private final SalaryStructureRepository structureRepository;
    private final SalaryComponentRepository componentRepository;

    @Override
    public SalaryStructure createStructure(SalaryStructure structure) {
        String code = structure.getCode().trim().toUpperCase();
        if (structureRepository.existsByCodeIgnoreCase(code)) {
            throw new DuplicateResourceException("Salary structure already exists with code: " + code);
        }

        structure.setCode(code);
        structure.setName(structure.getName().trim());
        if (structure.getActive() == null) {
            structure.setActive(true);
        }

        if (structure.getComponents() != null && !structure.getComponents().isEmpty()) {
            List<SalaryStructureComponent> incoming = List.copyOf(structure.getComponents());
            structure.getComponents().clear();
            Set<Long> seenIds = new HashSet<>();
            int order = 1;
            for (SalaryStructureComponent item : incoming) {
                SalaryStructureComponent resolved = resolveStructureComponent(structure, item, order++);
                Long compId = resolved.getSalaryComponent().getSalaryComponent_Id();
                if (!seenIds.add(compId)) {
                    throw new DuplicateResourceException("Duplicate salary component in structure: " + compId);
                }
                structure.getComponents().add(resolved);
            }
        }

        return structureRepository.save(structure);
    }

    @Override
    public SalaryStructure updateStructure(Long id, SalaryStructure updated) {
        SalaryStructure existing = getStructureById(id);
        String code = updated.getCode().trim().toUpperCase();

        structureRepository.findByCodeIgnoreCase(code).ifPresent(found -> {
            if (!found.getId().equals(id)) {
                throw new DuplicateResourceException("Salary structure code already exists: " + code);
            }
        });

        existing.setCode(code);
        existing.setName(updated.getName().trim());
        existing.setDescription(updated.getDescription());
        if (updated.getActive() != null) {
            existing.setActive(updated.getActive());
        }

        if (updated.getComponents() != null && !updated.getComponents().isEmpty()) {
            existing.getComponents().clear();
            Set<Long> seenIds = new HashSet<>();
            int order = 1;
            for (SalaryStructureComponent item : updated.getComponents()) {
                SalaryStructureComponent resolved = resolveStructureComponent(existing, item, order++);
                Long compId = resolved.getSalaryComponent().getSalaryComponent_Id();
                if (!seenIds.add(compId)) {
                    throw new DuplicateResourceException("Duplicate salary component in structure: " + compId);
                }
                existing.getComponents().add(resolved);
            }
        }

        return structureRepository.save(existing);
    }

    @Override
    @Transactional(readOnly = true)
    public SalaryStructure getStructureById(Long id) {
        return structureRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Salary structure not found with ID: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<SalaryStructure> getAllStructures() {
        return structureRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public List<SalaryStructure> getActiveStructures() {
        return structureRepository.findByActiveTrue();
    }

    @Override
    public SalaryStructure addComponentToStructure(Long structureId, SalaryStructureComponent componentItem) {
        SalaryStructure structure = getStructureById(structureId);
        int nextOrder = structure.getComponents().size() + 1;
        SalaryStructureComponent resolved = resolveStructureComponent(structure, componentItem, nextOrder);

        Long componentId = resolved.getSalaryComponent().getSalaryComponent_Id();
        boolean alreadyPresent = structure.getComponents().stream()
                .anyMatch(c -> c.getSalaryComponent().getSalaryComponent_Id().equals(componentId));
        if (alreadyPresent) {
            throw new DuplicateResourceException(
                    "Component " + componentId + " is already attached to structure " + structureId);
        }

        structure.getComponents().add(resolved);
        return structureRepository.save(structure);
    }

    @Override
    public SalaryStructure removeComponentFromStructure(Long structureId, Long componentId) {
        SalaryStructure structure = getStructureById(structureId);
        boolean removed = structure.getComponents().removeIf(
                c -> c.getSalaryComponent().getSalaryComponent_Id().equals(componentId));
        if (!removed) {
            throw new ResourceNotFoundException(
                    "Component " + componentId + " not found in salary structure " + structureId);
        }
        return structureRepository.save(structure);
    }

    @Override
    public SalaryStructure activateStructure(Long id) {
        SalaryStructure structure = getStructureById(id);
        structure.setActive(true);
        return structureRepository.save(structure);
    }

    @Override
    public SalaryStructure deactivateStructure(Long id) {
        SalaryStructure structure = getStructureById(id);
        structure.setActive(false);
        return structureRepository.save(structure);
    }

    private SalaryStructureComponent resolveStructureComponent(
            SalaryStructure structure, SalaryStructureComponent item, int defaultOrder) {
        if (item == null || item.getSalaryComponent() == null
                || item.getSalaryComponent().getSalaryComponent_Id() == null) {
            throw new BadRequestException("Salary component reference with salaryComponent_Id is required");
        }
        Long compId = item.getSalaryComponent().getSalaryComponent_Id();
        SalaryComponentModel component = componentRepository.findById(compId)
                .orElseThrow(() -> new ResourceNotFoundException("Salary component not found with ID: " + compId));

        if (Boolean.FALSE.equals(component.getActive())) {
            throw new BadRequestException("Cannot add inactive salary component: " + component.getSalaryComponent_Code());
        }

        BigDecimal overrideValue = item.getOverrideValue();
        if (overrideValue != null) {
            if (overrideValue.signum() < 0) {
                throw new BadRequestException("Override component value cannot be negative");
            }
            if ("PERCENTAGE".equalsIgnoreCase(component.getSalaryComponent_CalculationType())
                    && overrideValue.compareTo(new BigDecimal("100")) > 0) {
                throw new BadRequestException("Override percentage cannot exceed 100");
            }
        }

        SalaryStructureComponent entry = new SalaryStructureComponent();
        entry.setSalaryStructure(structure);
        entry.setSalaryComponent(component);
        entry.setOverrideValue(overrideValue);
        entry.setDisplayOrder(item.getDisplayOrder() != null ? item.getDisplayOrder() : defaultOrder);
        return entry;
    }
}
