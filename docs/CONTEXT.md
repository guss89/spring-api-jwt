# Contexto del proyecto

## Objetivo
> Inferido del código; pendiente de confirmar por el autor.

API REST para gestionar un servicio de entrenamiento de calistenia:
- Usuarios con rol (ADMIN, COACH, CLIENT) y autenticación con JWT.
- Catálogo de ejercicios (categorías, regiones del cuerpo) y rutinas (tipos de rutina, ejercicios por rutina).
- Asignación de rutinas a clientes y relación coach–cliente.
- Evaluaciones de progreso del cliente (repeticiones o peso máximo por ejercicio).
- Membresías (planes, membresía del cliente) y pagos.

## Arquitectura
**Tecnologías:** Java 17, Spring Boot 3.3.2, Spring Web, Spring Data JPA, MySQL, Spring Security + JWT (jjwt 0.12.5), Bean Validation, Lombok, Maven (`mvnw`).

**Capas** (`src/main/java/com/calisthenics/calisthenics/`):

| Paquete | Responsabilidad |
|---|---|
| `controller/` | Recibe las peticiones HTTP y delega en el servicio. |
| `service/` | Lógica de negocio; busca entidades relacionadas y lanza excepciones. |
| `repository/` | Interfaces Spring Data JPA (acceso a la BD). |
| `model/` | Entidades JPA; `model/catalogs/` contiene los enums. |
| `dto/` | Objetos de entrada/salida `XxxRequest` / `XxxResponse`. |
| `exception/` | `GlobalExceptionHandler`, `ResourceNotFoundException`, `ConflictException`, `ErrorResponse`. |
| `config/` | `SecurityConfig` (cadena de filtros, BCrypt, AuthenticationManager). |
| `security/` | `JwtAuthenticationFilter`, `CustomUserDetailsService`. |

**Recorrido de una petición:**
1. Llega la petición → `JwtAuthenticationFilter` lee el header `Authorization: Bearer <token>`, lo valida con `JwtService`, comprueba en BD que el usuario exista y esté activo y registra al usuario (su id) en el contexto de seguridad.
2. `SecurityConfig`: `/auth/**` es público; el resto exige estar autenticado.
3. El controlador recibe el `@RequestBody` (DTO o entidad) y llama al servicio.
4. El servicio busca las entidades relacionadas en los repositorios (`findById(...).orElseThrow(ResourceNotFoundException)`), arma la entidad y la guarda.
5. Se devuelve un DTO `XxxResponse` o la entidad directamente.
6. Los errores los traduce `GlobalExceptionHandler`: `ResourceNotFoundException` → 404, `IllegalArgumentException` → 400, `ForbiddenOperationException` y `AccessDeniedException` → 403, `ConflictException` → 409, `DataIntegrityViolationException` → 409 (mensaje neutro). `IllegalStateException` no capturada → 500.

**Configuración:** `application.properties` (excluido de git) con MySQL en `localhost:3306/calisthenics`, `ddl-auto=update` (Hibernate crea/actualiza las tablas solo). Plantilla versionada: `src/main/resources/application-example.properties`. JWT: `jwt.secret` (obligatoria, ≥32 bytes; se toma de la variable de entorno `JWT_SECRET`) y `jwt.expiration-ms` (opcional, 3600000 por defecto).

