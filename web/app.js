// ============================================================================
// SISTEMA DE TIENDA — PORTAL MÓVIL, VERIFICADOR QR Y LISTA VIRTUAL CON PROMOCIONES
// ============================================================================

const STORAGE_LISTA_KEY = "tienditapos_lista_virtual_v1";
const STORAGE_PRESUPUESTO_KEY = "tienditapos_presupuesto_v1";
const STORAGE_SESION_DUENO_KEY = "tienditapos_sesion_dueno_v1";
const SESSION_QR_KEY = "sistema_tienda_qr_acceso_v1";

let estadoApp = {
  tiendaActual: "tiendita",
  datosTiendas: null,
  filtroCategoria: "TODOS",
  busqueda: "",
  tabActual: 1,
  listaVirtual: {}, // { [codigoQr]: cantidad }
  presupuesto: "",
  imgBundle: null,
  sesionDueno: null, // { id, usuario, correo, nombreTienda, slug, slogan }
  accesoPorQR: false
};

function resolverImagen(ruta) {
  if (!ruta) return "img/placeholder.svg";
  if (estadoApp.imgBundle && estadoApp.imgBundle[ruta]) {
    return estadoApp.imgBundle[ruta];
  }
  return ruta;
}

let toastTimer = null;

document.addEventListener("DOMContentLoaded", async () => {
  cargarListaDesdeStorage();
  await cargarDatos();
  leerParametrosUrl();
  inicializarEventos();
  renderizar();

  let ultimaVersionVivo = estadoApp.datosTiendas?.version || 0;
  let enSyncVivo = false;
  const esHostEstatico = window.location.hostname.endsWith(".ship.place");
  const soportaApiEnVivo = window.location.protocol.startsWith("http") && !esHostEstatico;

  const reRenderEnVivo = () => {
    const scrollPrevio = window.scrollY;
    const focusBusqueda = document.activeElement?.id === "inputBusqueda";
    renderizar();
    const modalNombreEl = document.getElementById("modalProdNombre");
    if (modalNombreEl && modalNombreEl.dataset.codigo && !document.getElementById("modalOverlay").classList.contains("hidden")) {
      abrirFichaProducto(modalNombreEl.dataset.codigo);
      const modalPriceEl = document.getElementById("modalProdPrecio");
      if (modalPriceEl) {
        modalPriceEl.style.transition = "transform 0.3s ease, color 0.3s ease";
        modalPriceEl.style.transform = "scale(1.16)";
        setTimeout(() => { modalPriceEl.style.transform = "scale(1)"; }, 550);
      }
    }
    if (!document.getElementById("modalAdminGlobalOverlay")?.classList.contains("hidden")) {
      renderizarContenidoAdminGlobal();
    }
    window.scrollTo(0, scrollPrevio);
    if (focusBusqueda) document.getElementById("inputBusqueda")?.focus();
    mostrarToast("Precios y promociones actualizados en vivo");
  };

  const aplicarNuevosDatosEnVivo = (nuevosDatos) => {
    const jsonAnt = JSON.stringify(estadoApp.datosTiendas);
    const jsonNue = JSON.stringify(nuevosDatos);
    if (jsonAnt === jsonNue) return;
    estadoApp.datosTiendas = nuevosDatos;
    if (nuevosDatos?.version) ultimaVersionVivo = nuevosDatos.version;
    reRenderEnVivo();
  };

  const aplicarDeltaRelay = (delta, conToast) => {
    if (!delta || typeof delta !== "object" || !estadoApp.datosTiendas?.tiendas) return false;
    if (delta.v && delta.v <= ultimaVersionVivo) return false;
    if (delta.v) ultimaVersionVivo = delta.v;

    const slugObj = delta.slug || estadoApp.tiendaActual || "tiendita";
    const tiendaObj = estadoApp.datosTiendas.tiendas[slugObj] || Object.values(estadoApp.datosTiendas.tiendas)[0];
    if (!tiendaObj) return false;

    let huboCambio = false;
    if (Array.isArray(delta.p) && Array.isArray(tiendaObj.productos)) {
      for (const item of delta.p) {
        const prod = tiendaObj.productos.find((x) => x.codigoQr === item.c || x.codigoBarras === item.c || x.codigo === item.c);
        if (prod) {
          if (item.pr !== undefined) prod.precio = Number(item.pr);
          if (item.s !== undefined) prod.stock = item.s;
          if (item.d !== undefined) prod.disponible = item.d;
          if (item.pm !== undefined) prod.promo = item.pm;
          huboCambio = true;
        }
      }
    }
    if (Array.isArray(delta.promos)) {
      tiendaObj.promociones = delta.promos;
      huboCambio = true;
    }
    if (huboCambio && conToast) {
      reRenderEnVivo();
    }
    return huboCambio;
  };

  if (esHostEstatico) {
    let canal = new URLSearchParams(window.location.search).get("canal") || "";
    if (!canal) {
      try {
        const cfgRes = await fetch("live_config.json?t=" + Date.now(), { cache: "no-store" });
        if (cfgRes.ok) {
          const cfg = await cfgRes.json();
          canal = cfg?.canal || "";
        }
      } catch (e) {}
    }

    if (canal) {
      const procesarNdjson = (txt, conToast) => {
        if (!txt) return;
        for (const linea of txt.split("\n")) {
          const trim = linea.trim();
          if (!trim) continue;
          try {
            const ev = JSON.parse(trim);
            if (ev && ev.event === "message" && ev.message) {
              const delta = JSON.parse(ev.message);
              aplicarDeltaRelay(delta, conToast);
            }
          } catch (e) {}
        }
      };

      try {
        const initRes = await fetch("https://ntfy.sh/" + encodeURIComponent(canal) + "/json?poll=1&since=all", { cache: "no-store" });
        if (initRes.ok) {
          procesarNdjson(await initRes.text(), true);
        }
      } catch (e) {}

      try {
        const es = new EventSource("https://ntfy.sh/" + encodeURIComponent(canal) + "/sse");
        es.onmessage = (e) => {
          try {
            const ev = JSON.parse(e.data);
            if (ev && ev.event === "message" && ev.message) {
              const delta = JSON.parse(ev.message);
              aplicarDeltaRelay(delta, true);
            }
          } catch (err) {}
        };
      } catch (e) {}

      setInterval(async () => {
        try {
          const r = await fetch("https://ntfy.sh/" + encodeURIComponent(canal) + "/json?poll=1&since=1m", { cache: "no-store" });
          if (r.ok) procesarNdjson(await r.text(), true);
        } catch (e) {}
      }, 4000);
    }
  } else {
    // Polling en tiempo real (verificación ligera /api/live cada 500ms + recarga instantánea de cambios)
    setInterval(async () => {
      if (enSyncVivo) return;
      enSyncVivo = true;
      try {
        if (soportaApiEnVivo) {
          const rLive = await fetch("/api/live?t=" + Date.now(), { cache: "no-store" });
          if (rLive.ok) {
            const info = await rLive.json();
            if (info && info.version && info.version === ultimaVersionVivo) {
              return;
            }
            if (info && info.version) {
              ultimaVersionVivo = info.version;
            }
          }
        }
        const res = await fetch("productos.json?t=" + Date.now(), { cache: "no-store" });
        if (res.ok) {
          const nuevosDatos = await res.json();
          aplicarNuevosDatosEnVivo(nuevosDatos);
        }
      } catch (e) {
      } finally {
        enSyncVivo = false;
      }
    }, soportaApiEnVivo ? 500 : 2500);
  }
});

function cargarListaDesdeStorage() {
  try {
    const rawLista = localStorage.getItem(STORAGE_LISTA_KEY);
    if (rawLista) {
      const parsed = JSON.parse(rawLista);
      if (parsed && typeof parsed === "object") {
        estadoApp.listaVirtual = parsed;
      }
    }
    const rawPres = localStorage.getItem(STORAGE_PRESUPUESTO_KEY);
    if (rawPres !== null) {
      estadoApp.presupuesto = rawPres;
    }
    const rawSesion = localStorage.getItem(STORAGE_SESION_DUENO_KEY);
    if (rawSesion) {
      const ses = JSON.parse(rawSesion);
      if (ses && ses.usuario && ses.slug) {
        estadoApp.sesionDueno = ses;
      }
    }
  } catch (e) {
    estadoApp.listaVirtual = {};
  }
}

