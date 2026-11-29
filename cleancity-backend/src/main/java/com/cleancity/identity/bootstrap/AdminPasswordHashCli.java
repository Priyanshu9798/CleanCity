package com.cleancity.identity.bootstrap;

import java.io.Console;
import java.nio.CharBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

public final class AdminPasswordHashCli {

	public static final String COMMAND_LINE_FLAG = "--generate-super-admin-hash";

	private AdminPasswordHashCli() {
	}

	public static void run() {
		Console console = System.console();
		if (console == null) {
			throw new IllegalStateException(
					"Run this command from an interactive terminal so the password is not echoed or exposed in arguments.");
		}

		char[] password = console.readPassword("Initial SUPER_ADMIN password (at least 12 characters): ");
		if (password == null) {
			throw new IllegalStateException("No password was provided.");
		}
		try {
			int passwordBytes = StandardCharsets.UTF_8.encode(CharBuffer.wrap(password)).remaining();
			if (password.length < 12 || passwordBytes > 72) {
				throw new IllegalArgumentException(
						"The password must be at least 12 characters and no more than 72 UTF-8 bytes.");
			}
			System.out.println(new BCryptPasswordEncoder(12).encode(CharBuffer.wrap(password)));
		} finally {
			Arrays.fill(password, '\0');
		}
	}
}
