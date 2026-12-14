package cl.developermonse.practicas.config;

import cl.developermonse.practicas.repository.UsuarioRepository;
import org.springframework.context.annotation.*;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.core.userdetails.*;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class Seguridad {
  @Bean
  PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder();
  }

  @Bean
  UserDetailsService usuarios(UsuarioRepository repo) {
    return name -> {
      var u =
          repo.findById(name)
              .orElseThrow(() -> new UsernameNotFoundException("Cuenta inexistente"));
      return User.withUsername(u.getNombre())
          .password(u.getPasswordHash())
          .roles(u.getRol())
          .build();
    };
  }

  @Bean
  SecurityFilterChain filtros(HttpSecurity http) throws Exception {
    return http.authorizeHttpRequests(
            r ->
                r.requestMatchers("/css/**", "/js/**", "/vendor/**", "/login", "/error")
                    .permitAll()
                    .requestMatchers(
                        "/historial/**", "/diagnostico/**", "/estudiantes/**", "/profesores/**")
                    .hasRole("PROFESOR")
                    .anyRequest()
                    .authenticated())
        .formLogin(f -> f.loginPage("/login").defaultSuccessUrl("/practicas", true).permitAll())
        .logout(l -> l.logoutSuccessUrl("/login?logout"))
        .build();
  }
}