function guardarSesionDueno(ses) {
  estadoApp.sesionDueno = ses;
  try {
    if (ses) {
      localStorage.setItem(STORAGE_SESION_DUENO_KEY, JSON.stringify(ses));
    } else {
      localStorage.removeItem(STORAGE_SESION_DUENO_KEY);
    }
  } catch (e) {}
}

function guardarListaEnStorage() {
  try {
    localStorage.setItem(STORAGE_LISTA_KEY, JSON.stringify(estadoApp.listaVirtual));
    localStorage.setItem(STORAGE_PRESUPUESTO_KEY, estadoApp.presupuesto || "");
  } catch (e) {}
}

async function cargarDatos() {
  try {
    const res = await fetch("productos.json?t=" + Date.now());
    if (!res.ok) throw new Error("No se pudo cargar productos.json");
    estadoApp.datosTiendas = await res.json();
    try {
      const resImg = await fetch("img_bundle.json");
      if (resImg.ok) {
        estadoApp.imgBundle = await resImg.json();
      }
    } catch (e) {}
  } catch (err) {
    console.error("Error cargando productos.json:", err);
  }
}

function leerParametrosUrl() {
  const params = new URLSearchParams(window.location.search);

  const tiendaParam = params.get("tienda");
  if (tiendaParam && estadoApp.datosTiendas?.tiendas[tiendaParam]) {
    estadoApp.tiendaActual = tiendaParam;
  } else if (estadoApp.sesionDueno?.slug && estadoApp.datosTiendas?.tiendas[estadoApp.sesionDueno.slug]) {
    estadoApp.tiendaActual = estadoApp.sesionDueno.slug;
  } else {
    estadoApp.tiendaActual = "tiendita";
  }

  const adminParam = params.get("admin");
  const duenoParam = params.get("dueno");
  if (adminParam === "1") {
    const info = estadoApp.datosTiendas?.tiendas[estadoApp.tiendaActual];
    guardarSesionDueno({
      rol: "ADMIN",
      nombreTienda: info?.nombre || "Sistema de Tienda",
      slug: estadoApp.tiendaActual
    });
  } else if (duenoParam) {
    const info = estadoApp.datosTiendas?.tiendas[estadoApp.tiendaActual];
    const cuenta = (estadoApp.datosTiendas?.cuentas || []).find(
      (c) => (c.slug && c.slug.toLowerCase() === duenoParam.trim().toLowerCase())
    );
    if (cuenta) {
      guardarSesionDueno(cuenta);
      if (!tiendaParam && cuenta.rol !== "ADMIN" && estadoApp.datosTiendas?.tiendas[cuenta.slug]) {
        estadoApp.tiendaActual = cuenta.slug;
      }
    } else if (info) {
      guardarSesionDueno({ rol: "DUENO", nombreTienda: info.nombre, slug: estadoApp.tiendaActual });
    }
  }

  const codigoParam = params.get("codigo");
  const qrParam = params.get("qr");
  if (codigoParam || qrParam === "1") {
    estadoApp.accesoPorQR = true;
    try {
      sessionStorage.setItem(SESSION_QR_KEY, estadoApp.tiendaActual);
    } catch (e) {}
  } else {
    try {
      const qrGuardado = sessionStorage.getItem(SESSION_QR_KEY);
      estadoApp.accesoPorQR = Boolean(tiendaParam && qrGuardado && qrGuardado === tiendaParam);
    } catch (e) {
      estadoApp.accesoPorQR = false;
    }
  }

  const tabParam = params.get("tab");
  if (tabParam === "lista") {
    estadoApp.tabActual = 2;
  } else if (tabParam === "promociones" || tabParam === "3") {
    estadoApp.tabActual = 3;
  } else if (tabParam === "2") {
    estadoApp.tabActual = 2;
  }

  if (codigoParam) {
    setTimeout(() => abrirFichaProductoPorCodigo(codigoParam), 250);
  }
}

function inicializarEventos() {
  // Tabs
  document.getElementById("btnTabProductos")?.addEventListener("click", () => switchTab(1));
  document.getElementById("btnTabLista")?.addEventListener("click", () => switchTab(2));
  document.getElementById("btnTabPromos")?.addEventListener("click", () => switchTab(3));

  // Buscador
  const searchInput = document.getElementById("inputBusqueda");
  if (searchInput) {
    searchInput.addEventListener("input", (e) => {
      estadoApp.busqueda = e.target.value.toLowerCase().trim();
      renderizarProductos();
    });
  }

  // Chips de categoría
  document.querySelectorAll(".chip-btn").forEach((chip) => {
    chip.addEventListener("click", () => {
      document.querySelectorAll(".chip-btn").forEach((c) => c.classList.remove("active"));
      chip.classList.add("active");
      estadoApp.filtroCategoria = chip.dataset.cat;
      renderizarProductos();
    });
  });

  // Presupuesto en Lista Virtual
  const inputPres = document.getElementById("inputPresupuesto");
  if (inputPres) {
    inputPres.value = estadoApp.presupuesto || "";
    inputPres.addEventListener("input", (e) => {
      estadoApp.presupuesto = e.target.value;
      guardarListaEnStorage();
      renderizarListaVirtual();
    });
  }

  // Botones Lista Virtual
  document.getElementById("btnVaciarLista")?.addEventListener("click", () => {
    estadoApp.listaVirtual = {};
    guardarListaEnStorage();
    renderizar();
    mostrarToast("🗑️ Lista virtual vaciada");
  });

  document.getElementById("btnSeguirAgregando")?.addEventListener("click", () => switchTab(1));
  document.getElementById("btnCopiarLista")?.addEventListener("click", copiarListaAlPortapapeles);

  // Modal cerrar y agregar a lista
  document.getElementById("btnCerrarModal")?.addEventListener("click", cerrarModal);
  document.getElementById("btnModalCerrarWide")?.addEventListener("click", cerrarModal);
  document.getElementById("modalOverlay")?.addEventListener("click", (e) => {
    if (e.target.id === "modalOverlay") cerrarModal();
  });
  document.getElementById("btnModalAgregarLista")?.addEventListener("click", () => {
    const cod = document.getElementById("modalProdNombre")?.dataset.codigo;
    if (cod) {
      cambiarCantidadLista(cod, 1);
      actualizarBotonModalLista(cod);
    }
  });

  inicializarEventosCuentaDueno();
}

function inicializarEventosCuentaDueno() {
  document.getElementById("btnGateAdminLogin")?.addEventListener("click", () => abrirModalAuth(true));
  document.getElementById("btnAdminCrearCuenta")?.addEventListener("click", () => abrirModalAuth(false));
  document.getElementById("btnAdminVerTablaGlobal")?.addEventListener("click", abrirModalAdminGlobal);
  document.getElementById("btnCerrarAdminGlobal")?.addEventListener("click", () => {
    document.getElementById("modalAdminGlobalOverlay")?.classList.add("hidden");
  });
  document.getElementById("modalAdminGlobalOverlay")?.addEventListener("click", (e) => {
    if (e.target.id === "modalAdminGlobalOverlay") e.target.classList.add("hidden");
  });
  document.getElementById("txtAdminFiltroGlobal")?.addEventListener("input", renderizarContenidoAdminGlobal);
  document.getElementById("btnCerrarAuthModal")?.addEventListener("click", cerrarModalAuth);
  document.getElementById("modalAuthOverlay")?.addEventListener("click", (e) => {
    if (e.target.id === "modalAuthOverlay") cerrarModalAuth();
  });

  document.getElementById("tabAuthLogin")?.addEventListener("click", () => mostrarTabAuth("login"));
  document.getElementById("tabAuthRegister")?.addEventListener("click", () => mostrarTabAuth("register"));

  document.getElementById("formAuthLogin")?.addEventListener("submit", manejarLoginDueno);
  document.getElementById("formAuthRegister")?.addEventListener("submit", manejarRegistroDueno);

  document.getElementById("btnOwnerMenu")?.addEventListener("click", (e) => {
    e.stopPropagation();
    document.getElementById("ownerDropdown")?.classList.toggle("hidden");
  });
  document.addEventListener("click", () => {
    document.getElementById("ownerDropdown")?.classList.add("hidden");
  });
  document.getElementById("btnLogoutOwner")?.addEventListener("click", () => {
    guardarSesionDueno(null);
    estadoApp.accesoPorQR = false;
    try { sessionStorage.removeItem(SESSION_QR_KEY); } catch (e) {}
    document.getElementById("ownerDropdown")?.classList.add("hidden");
    renderizar();
    mostrarToast("👋 Sesión cerrada");
  });
}