## Controladores y endpoints
| Controlador | Ruta base | Endpoints | Entrada / salida |
|---|---|---|---|
| `AuthController` | `/auth` | `POST /register`, `POST /login` | `RegisterRequest` → `UserResponse` (sin `passwordHash`); `LoginRequest` → `LoginResponse` {token, role, userId} |
| `BodyRegionController` | `/api/v1/body-regions` | POST, GET, PUT `/{id}`, DELETE `/{id}` | `BodyRegionRequest` → `BodyRegionResponse` |
| `ClientController` | `/api/v1/clients` | POST, GET (ADMIN todos; resto solo el suyo), GET `/{id}`, PUT `/{id}`, DELETE `/{id}` | `ClientProfileRequest` → `ClientProfileResponse`; escrituras solo ADMIN; 409 si el usuario ya tiene perfil |
| `UserController` | `/api/v1/users` | GET lista, GET `/{id}`, POST (201), PUT `/{id}`, DELETE `/{id}` (baja lógica, 204); solo ADMIN | `UserRequest` / `UserUpdateRequest` → `UserResponse` (sin `passwordHash`); 409 por username o email duplicado; ADMIN no puede desactivarse ni quitarse el rol ADMIN |
| `CoachClientController` | `/api/v1/coach-clients` | POST (201, ADMIN), DELETE `/{id}` (204, ADMIN), GET `?coachId=` o `?clientId=` (exactamente uno) | `CoachClientRequest` → `CoachClientResponse`; COACH ve solo sus clientes; CLIENT solo sus coaches; ADMIN todo |
| `ClientRoutineController` | `/api/v1/client-routine` | POST, GET (ADMIN todas; COACH solo las de sus clientes asignados en `coach_client`; CLIENT solo las suyas), GET `/{id}` (ADMIN cualquiera; COACH solo de clientes asignados, si no 403; CLIENT solo las suyas), PUT `/{id}`, DELETE `/{id}` (POST: COACH con relación en `coach_client` o ADMIN; PUT y DELETE: solo COACH con relación) | `ClientRoutineRequest` → `ClientRoutineResponse` |
| `EvaluationController` | `/api/v1/evaluations` | POST, GET (ADMIN todas; resto solo las suyas), GET `/{id}`, PUT `/{id}`, DELETE `/{id}` | `EvaluationRequest` → `EvaluationResponse`; escrituras solo ADMIN |
| `ExerciseCategoryController` | `/api/v1/exercise-category` | POST, GET, PUT `/{id}`, DELETE `/{id}` | `ExerciseCategoryRequest` → `ExerciseCategoryResponse` |
| `ExerciseController` | `/api/v1/exercises` | POST, GET, PUT `/{id}`, DELETE `/{id}` | `ExerciseRequest` → `ExerciseResponse` (incluye `isWeighted` y `weighted`) |
| `RoutineController` | `/api/v1/routines` | POST, GET, PUT `/{id}`, DELETE `/{id}` | `RoutineRequest` → `RoutineResponse` |
| `RoutineExerciseController` | `/api/v1/routine-exercise` | POST, GET, PUT `/{id}`, PUT `/routine/{routineId}/reorder` (body `{"ids":[...]}`), DELETE `/{id}` | `RoutineExerciseRequest` → `RoutineExerciseResponse` |
| `TypeRoutineController` | `/api/v1/type-routine` | POST, GET, PUT `/{id}`, DELETE `/{id}` | `TypeRoutineRequest` → `TypeRoutineResponse` |
| `ClientPaymentController` | `/api/v1/client-payments` | POST, GET (`?userId=` opcional), GET `/{id}`, PUT `/{id}`, DELETE `/{id}` | `ClientPaymentRequest` → siempre `ClientPaymentResponse` |
| `MembershipPlanController` | `/api/v1/membership-plans` | POST, GET, GET `/{id}`, PUT `/{id}`, DELETE `/{id}` | `MembershipPlanRequest` → siempre `MembershipPlanResponse` |
| `ClientMembershipController` | `/api/v1/client-memberships` | POST, GET (`?userId=` opcional), GET `/{id}`, PUT `/{id}`, DELETE `/{id}` | `ClientMembershipRequest` → siempre `ClientMembershipResponse` |

Notas:
- Todos los controladores reciben y devuelven DTOs (`XxxRequest` / `XxxResponse`); ninguno expone entidades JPA.
- Matriz de permisos vigente (aplicada en `SecurityConfig`, la primera regla que coincide gana):
  - Catálogos (`body-regions`, `exercise-category`, `type-routine`, `exercises`, `routines`, `routine-exercise`, `membership-plans`) y `evaluations`: escrituras solo ADMIN.
  - `clients`: PUT lo puede hacer CLIENT/COACH solo sobre su propio perfil (ajeno → 403; el dueño no se puede cambiar); POST y DELETE solo ADMIN.
  - `client-payments` y `client-memberships`: escrituras solo ADMIN.
  - `client-routine`: POST lo pueden hacer COACH y ADMIN; PUT y DELETE solo COACH. Un COACH solo actúa sobre clientes con relación en `coach_client` (sin relación → 403); el ADMIN queda exento de esa comprobación (confirmado por el usuario). Una asignación solo puede hacerse a un usuario con rol CLIENT (400 si no); el cliente de una asignación existente no se puede cambiar (400).
  - Lecturas: ADMIN ve todo; CLIENT y COACH solo lo suyo en pagos, membresías, perfiles y asignaciones. Evaluaciones: COACH ve las de sus clientes asignados (vía `coach_client`); CLIENT solo las suyas. `GET /api/v1/evaluations?userId=` filtra por cliente (id del User cliente), con las mismas reglas por rol; un COACH con cliente no asignado recibe 403. `client-routine/{id}` lo puede leer COACH solo si el cliente dueño está asignado en `coach_client` (si no, 403). Id inexistente → 404; ajeno → 403. Catálogos (`routines`, `exercises`, `routine-exercise`, `body-regions`, `type-routine`, `exercise-category`, `membership-plans`): lectura abierta a cualquier usuario autenticado, incluido CLIENT (decisión del usuario, 2026-11-29: los ejercicios de una rutina son plantillas, no datos personales; lo personal está en `client-routine`, que sí se filtra por rol).
  - Sin token → 401; sin permiso → 403 en JSON (`JsonAccessDeniedHandler`).
