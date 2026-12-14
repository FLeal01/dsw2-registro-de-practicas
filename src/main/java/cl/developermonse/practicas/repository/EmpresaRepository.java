package cl.developermonse.practicas.repository;

import cl.developermonse.practicas.model.Empresa;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmpresaRepository extends JpaRepository<Empresa, Long> {}
