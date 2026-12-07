package repository;

import com.hrms.salary.entity.SalaryComponentModel;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SalaryComponentRepository
        extends JpaRepository<SalaryComponentModel, Long> {

    @Query("SELECT s FROM SalaryComponentModel s WHERE UPPER(s.salaryComponent_Code) = UPPER(:code)")
    Optional<SalaryComponentModel> findBySalaryComponent_Code(@Param("code") String code);

    @Query("SELECT s FROM SalaryComponentModel s WHERE UPPER(s.salaryComponent_Type) = UPPER(:type)")
    List<SalaryComponentModel> findBySalaryComponent_TypeIgnoreCase(@Param("type") String type);

    List<SalaryComponentModel> findByActiveTrue();

    @Query("SELECT CASE WHEN COUNT(s) > 0 THEN true ELSE false END FROM SalaryComponentModel s WHERE UPPER(s.salaryComponent_Code) = UPPER(:code)")
    boolean existsBySalaryComponent_Code(@Param("code") String code);
}
