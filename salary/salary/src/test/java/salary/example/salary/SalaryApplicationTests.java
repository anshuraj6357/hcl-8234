package salary.example.salary;

import com.hrms.salary.entity.SalaryComponentModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import repository.SalaryComponentRepository;
import salary.example.salary.client.AttendanceClient;
import salary.example.salary.client.AttendanceSummaryInfo;
import salary.example.salary.client.EmployeeClient;
import salary.example.salary.client.EmployeeInfo;
import salary.example.salary.entity.PayrollRecord;
import salary.example.salary.entity.SalarySlip;
import salary.example.salary.exception.DownstreamServiceException;
import salary.example.salary.exception.ResourceNotFoundException;
import salary.example.salary.repository.EmployeeSalaryAssignmentRepository;
import salary.example.salary.repository.PayrollAuditLogRepository;
import salary.example.salary.repository.PayrollRecordRepository;
import salary.example.salary.repository.SalarySlipRepository;
import salary.example.salary.repository.SalaryStructureRepository;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
class SalaryApplicationTests {

    @Autowired
    private WebApplicationContext wac;

    @Autowired
    private SalaryComponentRepository componentRepository;

    @Autowired
    private SalaryStructureRepository structureRepository;

    @Autowired
    private EmployeeSalaryAssignmentRepository assignmentRepository;

    @Autowired
    private PayrollRecordRepository payrollRepository;

    @Autowired
    private PayrollAuditLogRepository auditLogRepository;

    @Autowired
    private SalarySlipRepository slipRepository;

    @MockitoBean
    private EmployeeClient employeeClient;

    @MockitoBean
    private AttendanceClient attendanceClient;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(wac).build();
        slipRepository.deleteAll();
        auditLogRepository.deleteAll();
        payrollRepository.deleteAll();
        assignmentRepository.deleteAll();
        structureRepository.deleteAll();
        componentRepository.deleteAll();

