package cl.developermonse.practicas.service;

import cl.developermonse.practicas.form.*;
import cl.developermonse.practicas.model.*;
import cl.developermonse.practicas.repository.*;
import java.time.Instant;
import java.util.Objects;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Operaciones que cada persona realiza sobre su propia cuenta. */
@Service
@Transactional(readOnly = true)
public class CuentaService {
  private final UsuarioRepository usuarios;
  private final EstudianteRepository estudiantes;
  private final PracticaRepository practicas;
  private final PasswordEncoder encoder;

  public CuentaService(
      UsuarioRepository usuarios,
      EstudianteRepository estudiantes,
      PracticaRepository practicas,
      PasswordEncoder encoder) {
    this.usuarios = usuarios;
    this.estudiantes = estudiantes;
    this.practicas = practicas;
    this.encoder = encoder;
  }

  public Usuario usuario(String cuenta) {
    return usuarios
        .findById(cuenta)
        .orElseThrow(() -> new AccessDeniedException("Cuenta inválida"));
  }

  public boolean debeCambiarClave(String cuenta) {
    return usuarios.findById(cuenta).map(Usuario::isDebeCambiarClave).orElse(false);
  }

  public PerfilForm formulario(Estudiante estudiante) {
    var form = new PerfilForm();
    form.setCarrera(estudiante.getCarrera());
    form.setTelefono(estudiante.getTelefono());
    form.setVersion(estudiante.getVersion());
    return form;
  }

  /** Actualiza solo carrera y teléfono; nombre, apellidos y correo no se modifican aquí. */
  @Transactional
  public Estudiante actualizarPerfil(String cuenta, PerfilForm form) {
    if (!(usuario(cuenta).getPersona() instanceof Estudiante propio))
      throw new AccessDeniedException("Solo los estudiantes editan su perfil desde aquí.");
    var estudiante =
        estudiantes
            .findById(propio.getId())
            .orElseThrow(() -> new AccessDeniedException("Perfil inexistente"));
    if (!Objects.equals(estudiante.getVersion(), form.getVersion()))
      throw new IllegalArgumentException(
          "Tu perfil cambió mientras lo editabas. Recarga la página antes de guardar.");
    String carrera = form.getCarrera().strip();
    String telefono =
        form.getTelefono() == null || form.getTelefono().isBlank()
            ? null
            : form.getTelefono().strip();
    boolean cambioCarrera = !Objects.equals(carrera, estudiante.getCarrera());
    estudiante.setCarrera(carrera);
    estudiante.setTelefono(telefono);
    estudiantes.saveAndFlush(estudiante);
    if (cambioCarrera) {
      // La carrera se muestra en sus prácticas: se invalidan formularios abiertos con el dato antiguo.
      var instante = Instant.now();
      for (var practica :
          practicas.findByEstudianteIdOrProfesorId(estudiante.getId(), estudiante.getId()))
        practica.setActualizado(instante);
      practicas.flush();
    }
    return estudiante;
  }

  @Transactional
  public void cambiarClave(String cuenta, ClaveForm form) {
    var usuario = usuario(cuenta);
    if (!encoder.matches(form.getClaveActual(), usuario.getPasswordHash()))
      throw new IllegalArgumentException("La contraseña actual no es correcta.");
    String nueva = form.getClaveNueva();
    String incumplimiento = PoliticaClave.error(nueva);
    if (incumplimiento != null) throw new IllegalArgumentException(incumplimiento);
    if (!nueva.equals(form.getConfirmacion()))
      throw new IllegalArgumentException("La confirmación no coincide con la nueva contraseña.");
    if (encoder.matches(nueva, usuario.getPasswordHash()))
      throw new IllegalArgumentException("La nueva contraseña debe ser distinta de la actual.");
    usuario.setPasswordHash(encoder.encode(nueva));
    usuario.setDebeCambiarClave(false);
    usuarios.saveAndFlush(usuario);
  }
}
