-- Ejecutar como usuario MariaDB con acceso de lectura a mr_seguridad.
SELECT r.codigo AS rol, p.codigo AS permiso
FROM mr_seguridad.rol r
JOIN mr_seguridad.rol_permiso_alcance rpa ON rpa.id_rol = r.id_rol
JOIN mr_seguridad.permiso p ON p.id_permiso = rpa.id_permiso
WHERE r.codigo IN ('SUPERVISOR','USER')
  AND p.codigo LIKE 'clientes.%'
  AND r.activo = 1 AND rpa.activo = 1 AND p.activo = 1
ORDER BY r.codigo, p.codigo;

SELECT u.identificador, u.activo, r.codigo AS rol,
       (u.password_hash IS NOT NULL) AS tiene_password_hash
FROM mr_seguridad.usuario u
JOIN mr_seguridad.rol r ON r.id_rol = u.id_rol
WHERE u.identificador IN ('cp016_supervisor','cp016_ventas');
