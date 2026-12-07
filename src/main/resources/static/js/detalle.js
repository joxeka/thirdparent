// Ventana de detalle del inicio: los enlaces con data-detalle cargan el detalle sin salir de la página.
// Sin JavaScript, o si la carga falla, el enlace sigue llevando al editor.
// Las acciones de dentro (hecho, material, importante) se envían sin recargar y vuelven a pintar la ventana;
// al cerrarla tras un cambio, el inicio se recarga para que sus listas cuadren.
// «Apuntar» y «Editar» cargan el formulario en la misma ventana: al guardar vuelve el detalle de lo guardado,
// con errores vuelve el formulario marcado, y «Borrar» pide confirmación y cierra la ventana.
// En la portada, data-ejemplo abre una ventana de ejemplo que ya está en la página.
(() => {
  const ventana = document.getElementById('detalle');
  let origen = null;
  let cambiado = false;

  const enfocarTitulo = (caja) => {
    const titulo = caja.querySelector('#detalle-titulo, h2');
    if (titulo) {
      titulo.setAttribute('tabindex', '-1');
      titulo.focus();
    }
  };

  const abrirVentana = (dlg) => {
    if (!dlg.open) {
      dlg.showModal();
    }
  };

  const conectarCierre = (dlg, alCerrar) => {
    dlg.addEventListener('click', (e) => {
      // Pulsar fuera de la ventana (en el fondo) o en Cancelar o la X la cierra.
      if (e.target === dlg || e.target.closest('[data-cerrar]')) {
        dlg.close();
      }
    });
    dlg.addEventListener('close', alCerrar);
  };

  // Portada: ventanas de ejemplo, ya en la página.
  document.addEventListener('click', (e) => {
    const boton = e.target.closest('[data-ejemplo]');
    if (!boton) {
      return;
    }
    const dlg = document.getElementById(boton.dataset.ejemplo);
    if (!dlg || typeof dlg.showModal !== 'function') {
      return;
    }
    if (!dlg.dataset.conectada) {
      dlg.dataset.conectada = 'si';
      conectarCierre(dlg, () => boton.focus());
    }
    abrirVentana(dlg);
    enfocarTitulo(dlg);
  });

  if (!ventana || typeof ventana.showModal !== 'function') {
    return;
  }
  const caja = ventana.querySelector('.det__contenido');

  // Si la sesión caducó, la respuesta es la página de entrar: mejor ir por el camino normal.
  const fragmento = async (respuesta) => {
    if (!respuesta.ok || new URL(respuesta.url).pathname === '/login') {
      throw new Error('sin detalle');
    }
    return respuesta.text();
  };

  const pintar = (html) => {
    caja.innerHTML = html;
    abrirVentana(ventana);
    enfocarTitulo(caja);
  };

  document.addEventListener('click', async (e) => {
    const enlace = e.target.closest('a[data-detalle]');
    if (!enlace || e.defaultPrevented || e.button !== 0 || e.metaKey || e.ctrlKey || e.shiftKey || e.altKey) {
      return;
    }
    e.preventDefault();
    if (!ventana.open) {
      origen = enlace;
    }
    try {
      pintar(await fragmento(await fetch(enlace.dataset.detalle, { credentials: 'same-origin' })));
    } catch {
      window.location.href = enlace.href;
    }
  });

  // Borrar: primero se pregunta, en la misma ventana.
  ventana.addEventListener('click', (e) => {
    const confirmar = caja.querySelector('[data-confirmar]');
    const pie = caja.querySelector('.det__pie');
    if (!confirmar || !pie) {
      return;
    }
    if (e.target.closest('[data-pedir-borrar]')) {
      confirmar.hidden = false;
      pie.hidden = true;
      confirmar.querySelector('[data-no-borrar]').focus();
    } else if (e.target.closest('[data-no-borrar]')) {
      confirmar.hidden = true;
      pie.hidden = false;
      pie.querySelector('[data-pedir-borrar]')?.focus();
    }
  });

  ventana.addEventListener('submit', async (e) => {
    const form = e.target;
    e.preventDefault();
    const botones = [...ventana.querySelectorAll('button[type="submit"]')];
    botones.forEach((b) => { b.disabled = true; });
    try {
      const respuesta = await fetch(form.action, { method: 'POST', body: new FormData(form), credentials: 'same-origin' });
      if (form.hasAttribute('data-cierra')) {
        // Borrado: no queda nada que enseñar.
        await fragmento(respuesta);
        cambiado = true;
        ventana.close();
        return;
      }
      caja.innerHTML = await fragmento(respuesta);
      cambiado = true;
      // Con errores, el foco va al primer campo que hay que corregir; al guardar, al título del detalle.
      const error = caja.querySelector('[aria-invalid="true"]');
      if (error) {
        error.focus();
        return;
      }
      if (form.id === 'ventana-form') {
        enfocarTitulo(caja);
        return;
      }
      // El foco vuelve a la misma acción, ya pintada de nuevo.
      const accion = form.getAttribute('action');
      const igual = [...caja.querySelectorAll('form')].find((f) => f.getAttribute('action') === accion);
      (igual ? igual.querySelector('button') : caja.querySelector('#detalle-titulo'))?.focus();
    } catch {
      window.location.reload();
    }
  });

  conectarCierre(ventana, () => {
    caja.innerHTML = '';
    if (cambiado) {
      window.location.reload();
      return;
    }
    origen?.focus();
    origen = null;
  });
})();
