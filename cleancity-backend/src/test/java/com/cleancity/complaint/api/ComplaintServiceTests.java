package com.cleancity.complaint.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.cleancity.common.api.ApiConflictException;
import com.cleancity.common.api.ApiNotFoundException;
import com.cleancity.complaint.model.Complaint;
import com.cleancity.complaint.repository.ComplaintRepository;
import com.cleancity.complaint.repository.ComplaintUpvoteRepository;
import com.cleancity.identity.model.AccountStatus;
import com.cleancity.identity.model.Role;
import com.cleancity.identity.model.UserAccount;
import com.cleancity.identity.security.CleanCityUserDetails;

@ExtendWith(MockitoExtension.class)
class ComplaintServiceTests {
	@Mock private ComplaintRepository complaintRepository;
	@Mock private ComplaintUpvoteRepository upvoteRepository;
	private ComplaintService service;
	private CleanCityUserDetails citizen;

	@BeforeEach
	void setUp() {
		service = new ComplaintService(complaintRepository, upvoteRepository);
		citizen = new CleanCityUserDetails(new UserAccount(
				"citizen-1", "citizen@example.test", "citizen@example.test",
				"Hash", "Citizen", Role.CITIZEN, AccountStatus.ACTIVE, true, 1L, 48L));
	}

	@Test
	void citizenCanCreateComplaintInOwnScope() {
		when(complaintRepository.save(any(Complaint.class))).thenAnswer(invocation -> invocation.getArgument(0));
		ComplaintResponse response = service.create(citizen, new CreateComplaintRequest(
				"Overflowing bin", "Main road", "Bin is overflowing", "High",
				new BigDecimal("23.259933"), new BigDecimal("77.412615")));
		assertEquals("Overflowing bin", response.category());
		assertEquals("HIGH", response.severity());
		assertEquals("OPEN", response.status());
		verify(complaintRepository).save(any(Complaint.class));
	}

	@Test
	void duplicateUpvoteIsRejected() {
		Complaint complaint = complaint("citizen-2");
		when(complaintRepository.findForUpdateById("cmp-1")).thenReturn(Optional.of(complaint));
		when(upvoteRepository.existsById(any())).thenReturn(true);
		assertThrows(ApiConflictException.class, () -> service.upvote(citizen, "cmp-1"));
	}

	@Test
	void complaintFromAnotherUserIsNotVisible() {
		Complaint complaint = complaint("another-user");
		when(complaintRepository.findById("cmp-1")).thenReturn(Optional.of(complaint));
		assertThrows(ApiNotFoundException.class, () -> service.get(citizen, "cmp-1"));
	}

	@Test
	void nearbyFiltersOtherMunicipality() {
		Complaint local = complaint("citizen-1");
		Complaint foreign = complaint("citizen-2");
		when(complaintRepository.findByMunicipalityIdOrderByCreatedAtDesc(1L))
				.thenReturn(List.of(local));
		assertEquals(1, service.nearby(citizen, new BigDecimal("23.259933"), new BigDecimal("77.412615"), null).size());
	}

	private Complaint complaint(String userId) {
		Complaint complaint = new Complaint(
				"cmp-1", userId, 1L, 48L, "Overflowing bin", "Main road",
				"Bin is overflowing", "HIGH", new BigDecimal("23.259933"), new BigDecimal("77.412615"));
		return complaint;
	}
}
