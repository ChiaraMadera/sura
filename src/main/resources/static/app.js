// Descriptor de parcelas: pantalla de la demo (docs/diseno/07-interfaz.md).
// Sin frameworks: la parcela vive en `estado` y viaja a la API cuando hace falta.

const API = {
  analizar: 'api/planos/analizar',
  descripcion: 'api/descripciones',
  lotes: 'api/descripciones/lotes',
  word: 'api/descripciones/docx',
};

/** Diferencia hasta la que la superficie calculada "coincide" con la escrita (RN-09, V-02). */
const TOLERANCIA_SUPERFICIE_M2 = 1;

const $ = (id) => document.getElementById(id);

const estado = {
  analisis: null,
  indice: 0,
  /** Estado editable de cada lote detectado en el plano (HU-10). */
  lotes: [],
  /** Un lindero por lado del lote activo, en el orden de sus vértices. */
  linderos: [],
  textoGenerado: null,
};

/** Como en las descripciones del Estudio: punto decimal y sin separador de miles (1500.09). */
const metros = (valor) => Number(valor).toFixed(2);

/** "42Has 5475.55m2" o "604.55m2" si es menor a una hectárea, igual que la API (RN-06). */
function hectareas(metrosCuadrados) {
  const centesimos = Math.round(Number(metrosCuadrados) * 100);
  const has = Math.floor(centesimos / 1_000_000);
  const resto = ((centesimos - has * 1_000_000) / 100).toFixed(2);
  return has > 0 ? `${has}Has ${resto}m2` : `${resto}m2`;
}

// ------------------------------------------------------------------ Carga

const zonaCarga = $('zona-carga');
const entradaArchivo = $('archivo');

entradaArchivo.addEventListener('change', () => {
  const [archivo] = entradaArchivo.files;
  if (archivo) void analizar(archivo); // analizar() muestra sus propios errores
  entradaArchivo.value = '';
});

zonaCarga.addEventListener('dragover', (evento) => {
  if (!evento.dataTransfer?.types.includes('Files')) return;
  evento.preventDefault();
  evento.dataTransfer.dropEffect = 'copy';
  zonaCarga.setAttribute('data-arrastrando', '');
});

zonaCarga.addEventListener('dragleave', (evento) => {
  if (!zonaCarga.contains(evento.relatedTarget)) zonaCarga.removeAttribute('data-arrastrando');
});

zonaCarga.addEventListener('drop', (evento) => {
  evento.preventDefault();
  zonaCarga.removeAttribute('data-arrastrando');
  const [archivo] = evento.dataTransfer.files;
  if (archivo) void analizar(archivo); // analizar() muestra sus propios errores
});

$('subir-otro').addEventListener('click', () => {
  $('ficha').hidden = true;
  $('carga').hidden = false;
  $('subir-otro').hidden = true;
  $('archivo-actual').hidden = true;
  ocultarError();
  entradaArchivo.focus();
  entradaArchivo.click();
});

async function analizar(archivo) {
  ocultarError();
  $('leyendo').hidden = false;
  zonaCarga.setAttribute('aria-busy', 'true');
  try {
    const datos = new FormData();
    datos.append('archivo', archivo);
    const respuesta = await fetch(API.analizar, { method: 'POST', body: datos });
    const analisis = await leerRespuesta(respuesta);
    mostrarAnalisis(analisis, archivo.name);
  } catch (error) {
    mostrarError(error.message);
  } finally {
    $('leyendo').hidden = true;
    zonaCarga.removeAttribute('aria-busy');
  }
}

function mostrarAnalisis(analisis, nombreArchivo) {
  if (analisis.candidatos.length === 0) {
    mostrarError(
      [...analisis.avisos, 'Revisá que el contorno de la parcela esté dibujado con líneas cerradas y con los nombres de los vértices.']
        .join(' '),
    );
    return;
  }
  estado.analisis = analisis;
  estado.textoGenerado = null;
  $('resultado').hidden = true;
  estado.lotes = analisis.candidatos.map((parcela, indice) => ({
    incluido: true,
    designacion: parcela.designacion
      ? `LOTE ${parcela.designacion}`
      : analisis.candidatos.length > 1
        ? `LOTE ${indice + 1}`
        : '',
    verticeInicial: parcela.vertices[0].nombre,
    linderos: parcela.lados.map((lado) => lado.lindero ?? ''),
    confirmarErrores: false,
  }));
  limpiarErroresDeCampos();
  $('carga').hidden = true;
  $('ficha').hidden = false;
  $('subir-otro').hidden = false;
  $('archivo-actual').hidden = false;
  $('archivo-actual').textContent = nombreArchivo;
  $('archivo-actual').title = nombreArchivo;
  dibujarCandidatos();
  elegirCandidato(0);
  actualizarBotonGenerar();
  $('plano-titulo').focus({ preventScroll: true });
  $('plano-titulo').scrollIntoView({ block: 'nearest' });
}

