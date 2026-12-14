package cl.developermonse.practicas.form;

import jakarta.validation.constraints.*;

public class ClaveForm {
  @NotBlank(message = "Ingresa tu contraseña actual.")
  private String claveActual;

  @NotBlank(message = "Ingresa la nueva contraseña.")
  private String claveNueva;

  @NotBlank(message = "Repite la nueva contraseña.")
  private String confirmacion;

  public String getClaveActual() {
    return claveActual;
  }

  public void setClaveActual(String v) {
    claveActual = v;
  }

  public String getClaveNueva() {
    return claveNueva;
  }

  public void setClaveNueva(String v) {
    claveNueva = v;
  }

  public String getConfirmacion() {
    return confirmacion;
  }

  public void setConfirmacion(String v) {
    confirmacion = v;
  }
}
