package com.cleancity.identity.api;

import jakarta.validation.Valid;

import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AdminInvitationAcceptanceController {

	private final AdminUserProvisioningService provisioningService;

	public AdminInvitationAcceptanceController(AdminUserProvisioningService provisioningService) {
		this.provisioningService = provisioningService;
	}

	@GetMapping(value = "/accept-admin-invitation", produces = MediaType.TEXT_HTML_VALUE)
	public ResponseEntity<String> invitationForm() {
		String page = """
				<!doctype html>
				<html lang="en">
				<head>
					<meta charset="utf-8">
					<meta name="viewport" content="width=device-width, initial-scale=1">
					<meta name="referrer" content="no-referrer">
					<title>Accept CleanCity administrator invitation</title>
					<style>
						body{font:16px system-ui,sans-serif;max-width:34rem;margin:3rem auto;padding:0 1rem;color:#173b2c}
						label{display:block;margin:1rem 0}input{box-sizing:border-box;width:100%;padding:.7rem}
						button{padding:.7rem 1rem;background:#176b45;color:white;border:0;border-radius:.3rem}
						[role=status]{min-height:1.5rem}
					</style>
				</head>
				<body>
					<main>
						<h1>Accept your CleanCity invitation</h1>
						<p>Choose a password to activate your administrator account.</p>
						<noscript><p>This secure invitation form requires JavaScript. Enable it and reload the invitation link.</p></noscript>
						<form id="invitation-form" method="post" action="/api/auth/accept-admin-invitation">
							<label>Password
								<input id="password" type="password" autocomplete="new-password"
									minlength="12" maxlength="128" required>
							</label>
							<label>Confirm password
								<input id="confirmation" type="password" autocomplete="new-password"
									minlength="12" maxlength="128" required>
							</label>
							<button id="submit" type="submit">Set password and activate account</button>
						</form>
						<p id="message" role="status" aria-live="polite"></p>
					</main>
					<script>
						const token = new URLSearchParams(location.search).get('token') || '';
						history.replaceState(null, '', location.pathname);
						const form = document.getElementById('invitation-form');
						const message = document.getElementById('message');
						if (!token) {
							message.textContent = 'This invitation link is missing its token. Ask your administrator to send a new one.';
							document.getElementById('submit').disabled = true;
						}
						form.addEventListener('submit', async event => {
							event.preventDefault();
							const password = document.getElementById('password').value;
							if (password !== document.getElementById('confirmation').value) {
								message.textContent = 'The passwords do not match.';
								return;
							}
							const submit = document.getElementById('submit');
							submit.disabled = true;
							message.textContent = 'Activating your account...';
							try {
								const csrfResponse = await fetch('/api/auth/csrf', {credentials: 'same-origin'});
								if (!csrfResponse.ok) throw new Error('Could not start a secure session. Try again.');
								const csrf = await csrfResponse.json();
								const response = await fetch('/api/auth/accept-admin-invitation', {
									method: 'POST',
									credentials: 'same-origin',
									headers: {'Content-Type': 'application/json', [csrf.headerName]: csrf.token},
									body: JSON.stringify({token, password})
								});
								const result = await response.json();
								if (!response.ok) throw new Error(result.message || 'This invitation is invalid or has expired.');
								form.hidden = true;
								message.textContent = result.message;
							} catch (error) {
								message.textContent = error.message || 'Could not accept this invitation. Try again.';
								submit.disabled = false;
							}
						});
					</script>
				</body>
				</html>
				""";
		return ResponseEntity.ok()
				.contentType(MediaType.TEXT_HTML)
				.header(HttpHeaders.CACHE_CONTROL, "no-store")
				.header("Referrer-Policy", "no-referrer")
				.header("X-Content-Type-Options", "nosniff")
				.header(
						"Content-Security-Policy",
						"default-src 'none'; script-src 'unsafe-inline'; style-src 'unsafe-inline'; connect-src 'self'; base-uri 'none'; form-action 'self'; frame-ancestors 'none'")
				.body(page);
	}

	@PostMapping("/accept-admin-invitation")
	public AdminInvitationAcceptedResponse accept(
			@Valid @RequestBody AcceptAdminInvitationRequest request) {
		return provisioningService.accept(request);
	}
}
