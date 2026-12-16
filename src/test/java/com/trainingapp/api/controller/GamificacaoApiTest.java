package com.trainingapp.api.controller;

import com.trainingapp.api.domain.Desafios;
import com.trainingapp.api.model.Plano;
import com.trainingapp.api.model.enums.TipoXp;
import com.trainingapp.api.model.XpEvent;
import com.trainingapp.api.repository.UsuarioRepository;
import com.trainingapp.api.repository.XpEventRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import com.trainingapp.api.UsuarioDeTeste;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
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
@Import(GamificacaoApiTest.RelogioDeTeste.class)
class GamificacaoApiTest {

	private static final String FUSO_ADIANTADO = "Pacific/Kiritimati";
	private static final String FUSO_ATRASADO = "Pacific/Pago_Pago";

	// Relógio parado numa quarta: os desafios semanais dependem do dia da semana.
	static class RelogioMutavel extends Clock {
		static final Instant AGORA = Instant.parse("2026-10-28T20:00:00Z");

		private volatile ZoneId zona = ZoneId.systemDefault();

		void definirZona(ZoneId nova) {
			zona = nova;
		}

		@Override
		public ZoneId getZone() {
			return zona;
		}

		@Override
		public Clock withZone(ZoneId nova) {
			return Clock.fixed(AGORA, nova);
		}

		@Override
		public Instant instant() {
			return AGORA;
		}
	}

	@TestConfiguration(proxyBeanMethods = false)
	static class RelogioDeTeste {
		@Bean
		@Primary
		RelogioMutavel relogioDeTeste() {
			return new RelogioMutavel();
		}
	}

	@Autowired
	MockMvc mvc;

	@Autowired
	RelogioMutavel relogio;

	@Autowired
	XpEventRepository eventos;

	@Autowired
	UsuarioRepository usuarios;

	String supino;
	int deslocamento;

	@BeforeEach
	void criarExercicio() throws Exception {
		relogio.definirZona(ZoneId.systemDefault());
		supino = JsonPath.read(mvc.perform(post("/api/exercicios").contentType(MediaType.APPLICATION_JSON)
				.content("{\"nome\":\"Supino\",\"grupoMuscular\":\"PEITO\",\"equipamento\":\"BARRA\"}"))
				.andReturn().getResponse().getContentAsString(), "$.id");
		// Os desafios são sorteados: fora dos testes deles, já creditados (com 0 XP) para não mexer nas somas.
		for (Desafios.Desafio d : Desafios.daSemana(UUID.fromString(UsuarioDeTeste.ID), LocalDate.now(relogio))) {
			XpEvent e = new XpEvent();
			e.setUsuario(usuarios.getReferenceById(UUID.fromString(UsuarioDeTeste.ID)));
			e.setSessaoId(UUID.randomUUID());
			e.setTipo(TipoXp.DESAFIO);
			e.setDia(LocalDate.now(relogio));
			e.setCodigo(Desafios.codigo(d, LocalDate.now(relogio)));
			eventos.save(e);
		}
	}

	private void liberarDesafios() {
		eventos.deleteAll(eventos.findByUsuarioId(UUID.fromString(UsuarioDeTeste.ID)).stream()
				.filter(e -> e.getTipo() == TipoXp.DESAFIO).toList());
	}

