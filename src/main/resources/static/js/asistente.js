// «Apuntar hablando»: la ventana del asistente. La voz se reconoce en el navegador (Web Speech API) y al servidor
// solo llega texto. Cada turno es un POST con CSRF que devuelve un fragmento HTML ya escapado por el servidor.
(() => {
    const dialogo = document.getElementById('asis');
    const abrirBtn = document.getElementById('asis-abrir');
    if (!dialogo || !abrirBtn) return;
    const charla = document.getElementById('asis-charla');
    const texto = document.getElementById('asis-texto');
    const micro = document.getElementById('asis-micro');
    const microTexto = document.getElementById('asis-micro-texto');
    const oyendo = document.getElementById('asis-oyendo');
    const base = dialogo.dataset.url;
    const cabecera = dialogo.dataset.csrfCabecera;
    const token = dialogo.dataset.csrf;
    const sinMovimiento = window.matchMedia('(prefers-reduced-motion: reduce)');
    let ocupado = false;

    abrirBtn.hidden = false;

    const bajar = () => charla.scrollTo({ top: charla.scrollHeight, behavior: sinMovimiento.matches ? 'auto' : 'smooth' });

    function yo(frase, via) {
        const m = document.createElement('div');
        m.className = 'msg msg--yo';
        const p = document.createElement('p');
        p.textContent = frase;
        const v = document.createElement('span');
        v.className = 'via';
        v.textContent = via;
        m.append(p, v);
        charla.append(m);
        bajar();
    }

    function apagarRespuestas() {
        charla.querySelectorAll('.respuestas button').forEach((b) => { b.disabled = true; });
    }

    async function enviar(ruta, datos) {
        if (ocupado) return;
        ocupado = true;
        apagarRespuestas();
        const pensando = document.createElement('div');
        pensando.className = 'msg msg--asis msg--pensando';
        pensando.textContent = 'Un momento…';
        charla.append(pensando);
        charla.setAttribute('aria-busy', 'true');
        bajar();
        try {
            const r = await fetch(base + ruta, {
                method: 'POST',
                credentials: 'same-origin',
                headers: { [cabecera]: token, 'Accept': 'text/html' },
                body: new URLSearchParams(datos || {}),
            });
            if (!r.ok) throw new Error(String(r.status));
            const plantilla = document.createElement('template');
            plantilla.innerHTML = await r.text();
            const turno = plantilla.content.querySelector('.turno');
            pensando.remove();
            if (turno && turno.dataset.revision === 'true') {
                charla.querySelectorAll('.confirmar').forEach((c) => c.remove());
            }
            charla.append(plantilla.content);
            const revision = turno && turno.querySelector('.confirmar h3');
            if (revision) {
                charla.scrollTop = revision.closest('.confirmar').offsetTop - charla.offsetTop - 8;
                revision.focus({ preventScroll: true });
            } else {
                bajar();
            }
        } catch (e) {
            pensando.className = 'msg msg--asis';
            pensando.textContent = 'Se ha perdido la conexión. Vuelve a cargar la página e inténtalo otra vez.';
        } finally {
            charla.removeAttribute('aria-busy');
            ocupado = false;
        }
    }

    function decir(frase, via) {
        const f = frase.trim();
        if (!f || ocupado) return;
        yo(f, via);
        enviar('/frase', { texto: f });
    }

    charla.addEventListener('click', (e) => {
        const respuesta = e.target.closest('button[data-campo]');
        if (respuesta && !respuesta.disabled) {
            yo(respuesta.dataset.etiqueta, 'Elegido');
            enviar('/respuesta', { campo: respuesta.dataset.campo, valor: respuesta.dataset.valor });
            return;
        }
        const cambiar = e.target.closest('button[data-cambiar]');
        if (cambiar) {
            cambiar.closest('.confirmar').remove();
            enviar('/cambiar', { campo: cambiar.dataset.cambiar });
            return;
        }
        const accion = e.target.closest('button[data-accion]');
        if (accion) {
            accion.closest('.confirmar').remove();
            enviar('/' + accion.dataset.accion);
        }
    });

    document.getElementById('asis-pie').addEventListener('submit', (e) => {
        e.preventDefault();
        const v = texto.value;
        texto.value = '';
        decir(v, 'Escrito');
    });

    // ---------- Voz ----------
    const Reconocimiento = window.SpeechRecognition || window.webkitSpeechRecognition;
    let rec = null;
    function ponerMicro(activo) {
        micro.setAttribute('aria-pressed', String(activo));
        microTexto.textContent = activo ? 'Parar de escuchar' : 'Hablar';
    }
    const AVISOS_MICRO = {
        'not-allowed': 'Chrome no deja usar el micrófono. Pulsa el icono a la izquierda de la dirección, permite el micrófono y vuelve a probar. Mientras, puedes escribirlo abajo.',
        'service-not-allowed': 'El navegador no deja usar el reconocimiento de voz aquí. Puedes escribirlo abajo.',
        'audio-capture': 'No encuentro ningún micrófono. Revisa que esté conectado y que el sistema deje usarlo al navegador, o escríbelo abajo.',
        'network': 'No he podido conectar con el reconocimiento de voz. Prueba otra vez o escríbelo abajo.',
        'no-speech': 'No he oído nada. Pulsa «Hablar» y prueba otra vez, o escríbelo abajo.',
        'language-not-supported': 'Este navegador no reconoce la voz en español. Puedes escribirlo abajo.'
    };

    // ¿Puede reconocer español en el propio dispositivo? Si el paquete de idioma se puede descargar, lo pide
    // para la próxima vez y, mientras, usa el reconocimiento normal del navegador.
    async function enDispositivo() {
        if (!Reconocimiento || typeof Reconocimiento.available !== 'function') return false;
        const opciones = { langs: ['es-ES'], processLocally: true };
        try {
            const estado = await Reconocimiento.available(opciones);
            if (estado === 'available') return true;
            if (estado === 'downloadable' && typeof Reconocimiento.install === 'function') {
                Reconocimiento.install(opciones).catch(() => {});
            }
        } catch (e) { /* sin información: reconocimiento normal */ }
        return false;
    }

    function escuchar(local) {
        rec = new Reconocimiento();
        rec.lang = 'es-ES';
        rec.interimResults = true;
        rec.maxAlternatives = 1;
        if ('processLocally' in rec) rec.processLocally = local;
        let final = '';
        let reintentar = false;
        rec.onstart = () => { ponerMicro(true); oyendo.innerHTML = '<strong>Escuchando…</strong> Habla cuando quieras.'; };
        rec.onresult = (e) => {
            let provisional = '';
            final = '';
            for (const r of e.results) {
                if (r.isFinal) final += r[0].transcript; else provisional += r[0].transcript;
            }
            oyendo.textContent = (final + ' ' + provisional).trim();
        };
        rec.onerror = (e) => {
            if (local && e.error === 'language-not-supported') { reintentar = true; return; }
            if (e.error === 'aborted') return;
            oyendo.textContent = AVISOS_MICRO[e.error] || 'No te he oído bien. Prueba otra vez o escríbelo abajo.';
        };
        rec.onend = () => {
            ponerMicro(false);
            rec = null;
            if (reintentar) { escuchar(false); return; }
            if (final.trim()) {
                oyendo.textContent = '';
                decir(final, 'Dicho en voz alta');
            }
        };
        try {
            rec.start();
        } catch (e) {
            rec = null;
            oyendo.textContent = 'No he podido usar el micrófono. Puedes escribirlo abajo.';
        }
    }

    let preparando = false;
    micro.addEventListener('click', async () => {
        if (!Reconocimiento) {
            oyendo.textContent = 'Este navegador no reconoce la voz: escríbelo abajo.';
            texto.focus();
            return;
        }
        if (rec) { rec.stop(); return; }
        if (preparando) return;
        preparando = true;
        const local = await enDispositivo();
        preparando = false;
        escuchar(local);
    });

    // ---------- Abrir y cerrar ----------
    abrirBtn.addEventListener('click', () => { dialogo.showModal(); texto.focus(); });
    document.getElementById('asis-cerrar').addEventListener('click', () => dialogo.close());
    dialogo.addEventListener('close', () => { if (rec) rec.abort(); abrirBtn.focus(); });
})();
