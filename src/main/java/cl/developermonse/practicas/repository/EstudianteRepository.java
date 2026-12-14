package cl.developermonse.practicas.repository;

import cl.developermonse.practicas.model.Estudiante;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EstudianteRepository extends JpaRepository<Estudiante, Long> {}
