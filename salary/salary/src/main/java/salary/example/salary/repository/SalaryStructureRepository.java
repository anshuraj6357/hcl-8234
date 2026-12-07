package salary.example.salary.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import salary.example.salary.entity.SalaryStructure;

import java.util.List;
import java.util.Optional;

public interface SalaryStructureRepository extends JpaRepository<SalaryStructure, Long> {

    Optional<SalaryStructure> findByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCase(String code);

    List<SalaryStructure> findByActiveTrue();
}
