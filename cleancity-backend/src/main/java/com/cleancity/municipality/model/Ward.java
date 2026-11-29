package com.cleancity.municipality.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "wards")
public class Ward {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "municipality_id", nullable = false)
	private Long municipalityId;

	@Column(nullable = false, length = 40)
	private String code;

	@Column(nullable = false, length = 120)
	private String name;

	protected Ward() {
	}

	public Long getId() {
		return id;
	}

	public Long getMunicipalityId() {
		return municipalityId;
	}

	public String getCode() {
		return code;
	}

	public String getName() {
		return name;
	}
}
