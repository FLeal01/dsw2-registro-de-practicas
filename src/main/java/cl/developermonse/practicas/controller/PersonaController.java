package cl.developermonse.practicas.controller;

import cl.developermonse.practicas.form.PersonaForm;
import cl.developermonse.practicas.model.*;
import cl.developermonse.practicas.repository.*;
import cl.developermonse.practicas.service.*;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.*;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/{recurso:estudiantes|profesores}")
public class PersonaController {
  private final PersonaService servicio;
  private final EstudianteRepository estudiantes;
  private final ProfesorRepository profesores;

  public PersonaController(
      PersonaService servicio, EstudianteRepository estudiantes, ProfesorRepository profesores) {
    this.servicio = servicio;
    this.estudiantes = estudiantes;
    this.profesores = profesores;
  }

  private TipoPersona tipo(String recurso) {
    return recurso.equals("estudiantes") ? TipoPersona.ESTUDIANTE : TipoPersona.PROFESOR;
  }

  private void contexto(String recurso, Model model) {
    model.addAttribute("base", "/" + recurso);
    model.addAttribute("esEstudiante", recurso.equals("estudiantes"));
    model.addAttribute("singular", recurso.equals("estudiantes") ? "estudiante" : "supervisor");
    model.addAttribute("plural", recurso.equals("estudiantes") ? "Estudiantes" : "Supervisores");
  }

  @GetMapping
  String listar(@PathVariable String recurso, Model model) {
    contexto(recurso, model);
    var personas = recurso.equals("estudiantes") ? estudiantes.findAll() : profesores.findAll();
    model.addAttribute("personas", personas);
    var cuentas = new HashMap<Long, String>();
    for (var persona : personas)
      servicio.cuenta(persona.getId()).ifPresent(u -> cuentas.put(persona.getId(), u.getNombre()));
    model.addAttribute("cuentas", cuentas);
    return "personas/lista";
  }

  @GetMapping("/nuevo")
  String nuevo(@PathVariable String recurso, Model model) {
    model.addAttribute("form", new PersonaForm());
    return preparar(recurso, null, false, model);
  }

  @GetMapping("/{id}/editar")
  String editar(
      @PathVariable String recurso, @PathVariable Long id, Principal principal, Model model) {
    model.addAttribute(
        "form", servicio.formulario(servicio.obtener(tipo(recurso), id, principal.getName())));
    return preparar(recurso, id, servicio.cuenta(id).isPresent(), model);
  }

  private String preparar(String recurso, Long id, boolean tieneCuenta, Model model) {
    contexto(recurso, model);
    model.addAttribute("id", id);
    model.addAttribute("tieneCuenta", tieneCuenta);
    return "personas/formulario";
  }

  @PostMapping
  String crear(
      @PathVariable String recurso,
      @Valid @ModelAttribute("form") PersonaForm form,
      BindingResult errors,
      Principal principal,
      Model model,
      RedirectAttributes ra) {
    return guardar(recurso, null, form, errors, principal, model, ra);
  }

  @PostMapping("/{id}")
  String actualizar(
      @PathVariable String recurso,
      @PathVariable Long id,
      @Valid @ModelAttribute("form") PersonaForm form,
      BindingResult errors,
      Principal principal,
      Model model,
      RedirectAttributes ra) {
    return guardar(recurso, id, form, errors, principal, model, ra);
  }

  private String guardar(
      String recurso,
      Long id,
      PersonaForm form,
      BindingResult errors,
      Principal principal,
      Model model,
      RedirectAttributes ra) {
    boolean tieneCuenta = id != null && servicio.cuenta(id).isPresent();
    if (!errors.hasErrors()) {
      try {
        servicio.guardar(tipo(recurso), id, form, principal.getName());
        ra.addFlashAttribute(
            "mensaje",
            id == null
                ? "Persona registrada correctamente."
                : "Datos actualizados; sus prácticas y su historial también reflejan el cambio.");
        return "redirect:/" + recurso;
      } catch (IllegalArgumentException e) {
        errors.reject("regla", e.getMessage());
      } catch (DataIntegrityViolationException e) {
        errors.reject(
            "duplicado",
            "No se pudo guardar. Comprueba que la cuenta no esté registrada y vuelve a cargar los"
                + " datos.");
      }
    }
    form.setClaveInicial(null);
    return preparar(recurso, id, tieneCuenta, model);
  }

  @PostMapping("/{id}/eliminar")
  String eliminar(
      @PathVariable String recurso,
      @PathVariable Long id,
      @RequestParam(required = false) Long version,
      @RequestParam(defaultValue = "false") boolean confirmar,
      Principal principal,
      RedirectAttributes ra) {
    try {
      if (!confirmar)
        throw new IllegalArgumentException("Confirma la eliminación antes de continuar.");
      servicio.eliminar(tipo(recurso), id, version, principal.getName());
      ra.addFlashAttribute("mensaje", "Persona eliminada. El historial se conserva.");
    } catch (IllegalArgumentException e) {
      ra.addFlashAttribute("error", e.getMessage());
    } catch (DataIntegrityViolationException e) {
      ra.addFlashAttribute("error", "No se pudo eliminar porque existen datos asociados.");
    }
    return "redirect:/" + recurso;
  }
}
