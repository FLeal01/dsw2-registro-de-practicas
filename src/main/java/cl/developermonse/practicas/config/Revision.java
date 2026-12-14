package cl.developermonse.practicas.config;

import jakarta.persistence.Entity;
import org.hibernate.envers.*;

@Entity
@RevisionEntity(RevisionActor.class)
public class Revision extends DefaultRevisionEntity {
  private String actor;

  public String getActor() {
    return actor;
  }

  public void setActor(String actor) {
    this.actor = actor;
  }
}