- Errores en JSON (`ErrorResponse`): validación (`MethodArgumentNotValidException`) → 400 con campo `errors`; `IllegalArgumentException` → 400; `ForbiddenOperationException` (extiende `AccessDeniedException`) y `AccessDeniedException` → 403 por un único handler, mismo formato. Regla de estilo: los errores de permiso lanzan una de estas dos excepciones; `DataIntegrityViolationException` → 409 (mensaje neutro, sin SQL). `IllegalStateException` no capturada → 500.
- Login: un usuario con `active` false o null no obtiene token (`CustomUserDetailsService` lo marca deshabilitado → 401 JSON). Un token ya emitido deja de valer en cuanto el usuario se desactiva o se borra (`JwtAuthenticationFilter`).
- Endpoints de `client-routine`: POST, GET (lista), GET `/{id}`, PUT `/{id}` y DELETE `/{id}` (POST: COACH o ADMIN; PUT y DELETE: COACH).
- Las rutas mezclan plural (`/exercises`) y singular (`/exercise-category`).

## Base de datos y entidades
| Entidad (tabla) | Campos principales | Relaciones |
|---|---|---|
| `User` (`users`) | name, lastName, username, email, phone, passwordHash, role, active, createdAt | — |
| `ClientProfile` (`client_profile`) | birthDate, initialWeight, initialHeight, createdAt | 1:1 → `User` |
| `CoachClient` | — | N:1 → `User` (coach), N:1 → `User` (client) |
| `BodyRegion` (`body_region`) | name | — |
| `ExerciseCategory` (`exercise_category`) | name | 1:N → `Exercise` |
| `Exercise` (`exercise`) | name, description, isWeighted | N:1 → `ExerciseCategory` |
| `TypeRoutine` (`type_routine`) | name | 1:N → `Routine` |
| `Routine` (`routine`) | name | N:1 → `TypeRoutine`; 1:N → `ClientRoutine` |
| `RoutineExercise` (`routine_exercise`) | sets, reps, restSeconds | N:1 → `Routine`, `Exercise`, `BodyRegion` |
| `ClientRoutine` (`client_routine`) | startDate, endDate, observations, active | N:1 → `User`, `Routine` |
| `Evaluation` (`evaluation`) | maxReps, maxWeight, registerDate, notes | N:1 → `User`, `Exercise` |
| `MembershipPlan` (`membership_plan`) | name, price, durationDays, createdAt | 1:N → `ClientMembership` |
| `ClientMembership` (`client_membership`) | startDate, endDate, status, createdAt | N:1 → `User`, `MembershipPlan` |
| `ClientPayment` (`client_payment`) | paymentDate, amount, paymentMethod, status, reference, notes, createdAt | N:1 → `User`, `ClientMembership` |

**Enums** (`model/catalogs/`, guardados como texto):
- `Role`: ADMIN, COACH, CLIENT
- `Status`: ACTIVE, INACTIVE, SUSPENDED
- `MembershipStatus`: ACTIVE, EXPIRED, CANCELLED
- `PaymentStatus`: PAID, PENDING

## Funcionalidades pendientes
Detectadas con evidencia en el código:
- **Membresías sin expiración automática:** una membresía ACTIVE con `endDate` pasada sigue ACTIVE (y bloquea crear otra) hasta cambiarla a mano a EXPIRED.
- **Regla de una sola ACTIVE sin protección en BD:** se comprueba en el servicio (comprobar y guardar, sin restricción única ni `@Transactional`); dos peticiones simultáneas podrían crear dos ACTIVE.
- **Formato de errores 400:** `IllegalArgumentException` ya no devuelve un `String` plano; `GlobalExceptionHandler` la responde con `ErrorResponse`, igual que 404 y 409.
- **Serialización de entidades LAZY:** resuelta en todos los controladores (devuelven DTOs). Pendiente solo verificar en ejecución real contra MySQL con tokens reales (hoy solo MockMvc).
- **Contradicción de requisitos (perfil de cliente):** al inicio se dijo que el CLIENT puede editar su información personal; después se decidió que en `/api/v1/clients` solo escribe ADMIN. Hoy un CLIENT no puede editar su propio perfil. Confirmar.
- **Pendientes de decisión:**
  - Cómo se crea el perfil de cliente del propio CLIENT (`POST /api/v1/clients` solo ADMIN).
  - Pagos y membresías: ADMIN gestiona; si el registro se hizo antes con otro criterio, revisar datos existentes.
  - Datos existentes: asignaciones de rutina antiguas con dueño no-CLIENT dan 400 al editarlas.
  - Coaches con asignaciones antiguas sin relación en `coach_client` reciben 403 al editarlas o borrarlas.
  - Exención del ADMIN en `coach_client` (`ClientRoutineService.requireAssignedClient`): confirmada por el usuario el 2026-11-29.
