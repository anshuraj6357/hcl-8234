package salary.example.salary.client;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AttendanceSummaryInfo {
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
