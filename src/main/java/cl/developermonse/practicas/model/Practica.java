package cl.developermonse.practicas.model;

import jakarta.persistence.*;
import java.time.LocalDate;
import org.hibernate.envers.Audited;

@Table(
    indexes = {
      @Index(name = "idx_practica_estudiante", columnList = "estudiante_id"),
      @Index(name = "idx_practica_profesor", columnList = "profesor_id")
    })
@Entity
@org.hibernate.annotations.Check(constraints = "termino >= inicio")
@Audited
public class Practica {
  @Column(nullable = false)
  private java.time.Instant actualizado;

  public java.time.Instant getActualizado() {
    return actualizado;
  }

  public void setActualizado(java.time.Instant value) {
    actualizado = value;
  }

  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  public Long getId() {
    return id;
  }

  @ManyToOne(optional = false)
  private Estudiante estudiante;

  @ManyToOne(optional = false)
  private Profesor profesor;

  @ManyToOne(optional = false)
  private Empresa empresa;

  @ManyToOne(optional = false)
  private JefeDirecto jefe;

  @Column(nullable = false)
  private LocalDate inicio;

  @Column(nullable = false)
  private LocalDate termino;

  @Column(nullable = false, length = 2000)
  private String actividades;

  @Version private Long version;

  public Practica() {}

  public Estudiante getEstudiante() {
    return estudiante;
  }

  public void setEstudiante(Estudiante value) {
    this.estudiante = value;
  }

  public Profesor getProfesor() {
    return profesor;
  }

  public void setProfesor(Profesor value) {
    this.profesor = value;
  }

  public Empresa getEmpresa() {
    return empresa;
  }

  public void setEmpresa(Empresa value) {
    this.empresa = value;
  }

  public JefeDirecto getJefe() {
    return jefe;
  }

  public void setJefe(JefeDirecto value) {
    this.jefe = value;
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
}
