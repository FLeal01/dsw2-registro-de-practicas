package cl.developermonse.practicas.model;

import jakarta.persistence.*;
import org.hibernate.envers.Audited;

@Entity
@Audited
public class Profesor extends Persona {
  public Profesor() {}
}
