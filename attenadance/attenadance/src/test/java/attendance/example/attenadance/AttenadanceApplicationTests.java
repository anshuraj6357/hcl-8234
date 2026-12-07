package attendance.example.attenadance;

import attendance.example.attenadance.client.EmployeeClient;
import attendance.example.attenadance.client.EmployeeInfo;
import attendance.example.attenadance.exception.DownstreamServiceException;
import attendance.example.attenadance.exception.ResourceNotFoundException;
import attendance.example.attenadance.repository.AttendanceRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
class AttenadanceApplicationTests {

    @Autowired
    private WebApplicationContext wac;

    @Autowired
    private AttendanceRepository attendanceRepository;

    @MockitoBean
    private EmployeeClient employeeClient;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(wac).build();
        attendanceRepository.deleteAll();

        EmployeeInfo emp1 = new EmployeeInfo(1L, "EMP001", "Aarav", "Sharma",
                "aarav@company.com", "ACTIVE", true);
        when(employeeClient.getAndValidateEmployee(eq(1L), anyBoolean())).thenReturn(emp1);
    }

    @Test
    void checkInTwicePreventedAndLateArrivalCalculated() throws Exception {
        String checkInPayload = """
                {
                  "employeeId": 1,
                  "attendanceDate": "2026-12-01",
                  "checkInTime": "2026-12-01T10:00:00"
                }
                """;

        mockMvc.perform(post("/api/attendance/check-in")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(checkInPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.lateArrival").value(true))
                .andExpect(jsonPath("$.lateMinutes").value(30))
                .andExpect(jsonPath("$.status").value("PRESENT"));

        // Duplicate check-in on same date
        mockMvc.perform(post("/api/attendance/check-in")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(checkInPayload))
                .andExpect(status().isConflict());
    }

    @Test
    void checkOutRulesAndWorkingHoursCalculation() throws Exception {
        // Check-out without check-in
        mockMvc.perform(post("/api/attendance/check-out")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "employeeId": 1, "attendanceDate": "2026-12-02", "checkOutTime": "2026-12-02T18:00:00" }
                                """))
                .andExpect(status().isBadRequest());

        // Check in on time
        mockMvc.perform(post("/api/attendance/check-in")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "employeeId": 1, "attendanceDate": "2026-12-02", "checkInTime": "2026-12-02T09:30:00" }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.lateArrival").value(false));

        // Check-out before check-in rejected
        mockMvc.perform(post("/api/attendance/check-out")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "employeeId": 1, "attendanceDate": "2026-12-02", "checkOutTime": "2026-12-02T08:30:00" }
                                """))
                .andExpect(status().isBadRequest());

        // Valid check-out after 8.5 hours
        mockMvc.perform(post("/api/attendance/check-out")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "employeeId": 1, "attendanceDate": "2026-12-02", "checkOutTime": "2026-12-02T18:00:00" }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.workingHours").value(8.50))
                .andExpect(jsonPath("$.status").value("PRESENT"));
    }

    @Test
    void manualAttendanceAuthorizationDuplicateInvalidStatusAndMonthlySummary() throws Exception {
        // Unauthorized without HR/ADMIN role
        mockMvc.perform(post("/api/attendance/manual")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "employeeId": 1, "attendanceDate": "2026-12-03", "status": "ABSENT" }
                                """))
                .andExpect(status().isForbidden());

        // Invalid status
        mockMvc.perform(post("/api/attendance/manual")
                        .header("X-User-Role", "HR")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "employeeId": 1, "attendanceDate": "2026-12-03", "status": "INVALID_STATUS" }
                                """))
                .andExpect(status().isBadRequest());

        // Mark PRESENT, HALF_DAY, PAID_LEAVE, UNPAID_LEAVE, HOLIDAY, WEEK_OFF, ABSENT
        String[] payloads = {
                """
                { "employeeId": 1, "attendanceDate": "2026-12-03", "status": "PRESENT", "checkInTime": "2026-12-03T09:30:00", "checkOutTime": "2026-12-03T18:00:00" }
                """,
                """
                { "employeeId": 1, "attendanceDate": "2026-12-04", "status": "HALF_DAY", "checkInTime": "2026-12-04T09:30:00", "checkOutTime": "2026-12-04T13:00:00" }
                """,
                """
                { "employeeId": 1, "attendanceDate": "2026-12-05", "status": "WEEK_OFF" }
                """,
                """
                { "employeeId": 1, "attendanceDate": "2026-12-06", "status": "HOLIDAY" }
                """,
                """
                { "employeeId": 1, "attendanceDate": "2026-12-07", "status": "LEAVE", "leaveType": "PAID_LEAVE" }
                """,
                """
                { "employeeId": 1, "attendanceDate": "2026-12-08", "status": "LEAVE", "leaveType": "UNPAID_LEAVE" }
                """,
                """
                { "employeeId": 1, "attendanceDate": "2026-12-09", "status": "ABSENT" }
                """
        };
        for (String payload : payloads) {
            mockMvc.perform(post("/api/attendance/manual")
                            .header("X-User-Role", "HR")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(payload))
                    .andExpect(status().isCreated());
        }

        // Duplicate on same date
        mockMvc.perform(post("/api/attendance/manual")
                        .header("X-User-Role", "ADMIN")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payloads[0]))
                .andExpect(status().isConflict());

        // Monthly summary verification: present=1, absent=1, half=1, paidLeave=1, unpaidLeave=1, holiday=1, weekOff=1 => payable=4.5
        mockMvc.perform(get("/api/attendance/summary/1")
                        .param("year", "2026")
                        .param("month", "12"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.presentDays").value(1))
                .andExpect(jsonPath("$.absentDays").value(1))
                .andExpect(jsonPath("$.halfDays").value(1))
                .andExpect(jsonPath("$.paidLeaves").value(1))
                .andExpect(jsonPath("$.unpaidLeaves").value(1))
                .andExpect(jsonPath("$.holidays").value(1))
                .andExpect(jsonPath("$.weekOffs").value(1))
                .andExpect(jsonPath("$.payableDays").value(4.50));
    }

    @Test
    void missingEmployeeAndDownstreamFailureHandledCleanly() throws Exception {
        when(employeeClient.getAndValidateEmployee(eq(999L), anyBoolean()))
                .thenThrow(new ResourceNotFoundException("Employee not found with ID: 999"));
        when(employeeClient.getAndValidateEmployee(eq(503L), anyBoolean()))
                .thenThrow(new DownstreamServiceException("Employee Service unavailable"));

        mockMvc.perform(post("/api/attendance/check-in")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "employeeId": 999 }
                                """))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/attendance/check-in")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "employeeId": 503 }
                                """))
                .andExpect(status().isServiceUnavailable());
    }
}