// ------------------------------------------------------------- Candidatos

function candidato() {
  return estado.analisis.candidatos[estado.indice];
}

function loteActual() {
  return estado.lotes[estado.indice];
}

function lotesIncluidos() {
  if (!estado.analisis) return [];
  if (estado.analisis.candidatos.length < 2) return [0];
  return estado.lotes.flatMap((lote, indice) => (lote.incluido ? [indice] : []));
}

function actualizarBotonGenerar() {
  const cantidad = lotesIncluidos().length;
  $('generar').textContent = cantidad > 1 ? `Generar ${cantidad} descripciones` : 'Generar descripción';
}

function dibujarCandidatos() {
  const { candidatos } = estado.analisis;
  const lista = $('candidatos-lista');
  lista.replaceChildren();
  $('candidatos').hidden = candidatos.length < 2;
  candidatos.forEach((parcela, indice) => {
    const lote = estado.lotes[indice];
    const opcion = document.createElement('div');
    opcion.className = 'candidato';
    if (!lote.incluido) opcion.setAttribute('data-excluido', '');

    const seleccionar = document.createElement('label');
    seleccionar.className = 'candidato-seleccion';
    const radio = document.createElement('input');
    radio.type = 'radio';
    radio.name = 'candidato';
    radio.value = String(indice);
    radio.className = 'visualmente-oculto';
    radio.checked = indice === 0;
    radio.addEventListener('change', () => elegirCandidato(indice));
    const miniatura = crearSvg(parcela.vertices, { conNombres: false });
    miniatura.setAttribute('aria-hidden', 'true');
    const titulo = document.createElement('span');
    titulo.className = 'candidato-titulo';
    titulo.textContent = lote.designacion || `Lote ${indice + 1}`;
    const dato = document.createElement('span');
    dato.className = 'candidato-dato';
    dato.textContent = `${parcela.vertices.length} lados · ${parcela.superficieCalculadaTexto}`;
    seleccionar.append(radio, miniatura, titulo, dato);

    const incluir = document.createElement('label');
    incluir.className = 'candidato-incluir';
    const check = document.createElement('input');
    check.type = 'checkbox';
    check.checked = lote.incluido;
    check.setAttribute('aria-label', `Incluir ${lote.designacion || `Lote ${indice + 1}`} en la descripción`);
    check.addEventListener('change', () => {
      lote.incluido = check.checked;
      opcion.toggleAttribute('data-excluido', !lote.incluido);
      actualizarBotonGenerar();
      marcarDesactualizado();
    });
    incluir.append(check, 'Incluir');

    opcion.append(seleccionar, incluir);
    lista.append(opcion);
  });
}

function elegirCandidato(indice) {
  estado.indice = indice;
  const parcela = candidato();
  const lote = loteActual();
  estado.linderos = lote.linderos;
  $('designacion').value = lote.designacion;
  $('confirmar-errores').checked = lote.confirmarErrores;
  $('confirmar-errores').removeAttribute('aria-invalid');
  const radio = formulario.querySelector(`input[name="candidato"][value="${indice}"]`)
    ?? document.querySelector(`input[name="candidato"][value="${indice}"]`);
  if (radio) radio.checked = true;

  const selector = $('vertice-inicial');
  selector.replaceChildren(
    ...parcela.vertices.map((vertice) => new Option(vertice.nombre, vertice.nombre)),
  );
  selector.value = lote.verticeInicial;

  dibujarPlano();
  dibujarSuperficies();
  dibujarLados();
}

// ------------------------------------------------------------------ Plano

const SVG = 'http://www.w3.org/2000/svg';

