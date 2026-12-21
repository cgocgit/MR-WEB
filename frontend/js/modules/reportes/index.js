import {
  obtenerReportePreliminar
} from '../../api/reportes.service.js';

import {
  showNotification
} from '../../components/notification.js';

const estado = {
  tipo: 'TODOS',
  periodo: '',
  estado: 'TODOS'
};

function el(id) {
  return document.getElementById(id);
}

function formatCurrency(value) {
  return new Intl.NumberFormat('es-MX', {
    style: 'currency',
    currency: 'MXN'
  }).format(Number(value || 0));
}

function valor(inputId, fallback = '') {
  return el(inputId)?.value ?? fallback;
}

function texto(id, value) {
  const node = el(id);
  if (node) {
    node.textContent = value;
  }
}

function actualizarEstado(mensaje) {
  texto('reportesEstado', mensaje);
}

function renderIndicadores(resumen) {
  texto('indicadorTotalReportes', String(resumen.totalReportes ?? 0));
  texto('indicadorPreliminares', String(resumen.preliminares ?? 0));
  texto('indicadorRegistros', String(resumen.totalRegistros ?? 0));
  texto('indicadorMonto', formatCurrency(resumen.montoTotal ?? 0));
  texto(
    'reportesUltimaActualizacion',
    `Última actualización: ${resumen.ultimaActualizacion || '--'}`
  );
  texto('reportesEstadoGeneral', resumen.estadoGeneral || 'Sin consulta');
}

function renderTabla(items) {
  const body = el('reportesTablaBody');
  if (!body) return;

  if (!items.length) {
    body.innerHTML = `
      <tr>
        <td colspan="8">No se encontraron reportes con los filtros seleccionados.</td>
      </tr>
    `;
    return;
  }

  body.innerHTML = items.map(item => `
    <tr>
      <td>${item.clave}</td>
      <td>${item.nombre}</td>
      <td>${item.tipo}</td>
      <td>${item.periodo}</td>
      <td>${item.responsable}</td>
      <td>${item.estado}</td>
      <td>${item.registros}</td>
      <td>${formatCurrency(item.monto)}</td>
    </tr>
  `).join('');
}

async function consultar() {
  estado.tipo = valor('reporteTipo', 'TODOS');
  estado.periodo = valor('reportePeriodo', '');
  estado.estado = valor('reporteEstado', 'TODOS');

  actualizarEstado('Consultando reportes preliminares...');

  try {
    const respuesta = await obtenerReportePreliminar(estado);
    renderIndicadores(respuesta.resumen);
    renderTabla(respuesta.items);
    actualizarEstado(`${respuesta.items.length} reporte(s) encontrado(s).`);
  } catch (error) {
    console.error('No fue posible consultar los reportes.', error);
    actualizarEstado('No fue posible consultar los reportes.');
    showNotification(
      'No fue posible consultar los reportes.',
      { type: 'error' }
    );
  }
}

function limpiar() {
  estado.tipo = 'TODOS';
  estado.periodo = '';
  estado.estado = 'TODOS';

  el('reporteTipo').value = 'TODOS';
  el('reportePeriodo').value = '';
  el('reporteEstado').value = 'TODOS';

  consultar();
}

function bindEvents() {
  el('reportesFiltrosForm')?.addEventListener('submit', event => {
    event.preventDefault();
    consultar();
  });

  el('btnReportesActualizar')?.addEventListener('click', consultar);
  el('btnReportesConsultar')?.addEventListener('click', consultar);
  el('btnReportesLimpiar')?.addEventListener('click', limpiar);

  el('btnReportesExportarPdf')?.addEventListener('click', () => {
    showNotification(
      'La exportación a PDF permanece pendiente en esta versión.',
      { type: 'info', timeout: 4000 }
    );
  });

  el('btnReportesExportarExcel')?.addEventListener('click', () => {
    showNotification(
      'La exportación a Excel permanece pendiente en esta versión.',
      { type: 'info', timeout: 4000 }
    );
  });
}

export function init() {
  bindEvents();
  consultar();
}

export default {
  init
};