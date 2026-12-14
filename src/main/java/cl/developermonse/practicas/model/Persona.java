package cl.developermonse.practicas.model;

import jakarta.persistence.*;
import org.hibernate.envers.Audited;

@Inheritance(strategy = InheritanceType.JOINED)
@Entity
@Audited
public abstract class Persona {
  @Version
  @Column(nullable = false, columnDefinition = "bigint default 0")
  private Long version;

  public Long getVersion() {
    return version;
  }

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  public Long getId() {
    return id;
  }

  @Column(nullable = false, length = 120)
  private String nombre;

  @Column(nullable = false, length = 180)
  private String correo;

  public Persona() {}

  public String getNombre() {
    return nombre;
  }

  public void setNombre(String value) {
    this.nombre = value;
  }

  public String getCorreo() {
    return correo;
  }

  public void setCorreo(String value) {
    this.correo = value;
  }
}
