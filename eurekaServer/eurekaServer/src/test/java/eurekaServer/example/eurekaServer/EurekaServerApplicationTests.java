package eurekaServer.example.eurekaServer;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class EurekaServerApplicationTests {

	@LocalServerPort
	private int port;

	@Test
	void contextLoads() {
	}

	@Test
	void eurekaDashboardAndRegistryEndpointRespond() {
		RestClient client = RestClient.create("http://localhost:" + port);

		ResponseEntity<String> dashboard = client.get()
				.uri("/")
				.retrieve()
				.toEntity(String.class);
		assertThat(dashboard.getStatusCode()).isEqualTo(HttpStatus.OK);
		assertThat(dashboard.getBody()).contains("Eureka");

		ResponseEntity<String> apps = client.get()
				.uri("/eureka/apps")
				.retrieve()
				.toEntity(String.class);
		assertThat(apps.getStatusCode()).isEqualTo(HttpStatus.OK);
	}

}
