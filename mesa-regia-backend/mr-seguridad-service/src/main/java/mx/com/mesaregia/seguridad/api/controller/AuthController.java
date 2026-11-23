package mx.com.mesaregia.seguridad.api.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import mx.com.mesaregia.seguridad.api.request.LoginRequest;
import mx.com.mesaregia.seguridad.api.response.LoginResponse;
import mx.com.mesaregia.seguridad.application.service.AuthService;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {
  private final AuthService auth;

  @PostMapping("/login")
  public ResponseEntity<LoginResponse> login(@Valid @RequestBody LoginRequest request) {
    return ResponseEntity.ok()
        .cacheControl(CacheControl.noStore())
        .body(auth.login(request));
  }
}
