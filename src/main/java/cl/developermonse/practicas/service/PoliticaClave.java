package cl.developermonse.practicas.service;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;

/**
 * Política de contraseñas del sistema. Se aplica a toda contraseña que una persona define dentro
 * de la aplicación: el cambio de contraseña y la contraseña inicial de un estudiante.
 *
 * <p>Reglas: al menos 8 caracteres (BCrypt solo procesa 72 bytes, por eso ese es el máximo) y al
 * menos una mayúscula, una minúscula, un número y un símbolo.
 */
public final class PoliticaClave {
  public static final int LARGO_MINIMO = 8;
  public static final int BYTES_MAXIMOS = 72;

  /** Texto de ayuda reutilizable en mensajes y vistas. */
  public static final String REQUISITOS =
      "Al menos 8 caracteres (máximo 72 bytes), con una mayúscula, una minúscula, un número y un"
          + " símbolo.";

  private PoliticaClave() {}

  /** Devuelve {@code null} si la contraseña cumple la política, o el motivo del rechazo. */
  public static String error(String clave) {
    if (clave == null || clave.length() < LARGO_MINIMO)
      return "La contraseña debe tener al menos " + LARGO_MINIMO + " caracteres.";
    if (clave.getBytes(StandardCharsets.UTF_8).length > BYTES_MAXIMOS)
      return "La contraseña no puede superar " + BYTES_MAXIMOS + " bytes.";
    boolean mayuscula = false, minuscula = false, numero = false, simbolo = false;
    for (char c : clave.toCharArray()) {
      if (Character.isUpperCase(c)) mayuscula = true;
      else if (Character.isLowerCase(c)) minuscula = true;
      else if (Character.isDigit(c)) numero = true;
      else if (!Character.isLetter(c) && !Character.isWhitespace(c)) simbolo = true;
    }
    var faltantes = new ArrayList<String>();
    if (!mayuscula) faltantes.add("una mayúscula");
    if (!minuscula) faltantes.add("una minúscula");
    if (!numero) faltantes.add("un número");
    if (!simbolo) faltantes.add("un símbolo");
    return faltantes.isEmpty()
        ? null
        : "La contraseña debe incluir al menos " + String.join(", ", faltantes) + ".";
  }
}
