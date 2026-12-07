package attendance.example.attenadance.client;

import attendance.example.attenadance.config.AttendanceProperties;
import attendance.example.attenadance.exception.BadRequestException;
import attendance.example.attenadance.exception.DownstreamServiceException;
import attendance.example.attenadance.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
@RequiredArgsConstructor
public class EmployeeClient {

    private final RestClient.Builder loadBalancedRestClientBuilder;
    private final AttendanceProperties properties;

    public EmployeeInfo getAndValidateEmployee(Long employeeId, boolean requireActive) {
        if (employeeId == null) {
            throw new BadRequestException("Employee ID is required");
        }
        try {
            EmployeeInfo employee = loadBalancedRestClientBuilder
                    .baseUrl(properties.getEmployeeServiceUrl())
                    .build()
                    .get()
                    .uri("/api/employees/{id}", employeeId)
                    .retrieve()
                    .body(EmployeeInfo.class);

            if (employee == null || employee.getId() == null) {
                throw new ResourceNotFoundException("Employee not found with ID: " + employeeId);
            }
            if (requireActive && Boolean.FALSE.equals(employee.getActive())) {
                throw new BadRequestException("Employee is inactive with ID: " + employeeId);
            }
            return employee;
        } catch (HttpClientErrorException ex) {
            if (ex.getStatusCode() == HttpStatus.NOT_FOUND) {
                throw new ResourceNotFoundException("Employee not found with ID: " + employeeId);
            }
            throw new DownstreamServiceException(
                    "Employee service returned error: " + ex.getStatusCode(), ex);
        } catch (RestClientException | IllegalStateException ex) {
            throw new DownstreamServiceException(
                    "Unable to reach Employee Service for employee validation", ex);
        }
    }
}
