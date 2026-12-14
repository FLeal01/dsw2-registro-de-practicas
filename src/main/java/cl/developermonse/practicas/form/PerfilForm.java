package cl.developermonse.practicas.form;

import jakarta.validation.constraints.*;

/** Datos que el estudiante puede corregir por sí mismo. Nombre y correo quedan fuera. */
public class PerfilForm {
  @NotBlank(message = "Indica tu carrera.")
  @Size(max = 120, message = "La carrera no puede superar 120 caracteres.")
  private String carrera;

  @Pattern(
      regexp = "^$|[+0-9() .-]{7,30}",
      message = "Ingresa un teléfono válido de 7 a 30 caracteres o déjalo vacío.")
  private String telefono;

  private Long version;

  public String getCarrera() {
    return carrera;
  }

  public void setCarrera(String v) {
    carrera = v;
  }

  public String getTelefono() {
    return telefono;
  }

  public void setTelefono(String v) {
    telefono = v;
  }

  public Long getVersion() {
    return version;
  }

  public void setVersion(Long v) {
    version = v;
  }
}
