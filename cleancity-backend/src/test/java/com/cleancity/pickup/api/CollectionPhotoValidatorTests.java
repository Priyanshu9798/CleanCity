package com.cleancity.pickup.api;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import com.cleancity.common.api.ApiFieldValidationException;
import com.cleancity.pickup.model.CollectionEvidenceType;

class CollectionPhotoValidatorTests {

	private final CollectionPhotoValidator validator = new CollectionPhotoValidator();

	@Test
	void acceptsPngBasedOnItsContentSignature() {
		byte[] pngHeader = new byte[] {
				(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10, 0, 0, 0, 0
		};
		MockMultipartFile file = new MockMultipartFile(
				"before", "proof.png", "image/png", pngHeader);

		ValidatedCollectionPhoto photo = validator.validate(file, CollectionEvidenceType.BEFORE);

		assertEquals("image/png", photo.contentType());
		assertEquals(64, photo.sha256().length());
	}

	@Test
	void rejectsADeclaredImageTypeThatDoesNotMatchItsSignature() {
		MockMultipartFile file = new MockMultipartFile(
				"before", "proof.png", "image/png", "not an image".getBytes());

		assertThrows(
				ApiFieldValidationException.class,
				() -> validator.validate(file, CollectionEvidenceType.BEFORE));
	}

	@Test
	void rejectsFilesLargerThanTenMegabytes() {
		byte[] tooLarge = new byte[CollectionPhotoValidator.MAX_FILE_SIZE_BYTES + 1];
		MockMultipartFile file = new MockMultipartFile(
				"before", "proof.jpg", "image/jpeg", tooLarge);

		assertThrows(
				ApiFieldValidationException.class,
				() -> validator.validate(file, CollectionEvidenceType.BEFORE));
	}
}
