// Convierte la lista de etapas en pestañas. Sin JavaScript, la lista se ve entera.
(() => {
  const seccion = document.querySelector('.etapas');
  if (!seccion) return;
  const selector = seccion.querySelector('[role="tablist"]');
  const pestanas = [...selector.querySelectorAll('[role="tab"]')];
  const paneles = pestanas.map((p) => document.getElementById(p.getAttribute('aria-controls')));

  // Con pestañas, la lista deja de ser lista: sus elementos pasan a ser paneles.
  paneles[0].parentElement.setAttribute('role', 'presentation');

  paneles.forEach((panel, i) => {
    panel.setAttribute('role', 'tabpanel');
    panel.setAttribute('aria-labelledby', pestanas[i].id);
    panel.tabIndex = 0;
  });

  const elegir = (i, enfocar) => {
    pestanas.forEach((p, j) => {
      const activa = i === j;
      p.setAttribute('aria-selected', String(activa));
      p.tabIndex = activa ? 0 : -1;
      paneles[j].hidden = !activa;
    });
    if (enfocar) pestanas[i].focus();
  };

  pestanas.forEach((p, i) => {
    p.addEventListener('click', () => elegir(i, false));
    p.addEventListener('keydown', (e) => {
      const n = pestanas.length;
      if (e.key === 'ArrowRight') { e.preventDefault(); elegir((i + 1) % n, true); }
      if (e.key === 'ArrowLeft') { e.preventDefault(); elegir((i - 1 + n) % n, true); }
      if (e.key === 'Home') { e.preventDefault(); elegir(0, true); }
      if (e.key === 'End') { e.preventDefault(); elegir(n - 1, true); }
    });
  });

  selector.hidden = false;
  seccion.classList.add('etapas--pestanas');
  elegir(0, false);
})();