- **Moneda (2026-11-29), orden operativo:** ejecutar el DDL de `currency` (`membership_plan` y `client_payment`) **antes** de arrancar la aplicación. Con `ddl-auto=update`, si la app arranca primero, Hibernate crea la columna sin `DEFAULT 'MXN'` y los pagos antiguos darían 400. Si `client_payment.currency` ya existe: `UPDATE ... SET currency='MXN' WHERE currency IS NULL` y luego `MODIFY COLUMN currency CHAR(3) NOT NULL DEFAULT 'MXN'`.
- **Moneda, PUT sin `currency`:** en update, un `currency` null se convierte en MXN (planes y pagos). Un PUT de un plan USD que omita el campo lo cambia a MXN sin aviso, y un PUT de un pago USD sin el campo da 400. El frontend debe enviar siempre `currency` en los PUT. Pendiente de confirmar si se prefiere conservar el valor actual.
- **Token vigente tras cambios:** desactivar a un usuario ya corta su token al instante (`JwtAuthenticationFilter` consulta `active`; ver decisiones técnicas). Sigue pendiente que el rol dentro del token no se actualiza hasta que caduque.
- **Perfil propio del CLIENT:** `POST /api/v1/clients` sigue solo para ADMIN; falta decidir cómo se crea el perfil del propio CLIENT.
- **Un ADMIN puede editar o degradar a otro ADMIN** sin restricción (comportamiento actual, confirmar si es lo deseado).
- **Registro público y CRUD de usuarios:** ambos responden 409 en username o email duplicado y comparten el límite de username (4-50, igual que la columna).
- **Pruebas de servicio:** `EvaluationServiceTest.update_guardaYDevuelveDto` no tiene `verify(save)` explícito; falta prueba directa de `EvaluationService.save` (userId/exerciseId).
- **`isWeighted` vs `weighted`:** `ExerciseResponse` serializa ambas claves (campo `isWeighted` y getter). `ExerciseRequest` usa `weighted`. El frontend debe elegir una; unificar es tarea aparte.
- **Validación:** `ExerciseController`, `RoutineController` y `RoutineExerciseController` ya usan `@Valid`, y `ExerciseRequest`, `RoutineRequest` y `RoutineExerciseRequest` tienen restricciones; un cuerpo inválido responde 400 sin llegar al servicio (cubierto en las pruebas de los tres controladores).
- **Cascadas (resuelto 2026-12-02):** `ExerciseCategory.exercises`, `TypeRoutine.routines` y `Routine.clientRoutines` ya no tienen `cascade` ni `orphanRemoval`; borrar un padre con hijos devuelve 409.
- **Supuestos de roles pendientes de confirmar:** ADMIN escribe solo en catálogos (`body-regions`, `exercise-category`, `type-routine`, `exercises`, `routines`, `routine-exercise`, `membership-plans`). `client-routine` no es catálogo: POST lo pueden hacer COACH y ADMIN; PUT y DELETE, solo COACH. Pagos y membresías: las escrituras (POST/PUT/DELETE) las puede hacer ADMIN; el resto de roles recibe 403. Si alguno de estos supuestos no es el deseado, cambiar la matriz en `SecurityConfig`.
- **`/api/v1/clients/**` y `/api/v1/evaluations/**`:** las escrituras en `/api/v1/evaluations/**` son solo ADMIN. En `/api/v1/clients/**`, POST y DELETE son solo ADMIN; PUT lo pueden hacer ADMIN y CLIENT (el servicio exige que el CLIENT sea el dueño del perfil).
- **Orden 404 antes de 403:** en pagos y membresías se busca el registro antes de comprobar el dueño; un CLIENT puede saber qué ids existen. Se mantiene 403 (no se cambia código): aceptada por el usuario el 2026-12-02.
- **`EvaluationService.update`** no llama a `save` ni usa `@Transactional`: probablemente no persiste los cambios. Sin verificar en ejecución.
- **Coach–cliente:** `CoachClientService` y `CoachClientController` implementados (`/api/v1/coach-clients`), con validación de rol y de perfil de cliente (404 si no tiene perfil), duplicado 409.
- **Usuarios:** CRUD completo en `UserController` (solo ADMIN), con BCrypt, baja lógica y autoprotección del ADMIN. `User.passwordHash` lleva `@JsonIgnore`.
- **`ClientRoutineController`:** ya tiene GET `/{id}`, PUT y DELETE (COACH). Lista y GET `/{id}` del COACH usan ahora la misma regla (clientes asignados en `coach_client`).
- **Roles aplicados solo en `/api/v1/users/**`:** `JwtAuthenticationFilter` registra la autoridad `ROLE_<role>` del token y `SecurityConfig` exige ADMIN en esa ruta. El resto de rutas solo exige estar autenticado.
- **Pendiente:** `GET /api/v1/clients` (y demás endpoints) está abierto a cualquier usuario autenticado.
- **Pendiente:** el rol sigue dentro del JWT hasta que caduque; cambiar el rol de un usuario no invalida tokens ya emitidos.
- **Validación:** Bean Validation solo se usa en `LoginRequest`, `RegisterRequest`, pagos, membresías, clientes (`ClientProfileRequest`), `ExerciseRequest`, `RoutineRequest` y `RoutineExerciseRequest`. `UserRequest` y `UserUpdateRequest` validan campos y tamaños de columna.
- **Pruebas:** pagos, membresías, clientes (`ClientControllerTest`, `ClientProfileServiceTest`) y usuarios (`UserControllerTest`) tienen pruebas. `CalisthenicsApplicationTests` (`contextLoads`) necesita MySQL en ejecución.
- **Carrera en `ClientProfileService.save`:** comprueba `existsByUserId` y luego guarda; con dos POST simultáneos para el mismo usuario puede saltar `DataIntegrityViolationException` (unique de `user_id`) y responder 500 en vez de 409.
- **Errores de validación:** `GlobalExceptionHandler` captura `MethodArgumentNotValidException` (método `handleValidation`) y responde 400 con `ErrorResponse` y el mapa `errors` por campo.
- **`RegisterRequest.role` ignorado (resuelto):** el campo `role` se eliminó del DTO; `AuthService.register` sigue forzando `Role.CLIENT`.
- **Login con `role` null (resuelto):** `CustomUserDetailsService` y `AuthService` lanzan `BadCredentialsException` si el usuario no tiene rol.
- **Prueba de regresión para `/error`:** no hay prueba que impida quitar `/error` de `permitAll`; sin ella, un 400 con token válido volvería a salir como 401 (solo se comprobó a mano con servidor real).