function abrirModalAuth(loginDefault = true) {
  mostrarTabAuth(loginDefault ? "login" : "register");
  document.getElementById("authLoginError")?.classList.add("hidden");
  document.getElementById("authRegError")?.classList.add("hidden");
  document.getElementById("modalAuthOverlay")?.classList.remove("hidden");
}

function cerrarModalAuth() {
  document.getElementById("modalAuthOverlay")?.classList.add("hidden");
}

function mostrarTabAuth(modo) {
  const fLogin = document.getElementById("formAuthLogin");
  const fReg = document.getElementById("formAuthRegister");
  const tLogin = document.getElementById("tabAuthLogin");
  const tReg = document.getElementById("tabAuthRegister");
  if (modo === "login") {
    fLogin?.classList.remove("hidden");
    fReg?.classList.add("hidden");
    tLogin?.classList.add("active");
    tReg?.classList.remove("active");
  } else {
    fLogin?.classList.add("hidden");
    fReg?.classList.remove("hidden");
    tLogin?.classList.remove("active");
    tReg?.classList.add("active");
  }
}

async function sha256HexNavegador(texto) {
  const data = new TextEncoder().encode(texto || "");
  const hashBuf = await crypto.subtle.digest("SHA-256", data);
  return Array.from(new Uint8Array(hashBuf)).map((b) => b.toString(16).padStart(2, "0")).join("");
}

async function manejarLoginDueno(e) {
  e.preventDefault();
  const usuario = document.getElementById("authLoginUser").value.trim();
  const password = document.getElementById("authLoginPass").value;
  const errEl = document.getElementById("authLoginError");
  errEl.classList.add("hidden");

  // 1. Intentar autenticar directo contra SQL Server vía ServidorQR (cuando corre en servidor POS)
  try {
    const r = await fetch("/api/auth/login", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ usuario, password })
    });
    const ct = r.headers.get("content-type") || "";
    if (ct.includes("application/json")) {
      const res = await r.json();
      if (r.ok && res.ok && res.cuenta) {
        aplicarSesionDuenoExitosa(res.cuenta);
        return;
      } else {
        errEl.textContent = res.error || "Usuario o contraseña incorrectos.";
        errEl.classList.remove("hidden");
        return;
      }
    }
  } catch (ignored) {}

  // 2. Respaldo verificando contra cuentas sincronizadas desde BD en el catálogo en vivo
  const hash = await sha256HexNavegador(password);
  const cuentas = estadoApp.datosTiendas?.cuentas || [];
  const uLow = usuario.toLowerCase();
  const encontrada = cuentas.find(
    (c) => ((c.usuario && c.usuario.toLowerCase() === uLow) || (c.correo && c.correo.toLowerCase() === uLow))
      && c.passwordHash === hash
  );
  if (encontrada) {
    aplicarSesionDuenoExitosa(encontrada);
  } else {
    errEl.textContent = "Usuario o contraseña incorrectos (verifique sus datos en BD).";
    errEl.classList.remove("hidden");
  }
}

async function manejarRegistroDueno(e) {
  e.preventDefault();
  const usuario = document.getElementById("authRegUser").value.trim();
  const correo = document.getElementById("authRegEmail").value.trim();
  const password = document.getElementById("authRegPass").value;
  const nombreTienda = document.getElementById("authRegTienda").value.trim();
  const slogan = document.getElementById("authRegSlogan").value.trim();
  const errEl = document.getElementById("authRegError");
  errEl.classList.add("hidden");

  try {
    const r = await fetch("/api/auth/register", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ usuario, correo, password, nombreTienda, slogan })
    });
    const ct = r.headers.get("content-type") || "";
    if (!ct.includes("application/json")) {
      throw new Error("Para crear nuevas cuentas en SQL Server, abra la página desde el servidor de su tienda o cree la cuenta en Sistema de Tienda.");
    }
    const res = await r.json();
    if (!r.ok || !res.ok || !res.cuenta) {
      throw new Error(res.error || "No se pudo registrar la cuenta.");
    }
    await cargarDatos();
    aplicarSesionDuenoExitosa(res.cuenta);
    const nQr = res.qrsGenerados ? ` + ${res.qrsGenerados} QRs generados` : "";
    mostrarToast(`✅ Tienda creada en BD${nQr}`);
  } catch (err) {
    errEl.textContent = err.message || "Error al crear usuario.";
    errEl.classList.remove("hidden");
  }
}

function aplicarSesionDuenoExitosa(cuenta) {
  guardarSesionDueno(cuenta);
  if (cuenta.rol !== "ADMIN" && cuenta.slug && estadoApp.datosTiendas?.tiendas?.[cuenta.slug]) {
    estadoApp.tiendaActual = cuenta.slug;
  }
  cerrarModalAuth();
  renderizar();
  mostrarToast((cuenta.rol === "ADMIN" ? "🛡️ Modo Admin activo: @" : "👤 Sesión iniciada: @") + cuenta.usuario);
}

function seleccionarTiendaDesdeAdmin(slug) {
  if (estadoApp.datosTiendas?.tiendas?.[slug]) {
    estadoApp.tiendaActual = slug;
    renderizar();
    mostrarToast("🏪 Inspeccionando: " + estadoApp.datosTiendas.tiendas[slug].nombre);
  }
}

function renderizarPanelAdmin() {
  const grid = document.getElementById("adminTiendasGrid");
  const stats = document.getElementById("adminGlobalStats");
  if (!grid || !estadoApp.datosTiendas?.tiendas) return;

  const tiendas = estadoApp.datosTiendas.tiendas;
  const cuentas = estadoApp.datosTiendas.cuentas || [];
  const slugs = Object.keys(tiendas);

  let totalProds = 0;
  let totalPromos = 0;
  slugs.forEach((s) => {
    totalProds += tiendas[s].productos?.length || 0;
    totalPromos += tiendas[s].promociones?.length || 0;
  });
  if (stats) {
    stats.textContent = `${slugs.length} tiendas • ${cuentas.length} cuentas • ${totalPromos} promos`;
  }

  grid.innerHTML = slugs
    .map((slug) => {
      const t = tiendas[slug];
      const cta = cuentas.find((c) => c.slug === slug);
      const numP = t.productos?.length || 0;
      const numPr = t.promociones?.length || 0;
      const activo = slug === estadoApp.tiendaActual ? "active-admin-store" : "";
      const rolLbl = cta ? (cta.rol || "DUENO") : "TIENDA";

      return `
      <div class="admin-store-row ${activo}">
        <div>
          <div style="font-weight: 800; font-size: 13px; color: #1e1b4b;">🏪 ${t.nombre}</div>
          <div style="font-size: 11px; color: #5b21b6; margin-top: 2px;">${rolLbl} • ${numP} prods • ${numPr} promos</div>
        </div>
        <button class="admin-store-btn" onclick="seleccionarTiendaDesdeAdmin('${slug}')">
          ${slug === estadoApp.tiendaActual ? "Viendo ✓" : "Ver Tienda ➔"}
        </button>
      </div>`;
    })
    .join("");
}

