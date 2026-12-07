package salary.example.salary.client;

import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import salary.example.salary.config.PayrollProperties;
import salary.example.salary.exception.DownstreamServiceException;
import salary.example.salary.exception.ResourceNotFoundException;

@Component
@RequiredArgsConstructor
public class AttendanceClient {

    private final RestClient.Builder loadBalancedRestClientBuilder;
    private final PayrollProperties properties;

    public AttendanceSummaryInfo getMonthlySummary(Long employeeId, int year, int month) {
        try {
            AttendanceSummaryInfo summary = loadBalancedRestClientBuilder
                    .baseUrl(properties.getAttendanceServiceUrl())
                    .build()
                    .get()
                    .uri("/api/attendance/summary/{employeeId}?year={year}&month={month}",
                            employeeId, year, month)
                    .retrieve()
                    .body(AttendanceSummaryInfo.class);

            if (summary == null) {
                throw new DownstreamServiceException("Empty attendance summary returned for employee " + employeeId);
            }
            return summary;
        } catch (HttpClientErrorException ex) {
            if (ex.getStatusCode() == HttpStatus.NOT_FOUND) {
                throw new ResourceNotFoundException("Employee or attendance not found for ID: " + employeeId);
            }
            throw new DownstreamServiceException(
                    "Attendance service returned error: " + ex.getStatusCode(), ex);
        } catch (RestClientException | IllegalStateException ex) {
            throw new DownstreamServiceException(
                    "Unable to reach Attendance Service for monthly summary", ex);
        }
    }
}
