package mx.com.mesaregia.clientes.security;

import java.util.Arrays;
import java.util.List;
import java.util.Base64;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import mx.com.mesaregia.clientes.security.internal.InternalServiceAuthenticationFilter;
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
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {
  private static final String ISSUER = "mesa-regia-seguridad";
  private static final String AUDIENCE = "mesa-regia-web";

  // Conserva la autenticación original entre microservicios.
  @Bean
  @Order(1)
  SecurityFilterChain internalChain(HttpSecurity http,
      ObjectProvider<InternalServiceAuthenticationFilter> provider) throws Exception {
    http.securityMatcher("/internal/**")
        .csrf(csrf -> csrf.disable())
        .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
    var internal = provider.getIfAvailable();
    if (internal != null) {
      http.addFilterBefore(internal, UsernamePasswordAuthenticationFilter.class);
    }
    http.authorizeHttpRequests(a -> a.anyRequest().authenticated());
    return http.build();
  }

  // Autenticación de usuarios del frontend (JWT emitido por MS Seguridad).
  @Bean
  @Order(2)
  SecurityFilterChain securityFilterChain(HttpSecurity http,
      @Qualifier("corsConfigurationSource") CorsConfigurationSource cors) throws Exception {
    http.cors(c -> c.configurationSource(cors))
        .csrf(csrf -> csrf.disable())
        .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS));
    http.authorizeHttpRequests(a -> a
        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
        .requestMatchers("/actuator/health", "/actuator/info", "/v3/api-docs/**",
            "/swagger-ui/**", "/swagger-ui.html").permitAll()
        .anyRequest().authenticated());

    JwtGrantedAuthoritiesConverter granted = new JwtGrantedAuthoritiesConverter();
    granted.setAuthoritiesClaimName("permissions");
    granted.setAuthorityPrefix("");
    JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
    converter.setJwtGrantedAuthoritiesConverter(granted);
    http.oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(converter)));
    return http.build();
  }

  @Bean
  SecretKey userJwtSecret(@Value("${MR_AUTH_JWT_SECRET:}") String secretBase64) {
    if (secretBase64 == null || secretBase64.isBlank()) {
      throw new IllegalStateException("Falta MR_AUTH_JWT_SECRET para validar JWT de usuarios");
    }
    byte[] key;
    try {
      key = Base64.getDecoder().decode(secretBase64);
    } catch (IllegalArgumentException ex) {
      throw new IllegalStateException("MR_AUTH_JWT_SECRET debe estar codificada en Base64", ex);
    }
    if (key.length < 32) {
      throw new IllegalStateException("MR_AUTH_JWT_SECRET debe tener al menos 32 bytes");
    }
    return new SecretKeySpec(key, "HmacSHA256");
  }

  @Bean
  JwtDecoder jwtDecoder(SecretKey userJwtSecret) {
    NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(userJwtSecret)
        .macAlgorithm(MacAlgorithm.HS256).build();
    OAuth2TokenValidator<Jwt> audience = jwt -> jwt.getAudience().contains(AUDIENCE)
        ? OAuth2TokenValidatorResult.success()
        : OAuth2TokenValidatorResult.failure(
            new OAuth2Error("invalid_token", "Audiencia de JWT incorrecta", null));
    decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
        JwtValidators.createDefaultWithIssuer(ISSUER), audience));
    return decoder;
  }

  @Bean
  CorsConfigurationSource corsConfigurationSource(
      @Value("${MR_CLIENTES_ALLOWED_ORIGINS:http://127.0.0.1:5500,http://localhost:5500}")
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
