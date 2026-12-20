package com.petsalud.backendpetsalud;
import org.springframework.scheduling.annotation.EnableScheduling;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@EnableScheduling
@SpringBootApplication
public class BackendpetsaludApplication {

	public static void main(String[] args) {
		SpringApplication.run(BackendpetsaludApplication.class, args);
	}

}
