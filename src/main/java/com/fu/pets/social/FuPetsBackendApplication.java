package com.fu.pets.social;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class FuPetsBackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(FuPetsBackendApplication.class, args);
	}

}
