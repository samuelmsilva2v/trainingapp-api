package com.trainingapp.api.dto;

import com.trainingapp.api.model.enums.EstadoSessao;
import com.trainingapp.api.model.enums.TipoSerie;
import com.trainingapp.api.domain.Blocos;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Schema(description = "Sessão inteira, reenviada a cada mudança; nomes e metas são uma cópia do plano feita ao iniciar")
public record SessaoRequest(
		@Schema(description = "Plano de origem; a sessão guarda só o id, sem vínculo")
		UUID planoId,
		@Schema(description = "Nome do plano no início do treino")
		@NotBlank @Size(max = 100) String planoNome,
		@Schema(description = "Nome do dia no início do treino")
		@NotBlank @Size(max = 100) String diaNome,
		@Schema(description = "Posição do dia na rotação, a partir de 0; concluir avança o plano a partir dela")
		@Min(0) int diaOrdem,
		@NotNull EstadoSessao estado,
		@Schema(description = "Início do treino; não pode estar no futuro e, na primeira gravação, não pode ter mais de 24 h")
		@NotNull Instant iniciadaEm,
		@Schema(description = "Fim do treino; obrigatório em sessão concluída ou abandonada e vazio em andamento")
		Instant finalizadaEm,
		@Schema(description = "Momento desta versão no cliente; a escrita mais antiga que a salva recebe 409")
		@NotNull Instant atualizadoEm,
		@Schema(description = "Exercícios na ordem de execução")
		@NotNull @Size(max = 30) @Valid List<ExercicioRequest> exercicios) {

	@Schema(name = "SessaoExercicioRequest", description = "Exercício da sessão, com a meta copiada do plano")
	public record ExercicioRequest(
			@Schema(description = "Id gerado no cliente (UUID)")
			@NotNull UUID id,
			@NotNull UUID exercicioId,
			@Min(1) @Max(20) int metaSeries,
			@Min(1) @Max(100) int metaRepsMin,
			@Min(1) @Max(100) int metaRepsMax,
			@Schema(description = "Carga alvo em kg; vazia = sem alvo")
			@DecimalMin("0") @Digits(integer = 4, fraction = 2) BigDecimal metaCarga,
			@Schema(description = "Descanso entre séries, em segundos")
			@Min(0) @Max(1800) Integer metaDescansoSegundos,
			@Schema(description = "Etapas de drop-set além da primeira, em cada série")
			@Min(0) @Max(Blocos.MAX_DROPS) Integer metaDrops,
			@Schema(description = "Posição do item no dia do plano de onde veio; vazio = adicionado durante o treino")
			@Min(0) Integer posicaoPlano,
			@Schema(description = "Séries na ordem (até 20 com 3 drops cada); cada drop vem logo depois da série normal a que pertence")
			@NotNull @Size(max = 80) @Valid List<SerieRequest> series) {
	}

	@Schema(name = "SessaoSerieRequest", description = "Série ou etapa de drop-set")
	public record SerieRequest(
			@Schema(description = "Id gerado no cliente (UUID)")
			@NotNull UUID id,
			@Schema(description = "Repetições feitas; série concluída precisa de pelo menos 1")
			@Min(0) @Max(1000) Integer reps,
			@Schema(description = "Carga em kg; ignorada em exercício de peso corporal")
			@DecimalMin("0") @Digits(integer = 4, fraction = 2) BigDecimal carga,
			boolean concluida,
			@Schema(description = "NORMAL = série comum; DROP = etapa de drop-set logo depois da série normal; vazio = NORMAL")
			TipoSerie tipo) {

		public TipoSerie tipoOuNormal() {
			return tipo == null ? TipoSerie.NORMAL : tipo;
		}
	}
}
