package com.cleancity;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import com.cleancity.identity.bootstrap.AdminPasswordHashCli;

@SpringBootApplication
public class CleanCityBackendApplication {

	public static void main(String[] args) {
		if (args.length == 1 && AdminPasswordHashCli.COMMAND_LINE_FLAG.equals(args[0])) {
			AdminPasswordHashCli.run();
			return;
		}
		SpringApplication.run(CleanCityBackendApplication.class, args);
	}

}
