package cl.developermonse.practicas.service;

import cl.developermonse.practicas.form.PracticaForm;
import cl.developermonse.practicas.model.*;
import cl.developermonse.practicas.repository.*;
import jakarta.validation.Valid;
import java.util.Objects;
import org.springframework.data.domain.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.server.ResponseStatusException;

@Service
@Validated
@Transactional(readOnly = true)
public class PracticaService {
  private final PracticaRepository practicas;
  private final UsuarioRepository usuarios;
  private final EstudianteRepository estudiantes;
  private final ProfesorRepository profesores;
  private final EmpresaRepository empresas;
  private final JefeDirectoRepository jefes;

  public PracticaService(
      PracticaRepository practicas,
      UsuarioRepository usuarios,
      EstudianteRepository estudiantes,
      ProfesorRepository profesores,
      EmpresaRepository empresas,
      JefeDirectoRepository jefes) {
    this.practicas = practicas;
    this.usuarios = usuarios;
    this.estudiantes = estudiantes;
    this.profesores = profesores;
    this.empresas = empresas;
    this.jefes = jefes;
  }

  public Usuario usuario(String cuenta) {
    return usuarios
        .findById(cuenta)
        .orElseThrow(() -> new AccessDeniedException("Cuenta inválida"));
  }

  public void exigirProfesor(String cuenta) {
    if (!usuario(cuenta).getRol().equals("PROFESOR"))
      throw new AccessDeniedException("Operación exclusiva de profesores");
  }

  public Page<Practica> listar(String cuenta, int pagina) {
    var usuario = usuario(cuenta);
    var paginacion = PageRequest.of(Math.max(0, pagina), 10, Sort.by("id").descending());
    return usuario.getRol().equals("PROFESOR")
        ? practicas.findAll(paginacion)
        : practicas.findByEstudianteId(usuario.getPersona().getId(), paginacion);
  }

  public Practica obtener(Long id, String cuenta) {
    var practica =
        practicas
            .findById(id)
            .orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Práctica inexistente"));
    var usuario = usuario(cuenta);
    if (!usuario.getRol().equals("PROFESOR")
        && !practica.getEstudiante().getId().equals(usuario.getPersona().getId()))
      throw new AccessDeniedException("La práctica no pertenece a tu cuenta");
    return practica;
  }

  @Transactional
  public Practica crear(@Valid PracticaForm formulario, String cuenta) {
    return guardar(null, formulario, cuenta);
  }

  @Transactional
  public Practica actualizar(Long id, @Valid PracticaForm formulario, String cuenta) {
    exigirProfesor(cuenta);
    return guardar(id, formulario, cuenta);
  }

  private Practica guardar(Long id, PracticaForm formulario, String cuenta) {
    var usuario = usuario(cuenta);
    boolean profesor = usuario.getRol().equals("PROFESOR");
    if (formulario.getTermino().isBefore(formulario.getInicio()))
      throw new IllegalArgumentException(
          "La fecha de término no puede ser anterior a la fecha de inicio.");
    if (!profesor && !usuario.getPersona().getId().equals(formulario.getEstudianteId()))
      throw new AccessDeniedException("Estudiante incorrecto");
    var alumno =
        estudiantes
            .findById(formulario.getEstudianteId())
            .orElseThrow(() -> new IllegalArgumentException("Estudiante inexistente"));
    var supervisor =
        profesores
            .findById(formulario.getProfesorId())
            .orElseThrow(() -> new IllegalArgumentException("Profesor inexistente"));
    Practica practica = id == null ? new Practica() : obtener(id, cuenta);
    if (id != null && !Objects.equals(practica.getVersion(), formulario.getVersion()))
      throw new IllegalArgumentException(
          "Otra persona modificó este registro. Recarga antes de editar.");
    // Los perfiles se corrigen en sus mantenedores; este formulario solo asigna referencias.
    Empresa empresa = id == null ? new Empresa() : practica.getEmpresa();
    empresa.setNombre(formulario.getEmpresa().strip());
    empresa.setDireccion(formulario.getDireccion().strip());
    empresa.setTelefono(formulario.getTelefono().strip());
    empresa.setCorreo(formulario.getCorreoEmpresa().strip());
    empresa.setRubro(formulario.getRubro().strip());
    empresas.save(empresa);
    JefeDirecto jefe = id == null ? new JefeDirecto() : practica.getJefe();
    jefe.setNombre(formulario.getJefe().strip());
    jefe.setContacto(formulario.getContactoJefe().strip());
    jefe.setEmpresa(empresa);
    jefes.save(jefe);
    practica.setEstudiante(alumno);
    practica.setProfesor(supervisor);
    practica.setEmpresa(empresa);
    practica.setJefe(jefe);
    practica.setInicio(formulario.getInicio());
    practica.setTermino(formulario.getTermino());
    practica.setActividades(formulario.getActividades().strip());
    practica.setActualizado(java.time.Instant.now());
    return practicas.saveAndFlush(practica);
  }

  @Transactional
  public void eliminar(Long id, String cuenta) {
    exigirProfesor(cuenta);
    practicas.delete(obtener(id, cuenta));
    practicas.flush();
  }

  public PracticaForm formulario(Practica practica) {
    var formulario = new PracticaForm();
    formulario.setEstudianteId(practica.getEstudiante().getId());
    formulario.setProfesorId(practica.getProfesor().getId());
    formulario.setNombreEstudiante(practica.getEstudiante().getNombre());
    formulario.setCorreoEstudiante(practica.getEstudiante().getCorreo());
    formulario.setCarrera(practica.getEstudiante().getCarrera());
    formulario.setNombreProfesor(practica.getProfesor().getNombre());
    formulario.setCorreoProfesor(practica.getProfesor().getCorreo());
    formulario.setEmpresa(practica.getEmpresa().getNombre());
    formulario.setDireccion(practica.getEmpresa().getDireccion());
    formulario.setTelefono(practica.getEmpresa().getTelefono());
    formulario.setCorreoEmpresa(practica.getEmpresa().getCorreo());
    formulario.setRubro(practica.getEmpresa().getRubro());
    formulario.setJefe(practica.getJefe().getNombre());
    formulario.setContactoJefe(practica.getJefe().getContacto());
    formulario.setInicio(practica.getInicio());
    formulario.setTermino(practica.getTermino());
    formulario.setActividades(practica.getActividades());
    formulario.setVersion(practica.getVersion());
    return formulario;
  }
}
