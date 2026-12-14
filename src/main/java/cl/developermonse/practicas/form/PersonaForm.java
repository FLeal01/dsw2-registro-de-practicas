package cl.developermonse.practicas.form;

import jakarta.validation.constraints.*;

public class PersonaForm {
  @NotBlank(message = "Indica el nombre completo.")
  @Size(max = 120)
  private String nombre;

  @NotBlank(message = "Indica el correo.")
  @Email(message = "Ingresa un correo válido.")
  @Size(max = 180)
  private String correo;

  @Size(max = 120)
  private String carrera;

  private Long version;
  private boolean crearCuenta;
  private String usuario;
  private String claveInicial;

  public String getNombre() {
    return nombre;
  }

  public void setNombre(String v) {
    nombre = v;
  }

  public String getCorreo() {
    return correo;
  }

  public void setCorreo(String v) {
    correo = v;
  }

  public String getCarrera() {
    return carrera;
  }

  public void setCarrera(String v) {
    carrera = v;
  }

  public Long getVersion() {
    return version;
  }

  public void setVersion(Long v) {
    version = v;
  }

  public boolean isCrearCuenta() {
    return crearCuenta;
  }

  public void setCrearCuenta(boolean v) {
    crearCuenta = v;
  }

  public String getUsuario() {
    return usuario;
  }

  public void setUsuario(String v) {
    usuario = v;
  }

  public String getClaveInicial() {
    return claveInicial;
  }

  public void setClaveInicial(String v) {
    claveInicial = v;
  }
}
