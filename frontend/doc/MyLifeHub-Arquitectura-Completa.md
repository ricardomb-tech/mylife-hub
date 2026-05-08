# MyLife Hub — Documentación de Arquitectura

> **Stack:** Spring Boot 3 · Angular 20 · PostgreSQL 15 · Docker Compose  
> **Autor:** Ricardo Martínez · Mayo 2026

---

## Tabla de Contenido

1. [Descripción General](#1-descripción-general)
2. [Arquitectura del Sistema](#2-arquitectura-del-sistema)
3. [Patrones de Diseño](#3-patrones-de-diseño)
4. [Estructura del Proyecto](#4-estructura-del-proyecto)
5. [Base de Datos y Migraciones](#5-base-de-datos-y-migraciones-flyway)
6. [API REST — Endpoints](#6-api-rest--endpoints)
7. [Configuración — application.yml](#7-configuración--applicationyml)
8. [Infraestructura Docker](#8-infraestructura-docker)
9. [Mejores Prácticas](#9-mejores-prácticas)
10. [Roadmap de Implementación](#10-roadmap-de-implementación)

---

## 1. Descripción General

MyLife Hub es un sistema personal de gestión diseñado para centralizar actividades diarias, proyectos, aprendizaje y música en una sola plataforma. El objetivo principal es fortalecer habilidades técnicas del stack Spring Boot + Angular + Docker + PostgreSQL mientras se construye una herramienta de uso real.

### Módulos del Sistema

| Módulo | Descripción | Prioridad |
|--------|-------------|-----------|
| Activities | Gestión de actividades y tareas diarias con categorías, prioridades y seguimiento de estado | Fase 1 |
| Projects | Proyectos con fases, sub-tareas y métricas de progreso | Fase 2 |
| Learning | Tracker de tecnologías y cursos ligado al CV personal | Fase 3 |
| Music | Gestión de tracks, playlists y práctica musical | Fase 4 |

### Stack Tecnológico

| Capa | Tecnología | Versión | Rol |
|------|-----------|---------|-----|
| Backend | Spring Boot | 3.x (Java 21) | API REST, lógica de negocio, seguridad |
| Frontend | Angular | 20 (Standalone) | SPA, UI reactiva con Signals |
| Base de Datos | PostgreSQL | 15 | Persistencia relacional versionada con Flyway |
| Contenedores | Docker Compose | latest | Entorno local reproducible |
| Seguridad | Spring Security + JWT | JJWT 0.12 | Autenticación stateless |
| Migraciones | Flyway | 9.x | Versionado del schema de BD |
| Documentación API | SpringDoc OpenAPI | 2.x | Swagger UI automático |
| Mapeo DTOs | MapStruct | 1.5 | Conversión entidad ↔ DTO en compile-time |

---

## 2. Arquitectura del Sistema

### Diagrama General

![MyLife Hub — Arquitectura del Sistema](./mylifehub_architecture.svg)

### 2.1 Tipo de Arquitectura: Monolito Modular

El sistema utiliza una arquitectura de **Monolito Modular**. No es un monolito clásico (todo mezclado) ni microservicios (overhead innecesario para un proyecto personal). Es un punto medio estratégico: un único backend Spring Boot organizado internamente por dominios de negocio independientes.

- Cada módulo (activities, projects, learning, music) tiene sus propias entidades, repositorios, servicios y controllers.
- Los módulos no se llaman entre sí directamente; si necesitan datos cruzados, lo hacen a través de una interfaz de servicio.
- En el futuro, cualquier módulo puede extraerse como microservicio sin reescribir código: solo se mueve el paquete y se agrega un cliente HTTP.

### 2.2 Flujo de Capas (Layered Architecture)

La comunicación entre capas sigue este flujo estricto. Ninguna capa se salta otra:

```
[Angular 20]
    |  HTTP / REST JSON  (puerto 4200 → 8080)
    v
[Spring Boot — Controller]   ← @RestController, @Valid, DTOs
    |
    v
[Spring Boot — Service]      ← @Service, lógica de negocio
    |
    v
[Spring Boot — Repository]   ← JpaRepository, Spring Data JPA
    |
    v
[PostgreSQL 15]              ← Schema versionado con Flyway
```

### 2.3 Responsabilidad de Cada Capa

**Controller** — es el portero del sistema:
- Recibe la request HTTP y mapea el path/body al DTO de entrada.
- Valida el formato de entrada con `@Valid` (Bean Validation).
- Delega al Service y devuelve el `ApiResponse` con el código HTTP correcto.
- **NO contiene lógica de negocio.** Si el Controller crece, es una señal de error de diseño.

**Service** — donde vive toda la lógica de negocio:
- Reglas de negocio: ¿puede eliminarse un proyecto con tareas activas? ¿puede marcarse como completada una actividad futura?
- Orquestación: llama a uno o varios Repositories, transforma datos, aplica reglas.
- Transaccionalidad: usa `@Transactional` para garantizar atomicidad.
- No sabe nada de HTTP ni de SQL. Solo habla con Repositories.

**Repository** — capa de acceso a datos puro:
- `JpaRepository<Activity, Long>` provee CRUD completo sin escribir una línea de SQL.
- Para queries específicos: `findByUserIdAndScheduledDate(...)` — Spring genera el SQL automáticamente.
- Para queries complejos, se usa `@Query` con JPQL o SQL nativo.

---

## 3. Patrones de Diseño

### 3.1 Patrones en el Backend

#### Repository Pattern
El Service nunca escribe SQL ni toca `EntityManager` directamente. Siempre pasa por el Repository. Esto desacopla la lógica de negocio de la persistencia. Si mañana cambias PostgreSQL por MongoDB, solo reemplazas los Repositories; los Services no cambian.

#### DTO Pattern con MapStruct
Las entidades JPA nunca salen al cliente tal como están en la base de datos. Se usan dos objetos por módulo:
- `ActivityRequest` → lo que recibe el API del cliente (validado con `@NotNull`, `@Size`, etc.)
- `ActivityResponse` → lo que devuelve el API (puede ocultar campos sensibles, agregar campos calculados)

MapStruct genera el código de conversión en tiempo de compilación, sin reflection en runtime.

#### Wrapper/Envelope Pattern
Todos los endpoints devuelven la misma estructura JSON:

```json
{
  "status":  "success",
  "data":    { "id": 42, "title": "Revisar PRs", "status": "PENDING" },
  "message": "Activity created successfully"
}
```

#### Global Exception Handler
Un único `@RestControllerAdvice` centraliza el manejo de todos los errores. El Controller nunca tiene bloques try-catch. Si el Service lanza `ResourceNotFoundException`, automáticamente se convierte en HTTP 404 con mensaje consistente.

#### Filter Chain / Interceptor para Seguridad (JWT)
El `JwtAuthFilter` se ejecuta antes de que la request llegue al Controller. Si el token es inválido o expiró, la request se rechaza con HTTP 401 sin tocar ninguna capa de negocio. El servidor no guarda sesiones (stateless).

### 3.2 Patrones en el Frontend (Angular 20)

#### Feature Module Pattern con Standalone Components
Cada módulo es una isla con su propio routing lazy-loaded, su propio service y sus propios componentes. No se usan NgModules — Angular 20 trabaja con Standalone Components.

#### Facade Pattern en Services
`ActivityService` expone métodos simples: `getActivities()`, `createActivity()`, `markAsDone()`. El componente no sabe si el dato viene de HTTP, caché o WebSocket.

#### Reactive State con Signals
Angular 20 usa Signals para el estado interno:

```typescript
activities   = signal<Activity[]>([])
totalItems   = signal<number>(0)
loading      = signal<boolean>(false)
isFiltered   = computed(() => this.activities().length < this.totalItems())
```

#### Interceptor Pattern para Auth
Un interceptor funcional (forma moderna en Angular 20) añade automáticamente el JWT a cada request saliente sin que ningún Service tenga que gestionar headers.

### 3.3 Patrones en la Infraestructura

#### Multi-Stage Build en Docker
Los Dockerfiles tienen dos fases: una imagen builder pesada (Maven/Node) compila el artefacto, y una imagen runtime mínima (JRE Alpine / Nginx Alpine) solo lo ejecuta. La imagen final del backend pasa de ~700MB a ~200MB.

#### Service Mesh Local con Docker Compose
Todos los contenedores están en la red interna `mylifehub-net` y se comunican por nombre de servicio (`db`, `backend`), no por IPs.

---

## 4. Estructura del Proyecto

### 4.1 Repositorio Raíz

```
mylife-hub/
├── backend/                 ← Spring Boot 3 (Java 21)
├── frontend/                ← Angular 20
├── docker-compose.yml       ← Producción
├── docker-compose.dev.yml   ← Con pgAdmin
└── README.md
```

### 4.2 Backend — Estructura de Paquetes

```
backend/src/main/java/com/rickmartinez/mylifehub/
├── MylifeHubApplication.java
├── common/
│   ├── entity/BaseEntity.java          ← @MappedSuperclass (id, createdAt, updatedAt)
│   ├── dto/ApiResponse.java             ← Wrapper genérico { status, data, message }
│   └── exception/GlobalExceptionHandler.java
├── config/
│   ├── SecurityConfig.java              ← Spring Security + JWT
│   ├── OpenApiConfig.java               ← Swagger UI
│   └── CorsConfig.java
├── auth/
│   ├── AuthController.java              ← /api/v1/auth/login, /register, /refresh
│   ├── AuthService.java
│   ├── JwtService.java
│   └── dto/  (LoginRequest, AuthResponse)
├── activities/
│   ├── Activity.java                    ← @Entity
│   ├── ActivityRepository.java
│   ├── ActivityService.java
│   ├── ActivityController.java          ← /api/v1/activities
│   ├── ActivityCategory.java            ← enum: WORK, PERSONAL, HEALTH, LEARNING
│   ├── ActivityPriority.java            ← enum: LOW, MEDIUM, HIGH
│   ├── ActivityStatus.java              ← enum: PENDING, IN_PROGRESS, DONE
│   └── dto/  (ActivityRequest, ActivityResponse)
├── projects/
│   ├── Project.java
│   ├── ProjectTask.java
│   ├── ProjectStatus.java               ← enum: PLANNING, ACTIVE, PAUSED, COMPLETED
│   ├── ProjectController.java           ← /api/v1/projects
│   └── dto/
├── learning/
│   ├── LearningItem.java
│   ├── TechLevel.java                   ← enum: BEGINNER, INTERMEDIATE, ADVANCED, EXPERT
│   ├── LearningController.java          ← /api/v1/learning
│   └── dto/
├── music/
│   ├── Track.java
│   ├── Playlist.java
│   ├── MusicController.java             ← /api/v1/music
│   └── dto/
└── user/
    ├── User.java
    ├── UserRepository.java
    └── UserService.java
```

### 4.3 Frontend — Estructura de Carpetas

```
frontend/src/app/
├── core/
│   ├── interceptors/
│   │   ├── auth.interceptor.ts         ← Añade JWT a cada request HTTP
│   │   └── loading.interceptor.ts
│   ├── guards/
│   │   └── auth.guard.ts
│   └── services/
│       └── auth.service.ts
├── shared/
│   ├── components/
│   │   ├── sidebar/
│   │   ├── header/
│   │   └── card/
│   ├── models/
│   │   ├── activity.model.ts
│   │   ├── project.model.ts
│   │   ├── learning.model.ts
│   │   └── music.model.ts
│   └── pipes/
├── features/
│   ├── activities/
│   │   ├── activities.routes.ts         ← Lazy routes del módulo
│   │   ├── activity-list/               ← Standalone Component
│   │   ├── activity-form/               ← Standalone Component
│   │   └── activity.service.ts          ← HttpClient + Signals
│   ├── projects/
│   ├── learning/
│   └── music/
├── layout/
│   └── main-layout/main-layout.component.ts
├── app.routes.ts                        ← Lazy loading por feature
├── app.config.ts                        ← provideRouter, provideHttpClient
└── app.component.ts
```

---

## 5. Base de Datos y Migraciones Flyway

### 5.1 Entidad Activity

```java
@Entity @Table(name = "activities")
public class Activity extends BaseEntity {
    private String title;                    // @NotBlank
    private String description;
    @Enumerated(EnumType.STRING)
    private ActivityCategory category;      // WORK, PERSONAL, HEALTH, LEARNING
    @Enumerated(EnumType.STRING)
    private ActivityPriority priority;      // LOW, MEDIUM, HIGH
    @Enumerated(EnumType.STRING)
    private ActivityStatus status;          // PENDING, IN_PROGRESS, DONE
    private LocalDate scheduledDate;
    private LocalTime scheduledTime;
    private boolean recurring;
    @ManyToOne(fetch = FetchType.LAZY)
    private User user;
}
```

### 5.2 Migraciones Flyway

| Versión | Archivo | Contenido |
|---------|---------|-----------|
| V1 | V1__create_users.sql | Tabla users, refresh_tokens |
| V2 | V2__create_activities.sql | Tabla activities + índices |
| V3 | V3__create_projects.sql | Tablas projects, project_tasks |
| V4 | V4__create_learning.sql | Tabla learning_items |
| V5 | V5__create_music.sql | Tablas tracks, playlists |

### 5.3 Script V2 — Tabla activities

```sql
CREATE TABLE activities (
    id              BIGSERIAL PRIMARY KEY,
    title           VARCHAR(200)  NOT NULL,
    description     TEXT,
    category        VARCHAR(50)   NOT NULL DEFAULT 'PERSONAL',
    priority        VARCHAR(20)   NOT NULL DEFAULT 'MEDIUM',
    status          VARCHAR(30)   NOT NULL DEFAULT 'PENDING',
    scheduled_date  DATE,
    scheduled_time  TIME,
    recurring       BOOLEAN DEFAULT FALSE,
    user_id         BIGINT NOT NULL REFERENCES users(id),
    created_at      TIMESTAMP DEFAULT NOW(),
    updated_at      TIMESTAMP DEFAULT NOW()
);

-- Índices para consultas frecuentes
CREATE INDEX idx_activities_user_date ON activities(user_id, scheduled_date);
CREATE INDEX idx_activities_status    ON activities(status);
CREATE INDEX idx_activities_category  ON activities(user_id, category);
```

---

## 6. API REST — Endpoints

### 6.1 Módulo Activities

| Método | Endpoint | Descripción |
|--------|----------|-------------|
| GET | `/api/v1/activities` | Lista paginada con filtros (date, category, status) |
| POST | `/api/v1/activities` | Crear nueva actividad |
| GET | `/api/v1/activities/{id}` | Detalle de una actividad |
| PUT | `/api/v1/activities/{id}` | Actualizar actividad completa |
| DELETE | `/api/v1/activities/{id}` | Eliminar actividad |
| PATCH | `/api/v1/activities/{id}/status` | Cambiar status (PENDING → IN_PROGRESS → DONE) |
| GET | `/api/v1/activities/today` | Actividades programadas para hoy |
| GET | `/api/v1/activities/stats` | Resumen: completadas/pendientes por semana |

### 6.2 Módulo Auth

| Método | Endpoint | Descripción |
|--------|----------|-------------|
| POST | `/api/v1/auth/register` | Registro de nuevo usuario |
| POST | `/api/v1/auth/login` | Login → devuelve JWT + refresh token |
| POST | `/api/v1/auth/refresh` | Renovar JWT usando el refresh token |
| POST | `/api/v1/auth/logout` | Invalidar refresh token |

### 6.3 Ejemplo de Response Estándar

```json
// Éxito
{
  "status":  "success",
  "data": {
    "id": 42,
    "title": "Revisar PRs del proyecto",
    "category": "WORK",
    "priority": "HIGH",
    "status": "PENDING",
    "scheduledDate": "2026-05-07"
  },
  "message": "Activity created successfully"
}

// Error
{
  "status":  "error",
  "data":    null,
  "message": "Activity not found with id: 42"
}
```

---

## 7. Configuración — application.yml

```yaml
spring:
  application:
    name: mylifehub-backend
  datasource:
    url:      ${SPRING_DATASOURCE_URL:jdbc:postgresql://localhost:5432/mylifehub}
    username: ${SPRING_DATASOURCE_USERNAME:mylifehub}
    password: ${SPRING_DATASOURCE_PASSWORD:mylifehub123}
  jpa:
    hibernate:
      ddl-auto: validate          # Flyway gestiona el schema
    show-sql: false
    properties:
      hibernate.dialect: org.hibernate.dialect.PostgreSQLDialect
  flyway:
    enabled: true
    locations: classpath:db/migration

jwt:
  secret:     ${JWT_SECRET:dev-secret-32-chars-minimum-here}
  expiration: 86400000            # 24 horas en ms

springdoc:
  api-docs.path:   /api-docs
  swagger-ui.path: /swagger-ui.html

server:
  port: 8080
```

---

## 8. Infraestructura Docker

### 8.1 docker-compose.yml

```yaml
version: '3.9'
services:

  db:
    image: postgres:15-alpine
    environment:
      POSTGRES_DB:       mylifehub
      POSTGRES_USER:     mylifehub
      POSTGRES_PASSWORD: mylifehub123
    ports: ["5432:5432"]
    volumes: [postgres_data:/var/lib/postgresql/data]
    networks: [mylifehub-net]
    healthcheck:
      test: ["CMD-SHELL", "pg_isready -U mylifehub"]
      interval: 10s
      retries: 5

  backend:
    build: { context: ./backend, dockerfile: Dockerfile }
    ports: ["8080:8080"]
    environment:
      SPRING_DATASOURCE_URL:      jdbc:postgresql://db:5432/mylifehub
      SPRING_DATASOURCE_USERNAME: mylifehub
      SPRING_DATASOURCE_PASSWORD: mylifehub123
      JWT_SECRET: my-super-secret-key-change-in-production
    depends_on:
      db: { condition: service_healthy }
    networks: [mylifehub-net]

  frontend:
    build: { context: ./frontend, dockerfile: Dockerfile }
    ports: ["4200:80"]
    depends_on: [backend]
    networks: [mylifehub-net]

  pgadmin:
    image: dpage/pgadmin4
    environment:
      PGADMIN_DEFAULT_EMAIL:    admin@mylifehub.local
      PGADMIN_DEFAULT_PASSWORD: admin
    ports: ["5050:80"]
    networks: [mylifehub-net]
    profiles: [dev]             # Solo con: docker compose --profile dev up

volumes:
  postgres_data:

networks:
  mylifehub-net:
    driver: bridge
```

### 8.2 Dockerfile Backend (Multi-Stage)

```dockerfile
# Fase 1: Build con Maven
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn dependency:go-offline
COPY src ./src
RUN mvn clean package -DskipTests

# Fase 2: Runtime mínimo (~200MB)
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
```

### 8.3 Dockerfile Frontend (Multi-Stage)

```dockerfile
# Fase 1: Build con Node
FROM node:20-alpine AS build
WORKDIR /app
COPY package*.json ./
RUN npm ci
COPY . .
RUN npm run build -- --configuration=production

# Fase 2: Serve con Nginx mínimo
FROM nginx:alpine
COPY --from=build /app/dist/mylife-hub/browser /usr/share/nginx/html
COPY nginx.conf /etc/nginx/conf.d/default.conf
EXPOSE 80
```

### 8.4 Comandos de inicio rápido

```bash
# Solo la BD + pgAdmin (desarrollo local)
docker compose --profile dev up db pgadmin -d

# Backend con hot reload
cd backend && mvn spring-boot:run

# Frontend con hot reload
cd frontend && ng serve

# Todo el stack con Docker
docker compose up --build

# Producción (sin pgAdmin)
docker compose up -d
```

---

## 9. Mejores Prácticas

### 9.1 Backend

**Flyway para migraciones versionadas** — el schema de la BD está versionado igual que el código. Al hacer `docker compose up`, Flyway ejecuta automáticamente los scripts pendientes. Nunca más "en mi máquina funciona porque creé la tabla a mano".

**Paginación desde el primer día** — todos los endpoints de lista aceptan `?page=0&size=20&sort=scheduledDate,desc`. Nunca devolver todos los registros sin límite. Con `Pageable` de Spring Data es una sola línea en el Repository.

**Índices en las migraciones, no después** — el índice en `(user_id, scheduled_date)` se define en el mismo script SQL que crea la tabla. Si se añade después con millones de registros, bloquea la tabla en producción.

**Variables de entorno para toda configuración sensible** — las credenciales nunca se hardcodean. El `application.yml` lee de variables de entorno con valores por defecto para desarrollo: `${SPRING_DATASOURCE_PASSWORD:mylifehub123}`.

**`ddl-auto: validate` con Flyway** — Spring nunca modifica el schema automáticamente. Flyway es el único responsable. Si el modelo Java no coincide con el schema, la app no arranca y el error es claro.

### 9.2 Frontend

**Standalone Components sin NgModules** — el código es más simple, el bundle es más pequeño y el lazy loading funciona mejor. Es la forma recomendada en Angular 20+.

**`environment.ts` para URLs del API** — `environment.ts` tiene `apiUrl: localhost:8080`. `environment.prod.ts` tiene el dominio real. El build de producción con `--configuration=production` usa automáticamente el correcto.

**`inject()` en lugar de constructor injection** — es la forma moderna de Angular 20. El código es más conciso y los tests son más simples.

**`takeUntilDestroyed()`** — para cleanup automático de subscriptions cuando el componente se destruye, sin necesidad de `ngOnDestroy` manual.

### 9.3 Docker

**Multi-stage builds obligatorio** — las imágenes de producción deben ser lo más pequeñas posible. Menos superficie de ataque, menos tiempo de pull, menos costo de almacenamiento en ECR.

**Healthchecks en todos los servicios** — el backend no intenta conectarse a la BD hasta que esta esté lista. Evita errores de arranque en frío.

**Redes internas para comunicación entre servicios** — los contenedores se comunican por hostname (`db`, `backend`), no por IPs. Los puertos solo se exponen al host cuando es estrictamente necesario.

---

## 10. Roadmap de Implementación

| Fase | Semana | Tareas | Resultado |
|------|--------|--------|-----------|
| Fase 1 — Base | 1–2 | Spring Boot init, Auth JWT, CRUD Activities, Docker Compose, Angular shell + routing + feature Activities | Sistema funcional end-to-end con login y gestión de actividades |
| Fase 2 — Proyectos | 3 | Módulo Projects con sub-tareas, dashboard con métricas, ng-charts para visualización | Gestión de proyectos con gráficas de progreso |
| Fase 3 — Learning | 4 | LearningItem tracker, progress bars por tecnología ligado al CV, filtros por nivel | Tracker personal de habilidades técnicas |
| Fase 4 — Música + AWS | 5–6 | Módulo Music, Terraform ECR+ECS Fargate+RDS, GitHub Actions CI/CD | Sistema desplegado en AWS con pipeline automatizado |

### Tecnologías aplicadas por fase

| Tecnología | Fase 1 | Fase 2 | Fase 3 | Fase 4 |
|-----------|:------:|:------:|:------:|:------:|
| Spring Boot 3 | ✅ | ✅ | ✅ | ✅ |
| Angular 20 Signals | ✅ | ✅ | ✅ | ✅ |
| PostgreSQL + Flyway | ✅ | ✅ | ✅ | ✅ |
| Docker Compose | ✅ | ✅ | ✅ | ✅ |
| JWT / Spring Security | ✅ | ✅ | ✅ | ✅ |
| MapStruct + DTOs | ✅ | ✅ | ✅ | ✅ |
| Paginación JPA | ✅ | ✅ | ✅ | ✅ |
| ng-charts / D3 | | ✅ | ✅ | ✅ |
| AWS ECS Fargate | | | | ✅ |
| Terraform | | | | ✅ |
| GitHub Actions | | | | ✅ |

---

*MyLife Hub · Ricardo Martínez · Mayo 2026*
