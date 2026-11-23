package mx.com.mesaregia.seguridad.api.response;

import java.util.List;

public record LoginResponse(
    UserInfo user,
    String token,
    List<String> permissions,
    long expiresIn) {

  public record UserInfo(Long id, String username, String name, List<String> roles) {
  }
}
