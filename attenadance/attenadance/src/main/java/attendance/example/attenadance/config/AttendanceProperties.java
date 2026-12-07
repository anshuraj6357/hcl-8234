package attendance.example.attenadance.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalTime;

@Component
@ConfigurationProperties(prefix = "attendance.rules")
@Getter
@Setter
public class AttendanceProperties {

    private LocalTime officeStartTime = LocalTime.of(9, 30);
    private LocalTime officeEndTime = LocalTime.of(18, 30);
    private int graceMinutes = 15;
    private BigDecimal standardWorkingHours = new BigDecimal("8.0");
    private BigDecimal halfDayThresholdHours = new BigDecimal("4.0");
    private String employeeServiceUrl = "http://EMPLOYEE-SERVICE";
    private int connectTimeoutMs = 3000;
    private int readTimeoutMs = 5000;
}
