package com.github.matheusmarqs1.study_slot;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class StudySlotApplication {

	public static void main(String[] args) {
		SpringApplication.run(StudySlotApplication.class, args);
	}

}
