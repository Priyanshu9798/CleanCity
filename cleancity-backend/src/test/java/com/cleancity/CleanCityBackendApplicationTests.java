package com.cleancity;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;

import java.time.LocalDate;
import java.time.ZoneId;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.mock.web.MockHttpSession;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;

import com.cleancity.common.api.ApiExceptionHandler;
import com.cleancity.common.api.HealthController;
import com.cleancity.address.api.AddressController;
import com.cleancity.address.api.AddressResponse;
import com.cleancity.address.api.AddressService;
import com.cleancity.identity.api.AuthController;
import com.cleancity.identity.api.AdminInvitationAcceptedResponse;
import com.cleancity.identity.api.AdminInvitationAcceptanceController;
import com.cleancity.identity.api.AdminUserProvisioningService;
import com.cleancity.identity.api.AdminUsersController;
import com.cleancity.identity.api.AccountDeletionService;
import com.cleancity.identity.api.ChangePasswordRequest;
import com.cleancity.identity.api.CurrentUserController;
import com.cleancity.identity.api.EmailVerificationController;
import com.cleancity.identity.api.EmailVerificationService;
import com.cleancity.identity.api.PasswordResetController;
import com.cleancity.identity.api.PasswordResetService;
import com.cleancity.identity.api.RegistrationAcceptedResponse;
import com.cleancity.identity.api.RegistrationController;
import com.cleancity.identity.api.RegistrationService;
import com.cleancity.identity.api.RegisterWorkerRequest;
import com.cleancity.identity.api.SessionUserResponse;
import com.cleancity.identity.api.UpdateProfileRequest;
import com.cleancity.identity.api.UserProfileService;
import com.cleancity.identity.model.AccountStatus;
import com.cleancity.identity.model.Role;
import com.cleancity.identity.model.UserAccount;
import com.cleancity.identity.security.CleanCityUserDetails;
import com.cleancity.identity.email.EmailDeliveryException;
import com.cleancity.municipality.api.MunicipalityResponse;
import com.cleancity.municipality.api.PublicMunicipalityController;
import com.cleancity.municipality.api.PublicMunicipalityService;
import com.cleancity.municipality.api.WardResponse;
import com.cleancity.pickup.api.CreatePickupRequest;
import com.cleancity.pickup.api.PickupController;
import com.cleancity.pickup.api.AdminDispatchController;
import com.cleancity.pickup.api.DispatchService;
import com.cleancity.pickup.api.PickupPageResponse;
import com.cleancity.pickup.api.PickupResponse;
import com.cleancity.pickup.api.PickupService;
import com.cleancity.pickup.api.WorkerTaskController;
import com.cleancity.pickup.api.CollectionCompletionService;
import com.cleancity.pickup.api.CollectionVerificationService;
import com.cleancity.pickup.api.WorkerCollectionService;
import com.cleancity.pickup.api.WorkerCollectionController;
import com.cleancity.scheduling.api.SlotAvailabilityResponse;
import com.cleancity.scheduling.api.SlotCapacityController;
import com.cleancity.scheduling.api.SlotCapacityRequest;
import com.cleancity.scheduling.api.SlotCapacityResponse;
import com.cleancity.scheduling.api.SlotCapacityService;
import com.cleancity.scheduling.model.PickupSlot;
import com.cleancity.security.CsrfController;
import com.cleancity.security.SecurityConfiguration;
import com.cleancity.worker.api.AdminApprovalsController;
import com.cleancity.worker.api.WorkerApplicationController;
import com.cleancity.worker.api.WorkerApplicationService;
import com.cleancity.worker.api.WorkerShiftController;
import com.cleancity.worker.api.WorkerShiftService;

