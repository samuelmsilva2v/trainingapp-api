package com.trainingapp.api.service;

import com.trainingapp.api.domain.Conquistas;
import com.trainingapp.api.domain.Desafios;
import com.trainingapp.api.domain.RegrasGamificacao;
import com.trainingapp.api.domain.HistoricoTreinos;
import com.trainingapp.api.domain.Blocos;
import com.trainingapp.api.domain.Maestria;
import com.trainingapp.api.dto.MaestriaResponse;
import com.trainingapp.api.exception.RegraNegocioException;
import com.trainingapp.api.repository.SeriesExercicio;
import com.trainingapp.api.security.UsuarioAtual;
import com.trainingapp.api.dto.ConquistaResponse;
import com.trainingapp.api.dto.DesafioResponse;
import com.trainingapp.api.dto.GamificacaoResponse;
import com.trainingapp.api.model.Exercicio;
import com.trainingapp.api.model.ExercicioSessao;
import com.trainingapp.api.model.SerieSessao;
import com.trainingapp.api.model.Sessao;
import com.trainingapp.api.model.enums.TipoXp;
import com.trainingapp.api.model.Usuario;
import com.trainingapp.api.model.EventoXp;
import com.trainingapp.api.repository.ExercicioRepository;
import com.trainingapp.api.repository.RegistroPesoRepository;
import com.trainingapp.api.repository.PlanoRepository;
import com.trainingapp.api.repository.SessaoRepository;
import com.trainingapp.api.repository.TreinoConta;
import com.trainingapp.api.repository.EventoXpRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@Transactional
public class GamificacaoService {

	// O Postgres rejeita parâmetro nulo no JPQL.
	private static final UUID SEM_TREINO_ATUAL = new UUID(0, 0);

	private final EventoXpRepository eventos;
	private final SessaoRepository sessoes;
	private final PlanoRepository planos;
	private final RegistroPesoRepository pesos;
	private final ExercicioRepository exercicios;
	private final UsuarioAtual usuarioAtual;
	private final Clock relogio;

	public GamificacaoService(EventoXpRepository eventos, SessaoRepository sessoes, PlanoRepository planos, RegistroPesoRepository pesos,
			ExercicioRepository exercicios, UsuarioAtual usuarioAtual, Clock relogio) {
		this.exercicios = exercicios;
		this.planos = planos;
		this.pesos = pesos;
		this.eventos = eventos;
		this.sessoes = sessoes;
		this.usuarioAtual = usuarioAtual;
		this.relogio = relogio;
	}

	public void registrarSessaoConcluida(Sessao sessao) {
		if (eventos.existsBySessaoId(sessao.getId())) {
			return;
		}
		eventos.saveAllAndFlush(calcularEventos(sessao, sessao.getFinalizadoEm()));
	}

	@Transactional(readOnly = true)
	public Ganho previa(Sessao sessao) {
		return Ganho.de(calcularEventos(sessao, relogio.instant()));
	}

	private List<EventoXp> calcularEventos(Sessao sessao, Instant fim) {
		LocalDate dia = diaTreino(fim);
		List<EventoXp> novos = new ArrayList<>(eventosTreino(sessao, fim));
		List<EventoXp> todos = new ArrayList<>(eventos.findByUsuarioId(sessao.getUsuario().getId()));
		todos.addAll(novos);
		// Desafios antes das conquistas: o XP deles pode liberar uma conquista de nível.
		List<EventoXp> desafios = desafiosNovos(sessao, dia, todos);
		novos.addAll(desafios);
		todos.addAll(desafios);
		novos.addAll(conquistasNovas(sessao, dia, todos, historico(sessao.getUsuario().getId(), sessao.getId(), fim, todos)));
		return novos;
	}

	private List<EventoXp> desafiosNovos(Sessao sessao, LocalDate dia, List<EventoXp> todos) {
		Desafios.Semana semana = semana(sessao.getUsuario().getId(), sessao, dia, todos);
		Set<String> creditados = codigosCreditados(todos);
		List<EventoXp> novos = new ArrayList<>();
		for (Desafios.Desafio d : Desafios.sortear(sessao.getUsuario().getId(), dia)) {
			String codigo = Desafios.codigo(d, dia);
			if (Desafios.progresso(d, semana, dia) >= d.meta() && creditados.add(codigo)) {
				EventoXp e = evento(sessao.getUsuario(), sessao, TipoXp.DESAFIO, d.xp(), null, dia);
				e.setCodigo(codigo);
				novos.add(e);
			}
		}
		return novos;
	}

