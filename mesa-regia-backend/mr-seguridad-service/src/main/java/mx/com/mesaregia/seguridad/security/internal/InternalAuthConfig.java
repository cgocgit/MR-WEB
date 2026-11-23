package mx.com.mesaregia.seguridad.security.internal;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.*;
import java.util.Set;

@Configuration
public class InternalAuthConfig {
  @Bean
  InternalServiceAuthenticationFilter internalServiceAuthenticationFilter(InternalJwtService jwt) {
    return new InternalServiceAuthenticationFilter(jwt, Set.of("mr-cotizaciones-service", "mr-logistica-service",
        "mr-ordenes-service", "mr-pagos-service", "mr-reportes-service"));
  }
  // Solo participa en la cadena de Spring Security: evita doble registro como Servlet Filter.
  @Bean
  FilterRegistrationBean<InternalServiceAuthenticationFilter> internalFilterRegistration(
      InternalServiceAuthenticationFilter filter) {
    var registration = new FilterRegistrationBean<>(filter);
    registration.setEnabled(false);
    return registration;
  }
}