function abrirModalAdminGlobal() {
  document.getElementById("txtAdminFiltroGlobal").value = "";
  renderizarContenidoAdminGlobal();
  document.getElementById("modalAdminGlobalOverlay")?.classList.remove("hidden");
}

function renderizarContenidoAdminGlobal() {
  const cont = document.getElementById("adminGlobalContenido");
  if (!cont || !estadoApp.datosTiendas) return;
  const q = (document.getElementById("txtAdminFiltroGlobal")?.value || "").toLowerCase().trim();
  const tiendas = estadoApp.datosTiendas.tiendas || {};
  const cuentas = estadoApp.datosTiendas.cuentas || [];

  let html = `<h4 style="font-size:13px;color:#4c1d95;margin-bottom:6px;">🏪 Tiendas Registradas (${cuentas.length})</h4>`;
  html += `<table class="admin-table"><thead><tr><th>Rol</th><th>Tienda</th><th>Identificador QR</th></tr></thead><tbody>`;
  cuentas.forEach((c) => {
    html += `<tr><td>${c.rol || "DUENO"}</td><td><b>${c.nombreTienda}</b></td><td><code>${c.slug}</code></td></tr>`;
  });
  html += `</tbody></table>`;

  html += `<h4 style="font-size:13px;color:#4c1d95;margin:14px 0 6px;">🏷️ Promociones Activas en Todas las Tiendas</h4>`;
  html += `<table class="admin-table"><thead><tr><th>Tienda</th><th>Tipo</th><th>Promoción</th></tr></thead><tbody>`;
  Object.keys(tiendas).forEach((slug) => {
    const t = tiendas[slug];
    (t.promociones || []).forEach((pr) => {
      html += `<tr><td>${t.nombre}</td><td><b>${pr.tipo}</b></td><td>${pr.titulo}</td></tr>`;
    });
  });
  html += `</tbody></table>`;

  html += `<h4 style="font-size:13px;color:#4c1d95;margin:14px 0 6px;">📦 Catálogo Global (Muestra / Filtro por Tienda)</h4>`;
  html += `<table class="admin-table"><thead><tr><th>Tienda</th><th>Producto</th><th>Precio</th><th>Stock</th></tr></thead><tbody>`;
  let mostrados = 0;
  for (const slug of Object.keys(tiendas)) {
    const t = tiendas[slug];
    for (const p of (t.productos || [])) {
      const txt = (t.nombre + " " + p.nombre + " " + p.categoria + " " + p.codigoBarras).toLowerCase();
      if (q && !txt.includes(q)) continue;
      html += `<tr><td>${t.nombre}</td><td>${p.nombre}</td><td><b>$${Number(p.precio).toFixed(2)}</b></td><td>${p.stock ?? 0}</td></tr>`;
      mostrados++;
      if (mostrados >= 120) break;
    }
    if (mostrados >= 120) break;
  }
  html += `</tbody></table>`;
  if (mostrados >= 120) {
    html += `<p style="font-size:11px;color:#64748b;margin-top:6px;">Mostrando primeros 120 resultados. Usa el buscador de arriba para filtrar un producto específico.</p>`;
  }
  cont.innerHTML = html;
}

function switchTab(num) {
  estadoApp.tabActual = num;
  const btnP = document.getElementById("btnTabProductos");
  const btnL = document.getElementById("btnTabLista");
  const btnM = document.getElementById("btnTabPromos");
  const secP = document.getElementById("seccionProductos");
  const secL = document.getElementById("seccionLista");
  const secM = document.getElementById("seccionPromociones");

  [btnP, btnL, btnM].forEach((b) => b?.classList.remove("active"));
  [secP, secL, secM].forEach((s) => s?.classList.add("hidden"));

  if (num === 1) {
    btnP?.classList.add("active");
    secP?.classList.remove("hidden");
  } else if (num === 2) {
    btnL?.classList.add("active");
    secL?.classList.remove("hidden");
  } else {
    btnM?.classList.add("active");
    secM?.classList.remove("hidden");
  }

  actualizarBarraFlotante();
}

function renderizar() {
  const infoTienda = estadoApp.datosTiendas?.tiendas[estadoApp.tiendaActual];
  if (!infoTienda) return;

  const tieneSesion = Boolean(estadoApp.sesionDueno && (estadoApp.sesionDueno.rol || estadoApp.sesionDueno.usuario));
  const esAdmin = estadoApp.sesionDueno?.rol === "ADMIN";
  const accesoPermitido = tieneSesion || estadoApp.accesoPorQR;

  const gateEl = document.getElementById("qrOnlyGate");
  const mainEl = document.getElementById("portalMainContent");
  const adminPanel = document.getElementById("adminPanelOverview");
  const corner = document.getElementById("ownerAccountCorner");

  if (!accesoPermitido) {
    document.getElementById("nombreTienda").textContent = "🏪 Sistema de Tienda";
    document.getElementById("sloganTienda").textContent = "Verificador Oficial de Precios mediante Código QR";
    document.title = "Sistema de Tienda — Acceso con QR";
    corner?.classList.add("hidden");
    adminPanel?.classList.add("hidden");
    mainEl?.classList.add("hidden");
    document.getElementById("floatingBar")?.classList.add("hidden");
    gateEl?.classList.remove("hidden");
    return;
  }

  gateEl?.classList.add("hidden");
  mainEl?.classList.remove("hidden");

  const nombreMostrar = (tieneSesion && !esAdmin && estadoApp.sesionDueno.nombreTienda)
    ? estadoApp.sesionDueno.nombreTienda
    : infoTienda.nombre;
  const sloganMostrar = (tieneSesion && !esAdmin && estadoApp.sesionDueno.slogan)
    ? estadoApp.sesionDueno.slogan
    : infoTienda.slogan;

  document.getElementById("nombreTienda").textContent = "🏪 " + nombreMostrar.replace(/^🏪\s*/, "");
  document.getElementById("sloganTienda").textContent = sloganMostrar;
  document.title = nombreMostrar.replace(/^🏪\s*/, "") + " — Portal de Precios";

  // Mostrar insignia arriba a la izquierda únicamente cuando Admin o dueño inició sesión
  if (corner) {
    if (tieneSesion) {
      corner.classList.remove("hidden");
      const lblU = document.getElementById("lblOwnerUser");
      const lblS = document.getElementById("lblOwnerStore");
      if (lblU) lblU.textContent = esAdmin ? "🛡️ Modo Admin" : "🏪 Vista Privada";
      if (lblS) lblS.textContent = esAdmin ? "Administrador General" : (estadoApp.sesionDueno.nombreTienda || infoTienda.nombre);
    } else {
      corner.classList.add("hidden");
    }
  }

  if (adminPanel) {
    if (esAdmin) {
      adminPanel.classList.remove("hidden");
      renderizarPanelAdmin();
    } else {
      adminPanel.classList.add("hidden");
    }
  }

  const numPromos = obtenerPromosVigentesTienda(infoTienda).length;
  document.getElementById("badgeNumPromos").textContent = `(${numPromos})`;

  renderizarProductos();
  renderizarListaVirtual();
  renderizarPromociones();
  switchTab(estadoApp.tabActual);
}

function obtenerInfoTienda() {
  return estadoApp.datosTiendas?.tiendas[estadoApp.tiendaActual] || { productos: [], promociones: [] };
}

function buscarProductoEnTienda(clave) {
  if (!clave) return null;
  const c = String(clave).trim().toLowerCase();
  const prods = obtenerInfoTienda().productos || [];
  return (
    prods.find(
      (p) =>
        (p.codigoQr && p.codigoQr.toLowerCase() === c) ||
        (p.codigoBarras && p.codigoBarras.toLowerCase() === c)
    ) || null
  );
}

