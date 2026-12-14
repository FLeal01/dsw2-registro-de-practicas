package cl.developermonse.practicas.repository;

import cl.developermonse.practicas.model.Profesor;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProfesorRepository extends JpaRepository<Profesor, Long> {}
