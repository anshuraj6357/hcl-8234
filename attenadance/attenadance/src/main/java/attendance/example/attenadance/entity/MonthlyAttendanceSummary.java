package attendance.example.attenadance.entity;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * Aggregated monthly attendance summary returned to clients and Salary Service.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class MonthlyAttendanceSummary {

    private Long employeeId;
    private int year;
    private int month;
    private int totalDaysInMonth;
    private int presentDays;
    private int absentDays;
    private int halfDays;
    private int paidLeaves;
    private int unpaidLeaves;
    private int holidays;
    private int weekOffs;
    private int lateDays;
    private BigDecimal totalWorkingHours;
    private BigDecimal payableDays;
}