function obtenerCodigosPromo(pr) {
  if (!pr) return [];
  if (Array.isArray(pr.productosAfectados)) {
    return pr.productosAfectados.map((s) => String(s).trim()).filter(Boolean);
  }
  if (typeof pr.productosAfectados === "string" && pr.productosAfectados.trim()) {
    return pr.productosAfectados.split(",").map((s) => s.trim()).filter(Boolean);
  }
  return [];
}

function parsePrecioNumero(val) {
  if (typeof val === "number") return isNaN(val) ? 0 : val;
  if (!val) return 0;
  const limpio = String(val).replace(/[^0-9.]/g, "");
  const num = parseFloat(limpio);
  return isNaN(num) ? 0 : num;
}

function extraerPorcentajeTexto(texto) {
  if (!texto) return 0;
  const m = String(texto).match(/(\d+(?:\.\d+)?)\s*%/);
  return m ? parseFloat(m[1]) || 0 : 0;
}

function esPromoVigente(pr) {
  if (!pr) return false;
  if (!pr.fechaFin) return true;
  const fin = String(pr.fechaFin).slice(0, 10);
  const now = new Date();
  const y = now.getFullYear();
  const m = String(now.getMonth() + 1).padStart(2, "0");
  const d = String(now.getDate()).padStart(2, "0");
  return `${y}-${m}-${d}` <= fin;
}

function obtenerPromosVigentesTienda(infoTienda) {
  const info = infoTienda || obtenerInfoTienda();
  return (info.promociones || []).filter(esPromoVigente);
}

// Motor de cálculo de la Lista Virtual (idéntico al motor de caja en Java)
function calcularEstimadoListaVirtual() {
  const infoTienda = obtenerInfoTienda();
  const prodsCatalogo = infoTienda.productos || [];
  const promos = obtenerPromosVigentesTienda(infoTienda);

  const partidas = [];
  const mapaPartidas = {};

  for (const [codigoQr, cantRaw] of Object.entries(estadoApp.listaVirtual)) {
    const qty = parseInt(cantRaw, 10) || 0;
    if (qty <= 0) continue;
    const prod = buscarProductoEnTienda(codigoQr);
    if (!prod) continue;

    const regularSub = Math.round(qty * prod.precio * 100) / 100;
    const item = {
      prod,
      qty,
      regularSub,
      finalSub: regularSub,
      promosLinea: []
    };
    partidas.push(item);
    mapaPartidas[prod.codigoQr.toUpperCase()] = item;
    if (prod.codigoBarras) {
      mapaPartidas[prod.codigoBarras.toUpperCase()] = item;
    }
  }

  const buscarEnLista = (cod) => {
    if (!cod) return null;
    const key = String(cod).trim().toUpperCase();
    if (mapaPartidas[key]) return mapaPartidas[key];
    const p = buscarProductoEnTienda(cod);
    if (p && mapaPartidas[p.codigoQr.toUpperCase()]) return mapaPartidas[p.codigoQr.toUpperCase()];
    return null;
  };

  let totalDescuento = 0;
  const promosAplicadas = [];
  const tips = [];

  for (const pr of promos) {
    const tipo = (pr.tipo || "").trim().toUpperCase();
    const codigos = obtenerCodigosPromo(pr);
    if (codigos.length === 0) continue;

    if (tipo === "COMBO" && codigos.length >= 2) {
      const itemA = buscarEnLista(codigos[0]);
      const itemB = buscarEnLista(codigos[1]);

      if (itemA && itemB && itemA !== itemB) {
        const pares = Math.min(itemA.qty, itemB.qty);
        if (pares > 0) {
          const regularPair = itemA.prod.precio + itemB.prod.precio;
          const precioCombo = parsePrecioNumero(pr.precioCombo);
          if (precioCombo > 0 && precioCombo < regularPair) {
            const ahorro = Math.round((regularPair - precioCombo) * pares * 100) / 100;
            totalDescuento += ahorro;
            itemB.finalSub = Math.max(0, Math.round((itemB.finalSub - ahorro) * 100) / 100);
            itemA.promosLinea.push(`COMBO x${pares}`);
            itemB.promosLinea.push(`COMBO (-$${ahorro.toFixed(2)})`);
            promosAplicadas.push({ titulo: `${pr.titulo} (x${pares})`, ahorro });
          }
        }
      }

      // Tip inteligente si tiene uno pero le falta emparejar el otro
      const prodA = buscarProductoEnTienda(codigos[0]);
      const prodB = buscarProductoEnTienda(codigos[1]);
      if (prodA && prodB) {
        const qtyA = itemA ? itemA.qty : 0;
        const qtyB = itemB ? itemB.qty : 0;
        const precioCombo = parsePrecioNumero(pr.precioCombo);
        const regularPair = prodA.precio + prodB.precio;
        const ahorroCombo = regularPair - precioCombo;
        if (precioCombo > 0 && ahorroCombo > 0) {
          if (qtyA > qtyB) {
            const costoExtra = Math.max(0, precioCombo - prodA.precio);
            tips.push({
              codigoAgregar: prodB.codigoQr,
              texto: `Tienes <strong>${prodA.nombre}</strong>: agrega <strong>${prodB.nombre}</strong> por solo +$${costoExtra.toFixed(2)} y llévate el combo (ahorras $${ahorroCombo.toFixed(2)}).`,
              btnTexto: `+ Agregar`
            });
          } else if (qtyB > qtyA) {
            tips.push({
              codigoAgregar: prodA.codigoQr,
              texto: `Tienes <strong>${prodB.nombre}</strong>: agrega <strong>${prodA.nombre}</strong> y activa el combo por $${precioCombo.toFixed(2)} (ahorras $${ahorroCombo.toFixed(2)}).`,
              btnTexto: `+ Agregar`
            });
          }
        }
      }
    } else if (tipo === "2X1") {
      for (const cod of codigos) {
        const item = buscarEnLista(cod);
        if (item) {
          const gratis = Math.floor(item.qty / 2);
          if (gratis > 0) {
            const ahorro = Math.round(gratis * item.prod.precio * 100) / 100;
            totalDescuento += ahorro;
            item.finalSub = Math.max(0, Math.round((item.finalSub - ahorro) * 100) / 100);
            item.promosLinea.push(`2x1 (-$${ahorro.toFixed(2)})`);
            promosAplicadas.push({ titulo: `2x1 ${item.prod.nombre}`, ahorro });
          }
          if (item.qty % 2 === 1) {
            tips.push({
              codigoAgregar: item.prod.codigoQr,
              texto: `¡<strong>${item.prod.nombre}</strong> está al <strong>2x1</strong>! Lleva 1 más completamente GRATIS ($0.00 extra).`,
              btnTexto: `+ 1 Gratis`
            });
          }
        }
      }
    } else if (tipo === "3X2") {
      for (const cod of codigos) {
        const item = buscarEnLista(cod);
        if (item) {
          const gratis = Math.floor(item.qty / 3);
          if (gratis > 0) {
            const ahorro = Math.round(gratis * item.prod.precio * 100) / 100;
            totalDescuento += ahorro;
            item.finalSub = Math.max(0, Math.round((item.finalSub - ahorro) * 100) / 100);
            item.promosLinea.push(`3x2 (-$${ahorro.toFixed(2)})`);
            promosAplicadas.push({ titulo: `3x2 ${item.prod.nombre}`, ahorro });
          }
          if (item.qty % 3 === 2) {
            tips.push({
              codigoAgregar: item.prod.codigoQr,
              texto: `¡<strong>${item.prod.nombre}</strong> está al <strong>3x2</strong>! Agrega la 3ra pieza GRATIS.`,
              btnTexto: `+ 1 Gratis`
            });
          }
        }
      }
    } else if (tipo === "DESCUENTO") {
      for (const cod of codigos) {
        const item = buscarEnLista(cod);
        if (item) {
          const pUnit = item.prod.precio;
          const pNum = parsePrecioNumero(pr.precioCombo);
          let ahorroUnit = 0;
          if (pNum > 0 && pNum < pUnit) {
            ahorroUnit = pUnit - pNum;
          } else {
            const pct = extraerPorcentajeTexto(`${pr.titulo} ${pr.detalle}`);
            if (pct > 0) ahorroUnit = pUnit * (pct / 100);
          }
          if (ahorroUnit > 0) {
            const ahorro = Math.round(ahorroUnit * item.qty * 100) / 100;
            totalDescuento += ahorro;
            item.finalSub = Math.max(0, Math.round((item.finalSub - ahorro) * 100) / 100);
            item.promosLinea.push(`${pr.titulo} (-$${ahorro.toFixed(2)})`);
            promosAplicadas.push({ titulo: pr.titulo, ahorro });
          }
        }
      }
    } else if (tipo === "PRECIO ESPECIAL" || tipo === "LIQUIDACIÓN") {
      for (const cod of codigos) {
        const item = buscarEnLista(cod);
        if (item) {
          const pUnit = item.prod.precio;
          const pNum = parsePrecioNumero(pr.precioCombo);
          if (pNum > 0 && pNum < pUnit) {
            const ahorro = Math.round((pUnit - pNum) * item.qty * 100) / 100;
            totalDescuento += ahorro;
            item.finalSub = Math.max(0, Math.round((item.finalSub - ahorro) * 100) / 100);
            item.promosLinea.push(`Precio Especial (-$${ahorro.toFixed(2)})`);
            promosAplicadas.push({ titulo: pr.titulo, ahorro });
          }
        }
      }
    }
  }

  let subtotalRegular = 0;
  let totalFinal = 0;
  let totalPiezas = 0;
  for (const item of partidas) {
    subtotalRegular += item.regularSub;
    totalFinal += item.finalSub;
    totalPiezas += item.qty;
  }

  subtotalRegular = Math.round(subtotalRegular * 100) / 100;
  totalFinal = Math.round(totalFinal * 100) / 100;
  totalDescuento = Math.round((subtotalRegular - totalFinal) * 100) / 100;

  return {
    partidas,
    totalPiezas,
    subtotalRegular,
    totalDescuento,
    totalFinal,
    promosAplicadas,
    tips
  };
}

