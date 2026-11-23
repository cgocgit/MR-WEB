package mx.com.mesaregia.seguridad.application.service;

import lombok.RequiredArgsConstructor;
import mx.com.mesaregia.seguridad.domain.entity.EventoAuditoria;
import mx.com.mesaregia.seguridad.domain.enums.ResultadoAuditoria;
import mx.com.mesaregia.seguridad.repository.EventoAuditoriaRepository;
import mx.com.mesaregia.seguridad.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthAuditService {
  private final EventoAuditoriaRepository eventos;
  private final UsuarioRepository usuarios;

  // Transacción independiente: un rechazo no debe deshacer el evento de auditoría.
  @Transactional(propagation = Propagation.REQUIRES_NEW)
  public void registrar(Long idUsuario, String identificador, boolean exito) {
    EventoAuditoria evento = new EventoAuditoria();
    evento.setModulo("Seguridad");
    evento.setAccion("Inicio de sesión");
    evento.setTipoRecurso("Usuario");
    evento.setIdentificadorRecurso(identificador);
    evento.setResultado(exito ? ResultadoAuditoria.EXITOSO : ResultadoAuditoria.RECHAZADO);
    evento.setDetalle(exito ? "Acceso aceptado" : "Acceso rechazado");
    if (idUsuario != null) {
      usuarios.findById(idUsuario).ifPresent(evento::setUsuario);
    }
    eventos.save(evento);
  }
}