	/** Os treinos válidos da semana de {@code dia}; {@code atual} é o treino sendo concluído (ou nulo), que ainda pode não estar gravado. */
	private Desafios.Semana semana(UUID usuarioId, Sessao atual, LocalDate dia, List<EventoXp> todos) {
		Set<UUID> validos = sessoesSemana(todos, TipoXp.SERIES, dia);
		List<Sessao> treinos = new ArrayList<>(sessoes.findAllById(validos.stream().filter(id -> atual == null || !id.equals(atual.getId())).toList()));
		if (atual != null && validos.contains(atual.getId())) {
			treinos.add(atual);
		}
		Instant agora = relogio.instant();
		List<Desafios.Treino> resumidos = treinos.stream()
				.map(s -> Desafios.Treino.de(s, s.getFinalizadoEm() == null ? agora : s.getFinalizadoEm())).toList();

		// Exercício novo: a primeira vez dele (em qualquer treino concluído) cai nesta semana, num treino válido dela.
		UUID idAtual = atual == null ? SEM_TREINO_ATUAL : atual.getId();
		java.util.Map<UUID, LocalDate> diaDoTreino = new java.util.HashMap<>();
		sessoes.treinosConta(usuarioId, idAtual)
				.forEach(t -> diaDoTreino.put(t.id(), t.finalizadoEm() == null ? dia : diaTreino(t.finalizadoEm())));
		java.util.Map<UUID, LocalDate> primeiraVez = new java.util.HashMap<>();
		Set<UUID> daSemana = new HashSet<>();
		for (var e : sessoes.exerciciosConta(usuarioId, idAtual)) {
			LocalDate d = diaDoTreino.get(e.sessaoId());
			if (d != null) {
				primeiraVez.merge(e.exercicioId(), d, (a, b) -> a.isBefore(b) ? a : b);
			}
			if (validos.contains(e.sessaoId())) {
				daSemana.add(e.exercicioId());
			}
		}
		int novos = (int) daSemana.stream().filter(x -> !primeiraVez.getOrDefault(x, dia).isBefore(Desafios.primeiroDiaSemana(dia))).count();

		return new Desafios.Semana(diasTreino(todos), recordesSemana(todos, dia), sessoesSemana(todos, TipoXp.PROGRESSO, dia).size(),
				novos, resumidos);
	}

	private static Set<UUID> sessoesSemana(List<EventoXp> todos, TipoXp tipo, LocalDate dia) {
		return todos.stream().filter(e -> e.getTipo() == tipo && e.getSessaoId() != null && Desafios.pertenceSemana(e.getDia(), dia))
				.collect(Collectors.groupingBy(EventoXp::getSessaoId, Collectors.summingInt(EventoXp::getPontos)))
				.entrySet().stream().filter(x -> x.getValue() > 0).map(java.util.Map.Entry::getKey).collect(Collectors.toSet());
	}

	private static int recordesSemana(List<EventoXp> todos, LocalDate dia) {
		return todos.stream().filter(e -> e.getTipo() == TipoXp.RECORDE && Desafios.pertenceSemana(e.getDia(), dia))
				.mapToInt(e -> Integer.signum(e.getPontos())).sum();
	}

	private List<EventoXp> conquistasNovas(Sessao sessao, LocalDate dia, List<EventoXp> todos, HistoricoTreinos.Totais historico) {
		Usuario usuario = sessao.getUsuario();
		Set<String> creditadas = codigosCreditados(todos);
		List<EventoXp> novas = new ArrayList<>();
		while (true) {
			List<ConquistaResponse> lista = Conquistas.avaliar(totais(todos), historico);
			java.util.Map<String, Long> faixasPorFamilia = lista.stream()
					.collect(Collectors.groupingBy(ConquistaResponse::familia, Collectors.counting()));
			List<EventoXp> rodada = new ArrayList<>();
			for (ConquistaResponse c : lista) {
				if (c.conquistada() && creditadas.add(c.codigo())) {
					EventoXp e = evento(usuario, sessao, TipoXp.CONQUISTA,
							RegrasGamificacao.xpConquista(c.faixa(), faixasPorFamilia.get(c.familia()) == 1), null, dia);
					e.setCodigo(c.codigo());
					rodada.add(e);
				}
			}
			if (rodada.isEmpty()) {
				return novas;
			}
			novas.addAll(rodada);
			todos.addAll(rodada);
		}
	}

