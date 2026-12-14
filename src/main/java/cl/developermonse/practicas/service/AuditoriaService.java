package cl.developermonse.practicas.service;

import cl.developermonse.practicas.config.Revision;
import cl.developermonse.practicas.model.Practica;
import jakarta.persistence.EntityManager;
import java.time.Instant;
import java.util.*;
import org.hibernate.envers.*;
import org.hibernate.envers.query.AuditEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class AuditoriaService {
  private final EntityManager em;

  public AuditoriaService(EntityManager em) {
    this.em = em;
  }

  public record Cambio(
      Long practica,
      int revision,
      String actor,
      Instant instante,
      String operacion,
      String estudiante,
      String empresa,
      String actividades,
      String inicio,
      String termino,
      String profesor,
      String jefe,
      String direccion,
      String telefono,
      String contactoJefe,
      String correoEstudiante,
      String carrera,
      String correoProfesor,
      String correoEmpresa,
      String rubro) {}

  @SuppressWarnings("unchecked")
  public List<Cambio> historial() {
    List<Object[]> rows =
        AuditReaderFactory.get(em)
            .createQuery()
            .forRevisionsOfEntity(Practica.class, false, true)
            .addOrder(AuditEntity.revisionNumber().desc())
            .setMaxResults(100)
            .getResultList();
    var result = new ArrayList<Cambio>();
    for (var row : rows) {
      var p = (Practica) row[0];
      var r = (Revision) row[1];
      var tipo = (RevisionType) row[2];
      result.add(
          new Cambio(
              p.getId(),
              r.getId(),
              r.getActor(),
              Instant.ofEpochMilli(r.getTimestamp()),
              switch (tipo) {
                case ADD -> "Creación";
                case MOD -> "Actualización";
                case DEL -> "Eliminación";
              },
              p.getEstudiante().getNombre(),
              p.getEmpresa().getNombre(),
              p.getActividades(),
              p.getInicio().toString(),
              p.getTermino().toString(),
              p.getProfesor().getNombre(),
              p.getJefe().getNombre(),
              p.getEmpresa().getDireccion(),
              p.getEmpresa().getTelefono(),
              p.getJefe().getContacto(),
              p.getEstudiante().getCorreo(),
              p.getEstudiante().getCarrera(),
              p.getProfesor().getCorreo(),
              p.getEmpresa().getCorreo(),
              p.getEmpresa().getRubro()));
    }
    return result;
  }

  public record CambioPersona(
      Long id,
      String tipo,
      String nombre,
      String correo,
      String carrera,
      int revision,
      String actor,
      Instant instante,
      String operacion) {}

  @SuppressWarnings("unchecked")
  public List<CambioPersona> personas() {
    var result = new ArrayList<CambioPersona>();
    for (Class<?> tipo :
        List.of(
            cl.developermonse.practicas.model.Estudiante.class,
            cl.developermonse.practicas.model.Profesor.class)) {
      List<Object[]> rows =
          AuditReaderFactory.get(em)
              .createQuery()
              .forRevisionsOfEntity(tipo, false, true)
              .addOrder(AuditEntity.revisionNumber().desc())
              .setMaxResults(100)
              .getResultList();
      for (var row : rows) {
        var persona = (cl.developermonse.practicas.model.Persona) row[0];
        var revision = (Revision) row[1];
        var operacion = (RevisionType) row[2];
        boolean estudiante = persona instanceof cl.developermonse.practicas.model.Estudiante;
        result.add(
            new CambioPersona(
                persona.getId(),
                estudiante ? "Estudiante" : "Supervisor",
                persona.getNombre(),
                persona.getCorreo(),
                estudiante
                    ? ((cl.developermonse.practicas.model.Estudiante) persona).getCarrera()
                    : "",
                revision.getId(),
                revision.getActor(),
                Instant.ofEpochMilli(revision.getTimestamp()),
                switch (operacion) {
                  case ADD -> "Creación";
                  case MOD -> "Actualización";
                  case DEL -> "Eliminación";
                }));
      }
    }
    return result.stream()
        .sorted(Comparator.comparingInt(CambioPersona::revision).reversed())
        .limit(100)
        .toList();
  }
}
