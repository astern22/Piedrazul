# Demostración local de Piedra Azul

La demo usa cuentas ficticias. El iniciador crea tres pacientes, tres profesionales con horarios semanales y dos agendadores. El frontend, la API y Keycloak quedan accesibles desde el mismo equipo en los puertos 13000, 18080 y 18081.

## Primera ejecución

Abre Docker Desktop. Desde la raíz del repositorio, instala las dependencias de Node y el navegador de Playwright:

```powershell
npm.cmd ci
npx.cmd playwright install chromium
```

Haz doble clic en `ABRIR-PIEDRA-AZUL.cmd` o ejecuta `node scripts/iniciar-demo.mjs`. El primer arranque descarga y construye las imágenes del proyecto. Si ya tienes este entorno de demo disponible, el iniciador lo reutiliza. Las cuentas y citas permanecen en los volúmenes del proyecto Docker `pztercercorte`.

Consulta los usuarios y la contraseña generada en `test-results/tercer-corte/credenciales-demo-local.txt`. Si ya creaste las cuentas desde otra copia del repositorio en este mismo equipo, copia ese archivo a la nueva carpeta antes de ejecutar la demo.

## Qué mostrar

1. Entra a [Piedra Azul](http://localhost:13000/) como paciente. Abre Citas Médicas, selecciona un profesional, una fecha y un turno disponible. Elige una cita con al menos dos días de anticipación para probar la cancelación con justificación.
2. Entra como profesional y abre Reportes. El año 2026 cuenta con una cita sintética en la base de inicialización.
3. Entra como agendador y abre Horarios. El [endpoint de salud](http://localhost:18080/actuator/health) muestra el estado del backend.
