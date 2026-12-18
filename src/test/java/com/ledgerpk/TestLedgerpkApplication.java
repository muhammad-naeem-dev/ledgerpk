package com.ledgerpk;

import org.springframework.boot.SpringApplication;

public class TestLedgerpkApplication {

	public static void main(String[] args) {
		SpringApplication.from(LedgerpkApplication::main).with(TestcontainersConfiguration.class).run(args);
	}

}
