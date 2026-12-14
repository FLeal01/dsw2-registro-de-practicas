for (const [selector,campos] of [['estudianteId',{nombre:'nombreEstudiante',correo:'correoEstudiante',carrera:'carrera'}],['profesorId',{nombre:'nombreProfesor',correo:'correoProfesor'}]]) {
    document.getElementById(selector)?.addEventListener('change',event=>{
        const option=event.target.selectedOptions[0];
        for(const [dato,id] of Object.entries(campos))document.getElementById(id).value=option.dataset[dato];
    });
}

// La fecha de término no puede ser anterior a la de inicio.
const inicio=document.getElementById('inicio');
const termino=document.getElementById('termino');
if(inicio&&termino){
    const validarFechas=()=>{
        termino.min=inicio.value||'';
        const invalida=inicio.value&&termino.value&&termino.value<inicio.value;
        termino.setCustomValidity(invalida?'La fecha de término no puede ser anterior a la fecha de inicio.':'');
    };
    inicio.addEventListener('change',()=>{
        validarFechas();
        if(termino.validity.customError)termino.reportValidity();
    });
    termino.addEventListener('input',validarFechas);
    termino.addEventListener('change',()=>{validarFechas();termino.reportValidity();});
    validarFechas();
}
