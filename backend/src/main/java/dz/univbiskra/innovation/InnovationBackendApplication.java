package dz.univbiskra.innovation;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.servers.Server;

@SpringBootApplication
@OpenAPIDefinition(
		info = @Info(
				title = "Innovation Biskra API",
				version = "1.0.0",
				description = "Versioned REST API for the Innovation Biskra platform."),
		servers = @Server(url = "/api/v1"))
public class InnovationBackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(InnovationBackendApplication.class, args);
	}

}
