package com.trainingapp.api.controller;

import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import org.hibernate.SessionFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import com.trainingapp.api.UsuarioDeTeste;
import com.trainingapp.api.repository.ExercicioRepository;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import java.time.Instant;
import java.time.LocalTime;
import java.time.ZonedDateTime;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@WithMockUser(username = UsuarioDeTeste.ID)
@Transactional
class SessaoApiTest {

	@Autowired
	MockMvc mvc;

	@Autowired
	EntityManager em;

	@Autowired
	ExercicioRepository exercicios;

	String exercicio;
	String plano;

	@BeforeEach
	void prepararPlanoComDoisDias() throws Exception {
		exercicio = JsonPath.read(mvc.perform(post("/api/exercicios").contentType(MediaType.APPLICATION_JSON)
				.content("{\"nome\":\"Supino\",\"grupoMuscular\":\"PEITO\",\"equipamento\":\"BARRA\"}"))
				.andReturn().getResponse().getContentAsString(), "$.id");
		String item = "{\"exercicioId\":\"%s\",\"series\":3,\"repsMin\":8,\"repsMax\":12,\"cargaAlvo\":60}"
				.formatted(exercicio);
		String corpo = """
				{"nome":"ABC","objetivo":"HIPERTROFIA","dias":[
				  {"nome":"Treino A","exercicios":[%s]},
				  {"nome":"Treino B","exercicios":[%s]}]}
				""".formatted(item, item);
		plano = JsonPath.read(mvc.perform(post("/api/planos").contentType(MediaType.APPLICATION_JSON).content(corpo))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString(), "$.id");
	}

	@Test
	void rejeitaIdRepetidoEListaGigante() throws Exception {
		UUID repetido = UUID.randomUUID();
		salvar(UUID.randomUUID(), "EM_ANDAMENTO", agora(), null, serie(repetido, 8, "60", true), serie(repetido, 8, "60", true))
				.andExpect(status().isUnprocessableContent());

		String[] muitas = new String[81];
		for (int i = 0; i < muitas.length; i++) {
			muitas[i] = serie(UUID.randomUUID(), 8, "60", true);
		}
		salvar(UUID.randomUUID(), "EM_ANDAMENTO", agora(), null, muitas).andExpect(status().isBadRequest());
	}

	@Test
	void anterioresDevolveASerieDoUltimoTreinoConcluidoDoExercicio() throws Exception {
		Instant antigo = agora().minus(3, ChronoUnit.HOURS);
		salvar(UUID.randomUUID(), "CONCLUIDA", antigo, antigo.plusSeconds(60), serie(UUID.randomUUID(), 10, "50", true))
				.andExpect(status().isOk());
		Instant recente = agora().minus(1, ChronoUnit.HOURS);
		salvar(UUID.randomUUID(), "CONCLUIDA", recente, recente.plusSeconds(60), serie(UUID.randomUUID(), 8, "62.5", true),
				serie(UUID.randomUUID(), 6, "62.5", false)).andExpect(status().isOk());
		salvar(UUID.randomUUID(), "EM_ANDAMENTO", agora(), null, serie(UUID.randomUUID(), 5, "99", true))
				.andExpect(status().isOk());

		mvc.perform(get("/api/sessoes/anteriores").param("exercicioIds", exercicio))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].exercicioId").value(exercicio))
				.andExpect(jsonPath("$[0].series.length()").value(1))
				.andExpect(jsonPath("$[0].series[0].reps").value(8))
				.andExpect(jsonPath("$[0].series[0].carga").value(62.5));

