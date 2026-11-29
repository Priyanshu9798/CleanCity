package com.cleancity.address.api;

import java.net.URI;
import java.util.List;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import com.cleancity.identity.security.CleanCityUserDetails;

@RestController
@RequestMapping("/api/addresses")
public class AddressController {

	private final AddressService addressService;

	public AddressController(AddressService addressService) {
		this.addressService = addressService;
	}

	@GetMapping
	public List<AddressResponse> list(@AuthenticationPrincipal CleanCityUserDetails user) {
		return addressService.list(user);
	}

	@PostMapping
	public ResponseEntity<AddressResponse> create(
			@AuthenticationPrincipal CleanCityUserDetails user,
			@Valid @RequestBody AddressRequest request) {
		AddressResponse response = addressService.create(user, request);
		URI location = ServletUriComponentsBuilder.fromCurrentRequest()
				.path("/{id}")
				.buildAndExpand(response.id())
				.toUri();
		return ResponseEntity.created(location).body(response);
	}

	@PutMapping("/{id}")
	public AddressResponse update(
			@AuthenticationPrincipal CleanCityUserDetails user,
			@PathVariable String id,
			@Valid @RequestBody AddressRequest request) {
		return addressService.update(user, id, request);
	}

	@DeleteMapping("/{id}")
	public ResponseEntity<Void> delete(
			@AuthenticationPrincipal CleanCityUserDetails user,
			@PathVariable String id) {
		addressService.delete(user, id);
		return ResponseEntity.noContent().build();
	}
}
