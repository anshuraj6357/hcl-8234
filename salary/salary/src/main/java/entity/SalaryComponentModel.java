
package com.hrms.salary.entity;

import jakarta.persistence.*;
//import jakarta.validation.constraints.DecimalMin;
//import jakarta.validation.constraints.NotBlank;
//import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "salary_component")
@Getter
@Setter
public class SalaryComponentModel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long salaryComponent_Id;

//    @NotBlank(message = "Component code is required")
    @Column(unique = true, nullable = false)
    private String salaryComponent_Code;

//    @NotBlank(message = "Component name is required")
    @Column(nullable = false)
    private String salaryComponent_Name;

    // EARNING or DEDUCTION
//    @NotBlank(message = "Component type is required")
    private String salaryComponent_Type;

    // FIXED or PERCENTAGE
//    @NotBlank(message = "Calculation type is required")
    private String salaryComponent_CalculationType;

////    @NotNull(message = "Component value is required")
//    @DecimalMin(value = "0.0", message = "Value cannot be negative")
    private BigDecimal salaryComponent_Value;

    private Boolean active = true;
}
