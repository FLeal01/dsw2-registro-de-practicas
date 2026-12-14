package cl.developermonse.practicas.config;

import cl.developermonse.practicas.service.CuentaService;
import jakarta.servlet.http.*;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.HandlerInterceptor;
import org.springframework.web.servlet.config.annotation.*;

/**
 * Mientras la cuenta conserve la contraseña inicial, cualquier página redirige al formulario de
 * cambio. Así el primer ingreso obliga a definir una contraseña personal.
 */
@Configuration
public class ClaveObligatoria implements WebMvcConfigurer {
  private final CuentaService cuentas;

  public ClaveObligatoria(CuentaService cuentas) {
    this.cuentas = cuentas;
  }

  @Override
  public void addInterceptors(InterceptorRegistry registry) {
    registry
        .addInterceptor(
            new HandlerInterceptor() {
              @Override
              public boolean preHandle(
                  HttpServletRequest request, HttpServletResponse response, Object handler)
                  throws Exception {
                var principal = request.getUserPrincipal();
                if (principal == null || !cuentas.debeCambiarClave(principal.getName()))
                  return true;
                response.sendRedirect(request.getContextPath() + "/cuenta/clave");
                return false;
              }
            })
        .excludePathPatterns(
            "/cuenta/clave", "/login", "/logout", "/error", "/css/**", "/js/**", "/vendor/**");
  }
}