	private static Set<String> codigosCreditados(List<EventoXp> eventos) {
		return eventos.stream().filter(e -> e.getCodigo() != null)
				.map(EventoXp::getCodigo).collect(Collectors.toCollection(HashSet::new));
	}

	private List<EventoXp> eventosTreino(Sessao sessao, Instant fim) {
		Usuario usuario = sessao.getUsuario();
		LocalDate dia = diaTreino(fim);
		if (eventos.findByUsuarioIdAndTipoAndDia(usuario.getId(), TipoXp.SERIES, dia).stream()
				.mapToInt(EventoXp::getPontos).sum() > 0) {
			return List.of();
		}
		int concluidas = sessao.getExercicios().stream().mapToInt(e -> Blocos.concluidos(e.getSeries())).sum();
		if (concluidas < RegrasGamificacao.SERIES_MINIMAS) {
			return List.of();
		}

		List<EventoXp> novos = new ArrayList<>();
		java.util.Collection<Blocos.Xp> xp = xpExercicios(sessao).values();
		EventoXp series = evento(usuario, sessao, TipoXp.SERIES, xp.stream().mapToInt(Blocos.Xp::series).sum(), null, dia);
		series.setDiaUnico(dia);
		novos.add(series);
		int xpProgresso = xp.stream().mapToInt(Blocos.Xp::progresso).sum();
		if (xpProgresso > 0) {
			novos.add(evento(usuario, sessao, TipoXp.PROGRESSO, xpProgresso, null, dia));
		}
		Set<UUID> premiados = new HashSet<>();
		for (ExercicioSessao exercicio : sessao.getExercicios()) {
			if (!premiados.contains(exercicio.getExercicio().getId()) && bateuRecorde(usuario, sessao, exercicio)) {
				premiados.add(exercicio.getExercicio().getId());
				novos.add(evento(usuario, sessao, TipoXp.RECORDE, RegrasGamificacao.XP_RECORDE,
						exercicio.getExercicio().getId(), dia));
			}
		}
		Set<LocalDate> dias = diasTreino(eventos.findByUsuarioIdAndTipo(usuario.getId(), TipoXp.SERIES));
		dias.removeIf(d -> d.isAfter(dia));
		dias.add(dia);
		int xpSequencia = RegrasGamificacao.xpSequencia(RegrasGamificacao.streak(dias, dia).atual());
		if (xpSequencia > 0) {
			novos.add(evento(usuario, sessao, TipoXp.STREAK, xpSequencia, null, dia));
		}
		return novos;
	}

	/** XP de cada exercício do treino; o progresso compara com o último treino concluído antes deste. */
	public java.util.Map<UUID, Blocos.Xp> xpExercicios(Sessao sessao) {
		java.util.Map<UUID, List<SerieSessao>> anteriores = new java.util.HashMap<>();
		return Blocos.xpSessao(sessao.getExercicios(), e -> anteriores.computeIfAbsent(e.getExercicio().getId(),
				id -> sessoes.ocorrenciasAntes(sessao.getUsuario().getId(), id, sessao.getIniciadoEm(),
						org.springframework.data.domain.PageRequest.of(0, 1))
						.stream().findFirst().map(ExercicioSessao::getSeries).orElse(List.of())));
	}

	private static Set<LocalDate> diasTreino(List<EventoXp> eventos) {
		return eventos.stream()
				.filter(e -> e.getTipo() == TipoXp.SERIES)
				.collect(Collectors.groupingBy(EventoXp::getDia, Collectors.summingInt(EventoXp::getPontos)))
				.entrySet().stream().filter(d -> d.getValue() > 0).map(java.util.Map.Entry::getKey)
				.collect(Collectors.toCollection(HashSet::new));
	}

	public void estornar(UUID sessaoId) {
		List<EventoXp> estornos = new ArrayList<>();
		LocalDate diaDoTreino = null;
		Usuario usuario = null;
		for (EventoXp original : eventos.findBySessaoIdIn(List.of(sessaoId))) {
			if (original.getPontos() <= 0 || original.getTipo() == TipoXp.CONQUISTA || original.getTipo() == TipoXp.DESAFIO) {
				continue;
			}
			if (original.getTipo() == TipoXp.SERIES) {
				diaDoTreino = original.getDia();
				usuario = original.getUsuario();
			}
			EventoXp estorno = evento(original.getUsuario(), original.getSessaoId(), original.getTipo(),
					-original.getPontos(), original.getExercicioId(), original.getDia());
			estornos.add(estorno);
			original.setDiaUnico(null);
		}
		// Flush antes de promover: o Hibernate insere antes de atualizar, e o dia_único do novo treino colidiria com o antigo.
		eventos.saveAllAndFlush(estornos);
		if (diaDoTreino != null) {
			promoverOutroTreinoDia(usuario, diaDoTreino, sessaoId);
		}
	}

