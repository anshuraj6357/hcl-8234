package service;

import com.hrms.salary.entity.SalaryComponentModel;

import java.util.List;

public interface salaryComponentService {

    SalaryComponentModel createSalaryComponent(
            SalaryComponentModel salaryComponent);

    SalaryComponentModel getSalaryComponentById(Long id);

    List<SalaryComponentModel> getAllSalaryComponents();

    SalaryComponentModel updateSalaryComponent(
            Long id,
            SalaryComponentModel salaryComponent);

    void deleteSalaryComponent(Long id);

    List<SalaryComponentModel> getComponentsByType(String type);

    List<SalaryComponentModel> getActiveComponents();

    SalaryComponentModel activateComponent(Long id);

    SalaryComponentModel deactivateComponent(Long id);
}
