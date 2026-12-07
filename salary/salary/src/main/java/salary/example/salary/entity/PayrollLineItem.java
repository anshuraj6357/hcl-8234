package salary.example.salary.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Table(name = "payroll_line_items")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PayrollLineItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "payroll_record_id", nullable = false,
            foreignKey = @ForeignKey(name = "fk_pli_payroll"))
    private PayrollRecord payrollRecord;

    @Column(nullable = false, length = 50)
    private String componentCode;

    @Column(nullable = false, length = 100)
    private String componentName;

    @Column(nullable = false, length = 20)
    private String componentType;

    @Column(nullable = false, length = 20)
    private String calculationType;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal configuredValue;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal calculatedAmount;
}