	/**
	 * Apagado o treino que rendeu o XP do dia, o próximo treino válido do mesmo dia passa a ser o primeiro: ganha o XP de
	 * séries, progresso, recordes e sequência, e o dia continua contando na sequência.
	 */
	private void promoverOutroTreinoDia(Usuario usuario, LocalDate dia, UUID apagada) {
		Instant de = dia.atStartOfDay(relogio.getZone()).toInstant();
		Instant ate = dia.plusDays(1).atStartOfDay(relogio.getZone()).toInstant().minusNanos(1);
		for (Sessao outra : sessoes.findByUsuarioIdAndEstadoAndFinalizadoEmBetweenOrderByFinalizadoEmAsc(usuario.getId(),
				com.trainingapp.api.model.enums.EstadoSessao.CONCLUIDA, de, ate)) {
			boolean jaRendeu = eventos.findBySessaoIdIn(List.of(outra.getId())).stream()
					.anyMatch(e -> e.getTipo() == TipoXp.SERIES);
			if (outra.getId().equals(apagada) || jaRendeu) {
				continue;
			}
			List<EventoXp> novos = eventosTreino(outra, outra.getFinalizadoEm());
			if (!novos.isEmpty()) {
				eventos.saveAllAndFlush(novos);
				return;
			}
		}
	}

	private boolean bateuRecorde(Usuario usuario, Sessao sessao, ExercicioSessao exercicio) {
		if (exercicio.getExercicio().isPesoCorporal()) {
			int maisRepsAgora = exercicio.getSeries().stream()
					.filter(s -> s.isConcluida() && s.getReps() != null)
					.mapToInt(SerieSessao::getReps).max().orElse(0);
			Integer anterior = sessoes.maisRepsAnterior(usuario.getId(), exercicio.getExercicio().getId(), sessao.getId());
			return maisRepsAgora >= 1 && anterior != null && maisRepsAgora > anterior;
		}
		BigDecimal melhorAgora = exercicio.getSeries().stream()
				.filter(s -> s.isConcluida() && s.getReps() != null && s.getReps() >= 1 && s.getCarga() != null)
				.map(SerieSessao::getCarga)
				.max(BigDecimal::compareTo)
				.orElse(null);
		if (melhorAgora == null || melhorAgora.signum() <= 0) {
			return false;
		}
		BigDecimal anterior = sessoes.maiorCargaAnterior(usuario.getId(), exercicio.getExercicio().getId(),
				sessao.getId());
		return anterior != null && melhorAgora.compareTo(anterior) > 0;
	}

	private EventoXp evento(Usuario usuario, Sessao sessao, TipoXp tipo, int pontos, UUID exercicioId, LocalDate dia) {
		return evento(usuario, sessao.getId(), tipo, pontos, exercicioId, dia);
	}

	private EventoXp evento(Usuario usuario, UUID sessaoId, TipoXp tipo, int pontos, UUID exercicioId, LocalDate dia) {
		EventoXp e = new EventoXp();
		e.setUsuario(usuario);
		e.setSessaoId(sessaoId);
		e.setTipo(tipo);
		e.setPontos(pontos);
		e.setExercicioId(exercicioId);
		e.setDia(dia);
		return e;
	}

	private LocalDate diaTreino(Instant instante) {
		return instante.atZone(relogio.getZone()).toLocalDate();
	}

	@Transactional(readOnly = true)
	public int nivel(Usuario usuario) {
		return RegrasGamificacao.nivel(eventos.findByUsuarioId(usuario.getId()).stream().mapToLong(EventoXp::getPontos).sum());
	}

