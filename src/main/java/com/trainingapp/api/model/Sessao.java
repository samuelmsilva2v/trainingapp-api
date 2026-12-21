package com.trainingapp.api.model;

import com.trainingapp.api.model.enums.EstadoSessao;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "SESSAO", uniqueConstraints = @UniqueConstraint(columnNames = "ANDAMENTO_USUARIO_ID"))
@Getter
@Setter
@NoArgsConstructor
public class Sessao {

	@Id
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	private Usuario usuario;

	// Sem FK: o plano pode ser excluído e o histórico continua.
	private UUID planoId;

	@Column(nullable = false, length = 100)
	private String planoNome;

	@Column(nullable = false, length = 100)
	private String diaNome;

	@Column(nullable = false)
	private int diaOrdem;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private EstadoSessao estado;

	// Preenchido só EM_ANDAMENTO: a chave única garante uma sessão em andamento por usuário.
	@Column(name = "ANDAMENTO_USUARIO_ID")
	private UUID andamentoUsuarioId;

	@Column(nullable = false)
	private Instant iniciadoEm;

	private Instant finalizadoEm;

	@Column(nullable = false)
	private Instant atualizadoEm;

	@OneToMany(mappedBy = "sessao", cascade = CascadeType.ALL, orphanRemoval = true)
	@OrderBy("ordem")
	private List<ExercicioSessao> exercicios = new ArrayList<>();
}
