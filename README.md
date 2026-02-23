# Implementación de Aplicación de Gestión de Procesos
## Prueba Técnica – Superintendencia de Educación
### Postulante: JONATHAN PIÑONES VILLARROEL
---
Fecha: 23-02-2026
---

## Tabla de Contenidos

1. [Resumen del Proyecto](#resumen-del-proyecto)
2. [Stack Tecnológico](#stack-tecnológico)
3. [Arquitectura](#arquitectura)
4. [Levantar Camunda 8 (Docker)](#1-levantar-camunda-8-docker)
5. [Desplegar el proceso BPMN](#2-desplegar-el-proceso-bpmn)
6. [Levantar el Backend](#3-levantar-el-backend)
7. [Levantar el Frontend](#4-levantar-el-frontend)
8. [Flujo de Uso Completo](#5-flujo-de-uso-completo)
9. [Endpoints del API](#6-endpoints-del-api)

---

## Resumen del Proyecto

Aplicación web de gestión de procesos que permite:

- **Iniciar** una instancia del proceso BPMN "Proceso de Evaluación" enviando nombre y edad.
- **Ver** las tareas de usuario activas con sus variables.
- **Asignar** una tarea al usuario `demo`.
- **Completar** la tarea para que el Gateway XOR evalúe si el solicitante es `Aprobado` (edad ≥ 18) o `Rechazado` (edad < 18).

---

## Stack Tecnológico

| Capa       | Tecnología                          | Versión  |
|------------|-------------------------------------|----------|
| Orquestador| Camunda 8 Self-Managed (Docker)     | 8.8.0    |
| Backend    | Spring Boot + Java                  | 4.0.0 / 25 |
| Frontend   | Angular + Angular Material          | 21.x     |
| SDK        | Camunda Zeebe Java Client (gRPC)    | 8.8.0    |

---

## Arquitectura

```
┌─────────────────────────────────────────────────────────────────┐
│  Browser (Angular 21)  :4200                                    │
│  ┌───────────────────────────────────────────────────────────┐  │
│  │  ProcesoService (HttpClient)                              │  │
│  │  BandejaComponent (Signals + Reactive Forms)              │  │
│  └──────────────┬────────────────────────────────────────────┘  │
└─────────────────┼───────────────────────────────────────────────┘
                  │ HTTP REST
┌─────────────────▼───────────────────────────────────────────────┐
│  Spring Boot 4  :8090                                           │
│  ┌──────────────────────┐  ┌──────────────────────────────────┐ │
│  │  ProcesoController   │  │  TareasController                │ │
│  │  ProcesoService      │  │  TareasService                   │ │
│  └──────────┬───────────┘  └──────────┬────────────┬──────────┘ │
└─────────────┼───────────────────────────────────────┼───────────┘
              │ gRPC :26500 (Zeebe)                   │ REST :8082 (Tasklist)
┌─────────────▼───────────────────────────────────────▼───────────┐
│  Camunda 8 Self-Managed (Docker Compose)                        │
│   Zeebe Gateway  :26500                                         │
│   Tasklist       :8082                                          │
│   Operate        :8081                                          │
│   Keycloak       :18080 (identity management, no requerido)     │
└─────────────────────────────────────────────────────────────────┘
```

---

## 1. Levantar Camunda 8 (Docker)

### Prerrequisitos

- Docker Desktop for Windows **4.x o superior**
- Docker Compose **v2.x** integrado (`docker compose` sin guión)
- Al menos 6 GB de RAM asignados a Docker

### Verificar versión de Docker Compose

```bash
docker compose version
# Docker Compose version v2.27.1 (ejemplo)
```

### Pasos

```bash
# 1. Descargar el Developer Quickstart oficial
git clone https://github.com/camunda/camunda-platform.git
cd camunda-platform

# 2. Levantar los servicios (primera vez tarda ~5 min)
docker compose up -d

# 3. Verificar que todos los contenedores están Up
docker compose ps
```

### Puertos expuestos

| Servicio         | Puerto Host | Puerto Contenedor | Descripción                  |
|------------------|-------------|-------------------|------------------------------|
| Zeebe Gateway    | `26500`     | `26500`           | gRPC (Camunda Java Client)   |
| Zeebe REST       | `8088`      | `8088`            | Zeebe REST API               |
| Operate          | `8081`      | `8080`            | Monitoreo de instancias       |
| Tasklist         | `8082`      | `8080`            | Gestión de tareas de usuario  |
| Keycloak         | `18080`     | `8080`            | Identity / OAuth2             |
| Elasticsearch    | `9200`      | `9200`            | Motor de búsqueda             |

### Credenciales por defecto

| Servicio  | Usuario | Contraseña |
|-----------|---------|------------|
| Operate   | `demo`  | `demo`     |
| Tasklist  | `demo`  | `demo`     |
| Keycloak  | `admin` | `admin`    |

### Acceder a las UIs

- **Tasklist**: http://localhost:8082 (user: `demo` / pass: `demo`)
- **Operate**: http://localhost:8081 (user: `demo` / pass: `demo`)

---

## 2. Desplegar el proceso BPMN

El archivo `bpmn/proceso-evaluacion.bpmn` debe desplegarse en Camunda **antes** de iniciar el backend.

### Opción A – Camunda Modeler (recomendado)

1. Descarga [Camunda Modeler](https://camunda.com/download/modeler/)
2. Abre `bpmn/proceso-evaluacion.bpmn`
3. Haz clic en **Deploy current diagram** (ícono cohete)
4. Configura: `Cluster endpoint: localhost:26500`, `Authentication: None`
5. Haz clic en **Deploy**

### Opción B – zbctl (línea de comandos)

```bash
# Instalar zbctl (Windows)
# Descargar zbctl.exe desde https://github.com/camunda/zeebe/releases

zbctl deploy bpmn/proceso-evaluacion.bpmn --address localhost:26500 --insecure
```

### Verificar el despliegue

Accede a **Operate** (http://localhost:8081) → sección **Processes** → verás `proceso-evaluacion`.

---

## 3. Levantar el Backend

### Prerrequisitos

- **Java 25** instalado y en el PATH
- **Maven 3.9+** o usar el wrapper incluido (`mvnw`)

### Verificar Java

```bash
java --version
# openjdk 25 ...
```

### Variables de configuración (`backend/src/main/resources/application.yml`)

| Parámetro                        | Valor por defecto              | Descripción                              |
|----------------------------------|-------------------------------|------------------------------------------|
| `server.port`                    | `8090`                        | Puerto del backend                       |
| `camunda.zeebe.grpc-address`     | `localhost:26500`             | Zeebe gRPC Gateway                       |
| `camunda.tasklist.base-url`      | `http://localhost:8082`       | URL base de la API REST de Tasklist      |
| `camunda.auth.enabled`           | `false`                       | Autenticación OAuth2 con Keycloak        |

> **Nota**: Si Tasklist devuelve 401, cambia `camunda.auth.enabled` a `true`.
> El backend solicitará token a Keycloak automáticamente usando el usuario `demo`.

### Compilar y ejecutar

```bash
cd backend

# Compilar y ejecutar tests
./mvnw clean verify

# Ejecutar la aplicación
./mvnw spring-boot:run
```

En Windows con PowerShell:

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

El backend quedará disponible en: **http://localhost:8091**

### Verificar el backend

```bash
# Debe responder HTTP 200 con lista de tareas (vacía al inicio)
curl http://localhost:8091/api/tareas
```

---

## 4. Levantar el Frontend

### Prerrequisitos

- **Node.js 22.x** o superior
- **Angular CLI 21.x**: `npm install -g @angular/cli@21`

### Verificar versiones

```bash
node --version  # v22.x.x
ng version      # Angular CLI: 21.x.x
```

### Instalar dependencias y ejecutar

```bash
cd frontend

# Instalar dependencias (primera vez)
npm install

# Ejecutar en modo desarrollo
ng serve
```

Abrir en el navegador: **http://localhost:4200**

---

## 5. Flujo de Uso Completo

Una vez levantados Camunda, backend y frontend:

1. **Abrir** http://localhost:4200
2. **Completar el formulario** con Nombre y Edad y hacer clic en "Iniciar Proceso"
3. Esperar el snack bar de confirmación con el `processInstanceKey`
4. La tabla se actualiza automáticamente con la tarea "Revisar Solicitud"
5. **Hacer clic en "Asignar"** → la tarea se asigna al usuario `demo`
6. **Hacer clic en "Completar"** → el proceso avanza al Gateway
7. El Gateway evalúa la `edad`:
   - **≥ 18** → proceso termina en "**Aprobado**"
   - **< 18** → proceso termina en "**Rechazado**"
8. Verificar en **Operate** (http://localhost:8081) el resultado de la instancia

---
## 6. Endpoints del API

### POST /api/proceso/iniciar

```json
// Request
{ "nombre": "Juan Pérez", "edad": 25 }

// Response 200
{ "processInstanceKey": "2251799813685248", "mensaje": "Proceso iniciado exitosamente" }
```

### GET /api/tareas

```json
// Response 200
{
  "tareas": [{
    "tareaId": "2251799813685312",
    "nombre": "Revisar Solicitud",
    "usuarioAsignado": null,
    "variables": { "nombre": "Juan Pérez", "edad": 25 }
  }]
}
```

### POST /api/tareas/{tareaId}/asignar

```json
// Request
{ "usuario": "demo" }

// Response 200
{ "mensaje": "Tarea asignada exitosamente a demo" }
```

### POST /api/tareas/{tareaId}/completar

```json
// Request
{ "variables": { "aprobado": true } }

// Response 200
{ "mensaje": "Tarea completada exitosamente" }
```

---

## Estructura del Repositorio

```
evaluacion-gestion-procesos/
├── bpmn/
│   └── proceso-evaluacion.bpmn         ← Modelo BPMN exportado
├── backend/
│   ├── src/
│   │   ├── main/java/cl/supereduc/evaluacion/
│   │   │   ├── config/                 ← CamundaConfig, CorsConfig
│   │   │   ├── controller/             ← ProcesoController, TareasController
│   │   │   ├── dto/                    ← Records Java 25
│   │   │   ├── exception/              ← GlobalExceptionHandler, ApiException
│   │   │   └── service/                ← ProcesoService, TareasService, TasklistRestClient
│   │   └── test/
│   └── pom.xml
└── frontend/
    ├── src/app/
    │   ├── features/bandeja/           ← BandejaComponent (vista principal)
    │   ├── models/                     ← Interfaces TypeScript
    │   └── services/                   ← ProcesoService (HttpClient)
    ├── angular.json
    └── package.json
```
## Tests (Opcional)

### Backend (JUnit 5 + Mockito)

```bash
Próximante

