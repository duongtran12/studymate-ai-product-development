package com.tritagon.studymate;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class StudymateApplication {

	public static void main(String[] args) {
		SpringApplication.run(StudymateApplication.class, args);
	}

}
