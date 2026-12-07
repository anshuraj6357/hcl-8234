package employee.example.employee;

import employee.example.employee.entity.Department;
import employee.example.employee.entity.Designation;
import employee.example.employee.entity.Employee;
import employee.example.employee.entity.EmployeeStatus;
import employee.example.employee.entity.EmploymentType;
import employee.example.employee.repository.DepartmentRepository;
import employee.example.employee.repository.DesignationRepository;
import employee.example.employee.repository.EmployeeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@ActiveProfiles("test")
class EmployeeApplicationTests {

    @Autowired
    private WebApplicationContext wac;

    @Autowired
    private EmployeeRepository employeeRepository;

    @Autowired
    private DepartmentRepository departmentRepository;

    @Autowired
    private DesignationRepository designationRepository;

    private MockMvc mockMvc;
    private Department engDept;
    private Designation devDesig;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(wac).build();
        employeeRepository.deleteAll();
        departmentRepository.deleteAll();
        designationRepository.deleteAll();

        Department d = new Department();
        d.setCode("ENG");
        d.setName("Engineering");
        engDept = departmentRepository.save(d);

        Designation g = new Designation();
        g.setCode("SDE2");
        g.setTitle("Software Engineer II");
        g.setLevel("L4");
        devDesig = designationRepository.save(g);
    }

    @Test
    void contextLoads() {
        assertThat(employeeRepository).isNotNull();
    }

    @Test
    void createSearchUpdateActivateDeactivateAndDeleteEmployee() throws Exception {
        String createPayload = """
                {
                  "employeeCode": "EMP001",
                  "firstName": "Aarav",
                  "lastName": "Sharma",
                  "email": "aarav.sharma@company.com",
                  "phone": "+91-9876543210",
                  "city": "Bengaluru",
                  "country": "India",
                  "joiningDate": "2025-01-15",
                  "department": { "id": %d },
                  "designation": { "id": %d },
                  "employmentType": "FULL_TIME",
                  "workLocation": "Bengaluru HQ"
                }
                """.formatted(engDept.getId(), devDesig.getId());

        mockMvc.perform(post("/api/employees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createPayload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.employeeCode").value("EMP001"))
                .andExpect(jsonPath("$.department.name").value("Engineering"))
                .andExpect(jsonPath("$.designation.title").value("Software Engineer II"))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.active").value(true));

        Employee saved = employeeRepository.findByEmployeeCodeIgnoreCase("EMP001").orElseThrow();

        mockMvc.perform(get("/api/employees/" + saved.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("aarav.sharma@company.com"));

        mockMvc.perform(get("/api/employees/code/EMP001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.firstName").value("Aarav"));

        mockMvc.perform(get("/api/employees/search")
                        .param("keyword", "Aarav")
                        .param("departmentId", engDept.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));

        mockMvc.perform(patch("/api/employees/" + saved.getId() + "/deactivate"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false))
                .andExpect(jsonPath("$.status").value("INACTIVE"));

        mockMvc.perform(patch("/api/employees/" + saved.getId() + "/activate"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(true))
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        mockMvc.perform(patch("/api/employees/" + saved.getId() + "/status")
                        .param("status", "ON_LEAVE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ON_LEAVE"));

        mockMvc.perform(delete("/api/employees/" + saved.getId()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/employees/" + saved.getId()))
                .andExpect(status().isNotFound());
    }

    @Test
    void duplicateEmployeeCodeAndEmailReturnConflict() throws Exception {
        Employee existing = new Employee();
        existing.setEmployeeCode("EMP100");
        existing.setFirstName("Priya");
        existing.setLastName("Verma");
        existing.setEmail("priya@company.com");
        existing.setPhone("9999999999");
        existing.setJoiningDate(LocalDate.of(2024, 6, 1));
        existing.setEmploymentType(EmploymentType.FULL_TIME);
        existing.setStatus(EmployeeStatus.ACTIVE);
        employeeRepository.save(existing);

        String duplicateCodePayload = """
                {
                  "employeeCode": "EMP100",
                  "firstName": "Other",
                  "lastName": "User",
                  "email": "other@company.com",
                  "phone": "8888888888",
                  "joiningDate": "2025-02-01"
                }
                """;
        mockMvc.perform(post("/api/employees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(duplicateCodePayload))
                .andExpect(status().isConflict());

        String duplicateEmailPayload = """
                {
                  "employeeCode": "EMP101",
                  "firstName": "Other",
                  "lastName": "User",
                  "email": "priya@company.com",
                  "phone": "8888888888",
                  "joiningDate": "2025-02-01"
                }
                """;
        mockMvc.perform(post("/api/employees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(duplicateEmailPayload))
                .andExpect(status().isConflict());
    }

    @Test
    void invalidPayloadReturnsBadRequestAndMissingIdReturnsNotFound() throws Exception {
        String invalidPayload = """
                {
                  "employeeCode": "",
                  "firstName": "",
                  "email": "not-an-email"
                }
                """;
        mockMvc.perform(post("/api/employees")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidPayload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors").exists());

        mockMvc.perform(get("/api/employees/99999"))
                .andExpect(status().isNotFound());
    }
}
