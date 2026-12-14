package cl.developermonse.practicas.service;

import java.time.Duration;
import java.util.UUID;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

/** Conexión NoSQL independiente de las transacciones del dominio relacional. */
@Service
public class ConexionDocumentalService {
  private final StringRedisTemplate redis;

  public ConexionDocumentalService(StringRedisTemplate redis) {
    this.redis = redis;
  }

  public boolean comprobar() {
    String key = "u3:comprobacion:" + UUID.randomUUID();
    String value = "prueba-tecnica-sin-datos-personales";
    try {
      redis.opsForValue().set(key, value, Duration.ofSeconds(60));
      return value.equals(redis.opsForValue().get(key));
    } finally {
      redis.delete(key);
    }
  }
}
