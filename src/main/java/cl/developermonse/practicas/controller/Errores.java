package cl.developermonse.practicas.controller;

import org.springframework.http.HttpStatus;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@ControllerAdvice
public class Errores {
  @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
  @ResponseStatus(HttpStatus.CONFLICT)
  String concurrencia(Model m) {
    m.addAttribute(
        "detalle", "El registro cambió mientras editabas. Vuelve a cargarlo antes de guardar.");
    return "error";
  }
}
