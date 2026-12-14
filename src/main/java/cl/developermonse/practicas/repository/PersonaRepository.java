package cl.developermonse.practicas.repository;

import cl.developermonse.practicas.model.Persona;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PersonaRepository extends JpaRepository<Persona, Long> {}
