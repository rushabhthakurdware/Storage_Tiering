package com.example.StorageTieringProject;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling; // 1. IMPORT THIS

@SpringBootApplication
@EnableScheduling
public class StorageTieringProjectApplication {

	public static void main(String[] args) {
		SpringApplication.run(StorageTieringProjectApplication.class, args);
	}
}