	@Transactional(readOnly = true)
	public MaestriaResponse maestria(LocalDate de, LocalDate ate) {
		if (de != null && ate != null && de.isAfter(ate)) {
			throw new RegraNegocioException("O início do período deve ser antes do fim.");
		}
		UUID usuarioId = usuarioAtual.obter().getId();
		List<SeriesExercicio> feitos = sessoes.seriesPorExercicio(usuarioId);
		Map<UUID, List<Maestria.Secundario>> secundarios = exercicios.findAllById(feitos.stream().map(SeriesExercicio::exercicioId).toList())
				.stream().collect(Collectors.toMap(Exercicio::getId, e -> e.getSecundarios().stream()
						.map(s -> new Maestria.Secundario(s.getGrupo(), s.getFator().doubleValue())).toList()));
		return new MaestriaResponse(Maestria.grupos(feitos, secundarios, LocalDate.now(relogio), relogio.getZone()),
				Maestria.exercicios(feitos, secundarios, Maestria.totaisPeriodo(sessoes.seriesPorTreino(usuarioId), de, ate, relogio.getZone())));
	}

	@Transactional(readOnly = true)
	public GamificacaoResponse resumo() {
		Usuario usuario = usuarioAtual.obter();
		List<EventoXp> todos = eventos.findByUsuarioId(usuario.getId());

		long xp = todos.stream().mapToLong(EventoXp::getPontos).sum();
		Set<LocalDate> dias = diasTreino(todos);
		LocalDate hoje = LocalDate.now(relogio);
		RegrasGamificacao.Streak streak = RegrasGamificacao.streak(dias, hoje);
		Conquistas.Totais totais = totais(todos);
		int nivel = totais.nivel();
		Set<String> creditadas = codigosCreditados(todos);
		List<ConquistaResponse> conquistas = Conquistas.avaliar(totais, historico(usuario.getId(), null, null, todos)).stream()
				.map(c -> c.conquistada() || !creditadas.contains(c.codigo()) ? c
						: new ConquistaResponse(c.codigo(), c.nome(), c.descricao(), true, c.familia(), c.faixa(), c.progresso(),
								c.meta(), c.oculta()))
				.toList();

		Desafios.Semana semana = semana(usuario.getId(), null, hoje, todos);
		List<DesafioResponse> desafios = Desafios.sortear(usuario.getId(), hoje).stream()
				.map(d -> {
					int progresso = Desafios.progresso(d, semana, hoje);
					return new DesafioResponse(d.codigo(), d.nome(), d.dificuldade(), progresso, d.meta(), d.unidade(), d.xp(),
							progresso >= d.meta() || creditadas.contains(Desafios.codigo(d, hoje)));
				})
				.toList();

		return new GamificacaoResponse(xp, nivel, RegrasGamificacao.titulo(nivel), RegrasGamificacao.xpInicioNivel(nivel), RegrasGamificacao.xpParaNivel(nivel + 1),
				streak.atual(), streak.melhor(), streak.congelamentos(), streak.congelada(), dias.size(), totais.recordes(), dias.contains(hoje), conquistas, desafios,
				Desafios.ultimoDiaSemana(hoje));
	}

	private HistoricoTreinos.Totais historico(UUID usuarioId, UUID atual, Instant fim, List<EventoXp> todos) {
		UUID idAtual = atual == null ? SEM_TREINO_ATUAL : atual;
		List<TreinoConta> treinos = sessoes.treinosConta(usuarioId, idAtual).stream()
				.map(t -> t.id().equals(atual) ? new TreinoConta(t.id(), fim, t.planoId(), t.diaOrdem()) : t)
				.toList();
		Set<UUID> validos = HistoricoTreinos.validos(todos.stream().filter(e -> e.getTipo() == TipoXp.SERIES)
				.collect(Collectors.groupingBy(EventoXp::getSessaoId, Collectors.summingInt(EventoXp::getPontos))));
		java.util.NavigableMap<LocalDate, java.math.BigDecimal> pesoAte = new java.util.TreeMap<>();
		pesos.findByUsuarioIdOrderByDataAsc(usuarioId).forEach(p -> pesoAte.put(p.getData(), p.getPesoKg()));
		java.util.Map<UUID, Integer> diasPorPlano = new java.util.HashMap<>();
		planos.diasPorPlano(usuarioId).forEach(l -> diasPorPlano.put((UUID) l[0], ((Number) l[1]).intValue()));
		return HistoricoTreinos.totais(treinos, validos, sessoes.exerciciosConta(usuarioId, idAtual),
				HistoricoTreinos.blocosComDrop(sessoes.seriesComDrop(usuarioId)), pesoAte, diasPorPlano, relogio.getZone());
	}