function crearSvg(vertices, { conNombres, inicial } = {}) {
  const xs = vertices.map((v) => v.x);
  const ys = vertices.map((v) => v.y);
  const ancho = Math.max(...xs) - Math.min(...xs) || 1;
  const alto = Math.max(...ys) - Math.min(...ys) || 1;
  const lado = Math.max(ancho, alto);
  const margen = lado * (conNombres ? 0.12 : 0.06);
  const svg = document.createElementNS(SVG, 'svg');
  // El eje y del plano crece hacia arriba; el del SVG, hacia abajo.
  svg.setAttribute(
    'viewBox',
    [Math.min(...xs) - margen, -Math.max(...ys) - margen, ancho + 2 * margen, alto + 2 * margen].join(' '),
  );
  svg.setAttribute('preserveAspectRatio', 'xMidYMid meet');

  const poligono = document.createElementNS(SVG, 'polygon');
  poligono.setAttribute('class', 'poligono');
  poligono.setAttribute('points', vertices.map((v) => `${v.x},${-v.y}`).join(' '));
  svg.append(poligono);

  if (conNombres) {
    const centro = {
      x: xs.reduce((a, b) => a + b, 0) / xs.length,
      y: ys.reduce((a, b) => a + b, 0) / ys.length,
    };
    const radio = lado * 0.01;
    const letra = lado * 0.05;
    for (const vertice of vertices) {
      const punto = document.createElementNS(SVG, 'circle');
      punto.setAttribute('class', vertice.nombre === inicial ? 'vertice vertice-inicial' : 'vertice');
      punto.setAttribute('cx', vertice.x);
      punto.setAttribute('cy', -vertice.y);
      punto.setAttribute('r', vertice.nombre === inicial ? radio * 1.6 : radio);
      // Nombre hacia afuera del polígono, en la dirección desde el centro.
      const dx = vertice.x - centro.x;
      const dy = vertice.y - centro.y;
      const distancia = Math.hypot(dx, dy) || 1;
      const nombre = document.createElementNS(SVG, 'text');
      nombre.setAttribute('class', 'vertice-nombre');
      nombre.setAttribute('x', vertice.x + (dx / distancia) * letra * 1.1);
      nombre.setAttribute('y', -vertice.y - (dy / distancia) * letra * 1.1);
      nombre.setAttribute('font-size', letra);
      nombre.setAttribute('text-anchor', 'middle');
      nombre.setAttribute('dominant-baseline', 'central');
      nombre.textContent = vertice.nombre;
      svg.append(punto, nombre);
    }
  }
  return svg;
}

function dibujarPlano() {
  const parcela = candidato();
  const inicial = $('vertice-inicial').value;
  const nuevo = crearSvg(parcela.vertices, { conNombres: true, inicial });
  nuevo.id = 'dibujo';
  nuevo.setAttribute('role', 'img');
  nuevo.setAttribute('aria-labelledby', 'dibujo-descripcion');
  $('dibujo').replaceWith(nuevo);
  const nombres = parcela.vertices.map((v) => v.nombre).join(', ');
  const designacion = parcela.designacion ? ` Designación en el plano: ${parcela.designacion}.` : '';
  $('dibujo-descripcion').textContent =
    `Polígono de ${parcela.vertices.length} lados con los vértices ${nombres}. ` +
    `La descripción empieza en ${inicial}, marcado relleno.${designacion}`;
}

// ------------------------------------------------------ Cuadro de superficies

function dibujarSuperficies() {
  const parcela = candidato();
  const calculada = Number(parcela.superficieCalculada);
  $('sup-calculada').textContent = parcela.superficieCalculadaTexto;
  $('sup-calculada-m2').textContent = `${metros(calculada)} m²`;

  const sello = $('sello');
  sello.hidden = false;
  sello.replaceChildren();
  if (parcela.superficieDeclarada == null) {
    $('sup-declarada').textContent = 'No figura';
    $('sup-diferencia').textContent = 'El plano no tiene un texto "Sup." dentro del polígono.';
    sello.dataset.estado = 'sin-dato';
    sello.textContent = 'Sin superficie para comparar';
    return;
  }

  const declarada = Number(parcela.superficieDeclarada);
  const diferencia = calculada - declarada;
  $('sup-declarada').textContent = hectareas(declarada);
  $('sup-diferencia').textContent =
    `${metros(declarada)} m² · diferencia ${diferencia >= 0 ? '+' : '−'}${metros(Math.abs(diferencia))} m²`;

  const coincide = Math.abs(diferencia) <= TOLERANCIA_SUPERFICIE_M2;
  sello.dataset.estado = coincide ? 'coincide' : 'revisar';
  const detalle = document.createElement('span');
  detalle.className = 'sello-detalle';
  detalle.textContent = coincide ? 'Diferencia menor a 1 m²' : 'Diferencia mayor a 1 m²';
  sello.append(coincide ? 'Coincide' : 'Revisar', detalle);
}

// --------------------------------------------------------- Cuadro de lados

