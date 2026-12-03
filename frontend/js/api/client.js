import { getSession } from '../shared/auth-guard.js';

// Cliente HTTP compartido: siempre usa el JWT de usuario real de la fase 1.
export async function request(path, options = {}) {
  const session = getSession();
  if (!session) {
    const error = new Error('La sesión no está vigente. Inicia sesión nuevamente.');
    error.status = 401;
    throw error;
  }

  const headers = {
    'Content-Type': 'application/json',
    ...(options.headers || {}),
    Authorization: `Bearer ${session.token}`
  };
  let res;
  try {
    res = await fetch(path, { ...options, headers });
  } catch (cause) {
    const error = new Error('No fue posible conectar con el microservicio. Verifica que esté iniciado.');
    error.cause = cause;
    throw error;
  }
  const raw = await res.text();
  let payload = raw;
  if (raw && res.headers.get('content-type')?.includes('application/json')) {
    try { payload = JSON.parse(raw); } catch { /* respuesta inválida: se conserva raw */ }
  }
  if (!res.ok) {
    const error = new Error(
      (typeof payload === 'object' && payload?.message) ||
      `El servidor devolvió HTTP ${res.status}`
    );
    error.status = res.status;
    error.code = res.status === 409 ? 'VERSION_CONFLICT' :
      res.status === 403 ? 'FORBIDDEN' : res.status === 401 ? 'UNAUTHORIZED' : 'HTTP_ERROR';
    throw error;
  }
  return payload || null;
}
