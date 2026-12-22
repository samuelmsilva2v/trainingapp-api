package com.trainingapp.api.job;

import com.trainingapp.api.security.UsuarioAtual;
import com.trainingapp.api.model.enums.Equipamento;
import com.trainingapp.api.model.Exercicio;
import com.trainingapp.api.model.enums.GrupoMuscular;
import com.trainingapp.api.repository.ExercicioRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import com.trainingapp.api.UsuarioTeste;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
@WithMockUser(username = UsuarioTeste.ID)
@Transactional
class CatalogoImportadorTest {

	@Autowired
	CatalogoImportador importador;

	@Autowired
	ExercicioRepository repository;

	@Autowired
	UsuarioAtual usuarioAtual;

	@Test
	void importarEhIdempotente() {
		int total = importador.importar();
		assertThat(total).isEqualTo(876);
		assertThat(repository.count()).isEqualTo(total);

		importador.importar();
		assertThat(repository.count()).isEqualTo(total);
	}

	@Test
	void reimportarRestauraOCatalogoSemTocarNosExerciciosDoUsuario() {
		importador.importar();

		Exercicio supino = repository.findBySlug("Barbell_Bench_Press_-_Medium_Grip").orElseThrow();
		supino.setNome("Nome alterado");

		Exercicio proprio = new Exercicio();
		proprio.setNome("Meu exercicio");
		proprio.setGrupoMuscular(GrupoMuscular.COSTAS);
		proprio.setEquipamento(Equipamento.OUTRO);
		proprio.setUsuario(usuarioAtual.obter());
		repository.saveAndFlush(proprio);

		importador.importar();

		assertThat(repository.findBySlug("Barbell_Bench_Press_-_Medium_Grip").orElseThrow().getNome())
				.isEqualTo("Supino reto com barra");
		assertThat(repository.findById(proprio.getId()).orElseThrow().getNome()).isEqualTo("Meu exercicio");
	}

	@Test
	void repetidoEOcultoFicamForaDaBuscaEOQueFicaContinuaDisponivel() {
		importador.importar();

		assertThat(repository.findBySlug("Wide-Grip_Barbell_Bench_Press").orElseThrow().isDisponivel()).isFalse();
		assertThat(repository.findBySlug("Svend_Press").orElseThrow().isDisponivel()).isFalse();
		assertThat(repository.findBySlug("Barbell_Bench_Press_-_Medium_Grip").orElseThrow().isDisponivel()).isTrue();
	}

	@Test
	void importaOsGruposSecundariosEmOrdemEMudaOPrincipalDoTerra() {
		importador.importar();

		Exercicio agachamento = repository.findBySlug("Barbell_Squat").orElseThrow();
		assertThat(agachamento.getSecundarios()).extracting(s -> s.getGrupo().name() + " " + s.getFator().toPlainString())
				.containsExactly("GLUTEOS 0.50", "ADUTORES 0.50");
		assertThat(repository.findBySlug("Barbell_Deadlift").orElseThrow().getGrupoMuscular()).isEqualTo(GrupoMuscular.GLUTEOS);
		assertThat(repository.findBySlug("Leg_Extensions").orElseThrow().getSecundarios()).isEmpty();
		// Reimportar sem mudança não troca a lista (nada a apagar e regravar).
		var antes = agachamento.getSecundarios();
		importador.importar();
		assertThat(repository.findBySlug("Barbell_Squat").orElseThrow().getSecundarios()).isSameAs(antes);
	}
}
