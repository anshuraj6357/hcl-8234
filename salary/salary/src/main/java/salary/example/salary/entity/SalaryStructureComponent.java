package salary.example.salary.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.hrms.salary.entity.SalaryComponentModel;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(
        name = "salary_structure_components",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_structure_component",
                        columnNames = {"salary_structure_id", "salary_component_id"}
                )
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SalaryStructureComponent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "salary_structure_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_ssc_structure"))
    private SalaryStructure salaryStructure;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "salary_component_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_ssc_component"))
    private SalaryComponentModel salaryComponent;

    @Column(precision = 15, scale = 2)
    private BigDecimal overrideValue;

    @Column(nullable = false)
    private Integer displayOrder = 0;
}
