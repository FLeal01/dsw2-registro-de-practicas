package cl.developermonse.practicas.form;

import jakarta.validation.constraints.*;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

public class PracticaForm {
  @NotNull private Long estudianteId;
  @NotNull private Long profesorId;

  private String nombreEstudiante;

  private String correoEstudiante;

  private String carrera;

  @NotBlank
  @Size(max = 150)
  private String empresa;

  @NotBlank
  @Size(max = 250)
  private String direccion;

  @NotBlank
  @Pattern(
      regexp = "[+0-9() .-]{7,30}",
      message = "Ingresa un teléfono válido de 7 a 30 caracteres")
  private String telefono;

  @NotBlank(message = "Indica el correo de la empresa.")
  @Email(message = "Ingresa un correo de empresa válido.")
  @Size(max = 180)
  private String correoEmpresa;

  @NotBlank(message = "Indica el rubro de la empresa.")
  @Size(max = 120, message = "El rubro no puede superar 120 caracteres.")
  private String rubro;

  @NotBlank
  @Size(max = 120)
  private String jefe;

  @NotBlank
  @Size(max = 180)
  private String contactoJefe;

  private String nombreProfesor;

  private String correoProfesor;

  @NotNull
  @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
  private LocalDate inicio;

  @NotNull
  @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
  private LocalDate termino;

  @NotBlank
  @Size(max = 2000)
  private String actividades;

  private Long version;

  public Long getEstudianteId() {
    return estudianteId;
  }

  public void setEstudianteId(Long value) {
    this.estudianteId = value;
  }

  public Long getProfesorId() {
    return profesorId;
  }

  public void setProfesorId(Long value) {
    this.profesorId = value;
  }

  public String getNombreEstudiante() {
    return nombreEstudiante;
  }

  public void setNombreEstudiante(String value) {
    this.nombreEstudiante = value;
  }

  public String getCorreoEstudiante() {
    return correoEstudiante;
  }

  public void setCorreoEstudiante(String value) {
    this.correoEstudiante = value;
  }

  public String getCarrera() {
    return carrera;
  }

  public void setCarrera(String value) {
    this.carrera = value;
  }

  public String getEmpresa() {
    return empresa;
  }

  public void setEmpresa(String value) {
    this.empresa = value;
  }

  public String getDireccion() {
    return direccion;
  }

  public void setDireccion(String value) {
    this.direccion = value;
  }

  public String getTelefono() {
    return telefono;
  }

  public void setTelefono(String value) {
    this.telefono = value;
  }

  public String getCorreoEmpresa() {
    return correoEmpresa;
  }

  public void setCorreoEmpresa(String value) {
    this.correoEmpresa = value;
  }

  public String getRubro() {
    return rubro;
  }

  public void setRubro(String value) {
    this.rubro = value;
  }

  public String getJefe() {
    return jefe;
  }

  public void setJefe(String value) {
    this.jefe = value;
  }

  public String getContactoJefe() {
    return contactoJefe;
  }

  public void setContactoJefe(String value) {
    this.contactoJefe = value;
  }

  public String getNombreProfesor() {
    return nombreProfesor;
  }

  public void setNombreProfesor(String value) {
    this.nombreProfesor = value;
  }

  public String getCorreoProfesor() {
    return correoProfesor;
  }

  public void setCorreoProfesor(String value) {
    this.correoProfesor = value;
  }

  public LocalDate getInicio() {
    return inicio;
  }

  public void setInicio(LocalDate value) {
    this.inicio = value;
  }

  public LocalDate getTermino() {
    return termino;
  }

  public void setTermino(LocalDate value) {
    this.termino = value;
  }

  public String getActividades() {
    return actividades;
  }

  public void setActividades(String value) {
    this.actividades = value;
  }

  public Long getVersion() {
    return version;
  }

  public void setVersion(Long value) {
    this.version = value;
  }

  @AssertTrue(message = "La fecha de término no puede ser anterior a la fecha de inicio.")
  public boolean isFechasValidas() {
    return inicio == null || termino == null || !termino.isBefore(inicio);
  }
}
