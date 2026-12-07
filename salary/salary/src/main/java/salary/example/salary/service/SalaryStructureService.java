package salary.example.salary.service;

import salary.example.salary.entity.SalaryStructure;
import salary.example.salary.entity.SalaryStructureComponent;

import java.util.List;

public interface SalaryStructureService {

    SalaryStructure createStructure(SalaryStructure structure);

    SalaryStructure updateStructure(Long id, SalaryStructure structure);

    SalaryStructure getStructureById(Long id);

    List<SalaryStructure> getAllStructures();

    List<SalaryStructure> getActiveStructures();

    SalaryStructure addComponentToStructure(Long structureId, SalaryStructureComponent componentItem);

    SalaryStructure removeComponentFromStructure(Long structureId, Long componentId);

    SalaryStructure activateStructure(Long id);

    SalaryStructure deactivateStructure(Long id);
}