	private static Conquistas.Totais totais(List<EventoXp> todos) {
		long xp = todos.stream().mapToLong(EventoXp::getPontos).sum();
		Set<LocalDate> dias = diasTreino(todos);
		int recordes = todos.stream().filter(e -> e.getTipo() == TipoXp.RECORDE).mapToInt(e -> Integer.signum(e.getPontos())).sum();

		Set<UUID> exerciciosComRecorde = new HashSet<>();
		boolean diaInspirado = false;
		for (java.util.Map<UUID, Integer> porExercicio : todos.stream()
				.filter(e -> e.getTipo() == TipoXp.RECORDE)
				.collect(Collectors.groupingBy(EventoXp::getSessaoId, Collectors.groupingBy(EventoXp::getExercicioId,
						Collectors.summingInt(e -> Integer.signum(e.getPontos())))))
				.values()) {
			List<UUID> valendo = porExercicio.entrySet().stream().filter(r -> r.getValue() > 0)
					.map(java.util.Map.Entry::getKey).toList();
			exerciciosComRecorde.addAll(valendo);
			diaInspirado |= valendo.size() >= RegrasGamificacao.RECORDES_DIA_INSPIRADO;
		}
		int melhorStreak = RegrasGamificacao.streak(dias, LocalDate.MAX).melhor();
		return new Conquistas.Totais(dias.size(), melhorStreak, RegrasGamificacao.melhorSemanasFirmes(dias), recordes,
				exerciciosComRecorde.size(), RegrasGamificacao.nivel(xp), RegrasGamificacao.voltouAposPausa(dias), diaInspirado);
	}

	@Transactional(readOnly = true)
	public java.util.Map<UUID, Ganho> ganhos(java.util.Collection<UUID> sessaoIds) {
		if (sessaoIds.isEmpty()) {
			return java.util.Map.of();
		}
		return eventos.findBySessaoIdIn(sessaoIds).stream()
				.collect(Collectors.groupingBy(EventoXp::getSessaoId,
						Collectors.collectingAndThen(Collectors.toList(), Ganho::de)));
	}

	@io.swagger.v3.oas.annotations.media.Schema(description = "Conquista desbloqueada no treino e o XP que creditou")
	public record ConquistaGanha(String codigo, String nome, int xp) {
	}

	@io.swagger.v3.oas.annotations.media.Schema(description = "Desafio da semana cumprido no treino e o XP que creditou")
	public record DesafioGanho(String codigo, String nome, int xp) {
	}

	public record Ganho(int xp, int xpSeries, int xpProgresso, int xpRecordes, int xpStreak, int xpConquistas, int xpDesafios,
			List<UUID> recordes, List<ConquistaGanha> conquistas, List<DesafioGanho> desafios) {

		public static final Ganho NENHUM = new Ganho(0, 0, 0, 0, 0, 0, 0, List.of(), List.of(), List.of());

		static Ganho de(List<EventoXp> eventos) {
			int series = pontos(eventos, TipoXp.SERIES);
			int progresso = pontos(eventos, TipoXp.PROGRESSO);
			int recordes = pontos(eventos, TipoXp.RECORDE);
			int streak = pontos(eventos, TipoXp.STREAK);
			int conquistas = pontos(eventos, TipoXp.CONQUISTA);
			int desafios = pontos(eventos, TipoXp.DESAFIO);
			return new Ganho(series + progresso + recordes + streak + conquistas + desafios, series, progresso, recordes, streak,
					conquistas, desafios,
					eventos.stream().filter(e -> e.getTipo() == TipoXp.RECORDE).map(EventoXp::getExercicioId).toList(),
					eventos.stream().filter(e -> e.getTipo() == TipoXp.CONQUISTA && e.getPontos() > 0)
							.map(e -> new ConquistaGanha(e.getCodigo(), Conquistas.NOMES.getOrDefault(e.getCodigo(), e.getCodigo()),
									e.getPontos()))
							.toList(),
					eventos.stream().filter(e -> e.getTipo() == TipoXp.DESAFIO && e.getPontos() > 0)
							.map(e -> {
								Desafios.Desafio d = Desafios.porCodigo(e.getCodigo());
								return new DesafioGanho(d == null ? e.getCodigo() : d.codigo(), d == null ? e.getCodigo() : d.nome(),
										e.getPontos());
							})
							.toList());
		}

		private static int pontos(List<EventoXp> eventos, TipoXp tipo) {
			return eventos.stream().filter(e -> e.getTipo() == tipo).mapToInt(EventoXp::getPontos).sum();
		}
	}
}
