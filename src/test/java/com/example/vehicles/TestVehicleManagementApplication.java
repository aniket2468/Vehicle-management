package com.example.vehicles;

import org.springframework.boot.SpringApplication;

public class TestVehicleManagementApplication {

	public static void main(String[] args) {
		SpringApplication.from(VehicleManagementApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