/** Los lados en el orden de la descripción: desde el vértice elegido. */
function ordenDeRecorrido() {
  const parcela = candidato();
  const inicio = parcela.vertices.findIndex((v) => v.nombre === $('vertice-inicial').value);
  const n = parcela.lados.length;
  return Array.from({ length: n }, (_, i) => (inicio + i) % n);
}

function dibujarLados() {
  const parcela = candidato();
  const cuerpo = $('lados');
  cuerpo.replaceChildren();
  ordenDeRecorrido().forEach((indice, posicion) => {
    const lado = parcela.lados[indice];
    const fila = document.createElement('tr');

    const nombre = document.createElement('th');
    nombre.scope = 'row';
    nombre.textContent = lado.nombre;

    const medida = celda(`${metros(lado.medida)} m`, 'Medida', 'numero calculado');
    const rumbo = celda(lado.rumbo, 'Rumbo', 'calculado');
    const angulo = celda(
      formatearAngulo(parcela.angulos[indice], formatoAnguloSeleccionado()),
      `Ángulo en ${lado.desde}`,
      'numero calculado',
    );
    if (posicion === 0) {
      // El ángulo del vértice inicial va al final del texto: "cerrando la figura con un ángulo de…".
      const nota = document.createElement('span');
      nota.className = 'nota-celda';
      nota.textContent = 'va al cerrar la figura';
      angulo.append(nota);
    }

    const lindero = document.createElement('td');
    lindero.className = 'editable';
    lindero.dataset.rotulo = 'Lindero';
    const contenedor = document.createElement('div');
    contenedor.className = 'lindero';
    const entrada = document.createElement('input');
    entrada.type = 'text';
    entrada.id = `lindero-${indice}`;
    entrada.value = estado.linderos[indice];
    entrada.autocomplete = 'off';
    entrada.setAttribute('aria-label', `Lindero del lado ${lado.nombre}`);
    entrada.placeholder = 'Ej.: Camino público';
    entrada.addEventListener('input', () => {
      estado.linderos[indice] = entrada.value;
      actualizarAvisos();
      marcarDesactualizado();
    });
    contenedor.append(entrada);

    if (posicion > 0) {
      const anterior = ordenDeRecorrido()[posicion - 1];
      const copiar = document.createElement('button');
      copiar.type = 'button';
      copiar.className = 'boton boton-secundario boton-mini';
      copiar.setAttribute('aria-label', `Lindero del lado ${lado.nombre} igual al del lado ${parcela.lados[anterior].nombre}`);
      copiar.title = `Igual al lado ${parcela.lados[anterior].nombre}`;
      copiar.innerHTML = '<svg class="icono" aria-hidden="true"><use href="#i-igual-anterior"/></svg>';
      copiar.addEventListener('click', () => {
        const linderoAnterior = (estado.linderos[anterior] ?? '').trim();
        if (!linderoAnterior) {
          // Antes no pasaba nada a la vista: se copiaba un lindero vacío
          aviso.textContent = `Primero completá el lindero del lado ${parcela.lados[anterior].nombre}.`;
          return;
        }
        aviso.textContent = '';
        estado.linderos[indice] = estado.linderos[anterior];
        entrada.value = estado.linderos[indice];
        actualizarAvisos();
        marcarDesactualizado();
        entrada.focus();
      });
      contenedor.append(copiar);
    }
    const aviso = document.createElement('span');
    aviso.className = 'nota-celda nota-lindero';
    aviso.setAttribute('role', 'status');
    entrada.addEventListener('input', () => {
      aviso.textContent = '';
    });
    lindero.append(contenedor, aviso);

    fila.append(nombre, medida, rumbo, angulo, lindero);
    cuerpo.append(fila);
  });
  actualizarAvisos();
}

function celda(texto, rotulo, clase) {
  const td = document.createElement('td');
  td.className = clase;
  td.dataset.rotulo = rotulo;
  td.textContent = texto;
  return td;
}

$('vertice-inicial').addEventListener('change', () => {
  if (estado.analisis) loteActual().verticeInicial = $('vertice-inicial').value;
  dibujarPlano();
  dibujarLados();
  marcarDesactualizado();
});

// ------------------------------------------------------------------ Avisos