@WebMvcTest(controllers = {
		HealthController.class,
		CsrfController.class,
		PublicMunicipalityController.class,
		AddressController.class,
		SlotCapacityController.class,
		PickupController.class,
		AuthController.class,
		CurrentUserController.class,
		RegistrationController.class,
		EmailVerificationController.class,
		PasswordResetController.class,
		AdminInvitationAcceptanceController.class,
		AdminUsersController.class,
		WorkerApplicationController.class,
		AdminApprovalsController.class,
		AdminDispatchController.class,
		WorkerTaskController.class,
		WorkerCollectionController.class,
		WorkerShiftController.class
})
@Import({SecurityConfiguration.class, ApiExceptionHandler.class})
class CleanCityBackendApplicationTests {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private AuthenticationManager authenticationManager;

	@MockitoBean
	private RegistrationService registrationService;

	@MockitoBean
	private EmailVerificationService emailVerificationService;

	@MockitoBean
	private AdminUserProvisioningService adminUserProvisioningService;

	@MockitoBean
	private UserProfileService userProfileService;

	@MockitoBean
	private AccountDeletionService accountDeletionService;

	@MockitoBean
	private PasswordResetService passwordResetService;

	@MockitoBean
	private PublicMunicipalityService publicMunicipalityService;

	@MockitoBean
	private AddressService addressService;

	@MockitoBean
	private SlotCapacityService slotCapacityService;

	@MockitoBean
	private PickupService pickupService;

	@MockitoBean
	private WorkerApplicationService workerApplicationService;

	@MockitoBean
	private DispatchService dispatchService;

	@MockitoBean
	private CollectionVerificationService collectionVerificationService;

	@MockitoBean
	private CollectionCompletionService collectionCompletionService;

	@MockitoBean
	private WorkerCollectionService workerCollectionService;

	@MockitoBean
	private WorkerShiftService workerShiftService;

	@Test
	void healthEndpointIsPublic() throws Exception {
		mockMvc.perform(get("/api/health"))
				.andExpect(status().isOk())
				.andExpect(content().json("{\"status\":\"UP\"}"));
	}

