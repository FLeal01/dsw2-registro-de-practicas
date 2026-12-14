package cl.developermonse.practicas.config;

import org.hibernate.envers.RevisionListener;
import org.springframework.security.core.context.SecurityContextHolder;

public class RevisionActor implements RevisionListener {
  @Override
  public void newRevision(Object revision) {
    var auth = SecurityContextHolder.getContext().getAuthentication();
    ((Revision) revision).setActor(auth == null ? "sistema" : auth.getName());
  }
}