function actualizarAvisos() {
  const parcela = candidato();
  const alertas = parcela.alertas ?? [];
  const errores = alertas.filter((alerta) => alerta.severidad === 'ERROR').map((alerta) => alerta.mensaje);
  const advertencias = alertas.filter((alerta) => alerta.severidad === 'ADVERTENCIA').map((alerta) => alerta.mensaje);

  $('errores-validacion').hidden = errores.length === 0;
  $('errores-validacion-lista').replaceChildren(
    ...errores.map((error) => {
      const item = document.createElement('li');
      item.textContent = error;
      return item;
    }),
  );

  const hayErrores = errores.length > 0;
  $('confirmacion-errores').hidden = !hayErrores;
  const confirmar = $('confirmar-errores');
  confirmar.disabled = !hayErrores;
  confirmar.required = hayErrores;
  if (!hayErrores) {
    confirmar.checked = false;
    sincronizarError(confirmar, true);
  }

  const avisos = [...estado.analisis.avisos, ...parcela.avisos, ...advertencias];
  const sinLindero = estado.linderos.filter((lindero) => !lindero.trim()).length;
  if (sinLindero > 0) {
    avisos.push(
      sinLindero === 1
        ? 'Un lado no tiene lindero: se puede generar igual, pero el texto no lo va a nombrar.'
        : `${sinLindero} lados no tienen lindero: se puede generar igual, pero el texto no los va a nombrar.`,
    );
  }
  $('avisos').hidden = avisos.length === 0;
  $('avisos-lista').replaceChildren(
    ...avisos.map((aviso) => {
      const item = document.createElement('li');
      item.textContent = aviso;
      return item;
    }),
  );
}

// ------------------------------------------------------- Datos y generación

const formulario = $('formulario');

function sincronizarError(campo, forzar = false) {
  const invalido = forzar ? !campo.validity.valid : campo.matches(':user-invalid');
  if (invalido) campo.setAttribute('aria-invalid', 'true');
  else campo.removeAttribute('aria-invalid');
  const descripcion = (campo.getAttribute('aria-describedby') ?? '')
    .split(' ')
    .filter((id) => id && id !== campo.dataset.error);
  if (invalido) descripcion.push(campo.dataset.error);
  if (descripcion.length) campo.setAttribute('aria-describedby', descripcion.join(' '));
  else campo.removeAttribute('aria-describedby');
}

function limpiarErroresDeCampos() {
  for (const campo of formulario.querySelectorAll('input[data-error]')) {
    campo.removeAttribute('aria-invalid');
    const descripcion = (campo.getAttribute('aria-describedby') ?? '')
      .split(' ')
      .filter((id) => id && id !== campo.dataset.error);
    if (descripcion.length) campo.setAttribute('aria-describedby', descripcion.join(' '));
    else campo.removeAttribute('aria-describedby');
  }
}

function validarFormulario() {
  if (formulario.checkValidity()) return true;
  const primero = formulario.querySelector(':invalid');
  for (const campo of formulario.querySelectorAll('input[data-error]')) {
    sincronizarError(campo, true);
  }
  primero?.focus();
  return false;
}

for (const campo of formulario.querySelectorAll('input[data-error]')) {
  // aria-invalid y el mensaje se sincronizan con :user-invalid (guía "validate-input-after-interaction").
  campo.addEventListener('blur', () => sincronizarError(campo, campo.getAttribute('aria-invalid') === 'true'));
  campo.addEventListener('input', () => {
    if (campo.validity.valid) sincronizarError(campo, true);
  });
}

function tipoLoteSeleccionado() {
  return formulario.elements.tipoLote.value;
}

function formatoAnguloSeleccionado() {
  return formulario.elements.formatoAngulo.value;
}

function formatearAngulo(textoGms, formato) {
  if (formato !== 'GRADOS_MINUTOS') return textoGms;
  const partes = textoGms.match(/^(-?)(\d+)º(\d{2})’(\d{2})”$/);
  if (!partes) return textoGms;
  const [, signo, grados, minutos, segundos] = partes;
  const totalSegundos = Number(grados) * 3600 + Number(minutos) * 60 + Number(segundos);
  const totalMinutos = Math.floor((totalSegundos + 30) / 60);
  const g = Math.floor(totalMinutos / 60);
  const m = String(totalMinutos % 60).padStart(2, '0');
  return `${signo && totalMinutos > 0 ? '-' : ''}${g}º${m}’`;
}

