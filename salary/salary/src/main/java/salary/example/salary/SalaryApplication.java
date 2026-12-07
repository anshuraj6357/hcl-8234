package salary.example.salary;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication(scanBasePackages = {
		"salary.example.salary",
		"controller",
		"service",
		"repository"
})
@EntityScan(basePackages = {
		"com.hrms.salary.entity",
		"salary.example.salary.entity"
})
@EnableJpaRepositories(basePackages = {
		"repository",
		"salary.example.salary.repository"
})
public class SalaryApplication {

	public static void main(String[] args) {
		SpringApplication.run(SalaryApplication.class, args);
	}

}
