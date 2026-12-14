package cl.developermonse.practicas.repository;

import cl.developermonse.practicas.model.Practica;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PracticaRepository extends JpaRepository<Practica, Long> {
  boolean existsByEstudianteId(Long id);

  boolean existsByProfesorId(Long id);

  java.util.List<Practica> findByEstudianteIdOrProfesorId(Long estudianteId, Long profesorId);

  @Override
  @org.springframework.data.jpa.repository.EntityGraph(
      attributePaths = {"estudiante", "profesor", "empresa", "jefe"})
  org.springframework.data.domain.Page<Practica> findAll(
      org.springframework.data.domain.Pageable page);

  @org.springframework.data.jpa.repository.EntityGraph(
      attributePaths = {"estudiante", "profesor", "empresa", "jefe"})
  org.springframework.data.domain.Page<Practica> findByEstudianteId(
      Long id, org.springframework.data.domain.Pageable page);
}