function actualizarCamposTipoLote() {
  const tipo = tipoLoteSeleccionado();
  const esUrbano = tipo === 'URBANO';
  for (const grupo of formulario.querySelectorAll('[data-tipo]')) {
    const oculto = grupo.dataset.tipo !== tipo;
    grupo.hidden = oculto;
    for (const campo of grupo.querySelectorAll('input, select')) {
      campo.disabled = oculto;
      if (oculto && campo.dataset.error) {
        campo.removeAttribute('aria-invalid');
        const descripcion = (campo.getAttribute('aria-describedby') ?? '')
          .split(' ')
          .filter((id) => id && id !== campo.dataset.error);
        if (descripcion.length) campo.setAttribute('aria-describedby', descripcion.join(' '));
        else campo.removeAttribute('aria-describedby');
      }
    }
  }
  $('designacion-ayuda').textContent = esUrbano
    ? 'Como va en el texto: LOTE 102.'
    : 'Como va en el texto: LOTE 9999-0001.';
  $('inmueble-ayuda').textContent = esUrbano
    ? 'Departamento, pedanía, municipalidad/comuna y manzana oficial se escriben en mayúsculas, como en las descripciones del Estudio.'
    : 'Departamento, pedanía y lugar se escriben en mayúsculas, como en las descripciones del Estudio.';
}

for (const radio of formulario.querySelectorAll('input[name="tipoLote"]')) {
  radio.addEventListener('change', () => {
    actualizarCamposTipoLote();
    marcarDesactualizado();
  });
}

for (const radio of formulario.querySelectorAll('input[name="formatoAngulo"]')) {
  radio.addEventListener('change', () => {
    if (estado.analisis) dibujarLados();
    marcarDesactualizado();
  });
}

$('designacion').addEventListener('input', (evento) => {
  if (!estado.analisis) return;
  const valor = evento.target.value;
  loteActual().designacion = valor;
  const nombre = valor.trim() || `Lote ${estado.indice + 1}`;
  const tarjeta = $('candidatos-lista').children[estado.indice];
  const titulo = tarjeta?.querySelector('.candidato-titulo');
  if (titulo) titulo.textContent = nombre;
  const check = tarjeta?.querySelector('.candidato-incluir input');
  if (check) check.setAttribute('aria-label', `Incluir ${nombre} en la descripción`);
});

$('confirmar-errores').addEventListener('change', (evento) => {
  if (estado.analisis) loteActual().confirmarErrores = evento.target.checked;
});

formulario.addEventListener('input', (evento) => {
  if (!evento.target.closest('.tabla-lados')) marcarDesactualizado();
});

function validarLotesIncluidos() {
  const incluidos = lotesIncluidos();
  if (incluidos.length === 0) {
    mostrarError('Elegí al menos un lote para generar la descripción.');
    return false;
  }
  if (!validarFormulario()) return false;
  for (const indice of incluidos) {
    if (indice === estado.indice) continue;
    const lote = estado.lotes[indice];
    const parcela = estado.analisis.candidatos[indice];
    const tieneErrores = (parcela.alertas ?? []).some((alerta) => alerta.severidad === 'ERROR');
    if (!lote.designacion.trim() || (tieneErrores && !lote.confirmarErrores)) {
      elegirCandidato(indice);
      validarFormulario();
      return false;
    }
  }
  return true;
}

function mostrarDescripciones(descripciones) {
  const contenedor = $('texto');
  contenedor.replaceChildren();
  if (descripciones.length === 1) {
    const parrafo = document.createElement('p');
    parrafo.className = 'texto-descripcion';
    parrafo.textContent = descripciones[0].texto;
    contenedor.append(parrafo);
    estado.textoGenerado = descripciones[0].texto;
  } else {
    for (const item of descripciones) {
      const bloque = document.createElement('article');
      bloque.className = 'resultado-lote';
      const titulo = document.createElement('h3');
      titulo.className = 'resultado-lote-titulo';
      titulo.textContent = item.titulo;
      const parrafo = document.createElement('p');
      parrafo.className = 'texto-descripcion';
      parrafo.textContent = item.texto;
      bloque.append(titulo, parrafo);
      contenedor.append(bloque);
    }
    estado.textoGenerado = descripciones.map((item) => `${item.titulo}\n${item.texto}`).join('\n\n');
  }
}

formulario.addEventListener('submit', async (evento) => {
  evento.preventDefault();
  ocultarError();
  if (!validarLotesIncluidos()) return;
  const boton = $('generar');
  boton.disabled = true;
  boton.textContent = 'Generando…';
  try {
    const incluidos = lotesIncluidos();
    if (incluidos.length === 1) {
      const respuesta = await fetch(API.descripcion, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(solicitud(incluidos[0])),
      });
      const { texto } = await leerRespuesta(respuesta);
      mostrarDescripciones([{ titulo: estado.lotes[incluidos[0]].designacion.trim(), texto }]);
    } else {
      const respuesta = await fetch(API.lotes, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(solicitudLotes(incluidos)),
      });
      const descripciones = await leerRespuesta(respuesta);
      mostrarDescripciones(descripciones);
    }
    $('resultado').hidden = false;
    $('resultado').removeAttribute('data-desactualizado');
    $('desactualizado').hidden = true;
    $('texto').focus({ preventScroll: true });
    $('resultado').scrollIntoView({ behavior: preferirMovimiento() ? 'smooth' : 'auto', block: 'start' });
  } catch (error) {
    mostrarError(error.message);
  } finally {
    boton.disabled = false;
    actualizarBotonGenerar();
  }
});

