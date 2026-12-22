package com.trainingapp.api.model;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Embeddable
@Getter
@NoArgsConstructor
@AllArgsConstructor
public class AnexoEmail {

	@Column(nullable = false, columnDefinition = "bytea")
	private byte[] bytes;

	@Column(nullable = false, length = 20)
	private String contentType;
}
