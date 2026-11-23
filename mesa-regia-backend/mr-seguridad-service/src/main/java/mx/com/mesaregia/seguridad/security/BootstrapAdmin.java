package mx.com.mesaregia.seguridad.security;

import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import mx.com.mesaregia.seguridad.domain.entity.Usuario;
import mx.com.mesaregia.seguridad.repository.RolRepository;
import mx.com.mesaregia.seguridad.repository.UsuarioRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Crea o habilita UNA SOLA VEZ un usuario administrador de prueba en entorno local. */
@Component
@Profile("local")
@RequiredArgsConstructor
public class BootstrapAdmin implements ApplicationRunner {
  private final UsuarioRepository usuarios;
  private final RolRepository roles;
  private final PasswordEncoder encoder;

  @Override
  @Transactional
  public void run(ApplicationArguments args) {
    String identificador = System.getenv("MR_BOOTSTRAP_ADMIN_USER");
    String password = System.getenv("MR_BOOTSTRAP_ADMIN_PASSWORD");
    if ((identificador == null || identificador.isBlank())
        && (password == null || password.isBlank())) return;
    if (identificador == null || identificador.isBlank() || password == null
        || !esRobusta(password)) {
      throw new IllegalStateException(
          "Bootstrap requiere usuario y contraseña de al menos 12 caracteres, mayúscula, "
              + "minúscula, número y símbolo (máximo 72 bytes UTF-8)");
    }
    identificador = identificador.trim();
    Usuario usuario = usuarios.findByIdentificador(identificador).orElse(null);
    if (usuario != null && usuario.getPasswordHash() != null) {
      // Nunca restablecer automáticamente una contraseña previamente configurada.
      return;
    }
    var rolAdmin = roles.findByCodigo("ADMIN")
        .orElseThrow(() -> new IllegalStateException("No existe el rol ADMIN en mr_seguridad"));
    if (usuario != null && !"ADMIN".equals(usuario.getRol().getCodigo())) {
      throw new IllegalStateException("El usuario existente no pertenece a ADMIN");
    }
    if (usuario == null) {
      usuario = new Usuario();
      usuario.setIdentificador(identificador);
      usuario.setNombre("Administrador de pruebas");
      usuario.setRol(rolAdmin);
    }
    usuario.setActivo(true);
    usuario.setPasswordHash(encoder.encode(password));
    usuarios.save(usuario);
  }

  private static boolean esRobusta(String pass) {
    if (pass.length() < 12 || pass.getBytes(StandardCharsets.UTF_8).length > 72) return false;
    return pass.chars().anyMatch(Character::isUpperCase)
        && pass.chars().anyMatch(Character::isLowerCase)
        && pass.chars().anyMatch(Character::isDigit)
        && pass.chars().anyMatch(c -> !Character.isLetterOrDigit(c));
  }
}
