package com.trainingapp.api.service;

import com.trainingapp.api.domain.Alvos;
import com.trainingapp.api.domain.Blocos;
import com.trainingapp.api.security.UsuarioAtual;
import com.trainingapp.api.exception.RecursoNaoEncontradoException;
import com.trainingapp.api.exception.RegraDeNegocioException;
import com.trainingapp.api.exception.SessaoDesatualizadaException;
import com.trainingapp.api.dto.ExercicioRequest;
import com.trainingapp.api.dto.AnteriorResponse;
import com.trainingapp.api.dto.HojeResponse;
import com.trainingapp.api.dto.PlanoResponse;
import com.trainingapp.api.dto.SessaoRequest;
import com.trainingapp.api.dto.SessaoResponse;
import com.trainingapp.api.dto.SessaoResumoResponse;
import com.trainingapp.api.model.enums.EstadoSessao;
import com.trainingapp.api.model.Exercicio;
import com.trainingapp.api.model.ExercicioPlano;
import com.trainingapp.api.model.ExercicioSessao;
import com.trainingapp.api.model.Plano;
import com.trainingapp.api.model.SerieSessao;
import com.trainingapp.api.model.enums.TipoSerie;
import com.trainingapp.api.model.Sessao;
import com.trainingapp.api.model.Usuario;
import com.trainingapp.api.repository.PlanoRepository;
import com.trainingapp.api.repository.SessaoRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@Transactional
public class SessaoService {

	private static final Duration JANELA_INICIO = Duration.ofHours(24);
	private static final Duration TOLERANCIA_RELOGIO = Duration.ofMinutes(5);

	private final SessaoRepository sessoes;
	private final PlanoRepository planos;
	private final ExercicioService exercicios;
	private final GamificacaoService gamificacao;
	private final UsuarioAtual usuarioAtual;
	private final ImagensExercicio imagens;
	private final Clock relogio;

	public SessaoService(SessaoRepository sessoes, PlanoRepository planos, ExercicioService exercicios,
			GamificacaoService gamificacao, UsuarioAtual usuarioAtual, ImagensExercicio imagens, Clock relogio) {
		this.imagens = imagens;
		this.relogio = relogio;
		this.gamificacao = gamificacao;
		this.sessoes = sessoes;
		this.planos = planos;
		this.exercicios = exercicios;
		this.usuarioAtual = usuarioAtual;
	}

	@Transactional(readOnly = true)
	public HojeResponse hoje() {
		UUID usuarioId = usuarioAtual.obter().getId();
		SessaoResponse emAndamento = sessoes.findFirstByUsuarioIdAndEstado(usuarioId, EstadoSessao.EM_ANDAMENTO)
				.map(this::resposta)
				.orElse(null);
		Optional<Plano> ativo = planos.findFirstByUsuarioIdAndAtivoTrue(usuarioId);
		if (ativo.isEmpty()) {
			return new HojeResponse(null, null, 0, null, emAndamento);
		}
		Plano plano = ativo.get();
		PlanoResponse.DiaResponse proximo = plano.getDias().isEmpty()
				? null
				: PlanoResponse.de(plano, imagens).dias().get(plano.indiceProximoDia());
		return new HojeResponse(plano.getId(), plano.getNome(), plano.getDias().size(), proximo, emAndamento);
	}

	/** Mantido para os APKs anteriores à escolha do dia (web#72). */
	public HojeResponse pular() {
		Plano plano = planoParaMudarODia();
		plano.avancarApos(plano.indiceProximoDia());
		return hoje();
	}

	public HojeResponse escolherProximoDia(int diaOrdem) {
		Plano plano = planoParaMudarODia();
		if (diaOrdem < 0 || diaOrdem >= plano.getDias().size()) {
			throw new RegraDeNegocioException("Esse dia não existe no plano ativo");
		}
		plano.irPara(diaOrdem);
		return hoje();
	}

	private Plano planoParaMudarODia() {
		UUID usuarioId = usuarioAtual.obter().getId();
		if (sessoes.findFirstByUsuarioIdAndEstado(usuarioId, EstadoSessao.EM_ANDAMENTO).isPresent()) {
			throw new RegraDeNegocioException("Conclua ou abandone o treino em andamento antes de trocar o dia");
		}
		Plano plano = planos.findFirstByUsuarioIdAndAtivoTrue(usuarioId)
				.orElseThrow(() -> new RegraDeNegocioException("Não há plano ativo"));
		if (plano.getDias().isEmpty()) {
			throw new RegraDeNegocioException("O plano ativo não tem dias de treino");
		}
		return plano;
	}

