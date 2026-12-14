package cl.developermonse.practicas.controller;

import cl.developermonse.practicas.service.PracticaService;
import java.security.Principal;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@ControllerAdvice
public class Navegacion {
  private final PracticaService servicio;

  public Navegacion(PracticaService servicio) {
    this.servicio = servicio;
  }

  @ModelAttribute
  void perfil(Principal principal, Model model) {
    if (principal != null) {
      var usuario = servicio.usuario(principal.getName());
      model.addAttribute("esProfesor", usuario.getRol().equals("PROFESOR"));
      model.addAttribute("cuenta", principal.getName());
      model.addAttribute("debeCambiarClave", usuario.isDebeCambiarClave());
    }
  }
}
