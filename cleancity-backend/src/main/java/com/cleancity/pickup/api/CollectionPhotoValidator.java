package com.cleancity.pickup.api;

import java.io.IOException;
import java.io.InputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import com.cleancity.common.api.ApiFieldValidationException;
import com.cleancity.pickup.model.CollectionEvidenceType;

@Component
public class CollectionPhotoValidator {

	public static final int MAX_FILE_SIZE_BYTES = 10 * 1024 * 1024;
	public static final int MAX_PHOTOS_PER_TYPE = 5;

	public ValidatedCollectionPhoto validate(MultipartFile file, CollectionEvidenceType type) {
		if (file == null || file.isEmpty() || file.getSize() > MAX_FILE_SIZE_BYTES) {
			throw new ApiFieldValidationException(
					type.name().toLowerCase(),
					"Each evidence image must be between 1 byte and 10 MB.");
		}

		try (InputStream input = file.getInputStream()) {
			byte[] header = input.readNBytes(12);
			String contentType = detectContentType(header);
			if (contentType == null) {
				throw new ApiFieldValidationException(
						type.name().toLowerCase(),
						"Use a valid JPEG, PNG or WebP evidence image.");
			}
			String declaredType = file.getContentType();
			if (declaredType != null && !declaredType.isBlank() && !declaredType.equals(contentType)) {
				throw new ApiFieldValidationException(
						type.name().toLowerCase(),
						"The evidence image content does not match its declared file type.");
			}

			MessageDigest digest = MessageDigest.getInstance("SHA-256");
			digest.update(header);
			byte[] buffer = new byte[8192];
			int read;
			while ((read = input.read(buffer)) != -1) {
				digest.update(buffer, 0, read);
			}
			return new ValidatedCollectionPhoto(file, type, contentType, HexFormat.of().formatHex(digest.digest()));
		} catch (IOException exception) {
			throw new ApiFieldValidationException(type.name().toLowerCase(), "The evidence image could not be read.");
		} catch (NoSuchAlgorithmException exception) {
			throw new IllegalStateException("SHA-256 is unavailable.", exception);
		}
	}

	private String detectContentType(byte[] header) {
		if (header.length >= 3
				&& (header[0] & 0xff) == 0xff
				&& (header[1] & 0xff) == 0xd8
				&& (header[2] & 0xff) == 0xff) {
			return "image/jpeg";
		}
		if (header.length >= 8
				&& (header[0] & 0xff) == 0x89
				&& header[1] == 'P'
				&& header[2] == 'N'
				&& header[3] == 'G'
				&& (header[4] & 0xff) == 0x0d
				&& (header[5] & 0xff) == 0x0a
				&& (header[6] & 0xff) == 0x1a
				&& (header[7] & 0xff) == 0x0a) {
			return "image/png";
		}
		if (header.length >= 12
				&& header[0] == 'R'
				&& header[1] == 'I'
				&& header[2] == 'F'
				&& header[3] == 'F'
				&& header[8] == 'W'
				&& header[9] == 'E'
				&& header[10] == 'B'
				&& header[11] == 'P') {
			return "image/webp";
		}
		return null;
	}
}
