# Guía Paso a Paso para Probar MediConnect (Patient Service + Medical Service + Frontend)

Esta guía asume que **no tienes nada instalado**. Vamos a instalar herramientas, levantar la
base de datos y Kafka, correr los dos microservicios, probarlos con Swagger, y finalmente
conectar el Frontend Angular. Sigue el orden exacto.

---

## PARTE 0 — Instalar las herramientas necesarias

Instala esto en tu computador (Windows, Mac o Linux). Después de cada instalación, hay un
comando para **verificar** que quedó bien instalado.

| Herramienta | Para qué sirve | Descarga |
|---|---|---|
| **Java 17 (JDK)** | Correr los microservicios Spring Boot | https://adoptium.net/ (elige versión 17) |
| **Maven** | Compilar y ejecutar los proyectos Java | https://maven.apache.org/download.cgi |
| **Docker Desktop** | Levantar PostgreSQL y Kafka sin instalarlos manualmente | https://www.docker.com/products/docker-desktop/ |
| **Node.js (versión 18 o 20 LTS)** | Correr el Frontend Angular | https://nodejs.org/ |
| **Angular CLI** | Crear y ejecutar el proyecto Angular | se instala con npm (paso más abajo) |
| **Un editor de código** | Editar los archivos | VS Code (https://code.visualstudio.com/) o IntelliJ IDEA Community |
| **Postman** (opcional, recomendado) | Probar la API sin usar Swagger | https://www.postman.com/downloads/ |

### Verifica que todo quedó instalado

Abre una terminal (en Windows: **PowerShell** o **CMD**; en Mac/Linux: **Terminal**) y ejecuta,
uno por uno:

```bash
java -version
```
Debe mostrar algo como `openjdk version "17..."`. Si dice "comando no encontrado", reinstala Java
y asegúrate de marcar la opción "Add to PATH" durante la instalación.

```bash
mvn -version
```
Debe mostrar la versión de Maven y también debe indicar que usa Java 17.

```bash
docker --version
docker compose version
```
Deben mostrar números de versión. Si Docker Desktop no está abierto/corriendo, ábrelo primero
(debe quedar el ícono de la ballena activo en la barra de tareas).

```bash
node --version
npm --version
```
Node debe ser 18 o superior.

Instala Angular CLI de forma global:
```bash
npm install -g @angular/cli
ng version
```

**No continúes a la siguiente parte hasta que estos 5 comandos funcionen sin error.**

---

## PARTE 1 — Descomprimir y ubicar el proyecto

1. Descarga el archivo `mediconnect-entregables.zip` que te compartí.
2. Descomprímelo en una carpeta fácil de encontrar, por ejemplo: `C:\proyectos\mediconnect`
   (Windows) o `~/proyectos/mediconnect` (Mac/Linux).
3. Abre una terminal **dentro de esa carpeta**. Confirma que ves esto al listar el contenido:

```bash
cd ruta/a/mediconnect
ls
```
Deberías ver: `patient-service`, `medical-service`, `frontend`, `docs`, `docker-compose.local-test.yml`, `init-db.sql`, `README.md`.

---

## PARTE 2 — Levantar la base de datos (PostgreSQL) y Kafka con Docker

Aquí usamos el archivo `docker-compose.local-test.yml` que preparé especialmente para que
pruebes tu parte sin depender del compose final completo de tu compañero.

1. Con Docker Desktop **abierto y corriendo**, ejecuta desde la carpeta raíz `mediconnect/`:

```bash
docker compose -f docker-compose.local-test.yml up -d
```

El flag `-d` lo corre en segundo plano. La primera vez tardará unos minutos porque descarga las
imágenes de PostgreSQL, Zookeeper, Kafka y Kafdrop.

2. Verifica que los 4 contenedores están corriendo:

```bash
docker ps
```
Deberías ver 4 filas: `mediconnect-postgres`, `mediconnect-zookeeper`, `mediconnect-kafka`,
`mediconnect-kafdrop`, todas con estado `Up`.

3. **Verifica que se crearon las dos bases de datos.** Entra al contenedor de Postgres:

```bash
docker exec -it mediconnect-postgres psql -U mediconnect -d mediconnect_patients -c "\l"
```
Debe listarte las bases de datos, y ahí deben aparecer `mediconnect_patients` y
`mediconnect_medical`. Si solo aparece `mediconnect_patients`, revisa la sección de
**Solución de problemas** al final (punto sobre `init-db.sql`).

4. **Verifica Kafka con la interfaz visual (Kafdrop).** Abre en tu navegador:
```
http://localhost:9000
```
Debe abrir una interfaz web. Ahí veremos más adelante el topic `appointment-created-event`
apenas creemos una cita.

> Si en algún momento quieres apagar todo esto, usa:
> `docker compose -f docker-compose.local-test.yml down`
> (agrega `-v` al final si además quieres borrar los datos guardados en la base de datos).

---

## PARTE 3 — Ejecutar el Patient Service

1. Abre una **nueva terminal** (deja la anterior libre) y entra a la carpeta del servicio:

```bash
cd mediconnect/patient-service
```

2. Ejecuta el servicio:

```bash
mvn spring-boot:run
```

3. Espera a que en la terminal aparezca una línea similar a:
```
Tomcat started on port 8081
Started PatientServiceApplication in X seconds
```
Eso significa que quedó levantado correctamente y conectado a PostgreSQL (si hubiera un error de
conexión a la base de datos, lo verás inmediatamente en rojo en esta misma terminal — revisa
la sección de solución de problemas).

4. **Deja esta terminal abierta y corriendo.** No la cierres mientras pruebas.

### Probar el Patient Service con Swagger (interfaz visual, sin instalar nada más)

5. Abre en tu navegador:
```
http://localhost:8081/swagger-ui.html
```

6. Verás el grupo **Patients** con los 5 endpoints (GET listar, GET por id, POST crear, PUT
   actualizar, DELETE eliminar).

7. **Prueba crear un paciente:**
   - Haz clic en `POST /api/v1/patients`.
   - Haz clic en el botón **"Try it out"**.
   - En el cuadro de texto (Request body), reemplaza el contenido de ejemplo por:
     ```json
     {
       "firstName": "Ana",
       "lastName": "Torres",
       "documentNumber": "1712345678",
       "birthDate": "1990-05-14",
       "email": "ana.torres@example.com",
       "phone": "0999999999",
       "bloodType": "O+"
     }
     ```
   - Haz clic en **"Execute"**.
   - Debajo debe aparecer **Code: 201** y en el "Response body" debe verse el paciente creado,
     ahora con un `id` asignado (por ejemplo `"id": 1`).

8. **Prueba listar pacientes:**
   - Abre `GET /api/v1/patients` → "Try it out" → "Execute".
   - Debe mostrarte un arreglo con el paciente que acabas de crear.

9. **Prueba buscar por ID:**
   - Abre `GET /api/v1/patients/{id}` → "Try it out" → escribe `1` en el campo `id` → "Execute".
   - Debe devolver el mismo paciente. (Este endpoint es el que tiene la caché activada;
     internamente, si lo llamas varias veces seguidas, la segunda vez responde desde la caché
     en memoria en lugar de volver a consultar PostgreSQL — no verás diferencia visual, pero
     puedes comentárselo a tu profesor como parte de la Fase 4).

10. **Prueba actualizar** (`PUT /api/v1/patients/{id}`) y **eliminar**
    (`DELETE /api/v1/patients/{id}`) de la misma forma: "Try it out", completar datos, "Execute".

Si todos estos pasos funcionaron: **el Patient Service está probado y funcionando.** ✅

---

## PARTE 4 — Ejecutar el Medical Service

1. Abre **otra terminal nueva** (la del Patient Service debe seguir corriendo, no la toques) y
   entra a:

```bash
cd mediconnect/medical-service
```

2. Ejecútalo:

```bash
mvn spring-boot:run
```

3. Espera a ver `Tomcat started on port 8082` y `Started MedicalServiceApplication`.
   Además, en el log deberías ver líneas relacionadas con Kafka indicando que el productor se
   conectó correctamente (menciones a `kafka-producer` o `AdminClientConfig`).

4. Abre Swagger de este servicio:
```
http://localhost:8082/swagger-ui.html
```
Verás dos grupos: **Doctors** y **Appointments**.

### Probar creación de un médico

5. En `POST /api/v1/doctors` → "Try it out" → pega:
```json
{
  "firstName": "Carlos",
  "lastName": "Mendoza",
  "licenseNumber": "MED-00123",
  "specialty": "Cardiología",
  "phone": "0988888888",
  "active": true
}
```
→ "Execute". Debe responder **201** con el médico creado (anota su `id`, ej. `1`).

### Probar creación de una cita (y ver el evento de Kafka en acción)

6. En `POST /api/v1/appointments` → "Try it out" → pega (ajusta `patientId` y `doctorId` con
   los IDs reales que creaste en los pasos anteriores, y pon una fecha **futura**):
```json
{
  "patientId": 1,
  "doctorId": 1,
  "scheduledAt": "2026-08-15T10:30:00",
  "reason": "Control general"
}
```
→ "Execute". Debe responder **201** con la cita creada y `"status": "SCHEDULED"`.

7. **Verifica que el evento llegó a Kafka.** Ve a la pestaña de Kafdrop que abriste antes:
```
http://localhost:9000
```
   - Haz clic en el cluster listado.
   - Deberías ver un topic llamado **`appointment-created-event`** (Kafka lo crea automáticamente
     la primera vez que se publica un mensaje).
   - Haz clic en ese topic → pestaña **"View Messages"** → "View Messages" nuevamente (con los
     valores por defecto). Debe aparecer un mensaje JSON con los datos de la cita que acabas de
     crear (`appointmentId`, `patientId`, `doctorId`, `status`, etc.).

Si ves ese mensaje en Kafdrop: **la integración con Kafka está funcionando correctamente.** ✅

8. Prueba también `PATCH /api/v1/appointments/{id}/status` (parámetro `status`, por ejemplo
   `CONFIRMED`) y `GET /api/v1/appointments` para confirmar el cambio.

---

## PARTE 5 — Ejecutar el Frontend Angular

Los archivos que te generé (`patient.service.ts`, `patient-list.component.*`) son **piezas** para
insertar dentro de un proyecto Angular, no un proyecto completo por sí solos. Vamos a crear el
proyecto base con Angular CLI y luego copiar esas piezas adentro.

1. Abre una **nueva terminal** (las de los dos servicios deben seguir corriendo) y ubícate en una
   carpeta donde quieras crear el proyecto (por ejemplo, un nivel arriba de `mediconnect/`):

```bash
ng new mediconnect-web --routing=false --style=css --ssr=false
```

Cuando pregunte "Would you like to share pseudonymous usage data...", responde `N` (no es
obligatorio). Espera a que termine de instalar dependencias (puede tardar 1-2 minutos).

2. Entra al proyecto recién creado:

```bash
cd mediconnect-web
```

3. Copia las carpetas y archivos que generé dentro de la estructura del proyecto nuevo:

   - Copia `mediconnect/frontend/src/environments/` → dentro de `mediconnect-web/src/environments/`
   - Copia `mediconnect/frontend/src/app/models/` → dentro de `mediconnect-web/src/app/models/`
   - Copia `mediconnect/frontend/src/app/services/` → dentro de `mediconnect-web/src/app/services/`
   - Copia `mediconnect/frontend/src/app/components/` → dentro de `mediconnect-web/src/app/components/`

   (Puedes hacerlo arrastrando las carpetas con el explorador de archivos, o desde terminal con
   `cp -r` en Mac/Linux, o `xcopy`/`Copy-Item` en Windows.)

4. **Habilita HttpClient** (necesario para que `PatientService` pueda hacer peticiones HTTP).
   Abre el archivo `src/app/app.config.ts` y déjalo así:

```typescript
import { ApplicationConfig } from '@angular/core';
import { provideHttpClient } from '@angular/common/http';

export const appConfig: ApplicationConfig = {
  providers: [provideHttpClient()]
};
```

5. **Muestra el componente de pacientes en la pantalla principal.** Abre
   `src/app/app.component.ts` y reemplaza su contenido por:

```typescript
import { Component } from '@angular/core';
import { PatientListComponent } from './components/patient-list/patient-list.component';

@Component({
  selector: 'app-root',
  standalone: true,
  imports: [PatientListComponent],
  template: `<app-patient-list></app-patient-list>`
})
export class AppComponent {}
```

6. **Apunta el frontend directamente al Patient Service** (porque aún no tienes el API Gateway
   de tu compañero corriendo). Abre `src/environments/environment.ts` y dejar la URL así, por
   ahora, para pruebas:

```typescript
export const environment = {
  production: false,
  apiUrl: 'http://localhost:8081/api/v1'
};
```

   > Nota: cuando el API Gateway de tu compañero esté listo, cambia esta URL para que apunte al
   > puerto del Gateway (por ejemplo `http://localhost:8080/api/v1`), y ya no hará falta la
   > configuración CORS que agregamos en los microservicios.

7. Levanta el servidor de desarrollo de Angular:

```bash
ng serve -o
```

Esto abrirá automáticamente tu navegador en `http://localhost:4200`. Deberías ver la tabla
**"Listado de Pacientes"** con el paciente que creaste antes desde Swagger (Ana Torres).

8. Prueba el botón **"Eliminar"** de la tabla: debe pedir confirmación y luego quitar la fila.

Si ves la tabla con los datos reales del backend: **el frontend está correctamente integrado.** ✅

---

## PARTE 6 — Checklist final (para asegurarte de que todo quedó probado)

- [ ] `docker ps` muestra 4 contenedores corriendo (postgres, zookeeper, kafka, kafdrop)
- [ ] `http://localhost:8081/swagger-ui.html` responde y puedes crear/listar pacientes
- [ ] `http://localhost:8082/swagger-ui.html` responde y puedes crear médicos y citas
- [ ] Al crear una cita, el mensaje aparece en Kafdrop (`http://localhost:9000`) dentro del topic
      `appointment-created-event`
- [ ] `http://localhost:4200` muestra el listado real de pacientes desde Angular
- [ ] Puedes eliminar un paciente desde la interfaz de Angular y desaparece de la tabla

Si marcaste las 6 casillas, tu parte del proyecto (Fases 1 y 2) está funcionando correctamente
de punta a punta.

---

## PARTE 7 — Solución de problemas comunes

| Síntoma | Causa probable | Solución |
|---|---|---|
| `mvn spring-boot:run` falla con `Connection refused` o `PSQLException` | PostgreSQL no está corriendo o el contenedor no terminó de iniciar | Ejecuta `docker ps` y confirma que `mediconnect-postgres` esté `Up`. Espera 10-15 segundos tras `docker compose up` antes de correr los servicios. |
| Solo existe la base `mediconnect_patients`, falta `mediconnect_medical` | El script `init-db.sql` solo se ejecuta la **primera vez** que se crea el volumen de datos | Ejecuta `docker compose -f docker-compose.local-test.yml down -v` (borra datos) y vuelve a levantar con `up -d` para que se re-ejecute el script. |
| El Medical Service no logra conectarse a Kafka (`TimeoutException`) | Kafka aún no terminó de iniciar, o Zookeeper no está listo | Espera unos segundos y reinicia solo ese servicio (`Ctrl + C` y `mvn spring-boot:run` de nuevo). Verifica `docker ps` que `mediconnect-kafka` esté `Up`. |
| El navegador muestra error de **CORS** al usar Angular | Falta la configuración CORS o el frontend no corre en el puerto 4200 | Confirma que `ng serve` esté sirviendo en `http://localhost:4200` (puerto por defecto). Las clases `CorsConfig` ya incluidas en ambos microservicios permiten ese origen. |
| Angular muestra "Cannot find module" al compilar | Copiaste las carpetas en una ubicación incorrecta dentro de `mediconnect-web` | Verifica que las rutas relativas de los `import` coincidan con dónde quedaron los archivos (`src/app/services/...`, `src/app/models/...`, `src/app/components/...`). |
| Puerto 8081, 8082, 5432 o 9092 "ya está en uso" | Otro proceso (u otra instancia previa) está usando ese puerto | En Windows: `netstat -ano \| findstr 8081` y luego `taskkill /PID <numero> /F`. En Mac/Linux: `lsof -i :8081` y luego `kill -9 <PID>`. |
| Swagger UI carga en blanco o da 404 | El servicio aún no terminó de iniciar, o escribiste mal la URL | Espera a ver "Started ...Application" en la terminal correspondiente. La URL correcta es `/swagger-ui.html`, no `/swagger-ui/`. |

---

## Comandos que vas a usar más seguido (resumen rápido)

```bash
# Levantar infraestructura de pruebas (Postgres + Kafka)
docker compose -f docker-compose.local-test.yml up -d

# Apagar infraestructura de pruebas
docker compose -f docker-compose.local-test.yml down

# Correr Patient Service
cd patient-service && mvn spring-boot:run

# Correr Medical Service
cd medical-service && mvn spring-boot:run

# Correr Frontend Angular
cd mediconnect-web && ng serve -o
```

En total necesitas **3 terminales abiertas al mismo tiempo** (Patient Service, Medical Service,
Frontend) además de Docker Desktop corriendo en segundo plano.
