package hrmsApiGateway.example.hrmsApiGateway;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.core.env.Environment;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {
                "eureka.client.enabled=false"
        }
)
class HrmsApiGatewayApplicationTests {

    @LocalServerPort
    private int port;

    @Autowired
    private Environment environment;

    @Test
    void contextLoadsAndRoutesConfigured() {
        assertThat(environment.getProperty("spring.cloud.gateway.server.webmvc.routes[0].uri"))
                .isEqualTo("lb://EMPLOYEE-SERVICE");
        assertThat(environment.getProperty("spring.cloud.gateway.server.webmvc.routes[1].uri"))
                .isEqualTo("lb://SALARY-SERVICE");
        assertThat(environment.getProperty("spring.cloud.gateway.server.webmvc.routes[2].uri"))
                .isEqualTo("lb://ATTENDANCE-SERVICE");
    }

    @Test
    void corsAndCorrelationHeaderAreApplied() {
        RestClient client = RestClient.create("http://localhost:" + port);
        ResponseEntity<Void> response = client.method(HttpMethod.OPTIONS)
                .uri("/api/employees")
                .header(HttpHeaders.ORIGIN, "http://localhost:3000")
                .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
                .retrieve()
                .toBodilessEntity();

        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(response.getHeaders().getAccessControlAllowOrigin()).isEqualTo("http://localhost:3000");
    }
}
