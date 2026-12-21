package com.trainingapp.api.repository;

import com.trainingapp.api.model.enums.TipoXp;
import com.trainingapp.api.model.EventoXp;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

public interface EventoXpRepository extends JpaRepository<EventoXp, UUID> {

	List<EventoXp> findByUsuarioId(UUID usuarioId);

	List<EventoXp> findBySessaoIdIn(Collection<UUID> sessaoIds);

	boolean existsBySessaoId(UUID sessaoId);

	List<EventoXp> findByUsuarioIdAndTipoAndDia(UUID usuarioId, TipoXp tipo, LocalDate dia);

	List<EventoXp> findByUsuarioIdAndTipo(UUID usuarioId, TipoXp tipo);
}