## Decisiones técnicas
- Autenticación **stateless con JWT**; el token guarda id de usuario y rol. Contraseñas con **BCrypt**.
- **Clave JWT fuera del código (Fase 4):** `JwtService` la recibe por constructor (`@Value`), valida ≥32 bytes al arrancar (si no, la app no arranca) y construye la `SecretKey` una sola vez. `isTokenValid` devuelve `false` ante tokens caducados, manipulados o mal formados (la petición sigue sin autenticar → 401). La clave antigua (hardcodeada) se considera comprometida.
- **CORS (Fase 5):** `config/CorsConfig` define el `CorsConfigurationSource`; `SecurityConfig` lo activa con `.cors(...)`. Orígenes en `cors.allowed-origins` (por defecto `http://localhost:5173`, varios separados por coma). Métodos GET, POST, PUT, DELETE, OPTIONS; cabeceras `Authorization` y `Content-Type`; sin credenciales (autenticación solo Bearer).
- **401 sin token o con token inválido (Fase 5):** `security/JsonAuthenticationEntryPoint` responde 401 con `ErrorResponse` en JSON. `/auth/**` y `/error` son públicos; `/error` debe serlo para que los errores de la app (400, 404) no se conviertan en 401.
- **Login (Fase 5):** devuelve `LoginResponse` {token, role, userId} en JSON, para que el frontend conozca el rol sin decodificar el JWT.
- **Inyección de dependencias por constructor** (campos `private final`).
- Entidades con **Lombok**; relaciones `FetchType.LAZY`; enums con `EnumType.STRING`.
- Errores centralizados en `GlobalExceptionHandler`.
- Esquema de BD generado por Hibernate (`ddl-auto=update`), sin migraciones.
- `application.properties` excluido de git por contener credenciales.
- **Seed de arranque (`config/DataSeeder`, `config/SeedProperties`):** desactivado por defecto. Con `APP_SEED_ENABLED=true` crea, si no existen, un ADMIN (solo si no hay ningún ADMIN), un COACH y un CLIENT con su perfil de cliente. Variables obligatorias cuando está activo: `APP_SEED_{ADMIN,COACH,CLIENT}_{USERNAME,EMAIL,PASSWORD,NAME}`; opcionales: `_LAST_NAME` y `_PHONE`. Las contraseñas se guardan con BCrypt y nunca se escriben en logs ni en el código. Si falta una variable o su email/username ya lo usa otro usuario, la app no arranca y el mensaje nombra la variable. Para el primer arranque: definir las variables, levantar la app una vez y desactivar `APP_SEED_ENABLED`. No crea membresías, pagos, evaluaciones ni asignaciones.
- **Variables de entorno locales:** `JWT_SECRET` (obligatoria, ≥32 bytes), `APP_SEED_{ADMIN,COACH,CLIENT}_{USERNAME,EMAIL,PASSWORD,NAME}` y `APP_SEED_ENABLED` (`true` solo en la primera ejecución; luego `false`). Se definen en un script de PowerShell fuera del repositorio, que no se sube a git. Los valores no se documentan aquí. Si una clave JWT se ha mostrado en un chat o en un archivo versionado, regenerarla.
- Desarrollo asistido por agentes de Claude Code (`.claude/agents/`): `explorer` (solo lectura), `developer` (implementa y escribe pruebas) y `verifier` (revisa y ejecuta build/pruebas, no modifica archivos). Modelos: explorer → haiku, developer → sonnet, verifier → opus. El orquestador es la sesión principal.
- Pruebas de controlador con `@WebMvcTest` deben incluir `@Import(SecurityConfig.class)` y `@MockBean` de `JwtService`, `CustomUserDetailsService` y `UserRepository`; sin el import se aplica la seguridad por defecto (CSRF activo) y POST/PUT/DELETE devuelven 403.

