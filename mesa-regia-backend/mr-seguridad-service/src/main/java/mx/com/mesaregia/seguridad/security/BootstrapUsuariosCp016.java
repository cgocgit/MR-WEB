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

/** Alta única de usuarios de prueba CP-016, usando los roles EXISTENTES en V1. */
@Component
@Profile("local")
@RequiredArgsConstructor
public class BootstrapUsuariosCp016 implements ApplicationRunner {
  private final UsuarioRepository usuarios;
  private final RolRepository roles;
  private final PasswordEncoder encoder;

  @Override
  @Transactional
  public void run(ApplicationArguments args) {
    String consulta = System.getenv("MR_CP016_PASSWORD_CONSULTA");
    String gestion = System.getenv("MR_CP016_PASSWORD_GESTION");
    if (sinValor(consulta) && sinValor(gestion)) return;
    if (!esRobusta(consulta) || !esRobusta(gestion)) {
      throw new IllegalStateException("CP-016 requiere DOS contraseñas robustas: "
          + "12 caracteres mínimos, mayúscula, minúscula, número y símbolo, máximo 72 bytes UTF-8");
    }
    crearSiNoExiste("cp016_supervisor", "QA Consulta CP-016", "SUPERVISOR", consulta);
    crearSiNoExiste("cp016_ventas", "QA Ventas CP-016", "USER", gestion);
  }

  private void crearSiNoExiste(String identificador, String nombre, String codigoRol, String password) {
    var rol = roles.findByCodigo(codigoRol)
        .orElseThrow(() -> new IllegalStateException("No existe el rol " + codigoRol));
    if (!rol.isActivo()) throw new IllegalStateException("Rol inactivo: " + codigoRol);
    Usuario usuario = usuarios.findByIdentificador(identificador).orElse(null);
    if (usuario != null) {
      if (!codigoRol.equals(usuario.getRol().getCodigo())) {
        throw new IllegalStateException("Cuenta existente con rol distinto: " + identificador);
      }
      if (usuario.getPasswordHash() != null) return; // No restablecer contraseñas existentes.
    } else {
      usuario = new Usuario();
      usuario.setIdentificador(identificador);
      usuario.setNombre(nombre);
      usuario.setRol(rol);
    }
    usuario.setActivo(true);
    usuario.setPasswordHash(encoder.encode(password));
    usuarios.save(usuario);
  }

  private static boolean sinValor(String s) { return s == null || s.isBlank(); }
  private static boolean esRobusta(String pass) {
    return pass != null && pass.length() >= 12
        && pass.getBytes(StandardCharsets.UTF_8).length <= 72
        && pass.chars().anyMatch(Character::isUpperCase)
        && pass.chars().anyMatch(Character::isLowerCase)
        && pass.chars().anyMatch(Character::isDigit)
        && pass.chars().anyMatch(c -> !Character.isLetterOrDigit(c));
  }
}