function cambiarCantidadLista(codigoQr, delta, e) {
  if (e) e.stopPropagation();
  const prod = buscarProductoEnTienda(codigoQr);
  if (!prod) return;

  const key = prod.codigoQr;
  const actual = parseInt(estadoApp.listaVirtual[key], 10) || 0;
  const nuevo = Math.max(0, actual + delta);

  if (nuevo === 0) {
    delete estadoApp.listaVirtual[key];
  } else {
    estadoApp.listaVirtual[key] = nuevo;
  }

  guardarListaEnStorage();
  renderizarProductos();
  renderizarListaVirtual();
  actualizarBarraFlotante();

  if (delta > 0) {
    mostrarToast(`✅ +1 ${prod.nombre} en tu lista`);
  }
}

function agregarPromoALista(index) {
  const promos = obtenerPromosVigentesTienda();
  const pr = promos[index];
  if (!pr) return;

  const codigos = obtenerCodigosPromo(pr);
  if (codigos.length === 0) {
    mostrarToast("ℹ️ Esta promoción aplica directamente en mostrador");
    return;
  }

  const tipo = (pr.tipo || "").toUpperCase();
  let agregados = 0;

  if (tipo === "2X1") {
    const p = buscarProductoEnTienda(codigos[0]);
    if (p) {
      estadoApp.listaVirtual[p.codigoQr] = (estadoApp.listaVirtual[p.codigoQr] || 0) + 2;
      agregados = 2;
    }
  } else if (tipo === "3X2") {
    const p = buscarProductoEnTienda(codigos[0]);
    if (p) {
      estadoApp.listaVirtual[p.codigoQr] = (estadoApp.listaVirtual[p.codigoQr] || 0) + 3;
      agregados = 3;
    }
  } else {
    for (const cod of codigos) {
      const p = buscarProductoEnTienda(cod);
      if (p) {
        estadoApp.listaVirtual[p.codigoQr] = (estadoApp.listaVirtual[p.codigoQr] || 0) + 1;
        agregados++;
      }
    }
  }

  if (agregados > 0) {
    guardarListaEnStorage();
    renderizar();
    switchTab(2);
    mostrarToast(`🎉 ¡Promoción agregada a tu lista virtual!`);
  }
}

function mostrarToast(msg) {
  const el = document.getElementById("toastMsg");
  if (!el) return;
  el.textContent = msg;
  el.classList.remove("hidden");
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => el.classList.add("hidden"), 2200);
}

function renderizarProductos() {
  const container = document.getElementById("listaProductos");
  if (!container) return;

  const infoTienda = obtenerInfoTienda();
  const prods = infoTienda.productos || [];

  const filtrados = prods.filter((p) => {
    const catProd = (p.categoria || "").toUpperCase();
    const matchCat =
      estadoApp.filtroCategoria === "TODOS" ||
      catProd.includes(estadoApp.filtroCategoria.toUpperCase());
    const matchTxt =
      estadoApp.busqueda === "" ||
      p.nombre.toLowerCase().includes(estadoApp.busqueda) ||
      catProd.toLowerCase().includes(estadoApp.busqueda) ||
      (p.codigoBarras && p.codigoBarras.includes(estadoApp.busqueda));
    return matchCat && matchTxt;
  });

  if (filtrados.length === 0) {
    container.innerHTML = `
      <div style="text-align: center; padding: 35px 20px; background: white; border-radius: 14px; border: 1px solid #e2e8f0;">
        <p style="font-size: 26px;">🔍</p>
        <p style="font-weight: 700; color: #334155; margin-top: 8px;">No se encontraron productos</p>
        <p style="font-size: 13px; color: #64748b; margin-top: 4px;">Intenta con otra palabra clave o categoría</p>
      </div>`;
    return;
  }

  container.innerHTML = filtrados
    .map((p) => {
      let promoPill = "";
      if (p.promo === "COMBO") promoPill = `<span class="badge-promo-pill badge-combo">COMBO</span>`;
      else if (p.promo === "2X1") promoPill = `<span class="badge-promo-pill badge-2x1">2X1</span>`;
      else if (p.promo === "3X2") promoPill = `<span class="badge-promo-pill badge-2x1">3X2</span>`;
      else if (p.promo) promoPill = `<span class="badge-promo-pill badge-desc">${p.promo}</span>`;

      const imgSrc = resolverImagen(p.imagen);
      const cantEnLista = parseInt(estadoApp.listaVirtual[p.codigoQr], 10) || 0;
      const stockBadge = p.disponible === false
        ? `<span class="badge-stock" style="background:#fee2e2;color:#b91c1c;">● Agotado</span>`
        : `<span class="badge-stock">● En existencia (${p.stock ?? ""})</span>`;

      const controlHtml = cantEnLista > 0
        ? `<div class="qty-stepper" onclick="event.stopPropagation()">
             <button class="qty-btn" onclick="cambiarCantidadLista('${p.codigoQr}', -1, event)">−</button>
             <span class="qty-val">${cantEnLista}</span>
             <button class="qty-btn" onclick="cambiarCantidadLista('${p.codigoQr}', 1, event)">+</button>
           </div>`
        : `<button class="btn-card-add" onclick="cambiarCantidadLista('${p.codigoQr}', 1, event)">+ Lista</button>`;

      return `
      <div class="product-card" id="card-${p.codigoQr}" onclick="abrirFichaProducto('${p.codigoQr}')">
        <div class="prod-thumb-wrapper">
          <img src="${imgSrc}" alt="${p.nombre}" class="prod-thumb-img" onerror="this.src='img/placeholder.svg';">
        </div>
        <div class="prod-info">
          <div class="prod-title">${p.nombre} ${promoPill}</div>
          <div class="prod-sub">${p.categoria} • ${p.contenido}</div>
          ${stockBadge}
        </div>
        <div class="prod-right-col">
          <div class="prod-price">$${p.precio.toFixed(2)}</div>
          ${controlHtml}
        </div>
      </div>`;
    })
    .join("");
}

