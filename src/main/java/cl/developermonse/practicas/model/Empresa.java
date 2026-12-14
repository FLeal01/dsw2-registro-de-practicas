package cl.developermonse.practicas.model;

import jakarta.persistence.*;
import org.hibernate.envers.Audited;

@Entity
@Audited
public class Empresa {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  public Long getId() {
    return id;
  }

  @Column(nullable = false, length = 150)
  private String nombre;

  @Column(nullable = false, length = 250)
  private String direccion;

  @Column(nullable = false, length = 30)
  private String telefono;

  // Columnas nuevas: se dejan nulas en la base para no romper empresas ya registradas;
  // el formulario las exige en cada alta o edición.
  @Column(length = 180)
  private String correo;

  @Column(length = 120)
  private String rubro;

  public Empresa() {}

  public String getNombre() {
    return nombre;
  }

  public void setNombre(String value) {
    this.nombre = value;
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

  public String getCorreo() {
    return correo;
  }

  public void setCorreo(String value) {
    this.correo = value;
  }

  public String getRubro() {
    return rubro;
  }

  public void setRubro(String value) {
    this.rubro = value;
  }
}
