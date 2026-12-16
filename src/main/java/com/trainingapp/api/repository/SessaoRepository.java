package com.trainingapp.api.repository;

import com.trainingapp.api.model.enums.EstadoSessao;
import com.trainingapp.api.model.ExercicioSessao;
import com.trainingapp.api.model.SerieSessao;
import com.trainingapp.api.model.Sessao;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface SessaoRepository extends JpaRepository<Sessao, UUID> {

	List<Sessao> findByUsuarioId(UUID usuarioId);

	Optional<Sessao> findByIdAndUsuarioId(UUID id, UUID usuarioId);

	Optional<Sessao> findFirstByUsuarioIdAndEstado(UUID usuarioId, EstadoSessao estado);

	List<Sessao> findByUsuarioIdAndEstadoAndFinalizadaEmBetweenOrderByFinalizadaEmAsc(UUID usuarioId, EstadoSessao estado,
			java.time.Instant de, java.time.Instant ate);

	List<Sessao> findByUsuarioIdAndEstadoInOrderByIniciadaEmDesc(UUID usuarioId, Collection<EstadoSessao> estados,
			Pageable pageable);

	@Query("""
			select e from ExercicioSessao e join fetch e.sessao s
			where s.usuario.id = :usuarioId and s.estado = com.trainingapp.api.model.enums.EstadoSessao.CONCLUIDA
			  and e.exercicio.id = :exercicioId
			order by s.iniciadaEm desc, e.ordem asc
			""")
	List<ExercicioSessao> ocorrenciasConcluidas(@Param("usuarioId") UUID usuarioId,
			@Param("exercicioId") UUID exercicioId, Pageable pageable);

	@Query("""
			select e from ExercicioSessao e join fetch e.sessao s
			where s.usuario.id = :usuarioId and s.estado = com.trainingapp.api.model.enums.EstadoSessao.CONCLUIDA
			  and e.exercicio.id = :exercicioId and s.planoId = :planoId
			order by s.iniciadaEm desc, e.ordem asc
			""")
	List<ExercicioSessao> ocorrenciasConcluidasNoPlano(@Param("usuarioId") UUID usuarioId,
			@Param("exercicioId") UUID exercicioId, @Param("planoId") UUID planoId, Pageable pageable);

	@Query("""
			select e from ExercicioSessao e join fetch e.sessao s
			where s.usuario.id = :usuarioId and s.estado = com.trainingapp.api.model.enums.EstadoSessao.CONCLUIDA
			  and e.exercicio.id = :exercicioId and s.iniciadaEm < :antes
			order by s.iniciadaEm desc, e.ordem asc
			""")
	List<ExercicioSessao> ocorrenciasAntes(@Param("usuarioId") UUID usuarioId, @Param("exercicioId") UUID exercicioId,
			@Param("antes") java.time.Instant antes, Pageable pageable);

	@Query("""
			select max(s.carga) from SerieSessao s
			where s.concluida = true and s.reps >= 1
			  and s.exercicioSessao.exercicio.id = :exercicioId
			  and s.exercicioSessao.sessao.usuario.id = :usuarioId
			  and s.exercicioSessao.sessao.estado = com.trainingapp.api.model.enums.EstadoSessao.CONCLUIDA
			  and s.exercicioSessao.sessao.id <> :sessaoId
			""")
	BigDecimal maiorCargaAnterior(@Param("usuarioId") UUID usuarioId, @Param("exercicioId") UUID exercicioId,
			@Param("sessaoId") UUID sessaoId);

	@Query("""
			select max(s.reps) from SerieSessao s
			where s.concluida = true and s.reps >= 1
			  and s.exercicioSessao.exercicio.id = :exercicioId
			  and s.exercicioSessao.sessao.usuario.id = :usuarioId
			  and s.exercicioSessao.sessao.estado = com.trainingapp.api.model.enums.EstadoSessao.CONCLUIDA
			  and s.exercicioSessao.sessao.id <> :sessaoId
			""")
	Integer maisRepsAnterior(@Param("usuarioId") UUID usuarioId, @Param("exercicioId") UUID exercicioId,
			@Param("sessaoId") UUID sessaoId);

	@Query("""
			select new com.trainingapp.api.repository.TreinoDaConta(s.id, s.finalizadaEm, s.planoId, s.diaOrdem)
			from Sessao s
			where s.usuario.id = :usuarioId and (s.estado = com.trainingapp.api.model.enums.EstadoSessao.CONCLUIDA or s.id = :atual)
			""")
	List<TreinoDaConta> treinosDaConta(@Param("usuarioId") UUID usuarioId, @Param("atual") UUID atual);

	@Query("""
			select new com.trainingapp.api.repository.ExercicioDoTreino(s.id, x.id, x.grupoMuscular, x.equipamento,
					sum(r.carga * r.reps), max(r.carga), sum(r.reps), max(r.reps))
			from SerieSessao r join r.exercicioSessao e join e.sessao s join e.exercicio x
			where s.usuario.id = :usuarioId and (s.estado = com.trainingapp.api.model.enums.EstadoSessao.CONCLUIDA or s.id = :atual)
			  and r.concluida = true and r.reps >= 1
			group by s.id, x.id, x.grupoMuscular, x.equipamento
			""")
	List<ExercicioDoTreino> exerciciosDaConta(@Param("usuarioId") UUID usuarioId, @Param("atual") UUID atual);

	// Só a série normal: o drop-set conta uma.
	@Query("""
			select new com.trainingapp.api.repository.SeriesDoExercicio(x.id, x.nome, x.grupoMuscular, count(r), max(s.finalizadaEm))
			from SerieSessao r join r.exercicioSessao e join e.sessao s join e.exercicio x
			where s.usuario.id = :usuarioId and s.estado = com.trainingapp.api.model.enums.EstadoSessao.CONCLUIDA
			  and r.concluida = true and r.tipo = com.trainingapp.api.model.enums.TipoSerie.NORMAL
			group by x.id, x.nome, x.grupoMuscular
			""")
	List<SeriesDoExercicio> seriesPorExercicio(@Param("usuarioId") UUID usuarioId);

	// Por treino, para o período da visão Corpo (filtrado em memória) e as cargas; só a série normal, como acima.
	@Query("""
			select new com.trainingapp.api.repository.SeriesDoTreino(x.id, x.equipamento, s.finalizadaEm, count(r), max(r.carga), max(r.reps))
			from SerieSessao r join r.exercicioSessao e join e.sessao s join e.exercicio x
			where s.usuario.id = :usuarioId and s.estado = com.trainingapp.api.model.enums.EstadoSessao.CONCLUIDA
			  and r.concluida = true and r.tipo = com.trainingapp.api.model.enums.TipoSerie.NORMAL
			group by s.id, s.finalizadaEm, x.id, x.equipamento
			""")
	List<SeriesDoTreino> seriesPorTreino(@Param("usuarioId") UUID usuarioId);

	@Query("""
			select e.sessao.id, e.id, r.ordem, r.tipo, r.concluida
			from SerieSessao r join r.exercicioSessao e
			where e.id in (select d.exercicioSessao.id from SerieSessao d
					where d.tipo = com.trainingapp.api.model.enums.TipoSerie.DROP and d.concluida = true
					  and d.exercicioSessao.sessao.usuario.id = :usuarioId)
			order by e.id, r.ordem
			""")
	List<Object[]> seriesComDrop(@Param("usuarioId") UUID usuarioId);

	@Query("select count(e) from ExercicioSessao e where e.id in :ids and e.sessao.id <> :sessaoId")
	long contarExerciciosDeOutraSessao(@Param("ids") Collection<UUID> ids, @Param("sessaoId") UUID sessaoId);

	@Query("select count(s) from SerieSessao s where s.id in :ids and s.exercicioSessao.sessao.id <> :sessaoId")
	long contarSeriesDeOutraSessao(@Param("ids") Collection<UUID> ids, @Param("sessaoId") UUID sessaoId);
}
