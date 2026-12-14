// Botón "Mostrar / Ocultar" para los campos marcados con data-clave.
// Se agrega por JavaScript: sin JS el campo sigue funcionando como contraseña normal.
for (const campo of document.querySelectorAll('input[data-clave]')) {
    const envoltorio = document.createElement('div');
    envoltorio.className = 'campo-clave';
    campo.parentNode.insertBefore(envoltorio, campo);
    envoltorio.appendChild(campo);

    const boton = document.createElement('button');
    boton.type = 'button';
    boton.className = 'ver-clave';
    envoltorio.appendChild(boton);

    const mostrar = visible => {
        campo.type = visible ? 'text' : 'password';
        boton.textContent = visible ? 'Ocultar' : 'Mostrar';
        boton.setAttribute('aria-pressed', String(visible));
        boton.setAttribute('aria-label', (visible ? 'Ocultar' : 'Mostrar') + ' contraseña');
    };
    mostrar(false);
    boton.addEventListener('click', () => mostrar(campo.type === 'password'));
    // Al enviar el formulario o salir de la página vuelve a quedar oculta.
    campo.form?.addEventListener('submit', () => mostrar(false));
    window.addEventListener('pagehide', () => mostrar(false));
}