	@Test
	void sessaoValidaRendeXpPorSerieEApareceNoResumo() throws Exception {
		concluir(3, "60").andExpect(jsonPath("$.xpGanho").value(52)).andExpect(jsonPath("$.recordes.length()").value(0))
				.andExpect(jsonPath("$.xpSeries").value(27))
				.andExpect(jsonPath("$.xpConquistas").value(25))
				.andExpect(jsonPath("$.conquistas[0].codigo").value("PRIMEIRO_TREINO"))
				.andExpect(jsonPath("$.conquistas[0].nome").value("Primeiro treino"))
				.andExpect(jsonPath("$.conquistas[0].xp").value(25))
				.andExpect(jsonPath("$.exercicios[0].xp").value(27))
				.andExpect(jsonPath("$.xpRecordes").value(0));

		mvc.perform(get("/api/gamificacao"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.xpTotal").value(52))
				.andExpect(jsonPath("$.nivel").value(1))
				.andExpect(jsonPath("$.titulo").value("Iniciante"))
				.andExpect(jsonPath("$.xpInicioDoNivel").value(0))
				.andExpect(jsonPath("$.xpProximoNivel").value(283))
				.andExpect(jsonPath("$.streakAtual").value(1))
				.andExpect(jsonPath("$.congelamentos").value(0))
				.andExpect(jsonPath("$.congelada").value(false))
				.andExpect(jsonPath("$.treinos").value(1))
				.andExpect(jsonPath("$.treinouHoje").value(true))
				.andExpect(jsonPath("$.conquistas[?(@.codigo=='PRIMEIRO_TREINO')].conquistada").value(true))
				.andExpect(jsonPath("$.conquistas[?(@.codigo=='TREINOS_10')].conquistada").value(false));
	}

	@Test
	void usuarioNovoTemTudoZerado() throws Exception {
		mvc.perform(get("/api/gamificacao"))
				.andExpect(jsonPath("$.xpTotal").value(0))
				.andExpect(jsonPath("$.nivel").value(1))
				.andExpect(jsonPath("$.streakAtual").value(0))
				.andExpect(jsonPath("$.treinouHoje").value(false));
	}

	@Test
	void menosDeTresSeriesNaoRendeXp() throws Exception {
		concluir(2, "60").andExpect(jsonPath("$.xpGanho").value(0))
				.andExpect(jsonPath("$.exercicios[0].xp").value(0));

		mvc.perform(get("/api/gamificacao"))
				.andExpect(jsonPath("$.xpTotal").value(0))
				.andExpect(jsonPath("$.streakAtual").value(0));
	}

	@Test
	void soAPrimeiraSessaoDoDiaConta() throws Exception {
		concluir(3, "60").andExpect(jsonPath("$.xpGanho").value(52));
		concluir(5, "80").andExpect(jsonPath("$.xpGanho").value(0));

		mvc.perform(get("/api/gamificacao"))
				.andExpect(jsonPath("$.xpTotal").value(52))
				.andExpect(jsonPath("$.treinos").value(1))
				.andExpect(jsonPath("$.recordes").value(0));
	}

	@Test
	void apagarOPrimeiroTreinoDoDiaPassaOXpEOODiaParaOSeguinteValido() throws Exception {
		String primeiro = idDe(concluir(3, "60"));
		concluir(4, "60").andExpect(jsonPath("$.xpGanho").value(0));

		mvc.perform(delete("/api/sessoes/" + primeiro)).andExpect(status().isNoContent());

		mvc.perform(get("/api/gamificacao"))
				.andExpect(jsonPath("$.treinos").value(1))
				.andExpect(jsonPath("$.streakAtual").value(1))
				.andExpect(jsonPath("$.treinouHoje").value(true));
		mvc.perform(get("/api/sessoes")).andExpect(jsonPath("$[0].xpGanho").value(36));
	}

	@Test
	void recordeExigeMarcaAnteriorEMaiorCarga() throws Exception {
		definirFuso(FUSO_ADIANTADO);
		concluir(3, "60").andExpect(jsonPath("$.xpGanho").value(52)).andExpect(jsonPath("$.recordes.length()").value(0));

		definirFuso(FUSO_ATRASADO);
		concluir(3, "70")
				.andExpect(jsonPath("$.xpGanho").value(92))
				.andExpect(jsonPath("$.xpDesafios").value(0))
				.andExpect(jsonPath("$.recordes[0]").value(supino));

		mvc.perform(get("/api/gamificacao"))
				.andExpect(jsonPath("$.xpTotal").value(144))
				.andExpect(jsonPath("$.recordes").value(1))
				.andExpect(jsonPath("$.treinos").value(2))
				.andExpect(jsonPath("$.melhorStreak").value(2))
				.andExpect(jsonPath("$.conquistas[?(@.codigo=='PRIMEIRO_RECORDE')].conquistada").value(true))
				.andExpect(jsonPath("$.conquistas[?(@.codigo=='RECORDES_VARIADOS_5')].progresso").value(1));
	}

	@Test
	void pesoCorporalValePeloTierIgnoraACargaEProgrideERecordePorReps() throws Exception {
		supino = JsonPath.read(mvc.perform(post("/api/exercicios").contentType(MediaType.APPLICATION_JSON)
				.content("{\"nome\":\"Barra\",\"grupoMuscular\":\"COSTAS\",\"equipamento\":\"PESO_CORPORAL\"}"))
				.andReturn().getResponse().getContentAsString(), "$.id");
		definirFuso(FUSO_ADIANTADO);
		concluir(3, "80").andExpect(jsonPath("$.xpSeries").value(27)).andExpect(jsonPath("$.recordes.length()").value(0));

		definirFuso(FUSO_ATRASADO);
		concluirComReps(3, 10, "0")
				.andExpect(jsonPath("$.xpSeries").value(27))
				.andExpect(jsonPath("$.xpProgresso").value(15))
				.andExpect(jsonPath("$.xpRecordes").value(25))
				.andExpect(jsonPath("$.recordes[0]").value(supino));

		mvc.perform(get("/api/sessoes"))
				.andExpect(jsonPath("$[0].repsPesoCorporal").value(30))
				.andExpect(jsonPath("$[0].volumeKg").value(0))
				.andExpect(jsonPath("$[1].repsPesoCorporal").value(24))
				.andExpect(jsonPath("$[1].volumeKg").value(0));
		mvc.perform(get("/api/gamificacao"))
				.andExpect(jsonPath("$.conquistas[?(@.codigo=='REPS_PESO_CORPORAL_500')].progresso").value(54))
				.andExpect(jsonPath("$.conquistas[?(@.codigo=='SERIE_LONGA_20')].progresso").value(10));
	}

	@Test
	void mesmoExercicioDuasVezesNoDiaPagaUmRecordeSo() throws Exception {
		definirFuso(FUSO_ADIANTADO);
		concluir(3, "60");
		definirFuso(FUSO_ATRASADO);

		Instant inicio = agora().plusSeconds(100);
		String bloco = """
				{\"id\":\"%s\",\"exercicioId\":\"%s\",\"metaSeries\":3,\"metaRepsMin\":8,\"metaRepsMax\":12,
				 \"metaCarga\":null,\"metaDescansoSegundos\":null,\"series\":[%s]}""";
		String series = "{\"id\":\"%s\",\"reps\":8,\"carga\":70,\"concluida\":true}";
		String corpo = """
				{\"planoId\":null,\"planoNome\":\"Plano\",\"diaNome\":\"Treino A\",\"diaOrdem\":0,\"estado\":\"CONCLUIDA\",
				 \"iniciadaEm\":\"%s\",\"finalizadaEm\":\"%s\",\"atualizadoEm\":\"%s\",\"exercicios\":[%s,%s]}"""
				.formatted(inicio, inicio.plusSeconds(60), inicio.plusSeconds(60),
						bloco.formatted(UUID.randomUUID(), supino,
								series.formatted(UUID.randomUUID()) + "," + series.formatted(UUID.randomUUID())),
						bloco.formatted(UUID.randomUUID(), supino,
								series.formatted(UUID.randomUUID()) + "," + series.formatted(UUID.randomUUID())));

		mvc.perform(put("/api/sessoes/" + UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON).content(corpo))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.xpGanho").value(106))
				.andExpect(jsonPath("$.recordes.length()").value(1));
	}

	@Test
	void cargaIgualOuMenorQueAMarcaNaoEhRecorde() throws Exception {
		definirFuso(FUSO_ADIANTADO);
		concluir(3, "60");
		definirFuso(FUSO_ATRASADO);

		concluir(3, "60").andExpect(jsonPath("$.xpGanho").value(27)).andExpect(jsonPath("$.recordes.length()").value(0));
	}

	@Test
	void historicoTrazXpEQuantidadeDeRecordes() throws Exception {
		definirFuso(FUSO_ADIANTADO);
		concluir(3, "60");
		definirFuso(FUSO_ATRASADO);
		concluir(4, "70");

		mvc.perform(get("/api/sessoes"))
				.andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[0].xpGanho").value(101))
				.andExpect(jsonPath("$[0].xpDesafios").value(0))
				.andExpect(jsonPath("$[0].xpConquistas").value(25))
				.andExpect(jsonPath("$[0].recordes").value(1))
				.andExpect(jsonPath("$[1].xpGanho").value(52))
				.andExpect(jsonPath("$[1].recordes").value(0));
	}

	@Test
	void apagarTreinoEstornaXpTreinosStreakERecorde() throws Exception {
		definirFuso(FUSO_ADIANTADO);
		concluir(3, "60");
		definirFuso(FUSO_ATRASADO);
		String recorde = idDe(concluir(3, "70"));

		mvc.perform(delete("/api/sessoes/" + recorde)).andExpect(status().isNoContent());

		mvc.perform(get("/api/gamificacao"))
				.andExpect(jsonPath("$.xpTotal").value(77))
				.andExpect(jsonPath("$.treinos").value(1))
				.andExpect(jsonPath("$.recordes").value(0))
				.andExpect(jsonPath("$.conquistas[?(@.codigo=='PRIMEIRO_RECORDE')].conquistada").value(true))
				.andExpect(jsonPath("$.melhorStreak").value(1))
				.andExpect(jsonPath("$.conquistas[?(@.codigo=='RECORDES_VARIADOS_5')].progresso").value(0));
		mvc.perform(get("/api/sessoes")).andExpect(jsonPath("$.length()").value(1));
		mvc.perform(delete("/api/sessoes/" + recorde)).andExpect(status().isNotFound());
	}

	@Test
	void apagarOTreinoDoDiaLiberaOUsoDoDiaParaRenderXpDeNovo() throws Exception {
		String id = idDe(concluir(3, "60"));
		mvc.perform(delete("/api/sessoes/" + id)).andExpect(status().isNoContent());
		mvc.perform(get("/api/gamificacao")).andExpect(jsonPath("$.xpTotal").value(25))
				.andExpect(jsonPath("$.treinouHoje").value(false));

		concluir(3, "60").andExpect(jsonPath("$.xpGanho").value(27)).andExpect(jsonPath("$.xpConquistas").value(0));
		mvc.perform(get("/api/gamificacao")).andExpect(jsonPath("$.xpTotal").value(52));
	}

	@Test
	void naoApagaTreinoEmAndamento() throws Exception {
		Instant inicio = agora();
		UUID id = UUID.randomUUID();
		mvc.perform(put("/api/sessoes/" + id).contentType(MediaType.APPLICATION_JSON)
				.content(corpo("EM_ANDAMENTO", inicio, null, 1, "60").replace("\"finalizadaEm\":\"null\"", "\"finalizadaEm\":null")
				.replace("\"atualizadoEm\":\"null\"", "\"atualizadoEm\":\"" + inicio + "\""))).andExpect(status().isOk());

		mvc.perform(delete("/api/sessoes/" + id)).andExpect(status().isUnprocessableContent());
	}

	@Test
	void treinoEmAndamentoTemPreviaExataDoXpSemGravarNada() throws Exception {
		UUID id = emAndamento(3, "60");

		mvc.perform(get("/api/sessoes/" + id))
				.andExpect(jsonPath("$.xpGanho").value(52))
				.andExpect(jsonPath("$.xpConquistas").value(25))
				.andExpect(jsonPath("$.exercicios[0].xp").value(27))
				.andExpect(jsonPath("$.recordes.length()").value(0));
		mvc.perform(get("/api/gamificacao")).andExpect(jsonPath("$.xpTotal").value(0));
	}

	@Test
	void previaIncluiORecordeEZeraQuandoOTreinoDoDiaJaRendeu() throws Exception {
		definirFuso(FUSO_ADIANTADO);
		concluir(3, "60");
		definirFuso(FUSO_ATRASADO);

		UUID comRecorde = emAndamento(3, "70");
		mvc.perform(get("/api/sessoes/" + comRecorde))
				.andExpect(jsonPath("$.xpGanho").value(92))
				.andExpect(jsonPath("$.recordes[0]").value(supino));
	}

	@Test
	void previaEhZeroQuandoOUsuarioJaTreinouHoje() throws Exception {
		concluir(3, "60");
		UUID id = emAndamento(3, "60");

		mvc.perform(get("/api/sessoes/" + id))
				.andExpect(jsonPath("$.xpGanho").value(0))
				.andExpect(jsonPath("$.exercicios[0].xp").value(0));
	}

	@Test
	void primeiroDiaDaSequenciaNaoRendeBonus() throws Exception {
		concluir(3, "60").andExpect(jsonPath("$.xpGanho").value(52)).andExpect(jsonPath("$.xpStreak").value(0));
	}

	@Test
	void bonusDeSequenciaCresceComOsDiasSeguidosEVemNaPreviaNaRespostaENoHistorico() throws Exception {
		LocalDate hoje = LocalDate.now(relogio);
		treinouEm(hoje.minusDays(3), hoje.minusDays(2), hoje.minusDays(1));

		UUID id = emAndamento(3, "60");
		mvc.perform(get("/api/sessoes/" + id)).andExpect(jsonPath("$.xpGanho").value(67)).andExpect(jsonPath("$.xpStreak").value(15));
		mvc.perform(get("/api/gamificacao")).andExpect(jsonPath("$.xpTotal").value(90));

		concluir(id, 3, "60").andExpect(jsonPath("$.xpGanho").value(67)).andExpect(jsonPath("$.xpSeries").value(27))
				.andExpect(jsonPath("$.xpStreak").value(15));
		mvc.perform(get("/api/sessoes")).andExpect(jsonPath("$[0].xpGanho").value(67)).andExpect(jsonPath("$[0].xpStreak").value(15));
		mvc.perform(get("/api/gamificacao")).andExpect(jsonPath("$.xpTotal").value(157)).andExpect(jsonPath("$.streakAtual").value(4))
				.andExpect(jsonPath("$.treinos").value(4));
	}

	@Test
	void folgaDeDoisDiasMantemASequenciaETresQuebram() throws Exception {
		LocalDate hoje = LocalDate.now(relogio);
		treinouEm(hoje.minusDays(3));
		concluir(3, "60").andExpect(jsonPath("$.xpStreak").value(5));
	}

	@Test
	void folgaDeTresDiasQuebraASequencia() throws Exception {
		LocalDate hoje = LocalDate.now(relogio);
		treinouEm(hoje.minusDays(5), hoje.minusDays(4));
		concluir(3, "60").andExpect(jsonPath("$.xpStreak").value(0));
	}

	@Test
	void bonusDeSequenciaTemTetoDe50() throws Exception {
		LocalDate hoje = LocalDate.now(relogio);
		treinouEm(java.util.stream.IntStream.rangeClosed(1, 20).mapToObj(hoje::minusDays).toArray(LocalDate[]::new));
		concluir(3, "60").andExpect(jsonPath("$.xpStreak").value(50));
	}

	@Test
	void apagarOTreinoEstornaOBonusDeSequencia() throws Exception {
		LocalDate hoje = LocalDate.now(relogio);
		treinouEm(hoje.minusDays(1));
		String id = idDe(concluir(3, "60").andExpect(jsonPath("$.xpStreak").value(5)));

		mvc.perform(delete("/api/sessoes/" + id)).andExpect(status().isNoContent());
		mvc.perform(get("/api/gamificacao")).andExpect(jsonPath("$.xpTotal").value(55));
	}

	@Test
	void conquistaQueSobeONivelLiberaAConquistaDeNivelEmCascata() throws Exception {
		LocalDate hoje = LocalDate.now(relogio);
		treinouEm(1070, hoje.minusDays(5));

		concluir(3, "60")
				.andExpect(jsonPath("$.xpConquistas").value(50))
				.andExpect(jsonPath("$.xpGanho").value(77))
				.andExpect(jsonPath("$.conquistas[*].codigo").value(org.hamcrest.Matchers.containsInAnyOrder("PRIMEIRO_TREINO", "NIVEL_5")));
		mvc.perform(get("/api/gamificacao")).andExpect(jsonPath("$.nivel").value(5))
				.andExpect(jsonPath("$.conquistas[?(@.codigo=='NIVEL_5')].conquistada").value(true));
	}

	@Test
	void conquistasQueJaValiamSaoCreditadasNaPrimeiraConclusaoMesmoSemXpDeTreino() throws Exception {
		LocalDate hoje = LocalDate.now(relogio);
		treinouEm(java.util.stream.IntStream.rangeClosed(11, 20).mapToObj(hoje::minusDays).toArray(LocalDate[]::new));

		concluir(2, "60")
				.andExpect(jsonPath("$.xpSeries").value(0))
				.andExpect(jsonPath("$.xpGanho").value(100))
				.andExpect(jsonPath("$.conquistas[*].codigo")
						.value(org.hamcrest.Matchers.containsInAnyOrder("PRIMEIRO_TREINO", "TREINOS_10", "STREAK_7")));
		concluir(2, "60").andExpect(jsonPath("$.xpGanho").value(0));
	}

	@Test
	void desafiosSorteadosDaSemanaCreditamUmaVezEAparecemNoResumo() throws Exception {
		liberarDesafios();
		LocalDate quarta = LocalDate.now(relogio);
		// Usuário de teste na semana de 28/10/2026: COMPLETO_1, TONELADAS_10 e TRES_RECORDES.
		assertThat(Desafios.daSemana(UUID.fromString(UsuarioDeTeste.ID), quarta)).extracting(Desafios.Desafio::codigo)
				.containsExactly("COMPLETO_1", "TONELADAS_10", "TRES_RECORDES");

		concluir(3, "60")
				.andExpect(jsonPath("$.xpDesafios").value(20))
				.andExpect(jsonPath("$.desafios[*].codigo").value(org.hamcrest.Matchers.contains("COMPLETO_1")))
				.andExpect(jsonPath("$.desafios[0].nome").value("Completar 1 treino inteiro"));
		definirFuso(FUSO_ADIANTADO);
		concluir(3, "60").andExpect(jsonPath("$.xpDesafios").value(0));

		mvc.perform(get("/api/gamificacao"))
				.andExpect(jsonPath("$.semanaTerminaEm").value("2026-11-01"))
				.andExpect(jsonPath("$.desafios[*].codigo").value(org.hamcrest.Matchers.contains("COMPLETO_1", "TONELADAS_10", "TRES_RECORDES")))
				.andExpect(jsonPath("$.desafios[*].dificuldade").value(org.hamcrest.Matchers.contains(1, 2, 3)))
				.andExpect(jsonPath("$.desafios[*].xp").value(org.hamcrest.Matchers.contains(20, 35, 60)))
				.andExpect(jsonPath("$.desafios[0].cumprido").value(true))
				.andExpect(jsonPath("$.desafios[1].progresso").value(2))
				.andExpect(jsonPath("$.desafios[1].meta").value(10))
				.andExpect(jsonPath("$.desafios[1].unidade").value("t"))
				.andExpect(jsonPath("$.desafios[1].cumprido").value(false))
				.andExpect(jsonPath("$.desafios[2].progresso").value(0));
	}

	@Test
	void recordesDaSemanaCumpremODesafio() throws Exception {
		liberarDesafios();
		LocalDate quarta = LocalDate.now(relogio);
		for (int i = 0; i < 3; i++) {
			XpEvent recorde = new XpEvent();
			recorde.setUsuario(usuarios.getReferenceById(UUID.fromString(UsuarioDeTeste.ID)));
			recorde.setSessaoId(UUID.randomUUID());
			recorde.setTipo(TipoXp.RECORDE);
			recorde.setPontos(25);
			recorde.setExercicioId(UUID.fromString(supino));
			recorde.setDia(quarta.minusDays(2));
			eventos.save(recorde);
		}

		concluir(3, "60").andExpect(jsonPath("$.xpDesafios").value(80))
				.andExpect(jsonPath("$.desafios[*].codigo").value(org.hamcrest.Matchers.containsInAnyOrder("COMPLETO_1", "TRES_RECORDES")));
	}

	@Test
	void treinoInvalidoETreinosDaSemanaPassadaNaoContamNosDesafios() throws Exception {
		liberarDesafios();
		LocalDate quarta = LocalDate.now(relogio);
		treinouEm(quarta.minusDays(5), quarta.minusDays(4), quarta.minusDays(3));

		concluir(2, "60").andExpect(jsonPath("$.xpDesafios").value(0));
		mvc.perform(get("/api/gamificacao"))
				.andExpect(jsonPath("$.desafios[*].progresso").value(org.hamcrest.Matchers.contains(0, 0, 0)));
	}

	@Test
	void clubeDos100EMaisForteQueEuNumTreinoNaBarra() throws Exception {
		mvc.perform(put("/api/peso/2026-10-01").contentType(MediaType.APPLICATION_JSON).content("{\"kg\":90}"))
				.andExpect(status().isOk());
		concluir(3, "100")
				.andExpect(jsonPath("$.conquistas[*].codigo").value(org.hamcrest.Matchers.hasItems("CLUBE_100", "MAIS_FORTE")));
	}

	@Test
	void rotacaoCompletaComOsDoisDiasDoPlanoEmOrdem() throws Exception {
		String plano = JsonPath.read(mvc.perform(post("/api/planos").contentType(MediaType.APPLICATION_JSON).content("""
				{"nome":"AB","objetivo":"HIPERTROFIA","dias":[
				 {"nome":"A","exercicios":[{"exercicioId":"%s","series":3,"repsMin":8,"repsMax":12}]},
				 {"nome":"B","exercicios":[{"exercicioId":"%s","series":3,"repsMin":8,"repsMax":12}]}]}
				""".formatted(supino, supino))).andReturn().getResponse().getContentAsString(), "$.id");
		definirFuso(FUSO_ADIANTADO);
		concluirNoPlano(plano, 0).andExpect(jsonPath("$.conquistas[*].codigo").value(org.hamcrest.Matchers.not(org.hamcrest.Matchers.hasItem("ROTACAO_COMPLETA"))));
		definirFuso(FUSO_ATRASADO);
		concluirNoPlano(plano, 1).andExpect(jsonPath("$.conquistas[*].codigo").value(org.hamcrest.Matchers.hasItem("ROTACAO_COMPLETA")));
	}

	@Test
	void dropSetConcluidoLiberaPrimeiroDropSet() throws Exception {
		Instant inicio = agora().plusSeconds(++deslocamento * 10L);
		String series = """
				{"id":"%s","reps":8,"carga":60,"concluida":true},{"id":"%s","reps":6,"carga":45,"concluida":true,"tipo":"DROP"},
				{"id":"%s","reps":8,"carga":60,"concluida":true},{"id":"%s","reps":8,"carga":60,"concluida":true}"""
				.formatted(UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID(), UUID.randomUUID());
		mvc.perform(put("/api/sessoes/" + UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON)
				.content(corpo("CONCLUIDA", inicio, inicio.plusSeconds(60), 0, "60").replace("\"series\":[]", "\"series\":[" + series + "]")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.conquistas[*].codigo").value(org.hamcrest.Matchers.hasItem("DROPSET_1")));
	}

	@Test
	void resumoTrazAsFamiliasDaFatia2ComAsOcultasMarcadas() throws Exception {
		concluir(3, "60");
		mvc.perform(get("/api/gamificacao"))
				.andExpect(jsonPath("$.conquistas.length()").value(48))
				.andExpect(jsonPath("$.conquistas[?(@.codigo=='VOLUME_10T')].familia").value("Volume total"))
				.andExpect(jsonPath("$.conquistas[?(@.codigo=='VOLUME_10T')].progresso").value(1))
				.andExpect(jsonPath("$.conquistas[?(@.codigo=='VARIEDADE_20')].progresso").value(1))
				.andExpect(jsonPath("$.conquistas[?(@.codigo=='MADRUGADOR')].oculta").value(true))
				.andExpect(jsonPath("$.conquistas[?(@.codigo=='MADRUGADOR')].conquistada").value(false))
				.andExpect(jsonPath("$.conquistas[?(@.codigo=='TREINO_PESADO')].oculta").value(false));
	}

	@Test
	void sessaoAbandonadaNaoRendeXp() throws Exception {
		Instant inicio = agora();
		mvc.perform(put("/api/sessoes/" + UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON)
				.content(corpo("ABANDONADA", inicio, inicio.plusSeconds(60), 5, "60")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.xpGanho").value(0));

		mvc.perform(get("/api/gamificacao")).andExpect(jsonPath("$.xpTotal").value(0));
	}

	@Test
	void maestriaContaSeriesConcluidasDeTreinosConcluidosComDropSetValendoUma() throws Exception {
		concluir(3, "60");
		Instant inicio = agora().plusSeconds(++deslocamento * 10L);
		mvc.perform(put("/api/sessoes/" + UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON)
				.content(corpo("CONCLUIDA", inicio, inicio.plusSeconds(60), 3, "60")
						.replaceFirst("\"concluida\":true}\\]", "\"concluida\":true,\"tipo\":\"DROP\"}]")))
				.andExpect(status().isOk());
		inicio = agora().plusSeconds(++deslocamento * 10L);
		mvc.perform(put("/api/sessoes/" + UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON)
				.content(corpo("ABANDONADA", inicio, inicio.plusSeconds(60), 5, "60"))).andExpect(status().isOk());

		mvc.perform(get("/api/maestria"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.grupos.length()").value(18))
				.andExpect(jsonPath("$.grupos[0].grupo").value("PEITO"))
				.andExpect(jsonPath("$.grupos[0].series").value(5))
				.andExpect(jsonPath("$.grupos[0].nivel").value(1))
				.andExpect(jsonPath("$.grupos[0].seriesProximoNivel").value(29))
				.andExpect(jsonPath("$.grupos[0].diasSemTreino").value(0))
				.andExpect(jsonPath("$.grupos[1].grupo").value("COSTAS"))
				.andExpect(jsonPath("$.grupos[1].diasSemTreino").doesNotExist())
				.andExpect(jsonPath("$.exercicios.length()").value(1))
				.andExpect(jsonPath("$.exercicios[0].exercicioId").value(supino))
				.andExpect(jsonPath("$.exercicios[0].nome").value("Supino"))
				.andExpect(jsonPath("$.exercicios[0].selo").doesNotExist())
				.andExpect(jsonPath("$.exercicios[0].seriesProximoSelo").value(10))
				.andExpect(jsonPath("$.exercicios[0].periodo.series").value(5))
				.andExpect(jsonPath("$.exercicios[0].periodo.cargaMaxima").value(60))
				.andExpect(jsonPath("$.exercicios[0].periodo.ultimaCarga").value(60))
				.andExpect(jsonPath("$.exercicios[0].periodo.pesoCorporal").value(false));

		LocalDate amanha = LocalDate.now(relogio).plusDays(1);
		mvc.perform(get("/api/maestria").param("de", amanha.toString()))
				.andExpect(jsonPath("$.exercicios[0].series").value(5))
				.andExpect(jsonPath("$.exercicios[0].periodo").doesNotExist());
		mvc.perform(get("/api/maestria").param("de", amanha.toString()).param("ate", amanha.minusDays(2).toString()))
				.andExpect(status().isUnprocessableEntity());
	}

	@Test
	void maestriaSomaOSecundarioComOPesoDaSerie() throws Exception {
		supino = JsonPath.read(mvc.perform(post("/api/exercicios").contentType(MediaType.APPLICATION_JSON)
				.content("{\"nome\":\"Supino com tríceps\",\"grupoMuscular\":\"PEITO\",\"equipamento\":\"BARRA\",\"secundarios\":[\"TRICEPS\"]}"))
				.andReturn().getResponse().getContentAsString(), "$.id");
		concluir(3, "60");

		mvc.perform(get("/api/maestria"))
				.andExpect(jsonPath("$.grupos[?(@.grupo=='PEITO')].series").value(org.hamcrest.Matchers.hasItem(3.0)))
				.andExpect(jsonPath("$.grupos[?(@.grupo=='TRICEPS')].series").value(org.hamcrest.Matchers.hasItem(1.5)))
				.andExpect(jsonPath("$.grupos[?(@.grupo=='TRICEPS')].diasSemTreino").value(org.hamcrest.Matchers.hasItem(0)))
				.andExpect(jsonPath("$.exercicios[0].secundarios[0].grupo").value("TRICEPS"))
				.andExpect(jsonPath("$.exercicios[0].secundarios[0].peso").value(0.5));
	}

	private UUID emAndamento(int series, String carga) throws Exception {
		Instant inicio = agora().plusSeconds(++deslocamento * 10L);
		UUID id = UUID.randomUUID();
		mvc.perform(put("/api/sessoes/" + id).contentType(MediaType.APPLICATION_JSON)
				.content(corpo("EM_ANDAMENTO", inicio, null, series, carga).replace("\"finalizadaEm\":\"null\"", "\"finalizadaEm\":null")
				.replace("\"atualizadoEm\":\"null\"", "\"atualizadoEm\":\"" + inicio + "\""))).andExpect(status().isOk());
		return id;
	}

	private static String idDe(org.springframework.test.web.servlet.ResultActions r) throws Exception {
		return com.jayway.jsonpath.JsonPath.read(r.andReturn().getResponse().getContentAsString(), "$.id");
	}

	private org.springframework.test.web.servlet.ResultActions concluir(int series, String carga) throws Exception {
		return concluir(UUID.randomUUID(), series, carga);
	}

	private org.springframework.test.web.servlet.ResultActions concluir(UUID id, int series, String carga) throws Exception {
		Instant inicio = agora().plusSeconds(++deslocamento * 10L);
		return mvc.perform(put("/api/sessoes/" + id).contentType(MediaType.APPLICATION_JSON)
				.content(corpo("CONCLUIDA", inicio, inicio.plusSeconds(60), series, carga)))
				.andExpect(status().isOk());
	}

	private org.springframework.test.web.servlet.ResultActions concluirComReps(int series, int reps, String carga) throws Exception {
		Instant inicio = agora().plusSeconds(++deslocamento * 10L);
		return mvc.perform(put("/api/sessoes/" + UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON)
				.content(corpo("CONCLUIDA", inicio, inicio.plusSeconds(60), series, carga).replace("\"reps\":8", "\"reps\":" + reps)))
				.andExpect(status().isOk());
	}

	private void treinouEm(LocalDate... dias) {
		treinouEm(30, dias);
	}

	private void treinouEm(int pontos, LocalDate... dias) {
		for (LocalDate dia : dias) {
			XpEvent e = new XpEvent();
			e.setUsuario(usuarios.getReferenceById(UUID.fromString(UsuarioDeTeste.ID)));
			e.setSessaoId(UUID.randomUUID());
			e.setTipo(TipoXp.SERIES);
			e.setPontos(pontos);
			e.setDia(dia);
			e.setDiaUnico(dia);
			eventos.save(e);
		}
	}

	private org.springframework.test.web.servlet.ResultActions concluirNoPlano(String plano, int diaOrdem) throws Exception {
		Instant inicio = agora().plusSeconds(++deslocamento * 10L);
		return mvc.perform(put("/api/sessoes/" + UUID.randomUUID()).contentType(MediaType.APPLICATION_JSON)
				.content(corpo("CONCLUIDA", inicio, inicio.plusSeconds(60), 3, "60")
						.replace("\"planoId\":null", "\"planoId\":\"" + plano + "\"").replace("\"diaOrdem\":0", "\"diaOrdem\":" + diaOrdem)))
				.andExpect(status().isOk());
	}

	private void definirFuso(String fuso) {
		relogio.definirZona(ZoneId.of(fuso));
	}

	private String corpo(String estado, Instant inicio, Instant fim, int series, String carga) {
		List<String> lista = new ArrayList<>();
		for (int i = 0; i < series; i++) {
			lista.add("{\"id\":\"%s\",\"reps\":8,\"carga\":%s,\"concluida\":true}".formatted(UUID.randomUUID(), carga));
		}
		return """
				{"planoId":null,"planoNome":"Plano","diaNome":"Treino A","diaOrdem":0,"estado":"%s",
				 "iniciadaEm":"%s","finalizadaEm":"%s","atualizadoEm":"%s",
				 "exercicios":[{"id":"%s","exercicioId":"%s","metaSeries":3,"metaRepsMin":8,"metaRepsMax":12,
				   "metaCarga":null,"metaDescansoSegundos":null,"series":[%s]}]}
				""".formatted(estado, inicio, fim, fim, UUID.randomUUID(), supino, String.join(",", lista));
	}

	private static Instant agora() {
		return RelogioMutavel.AGORA;
	}
}
