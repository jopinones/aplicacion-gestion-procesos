package cl.supereduc.evaluacion.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.filter.CorsFilter;

import java.util.List;

/**
 * Configuración de CORS para Angular (localhost:4200) en desarrollo local.
 *
 * Usa CorsFilter a nivel de Servlet para interceptar TODAS las peticiones,
 * incluyendo las preflight (OPTIONS) que Angular envía antes de POST/PUT.
 * Esto evita el error "Http failure response status: 0 Unknown Error".
 */
@Configuration
public class CorsConfig {

    @Bean
    public CorsFilter corsFilter() {
        CorsConfiguration config = new CorsConfiguration();

        // Permitir cualquier origen localhost (cubre 4200, 4201, etc.)
        config.addAllowedOriginPattern("http://localhost:*");
        config.addAllowedOriginPattern("http://127.0.0.1:*");

        // Headers permitidos (incluye Content-Type y Authorization)
        config.setAllowedHeaders(List.of("*"));

        // Métodos HTTP permitidos (OPTIONS es clave para preflight)
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS", "HEAD"));

        // Permitir cookies / credentials
        config.setAllowCredentials(true);

        // Cache del preflight por 1 hora
        config.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        // Aplica a TODOS los endpoints, no solo /api/**
        source.registerCorsConfiguration("/**", config);
        return new CorsFilter(source);
    }
}
