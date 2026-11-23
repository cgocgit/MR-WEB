package mx.com.mesaregia.seguridad.security;

import java.util.Arrays;
import java.util.List;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import mx.com.mesaregia.seguridad.security.internal.InternalServiceAuthenticationFilter;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.security.oauth2.server.resource.authentication.*;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.*;
import com.nimbusds.jose.jwk.source.ImmutableSecret;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {
  private static final String ISSUER = "mesa-regia-seguridad";
  private static final String AUDIENCE = "mesa-regia-web";

  // La cadena interna conserva los JWT de servicio existentes.
  @Bean
  @Order(1)
  SecurityFilterChain internalChain(HttpSecurity http,
      ObjectProvider<InternalServiceAuthenticationFilter> provider) throws Exception {
    http.securityMatcher("/internal/**")
        .csrf(c -> c.disable())
        .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
    var internal = provider.getIfAvailable();
    if (internal != null) {
      http.addFilterBefore(internal, UsernamePasswordAuthenticationFilter.class);
    }
    http.authorizeHttpRequests(a -> a.anyRequest().authenticated());
    return http.build();
  }

  // La cadena web valida JWT de usuario independientes de los JWT de servicio.
  @Bean
  @Order(2)
  SecurityFilterChain securityFilterChain(HttpSecurity http, @Qualifier("corsConfigurationSource") CorsConfigurationSource cors) throws Exception {
    http.cors(c -> c.configurationSource(cors))
        .csrf(c -> c.disable())
        .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
    http.authorizeHttpRequests(a -> a
        .requestMatchers(HttpMethod.POST, "/api/v1/auth/login").permitAll()
        .requestMatchers("/actuator/health", "/actuator/info", "/v3/api-docs/**",
            "/swagger-ui/**", "/swagger-ui.html").permitAll()
        .anyRequest().authenticated());
    JwtGrantedAuthoritiesConverter granted = new JwtGrantedAuthoritiesConverter();
    granted.setAuthoritiesClaimName("permissions");
    granted.setAuthorityPrefix("");
    JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
    converter.setJwtGrantedAuthoritiesConverter(granted);
    http.oauth2ResourceServer(o -> o.jwt(j -> j.jwtAuthenticationConverter(converter)));
    return http.build();
  }

  @Bean
  PasswordEncoder passwordEncoder() {
    return new BCryptPasswordEncoder(12);
  }

  @Bean
  SecretKey userJwtSecret(@Value("${MR_AUTH_JWT_SECRET:}") String secretBase64) {
    if (secretBase64 == null || secretBase64.isBlank()) {
      throw new IllegalStateException("Falta MR_AUTH_JWT_SECRET (32 bytes aleatorios en Base64)");
    }
    byte[] key;
    try {
      key = java.util.Base64.getDecoder().decode(secretBase64);
    } catch (IllegalArgumentException ex) {
      throw new IllegalStateException("MR_AUTH_JWT_SECRET debe ser Base64", ex);
    }
    if (key.length < 32) {
      throw new IllegalStateException("MR_AUTH_JWT_SECRET debe contener al menos 32 bytes");
    }
    return new SecretKeySpec(key, "HmacSHA256");
  }

  @Bean
  JwtEncoder jwtEncoder(SecretKey userJwtSecret) {
    return new NimbusJwtEncoder(new ImmutableSecret<>(userJwtSecret));
  }

  @Bean
  JwtDecoder jwtDecoder(SecretKey userJwtSecret) {
    NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(userJwtSecret)
        .macAlgorithm(MacAlgorithm.HS256).build();
    OAuth2TokenValidator<Jwt> validAudience = jwt -> jwt.getAudience().contains(AUDIENCE)
        ? OAuth2TokenValidatorResult.success()
        : OAuth2TokenValidatorResult.failure(
            new OAuth2Error("invalid_token", "Audiencia incorrecta", null));
    decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
        JwtValidators.createDefaultWithIssuer(ISSUER), validAudience));
    return decoder;
  }

  @Bean
  CorsConfigurationSource corsConfigurationSource(
      @Value("${MR_AUTH_ALLOWED_ORIGINS:http://127.0.0.1:5500,http://localhost:5500}")
      String allowedOrigins) {
    CorsConfiguration config = new CorsConfiguration();
    config.setAllowedOrigins(Arrays.stream(allowedOrigins.split(","))
        .map(String::trim).filter(s -> !s.isEmpty()).toList());
    config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
    config.setAllowedHeaders(List.of("Content-Type", "Authorization"));
    config.setAllowCredentials(false);
    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/**", config);
    return source;
  }
}
