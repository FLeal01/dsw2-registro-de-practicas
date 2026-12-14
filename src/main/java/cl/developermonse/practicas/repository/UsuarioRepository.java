package cl.developermonse.practicas.repository;

import cl.developermonse.practicas.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UsuarioRepository extends JpaRepository<Usuario, String> {
  java.util.Optional<Usuario> findByPersonaId(Long id);
}
