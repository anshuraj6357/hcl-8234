package attendance.example.attenadance.client;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class EmployeeInfo {
    private Long id;
    private String employeeCode;
    private String firstName;
    private String lastName;
    private String email;
    private String status;
    private Boolean active;
}
