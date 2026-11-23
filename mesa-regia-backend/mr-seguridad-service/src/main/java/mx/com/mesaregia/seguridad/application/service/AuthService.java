package mx.com.mesaregia.seguridad.application.service;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import mx.com.mesaregia.seguridad.api.request.LoginRequest;
import mx.com.mesaregia.seguridad.api.response.LoginResponse;
import mx.com.mesaregia.seguridad.domain.entity.RolPermisoAlcance;
import mx.com.mesaregia.seguridad.domain.entity.Usuario;
import mx.com.mesaregia.seguridad.repository.RolPermisoAlcanceRepository;
import mx.com.mesaregia.seguridad.repository.UsuarioRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class AuthService {
  private static final String ISSUER = "mesa-regia-seguridad";
  private static final String AUDIENCE = "mesa-regia-web";
  private static final long EXPIRES_IN_SECONDS = 1800;
  // Hace una verificación BCrypt también para usuarios inexistentes.
  private static final String DUMMY_HASH =
      new BCryptPasswordEncoder(12).encode(UUID.randomUUID().toString());

  private final UsuarioRepository usuarios;
  private final RolPermisoAlcanceRepository rolPermisos;
  private final PasswordEncoder passwords;
  private final JwtEncoder jwtEncoder;
  private final AuthAuditService auditoria;

  @Transactional
  public LoginResponse login(LoginRequest request) {
    String identificador = request.username().trim();
    Usuario usuario = usuarios.findByIdentificador(identificador).orElse(null);
    String hash = usuario == null || usuario.getPasswordHash() == null
        ? DUMMY_HASH : usuario.getPasswordHash();
    boolean passwordValida = passwords.matches(request.password(), hash);
    if (usuario == null || !usuario.isActivo() || !usuario.getRol().isActivo()
        || usuario.getPasswordHash() == null || !passwordValida) {
      auditoria.registrar(usuario == null ? null : usuario.getId(), identificador, false);
      throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Credenciales inválidas");
    }

    List<String> permisos = rolPermisos
        .findByRolIdOrderByPermisoModuloAscPermisoCodigoAsc(usuario.getRol().getId())
        .stream()
        .filter(RolPermisoAlcance::isActivo)
        .filter(r -> r.getPermiso().isActivo())
        .map(r -> r.getPermiso().getCodigo())
        .distinct()
        .toList();

    Instant ahora = Instant.now();
    JwtClaimsSet claims = JwtClaimsSet.builder()
        .issuer(ISSUER)
        .audience(List.of(AUDIENCE))
        .subject(usuario.getIdentificador())
        .issuedAt(ahora)
        .expiresAt(ahora.plusSeconds(EXPIRES_IN_SECONDS))
        .claim("roles", List.of(usuario.getRol().getCodigo()))
        .claim("permissions", permisos)
        .build();
    String token = jwtEncoder.encode(
        JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims))
        .getTokenValue();

    usuario.setUltimoAccesoEn(LocalDateTime.now());
    usuarios.save(usuario);
    auditoria.registrar(usuario.getId(), identificador, true);
    var info = new LoginResponse.UserInfo(usuario.getId(), usuario.getIdentificador(),
        usuario.getNombre(), List.of(usuario.getRol().getCodigo()));
    return new LoginResponse(info, token, permisos, EXPIRES_IN_SECONDS);
  }
}
