package employee.example.employee.service;

import employee.example.employee.entity.Designation;

import java.util.List;

public interface DesignationService {

    Designation createDesignation(Designation designation);

    Designation updateDesignation(Long id, Designation designation);

    Designation getDesignationById(Long id);

    List<Designation> getAllDesignations();

    List<Designation> getActiveDesignations();

    void deleteDesignation(Long id);
}