function renderizarListaVirtual() {
  const est = calcularEstimadoListaVirtual();

  // Actualizar badge del tab
  const badge = document.getElementById("badgeNumLista");
  if (badge) {
    if (est.totalPiezas > 0) {
      badge.textContent = est.totalPiezas;
      badge.classList.remove("hidden");
    } else {
      badge.classList.add("hidden");
    }
  }

  const btnVaciar = document.getElementById("btnVaciarLista");
  const contItems = document.getElementById("contenidoListaVirtual");
  const contTips = document.getElementById("contenedorTipsAhorro");
  const contDesglose = document.getElementById("desglosePromosLista");
  const contResumen = document.getElementById("resumenTotalLista");
  const estadoPresEl = document.getElementById("estadoPresupuesto");

  if (!contItems) return;

  // Presupuesto check
  const presNum = parseFloat(estadoApp.presupuesto);
  if (estadoPresEl) {
    if (!isNaN(presNum) && presNum > 0 && est.totalPiezas > 0) {
      estadoPresEl.classList.remove("hidden", "budget-ok", "budget-short");
      const dif = Math.round((presNum - est.totalFinal) * 100) / 100;
      if (dif >= 0) {
        estadoPresEl.classList.add("budget-ok");
        estadoPresEl.textContent = `✅ ¡Sí te alcanza! Te sobran $${dif.toFixed(2)} MXN de tu presupuesto.`;
      } else {
        estadoPresEl.classList.add("budget-short");
        estadoPresEl.textContent = `⚠️ Te faltan $${Math.abs(dif).toFixed(2)} MXN. Ajusta cantidades o quita un producto antes de ir.`;
      }
    } else {
      estadoPresEl.classList.add("hidden");
    }
  }

  if (est.partidas.length === 0) {
    btnVaciar?.classList.add("hidden");
    contTips?.classList.add("hidden");
    contDesglose?.classList.add("hidden");
    contResumen?.classList.add("hidden");
    contItems.innerHTML = `
      <div style="text-align: center; padding: 36px 20px; background: white; border-radius: 16px; border: 1.5px dashed #cbd5e1;">
        <p style="font-size: 34px;">🛒</p>
        <p style="font-weight: 800; color: #0f172a; margin-top: 8px; font-size: 16px;">Tu lista virtual está vacía</p>
        <p style="font-size: 13px; color: #64748b; margin-top: 5px; line-height: 1.4;">Selecciona productos del Catálogo o de Promociones para calcular tu cuenta estimada antes de ir a la tienda.</p>
        <button onclick="switchTab(1)" style="margin-top: 14px; background: #10b981; color: white; border: none; padding: 11px 18px; border-radius: 11px; font-weight: 800; font-size: 13.5px; cursor: pointer;">📦 Explorar Catálogo</button>
      </div>`;
    actualizarBarraFlotante(est);
    return;
  }

  btnVaciar?.classList.remove("hidden");

  // Tips de ahorro
  if (contTips) {
    if (est.tips.length > 0) {
      contTips.classList.remove("hidden");
      contTips.innerHTML = est.tips
        .map(
          (t) => `
          <div class="tip-card">
            <div class="tip-text">💡 ${t.texto}</div>
            <button class="btn-tip-add" onclick="cambiarCantidadLista('${t.codigoAgregar}', 1)">${t.btnTexto}</button>
          </div>`
        )
        .join("");
    } else {
      contTips.classList.add("hidden");
      contTips.innerHTML = "";
    }
  }

  // Tarjetas de artículos en la lista
  contItems.innerHTML = est.partidas
    .map((item) => {
      const p = item.prod;
      const tieneDesc = item.finalSub < item.regularSub;
      const stockWarn = (typeof p.stock === "number" && item.qty > p.stock)
        ? `<div style="font-size:10.5px; color:#dc2626; font-weight:700; margin-top:2px;">⚠️ En tienda quedan ${p.stock} piezas</div>`
        : "";
      const promoTags = item.promosLinea.length > 0
        ? item.promosLinea.map((txt) => `<span class="vlist-promo-tag">🏷️ ${txt}</span>`).join(" ")
        : "";

      return `
      <div class="vlist-card">
        <div class="prod-thumb-wrapper" onclick="abrirFichaProducto('${p.codigoQr}')" style="cursor:pointer;">
          <img src="${resolverImagen(p.imagen)}" alt="${p.nombre}" class="prod-thumb-img" onerror="this.src='img/placeholder.svg';">
        </div>
        <div class="prod-info">
          <div style="font-weight: 800; font-size: 14px; color: #0f172a;">${p.nombre}</div>
          <div style="font-size: 12px; color: #64748b;">$${p.precio.toFixed(2)} c/u • ${p.contenido}</div>
          ${promoTags}
          ${stockWarn}
          <div style="display:flex; align-items:center; gap:6px; margin-top:7px;">
            <div class="qty-stepper">
              <button class="qty-btn" onclick="cambiarCantidadLista('${p.codigoQr}', -1)">−</button>
              <span class="qty-val">${item.qty}</span>
              <button class="qty-btn" onclick="cambiarCantidadLista('${p.codigoQr}', 1)">+</button>
            </div>
            <button class="btn-remove-item" title="Quitar producto" onclick="cambiarCantidadLista('${p.codigoQr}', -${item.qty})">✕</button>
          </div>
        </div>
        <div class="vlist-prices">
          ${tieneDesc ? `<div class="vlist-sub-old">$${item.regularSub.toFixed(2)}</div>` : ""}
          <div class="vlist-sub-new">$${item.finalSub.toFixed(2)}</div>
        </div>
      </div>`;
    })
    .join("");

  // Desglose de promos aplicadas
  if (contDesglose) {
    if (est.promosAplicadas.length > 0) {
      contDesglose.classList.remove("hidden");
      contDesglose.innerHTML = `
        <div class="applied-promos-title">🎉 Promociones aplicadas automáticamente</div>
        ${est.promosAplicadas
          .map(
            (pa) => `
            <div class="applied-promo-line">
              <span>${pa.titulo}</span>
              <span>-$${pa.ahorro.toFixed(2)}</span>
            </div>`
          )
          .join("")}`;
    } else {
      contDesglose.classList.add("hidden");
      contDesglose.innerHTML = "";
    }
  }

  // Totales finales
  if (contResumen) {
    contResumen.classList.remove("hidden");
    document.getElementById("resumenNumPiezas").textContent = est.totalPiezas;
    document.getElementById("resumenSubtotal").textContent = `$${est.subtotalRegular.toFixed(2)}`;
    document.getElementById("resumenTotalFinal").textContent = `$${est.totalFinal.toFixed(2)} MXN`;

    const rowDesc = document.getElementById("rowDescuentoLista");
    if (est.totalDescuento > 0) {
      rowDesc?.classList.remove("hidden");
      document.getElementById("resumenDescuento").textContent = `-$${est.totalDescuento.toFixed(2)}`;
    } else {
      rowDesc?.classList.add("hidden");
    }
  }

  actualizarBarraFlotante(est);
}

