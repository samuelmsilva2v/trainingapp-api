package com.trainingapp.api.model;

import com.trainingapp.api.model.enums.Genero;
import com.trainingapp.api.model.enums.TipoFoto;
import com.trainingapp.api.model.enums.ModeloCorpo;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "USUARIO")
@Getter
@Setter
@NoArgsConstructor
public class Usuario {

	@Id
	private UUID id;

	@Column(nullable = false, length = 100)
	private String nome;

	@Column(nullable = false, unique = true)
	private String email;

	private String senhaHash;

	@Column(unique = true)
	private String googleSub;

	@Column(name = "IN_EMAIL_VERIFICADO", nullable = false)
	private boolean emailVerificado;

	private Integer lembretePesoDias;

	/** Nulo = a conta nunca escolheu; o app fica com o tema do aparelho. */
	@Column(length = 30)
	private String tema;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 10)
	private TipoFoto tipoFoto = TipoFoto.PADRAO;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 10)
	private ModeloCorpo modeloCorpo = ModeloCorpo.MASCULINO;

	/** Nulo = a pessoa ainda não respondeu. */
	@Enumerated(EnumType.STRING)
	@Column(length = 10)
	private Genero genero;

	@Column(length = 2048)
	private String fotoGoogleUrl;

	@CreationTimestamp
	@Column(nullable = false, updatable = false)
	private Instant criadoEm;

	/** O desenho do corpo segue o gênero. */
	public void informarGenero(Genero genero) {
		this.genero = genero;
		this.modeloCorpo = genero.modeloCorpo();
	}
}
