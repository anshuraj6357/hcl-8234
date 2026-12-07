package salary.example.salary.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "salary_slips",
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_slip_number", columnNames = "slip_number"),
                @UniqueConstraint(name = "uk_slip_payroll", columnNames = "payroll_record_id")
        },
        indexes = {
                @Index(name = "idx_slip_employee", columnList = "employee_id"),
                @Index(name = "idx_slip_period", columnList = "payroll_year, payroll_month")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class SalarySlip {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "slip_number", nullable = false, unique = true, length = 50)
    private String slipNumber;

    @Column(name = "payroll_record_id", nullable = false, unique = true)
    private Long payrollRecordId;

    @Column(name = "employee_id", nullable = false)
    private Long employeeId;

    @Column(length = 30)
    private String employeeCode;

    @Column(length = 180)
    private String employeeName;

    @Column(name = "payroll_year", nullable = false)
    private Integer payrollYear;

    @Column(name = "payroll_month", nullable = false)
    private Integer payrollMonth;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal grossSalary;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal totalDeductions;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal netSalary;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PaymentStatus paymentStatus = PaymentStatus.PENDING;

    @Column(length = 100)
    private String paymentReference;

    private LocalDateTime paidAt;

    @Column(nullable = false, updatable = false)
    private LocalDateTime generatedAt;

    @PrePersist
    protected void onCreate() {
        if (this.generatedAt == null) {
            this.generatedAt = LocalDateTime.now();
        }
        if (this.paymentStatus == null) {
            this.paymentStatus = PaymentStatus.PENDING;
        }
    }
}
