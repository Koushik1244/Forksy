package com.forksy.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class ForksyBackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(ForksyBackendApplication.class, args);
	}

}
