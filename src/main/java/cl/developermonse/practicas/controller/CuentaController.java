package cl.developermonse.practicas.controller;

import cl.developermonse.practicas.form.*;
import cl.developermonse.practicas.model.Estudiante;
import cl.developermonse.practicas.service.CuentaService;
import jakarta.validation.Valid;
import java.security.Principal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/cuenta")
public class CuentaController {
  private final CuentaService servicio;

  public CuentaController(CuentaService servicio) {
    this.servicio = servicio;
  }

  @GetMapping
  String perfil(Principal principal, Model model) {
    var persona = servicio.usuario(principal.getName()).getPersona();
    if (persona instanceof Estudiante estudiante && !model.containsAttribute("form"))
      model.addAttribute("form", servicio.formulario(estudiante));
    return preparar(principal, model);
  }

  private String preparar(Principal principal, Model model) {
    var persona = servicio.usuario(principal.getName()).getPersona();
    model.addAttribute("persona", persona);
    model.addAttribute("perfilEditable", persona instanceof Estudiante);
    return "cuenta/perfil";
  }

  @PostMapping
  String actualizar(
      @Valid @ModelAttribute("form") PerfilForm form,
      BindingResult errors,
      Principal principal,
      Model model,
      RedirectAttributes ra) {
    if (!errors.hasErrors()) {
      try {
        servicio.actualizarPerfil(principal.getName(), form);
        ra.addFlashAttribute("mensaje", "Perfil actualizado correctamente.");
        return "redirect:/cuenta";
      } catch (IllegalArgumentException e) {
        errors.reject("regla", e.getMessage());
      }
    }
    return preparar(principal, model);
  }

  @GetMapping("/clave")
  String clave(Principal principal, Model model) {
    model.addAttribute("form", new ClaveForm());
    return prepararClave(principal, model);
  }

  private String prepararClave(Principal principal, Model model) {
    model.addAttribute("obligatoria", servicio.debeCambiarClave(principal.getName()));
    return "cuenta/clave";
  }

  @PostMapping("/clave")
  String cambiarClave(
      @Valid @ModelAttribute("form") ClaveForm form,
      BindingResult errors,
      Principal principal,
      Model model,
      RedirectAttributes ra) {
    boolean obligatoria = servicio.debeCambiarClave(principal.getName());
    if (!errors.hasErrors()) {
      try {
        servicio.cambiarClave(principal.getName(), form);
        ra.addFlashAttribute("mensaje", "Contraseña actualizada correctamente.");
        return obligatoria ? "redirect:/practicas" : "redirect:/cuenta";
      } catch (IllegalArgumentException e) {
        errors.reject("regla", e.getMessage());
      }
    }
    // Nunca se devuelven contraseñas al navegador.
    form.setClaveActual(null);
    form.setClaveNueva(null);
    form.setConfirmacion(null);
    return prepararClave(principal, model);
  }
}
