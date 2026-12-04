# Auditoría de Perifonea · 4 de diciembre de 2026

## Alcance y criterio

Base revisada: 2260c0a. Los puntajes describen la revisión estática anterior al parche. Un 5 significa que el flujo existe con carencias importantes, un 7 que cubre el uso principal con fricción identificable y un 9 que también demuestra robustez en condiciones adversas. Se consideran corrección, facilidad de uso desde el módulo consumidor, mantenibilidad y evidencia de pruebas. Las calificaciones son juicios técnicos. El rendimiento, la apariencia en pantalla y la accesibilidad física requieren medición en un dispositivo.

| Módulo | Nota | Motivo principal |
|---|---:|---|
| :app | 6/10 | Flujos completos de producción con demasiadas decisiones visibles y estado repartido entre pantallas extensas. |
| :core:model | 8/10 | Límites explícitos y aritmética protegida. Faltan garantías sobre identidad de pistas. |
| :core:audio | 8/10 | Mezcla y medición con pruebas específicas. El costo de memoria por bloque merece medición en Android. |
| :feature:spot | 7/10 | Generación offline predecible. Hay discrepancias entre la entrada aceptada por el editor, las plantillas y el modelo. |

Promedio simple 7,25/10. La nota de la aplicación pesa más para una persona que usa el producto en la calle que este promedio de ingeniería.

## Aplicación Android

- **Inicio y navegación.** MainActivity ya proporciona accesos y una demostración. Antes del parche, la acción destacada siempre creaba un spot, incluso con un proyecto abierto. Para retomar el trabajo había que reconocer qué acceso usar. La tarjeta nueva presenta el título, duración y acción de entrada al estudio. Sin proyecto, muestra una única acción de creación. Si la selección activa ya no existe, usa la primera entrada del catálogo.
- **Guion.** La acción de guardar abría otra pantalla sin anticiparlo. Ahora su etiqueta menciona el estudio. El botón de generación comprueba la oferta tras eliminar puntuación final y la duración admitida. Esto evita enviar entradas que disparan require en el generador. Queda pendiente explicar en línea cómo corregir esos campos cuando el botón está deshabilitado.
- **Estudio.** StudioScreen reúne grabación, procesamiento, mezcla y salida. Las hileras desplazables facilitan acomodar controles, pero ocultan opciones fuera de la pantalla. Prioridad alta de diseño: agrupar por tarea (grabar, escuchar y exportar), conservar el proyecto visible y mostrar los ajustes de procesamiento bajo una acción secundaria. Validarlo antes de reorganizar controles usados durante grabación.
- **Perifoneo y biblioteca.** Estos flujos dependen de audio, notificaciones, archivos y ciclo de vida de Android. Las pruebas de MediaBehavior y MediaIntegration aportan evidencia de diseño. Para aceptación en teléfono: iniciar reproducción, bloquear pantalla, reconectar salida de audio, volver y detener desde los controles. Registrar si la UI refleja el estado real tras cada paso.
- **Persistencia.** ProjectDeletionTest, ArchiveAdversarialTest y las pruebas de migración cubren escenarios que merecen conservarse al modificar la navegación. En exportación a un proveedor de documentos, una escritura interrumpida puede dejar una salida parcial dependiendo del proveedor. Probar con destino lleno y cancelación y comprobar el archivo resultante.
- **Accesibilidad.** Los nombres accesibles de navegación son un buen punto de partida. Pendiente verificar orden de foco, títulos largos, fuente al 200 %, modo horizontal y controles alcanzables con TalkBack. No hay captura posterior ni inspección visual en dispositivo para calificar contraste real o geometría final.

## Modelo

Project.kt limita el título a 200 caracteres y el guion a 20 000. Clip valida desplazamientos, ganancias y desbordamiento al calcular el final. Track acota ganancia entre 0 y 4 pero permite un identificador vacío. Project acepta duraciones de 1 a 600 segundos. Antes de endurecer validaciones o exigir identificadores únicos, probar catálogos antiguos y definir su migración. Se localizaron 3 anotaciones de prueba en este módulo.

## Audio

WaveMix.raw separa voz, música y otros sonidos en tres arreglos estéreo nuevos por bloque. Esto implica asignaciones proporcionales al número de bloques. No demuestra cortes audibles. Medir asignaciones, duración de exportación y pausas de recolección en un teléfono de gama media con el mismo proyecto corto y uno de diez minutos. Solo si el perfil lo justifica, reutilizar buffers por instancia y verificar el último bloque parcial y que se limpien entre llamadas. Hay 26 anotaciones de prueba, incluidas pruebas de precisión temporal, picos, mezcla y fuentes WAV.

## Generación de spots

SpotWriter ofrece seis estilos, cuatro duraciones y normalización de soles y teléfonos. Las plantillas de 45 y 60 segundos comparten la misma expansión con iguales datos. La duración estimada depende de palabras por minuto y puede diferir de una locución grabada. Mostrar objetivo y duración real al escuchar. Centralizar después las reglas de entrada hoy duplicadas en el botón y el generador. El parche conserva la estimación mientras el guion permanece igual, evitando normalizarlo de nuevo al cambiar otro campo. Hay 4 anotaciones de prueba en el módulo.

## Validación y orden de salida

Inventario estático en app: 43 anotaciones de prueba entre conjuntos unitarios e instrumentados. Este conteo y los de los otros módulos no representan resultados de ejecución. HomeNavigationTest comprueba el ejemplo comercial y la llegada al editor. Faltan casos específicos para reanudar el proyecto correcto y para corregir una oferta inválida.

1. Ejecutar pruebas unitarias y lint, compilar debug y ejecutar pruebas instrumentadas del cambio.
2. Recorrer en teléfono ambos inicios (vacío y con proyecto), crear, guardar, volver al inicio y reanudar. Probar una restauración con duración 20 y oferta compuesta de signos.
3. Completar el recorrido del estudio con TalkBack y letra grande y medir el render de audio antes de cambiar el motor.
4. El bloqueo de release, las licencias y la selección del runtime quedan fuera de esta revisión.

El wrapper no pudo descargar Gradle 8.13 en este entorno. Queda pendiente la validación ejecutable de este parche.
