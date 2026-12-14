package cl.developermonse.practicas.model;

import jakarta.persistence.*;
import org.hibernate.envers.Audited;

@Entity
@Audited
public class JefeDirecto {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  public Long getId() {
    return id;
  }

  @Column(nullable = false, length = 120)
  private String nombre;

  @Column(nullable = false, length = 180)
  private String contacto;

  @ManyToOne(optional = false)
  private Empresa empresa;

  public JefeDirecto() {}

  public String getNombre() {
    return nombre;
  }

  public void setNombre(String value) {
    this.nombre = value;
  }

  public String getContacto() {
    return contacto;
  }

  public void setContacto(String value) {
    this.contacto = value;
  }

  public Empresa getEmpresa() {
    return empresa;
  }

  public void setEmpresa(Empresa value) {
    this.empresa = value;
  }
}