- **Membresías (Fase 3):** `endDate = startDate + durationDays - 1` (inclusivo), lo calcula el sistema y se recalcula en update; cambiar `durationDays` de un plan no recalcula membresías existentes (foto del momento de compra). `status` opcional (ACTIVE por defecto; null en update no sobrescribe). El usuario debe ser CLIENT (400). Una sola membresía ACTIVE por usuario (400). Borrar un plan con membresías o una membresía con pagos → 409. Reasignar a otro usuario una membresía con pagos → 409. En pagos, la membresía debe pertenecer al `userId` del pago (400). Las dependencias se comprueban en el servicio, no por excepción de BD.
- **Corte inmediato del token (2026-12-02):** `JwtAuthenticationFilter` hace `userRepository.findById` del id del token; si el usuario no existe o `active` no es `true` (misma regla que `CustomUserDetailsService`), no autentica y la petición responde 401. Coste: una consulta por petición autenticada. Las pruebas con Bearer stubean `findById` con `security/ActiveUsers` (usuario activo).
- **`client-routine` para COACH (2026-12-02):** `GET /{id}` exige relación en `coach_client` (mismo `requireAssignedClient` que las escrituras; sin relación → 403); la lista del COACH usa `ClientRoutineRepository.findByAssignedCoachId` (solo clientes asignados). ADMIN ve todo y CLIENT solo lo suyo, sin cambios.
- **404 frente a 403 (2026-12-02):** se mantiene el orden actual (404 si no existe, 403 si es ajeno). Aceptado por el usuario; sin cambios de código.
- **Borrado sin cascada, opción B (2026-12-02):** se quitaron `cascade = ALL` y `orphanRemoval = true` de `ExerciseCategory.exercises`, `TypeRoutine.routines` y `Routine.clientRoutines`. Borrar una categoría, un tipo o una rutina con hijos falla por la clave foránea y `GlobalExceptionHandler` lo traduce a 409. Los servicios de borrado no cambiaron.

## Último avance
- **2026-11-29 (orden de ejercicios en la rutina):** `routine_exercise` tiene la columna `position` (Integer, NOT NULL), numerada 1..n por rutina. La posición la asigna el servidor (ver "Regla" más abajo). `RoutineExerciseResponse` devuelve `position` y el listado sale ordenado por rutina, `position` e id. Nuevo endpoint `PUT /api/v1/routine-exercise/routine/{routineId}/reorder` con body `{"ids":[3,1,2]}` (ids de routine_exercise en el orden nuevo): debe ser exactamente el conjunto de ejercicios de la rutina, sin faltar, sobrar ni repetir (400 `INVALID_PARAMETER`); rutina inexistente → 404; devuelve la lista en el nuevo orden. Solo ADMIN (el PUT de `routine-exercise/**` ya era ADMIN; sin cambios en `SecurityConfig`). **SQL que el usuario debe ejecutar a mano ANTES de arrancar la app** (con `ddl-auto=update` una columna NOT NULL sobre filas existentes falla o deja filas inválidas), en este orden:
  1. `ALTER TABLE routine_exercise ADD COLUMN position INT NULL;`
  2. `UPDATE routine_exercise r JOIN (SELECT id, ROW_NUMBER() OVER (PARTITION BY routine_id ORDER BY id) AS rn FROM routine_exercise) t ON r.id = t.id SET r.position = t.rn;`
  3. `ALTER TABLE routine_exercise MODIFY COLUMN position INT NOT NULL;`
  - Nota: si la columna `position` ya existe porque la app arrancó antes del SQL, omite el paso 1 (ADD COLUMN) y ejecuta los pasos 2 y 3. Con `ddl-auto=update` una columna NOT NULL nueva puede quedar con 0 en las filas existentes, por eso el orden importa. `ROW_NUMBER()` del paso 2 requiere MySQL 8 o superior.
  - Regla (decisión del usuario): la posición no se elige al crear ni al actualizar. Crear asigna max+1 de la rutina (1 si está vacía); actualizar conserva la posición si la rutina no cambia y asigna max+1 de la rutina nueva si cambia. `RoutineExerciseRequest` ya no tiene `position` (si el JSON lo trae se ignora). Solo reordenar la cambia, y reordenar deja 1..n.
  - Limitación: dos POST o PUT con cambio de rutina simultáneos pueden calcular el mismo máximo y repetir posición hasta el siguiente reordenar. Borrar o mover un ejercicio deja huecos; reordenar normaliza a 1..n.
