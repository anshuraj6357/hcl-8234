package employee.example.employee.service.impl;

import employee.example.employee.entity.Designation;
import employee.example.employee.exception.DuplicateResourceException;
import employee.example.employee.exception.ResourceNotFoundException;
import employee.example.employee.repository.DesignationRepository;
import employee.example.employee.service.DesignationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class DesignationServiceImpl implements DesignationService {

    private final DesignationRepository designationRepository;

    @Override
    public Designation createDesignation(Designation designation) {
        String code = designation.getCode().trim().toUpperCase();
        if (designationRepository.existsByCodeIgnoreCase(code)) {
            throw new DuplicateResourceException("Designation already exists with code: " + code);
        }
        designation.setCode(code);
        designation.setTitle(designation.getTitle().trim());
        if (designation.getActive() == null) {
            designation.setActive(true);
        }
        return designationRepository.save(designation);
    }

    @Override
    public Designation updateDesignation(Long id, Designation designation) {
        Designation existing = getDesignationById(id);
        String code = designation.getCode().trim().toUpperCase();
        designationRepository.findByCodeIgnoreCase(code).ifPresent(found -> {
            if (!found.getId().equals(id)) {
                throw new DuplicateResourceException("Designation code already exists: " + code);
            }
        });
        existing.setCode(code);
        existing.setTitle(designation.getTitle().trim());
        existing.setLevel(designation.getLevel());
        existing.setDescription(designation.getDescription());
        if (designation.getActive() != null) {
            existing.setActive(designation.getActive());
        }
        return designationRepository.save(existing);
    }

    @Override
    @Transactional(readOnly = true)
    public Designation getDesignationById(Long id) {
        return designationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Designation not found with ID: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Designation> getAllDesignations() {
        return designationRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Designation> getActiveDesignations() {
        return designationRepository.findByActiveTrue();
    }

    @Override
    public void deleteDesignation(Long id) {
        Designation existing = getDesignationById(id);
        designationRepository.delete(existing);
    }
}
