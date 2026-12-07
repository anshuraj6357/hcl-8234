package salary.example.salary.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "payroll_records",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_payroll_employee_period",
                        columnNames = {"employee_id", "payroll_year", "payroll_month"}
                )
        },
        indexes = {
                @Index(name = "idx_payroll_employee", columnList = "employee_id"),
                @Index(name = "idx_payroll_period", columnList = "payroll_year, payroll_month")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PayrollRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @Column(name = "employee_id", nullable = false)
    private Long employeeId;

    @Column(length = 30)
    private String employeeCode;

    @Column(length = 180)
    private String employeeName;

    @NotNull
    @Column(name = "payroll_year", nullable = false)
    private Integer payrollYear;

    @NotNull
    @Column(name = "payroll_month", nullable = false)
    private Integer payrollMonth;

    private Long assignmentId;

    @Column(length = 100)
    private String structureName;

    @Column(nullable = false)
    private Integer totalDaysInMonth = 0;

    @Column(nullable = false)
    private Integer presentDays = 0;

    @Column(nullable = false)
    private Integer absentDays = 0;

    @Column(nullable = false)
    private Integer halfDays = 0;

    @Column(nullable = false)
    private Integer paidLeaves = 0;

    @Column(nullable = false)
    private Integer unpaidLeaves = 0;

    @Column(nullable = false)
    private Integer holidays = 0;

    @Column(nullable = false)
    private Integer weekOffs = 0;

    @Column(nullable = false, precision = 6, scale = 2)
    private BigDecimal payableDays = BigDecimal.ZERO;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal baseGrossSalary = BigDecimal.ZERO;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal proratedGrossSalary = BigDecimal.ZERO;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal unpaidLeaveDeduction = BigDecimal.ZERO;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal halfDayDeduction = BigDecimal.ZERO;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal absentDeduction = BigDecimal.ZERO;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal componentDeductions = BigDecimal.ZERO;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal totalDeductions = BigDecimal.ZERO;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal netSalary = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private PayrollStatus status = PayrollStatus.PROCESSED;

    @Column(nullable = false)
    private Integer version = 1;

    @Column(length = 500)
    private String remarks;

    @Column(length = 100)
    private String processedBy;

    @Column(nullable = false, updatable = false)
    private LocalDateTime processedAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "payrollRecord", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    private List<PayrollLineItem> lineItems = new ArrayList<>();

    @PrePersist
    protected void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        this.processedAt = now;
        this.updatedAt = now;
        if (this.status == null) {
            this.status = PayrollStatus.PROCESSED;
        }
        if (this.version == null) {
            this.version = 1;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