	@Transactional(readOnly = true)
	public List<SessaoResumoResponse> historico(int pagina, int tamanho) {
		List<Sessao> sessoesDaPagina = sessoes.findByUsuarioIdAndEstadoInOrderByIniciadaEmDesc(usuarioAtual.obter().getId(),
				EnumSet.of(EstadoSessao.CONCLUIDA, EstadoSessao.ABANDONADA), PageRequest.of(pagina, tamanho));
		Map<UUID, GamificacaoService.Ganho> ganhos = gamificacao.ganhos(sessoesDaPagina.stream().map(Sessao::getId).toList());
		return sessoesDaPagina.stream()
				.map(s -> SessaoResumoResponse.de(s, ganhos.getOrDefault(s.getId(), GamificacaoService.Ganho.NENHUM)))
				.toList();
	}

	@Transactional(readOnly = true)
	public SessaoResponse obter(UUID id) {
		Sessao sessao = sessoes.findByIdAndUsuarioId(id, usuarioAtual.obter().getId())
				.orElseThrow(() -> new RecursoNaoEncontradoException("Treino não encontrado: " + id));
		return sessao.getEstado() == EstadoSessao.EM_ANDAMENTO
				? resposta(sessao, gamificacao.previa(sessao))
				: resposta(sessao);
	}

	@Transactional(readOnly = true)
	public List<AnteriorResponse> anteriores(List<UUID> exercicioIds, UUID planoId) {
		UUID usuarioId = usuarioAtual.obter().getId();
		// O mesmo exercício pode ter metas diferentes em outro plano: prefere o último treino do plano, senão o de qualquer um.
		return exercicioIds.stream().distinct()
				.flatMap(id -> (planoId == null ? List.<ExercicioSessao>of()
						: sessoes.ocorrenciasConcluidasNoPlano(usuarioId, id, planoId, PageRequest.of(0, 1))).stream()
						.findFirst()
						.or(() -> sessoes.ocorrenciasConcluidas(usuarioId, id, PageRequest.of(0, 1)).stream().findFirst())
						.stream())
				.map(AnteriorResponse::de)
				.toList();
	}

	public void excluir(UUID id) {
		Sessao sessao = sessoes.findByIdAndUsuarioId(id, usuarioAtual.obter().getId())
				.orElseThrow(() -> new RecursoNaoEncontradoException("Treino não encontrado: " + id));
		if (sessao.getEstado() == EstadoSessao.EM_ANDAMENTO) {
			throw new RegraDeNegocioException("Abandone o treino em andamento antes de apagar");
		}
		// Apaga antes de estornar: o treino promovido no lugar dele não deve comparar recordes com o apagado.
		sessoes.delete(sessao);
		sessoes.flush();
		gamificacao.estornar(id);
	}

	public SessaoResponse salvar(UUID id, SessaoRequest request) {
		Usuario usuario = usuarioAtual.obter();
		Sessao existente = sessoes.findByIdAndUsuarioId(id, usuario.getId()).orElse(null);
		if (existente == null && sessoes.existsById(id)) {
			throw new RegraDeNegocioException("Id de sessão já utilizado: " + id);
		}
		if (existente != null) {
			if (existente.getEstado() != EstadoSessao.EM_ANDAMENTO) {
				// Reenviar o encerramento é idempotente; seguir editando um treino já encerrado (em outro aparelho) perderia as séries.
				if (request.estado() == EstadoSessao.EM_ANDAMENTO) {
					throw new SessaoDesatualizadaException(resposta(existente));
				}
				return resposta(existente);
			}
			if (request.atualizadoEm().isBefore(existente.getAtualizadoEm())) {
				throw new SessaoDesatualizadaException(resposta(existente));
			}
		}

		// O início só vale o da criação: muda-lo furaria a janela do retroativo.
		Instant iniciadaEm = existente != null ? existente.getIniciadaEm() : request.iniciadaEm();
		validar(request, iniciadaEm, existente == null);
		validarIdsLivres(id, request);
		validarUnicaEmAndamento(id, request, usuario);

		Sessao sessao = existente != null ? existente : nova(id, usuario);
		boolean concluindo = request.estado() == EstadoSessao.CONCLUIDA;

		sessao.setPlanoId(request.planoId());
		sessao.setPlanoNome(request.planoNome().trim());
		sessao.setDiaNome(request.diaNome().trim());
		sessao.setDiaOrdem(request.diaOrdem());
		sessao.setEstado(request.estado());
		sessao.setAndamentoUsuarioId(request.estado() == EstadoSessao.EM_ANDAMENTO ? usuario.getId() : null);
		sessao.setIniciadaEm(iniciadaEm);
		sessao.setFinalizadaEm(request.finalizadaEm());
		sessao.setAtualizadoEm(request.atualizadoEm());
		reconciliar(sessao, request, usuario);

		if (concluindo && request.planoId() != null) {
			planos.findByIdAndUsuarioId(request.planoId(), usuario.getId())
					.ifPresent(plano -> {
						plano.avancarApos(request.diaOrdem());
						subirAlvos(plano, sessao);
					});
		}
		Sessao salva = sessoes.saveAndFlush(sessao);
		if (concluindo) {
			gamificacao.registrarSessaoConcluida(salva);
		}
		return resposta(salva);
	}