function encabezadoPara(designacion) {
  const tipoLote = tipoLoteSeleccionado();
  const jurisdiccion = $('jurisdiccion').value.trim().toUpperCase() || null;
  return tipoLote === 'URBANO'
    ? {
        tipoLote,
        departamento: $('departamento').value.trim().toUpperCase(),
        pedania: $('pedania').value.trim().toUpperCase(),
        tipoJurisdiccion: jurisdiccion ? $('tipo-jurisdiccion').value : null,
        jurisdiccion,
        calle: $('calle').value.trim(),
        manzanaOficial: $('manzana-oficial').value.trim().toUpperCase() || null,
        designacion: designacion.trim(),
      }
    : {
        tipoLote,
        departamento: $('departamento').value.trim().toUpperCase(),
        pedania: $('pedania').value.trim().toUpperCase(),
        lugar: $('lugar').value.trim().toUpperCase() || null,
        designacion: designacion.trim(),
      };
}

function parcelaEntrada(indice) {
  const parcela = estado.analisis.candidatos[indice];
  const lote = estado.lotes[indice];
  return {
    encabezado: encabezadoPara(lote.designacion),
    vertices: parcela.vertices,
    linderos: lote.linderos.map((lindero) => lindero.trim() || null),
    verticeInicial: lote.verticeInicial,
    superficieDeclarada: parcela.superficieDeclarada,
  };
}

function opcionesSeleccionadas() {
  return {
    rumboEnTodosLosLados: $('rumbo-en-todos').checked,
    agruparLinderos: $('agrupar').checked,
    formatoAngulo: formatoAnguloSeleccionado(),
  };
}

function solicitud(indice = estado.indice) {
  return {
    parcela: parcelaEntrada(indice),
    opciones: opcionesSeleccionadas(),
  };
}

function solicitudLotes(indices) {
  return {
    parcelas: indices.map(parcelaEntrada),
    opciones: opcionesSeleccionadas(),
  };
}

function marcarDesactualizado() {
  if (!estado.textoGenerado || $('resultado').hidden) return;
  $('resultado').setAttribute('data-desactualizado', '');
  $('desactualizado').hidden = false;
}

// --------------------------------------------------------- Copiar y Word

const temporizadores = new WeakMap();

$('copiar').addEventListener('click', async (evento) => {
  const boton = evento.currentTarget;
  const aviso = $('copiar-aviso');
  let mensaje;
  try {
    await navigator.clipboard.writeText(estado.textoGenerado ?? $('texto').textContent);
    mensaje = 'Texto copiado';
  } catch {
    mensaje = 'No se pudo copiar: seleccioná el texto y usá Ctrl+C';
  }
  clearTimeout(temporizadores.get(boton));
  aviso.textContent = '';
  requestAnimationFrame(() => {
    aviso.textContent = mensaje;
  });
  temporizadores.set(
    boton,
    setTimeout(() => {
      aviso.textContent = '';
    }, 2500),
  );
});

$('descargar').addEventListener('click', async (evento) => {
  const boton = evento.currentTarget;
  if (boton.getAttribute('aria-disabled') === 'true') return;
  ocultarError();
  if (!validarLotesIncluidos()) return;
  boton.setAttribute('aria-disabled', 'true');
  try {
    const respuesta = await fetch(API.word, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify(solicitudLotes(lotesIncluidos())),
    });
    if (!respuesta.ok) await leerRespuesta(respuesta);
    const archivo = await respuesta.blob();
    const enlace = document.createElement('a');
    enlace.href = URL.createObjectURL(archivo);
    enlace.download = nombreDelAdjunto(respuesta) ?? 'DESCRIPCION.docx';
    enlace.click();
    setTimeout(() => URL.revokeObjectURL(enlace.href), 10_000);
  } catch (error) {
    mostrarError(error.message);
  } finally {
    boton.removeAttribute('aria-disabled');
  }
});

function nombreDelAdjunto(respuesta) {
  const disposicion = respuesta.headers.get('Content-Disposition') ?? '';
  const codificado = disposicion.match(/filename\*=UTF-8''([^;]+)/i);
  if (codificado) return decodeURIComponent(codificado[1]);
  const simple = disposicion.match(/filename="([^"]+)"/i);
  return simple?.[1] ?? null;
}

