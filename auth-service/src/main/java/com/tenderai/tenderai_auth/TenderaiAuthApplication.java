package com.tenderai.tenderai_auth;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class TenderaiAuthApplication {
	public static void main(String[] args) {
		SpringApplication.run(TenderaiAuthApplication.class, args);
	}
}