	@Test
	void municipalityAndWardDirectoriesArePublic() throws Exception {
		when(publicMunicipalityService.listMunicipalities())
				.thenReturn(java.util.List.of(new MunicipalityResponse(1L, "BHOPAL-DEMO", "Bhopal (Demo)")));
		when(publicMunicipalityService.listWards(1L))
				.thenReturn(java.util.List.of(new WardResponse(48L, 1L, "48", "Ward 48 (Demo)")));

		mockMvc.perform(get("/api/public/municipalities"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].id").value(1))
				.andExpect(jsonPath("$[0].name").value("Bhopal (Demo)"));
		mockMvc.perform(get("/api/public/municipalities/1/wards"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].id").value(48))
				.andExpect(jsonPath("$[0].municipalityId").value(1));
	}

	@Test
	void publicDirectoryReturnsNotFoundForUnknownMunicipality() throws Exception {
		when(publicMunicipalityService.listWards(999L))
				.thenThrow(new com.cleancity.municipality.api.MunicipalityNotFoundException());

		mockMvc.perform(get("/api/public/municipalities/999/wards"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.code").value("MUNICIPALITY_NOT_FOUND"));
	}

	@Test
	void addressRoutesRequireCitizenAndCsrfForWrites() throws Exception {
		mockMvc.perform(get("/api/addresses"))
				.andExpect(status().isUnauthorized());

		mockMvc.perform(get("/api/addresses").with(
						org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user(
								"worker").roles("WORKER")))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/api/addresses").with(
						org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user(
								activeUser())))
				.andExpect(status().isOk())
				.andExpect(content().json("[]"));

		mockMvc.perform(post("/api/addresses")
						.with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user(
								activeUser()))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"label":"Home","address":"Example street","wardId":48}
								"""))
				.andExpect(status().isForbidden());
	}

	@Test
	void addressCreateValidatesRequestAndReturnsCreatedResource() throws Exception {
		AddressResponse address = new AddressResponse(
				"address-1", "Home", "Example street", 1L, 48L, null, null);
		when(addressService.create(any(), any())).thenReturn(address);

		mockMvc.perform(post("/api/addresses")
						.with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user(
								activeUser()))
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"label":"Home","address":"Example street","wardId":48}
								"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").value("address-1"))
				.andExpect(jsonPath("$.wardId").value(48));

		mockMvc.perform(post("/api/addresses")
						.with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user(
								activeUser()))
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"label":"","address":"Example street","wardId":0}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.fieldErrors.label").exists())
				.andExpect(jsonPath("$.fieldErrors.wardId").exists());
		verify(addressService).create(any(), any());
	}

	@Test
	void availabilityRequiresCitizenAndReturnsManagerConfiguredSlots() throws Exception {
		LocalDate date = tomorrow();
		when(slotCapacityService.citizenAvailability(any(), eq(48L), eq(date)))
				.thenReturn(java.util.List.of(new SlotAvailabilityResponse(
						48L, date, "MORNING", "Morning", true, 10, 4, 6, true)));

		mockMvc.perform(get("/api/slots/availability")
						.param("wardId", "48")
						.param("date", date.toString()))
				.andExpect(status().isUnauthorized());
		mockMvc.perform(get("/api/slots/availability")
						.with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user(
								"worker").roles("WORKER"))
						.param("wardId", "48")
						.param("date", date.toString()))
				.andExpect(status().isForbidden());
		mockMvc.perform(get("/api/slots/availability")
						.with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user(
								activeUser()))
						.param("wardId", "48")
						.param("date", date.toString()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[0].slotId").value("MORNING"))
				.andExpect(jsonPath("$[0].remaining").value(6));
	}

	@Test
	void onlyScopedManagersCanConfigureCapacityAndWritesRequireCsrf() throws Exception {
		LocalDate date = tomorrow();
		when(slotCapacityService.configure(any(), any()))
				.thenReturn(new SlotCapacityResponse(48L, date, "MORNING", "Morning", 10, 0, 10));

		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put(
						"/api/admin/slot-capacity")
						.with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user(
								activeUser()))
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"wardId":48,"date":"%s","slotId":"MORNING","capacity":10}
								""".formatted(date)))
				.andExpect(status().isForbidden());

		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put(
						"/api/admin/slot-capacity")
						.with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user(
								managerUser()))
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"wardId":48,"date":"%s","slotId":"MORNING","capacity":10}
								""".formatted(date)))
				.andExpect(status().isForbidden());

		mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put(
						"/api/admin/slot-capacity")
						.with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user(
								managerUser()))
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"wardId":48,"date":"%s","slotId":"MORNING","capacity":10}
								""".formatted(date)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.capacity").value(10));
		verify(slotCapacityService).configure(any(), any());
	}

	@Test
	void pickupCreationRequiresIdempotencyKeyAndReturnsCreatedResponse() throws Exception {
		LocalDate date = tomorrow();
		PickupResponse response = new PickupResponse(
				"pickup-1",
				"address-1",
				1L,
				48L,
				"Wet",
				date,
				"MORNING",
				"Morning",
				"PENDING",
				null,
				null,
				null,
				java.util.List.of());
		when(pickupService.create(any(), any(), eq("request-1"))).thenReturn(response);

		mockMvc.perform(post("/api/pickup-requests")
						.with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user(
								activeUser()))
						.with(csrf())
						.header("Idempotency-Key", "request-1")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"addressId":"address-1","category":"Wet","date":"%s","slotId":"MORNING"}
								""".formatted(date)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").value("pickup-1"))
				.andExpect(jsonPath("$.status").value("PENDING"))
				.andExpect(jsonPath("$.wardId").value(48));

		mockMvc.perform(get("/api/pickup-requests")
						.with(org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user(
								activeUser())))
				.andExpect(status().isOk());

		verify(pickupService).create(any(), any(), eq("request-1"));
	}

	@Test
	void dispatchRoutesAreRestrictedToManagersAndActiveWorkers() throws Exception {
		mockMvc.perform(get("/api/admin/requests")
						.with(authentication(authenticationForRole(Role.CITIZEN))))
				.andExpect(status().isForbidden());
		mockMvc.perform(get("/api/admin/requests")
						.with(authentication(authenticationForRole(Role.CITY_ADMIN))))
				.andExpect(status().isOk());

		mockMvc.perform(get("/api/worker/tasks")
						.with(authentication(authenticationForRole(Role.WORKER))))
				.andExpect(status().isForbidden());
		mockMvc.perform(get("/api/worker/tasks")
						.with(authentication(authenticationForActiveWorker())))
				.andExpect(status().isOk());
	}

	@Test
	void administratorRoutesRequireAdministratorRoles() throws Exception {
		mockMvc.perform(get("/api/admin/admin-users")
						.with(authentication(authenticationForRole(Role.CITIZEN))))
				.andExpect(status().isForbidden());
		mockMvc.perform(get("/api/admin/admin-users")
						.with(authentication(authenticationForRole(Role.CITY_ADMIN))))
				.andExpect(status().isOk());

		mockMvc.perform(get("/api/auth/accept-admin-invitation?token=test-token"))
				.andExpect(status().isOk())
				.andExpect(content().contentTypeCompatibleWith(MediaType.TEXT_HTML))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
						.string("Cache-Control", "no-store"))
				.andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.header()
						.string("Referrer-Policy", "no-referrer"))
				.andExpect(content().string(org.hamcrest.Matchers.containsString("history.replaceState")))
				.andExpect(content().string(org.hamcrest.Matchers.containsString(
						"method=\"post\" action=\"/api/auth/accept-admin-invitation\"")));
	}

	@Test
	void invitationAcceptancePostIsPublicButStillRequiresCsrf() throws Exception {
		when(adminUserProvisioningService.accept(any()))
				.thenReturn(AdminInvitationAcceptedResponse.accepted());

		mockMvc.perform(post("/api/auth/accept-admin-invitation")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"token":"test-token","password":"VeryStrongPass123"}
								"""))
				.andExpect(status().isForbidden());

		mockMvc.perform(post("/api/auth/accept-admin-invitation")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"token":"test-token","password":"VeryStrongPass123"}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.message").value("Invitation accepted. You can now sign in."));

		verify(adminUserProvisioningService).accept(any());
	}

	@Test
	void protectedRoutesRequireAuthentication() throws Exception {
		mockMvc.perform(get("/api/private"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void csrfBootstrapIsPublic() throws Exception {
		mockMvc.perform(get("/api/auth/csrf"))
				.andExpect(status().isOk())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
				.andExpect(jsonPath("$.headerName").value("X-CSRF-TOKEN"))
				.andExpect(jsonPath("$.token").isNotEmpty());
	}

	@Test
	void loginCreatesSessionAndCurrentUserReturnsAuthenticatedIdentity() throws Exception {
		CleanCityUserDetails user = activeUser();
		Authentication authentication = UsernamePasswordAuthenticationToken.authenticated(
				user,
				"not-a-real-password",
				user.getAuthorities());
		when(authenticationManager.authenticate(any(Authentication.class))).thenReturn(authentication);

		MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"citizen@example.com","password":"example"}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value("user-1"))
				.andExpect(jsonPath("$.role").value("CITIZEN"))
				.andReturn();

		MockHttpSession session = (MockHttpSession) loginResult.getRequest().getSession(false);
		assertNotNull(session);
		assertNull(user.getPassword());

		when(userProfileService.getProfile(user)).thenReturn(SessionUserResponse.from(user));
		mockMvc.perform(get("/api/users/me").session(session))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value("citizen@example.com"))
				.andExpect(jsonPath("$.municipalityId").value(1));
	}

	@Test
	void authenticatedUserCanUpdateTheirProfileWithCsrf() throws Exception {
		CleanCityUserDetails user = activeUser();
		Authentication authentication = UsernamePasswordAuthenticationToken.authenticated(
				user,
				null,
				user.getAuthorities());
		when(userProfileService.updateProfile(
				org.mockito.ArgumentMatchers.eq(user),
				any(UpdateProfileRequest.class)))
				.thenReturn(new SessionUserResponse(
						"user-1",
						"Updated Citizen",
						"citizen@example.com",
						"1234567890",
						Role.CITIZEN,
						1L,
						48L));

		mockMvc.perform(put("/api/users/me")
						.with(authentication(authentication))
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"Updated Citizen","phone":"1234567890"}
								"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.name").value("Updated Citizen"))
				.andExpect(jsonPath("$.phone").value("1234567890"))
				.andExpect(jsonPath("$.email").value("citizen@example.com"));
	}

	@Test
	void invalidProfilePhoneIsRejectedBeforeServiceCall() throws Exception {
		CleanCityUserDetails user = activeUser();
		Authentication authentication = UsernamePasswordAuthenticationToken.authenticated(
				user,
				null,
				user.getAuthorities());

		mockMvc.perform(put("/api/users/me")
						.with(authentication(authentication))
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"Test Citizen","phone":"123"}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors.phone").exists());
		verifyNoInteractions(userProfileService);
	}

	@Test
	void passwordChangeRequiresCsrfAndReturnsNoContent() throws Exception {
		CleanCityUserDetails user = activeUser();
		Authentication authentication = UsernamePasswordAuthenticationToken.authenticated(
				user,
				null,
				user.getAuthorities());
		String body = """
				{"currentPassword":"old-password","newPassword":"new-password-123"}
				""";

		mockMvc.perform(post("/api/users/me/change-password")
						.with(authentication(authentication))
						.contentType(MediaType.APPLICATION_JSON)
						.content(body))
				.andExpect(status().isForbidden());

		mockMvc.perform(post("/api/users/me/change-password")
						.with(authentication(authentication))
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content(body))
				.andExpect(status().isNoContent());
		verify(userProfileService).changePassword(
				org.mockito.ArgumentMatchers.eq(user),
				any(ChangePasswordRequest.class),
				any(jakarta.servlet.http.HttpServletRequest.class));
	}

	@Test
	void invalidCredentialsReturnGenericUnauthorizedError() throws Exception {
		when(authenticationManager.authenticate(any(Authentication.class)))
				.thenThrow(new BadCredentialsException("internal detail must not be returned"));

		mockMvc.perform(post("/api/auth/login")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"citizen@example.com","password":"wrong"}
								"""))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.code").value("INVALID_CREDENTIALS"))
				.andExpect(jsonPath("$.message").value(
						"Invalid email or password, or the account is not active."))
				.andExpect(jsonPath("$.traceId").isNotEmpty());
	}

	@Test
	void loginRequiresCsrfAndInvalidEmailIsRejected() throws Exception {
		mockMvc.perform(post("/api/auth/login")
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"not-an-email","password":"example"}
								"""))
				.andExpect(status().isForbidden());

		mockMvc.perform(post("/api/auth/login")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"not-an-email","password":"example"}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.fieldErrors.email").exists());
	}

	@Test
	void logoutInvalidatesTheSession() throws Exception {
		CleanCityUserDetails user = activeUser();
		Authentication authentication = UsernamePasswordAuthenticationToken.authenticated(
				user,
				"not-a-real-password",
				user.getAuthorities());
		when(authenticationManager.authenticate(any(Authentication.class))).thenReturn(authentication);
		MvcResult loginResult = mockMvc.perform(post("/api/auth/login")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"citizen@example.com","password":"example"}
								"""))
				.andExpect(status().isOk())
				.andReturn();
		MockHttpSession session = (MockHttpSession) loginResult.getRequest().getSession(false);

		mockMvc.perform(post("/api/auth/logout").with(csrf()).session(session))
				.andExpect(status().isNoContent());
		mockMvc.perform(get("/api/users/me").session(session))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void onlyActiveVerifiedAccountsAreEnabledForAuthentication() {
		CleanCityUserDetails active = activeUser();
		assertTrue(active.isEnabled());

		UserAccount unverifiedAccount = new UserAccount(
				"user-2",
				"pending@example.com",
				"pending@example.com",
				"{bcrypt}unused-test-hash",
				"Pending Citizen",
				Role.CITIZEN,
				AccountStatus.ACTIVE,
				false,
				1L,
				48L);
		assertFalse(new CleanCityUserDetails(unverifiedAccount).isEnabled());
		UserAccount pendingWorker = new UserAccount(
				"worker-1",
				"worker@example.com",
				"worker@example.com",
				"{bcrypt}unused-test-hash",
				"Pending Worker",
				Role.WORKER,
				AccountStatus.PENDING_APPROVAL,
				true,
				1L,
				48L);
		assertTrue(new CleanCityUserDetails(pendingWorker).isEnabled());
	}

	@Test
	void workerApplicationRoutesRequireWorkerRoleAndAllowPendingWorkerStatusLookup() throws Exception {
		mockMvc.perform(get("/api/worker/application"))
				.andExpect(status().isUnauthorized());
		mockMvc.perform(get("/api/worker/application")
						.with(authentication(authenticationForRole(Role.CITIZEN))))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/api/worker/application")
						.with(authentication(authenticationForRole(Role.WORKER))))
				.andExpect(status().isOk());
		mockMvc.perform(get("/api/worker/tasks")
						.with(authentication(authenticationForRole(Role.WORKER))))
				.andExpect(status().isForbidden());

		verify(workerApplicationService).getMyApplication(any());
	}

	@Test
	void approvalQueueIsRestrictedToManagerRoles() throws Exception {
		mockMvc.perform(get("/api/admin/approvals")
						.with(authentication(authenticationForRole(Role.CITIZEN))))
				.andExpect(status().isForbidden());

		mockMvc.perform(get("/api/admin/approvals")
						.with(authentication(authenticationForRole(Role.CITY_ADMIN))))
				.andExpect(status().isOk());

		verify(workerApplicationService).listForReview(any(), eq(null), eq(0), eq(20));
	}

	@Test
	void citizenRegistrationIsPublicAndReturnsGenericAcceptedResponse() throws Exception {
		when(registrationService.registerCitizen(any())).thenReturn(RegistrationAcceptedResponse.generic());

		mockMvc.perform(post("/api/auth/register")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"Example Citizen","email":"person@example.com","password":"long-enough-password","municipalityId":1}
								"""))
				.andExpect(status().isAccepted())
				.andExpect(jsonPath("$.message").value(
						"If the account is eligible, verification instructions will be sent."));

		verify(registrationService).registerCitizen(any());
	}

	@Test
	void workerRegistrationIsPublicAndValidated() throws Exception {
		when(registrationService.registerWorker(any())).thenReturn(RegistrationAcceptedResponse.generic());

		mockMvc.perform(post("/api/auth/register-worker")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"Example Worker","email":"worker@example.com","password":"long-enough-password","municipalityId":1,"wardId":48,"reference":"Collection experience"}
								"""))
				.andExpect(status().isAccepted());

		verify(registrationService).registerWorker(any(RegisterWorkerRequest.class));
	}

	@Test
	void registrationRejectsInvalidInputBeforeCallingService() throws Exception {
		mockMvc.perform(post("/api/auth/register")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"x","email":"bad-email","password":"short","municipalityId":0}
								"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.code").value("VALIDATION_ERROR"))
				.andExpect(jsonPath("$.fieldErrors.name").exists())
				.andExpect(jsonPath("$.fieldErrors.email").exists())
				.andExpect(jsonPath("$.fieldErrors.password").exists())
				.andExpect(jsonPath("$.fieldErrors.municipalityId").exists());
		verifyNoInteractions(registrationService);
	}

	@Test
	void emailVerificationIsPublicAndDelegatesSingleUseCheckToService() throws Exception {
		mockMvc.perform(get("/api/auth/verify-email").param("token", "example-verification-token"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.message").value("Email verified. You can now sign in."));

		verify(emailVerificationService).verify(eq("example-verification-token"));
	}

	@Test
	void resendVerificationReturnsGenericAcceptedResponse() throws Exception {
		when(emailVerificationService.resend("person@example.com"))
				.thenReturn(RegistrationAcceptedResponse.generic());

		mockMvc.perform(post("/api/auth/resend-verification")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"email":"person@example.com"}
								"""))
				.andExpect(status().isAccepted())
				.andExpect(jsonPath("$.message").value(
						"If the account is eligible, verification instructions will be sent."));

		verify(emailVerificationService).resend(eq("person@example.com"));
	}

	@Test
	void registrationReportsUnavailableEmailDeliveryExplicitly() throws Exception {
		when(registrationService.registerCitizen(any()))
				.thenThrow(new EmailDeliveryException("SMTP host detail must not be returned"));

		mockMvc.perform(post("/api/auth/register")
						.with(csrf())
						.contentType(MediaType.APPLICATION_JSON)
						.content("""
								{"name":"Example Citizen","email":"person@example.com","password":"long-enough-password","municipalityId":1}
								"""))
				.andExpect(status().isServiceUnavailable())
				.andExpect(jsonPath("$.code").value("EMAIL_DELIVERY_UNAVAILABLE"))
				.andExpect(jsonPath("$.message").value(
						"Email delivery is temporarily unavailable. Please try again later."));
	}

	private CleanCityUserDetails activeUser() {
		UserAccount account = new UserAccount(
				"user-1",
				"citizen@example.com",
				"citizen@example.com",
				"{bcrypt}unused-test-hash",
				"Test Citizen",
				Role.CITIZEN,
				AccountStatus.ACTIVE,
				true,
				1L,
				48L);
		return new CleanCityUserDetails(account);
	}

	private Authentication authenticationForRole(Role role) {
		AccountStatus status = role == Role.WORKER ? AccountStatus.PENDING_APPROVAL : AccountStatus.ACTIVE;
		UserAccount account = new UserAccount(
				"test-" + role.name().toLowerCase(),
				role.name().toLowerCase() + "@example.com",
				role.name().toLowerCase() + "@example.com",
				"{bcrypt}unused-test-hash",
				"Test " + role.name(),
				role,
				status,
				true,
				1L,
				48L);
		CleanCityUserDetails user = new CleanCityUserDetails(account);
		return new UsernamePasswordAuthenticationToken(user, "test", user.getAuthorities());
	}

	private Authentication authenticationForActiveWorker() {
		UserAccount account = new UserAccount(
				"active-worker",
				"active-worker@example.com",
				"active-worker@example.com",
				"{bcrypt}unused-test-hash",
				"Active Worker",
				Role.WORKER,
				AccountStatus.ACTIVE,
				true,
				1L,
				48L);
		CleanCityUserDetails user = new CleanCityUserDetails(account);
		return new UsernamePasswordAuthenticationToken(user, "test", user.getAuthorities());
	}

	private CleanCityUserDetails managerUser() {
		UserAccount account = new UserAccount(
				"manager-1",
				"manager@example.com",
				"manager@example.com",
				"{bcrypt}unused-test-hash",
				"Test Manager",
				Role.WARD_OFFICER,
				AccountStatus.ACTIVE,
				true,
				1L,
				48L);
		return new CleanCityUserDetails(account);
	}

	private LocalDate tomorrow() {
		return LocalDate.now(ZoneId.of("Asia/Kolkata")).plusDays(1);
	}

}
