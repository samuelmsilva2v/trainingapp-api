package com.trainingapp.api.repository;

import com.trainingapp.api.model.RegistroPeso;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RegistroPesoRepository extends JpaRepository<RegistroPeso, UUID> {

	List<RegistroPeso> findByUsuarioIdOrderByDataAsc(UUID usuarioId);

	Optional<RegistroPeso> findByUsuarioIdAndData(UUID usuarioId, LocalDate data);

	void deleteByUsuarioIdAndData(UUID usuarioId, LocalDate data);

	void deleteByUsuarioId(UUID usuarioId);
}
