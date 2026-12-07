package service;

import com.hrms.salary.entity.SalaryComponentModel;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import repository.SalaryComponentRepository;
import salary.example.salary.exception.BadRequestException;
import salary.example.salary.exception.DuplicateResourceException;
import salary.example.salary.exception.ResourceNotFoundException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional
public class salaryServiceImpl
        implements salaryComponentService {

    private final SalaryComponentRepository salaryComponentRepository;

    private static final Set<String> VALID_TYPES =
            Set.of("EARNING", "DEDUCTION");

    private static final Set<String> VALID_CALCULATION_TYPES =
            Set.of("FIXED", "PERCENTAGE");

    @Override
    public SalaryComponentModel createSalaryComponent(
            SalaryComponentModel salaryComponent) {

        validateComponent(salaryComponent);

        String code = salaryComponent
                .getSalaryComponent_Code().trim().toUpperCase();

        if (salaryComponentRepository
                .existsBySalaryComponent_Code(code)) {

            throw new DuplicateResourceException(
                    "Salary component already exists with code: " + code);
        }

        salaryComponent.setSalaryComponent_Code(code);
        salaryComponent.setSalaryComponent_Name(
                salaryComponent.getSalaryComponent_Name().trim());
        salaryComponent.setSalaryComponent_Type(
                salaryComponent.getSalaryComponent_Type().trim().toUpperCase());
        salaryComponent.setSalaryComponent_CalculationType(
                salaryComponent.getSalaryComponent_CalculationType().trim().toUpperCase());

        if (salaryComponent.getActive() == null) {
            salaryComponent.setActive(true);
        }

        return salaryComponentRepository.save(salaryComponent);
    }

    @Override
    @Transactional(readOnly = true)
    public SalaryComponentModel getSalaryComponentById(Long id) {

        return salaryComponentRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException(
                                "Salary component not found with ID: " + id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<SalaryComponentModel> getAllSalaryComponents() {

        return salaryComponentRepository.findAll();
    }

    @Override
    public SalaryComponentModel updateSalaryComponent(
            Long id,
            SalaryComponentModel salaryComponent) {

        SalaryComponentModel existing =
                getSalaryComponentById(id);

        validateComponent(salaryComponent);

        String code = salaryComponent
                .getSalaryComponent_Code().trim().toUpperCase();

        salaryComponentRepository
                .findBySalaryComponent_Code(code)
                .ifPresent(component -> {

                    if (!component.getSalaryComponent_Id().equals(id)) {

                        throw new DuplicateResourceException(
                                "Salary component code already exists: " + code);
                    }
                });

        existing.setSalaryComponent_Code(code);

        existing.setSalaryComponent_Name(
                salaryComponent.getSalaryComponent_Name().trim());

        existing.setSalaryComponent_Type(
                salaryComponent.getSalaryComponent_Type().trim().toUpperCase());

        existing.setSalaryComponent_CalculationType(
                salaryComponent.getSalaryComponent_CalculationType()
                        .trim().toUpperCase());

        existing.setSalaryComponent_Value(
                salaryComponent.getSalaryComponent_Value());

        if (salaryComponent.getActive() != null) {
            existing.setActive(salaryComponent.getActive());
        }

        return salaryComponentRepository.save(existing);
    }

    @Override
    public void deleteSalaryComponent(Long id) {

        SalaryComponentModel existing =
                getSalaryComponentById(id);

        salaryComponentRepository.delete(existing);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SalaryComponentModel> getComponentsByType(
            String type) {

        if (type == null || !VALID_TYPES.contains(
                type.trim().toUpperCase())) {

            throw new BadRequestException(
                    "Type must be EARNING or DEDUCTION");
        }

        return salaryComponentRepository
                .findBySalaryComponent_TypeIgnoreCase(
                        type.trim());
    }

    @Override
    @Transactional(readOnly = true)
    public List<SalaryComponentModel> getActiveComponents() {

        return salaryComponentRepository.findByActiveTrue();
    }

    @Override
    public SalaryComponentModel activateComponent(Long id) {
        SalaryComponentModel existing = getSalaryComponentById(id);
        existing.setActive(true);
        return salaryComponentRepository.save(existing);
    }

    @Override
    public SalaryComponentModel deactivateComponent(Long id) {
        SalaryComponentModel existing = getSalaryComponentById(id);
        existing.setActive(false);
        return salaryComponentRepository.save(existing);
    }

    private void validateComponent(
            SalaryComponentModel salaryComponent) {

        if (salaryComponent == null) {
            throw new BadRequestException("Salary component payload is required");
        }
        if (salaryComponent.getSalaryComponent_Code() == null
                || salaryComponent.getSalaryComponent_Code().isBlank()) {
            throw new BadRequestException("Salary component code is required");
        }
        if (salaryComponent.getSalaryComponent_Name() == null
                || salaryComponent.getSalaryComponent_Name().isBlank()) {
            throw new BadRequestException("Salary component name is required");
        }

        if (salaryComponent.getSalaryComponent_Type() == null ||
                !VALID_TYPES.contains(
                        salaryComponent.getSalaryComponent_Type()
                                .trim().toUpperCase())) {

            throw new BadRequestException(
                    "Type must be EARNING or DEDUCTION");
        }

        if (salaryComponent.getSalaryComponent_CalculationType() == null ||
                !VALID_CALCULATION_TYPES.contains(
                        salaryComponent.getSalaryComponent_CalculationType()
                                .trim().toUpperCase())) {

            throw new BadRequestException(
                    "Calculation type must be FIXED or PERCENTAGE");
        }

        if (salaryComponent.getSalaryComponent_Value() == null ||
                salaryComponent.getSalaryComponent_Value()
                        .signum() < 0) {

            throw new BadRequestException(
                    "Salary component value cannot be negative");
        }

        if ("PERCENTAGE".equalsIgnoreCase(
                salaryComponent.getSalaryComponent_CalculationType().trim()) &&
                salaryComponent.getSalaryComponent_Value()
                        .compareTo(new BigDecimal("100")) > 0) {

            throw new BadRequestException(
                    "Percentage cannot exceed 100");
        }
    }
}
