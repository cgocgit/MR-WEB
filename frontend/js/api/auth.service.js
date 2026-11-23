import { SEGURIDAD_API } from '../config.js';

export async function login(username, password) {
  const response = await fetch(`${SEGURIDAD_API}/api/v1/auth/login`, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({ username, password })
  });
  if (!response.ok) {
    if (response.status === 401) throw new Error('Usuario o contraseña incorrectos');
    throw new Error(`No fue posible autenticar (HTTP ${response.status})`);
  }
  const session = await response.json();
  if (!session?.token || !session?.user || !Array.isArray(session.permissions)) {
    throw new Error('El servidor devolvió una sesión inválida');
  }
  // Solo para ambiente local/piloto; para producción usar sesión protegida contra XSS.
  if (!Number.isFinite(session.expiresIn) || session.expiresIn <= 0) {
    throw new Error('La sesión no contiene una vigencia válida');
  }
  session.expiresAt = Date.now() + session.expiresIn * 1000;
  localStorage.setItem('mr_session', JSON.stringify(session));
  return session;
}

export function logout() {
  localStorage.removeItem('mr_session');
}
