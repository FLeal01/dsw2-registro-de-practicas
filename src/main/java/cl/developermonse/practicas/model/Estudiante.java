package cl.developermonse.practicas.model;

import jakarta.persistence.*;
import org.hibernate.envers.Audited;

@Entity
@Audited
public class Estudiante extends Persona {
  @Column(nullable = false, length = 120)
  private String carrera;

  @Column(length = 30)
  private String telefono;

  public Estudiante() {}

  public String getTelefono() {
    return telefono;
  }

  public void setTelefono(String value) {
    this.telefono = value;
  }

  public String getCarrera() {
    return carrera;
  }

  public void setCarrera(String value) {
    this.carrera = value;
  }
}