	/**
	 * Sobe a carga alvo do plano pela dupla progressão ({@link Alvos}). Só mexe no item de onde o exercício veio, se ainda
	 * é o mesmo exercício com o mesmo alvo do início do treino (troca ou edição do plano no meio do treino ficam de fora).
	 */
	private void subirAlvos(Plano plano, Sessao sessao) {
		if (sessao.getDiaOrdem() < 0 || sessao.getDiaOrdem() >= plano.getDias().size()) {
			return;
		}
		List<ExercicioPlano> itens = plano.getDias().get(sessao.getDiaOrdem()).getExercicios();
		for (ExercicioSessao ex : sessao.getExercicios()) {
			Integer p = ex.getPosicaoPlano();
			if (p == null || p < 0 || p >= itens.size()) {
				continue;
			}
			ExercicioPlano item = itens.get(p);
			BigDecimal novo = Alvos.novo(ex);
			if (novo != null && item.getExercicio().getId().equals(ex.getExercicio().getId())
					&& item.getCargaAlvo() != null && item.getCargaAlvo().compareTo(ex.getMetaCarga()) == 0) {
				item.setCargaAlvo(novo);
			}
		}
	}

	private SessaoResponse resposta(Sessao sessao) {
		return resposta(sessao,
				gamificacao.ganhos(List.of(sessao.getId())).getOrDefault(sessao.getId(), GamificacaoService.Ganho.NENHUM));
	}

	private SessaoResponse resposta(Sessao sessao, GamificacaoService.Ganho ganho) {
		return SessaoResponse.de(sessao, ganho, ganho.xpSeries() > 0 ? gamificacao.xpDosExercicios(sessao) : Map.of(), imagens);
	}

	private Sessao nova(UUID id, Usuario usuario) {
		Sessao sessao = new Sessao();
		sessao.setId(id);
		sessao.setUsuario(usuario);
		return sessao;
	}

	private void validar(SessaoRequest request, Instant iniciadaEm, boolean criacao) {
		boolean encerrada = request.estado() != EstadoSessao.EM_ANDAMENTO;
		if (encerrada && request.finalizadaEm() == null) {
			throw new RegraDeNegocioException("finalizadaEm é obrigatório em sessão concluída ou abandonada");
		}
		if (!encerrada && request.finalizadaEm() != null) {
			throw new RegraDeNegocioException("finalizadaEm só vale para sessão concluída ou abandonada");
		}
		if (request.finalizadaEm() != null && request.finalizadaEm().isBefore(iniciadaEm)) {
			throw new RegraDeNegocioException("finalizadaEm não pode ser anterior a iniciadaEm");
		}
		Instant agora = Instant.now(relogio);
		if (iniciadaEm.isAfter(agora.plus(TOLERANCIA_RELOGIO))) {
			throw new RegraDeNegocioException("O início do treino não pode estar no futuro. Confira a data e a hora do aparelho.");
		}
		if (request.atualizadoEm().isAfter(agora.plus(TOLERANCIA_RELOGIO))) {
			throw new RegraDeNegocioException("A hora do aparelho está adiantada. Confira a data e a hora do aparelho.");
		}
		if (request.finalizadaEm() != null && request.finalizadaEm().isAfter(agora.plus(TOLERANCIA_RELOGIO))) {
			throw new RegraDeNegocioException("O fim do treino não pode estar no futuro. Confira a data e a hora do aparelho.");
		}
		if (criacao && iniciadaEm.isBefore(agora.minus(JANELA_INICIO))) {
			throw new RegraDeNegocioException("Não é possível registrar um treino de mais de 24 horas atrás");
		}
		Set<UUID> ids = new HashSet<>();
		for (SessaoRequest.ExercicioRequest e : request.exercicios()) {
			if (!ids.add(e.id())) {
				throw new RegraDeNegocioException("Id repetido no treino: " + e.id());
			}
			if (e.metaRepsMin() > e.metaRepsMax()) {
				throw new RegraDeNegocioException("As repetições mínimas não podem passar das máximas");
			}
			int dropsSeguidos = -1;
			for (SessaoRequest.SerieRequest s : e.series()) {
				if (!ids.add(s.id())) {
					throw new RegraDeNegocioException("Id repetido no treino: " + s.id());
				}
				if (s.tipoOuNormal() == TipoSerie.DROP) {
					if (dropsSeguidos < 0) {
						throw new RegraDeNegocioException("O drop precisa vir logo depois de uma série");
					}
					if (++dropsSeguidos > Blocos.MAX_DROPS) {
						throw new RegraDeNegocioException("No máximo " + Blocos.MAX_DROPS + " drops por série");
					}
					continue;
				}
				dropsSeguidos = 0;
				if (s.concluida() && (s.reps() == null || s.reps() < 1)) {
					throw new RegraDeNegocioException("Série concluída precisa de pelo menos 1 repetição");
				}
			}
		}
	}

