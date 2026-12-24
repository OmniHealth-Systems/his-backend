package com.clinic.Franquicia_service;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;

@SpringBootApplication
@EnableDiscoveryClient
public class FranquiciaServiceApplication {

	public static void main(String[] args) {
		SpringApplication.run(FranquiciaServiceApplication.class, args);
	}

}
