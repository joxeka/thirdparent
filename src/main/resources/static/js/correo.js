// Mientras se leen los correos, mira cada 10 segundos si la lectura ha terminado y lo avisa
// sin recargar la página, para no mover al usuario de donde está (WCAG 2.2.1).
(() => {
  const aviso = document.querySelector('[data-correo="terminado"]');
  if (!aviso) return;
  const url = window.location.pathname;
  const otraVez = () => window.setTimeout(mirar, 10000);

  async function mirar() {
    try {
      const respuesta = await fetch(url, { credentials: 'same-origin', headers: { Accept: 'text/html' } });
      // Si la sesión ha caducado, la respuesta es la página de entrar: no se avisa de nada.
      if (!respuesta.ok || respuesta.redirected) return;
      const pagina = new DOMParser().parseFromString(await respuesta.text(), 'text/html');
      if (pagina.querySelector('[data-leyendo]')) return otraVez();

      const enlace = document.createElement('a');
      enlace.href = url;
      enlace.textContent = 'Ver lo que he apuntado';
      aviso.replaceChildren('He terminado de leer el correo. ', enlace, '.');
      document.querySelector('[data-leyendo]')?.replaceChildren('Acaba de terminar');
    } catch {
      otraVez();
    }
  }

  otraVez();
})();