	private void validarIdsLivres(UUID id, SessaoRequest request) {
		List<UUID> exercicioIds = request.exercicios().stream().map(SessaoRequest.ExercicioRequest::id).toList();
		List<UUID> serieIds = request.exercicios().stream().flatMap(e -> e.series().stream())
				.map(SessaoRequest.SerieRequest::id).toList();
		// "in ()" é inválido no Postgres.
		if ((!exercicioIds.isEmpty() && sessoes.contarExerciciosDeOutraSessao(exercicioIds, id) > 0)
				|| (!serieIds.isEmpty() && sessoes.contarSeriesDeOutraSessao(serieIds, id) > 0)) {
			throw new RegraDeNegocioException("Id de exercício ou série já utilizado em outra sessão");
		}
	}

	private void validarUnicaEmAndamento(UUID id, SessaoRequest request, Usuario usuario) {
		if (request.estado() != EstadoSessao.EM_ANDAMENTO) {
			return;
		}
		sessoes.findFirstByUsuarioIdAndEstado(usuario.getId(), EstadoSessao.EM_ANDAMENTO)
				.filter(outra -> !outra.getId().equals(id))
				.ifPresent(outra -> {
					throw new RegraDeNegocioException("Já existe um treino em andamento");
				});
	}

	// Atualiza no lugar: recriar as coleções faria o Hibernate inserir antes de apagar e estourar a PK dos ids reaproveitados.
	private void reconciliar(Sessao sessao, SessaoRequest request, Usuario usuario) {
		Map<UUID, Exercicio> catalogo = exercicios.disponiveis(request.exercicios().stream()
				.map(SessaoRequest.ExercicioRequest::exercicioId).distinct().toList(), usuario);
		Map<UUID, ExercicioSessao> atuais = sessao.getExercicios().stream()
				.collect(Collectors.toMap(ExercicioSessao::getId, Function.identity()));

		List<ExercicioSessao> resultado = new ArrayList<>();
		for (int i = 0; i < request.exercicios().size(); i++) {
			SessaoRequest.ExercicioRequest req = request.exercicios().get(i);
			ExercicioSessao ex = atuais.get(req.id());
			if (ex == null) {
				ex = new ExercicioSessao();
				ex.setId(req.id());
				ex.setSessao(sessao);
			}
			Exercicio exercicio = catalogo.get(req.exercicioId());
			ex.setExercicio(exercicio);
			ex.setNome(exercicio.getNome());
			ex.setOrdem(i);
			ex.setMetaSeries(req.metaSeries());
			ex.setMetaRepsMin(req.metaRepsMin());
			ex.setMetaRepsMax(req.metaRepsMax());
			ex.setMetaCarga(req.metaCarga());
			ex.setMetaDescansoSegundos(req.metaDescansoSegundos());
			ex.setMetaDrops(req.metaDrops() == null ? 0 : req.metaDrops());
			ex.setPosicaoPlano(req.posicaoPlano());
			reconciliarSeries(ex, req);
			resultado.add(ex);
		}
		sessao.getExercicios().clear();
		sessao.getExercicios().addAll(resultado);
	}

	private void reconciliarSeries(ExercicioSessao ex, SessaoRequest.ExercicioRequest req) {
		Map<UUID, SerieSessao> atuais = ex.getSeries().stream()
				.collect(Collectors.toMap(SerieSessao::getId, Function.identity(), (a, b) -> a, HashMap::new));
		List<SerieSessao> resultado = new ArrayList<>();
		boolean blocoConcluido = false;
		for (int i = 0; i < req.series().size(); i++) {
			SessaoRequest.SerieRequest s = req.series().get(i);
			SerieSessao serie = atuais.get(s.id());
			if (serie == null) {
				serie = new SerieSessao();
				serie.setId(s.id());
				serie.setExercicioSessao(ex);
			}
			serie.setOrdem(i);
			serie.setReps(s.reps());
			serie.setCarga(s.carga());
			serie.setTipo(s.tipoOuNormal());
			if (serie.getTipo() == TipoSerie.DROP) {
				serie.setConcluida(blocoConcluido && s.reps() != null && s.reps() >= 1);
			}
			else {
				blocoConcluido = s.concluida();
				serie.setConcluida(s.concluida());
			}
			resultado.add(serie);
		}
		ex.getSeries().clear();
		ex.getSeries().addAll(resultado);
	}
}