function actualizarBarraFlotante(estPrecalc) {
  const bar = document.getElementById("floatingBar");
  if (!bar) return;

  const est = estPrecalc || calcularEstimadoListaVirtual();
  // Ocultar barra flotante si está vacía o si ya estamos viendo la pestaña "Mi Lista"
  if (est.totalPiezas === 0 || estadoApp.tabActual === 2) {
    bar.classList.add("hidden");
    return;
  }

  bar.classList.remove("hidden");
  document.getElementById("floatItemCount").textContent =
    est.totalPiezas === 1 ? "🛒 1 artículo" : `🛒 ${est.totalPiezas} artículos`;
  document.getElementById("floatTotalVal").textContent = `$${est.totalFinal.toFixed(2)}`;

  const savPill = document.getElementById("floatSavingPill");
  if (savPill) {
    if (est.totalDescuento > 0) {
      savPill.textContent = `Ahorras $${est.totalDescuento.toFixed(2)}`;
      savPill.classList.remove("hidden");
    } else {
      savPill.classList.add("hidden");
    }
  }

  const budPill = document.getElementById("floatBudgetPill");
  const presNum = parseFloat(estadoApp.presupuesto);
  if (budPill) {
    if (!isNaN(presNum) && presNum > 0) {
      budPill.classList.remove("hidden", "float-budget-ok", "float-budget-short");
      const dif = presNum - est.totalFinal;
      if (dif >= 0) {
        budPill.classList.add("float-budget-ok");
        budPill.textContent = "✅ Te alcanza";
      } else {
        budPill.classList.add("float-budget-short");
        budPill.textContent = `Faltan $${Math.abs(dif).toFixed(2)}`;
      }
    } else {
      budPill.classList.add("hidden");
    }
  }
}

async function copiarListaAlPortapapeles() {
  const est = calcularEstimadoListaVirtual();
  if (est.partidas.length === 0) return;

  const tienda = obtenerInfoTienda().nombre || "Tiendita de la Esquina";
  let texto = `🛒 *Mi Lista — ${tienda}*\n\n`;
  for (const it of est.partidas) {
    texto += `• ${it.qty}x ${it.prod.nombre} = $${it.finalSub.toFixed(2)}\n`;
  }
  if (est.totalDescuento > 0) {
    texto += `\n🎉 Ahorro por promos: -$${est.totalDescuento.toFixed(2)}`;
  }
  texto += `\n💵 *TOTAL ESTIMADO: $${est.totalFinal.toFixed(2)} MXN*`;

  try {
    await navigator.clipboard.writeText(texto);
    mostrarToast("📋 ¡Lista copiada! Lista para pegar en WhatsApp");
  } catch (e) {
    mostrarToast("ℹ️ No se pudo copiar automáticamente");
  }
}

function renderizarPromociones() {
  const container = document.getElementById("listaPromociones");
  if (!container) return;

  const infoTienda = obtenerInfoTienda();
  const promos = obtenerPromosVigentesTienda(infoTienda);

  if (promos.length === 0) {
    container.innerHTML = `
      <div style="text-align: center; padding: 35px 20px; background: white; border-radius: 14px; border: 1px solid #e2e8f0;">
        <p style="font-size: 26px;">🏷️</p>
        <p style="font-weight: 700; color: #334155; margin-top: 8px;">No hay promociones activas este mes</p>
        <p style="font-size: 13px; color: #64748b; margin-top: 4px;">Consulta directamente en la caja de la tienda</p>
      </div>`;
    return;
  }

  container.innerHTML = promos
    .map((pr, idx) => {
      const cods = obtenerCodigosPromo(pr);
      const precioTxt = pr.precioCombo && pr.precioCombo !== "0" && pr.precioCombo !== "0.00"
        ? (String(pr.precioCombo).includes("$") ? pr.precioCombo : `$${pr.precioCombo} MXN`)
        : "Directo en Caja";

      const btnPromo = cods.length > 0
        ? `<button class="btn-promo-add-list" onclick="agregarPromoALista(${idx})">🛒 Agregar productos de esta promo a Mi Lista</button>`
        : "";
      const vigenciaTxt = pr.vigencia || (pr.fechaFin ? `Hasta ${pr.fechaFin}` : "Válido este mes");

      return `
      <div class="promo-item-card">
        <div class="promo-header-row">
          <span class="promo-type-badge ${pr.badgeClass || "badge-combo"}">${pr.tipo}</span>
          <span class="promo-ahorro-badge">📅 ${vigenciaTxt}</span>
        </div>
        <h3 class="promo-card-title">${pr.titulo}</h3>
        <p class="promo-card-detail">${pr.detalle}</p>
        <div class="promo-price-box">
          <span class="promo-price-lbl">Precio Especial</span>
          <span class="promo-price-val">${precioTxt}</span>
        </div>
        <div class="promo-ia-footer">
          🏷️ ${pr.justificacion || "Válido en mostrador"}
        </div>
        ${btnPromo}
      </div>`;
    })
    .join("");
}

function actualizarBotonModalLista(codigoQr) {
  const btn = document.getElementById("btnModalAgregarLista");
  if (!btn) return;
  const cant = parseInt(estadoApp.listaVirtual[codigoQr], 10) || 0;
  if (cant > 0) {
    btn.textContent = `🛒 Agregar otro (${cant} en tu lista)`;
  } else {
    btn.textContent = "🛒 Agregar a Mi Lista";
  }
}

function abrirFichaProducto(codigoQr) {
  if (!codigoQr) return;
  let cod = codigoQr.trim();
  if (cod.includes("codigo=")) {
    try {
      const idx = cod.indexOf("codigo=");
      cod = decodeURIComponent(cod.substring(idx + 7).split("&")[0].split("#")[0]).trim();
    } catch (e) {}
  }

  const infoTienda = obtenerInfoTienda();
  const prod = infoTienda.productos.find(
    (p) =>
      p.codigoQr.toLowerCase() === cod.toLowerCase() ||
      p.codigoBarras === cod ||
      (p.codigoQr && cod.includes(p.codigoQr))
  );
  if (!prod) return;

  document.getElementById("modalProdNombre").textContent = prod.nombre;
  document.getElementById("modalProdNombre").dataset.codigo = prod.codigoQr;
  document.getElementById("modalProdCat").textContent = prod.categoria;
  document.getElementById("modalProdContenido").textContent = prod.contenido;
  document.getElementById("modalProdPrecio").textContent = `$${prod.precio.toFixed(2)}`;

  const stockBadge = document.getElementById("modalProdStockBadge");
  if (stockBadge) {
    if (prod.disponible === false) {
      stockBadge.style.background = "#fee2e2";
      stockBadge.style.color = "#b91c1c";
      stockBadge.textContent = "● Temporalmente agotado";
    } else {
      stockBadge.style.background = "#dcfce7";
      stockBadge.style.color = "#166534";
      stockBadge.textContent = `● En existencia (${prod.stock ?? ""})`;
    }
  }

  const imgEl = document.getElementById("modalProdImg");
  if (imgEl) {
    imgEl.src = resolverImagen(prod.imagen);
    imgEl.alt = prod.nombre;
  }

  const promoBox = document.getElementById("modalPromoBox");
  const promosVigentes = obtenerPromosVigentesTienda(infoTienda);
  const promoEncontrada = promosVigentes.find((pr) =>
    obtenerCodigosPromo(pr).some(
      (c) => c.toLowerCase() === prod.codigoQr.toLowerCase() || (prod.codigoBarras && c === prod.codigoBarras)
    )
  ) || (prod.promo ? promosVigentes.find((pr) => pr.tipo === prod.promo) : null);

  if (promoEncontrada) {
    document.getElementById("modalPromoTitulo").textContent = promoEncontrada.titulo;
    const vigTxt = promoEncontrada.vigencia || (promoEncontrada.fechaFin ? `Hasta ${promoEncontrada.fechaFin}` : "");
    document.getElementById("modalPromoDetalle").textContent = vigTxt ? `${promoEncontrada.detalle} (${vigTxt})` : promoEncontrada.detalle;
    promoBox.classList.remove("hidden");
  } else {
    promoBox.classList.add("hidden");
  }

  actualizarBotonModalLista(prod.codigoQr);
  document.getElementById("modalOverlay").classList.remove("hidden");
}

function abrirFichaProductoPorCodigo(codigo) {
  switchTab(1);
  abrirFichaProducto(codigo);

  const card = document.getElementById(`card-${codigo}`);
  if (card) {
    card.classList.add("highlighted");
    card.scrollIntoView({ behavior: "smooth", block: "center" });
  }
}

function cerrarModal() {
  document.getElementById("modalOverlay").classList.add("hidden");
}