// ------------------------------------------------------------------ Errores

/** Devuelve el JSON de la respuesta, o lanza un error con el mensaje en español de la API. */
async function leerRespuesta(respuesta) {
  let cuerpo = null;
  try {
    cuerpo = await respuesta.json();
  } catch {
    // Respuesta sin JSON: se informa abajo.
  }
  if (respuesta.ok && cuerpo) return cuerpo;
  if (cuerpo?.mensaje) {
    const campos = cuerpo.campos?.length ? ` (${cuerpo.campos.join('; ')})` : '';
    throw new Error(cuerpo.mensaje + campos);
  }
  throw new Error('No se pudo conectar con el programa. Revisá que esté abierto y volvé a intentar.');
}

function mostrarError(mensaje) {
  $('error-texto').textContent = mensaje;
  $('error').hidden = false;
  $('error').scrollIntoView({ block: 'nearest', behavior: preferirMovimiento() ? 'smooth' : 'auto' });
}

function ocultarError() {
  $('error').hidden = true;
}

function preferirMovimiento() {
  return !matchMedia('(prefers-reduced-motion: reduce)').matches;
}

// ------------------------------------------------------------ Comentarios

const FORMSPREE_URL = 'https://formspree.io/f/mjyrbola';

const dialogoComentarios = $('dialogo-comentarios');
const formularioComentarios = $('formulario-comentarios');
const textoComentario = $('comentario-texto');
const estadoComentario = $('comentario-estado');
const botonCerrarComentarios = $('cerrar-comentarios');
const botonEnviarComentario = $('enviar-comentario');

function marcarErrorComentario(conError) {
  if (conError) {
    textoComentario.setAttribute('aria-invalid', 'true');
    textoComentario.setAttribute('aria-describedby', 'comentario-privacidad comentario-error');
  } else {
    textoComentario.removeAttribute('aria-invalid');
    textoComentario.setAttribute('aria-describedby', 'comentario-privacidad');
  }
}

$('abrir-comentarios').addEventListener('click', () => {
  marcarErrorComentario(false);
  estadoComentario.hidden = true;
  estadoComentario.textContent = '';
  delete estadoComentario.dataset.tipo;
  botonCerrarComentarios.textContent = 'Cancelar';
  dialogoComentarios.showModal();
  textoComentario.focus();
});

botonCerrarComentarios.addEventListener('click', () => {
  dialogoComentarios.close();
});

// Respaldo de cierre al hacer clic fuera del cuadro para navegadores sin soporte de `closedby="any"`.
dialogoComentarios.addEventListener('click', (evento) => {
  if (evento.target !== dialogoComentarios) return;
  const cuadro = dialogoComentarios.getBoundingClientRect();
  const afuera =
    evento.clientX < cuadro.left ||
    evento.clientX > cuadro.right ||
    evento.clientY < cuadro.top ||
    evento.clientY > cuadro.bottom;
  if (afuera) dialogoComentarios.close();
});

textoComentario.addEventListener('input', () => {
  if (textoComentario.value.trim()) marcarErrorComentario(false);
});

formularioComentarios.addEventListener('submit', async (evento) => {
  evento.preventDefault();
  const mensaje = textoComentario.value.trim();
  if (!mensaje) {
    marcarErrorComentario(true);
    textoComentario.focus();
    return;
  }
  marcarErrorComentario(false);
  estadoComentario.hidden = true;
  botonEnviarComentario.disabled = true;
  botonEnviarComentario.textContent = 'Enviando…';
  try {
    const respuesta = await fetch(FORMSPREE_URL, {
      method: 'POST',
      headers: {
        Accept: 'application/json',
        'Content-Type': 'application/json',
      },
      body: JSON.stringify({ mensaje, origen: 'Sura' }),
    });
    if (!respuesta.ok) throw new Error('Error al enviar');
    textoComentario.value = '';
    estadoComentario.dataset.tipo = 'ok';
    estadoComentario.textContent = '¡Gracias! Tu comentario ya llegó.';
    estadoComentario.hidden = false;
    botonCerrarComentarios.textContent = 'Cerrar';
    botonCerrarComentarios.focus();
  } catch {
    estadoComentario.dataset.tipo = 'error';
    estadoComentario.textContent = 'No se pudo enviar ahora. Revisá la conexión a internet e intentá de nuevo.';
    estadoComentario.hidden = false;
  } finally {
    botonEnviarComentario.disabled = false;
    botonEnviarComentario.textContent = 'Enviar';
  }
});
