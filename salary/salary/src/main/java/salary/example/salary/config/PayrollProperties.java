package salary.example.salary.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
@ConfigurationProperties(prefix = "salary.rules")
@Getter
@Setter
public class PayrollProperties {

    /**
     * CALENDAR_DAYS or FIXED_30_DAYS
     */
    private String prorationBasis = "CALENDAR_DAYS";
    private int fixedMonthDays = 30;
    private BigDecimal halfDayWeight = new BigDecimal("0.50");
    private boolean unpaidLeaveDeductionEnabled = true;
    private boolean absentDeductionEnabled = true;
    private String employeeServiceUrl = "http://EMPLOYEE-SERVICE";
    private String attendanceServiceUrl = "http://ATTENDANCE-SERVICE";
    private int connectTimeoutMs = 3000;
    private int readTimeoutMs = 5000;
}
