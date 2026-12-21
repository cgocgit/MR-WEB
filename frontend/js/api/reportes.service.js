const REPORTES_MOCK = [
  {
    clave: 'RPT-001',
    nombre: 'Ventas por periodo',
    tipo: 'VENTAS',
    periodo: '2026-09',
    responsable: 'Dirección',
    estado: 'PRELIMINAR',
    registros: 18,
    monto: 285000,
    ultimaActualizacion: '2026-09-18 10:30'
  },
  {
    clave: 'RPT-002',
    nombre: 'Órdenes por estado',
    tipo: 'ORDENES',
    periodo: '2026-09',
    responsable: 'Supervisor',
    estado: 'LISTO',
    registros: 12,
    monto: 0,
    ultimaActualizacion: '2026-09-18 10:35'
  },
  {
    clave: 'RPT-003',
    nombre: 'Pagos registrados',
    tipo: 'PAGOS',
    periodo: '2026-09',
    responsable: 'Administrativo',
    estado: 'PRELIMINAR',
    registros: 9,
    monto: 126500,
    ultimaActualizacion: '2026-09-18 09:50'
  },
  {
    clave: 'RPT-004',
    nombre: 'Seguimiento logístico',
    tipo: 'LOGISTICA',
    periodo: '2026-09',
    responsable: 'Supervisor',
    estado: 'PENDIENTE',
    registros: 7,
    monto: 0,
    ultimaActualizacion: '2026-09-17 18:20'
  },
  {
    clave: 'RPT-005',
    nombre: 'Disponibilidad de inventario',
    tipo: 'INVENTARIO',
    periodo: '2026-09',
    responsable: 'Inventario',
    estado: 'LISTO',
    registros: 15,
    monto: 0,
    ultimaActualizacion: '2026-09-18 08:10'
  }
];

function filtrar(items, filtros = {}) {
  return items.filter(item => {
    const coincideTipo = filtros.tipo === 'TODOS' || !filtros.tipo
      ? true
      : item.tipo === filtros.tipo;

    const coincidePeriodo = !filtros.periodo
      ? true
      : item.periodo === filtros.periodo;

    const coincideEstado = filtros.estado === 'TODOS' || !filtros.estado
      ? true
      : item.estado === filtros.estado;

    return coincideTipo && coincidePeriodo && coincideEstado;
  });
}

function construirResumen(items) {
  const preliminares = items.filter(item => item.estado === 'PRELIMINAR').length;
  const totalRegistros = items.reduce((acc, item) => acc + Number(item.registros || 0), 0);
  const montoTotal = items.reduce((acc, item) => acc + Number(item.monto || 0), 0);
  const ultimaActualizacion = items.length
    ? items.map(item => item.ultimaActualizacion).sort().reverse()[0]
    : '--';

  return {
    totalReportes: items.length,
    preliminares,
    totalRegistros,
    montoTotal,
    ultimaActualizacion,
    estadoGeneral: items.length ? 'Consulta preliminar' : 'Sin resultados'
  };
}

export async function obtenerReportePreliminar(filtros = {}) {
  const items = filtrar(REPORTES_MOCK, filtros);

  return Promise.resolve({
    resumen: construirResumen(items),
    items
  });
}

export async function ventasPeriodo(desde, hasta) {
  const items = REPORTES_MOCK.filter(item => item.tipo === 'VENTAS');

  return Promise.resolve(
    items.map(item => ({
      periodo: item.periodo,
      total: item.monto,
      desde: desde || null,
      hasta: hasta || null
    }))
  );
}