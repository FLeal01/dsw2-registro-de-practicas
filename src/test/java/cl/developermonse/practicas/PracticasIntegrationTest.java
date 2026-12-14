package cl.developermonse.practicas;

import static org.assertj.core.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import cl.developermonse.practicas.form.PracticaForm;
import cl.developermonse.practicas.model.*;
import cl.developermonse.practicas.repository.*;
import cl.developermonse.practicas.service.*;
import jakarta.validation.ConstraintViolationException;
import java.time.LocalDate;
import org.junit.jupiter.api.*;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PracticasIntegrationTest {
  @Autowired PracticaService servicio;
  @Autowired PersonaService personasServicio;
  @Autowired PersonaRepository personas;
  @Autowired PracticaRepository practicas;
  @Autowired EstudianteRepository estudiantes;
  @Autowired ProfesorRepository profesores;
  @Autowired EmpresaRepository empresas;
  @Autowired JefeDirectoRepository jefes;
  @Autowired UsuarioRepository usuarios;
  @Autowired AuditoriaService auditoria;
  @Autowired ConexionDocumentalService documental;
  @Autowired PlatformTransactionManager tx;
  @Autowired MockMvc mvc;
  @Autowired CuentaService cuentas;
  Long alumnoA, alumnoB, profesor;

  @BeforeEach
  void preparar() {
    practicas.deleteAll();
    jefes.deleteAll();
    empresas.deleteAll();
    alumnoA = usuarios.findById("estudiante.a").orElseThrow().getPersona().getId();
    alumnoB = usuarios.findById("estudiante.b").orElseThrow().getPersona().getId();
    profesor = usuarios.findById("profesor").orElseThrow().getPersona().getId();
    usuarios.findAll().stream()
        .filter(
            u ->
                !java.util.Set.of("profesor", "estudiante.a", "estudiante.b")
                    .contains(u.getNombre()))
        .forEach(usuarios::delete);
    usuarios.flush();
    estudiantes.findAll().stream()
        .filter(e -> !e.getId().equals(alumnoA) && !e.getId().equals(alumnoB))
        .forEach(estudiantes::delete);
    profesores.findAll().stream()
        .filter(e -> !e.getId().equals(profesor))
        .forEach(profesores::delete);
    estudiantes.flush();
    profesores.flush();
  }

  PracticaForm datos() {
    var f = new PracticaForm();
    f.setEstudianteId(alumnoA);
    f.setProfesorId(profesor);
    f.setNombreEstudiante("Estudiante de prueba A");
    f.setCorreoEstudiante("a@example.test");
    f.setCarrera("Informática");
    f.setNombreProfesor("Profesora de prueba");
    f.setCorreoProfesor("profesor@example.test");
    f.setEmpresa("Taller de prueba");
    f.setDireccion("Calle de prueba 123");
    f.setTelefono("+56 9 1234 5678");
    f.setCorreoEmpresa("contacto@taller.example.test");
    f.setRubro("Tecnologías de la información");
    f.setJefe("Supervisor de prueba");
    f.setContactoJefe("jefe@example.test");
    f.setInicio(LocalDate.of(2026, 12, 1));
    f.setTermino(LocalDate.of(2027, 2, 1));
    f.setActividades("Apoyo en desarrollo y pruebas de software.");
    return f;
  }

  @Test
  void herenciaRecuperaSubtiposYRelaciones() {
    var p = servicio.crear(datos(), "estudiante.a");
    var recuperada = practicas.findById(p.getId()).orElseThrow();
    assertThat(recuperada.getEstudiante()).isInstanceOf(Estudiante.class);
    assertThat(recuperada.getProfesor()).isInstanceOf(Profesor.class);
    assertThat(recuperada.getJefe().getEmpresa().getId())
        .isEqualTo(recuperada.getEmpresa().getId());
  }

  @Test
  void estudianteCreaYLeeSoloSusRegistros() {
    var p = servicio.crear(datos(), "estudiante.a");
    assertThat(servicio.listar("estudiante.a", 0).getTotalElements()).isEqualTo(1);
    assertThat(servicio.listar("estudiante.b", 0)).isEmpty();
    assertThatThrownBy(() -> servicio.obtener(p.getId(), "estudiante.b"))
        .isInstanceOf(AccessDeniedException.class);
  }

  @Test
  void estudianteNoPuedeSuplantarPropietario() {
    var f = datos();
    f.setEstudianteId(alumnoB);
    assertThatThrownBy(() -> servicio.crear(f, "estudiante.a"))
        .isInstanceOf(AccessDeniedException.class);
    assertThat(empresas.count()).isZero();
    assertThat(practicas.count()).isZero();
  }

  @Test
  void estudianteNoModificaPersonasCompartidas() {
    var antes = estudiantes.findById(alumnoA).orElseThrow().getNombre();
    var f = datos();
    f.setNombreEstudiante("Nombre manipulado");
    servicio.crear(f, "estudiante.a");
    assertThat(estudiantes.findById(alumnoA).orElseThrow().getNombre()).isEqualTo(antes);
  }

  @Test
  void estudianteNoActualizaNiElimina() {
    var p = servicio.crear(datos(), "estudiante.a");
    assertThatThrownBy(() -> servicio.actualizar(p.getId(), datos(), "estudiante.a"))
        .isInstanceOf(AccessDeniedException.class);
    assertThatThrownBy(() -> servicio.eliminar(p.getId(), "estudiante.a"))
        .isInstanceOf(AccessDeniedException.class);
    assertThat(practicas.existsById(p.getId())).isTrue();
  }

  @Test
  void profesorCompletaCrudGlobalYNoBorraPersonas() {
    var f = datos();
    f.setEstudianteId(alumnoB);
    var p = servicio.crear(f, "profesor");
    assertThat(servicio.listar("profesor", 0).getTotalElements()).isEqualTo(1);
    var editar = servicio.formulario(p);
    editar.setActividades("Actividades corregidas");
    editar.setEmpresa("Empresa corregida");
    servicio.actualizar(p.getId(), editar, "profesor");
    assertThat(servicio.obtener(p.getId(), "profesor").getActividades())
        .isEqualTo("Actividades corregidas");
    assertThat(servicio.obtener(p.getId(), "profesor").getEmpresa().getNombre())
        .isEqualTo("Empresa corregida");
    servicio.eliminar(p.getId(), "profesor");
    assertThat(practicas.count()).isZero();
    assertThat(estudiantes.count()).isEqualTo(2);
    assertThat(empresas.count()).isEqualTo(1);
  }

  @Test
  void rechazaFechasInvertidas() {
    var f = datos();
    f.setTermino(f.getInicio().minusDays(1));
    assertThatThrownBy(() -> servicio.crear(f, "profesor"))
        .isInstanceOf(ConstraintViolationException.class);
    assertThat(empresas.count()).isZero();
  }

  @Test
  void admiteInicioYTerminoIguales() {
    var f = datos();
    f.setTermino(f.getInicio());
    assertThat(servicio.crear(f, "profesor").getId()).isNotNull();
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "   ", "invalido"})
  void rechazaCorreoInvalido(String correo) {
    var f = nuevaPersona();
    f.setCorreo(correo);
    assertThatThrownBy(() -> personasServicio.guardar(TipoPersona.ESTUDIANTE, null, f, "profesor"))
        .isInstanceOf(ConstraintViolationException.class);
  }

  @Test
  void rechazaActividadesFueraDeLimite() {
    var f = datos();
    f.setActividades("x".repeat(2001));
    assertThatThrownBy(() -> servicio.crear(f, "profesor"))
        .isInstanceOf(ConstraintViolationException.class);
  }

  @Test
  void rechazaRelacionInexistenteSinGuardarEmpresa() {
    var f = datos();
    f.setProfesorId(Long.MAX_VALUE);
    assertThatThrownBy(() -> servicio.crear(f, "profesor"))
        .isInstanceOf(IllegalArgumentException.class);
    assertThat(empresas.count()).isZero();
  }

  @Test
  void rollbackRevierteOperacionCompuestaYAuditoria() {
    var antes = auditoria.historial().size();
    assertThatThrownBy(
            () ->
                new TransactionTemplate(tx)
                    .execute(
                        status -> {
                          servicio.crear(datos(), "profesor");
                          throw new IllegalStateException("Fallo inducido de prueba");
                        }))
        .isInstanceOf(IllegalStateException.class);
    assertThat(practicas.count()).isZero();
    assertThat(empresas.count()).isZero();
    assertThat(jefes.count()).isZero();
    assertThat(auditoria.historial()).hasSize(antes);
  }

  @Test
  @WithMockUser(username = "profesor", roles = "PROFESOR")
  void historialConservaCreacionCambioYEliminacionConActor() {
    var p = servicio.crear(datos(), "profesor");
    var f = servicio.formulario(p);
    f.setEmpresa("Empresa después");
    servicio.actualizar(p.getId(), f, "profesor");
    servicio.eliminar(p.getId(), "profesor");
    var cambios =
        auditoria.historial().stream().filter(c -> c.practica().equals(p.getId())).toList();
    assertThat(cambios)
        .extracting(AuditoriaService.Cambio::operacion)
        .containsExactly("Eliminación", "Actualización", "Creación");
    assertThat(cambios).allMatch(c -> c.actor().equals("profesor") && c.instante() != null);
    assertThat(cambios.getLast().empresa()).isEqualTo("Taller de prueba");
    assertThat(cambios.getFirst().empresa()).isEqualTo("Empresa después");
  }

  @Test
  void versionViejaSeRechazaSinPerderCambios() {
    var p = servicio.crear(datos(), "profesor");
    var f = servicio.formulario(p);
    servicio.actualizar(p.getId(), f, "profesor");
    assertThatThrownBy(() -> servicio.actualizar(p.getId(), f, "profesor"))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void accesoAnonimoRedirigeAlLogin() throws Exception {
    mvc.perform(get("/practicas"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrlPattern("**/login"));
  }

  @Test
  @WithMockUser(username = "estudiante.a", roles = "ESTUDIANTE")
  void estudianteNoAbreRutasProfesor() throws Exception {
    mvc.perform(get("/historial")).andExpect(status().isForbidden());
    mvc.perform(get("/practicas/1/editar")).andExpect(status().isForbidden());
  }

  @Test
  @WithMockUser(username = "profesor", roles = "PROFESOR")
  void escrituraSinCsrfSeRechaza() throws Exception {
    mvc.perform(post("/practicas/1/eliminar")).andExpect(status().isForbidden());
  }

  @Test
  @WithMockUser(username = "estudiante.a", roles = "ESTUDIANTE")
  void formularioInvalidoMuestraErroresSinEscribir() throws Exception {
    mvc.perform(post("/practicas").with(csrf()))
        .andExpect(status().isOk())
        .andExpect(view().name("practicas/formulario"))
        .andExpect(model().hasErrors());
    assertThat(practicas.count()).isZero();
  }

  @Test
  @WithMockUser(username = "profesor", roles = "PROFESOR")
  void vistasPrincipalesSeRenderizan() throws Exception {
    mvc.perform(get("/practicas")).andExpect(status().isOk());
    mvc.perform(get("/practicas/nueva")).andExpect(status().isOk());
    mvc.perform(get("/historial")).andExpect(status().isOk());
  }

  @Test
  @EnabledIfEnvironmentVariable(named = "TEST_REDIS", matches = "true")
  void conexionRedisEscribeLeeYEliminaRegistro() {
    assertThat(documental.comprobar()).isTrue();
  }

  @Test
  @WithMockUser(username = "estudiante.a", roles = "ESTUDIANTE")
  void formularioConErrorConservaFechasEnFormatoHtml() throws Exception {
    mvc.perform(
            post("/practicas")
                .with(csrf())
                .param("estudianteId", alumnoA.toString())
                .param("profesorId", profesor.toString())
                .param("nombreEstudiante", "Alumno ficticio")
                .param("correoEstudiante", "a@example.test")
                .param("carrera", "Informática")
                .param("empresa", "Empresa ficticia")
                .param("direccion", "Dirección de prueba")
                .param("telefono", "123456789")
                .param("correoEmpresa", "empresa@example.test")
                .param("rubro", "Comercio")
                .param("jefe", "Jefe ficticio")
                .param("contactoJefe", "jefe@example.test")
                .param("nombreProfesor", "Profesor ficticio")
                .param("correoProfesor", "p@example.test")
                .param("inicio", "2026-12-09")
                .param("termino", "2026-12-08")
                .param("actividades", "Pruebas"))
        .andExpect(status().isOk())
        .andExpect(model().hasErrors())
        .andExpect(content().string(org.hamcrest.Matchers.containsString("value=\"2026-12-09\"")))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("value=\"2026-12-08\"")));
    assertThat(practicas.count()).isZero();
  }

  cl.developermonse.practicas.form.PersonaForm nuevaPersona() {
    var f = new cl.developermonse.practicas.form.PersonaForm();
    f.setNombre("Persona ficticia QA");
    f.setCorreo("persona.qa@example.test");
    f.setCarrera("Informática");
    return f;
  }

  @Test
  void profesorNoReescribePersonasDesdeFormularioPractica() {
    var f = datos();
    f.setNombreEstudiante("Nombre manipulado");
    f.setNombreProfesor("Profesor manipulado");
    String nombreAlumno = estudiantes.findById(alumnoA).orElseThrow().getNombre();
    String nombreProfesor = profesores.findById(profesor).orElseThrow().getNombre();
    var p = servicio.crear(f, "profesor");
    assertThat(p.getEstudiante().getNombre()).isEqualTo(nombreAlumno);
    assertThat(p.getProfesor().getNombre()).isEqualTo(nombreProfesor);
  }

  @Test
  @WithMockUser(username = "profesor", roles = "PROFESOR")
  void cambioDePersonaVersionaPracticasYEsVisibleEnAmbosHistoriales() {
    var a = servicio.crear(datos(), "profesor");
    var fb = datos();
    fb.setEstudianteId(alumnoB);
    var b = servicio.crear(fb, "profesor");
    var formularioAntiguo = servicio.formulario(b);
    var perfil = personasServicio.formulario(profesores.findById(profesor).orElseThrow());
    perfil.setNombre("Docente NUEVO comprobado");
    personasServicio.guardar(TipoPersona.PROFESOR, profesor, perfil, "profesor");
    assertThat(servicio.obtener(a.getId(), "profesor").getProfesor().getNombre())
        .isEqualTo("Docente NUEVO comprobado");
    assertThatThrownBy(() -> servicio.actualizar(b.getId(), formularioAntiguo, "profesor"))
        .isInstanceOf(IllegalArgumentException.class);
    assertThat(auditoria.historial().stream().filter(c -> c.practica().equals(b.getId())))
        .hasSize(2);
    assertThat(auditoria.personas())
        .anyMatch(
            c ->
                c.id().equals(profesor)
                    && c.nombre().equals("Docente NUEVO comprobado")
                    && c.actor().equals("profesor"));
    var fresco = servicio.formulario(servicio.obtener(b.getId(), "profesor"));
    fresco.setActividades("Solo actividades corregidas");
    servicio.actualizar(b.getId(), fresco, "profesor");
    assertThat(servicio.obtener(a.getId(), "profesor").getProfesor().getNombre())
        .isEqualTo("Docente NUEVO comprobado");
  }

  @Test
  void personaRechazaVersionDeFormularioAntigua() {
    var perfil = personasServicio.formulario(estudiantes.findById(alumnoA).orElseThrow());
    var antiguo = personasServicio.formulario(estudiantes.findById(alumnoA).orElseThrow());
    perfil.setNombre("Corrección más reciente");
    personasServicio.guardar(TipoPersona.ESTUDIANTE, alumnoA, perfil, "profesor");
    antiguo.setNombre("Corrección antigua");
    assertThatThrownBy(
            () -> personasServicio.guardar(TipoPersona.ESTUDIANTE, alumnoA, antiguo, "profesor"))
        .isInstanceOf(IllegalArgumentException.class);
    assertThat(estudiantes.findById(alumnoA).orElseThrow().getNombre())
        .isEqualTo("Corrección más reciente");
  }

  @Test
  @WithMockUser(username = "profesor", roles = "PROFESOR")
  void altaEstudianteConCuentaYEliminacionSinPracticas() {
    var f = nuevaPersona();
    f.setCrearCuenta(true);
    f.setUsuario("qa.nuevo");
    f.setClaveInicial("ClaveFicticia-ParaPruebas2026");
    var nuevo = personasServicio.guardar(TipoPersona.ESTUDIANTE, null, f, "profesor");
    assertThat(usuarios.findById("qa.nuevo")).isPresent();
    assertThat(
            new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder()
                .matches(
                    f.getClaveInicial(),
                    usuarios.findById("qa.nuevo").orElseThrow().getPasswordHash()))
        .isTrue();
    assertThat(estudiantes.count()).isEqualTo(3);
    personasServicio.eliminar(
        TipoPersona.ESTUDIANTE, nuevo.getId(), nuevo.getVersion(), "profesor");
    assertThat(usuarios.findById("qa.nuevo")).isEmpty();
    assertThat(personas.findById(nuevo.getId())).isEmpty();
    assertThat(auditoria.personas())
        .anyMatch(c -> c.id().equals(nuevo.getId()) && c.operacion().equals("Eliminación"));
  }

  @Test
  void crearCuentaDuplicadaNoInsertaPersonaParcial() {
    long antes = personas.count();
    var f = nuevaPersona();
    f.setCrearCuenta(true);
    f.setUsuario("estudiante.a");
    f.setClaveInicial("ClaveFicticia-ParaPruebas2026");
    assertThatThrownBy(() -> personasServicio.guardar(TipoPersona.ESTUDIANTE, null, f, "profesor"))
        .isInstanceOf(IllegalArgumentException.class);
    assertThat(personas.count()).isEqualTo(antes);
  }

  @Test
  void alumnoRechazadoEnMantenedorYSinEscaladaDeRol() {
    assertThatThrownBy(
            () ->
                personasServicio.guardar(
                    TipoPersona.ESTUDIANTE, null, nuevaPersona(), "estudiante.a"))
        .isInstanceOf(AccessDeniedException.class);
    var f = nuevaPersona();
    f.setCrearCuenta(true);
    f.setUsuario("qa.profesor");
    f.setClaveInicial("ClaveFicticia-ParaPruebas2026");
    assertThatThrownBy(() -> personasServicio.guardar(TipoPersona.PROFESOR, null, f, "profesor"))
        .isInstanceOf(IllegalArgumentException.class);
  }

  @Test
  void noEliminaPersonaConPracticasNiPerfilPropio() {
    servicio.crear(datos(), "profesor");
    assertThatThrownBy(
            () ->
                personasServicio.eliminar(
                    TipoPersona.ESTUDIANTE,
                    alumnoA,
                    estudiantes.findById(alumnoA).orElseThrow().getVersion(),
                    "profesor"))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(
            () ->
                personasServicio.eliminar(
                    TipoPersona.PROFESOR,
                    profesor,
                    profesores.findById(profesor).orElseThrow().getVersion(),
                    "profesor"))
        .isInstanceOf(IllegalArgumentException.class);
    assertThat(practicas.count()).isEqualTo(1);
  }

  @Test
  @WithMockUser(username = "estudiante.a", roles = "ESTUDIANTE")
  void mantenedoresNoSonAccesiblesParaEstudiante() throws Exception {
    for (String path :
        new String[] {"/estudiantes", "/estudiantes/nuevo", "/profesores", "/profesores/nuevo"})
      mvc.perform(get(path)).andExpect(status().isForbidden());
    mvc.perform(post("/estudiantes").with(csrf())).andExpect(status().isForbidden());
  }

  @Test
  @WithMockUser(username = "profesor", roles = "PROFESOR")
  void paginaFueraDeRangoRedirigeALaPaginaValida() throws Exception {
    servicio.crear(datos(), "profesor");
    mvc.perform(get("/practicas?pagina=999999"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/practicas?pagina=0"));
  }

  @Test
  @WithMockUser(username = "profesor", roles = "PROFESOR")
  @org.springframework.transaction.annotation.Transactional
  void profesorSinEstudiantesVeAltaGuiadaSinError500() throws Exception {
    usuarios.deleteById("estudiante.a");
    usuarios.deleteById("estudiante.b");
    usuarios.flush();
    estudiantes.deleteAll();
    estudiantes.flush();
    mvc.perform(get("/practicas/nueva"))
        .andExpect(status().isOk())
        .andExpect(view().name("practicas/requisitos-pendientes"))
        .andExpect(content().string(org.hamcrest.Matchers.containsString("Incorporar estudiante")));
  }

  @Test
  @WithMockUser(username = "profesor", roles = "PROFESOR")
  void vistasDePersonasYAuditoriaSonUtilizables() throws Exception {
    mvc.perform(get("/estudiantes")).andExpect(status().isOk());
    mvc.perform(get("/estudiantes/nuevo")).andExpect(status().isOk());
    mvc.perform(get("/profesores")).andExpect(status().isOk());
    mvc.perform(get("/profesores/" + profesor + "/editar")).andExpect(status().isOk());
    mvc.perform(get("/historial?tipo=personas")).andExpect(status().isOk());
  }

  void crearCuentaQa(String usuario) {
    var f = nuevaPersona();
    f.setCorreo(usuario + "@example.test");
    f.setCrearCuenta(true);
    f.setUsuario(usuario);
    f.setClaveInicial("ClaveFicticia-ParaPruebas2026");
    personasServicio.guardar(TipoPersona.ESTUDIANTE, null, f, "profesor");
  }

  cl.developermonse.practicas.form.ClaveForm clave(String actual, String nueva, String repetida) {
    var f = new cl.developermonse.practicas.form.ClaveForm();
    f.setClaveActual(actual);
    f.setClaveNueva(nueva);
    f.setConfirmacion(repetida);
    return f;
  }

  @Test
  @WithMockUser(username = "qa.primer", roles = "ESTUDIANTE")
  void primerIngresoObligaACambiarContrasena() throws Exception {
    crearCuentaQa("qa.primer");
    assertThat(usuarios.findById("qa.primer").orElseThrow().isDebeCambiarClave()).isTrue();
    mvc.perform(get("/practicas")).andExpect(redirectedUrl("/cuenta/clave"));
    mvc.perform(get("/cuenta")).andExpect(redirectedUrl("/cuenta/clave"));
    mvc.perform(get("/cuenta/clave")).andExpect(status().isOk());
    mvc.perform(
            post("/cuenta/clave")
                .with(csrf())
                .param("claveActual", "ClaveFicticia-ParaPruebas2026")
                .param("claveNueva", "OtraClavePersonal-2026")
                .param("confirmacion", "OtraClavePersonal-2026"))
        .andExpect(redirectedUrl("/practicas"));
    assertThat(usuarios.findById("qa.primer").orElseThrow().isDebeCambiarClave()).isFalse();
    mvc.perform(get("/practicas")).andExpect(status().isOk());
  }

  @Test
  void cambioDeContrasenaValidaDatos() {
    crearCuentaQa("qa.clave");
    String inicial = "ClaveFicticia-ParaPruebas2026";
    assertThatThrownBy(() -> cuentas.cambiarClave("qa.clave", clave("incorrecta", "NuevaClave-2026x", "NuevaClave-2026x")))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> cuentas.cambiarClave("qa.clave", clave(inicial, "corta", "corta")))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> cuentas.cambiarClave("qa.clave", clave(inicial, "NuevaClave-2026x", "Distinta-2026xx")))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> cuentas.cambiarClave("qa.clave", clave(inicial, inicial, inicial)))
        .isInstanceOf(IllegalArgumentException.class);
    assertThat(usuarios.findById("qa.clave").orElseThrow().isDebeCambiarClave()).isTrue();
    cuentas.cambiarClave("qa.clave", clave(inicial, "NuevaClave-2026x", "NuevaClave-2026x"));
    var actualizado = usuarios.findById("qa.clave").orElseThrow();
    assertThat(actualizado.isDebeCambiarClave()).isFalse();
    assertThat(
            new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder()
                .matches("NuevaClave-2026x", actualizado.getPasswordHash()))
        .isTrue();
  }

  @Test
  void estudianteEditaPerfilSinCambiarNombreNiCorreo() {
    var antes = estudiantes.findById(alumnoA).orElseThrow();
    var form = cuentas.formulario(antes);
    form.setCarrera("Telecomunicaciones");
    form.setTelefono("+56 9 8765 4321");
    cuentas.actualizarPerfil("estudiante.a", form);
    var despues = estudiantes.findById(alumnoA).orElseThrow();
    assertThat(despues.getNombre()).isEqualTo(antes.getNombre());
    assertThat(despues.getCorreo()).isEqualTo(antes.getCorreo());
    assertThat(despues.getCarrera()).isEqualTo("Telecomunicaciones");
    assertThat(despues.getTelefono()).isEqualTo("+56 9 8765 4321");
    var restaurar = cuentas.formulario(despues);
    restaurar.setCarrera(antes.getCarrera());
    restaurar.setTelefono(null);
    cuentas.actualizarPerfil("estudiante.a", restaurar);
  }

  @Test
  void perfilRechazaVersionAntiguaYProfesor() {
    var form = cuentas.formulario(estudiantes.findById(alumnoA).orElseThrow());
    form.setVersion(form.getVersion() - 1);
    assertThatThrownBy(() -> cuentas.actualizarPerfil("estudiante.a", form))
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> cuentas.actualizarPerfil("profesor", form))
        .isInstanceOf(AccessDeniedException.class);
  }

  @Test
  @WithMockUser(username = "profesor", roles = "PROFESOR")
  void formularioRechazaTerminoAnteriorAlInicio() throws Exception {
    mvc.perform(
            post("/practicas")
                .with(csrf())
                .param("estudianteId", alumnoA.toString())
                .param("profesorId", profesor.toString())
                .param("empresa", "Taller de prueba")
                .param("direccion", "Calle de prueba 123")
                .param("telefono", "+56 9 1234 5678")
                .param("correoEmpresa", "empresa@example.test")
                .param("rubro", "Comercio")
                .param("jefe", "Supervisor de prueba")
                .param("contactoJefe", "jefe@example.test")
                .param("inicio", "2026-12-10")
                .param("termino", "2026-12-01")
                .param("actividades", "Actividades de prueba"))
        .andExpect(status().isOk())
        .andExpect(view().name("practicas/formulario"))
        .andExpect(model().attributeHasFieldErrors("form", "fechasValidas"));
    assertThat(practicas.count()).isZero();
  }

  @Test
  void empresaGuardaCorreoYRubroYExigeCorreoValido() {
    var p = servicio.crear(datos(), "profesor");
    var empresa = empresas.findById(p.getEmpresa().getId()).orElseThrow();
    assertThat(empresa.getCorreo()).isEqualTo("contacto@taller.example.test");
    assertThat(empresa.getRubro()).isEqualTo("Tecnologías de la información");
    var editar = servicio.formulario(practicas.findById(p.getId()).orElseThrow());
    assertThat(editar.getRubro()).isEqualTo("Tecnologías de la información");
    var invalido = datos();
    invalido.setCorreoEmpresa("sin-arroba");
    assertThatThrownBy(() -> servicio.crear(invalido, "profesor"))
        .isInstanceOf(ConstraintViolationException.class);
    var sinRubro = datos();
    sinRubro.setRubro(" ");
    assertThatThrownBy(() -> servicio.crear(sinRubro, "profesor"))
        .isInstanceOf(ConstraintViolationException.class);
  }

  @Test
  void scriptsPublicosCarganSinSesionParaElLogin() throws Exception {
    mvc.perform(get("/js/clave.js")).andExpect(status().isOk());
    mvc.perform(get("/login"))
        .andExpect(status().isOk())
        .andExpect(content().string(org.hamcrest.Matchers.containsString("data-clave")));
  }

  @Test
  void politicaDeClaveExigeMayusculaMinusculaNumeroYSimbolo() {
    assertThat(PoliticaClave.error("Valida-Clave-2026")).isNull();
    assertThat(PoliticaClave.error("Cor-1a")).contains("al menos 8 caracteres");
    assertThat(PoliticaClave.error("sin-mayuscula-2026")).contains("una mayúscula");
    assertThat(PoliticaClave.error("SIN-MINUSCULA-2026")).contains("una minúscula");
    assertThat(PoliticaClave.error("Sin-Numero-Aqui-xx")).contains("un número");
    assertThat(PoliticaClave.error("SinSimbolo2026abc")).contains("un símbolo");
    assertThat(PoliticaClave.error("abcdefghijklmnop")).contains("una mayúscula", "un número", "un símbolo");
    assertThat(PoliticaClave.error("A-b1" + "x".repeat(80))).contains("72 bytes");
    assertThat(PoliticaClave.error(null)).isNotNull();
  }

  @Test
  void cambioDeClaveRechazaContrasenasQueIncumplenLaPolitica() {
    crearCuentaQa("qa.politica");
    String inicial = "ClaveFicticia-ParaPruebas2026";
    for (String debil : new String[] {"sinmayuscula-2026x", "SINMINUSCULA-2026X", "SinNumero-Aqui-xx", "SinSimbolo2026xxx"})
      assertThatThrownBy(() -> cuentas.cambiarClave("qa.politica", clave(inicial, debil, debil)))
          .isInstanceOf(IllegalArgumentException.class);
    assertThat(usuarios.findById("qa.politica").orElseThrow().isDebeCambiarClave()).isTrue();
  }

  @Test
  void contrasenaInicialDelEstudianteTambienDebeCumplirLaPolitica() {
    var f = nuevaPersona();
    f.setCorreo("qa.inicial@example.test");
    f.setCrearCuenta(true);
    f.setUsuario("qa.inicial");
    f.setClaveInicial("SinSimbolo2026xxxx");
    assertThatThrownBy(() -> personasServicio.guardar(TipoPersona.ESTUDIANTE, null, f, "profesor"))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageContaining("un símbolo");
    assertThat(usuarios.existsById("qa.inicial")).isFalse();
  }
}
