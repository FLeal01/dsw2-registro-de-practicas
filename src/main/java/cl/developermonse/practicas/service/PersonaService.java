package cl.developermonse.practicas.service;

import cl.developermonse.practicas.form.PersonaForm;
import cl.developermonse.practicas.model.*;
import cl.developermonse.practicas.repository.*;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.server.ResponseStatusException;

@Service
@Validated
@Transactional(readOnly = true)
public class PersonaService {
  private final PersonaRepository personas;
  private final UsuarioRepository usuarios;
  private final PracticaRepository practicas;
  private final PracticaService permisos;
  private final PasswordEncoder encoder;

  public PersonaService(
      PersonaRepository personas,
      UsuarioRepository usuarios,
      PracticaRepository practicas,
      PracticaService permisos,
      PasswordEncoder encoder) {
    this.personas = personas;
    this.usuarios = usuarios;
    this.practicas = practicas;
    this.permisos = permisos;
    this.encoder = encoder;
  }

  public Persona obtener(TipoPersona tipo, Long id, String cuenta) {
    permisos.exigirProfesor(cuenta);
    var persona =
        personas
            .findById(id)
            .orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Persona inexistente"));
    if ((tipo == TipoPersona.ESTUDIANTE) != (persona instanceof Estudiante))
      throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Persona inexistente");
    return persona;
  }

  public Optional<Usuario> cuenta(Long id) {
    return usuarios.findByPersonaId(id);
  }

  public PersonaForm formulario(Persona persona) {
    var form = new PersonaForm();
    form.setNombre(persona.getNombre());
    form.setCorreo(persona.getCorreo());
    form.setVersion(persona.getVersion());
    if (persona instanceof Estudiante estudiante) form.setCarrera(estudiante.getCarrera());
    return form;
  }

  @Transactional
  public Persona guardar(TipoPersona tipo, Long id, @Valid PersonaForm form, String cuenta) {
    permisos.exigirProfesor(cuenta);
    if (tipo == TipoPersona.ESTUDIANTE
        && (form.getCarrera() == null || form.getCarrera().isBlank()))
      throw new IllegalArgumentException("Indica la carrera del estudiante.");
    Persona persona =
        id == null
            ? (tipo == TipoPersona.ESTUDIANTE ? new Estudiante() : new Profesor())
            : obtener(tipo, id, cuenta);
    if (id != null && !Objects.equals(persona.getVersion(), form.getVersion()))
      throw new IllegalArgumentException(
          "Los datos de esta persona cambiaron. Recarga la página antes de editar.");
    if (form.isCrearCuenta()) validarCuenta(tipo, persona, form);
    String nombre = form.getNombre().strip(), correo = form.getCorreo().strip();
    boolean cambio =
        !Objects.equals(nombre, persona.getNombre())
            || !Objects.equals(correo, persona.getCorreo());
    if (persona instanceof Estudiante estudiante) {
      String carrera = form.getCarrera().strip();
      cambio |= !Objects.equals(carrera, estudiante.getCarrera());
      estudiante.setCarrera(carrera);
    }
    persona.setNombre(nombre);
    persona.setCorreo(correo);
    personas.saveAndFlush(persona);
    if (form.isCrearCuenta()) {
      var acceso =
          new Usuario(
              form.getUsuario().strip(),
              encoder.encode(form.getClaveInicial()),
              "ESTUDIANTE",
              persona);
      // La contraseña inicial la conoce el profesor: el estudiante debe reemplazarla al ingresar.
      acceso.setDebeCambiarClave(true);
      usuarios.save(acceso);
    }
    if (id != null && cambio) {
      // La vista de esas prácticas también cambió: se revisan y se invalidan formularios antiguos.
      var instante = Instant.now();
      for (var practica : practicas.findByEstudianteIdOrProfesorId(id, id))
        practica.setActualizado(instante);
      practicas.flush();
    }
    return persona;
  }

  private void validarCuenta(TipoPersona tipo, Persona persona, PersonaForm form) {
    if (tipo != TipoPersona.ESTUDIANTE)
      throw new IllegalArgumentException("Este formulario solo crea accesos de estudiante.");
    if (persona.getId() != null && usuarios.findByPersonaId(persona.getId()).isPresent())
      throw new IllegalArgumentException("El estudiante ya tiene una cuenta de acceso.");
    if (form.getUsuario() == null || !form.getUsuario().matches("[a-z0-9][a-z0-9._-]{2,79}"))
      throw new IllegalArgumentException(
          "Usa un usuario de 3 a 80 caracteres: minúsculas, números, punto, guion o guion bajo.");
    if (usuarios.existsById(form.getUsuario()))
      throw new IllegalArgumentException("Ese nombre de usuario ya está registrado.");
    String incumplimiento = PoliticaClave.error(form.getClaveInicial());
    if (incumplimiento != null)
      throw new IllegalArgumentException("Contraseña inicial: " + incumplimiento);
  }

  @Transactional
  public void eliminar(TipoPersona tipo, Long id, Long version, String cuenta) {
    var persona = obtener(tipo, id, cuenta);
    if (!Objects.equals(version, persona.getVersion()))
      throw new IllegalArgumentException(
          "Los datos cambiaron. Recarga el listado antes de eliminar.");
    if (permisos.usuario(cuenta).getPersona().getId().equals(id))
      throw new IllegalArgumentException("No puedes eliminar tu propio perfil.");
    if (practicas.existsByEstudianteId(id) || practicas.existsByProfesorId(id))
      throw new IllegalArgumentException(
          "No se puede eliminar: esta persona tiene prácticas asociadas.");
    usuarios.findByPersonaId(id).ifPresent(usuarios::delete);
    usuarios.flush();
    personas.delete(persona);
    personas.flush();
  }
}
