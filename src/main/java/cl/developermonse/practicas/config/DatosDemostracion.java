package cl.developermonse.practicas.config;

import cl.developermonse.practicas.model.*;
import cl.developermonse.practicas.repository.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class DatosDemostracion implements CommandLineRunner {
  private final UsuarioRepository usuarios;
  private final EstudianteRepository estudiantes;
  private final ProfesorRepository profesores;
  private final PasswordEncoder encoder;
  private final String password;

  public DatosDemostracion(
      UsuarioRepository u,
      EstudianteRepository e,
      ProfesorRepository p,
      PasswordEncoder enc,
      @Value("${app.demo-password}") String pw) {
    usuarios = u;
    estudiantes = e;
    profesores = p;
    encoder = enc;
    password = pw;
  }

  @Override
  @Transactional
  public void run(String... args) {
    if (usuarios.count() > 0) return;
    if (password.length() < 12)
      throw new IllegalArgumentException("DEMO_PASSWORD debe tener al menos 12 caracteres");
    var a = new Estudiante();
    a.setNombre("Estudiante de prueba A");
    a.setCorreo("estudiante.a@example.test");
    a.setCarrera("Informática");
    estudiantes.save(a);
    var b = new Estudiante();
    b.setNombre("Estudiante de prueba B");
    b.setCorreo("estudiante.b@example.test");
    b.setCarrera("Electricidad");
    estudiantes.save(b);
    var p = new Profesor();
    p.setNombre("Profesora de prueba");
    p.setCorreo("profesora@example.test");
    profesores.save(p);
    var hash = encoder.encode(password);
    usuarios.save(new Usuario("estudiante.a", hash, "ESTUDIANTE", a));
    usuarios.save(new Usuario("estudiante.b", hash, "ESTUDIANTE", b));
    usuarios.save(new Usuario("profesor", hash, "PROFESOR", p));
  }
}