        when(employeeClient.getAndValidateEmployee(eq(1L), anyBoolean()))
                .thenReturn(new EmployeeInfo(1L, "EMP001", "Aarav", "Sharma",
                        "aarav@company.com", "ACTIVE", true));
    }

    @Test
    void componentValidationAndDuplicateCodeRejected() throws Exception {
        // Invalid percentage > 100
        mockMvc.perform(post("/api/salary-components")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "salaryComponent_Code": "BASIC",
                                  "salaryComponent_Name": "Basic Pay",
                                  "salaryComponent_Type": "EARNING",
                                  "salaryComponent_CalculationType": "PERCENTAGE",
                                  "salaryComponent_Value": 120
                                }
                                """))
                .andExpect(status().isBadRequest());

        // Invalid component type
        mockMvc.perform(post("/api/salary-components")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "salaryComponent_Code": "X1",
                                  "salaryComponent_Name": "Invalid",
                                  "salaryComponent_Type": "UNKNOWN",
                                  "salaryComponent_CalculationType": "FIXED",
                                  "salaryComponent_Value": 100
                                }
                                """))
                .andExpect(status().isBadRequest());

        // Valid create
        mockMvc.perform(post("/api/salary-components")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "salaryComponent_Code": "BASIC",
                                  "salaryComponent_Name": "Basic Pay",
                                  "salaryComponent_Type": "EARNING",
                                  "salaryComponent_CalculationType": "PERCENTAGE",
                                  "salaryComponent_Value": 50
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.salaryComponent_Code").value("BASIC"));

        // Duplicate code -> 409 Conflict
        mockMvc.perform(post("/api/salary-components")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "salaryComponent_Code": "BASIC",
                                  "salaryComponent_Name": "Basic Pay Dup",
                                  "salaryComponent_Type": "EARNING",
                                  "salaryComponent_CalculationType": "FIXED",
                                  "salaryComponent_Value": 1000
                                }
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void structureAssignmentPayrollCalculationRecalculationAndPdfSlipFlow() throws Exception {
        // 1. Create components: BASIC (50%), HRA (40% of basic), TA (3000 fixed), PF (12% of basic), PT (200 fixed)
        SalaryComponentModel basic = createComponent("BASIC", "Basic Salary", "EARNING", "PERCENTAGE", "50");
        SalaryComponentModel hra = createComponent("HRA", "House Rent Allowance", "EARNING", "PERCENTAGE", "40");
        SalaryComponentModel ta = createComponent("TA", "Travel Allowance", "EARNING", "FIXED", "3000");
        SalaryComponentModel pf = createComponent("PF", "Provident Fund", "DEDUCTION", "PERCENTAGE", "12");
        SalaryComponentModel pt = createComponent("PT", "Professional Tax", "DEDUCTION", "FIXED", "200");

        // 2. Empty structure cannot be assigned
        mockMvc.perform(post("/api/salary-structures")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "code": "EMPTY_STR", "name": "Empty Structure" }
                                """))
                .andExpect(status().isCreated());
        Long emptyStructureId = structureRepository.findByCodeIgnoreCase("EMPTY_STR").orElseThrow().getId();

        mockMvc.perform(post("/api/employee-salaries")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "employeeId": 1,
                                  "salaryStructure": { "id": %d },
                                  "baseSalary": 60000.00,
                                  "effectiveFrom": "2026-01-01"
                                }
                                """.formatted(emptyStructureId)))
                .andExpect(status().isBadRequest());

        // 3. Create standard structure and attach components
        mockMvc.perform(post("/api/salary-structures")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "code": "STD_IT", "name": "Standard IT Structure" }
                                """))
                .andExpect(status().isCreated());
        Long structureId = structureRepository.findByCodeIgnoreCase("STD_IT").orElseThrow().getId();

        for (SalaryComponentModel comp : new SalaryComponentModel[]{basic, hra, ta, pf, pt}) {
            mockMvc.perform(post("/api/salary-structures/" + structureId + "/components")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    { "salaryComponent": { "salaryComponent_Id": %d } }
                                    """.formatted(comp.getSalaryComponent_Id())))
                    .andExpect(status().isOk());
        }

        // 4. Assign to nonexistent employee -> 404
        when(employeeClient.getAndValidateEmployee(eq(999L), anyBoolean()))
                .thenThrow(new ResourceNotFoundException("Employee not found with ID: 999"));
        mockMvc.perform(post("/api/employee-salaries")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "employeeId": 999,
                                  "salaryStructure": { "id": %d },
                                  "baseSalary": 60000.00,
                                  "effectiveFrom": "2026-01-01"
                                }
                                """.formatted(structureId)))
                .andExpect(status().isNotFound());

        // 5. Assign to employee 1 -> revision 1, then overlap rejected, then newer revision 2 closes rev 1
        mockMvc.perform(post("/api/employee-salaries")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "employeeId": 1,
                                  "salaryStructure": { "id": %d },
                                  "baseSalary": 60000.00,
                                  "effectiveFrom": "2026-01-01",
                                  "revisionReason": "Initial Offer"
                                }
                                """.formatted(structureId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.revisionNumber").value(1));

        // Overlapping start date <= existing effectiveFrom -> 409
        mockMvc.perform(post("/api/employee-salaries")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "employeeId": 1,
                                  "salaryStructure": { "id": %d },
                                  "baseSalary": 65000.00,
                                  "effectiveFrom": "2026-01-01"
                                }
                                """.formatted(structureId)))
                .andExpect(status().isConflict());

        // 6. Mock attendance summary: 1 unpaid leave, 1 half day, 0 absents (FIXED_30_DAYS)
        // BaseGross = 30000 (BASIC) + 12000 (HRA) + 3000 (TA) = 45000.00
        // PerDay = 45000 / 30 = 1500.00
        // UnpaidLeaveDed = 1500.00, HalfDayDed = 750.00, ComponentDed = 3600 (PF) + 200 (PT) = 3800.00
        // TotalDed = 6050.00, ProratedGross = 42750.00, NetSalary = 38950.00
        when(attendanceClient.getMonthlySummary(1L, 2026, 12))
                .thenReturn(new AttendanceSummaryInfo(
                        1L, 2026, 12, 31,
                        20, 0, 1, 2, 1, 1, 6, 0,
                        new BigDecimal("164.00"), new BigDecimal("29.50")));

        mockMvc.perform(post("/api/payroll/generate")
                        .param("employeeId", "1")
                        .param("year", "2026")
                        .param("month", "12")
                        .param("processedBy", "HR_ADMIN"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.baseGrossSalary").value(45000.00))
                .andExpect(jsonPath("$.unpaidLeaveDeduction").value(1500.00))
                .andExpect(jsonPath("$.halfDayDeduction").value(750.00))
                .andExpect(jsonPath("$.componentDeductions").value(3800.00))
                .andExpect(jsonPath("$.totalDeductions").value(6050.00))
                .andExpect(jsonPath("$.proratedGrossSalary").value(42750.00))
                .andExpect(jsonPath("$.netSalary").value(38950.00));

        // Duplicate payroll for same employee & period -> 409
        mockMvc.perform(post("/api/payroll/generate")
                        .param("employeeId", "1")
                        .param("year", "2026")
                        .param("month", "12"))
                .andExpect(status().isConflict());

        PayrollRecord payroll = payrollRepository
                .findByEmployeeIdAndPayrollYearAndPayrollMonth(1L, 2026, 12)
                .orElseThrow();

        // Unauthorized recalculation -> 403
        mockMvc.perform(post("/api/payroll/" + payroll.getId() + "/recalculate"))
                .andExpect(status().isForbidden());

        // Authorized recalculation -> 200 & version 2
        mockMvc.perform(post("/api/payroll/" + payroll.getId() + "/recalculate")
                        .header("X-User-Role", "ADMIN")
                        .param("reason", "Verified attendance adjustment"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RECALCULATED"))
                .andExpect(jsonPath("$.version").value(2));

        mockMvc.perform(get("/api/payroll/" + payroll.getId() + "/audit"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        // 7. Generate Salary Slip + Payment status + PDF download
        mockMvc.perform(post("/api/salary-slips/generate/" + payroll.getId()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.netSalary").value(38950.00))
                .andExpect(jsonPath("$.paymentStatus").value("PENDING"));

        SalarySlip slip = slipRepository.findByPayrollRecordId(payroll.getId()).orElseThrow();

        mockMvc.perform(patch("/api/salary-slips/" + slip.getId() + "/payment-status")
                        .header("X-User-Role", "HR")
                        .param("paymentStatus", "PAID")
                        .param("paymentReference", "NEFT-202612-001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paymentStatus").value("PAID"));

        MvcResult pdfResult = mockMvc.perform(get("/api/salary-slips/" + slip.getId() + "/pdf"))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn();

        byte[] pdfBytes = pdfResult.getResponse().getContentAsByteArray();
        assertThat(new String(pdfBytes, 0, 4, StandardCharsets.US_ASCII)).isEqualTo("%PDF");
    }

    @Test
    void missingDownstreamAttendanceServiceReturnsServiceUnavailable() throws Exception {
        SalaryComponentModel basic = createComponent("BASIC_ONLY", "Basic", "EARNING", "FIXED", "30000");
        mockMvc.perform(post("/api/salary-structures")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "code": "BASIC_STR", "name": "Basic Structure" }
                                """))
                .andExpect(status().isCreated());
        Long structureId = structureRepository.findByCodeIgnoreCase("BASIC_STR").orElseThrow().getId();

        mockMvc.perform(post("/api/salary-structures/" + structureId + "/components")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                { "salaryComponent": { "salaryComponent_Id": %d } }
                                """.formatted(basic.getSalaryComponent_Id())))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/employee-salaries")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "employeeId": 1,
                                  "salaryStructure": { "id": %d },
                                  "baseSalary": 30000.00,
                                  "effectiveFrom": "2026-01-01"
                                }
                                """.formatted(structureId)))
                .andExpect(status().isCreated());

        when(attendanceClient.getMonthlySummary(1L, 2026, 11))
                .thenThrow(new DownstreamServiceException("Attendance Service unavailable"));

        mockMvc.perform(post("/api/payroll/generate")
                        .param("employeeId", "1")
                        .param("year", "2026")
                        .param("month", "11"))
                .andExpect(status().isServiceUnavailable());
    }

    private SalaryComponentModel createComponent(
            String code, String name, String type, String calcType, String value) {
        SalaryComponentModel m = new SalaryComponentModel();
        m.setSalaryComponent_Code(code);
        m.setSalaryComponent_Name(name);
        m.setSalaryComponent_Type(type);
        m.setSalaryComponent_CalculationType(calcType);
        m.setSalaryComponent_Value(new BigDecimal(value));
        m.setActive(true);
        return componentRepository.save(m);
    }
}
