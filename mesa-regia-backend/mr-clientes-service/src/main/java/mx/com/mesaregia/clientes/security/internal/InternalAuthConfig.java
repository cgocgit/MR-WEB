package mx.com.mesaregia.clientes.security.internal;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.*;
import java.util.Set;

@Configuration
public class InternalAuthConfig {
  @Bean
  InternalServiceAuthenticationFilter internalServiceAuthenticationFilter(InternalJwtService jwt) {
    return new InternalServiceAuthenticationFilter(jwt, Set.of("mr-cotizaciones-service", "mr-reportes-service"));
  }

  // Evita registrar el filtro interno como filtro servlet global en las rutas del frontend.
  @Bean
  FilterRegistrationBean<InternalServiceAuthenticationFilter> internalFilterRegistration(
      InternalServiceAuthenticationFilter filter) {
    FilterRegistrationBean<InternalServiceAuthenticationFilter> bean = new FilterRegistrationBean<>(filter);
    bean.setEnabled(false);
    return bean;
  }
}
