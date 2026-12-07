package salary.example.salary.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "payroll_audit_logs", indexes = {
        @Index(name = "idx_payroll_audit_record", columnList = "payroll_record_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class PayrollAuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "payroll_record_id", nullable = false)
    private Long payrollRecordId;

    @Column(nullable = false, length = 40)
    private String action;

    @Column(precision = 15, scale = 2)
    private BigDecimal previousNetSalary;

    @Column(precision = 15, scale = 2)
    private BigDecimal newNetSalary;

    @Column(length = 100)
    private String performedBy;

    @Column(length = 500)
    private String reason;

    @Column(nullable = false)
    private LocalDateTime performedAt;

    @PrePersist
    protected void onCreate() {
        if (this.performedAt == null) {
            this.performedAt = LocalDateTime.now();
        }
    }
}