- **2026-11-29 (códigos de error y listado del coach):** `ErrorResponse` incluye `code` (constantes en `exception/ErrorCodes`; mensajes sin cambios). `ResourceNotFoundException` y `ConflictException` aceptan un código (por defecto `NOT_FOUND` y `CONFLICT`); las reglas de negocio con código propio lanzan `BusinessRuleException` (extiende `IllegalArgumentException`; sin código propio el handler usa `BUSINESS_RULE`); 403 → `FORBIDDEN`, 401 → `UNAUTHORIZED`, validación → `VALIDATION_ERROR`. Un COACH ahora lista (`GET /api/v1/clients`) el perfil completo de sus clientes asignados en `coach_client` y puede leer solo los suyos en `GET /api/v1/clients/{id}` (sin relación → 403); `PUT /api/v1/clients/**` queda solo para ADMIN y CLIENT.
- **2026-11-29 (moneda en planes y pagos):** columna `currency` CHAR(3) NOT NULL DEFAULT 'MXN' en `membership_plan` y `client_payment` (DDL manual del usuario). Solo MXN o USD (`@Pattern`); null se guarda como MXN. El pago debe tener la misma moneda que el plan de su membresía, en `save` y `update` (400 si no coincide). Cambiar la moneda de un plan con membresías o pagos está permitido (decisión del usuario, sin 409).
- **2026-11-29 (permisos de client-routine):** POST lo pueden hacer COACH y ADMIN; PUT y DELETE solo COACH. Un COACH solo asigna, edita o borra rutinas de clientes con relación en `coach_client` (`ClientRoutineService.requireAssignedClient`); sin relación → 403. ADMIN exento de la comprobación (confirmado por el usuario). `save`, `update` y `delete` reciben `CurrentUser`. Verifier (1.ª ronda): ⚠️ sin hallazgos críticos. Pendientes menores cerrados en la 2.ª ronda: prueba de `update` con `userId` cambiado a un cliente sin relación, 403 de PUT y DELETE de coach sin relación en `ClientRoutineControllerTest` y comentario de `SecurityConfig`. Verifier (2.ª ronda): ⚠️ solo observaciones menores (línea larga en `SecurityConfig`; comentario opcional en `update`). Pruebas: 65 OK en las tres clases afectadas; en la 1.ª ronda, suite completa de 435 OK sin `CalisthenicsApplicationTests` (requiere MySQL).
- **2026-11-27 (estilo 403 y registro, última ronda):** `ForbiddenOperationException` extiende `AccessDeniedException` y un único handler responde 403; `/auth/register` responde 409 en username o email duplicado (antes 400); `RegisterRequest` con los mismos límites que `UserRequest` (username 4-50, email 100, password 8-72 sin solo espacios, nombre 100, teléfono 20). Suite final: 401 pruebas, 0 fallos, incluido `CalisthenicsApplicationTests`. Verifier: ⚠️ menor, corregido.
- **2026-11-27 (cierre de permisos, usuarios y coach-clients):** matriz de permisos final por rol en `SecurityConfig`; `client-routine` con GET `/{id}`, PUT y DELETE (COACH) y asignación solo a CLIENT con perfil (404 si no tiene); `CoachClientService` y `CoachClientController` (`/api/v1/coach-clients`); CRUD de usuarios (`UserController`, solo ADMIN, BCrypt, baja lógica, autoprotección del ADMIN); login de usuario inactivo bloqueado; `ForbiddenOperationException` como excepción de negocio y `IllegalStateException` sin mapeo (500); errores de validación y de integridad en JSON; `EvaluationRequest` validado. Verificaciones: ⚠️ sin hallazgos críticos en cada ronda, con los menores corregidos. Suite final: 389 pruebas, 0 fallos, incluido `CalisthenicsApplicationTests` con MySQL.
- **2026-11-27 (seguridad de membresías y pagos + serialización de catálogos):** (1) Membresías y pagos por rol: ADMIN ve todo; CLIENT y COACH solo los suyos. Listado sin `userId` ya no devuelve todo (no ADMIN recibe solo los suyos; `userId` ajeno → 403). GET/PUT/DELETE de id ajeno → 403; id inexistente → 404. POST con `userId` ajeno → 403. Update no permite reasignar a otro usuario. `CurrentUser` (record en `security/`) lleva el id y el flag admin al servicio. `AccessDeniedException` → 403 con `ErrorResponse`. `/auth/register` fuerza CLIENT. (2) Catálogos y rutinas: GET/PUT/POST devuelven DTOs (`from()` en los Response); nuevos `BodyRegion`, `ExerciseCategory`, `TypeRoutine` Request/Response; `@Valid` en catálogos y client-routine; `ClientRoutineRequest` con `@NotNull`. Pruebas nuevas de controlador (JSON sin relaciones anidadas) y de servicio. Verifier: ⚠️ con observaciones (sin hallazgos críticos; ver pendientes). (3) Matriz de permisos completa: escrituras de catálogos, evaluaciones y pagos/membresías solo ADMIN; clientes: POST y DELETE solo ADMIN, PUT ADMIN y CLIENT dueño; client-routine: POST COACH y ADMIN, PUT y DELETE solo COACH; `JsonAccessDeniedHandler` para 403 en JSON; lecturas de evaluaciones, clientes y client-routine limitadas al propio usuario para CLIENT/COACH; `GET /api/v1/evaluations/{id}` y `GET /api/v1/clients/{id}` con 404/403. Verifier: ⚠️ sin hallazgos críticos. Suite final: 264 pruebas, 0 fallos, incluido `CalisthenicsApplicationTests` con MySQL.
- **2026-11-26 (clientes y usuarios):** DTOs de clientes (`ClientProfileRequest`/`ClientProfileResponse`, validación y 409 por duplicado), fuga de `passwordHash` cerrada con `@JsonIgnore` en `User`, `GET /api/v1/users` solo ADMIN (el filtro JWT ahora registra `ROLE_<role>`). 167 tests: 166 OK; `contextLoads` pendiente de MySQL.
- **2026-11-25:** agentes migrados de OpenCode a Claude Code (`.claude/agents/explorer.md`, `.claude/agents/developer.md`, `.claude/settings.json`, `CLAUDE.md`). Documentación inicial del proyecto (Fase 0) y convenciones de código añadidas a `AGENTS.md`.
- **2026-11-25 (Fase 1):** endpoints de pagos `/api/v1/client-payments` (nuevo `ClientPaymentController`; `ClientPaymentService` devuelve siempre DTO, añade `getById`, `delete`, filtro por usuario; `ClientPaymentRepository.findByUserId`). Decisiones: membresía obligatoria, `status` lo envía el cliente (PAID si no viene), borrado físico.
- **2026-11-25 (Fase 2):** nuevo agente `verifier` (`.claude/agents/verifier.md`). Primera verificación de pagos: veredicto OK, 25/25 pruebas (13 de servicio con Mockito, 12 de controlador con `@WebMvcTest` + `@Import(SecurityConfig.class)`). Ejecutar: `./mvnw test -Dtest=ClientPaymentServiceTest,ClientPaymentControllerTest`.
- **2026-11-25 (Fase 2, ciclo developer → verifier):** validación en pagos (`@NotNull` en userId, clientMembershipId, amount, paymentDate; `@Positive` en amount; `@Valid` en create/update). 37/37 pruebas (12 nuevas de 400 Bad Request).
- **2026-11-25 (Fase 3):** CRUD de membresías: `MembershipPlanController`/`Service`/`Repository` y `ClientMembershipController`/`Service` con sus DTOs; `MembershipPlan` pasa a Lombok y `@Table(name = "membership_plan")`; nueva `ConflictException` (409); validación membresía↔usuario en `ClientPaymentService`. Ciclo developer → verifier: ⚠️ (reasignación con pagos y límites de columna en `MembershipPlanRequest`: `@Size(max=100)`, `@Digits(6,2)`) → corregido → ✅. 122/122 pruebas. Ejecutar: `./mvnw test -Dtest="MembershipPlan*Test,ClientMembership*Test,ClientPayment*Test"`.
- **2026-11-25 (Fase 4):** clave JWT sacada del código (`jwt.secret` / `JWT_SECRET`), expiración configurable (`jwt.expiration-ms`), tokens inválidos → `false` en vez de excepción. `application-example.properties` versionado (excepción en `.gitignore`), README con cómo generar y definir `JWT_SECRET`. Ciclo developer → verifier: ⚠️ (README recomendaba `Get-Random`, no seguro → corregido con `RandomNumberGenerator`). 129/129 pruebas (7 nuevas en `JwtServiceTest`).
- **2026-11-26 (Fase 5, preparación para el frontend):** CORS configurable (`config/CorsConfig`), login en JSON `LoginResponse` {token, role, userId}, 401 en JSON para peticiones sin token o con token inválido (`security/JsonAuthenticationEntryPoint`), `UserResponse` sin `passwordHash` en `/auth/register`, `@Valid` en login y register. Ciclo developer → verifier: ❌ (`/error` no era público: un 400 con token válido salía como 401; faltaban pruebas de CORS y de token inválido) → corregido → ⚠️ no bloqueante (falta prueba de regresión para `/error`). Pruebas nuevas: `AuthControllerTest` (8) y `AuthServiceTest` (3). Suite: 141 pruebas, 140 OK; `CalisthenicsApplicationTests.contextLoads` falla solo porque MySQL no está levantado. Ejecutar: `./mvnw test -Dtest="AuthControllerTest,AuthServiceTest"`.
