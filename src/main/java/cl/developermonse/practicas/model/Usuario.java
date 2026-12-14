package cl.developermonse.practicas.model;

import jakarta.persistence.*;

@Entity
public class Usuario {
  @Id
  @Column(length = 80)
  private String nombre;

  @Column(nullable = false)
  private String passwordHash;

  @Column(nullable = false, length = 20)
  private String rol;

  @OneToOne(optional = false)
  private Persona persona;

  /** Indica que la cuenta usa una contraseña inicial y debe cambiarla al ingresar. */
  @Column(nullable = false, columnDefinition = "boolean default false")
  private boolean debeCambiarClave;

  public Usuario() {}

  public Usuario(String nombre, String hash, String rol, Persona persona) {
    this.nombre = nombre;
    this.passwordHash = hash;
    this.rol = rol;
    this.persona = persona;
  }

  public String getNombre() {
    return nombre;
  }

  public String getPasswordHash() {
    return passwordHash;
  }

  public String getRol() {
    return rol;
  }

  public Persona getPersona() {
    return persona;
  }

  public void setPasswordHash(String hash) {
    this.passwordHash = hash;
  }

  public boolean isDebeCambiarClave() {
    return debeCambiarClave;
  }

  public void setDebeCambiarClave(boolean value) {
    this.debeCambiarClave = value;
  }
}
