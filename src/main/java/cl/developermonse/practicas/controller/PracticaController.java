package cl.developermonse.practicas.controller;

import cl.developermonse.practicas.form.PracticaForm;
import cl.developermonse.practicas.model.*;
import cl.developermonse.practicas.repository.*;
import cl.developermonse.practicas.service.*;
import jakarta.validation.Valid;
import java.security.Principal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class PracticaController {
  private final PracticaService servicio;
  private final EstudianteRepository estudiantes;
  private final ProfesorRepository profesores;
  private final AuditoriaService auditoria;
  private final ConexionDocumentalService documental;

  public PracticaController(
      PracticaService s,
      EstudianteRepository e,
      ProfesorRepository p,
      AuditoriaService a,
      ConexionDocumentalService d) {
    servicio = s;
    estudiantes = e;
    profesores = p;
    auditoria = a;
    documental = d;
  }

  @GetMapping("/")
  String inicio() {
    return "redirect:/practicas";
  }

  @GetMapping("/login")
  String login() {
    return "login";
  }

  @GetMapping("/practicas")
  String lista(
      Principal p, @RequestParam(defaultValue = "0") int pagina, Model m, RedirectAttributes ra) {
    var resultado = servicio.listar(p.getName(), pagina);
    if (pagina < 0 || (pagina > 0 && pagina >= resultado.getTotalPages())) {
      ra.addFlashAttribute(
          "mensaje", "La página solicitada no existe. Se muestra una página válida.");
      return "redirect:/practicas?pagina=" + Math.max(0, resultado.getTotalPages() - 1);
    }
    m.addAttribute("pagina", resultado);
    return "practicas/lista";
  }

  @GetMapping("/practicas/nueva")
  String nueva(Principal p, Model m) {
    var u = servicio.usuario(p.getName());
    var f = new PracticaForm();
    var alumnos = estudiantes.findAll();
    var supervisores = profesores.findAll();
    if (alumnos.isEmpty() || supervisores.isEmpty()) {
      m.addAttribute("faltanEstudiantes", alumnos.isEmpty());
      return "practicas/requisitos-pendientes";
    }
    Estudiante e = u.getPersona() instanceof Estudiante a ? a : alumnos.getFirst();
    Profesor prof = supervisores.getFirst();
    f.setEstudianteId(e.getId());
    f.setNombreEstudiante(e.getNombre());
    f.setCorreoEstudiante(e.getCorreo());
    f.setCarrera(e.getCarrera());
    f.setProfesorId(prof.getId());
    f.setNombreProfesor(prof.getNombre());
    f.setCorreoProfesor(prof.getCorreo());
    m.addAttribute("form", f);
    return preparar(m, null);
  }

  private String preparar(Model m, Long id) {
    m.addAttribute("id", id);
    m.addAttribute("estudiantes", estudiantes.findAll());
    m.addAttribute("profesores", profesores.findAll());
    return "practicas/formulario";
  }

  @PostMapping("/practicas")
  String crear(
      @Valid @ModelAttribute("form") PracticaForm f,
      BindingResult errors,
      Principal p,
      Model m,
      RedirectAttributes ra) {
    if (errors.hasErrors()) return preparar(m, null);
    try {
      var practica = servicio.crear(f, p.getName());
      ra.addFlashAttribute("mensaje", "Práctica registrada correctamente.");
      return "redirect:/practicas/" + practica.getId();
    } catch (IllegalArgumentException ex) {
      errors.reject("regla", ex.getMessage());
      return preparar(m, null);
    }
  }

  @GetMapping("/practicas/{id}")
  String detalle(@PathVariable Long id, Principal p, Model m) {
    m.addAttribute("practica", servicio.obtener(id, p.getName()));
    return "practicas/detalle";
  }

  @GetMapping("/practicas/{id}/editar")
  String editar(@PathVariable Long id, Principal p, Model m) {
    servicio.exigirProfesor(p.getName());
    m.addAttribute("form", servicio.formulario(servicio.obtener(id, p.getName())));
    return preparar(m, id);
  }

  @PostMapping("/practicas/{id}")
  String actualizar(
      @PathVariable Long id,
      @Valid @ModelAttribute("form") PracticaForm f,
      BindingResult errors,
      Principal p,
      Model m,
      RedirectAttributes ra) {
    servicio.exigirProfesor(p.getName());
    if (errors.hasErrors()) return preparar(m, id);
    try {
      servicio.actualizar(id, f, p.getName());
      ra.addFlashAttribute("mensaje", "Cambios guardados.");
      return "redirect:/practicas/" + id;
    } catch (IllegalArgumentException ex) {
      errors.reject("regla", ex.getMessage());
      return preparar(m, id);
    }
  }

  @PostMapping("/practicas/{id}/eliminar")
  String eliminar(@PathVariable Long id, Principal p, RedirectAttributes ra) {
    servicio.eliminar(id, p.getName());
    ra.addFlashAttribute("mensaje", "Práctica eliminada; su historial se conserva.");
    return "redirect:/practicas";
  }

  @GetMapping("/historial")
  String historial(@RequestParam(defaultValue = "practicas") String tipo, Model m) {
    m.addAttribute("historialPersonas", "personas".equals(tipo));
    if ("personas".equals(tipo)) m.addAttribute("cambiosPersonas", auditoria.personas());
    else m.addAttribute("cambios", auditoria.historial());
    return "historial";
  }

  @GetMapping("/diagnostico")
  String diagnostico() {
    return "diagnostico";
  }

  @PostMapping("/diagnostico")
  String comprobar(Model m) {
    try {
      m.addAttribute(
          "resultado",
          documental.comprobar()
              ? "Redis: escritura, lectura y eliminación de registro técnico correctas."
              : "No se recuperó el registro técnico.");
    } catch (org.springframework.dao.DataAccessException ex) {
      m.addAttribute(
          "resultado", "Conexión NoSQL no disponible. Revisa el servicio y sus variables locales.");
    }
    return "diagnostico";
  }
}