		mvc.perform(get("/api/sessoes/anteriores").param("exercicioIds", UUID.randomUUID().toString()))
				.andExpect(jsonPath("$.length()").value(0));
	}

	@Test
	void anterioresPreferemOUltimoTreinoDoPlanoInformado() throws Exception {
		Instant antigo = agora().minus(3, ChronoUnit.HOURS);
		salvar(UUID.randomUUID(), "CONCLUIDA", antigo, antigo.plusSeconds(60), serie(UUID.randomUUID(), 10, "50", true))
				.andExpect(status().isOk());
		String meuPlano = plano;
		plano = UUID.randomUUID().toString(); // o mesmo exercício feito depois em outro plano
		Instant recente = agora().minus(1, ChronoUnit.HOURS);
		salvar(UUID.randomUUID(), "CONCLUIDA", recente, recente.plusSeconds(60), serie(UUID.randomUUID(), 6, "70", true))
				.andExpect(status().isOk());

		mvc.perform(get("/api/sessoes/anteriores").param("exercicioIds", exercicio).param("planoId", meuPlano))
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].series[0].reps").value(10));
		// Plano sem treino desse exercício: vale o último de qualquer plano.
		mvc.perform(get("/api/sessoes/anteriores").param("exercicioIds", exercicio).param("planoId", UUID.randomUUID().toString()))
				.andExpect(jsonPath("$[0].series[0].reps").value(6));
		mvc.perform(get("/api/sessoes/anteriores").param("exercicioIds", exercicio))
				.andExpect(jsonPath("$[0].series[0].reps").value(6));
	}

	@Test
	void anterioresDeExercicioRepetidoNaSessaoUsamAPrimeiraOcorrencia() throws Exception {
		Instant inicio = agora().minus(1, ChronoUnit.HOURS);
		UUID sessao = UUID.randomUUID();
		// ids invertidos: a 2ª ocorrência tem o menor id, para a ordem do banco não acertar por acaso
		String ocorrencia = """
				{"id":"%s","exercicioId":"%s","metaSeries":3,"metaRepsMin":8,"metaRepsMax":12,"posicaoPlano":%s,
				 "series":[%s]}""";
		String corpo = """
				{"planoId":"%s","planoNome":"ABC","diaNome":"Treino A","diaOrdem":0,"estado":"CONCLUIDA",
				 "iniciadaEm":"%s","finalizadaEm":"%s","atualizadoEm":"%s","exercicios":[%s,%s]}
				""".formatted(plano, inicio, inicio.plusSeconds(60), inicio.plusSeconds(60),
				ocorrencia.formatted("ffffffff-ffff-4fff-bfff-ffffffffffff", exercicio, "0",
						serie(UUID.randomUUID(), 10, "50", true)),
				ocorrencia.formatted("00000000-0000-4000-8000-000000000000", exercicio, "null",
						serie(UUID.randomUUID(), 6, "70", true)));
		mvc.perform(put("/api/sessoes/" + sessao).contentType(MediaType.APPLICATION_JSON).content(corpo))
				.andExpect(status().isOk());

		mvc.perform(get("/api/sessoes/anteriores").param("exercicioIds", exercicio))
				.andExpect(jsonPath("$[0].series[0].reps").value(10));
		mvc.perform(get("/api/sessoes/anteriores").param("exercicioIds", exercicio).param("planoId", plano))
				.andExpect(jsonPath("$[0].series[0].reps").value(10));
	}

	@Test
	void historicoNaoFazUmaQueryPorTreino() throws Exception {
		for (int i = 0; i < 10; i++) {
			concluir(UUID.randomUUID(), 0, "Treino A");
		}
		em.flush();
		em.clear();
		var stats = em.getEntityManagerFactory().unwrap(SessionFactory.class).getStatistics();
		stats.clear();

		mvc.perform(get("/api/sessoes")).andExpect(status().isOk());

		org.junit.jupiter.api.Assertions.assertTrue(stats.getPrepareStatementCount() < 10,
				"queries: " + stats.getPrepareStatementCount());
	}

	@Test
	void exercicioIndisponivelSomeDoSeletorMasOPlanoContinuaAbrindoEExecutando() throws Exception {
		exercicios.findById(UUID.fromString(exercicio)).orElseThrow().setDisponivel(false);

		mvc.perform(get("/api/exercicios").param("busca", "supino"))
				.andExpect(jsonPath("$[?(@.id == '%s')]".formatted(exercicio)).isEmpty());
		mvc.perform(get("/api/planos/" + plano))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.dias[0].exercicios[0].exercicioId").value(exercicio));
		concluir(UUID.randomUUID(), 0, "Treino A");
		mvc.perform(get("/api/hoje")).andExpect(jsonPath("$.proximoDia.nome").value("Treino B"));
	}

	@Test
	void hojeSemPlanoAtivoVemVazio() throws Exception {
		mvc.perform(delete("/api/planos/" + plano)).andExpect(status().isNoContent());

		mvc.perform(get("/api/hoje"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.planoId").doesNotExist())
				.andExpect(jsonPath("$.proximoDia").doesNotExist());
	}

	@Test
	void hojeMostraOPrimeiroDiaEConcluirAvancaARotacaoEDaAVolta() throws Exception {
		mvc.perform(get("/api/hoje"))
				.andExpect(jsonPath("$.planoNome").value("ABC"))
				.andExpect(jsonPath("$.totalDias").value(2))
				.andExpect(jsonPath("$.proximoDia.nome").value("Treino A"))
				.andExpect(jsonPath("$.sessaoEmAndamento").doesNotExist());

		concluir(UUID.randomUUID(), 0, "Treino A");
		mvc.perform(get("/api/hoje")).andExpect(jsonPath("$.proximoDia.nome").value("Treino B"));

		concluir(UUID.randomUUID(), 1, "Treino B");
		mvc.perform(get("/api/hoje")).andExpect(jsonPath("$.proximoDia.nome").value("Treino A"));
	}

	@Test
	void abandonarNaoAvancaARotacao() throws Exception {
		salvar(UUID.randomUUID(), "ABANDONADA", agora(), agora(), serie(UUID.randomUUID(), 8, "60", false))
				.andExpect(status().isOk());

		mvc.perform(get("/api/hoje")).andExpect(jsonPath("$.proximoDia.nome").value("Treino A"));
	}

	@Test
	void pularAvancaARotacaoSemRegistrarTreino() throws Exception {
		mvc.perform(post("/api/hoje/pular"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.proximoDia.nome").value("Treino B"));
		mvc.perform(get("/api/sessoes")).andExpect(jsonPath("$.length()").value(0));
	}

	@Test
	void naoPulaComTreinoEmAndamento() throws Exception {
		salvar(UUID.randomUUID(), "EM_ANDAMENTO", agora(), null, serie(UUID.randomUUID(), null, null, false))
				.andExpect(status().isOk());

		mvc.perform(post("/api/hoje/pular")).andExpect(status().isUnprocessableContent());
		escolherDia("1").andExpect(status().isUnprocessableContent());
	}

	@Test
	void escolheOProximoDiaEVoltaSemRegistrarTreino() throws Exception {
		escolherDia("1").andExpect(status().isOk()).andExpect(jsonPath("$.proximoDia.nome").value("Treino B"));
		escolherDia("0").andExpect(status().isOk()).andExpect(jsonPath("$.proximoDia.nome").value("Treino A"));
		mvc.perform(get("/api/sessoes")).andExpect(jsonPath("$.length()").value(0));

		concluir(UUID.randomUUID(), 0, "Treino A");
		mvc.perform(get("/api/hoje")).andExpect(jsonPath("$.proximoDia.nome").value("Treino B"));
	}

	@Test
	void recusaDiaForaDoPlanoOuAusente() throws Exception {
		escolherDia("2").andExpect(status().isUnprocessableContent());
		escolherDia("-1").andExpect(status().isUnprocessableContent());
		escolherDia("null").andExpect(status().isBadRequest());
	}

	private org.springframework.test.web.servlet.ResultActions escolherDia(String diaOrdem) throws Exception {
		return mvc.perform(put("/api/hoje/proximo-dia").contentType(MediaType.APPLICATION_JSON)
				.content("{\"diaOrdem\":" + diaOrdem + "}"));
	}

	@Test
	void salvarEhIdempotenteEAceitaReenvioDaSessaoInteiraComOsMesmosIds() throws Exception {
		UUID sessao = UUID.randomUUID();
		UUID exSessao = UUID.randomUUID();
		UUID serie1 = UUID.randomUUID();
		UUID serie2 = UUID.randomUUID();
		Instant inicio = agora();

		salvar(sessao, exSessao, "EM_ANDAMENTO", inicio, inicio, null, serie(serie1, null, null, false))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.exercicios[0].series.length()").value(1));

		salvar(sessao, exSessao, "EM_ANDAMENTO", inicio, inicio, null, serie(serie1, null, null, false))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.exercicios[0].series.length()").value(1));

		salvar(sessao, exSessao, "EM_ANDAMENTO", inicio, inicio.plusSeconds(60), null,
				serie(serie1, 10, "62.5", true), serie(serie2, null, null, false))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.exercicios[0].series.length()").value(2))
				.andExpect(jsonPath("$.exercicios[0].series[0].reps").value(10))
				.andExpect(jsonPath("$.exercicios[0].series[0].carga").value(62.5))
				.andExpect(jsonPath("$.exercicios[0].series[0].concluida").value(true));

		mvc.perform(get("/api/sessoes/" + sessao))
				.andExpect(jsonPath("$.exercicios[0].series[1].id").value(serie2.toString()))
				.andExpect(jsonPath("$.exercicios[0].posicaoPlano").value(1));
	}

	@Test
	void escritaMaisAntigaQueASalvaDa409ComASessaoAtual() throws Exception {
		UUID sessao = UUID.randomUUID();
		UUID exSessao = UUID.randomUUID();
		UUID s = UUID.randomUUID();
		Instant inicio = agora();

		salvar(sessao, exSessao, "EM_ANDAMENTO", inicio, inicio.plusSeconds(120), null, serie(s, 12, "70", true))
				.andExpect(status().isOk());
		salvar(sessao, exSessao, "EM_ANDAMENTO", inicio, inicio.plusSeconds(30), null, serie(s, 5, "20", true))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.exercicios[0].series[0].reps").value(12));
		salvar(sessao, exSessao, "CONCLUIDA", inicio, inicio.plusSeconds(60), inicio.plusSeconds(60), serie(s, 5, "20", true))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.estado").value("EM_ANDAMENTO"));
	}

	@Test
	void sessaoConcluidaNaoMudaMaisEReenvioNaoAvancaARotacaoDeNovo() throws Exception {
		UUID sessao = UUID.randomUUID();
		concluir(sessao, 0, "Treino A");

		salvar(sessao, "ABANDONADA", agora(), agora(), serie(UUID.randomUUID(), 8, "60", true))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.estado").value("CONCLUIDA"));
		concluir(sessao, 0, "Treino A");

		mvc.perform(get("/api/hoje")).andExpect(jsonPath("$.proximoDia.nome").value("Treino B"));
	}

	@Test
	void editarTreinoJaEncerradoEmOutroAparelhoDa409ComOTreinoEncerrado() throws Exception {
		UUID sessao = UUID.randomUUID();
		concluir(sessao, 0, "Treino A");

		salvar(sessao, "EM_ANDAMENTO", agora(), null, serie(UUID.randomUUID(), 8, "60", true))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.estado").value("CONCLUIDA"));
	}

	@Test
	void soUmaSessaoEmAndamentoPorVez() throws Exception {
		salvar(UUID.randomUUID(), "EM_ANDAMENTO", agora(), null, serie(UUID.randomUUID(), null, null, false))
				.andExpect(status().isOk());

		salvar(UUID.randomUUID(), "EM_ANDAMENTO", agora(), null, serie(UUID.randomUUID(), null, null, false))
				.andExpect(status().isUnprocessableContent());
	}

	@Test
	void naoRegistraTreinoRetroativoNemSessaoInconsistente() throws Exception {
		Instant ontem = agora().minus(2, ChronoUnit.DAYS);
		salvar(UUID.randomUUID(), "CONCLUIDA", ontem, ontem.plusSeconds(3600), serie(UUID.randomUUID(), 8, "60", true))
				.andExpect(status().isUnprocessableContent());

		salvar(UUID.randomUUID(), "CONCLUIDA", agora(), agora().plus(2, ChronoUnit.DAYS), serie(UUID.randomUUID(), 8, "60", true))
				.andExpect(status().isUnprocessableContent());

		salvar(UUID.randomUUID(), UUID.randomUUID(), "EM_ANDAMENTO", agora(), agora().plus(2, ChronoUnit.DAYS), null,
				serie(UUID.randomUUID(), 8, "60", true)).andExpect(status().isUnprocessableContent());

		salvar(UUID.randomUUID(), "CONCLUIDA", agora(), null, serie(UUID.randomUUID(), 8, "60", true))
				.andExpect(status().isUnprocessableContent());

		salvar(UUID.randomUUID(), "EM_ANDAMENTO", agora(), null, serie(UUID.randomUUID(), null, "60", true))
				.andExpect(status().isUnprocessableContent());
	}

	@Test
	void naoMudaOInicioDepoisDeCriadaParaFugirDoRetroativo() throws Exception {
		UUID sessao = UUID.randomUUID();
		UUID exSessao = UUID.randomUUID();
		UUID s = UUID.randomUUID();
		Instant inicio = agora();
		salvar(sessao, exSessao, "EM_ANDAMENTO", inicio, inicio, null, serie(s, 8, "60", true)).andExpect(status().isOk());

		Instant anoPassado = inicio.minus(365, ChronoUnit.DAYS);
		salvar(sessao, exSessao, "CONCLUIDA", anoPassado, inicio.plusSeconds(60), anoPassado.plusSeconds(3600), serie(s, 8, "60", true))
				.andExpect(status().isUnprocessableContent());

		salvar(sessao, exSessao, "EM_ANDAMENTO", anoPassado, inicio.plusSeconds(120), null, serie(s, 8, "60", true))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.iniciadaEm").value(inicio.toString()));
	}

	@Test
	void historicoListaSoEncerradasComTotais() throws Exception {
		salvar(UUID.randomUUID(), "CONCLUIDA", agora(), agora().plusSeconds(60),
				serie(UUID.randomUUID(), 10, "50", true), serie(UUID.randomUUID(), 8, "60", true),
				serie(UUID.randomUUID(), null, null, false))
				.andExpect(status().isOk());
		salvar(UUID.randomUUID(), "EM_ANDAMENTO", agora(), null, serie(UUID.randomUUID(), null, null, false))
				.andExpect(status().isOk());

		mvc.perform(get("/api/sessoes"))
				.andExpect(jsonPath("$.length()").value(1))
				.andExpect(jsonPath("$[0].estado").value("CONCLUIDA"))
				.andExpect(jsonPath("$[0].seriesConcluidas").value(2))
				.andExpect(jsonPath("$[0].volumeKg").value(980.0));
	}

	@Test
	void sessaoGuardaSnapshotEExcluirOPlanoNaoApagaOHistorico() throws Exception {
		UUID sessao = UUID.randomUUID();
		concluir(sessao, 0, "Treino A");

		mvc.perform(delete("/api/planos/" + plano)).andExpect(status().isNoContent());

		mvc.perform(get("/api/sessoes/" + sessao))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.planoNome").value("ABC"))
				.andExpect(jsonPath("$.diaNome").value("Treino A"))
				.andExpect(jsonPath("$.exercicios[0].nome").value("Supino"));
	}

	@Test
	void rejeitaExercicioInexistenteESessaoDesconhecidaDa404() throws Exception {
		mvc.perform(put("/api/sessoes/" + UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON)
				.content(corpo(UUID.randomUUID(), UUID.randomUUID(), "EM_ANDAMENTO", agora(), agora(), null,
						UUID.randomUUID(), serie(UUID.randomUUID(), null, null, false))))
				.andExpect(status().isUnprocessableContent());

		mvc.perform(get("/api/sessoes/" + UUID.randomUUID())).andExpect(status().isNotFound());
	}

	@Test
	void dropSetEhUmaSerieSoEODropSegueOCheckDaSerieNormal() throws Exception {
		UUID sessao = UUID.randomUUID();
		salvar(sessao, "EM_ANDAMENTO", agora(), null, serie(UUID.randomUUID(), 10, "60", true),
				drop(UUID.randomUUID(), 8, "45", false), drop(UUID.randomUUID(), null, "35", true))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.exercicios[0].series[0].tipo").value("NORMAL"))
				.andExpect(jsonPath("$.exercicios[0].series[1].tipo").value("DROP"))
				.andExpect(jsonPath("$.exercicios[0].series[1].concluida").value(true))
				.andExpect(jsonPath("$.exercicios[0].series[2].concluida").value(false));

		salvar(sessao, UUID.randomUUID(), "EM_ANDAMENTO", agora(), agora().plusSeconds(1), null,
				serie(UUID.randomUUID(), 10, "60", false), drop(UUID.randomUUID(), 8, "45", true))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.exercicios[0].series[1].concluida").value(false));
	}

	@Test
	void dropSetRendeXpComoUmaSerieSoComMais25PorCentoPorDrop() throws Exception {
		Instant inicio = agora();
		salvar(UUID.randomUUID(), "CONCLUIDA", inicio, inicio.plusSeconds(60), serie(UUID.randomUUID(), 10, "60", true),
				serie(UUID.randomUUID(), 10, "60", true), serie(UUID.randomUUID(), 10, "60", true),
				drop(UUID.randomUUID(), 8, "50", true), drop(UUID.randomUUID(), 6, "40", true))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.xpSeries").value(32))
				.andExpect(jsonPath("$.exercicios[0].xp").value(32));

		mvc.perform(get("/api/sessoes"))
				.andExpect(jsonPath("$[0].seriesConcluidas").value(3))
				.andExpect(jsonPath("$[0].volumeKg").value(2440));
	}

	@Test
	void doisDropsNaoValemPorDuasSeriesNoMinimoDoTreino() throws Exception {
		ZonedDateTime agora = ZonedDateTime.now();
		// shortcut: em 1 e 2 de janeiro o meio-dia recente pode liberar "Ano novo"; travar o Clock se isso incomodar.
		ZonedDateTime meioDia = agora.with(LocalTime.NOON);
		Instant inicio = (meioDia.plusMinutes(1).isAfter(agora) ? meioDia.minusDays(1) : meioDia).toInstant();
		salvar(UUID.randomUUID(), "CONCLUIDA", inicio, inicio.plusSeconds(60), serie(UUID.randomUUID(), 10, "60", true),
				drop(UUID.randomUUID(), 8, "50", true), drop(UUID.randomUUID(), 6, "40", true))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.xpGanho").value(0));
	}

	@Test
	void rejeitaDropSemSerieAntesEMaisDeTresDrops() throws Exception {
		salvar(UUID.randomUUID(), "EM_ANDAMENTO", agora(), null, drop(UUID.randomUUID(), 8, "50", false))
				.andExpect(status().isUnprocessableContent());
		salvar(UUID.randomUUID(), "EM_ANDAMENTO", agora(), null, serie(UUID.randomUUID(), 10, "60", false),
				drop(UUID.randomUUID(), 8, "50", false), drop(UUID.randomUUID(), 8, "40", false),
				drop(UUID.randomUUID(), 8, "30", false), drop(UUID.randomUUID(), 8, "20", false))
				.andExpect(status().isUnprocessableContent());
	}

	@Test
	void anterioresTrazemOTipoDaSerie() throws Exception {
		Instant antigo = agora().minus(1, ChronoUnit.HOURS);
		salvar(UUID.randomUUID(), "CONCLUIDA", antigo, antigo.plusSeconds(60), serie(UUID.randomUUID(), 10, "60", true),
				drop(UUID.randomUUID(), 8, "45", true)).andExpect(status().isOk());

		mvc.perform(get("/api/sessoes/anteriores").param("exercicioIds", exercicio))
				.andExpect(jsonPath("$[0].series[0].tipo").value("NORMAL"))
				.andExpect(jsonPath("$[0].series[1].tipo").value("DROP"))
				.andExpect(jsonPath("$[0].series[1].carga").value(45));
	}

	@Test
	void concluirComOMaximoDaFaixaSobeOAlvoDoItemDoPlanoParaOProximoMultiploDe5() throws Exception {
		Instant inicio = agora();
		UUID sessao = UUID.randomUUID();
		String corpo = corpo(sessao, UUID.randomUUID(), "CONCLUIDA", inicio, inicio.plusSeconds(60), inicio.plusSeconds(60),
				UUID.fromString(exercicio), serie(UUID.randomUUID(), 12, "60", true), serie(UUID.randomUUID(), 12, "60", true),
				serie(UUID.randomUUID(), 12, "62.5", true)).replace("\"posicaoPlano\":1", "\"posicaoPlano\":0");
		mvc.perform(put("/api/sessoes/" + sessao).contentType(MediaType.APPLICATION_JSON).content(corpo))
				.andExpect(status().isOk());

		mvc.perform(get("/api/planos/" + plano))
				.andExpect(jsonPath("$.dias[0].exercicios[0].cargaAlvo").value(65))
				.andExpect(jsonPath("$.dias[1].exercicios[0].cargaAlvo").value(60));
		// O treino guarda o alvo de quando foi feito.
		mvc.perform(get("/api/sessoes/" + sessao)).andExpect(jsonPath("$.exercicios[0].metaCarga").value(60));
	}

	private void concluir(UUID sessao, int diaOrdem, String diaNome) throws Exception {
		Instant inicio = agora();
		mvc.perform(put("/api/sessoes/" + sessao).contentType(MediaType.APPLICATION_JSON)
				.content(corpo(sessao, UUID.randomUUID(), "CONCLUIDA", inicio, inicio.plusSeconds(60),
						inicio.plusSeconds(60), UUID.fromString(exercicio), diaOrdem, diaNome,
						serie(UUID.randomUUID(), 10, "60", true))))
				.andExpect(status().isOk());
	}

	private org.springframework.test.web.servlet.ResultActions salvar(UUID sessao, String estado, Instant inicio,
			Instant fim, String... series) throws Exception {
		return salvar(sessao, UUID.randomUUID(), estado, inicio, inicio, fim, series);
	}

	private org.springframework.test.web.servlet.ResultActions salvar(UUID sessao, UUID exSessao, String estado,
			Instant inicio, Instant atualizado, Instant fim, String... series) throws Exception {
		return mvc.perform(put("/api/sessoes/" + sessao).contentType(MediaType.APPLICATION_JSON)
				.content(corpo(sessao, exSessao, estado, inicio, atualizado, fim, UUID.fromString(exercicio), series)));
	}

	private String corpo(UUID sessao, UUID exSessao, String estado, Instant inicio, Instant atualizado, Instant fim,
			UUID exercicioId, String... series) {
		return corpo(sessao, exSessao, estado, inicio, atualizado, fim, exercicioId, 0, "Treino A", series);
	}

	private String corpo(UUID sessao, UUID exSessao, String estado, Instant inicio, Instant atualizado, Instant fim,
			UUID exercicioId, int diaOrdem, String diaNome, String... series) {
		return """
				{"planoId":"%s","planoNome":"ABC","diaNome":"%s","diaOrdem":%d,"estado":"%s",
				 "iniciadaEm":"%s","finalizadaEm":%s,"atualizadoEm":"%s",
				 "exercicios":[{"id":"%s","exercicioId":"%s","metaSeries":3,"metaRepsMin":8,"metaRepsMax":12,
				   "metaCarga":60,"metaDescansoSegundos":90,"metaDrops":2,"posicaoPlano":1,"series":[%s]}]}
				""".formatted(plano, diaNome, diaOrdem, estado, inicio, fim == null ? "null" : "\"" + fim + "\"",
				atualizado, exSessao, exercicioId, String.join(",", series));
	}

	private static String serie(UUID id, Integer reps, String carga, boolean concluida) {
		return "{\"id\":\"%s\",\"reps\":%s,\"carga\":%s,\"concluida\":%s}".formatted(id, reps, carga, concluida);
	}

	private static String drop(UUID id, Integer reps, String carga, boolean concluida) {
		return "{\"id\":\"%s\",\"reps\":%s,\"carga\":%s,\"concluida\":%s,\"tipo\":\"DROP\"}"
				.formatted(id, reps, carga, concluida);
	}

	private static Instant agora() {
		return Instant.now().truncatedTo(ChronoUnit.SECONDS);
	}
}
