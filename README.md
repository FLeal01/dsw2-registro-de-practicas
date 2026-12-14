<img width="2455" height="1651" alt="Logotipo_IPSS" src="https://github.com/user-attachments/assets/aae9e98c-a7d6-4379-b83e-43b13043855f" />

# Registro de Prácticas Profesionales

Sistema web para que un colegio técnico profesional registre, consulte y supervise las prácticas laborales de sus estudiantes egresados. Estudiantes y profesores acceden con perfiles distintos: los estudiantes agregan y leen sus propias prácticas; los profesores, además, supervisan todas, las corrigen y las eliminan.

**Evaluación sumativa · Unidad 3 · Desarrollo de Software Web II** (Instituto Profesional San Sebastián). 
##
**Docente**: Victor Cofré Farías.
##
**Grupo G07**: Monserratt Leal y Fabiola Leal.
##
> Todo el entorno (aplicación, PostgreSQL y Redis) se levanta con un solo comando:
> `docker compose up -d --build`

---

## Tabla de contenidos

1. [Funcionalidades](#1-funcionalidades)
2. [Arquitectura](#2-arquitectura)
3. [Tecnologías](#3-tecnologías-y-por-qué-se-eligieron)
4. [Decisiones de diseño](#4-decisiones-de-diseño)
5. [Modelo de datos](#5-modelo-de-datos)
6. [Estructura del proyecto](#6-estructura-del-proyecto)
7. [Requisitos previos](#7-requisitos-previos)
8. [Puesta en marcha](#8-puesta-en-marcha)
9. [Acceso a la aplicación y a las bases de datos](#9-acceso-a-la-aplicación-y-a-las-bases-de-datos)
10. [Pruebas](#10-pruebas)
11. [Seguridad](#11-seguridad)
12. [Detener el entorno y conservar los datos](#12-detener-el-entorno-y-conservar-los-datos)
13. [Solución de problemas](#13-solución-de-problemas)
14. [Evidencias (Imágenes)](#14-evidencias)
15. [Referencias](#15-referencias)

---

## 1. Funcionalidades

### Por perfil

| Funcionalidad | Estudiante | Profesor |
|---|:---:|:---:|
| Agregar una práctica propia | ✅ | ✅ (en nombre de cualquier estudiante) |
| Leer prácticas | ✅ solo las suyas | ✅ todas, paginadas |
| Actualizar una práctica | ❌ | ✅ |
| Eliminar una práctica (con confirmación) | ❌ | ✅ |
| Mantenedor de estudiantes y profesores (crear, editar, eliminar, crear cuenta) | ❌ | ✅ |
| Historial de auditoría (quién cambió qué y cuándo) | ❌ | ✅ |
| Comprobación de la conexión a Redis | ❌ | ✅ |
| Cambiar su contraseña | ✅ | ✅ |
| Editar su perfil (carrera y teléfono) | ✅ | — |

Los permisos se validan **en el servidor**; ocultar botones en la interfaz no es la única barrera.

### Cuenta y perfil

- **Primer ingreso:** las cuentas de estudiante que crea el profesor usan una contraseña inicial. Hasta que el estudiante la cambie, cualquier página lo redirige al formulario de cambio.
- **Mi perfil:** el estudiante puede actualizar su **carrera** y un **teléfono de contacto**. El **nombre, los apellidos y el correo no se pueden editar** desde su cuenta; solo el profesor los corrige.
- **Cambiar contraseña:** disponible en todo momento desde el menú lateral. Exige la contraseña actual y que la nueva sea distinta y cumpla la **política de contraseñas** (ver abajo).
- **Política de contraseñas:** toda contraseña que se define dentro de la aplicación (cambio de contraseña y contraseña inicial de un estudiante) debe tener **al menos 8 caracteres** (máximo 72 bytes) e incluir **una mayúscula, una minúscula, un número y un símbolo**. Se comprueba en el navegador y, de forma definitiva, en el servidor (`PoliticaClave`). La `DEMO_PASSWORD` de las cuentas de demostración solo exige los 12 caracteres.
- **Ver/ocultar contraseña:** el botón *Mostrar / Ocultar* aparece en el inicio de sesión y en el cambio de contraseña, para comprobar lo que se escribe.

### Datos que se registran

| Entidad | Campos |
|---|---|
| Estudiante | nombre completo, carrera, correo, teléfono (opcional) |
| Práctica | fecha de inicio, fecha de término, descripción de las actividades |
| Empresa | nombre, rubro, dirección, teléfono, correo |
| Jefe directo | nombre, contacto |
| Profesor supervisor | nombre, correo |

### Validaciones destacadas

- La **fecha de término no puede ser anterior a la de inicio**. El calendario bloquea esos días, el formulario muestra el error junto al campo, el servicio vuelve a comprobarlo y la base de datos tiene una restricción `CHECK`.
- Correos válidos, largos máximos, campos obligatorios y teléfono con formato razonable.
- **Control de versiones optimista:** si dos personas editan el mismo registro, la segunda recibe un aviso en lugar de sobrescribir silenciosamente.

---

## 2. Arquitectura

```mermaid
flowchart LR
    N["Navegador<br/>localhost:8080"] -->|HTTP| A
    subgraph Docker["Red de Docker Compose"]
        A["app<br/>Spring Boot 3.5 · Java 21<br/>:8080"]
        P[("postgres<br/>PostgreSQL 17<br/>:5432")]
        R[("redis<br/>Redis 8<br/>:6379")]
    end
    A -->|"JDBC postgres:5432"| P
    A -->|"redis:6379"| R
    P --- VP[/"volumen postgres_u3"/]
    R --- VR[/"volumen redis_u3"/]
    C["Cliente SQL<br/>localhost:3307"] -->|"3307 → 5432"| P
```

La aplicación sigue una arquitectura en capas:

```
Navegador → Controlador (valida formulario) → Servicio (permisos, reglas, @Transactional)
          → Repositorio (Spring Data JPA) → PostgreSQL
                                          ↘ Envers → tablas de auditoría (*_aud)
```

| Servicio de Compose | Puerto en el computador | Puerto interno | Función |
|---|---|---|---|
| `app` | `8080` | `8080` | Aplicación web |
| `postgres` | `3307` | `5432` | Base de datos relacional |
| `redis` | *(no se publica)* | `6379` | Base NoSQL, solo accesible desde la red de Docker |

---

## 3. Tecnologías y por qué se eligieron

| Tecnología | Versión | Función en el proyecto | Por qué esta y no otra |
|---|---|---|---|
| **Java** | 21 (LTS) | Lenguaje de la aplicación | Versión de soporte prolongado (LTS), compatible con Spring Boot 3.5 y la usada por la imagen de Docker. |
| **Spring Boot** | 3.5 | Servidor web, inyección de dependencias, configuración | Integra web, seguridad, JPA y Redis con configuración mínima y un servidor Tomcat embebido: un solo JAR ejecutable. |
| **Spring MVC + Thymeleaf** | — | Controladores y vistas HTML generadas en el servidor | El caso es una aplicación de formularios; renderizar en el servidor evita una API aparte y un framework de frontend, y Thymeleaf escapa el HTML por defecto (protege contra XSS). |
| **Spring Data JPA + Hibernate** | Hibernate 6.6 | Repositorios y mapeo objeto-relacional | Implementa el CRUD sin escribir SQL repetitivo, soporta herencia entre entidades y bloqueo optimista, y es la base que exige la rúbrica. |
| **PostgreSQL** | 17 | Base de datos principal | Cumple ACID, tiene claves foráneas, restricciones `CHECK` y concurrencia MVCC; los datos del caso son relacionales (estudiante–práctica–empresa–profesor). |
| **Hibernate Envers** | 6.6 | Auditoría de cambios | Registra automáticamente cada alta, modificación y eliminación junto con la cuenta responsable, sin código adicional en cada servicio. |
| **Redis** | 8 | Base NoSQL clave-valor | Cumple el requisito de conectar un sistema no relacional. Se usa para una comprobación técnica (escribir, leer y borrar una clave temporal con expiración); no almacena datos personales. |
| **Spring Security** | 6.5 | Autenticación, roles, CSRF | Estándar del ecosistema: inicio de sesión por formulario, contraseñas con BCrypt, protección CSRF y autorización por rol sin reinventar mecanismos de seguridad. |
| **Bean Validation** | — | Validación de formularios | Reglas declarativas (`@NotBlank`, `@Email`, `@Size`, `@AssertTrue`) reutilizables en formulario y servicio. |
| **H2** | — | Base en memoria **solo para pruebas rápidas** | Permite ejecutar la suite sin Docker ni credenciales. La integración real se verifica aparte con PostgreSQL. |
| **JUnit 5 + Spring Test + MockMvc** | — | Pruebas | Verifican permisos, CRUD, integridad, transacciones y auditoría contra el contexto real de Spring. |
| **Maven (Maven Wrapper)** | 3.9 | Compilación y dependencias | El *wrapper* (`mvnw`) fija la versión de Maven: no hay que instalarla. |
| **Docker y Docker Compose** | — | Entorno reproducible | Un único comando levanta aplicación, PostgreSQL y Redis con la misma configuración en cualquier equipo. |

---

## 4. Decisiones de diseño

### PostgreSQL como base principal (y qué se consideró)

| Motor | Decisión | Fundamento |
|---|---|---|
| **PostgreSQL** | ✅ Principal | Integridad referencial, restricciones `CHECK`, transacciones y buen soporte en Hibernate y Envers. |
| MySQL / MariaDB | Alternativa válida, no elegida | También sirve para este caso (InnoDB, claves foráneas y, desde MySQL 8.0.16, `CHECK` aplicadas). Se eligió PostgreSQL por su manejo estricto de restricciones y tipos, sin diferencias de rendimiento medidas. |
| H2 | ✅ Solo pruebas | Base embebida y en memoria: ideal para pruebas rápidas, no para datos reales. |
| **Redis** | ✅ NoSQL de apoyo | Adecuada para datos efímeros y de acceso rápido; no reemplaza a la base relacional. Se usa con contraseña, tiempos de espera, expiración de claves y persistencia AOF. |


### Herencia `JOINED` para personas

`Persona` es una clase abstracta con `Estudiante` y `Profesor` como subtipos. Con la estrategia `JOINED`, los datos comunes (nombre, correo) viven en una tabla y los específicos (carrera, teléfono) en otra. Así no hay columnas nulas por subtipo y se conservan claves foráneas hacia `Persona`.

### Cuentas separadas de las personas

`Usuario` guarda la cuenta, el hash de contraseña y el rol, y se enlaza 1:1 con `Persona`. Una persona puede existir sin cuenta (por ejemplo, un profesor supervisor que aún no accede al sistema), y las credenciales **no se auditan**.

### Transacciones en la capa de servicio

Los servicios se marcan con `@Transactional(readOnly = true)` y solo las operaciones de escritura abren una transacción de escritura. Crear una práctica implica guardar empresa, jefe directo y práctica; si algo falla, **todo se revierte**, incluida la auditoría. Hay una prueba que induce un fallo y comprueba que no queda nada a medias.

### Bloqueo optimista

`Persona` y `Practica` tienen un campo `@Version`. Un formulario abierto con datos antiguos se rechaza al enviarlo, en lugar de pisar el trabajo de otra persona.

### Auditoría con Envers

Cada cambio en prácticas, empresas, jefes y personas genera una revisión con el instante y la cuenta responsable. Con `store_data_at_delete=true` también se conserva el contenido de los registros eliminados. El profesor consulta todo en **Historial**.

### Configuración y secretos fuera del código

Las contraseñas viven en un archivo `.env` local que **no se versiona**; `compose.yaml` y `application.properties` solo referencian variables. No hay contraseñas reales en el código ni en la imagen de Docker.

### Docker: construcción en dos etapas

El `Dockerfile` compila con Maven y Java 21 en una primera etapa y copia solo el JAR a una imagen con JRE 21, que se ejecuta con un usuario sin privilegios y sistema de archivos de solo lectura. No hace falta tener Java ni Maven instalados para ejecutar el proyecto.

### Dos modalidades de prueba

Las pruebas rápidas usan H2 (sin Docker). Las de integración corren dentro de la red de Docker contra la base `practicas_test` de PostgreSQL —nunca contra `practicas`, porque cada ejecución crea y elimina el esquema— y activan la prueba de Redis.

### `ddl-auto=update` (decisión consciente)

El esquema lo genera Hibernate. Es adecuado para un entorno académico; en producción se usarían migraciones versionadas (Flyway o Liquibase). Ver [Limitaciones](#15-limitaciones-y-trabajo-futuro).

---

## 5. Modelo de datos

```mermaid
erDiagram
    PERSONA ||--o| USUARIO : "tiene cuenta"
    PERSONA ||--|| ESTUDIANTE : "JOINED"
    PERSONA ||--|| PROFESOR : "JOINED"
    ESTUDIANTE ||--o{ PRACTICA : realiza
    PROFESOR ||--o{ PRACTICA : supervisa
    EMPRESA ||--o{ PRACTICA : recibe
    EMPRESA ||--o{ JEFE_DIRECTO : emplea
    JEFE_DIRECTO ||--o{ PRACTICA : dirige

    PERSONA {
        bigint id PK
        varchar nombre
        varchar correo
        bigint version
    }
    ESTUDIANTE {
        bigint id PK
        varchar carrera
        varchar telefono
    }
    USUARIO {
        varchar nombre PK
        varchar password_hash
        varchar rol
        boolean debe_cambiar_clave
        bigint persona_id FK
    }
    EMPRESA {
        bigint id PK
        varchar nombre
        varchar rubro
        varchar direccion
        varchar telefono
        varchar correo
    }
    JEFE_DIRECTO {
        bigint id PK
        varchar nombre
        varchar contacto
        bigint empresa_id FK
    }
    PRACTICA {
        bigint id PK
        bigint estudiante_id FK
        bigint profesor_id FK
        bigint empresa_id FK
        bigint jefe_id FK
        date inicio
        date termino
        varchar actividades
        bigint version
    }
```

Restricciones relevantes: `CHECK (termino >= inicio)` en `practica`; índices en `estudiante_id` y `profesor_id`; todas las claves foráneas son obligatorias; las tablas de auditoría (sufijo `_aud`) y la de revisiones las crea Envers.

---

## 6. Estructura del proyecto

```
.
├── Dockerfile                  Construcción en dos etapas (Maven + JRE 21)
├── compose.yaml                Servicios: app, postgres, redis y pruebas
├── .env.example                Plantilla de variables (sin contraseñas)
├── pom.xml · mvnw · mvnw.cmd   Maven y Maven Wrapper
├── infra/postgres/             Script que crea el usuario u3_app y la base practicas_test
├── docs/evidencias/            Capturas de pantalla de la entrega
├── src/main/java/cl/developermonse/practicas/
│   ├── config/                 Seguridad, datos de demostración, interceptor de clave, Envers
│   ├── controller/             Controladores web (prácticas, personas, cuenta, errores)
│   ├── form/                   Objetos de formulario con validaciones
│   ├── model/                  Entidades JPA (Persona, Estudiante, Profesor, Práctica…)
│   ├── repository/             Repositorios Spring Data
│   └── service/                Reglas de negocio, permisos y transacciones
├── src/main/resources/
│   ├── application.properties  Conexiones, pool, sesión y Redis
│   ├── templates/              Vistas Thymeleaf
│   └── static/                 CSS y JavaScript
└── src/test/                   Pruebas de integración
```

---

## 7. Requisitos previos

- **Docker** con Docker Compose v2 (comando `docker compose`). En Windows o macOS, Docker Desktop.
- **Java 21** *solo* si se quiere ejecutar `./mvnw verify` directamente (no es necesario para ejecutar la aplicación).
- Puertos libres en el computador: **8080** y **3307**.

---

## 8. Puesta en marcha

### 8.1 Preparar el archivo `.env`

```sh
cp .env.example .env          # PowerShell: Copy-Item .env.example .env
```

Completar los cuatro valores con contraseñas propias, sin comillas ni espacios:

| Variable | Uso |
|---|---|
| `DB_ADMIN_PASSWORD` | Administrador de PostgreSQL (usuario `practicas`) |
| `DB_PASSWORD` | Usuario `u3_app`, con el que se conectan la aplicación y las pruebas |
| `REDIS_PASSWORD` | Contraseña de Redis |
| `DEMO_PASSWORD` | Contraseña de las cuentas de demostración. **Mínimo 12 caracteres** o la aplicación no inicia |

`.env` está en `.gitignore`: **no debe subirse al repositorio ni incluirse en la entrega**. Si falta alguna variable, `docker compose` se detiene e indica cuál.

### 8.2 Construir y levantar

```sh
docker compose up -d --build
```

Compila la aplicación dentro de Docker, crea la imagen y arranca los tres servicios. La primera vez tarda unos minutos. Para seguir el arranque:

```sh
docker compose ps
docker compose logs -f app
```

Está listo cuando `postgres` figura como `healthy` y el registro de `app` muestra `Started PracticasApplication`.

---

## 9. Acceso a la aplicación y a las bases de datos

### Aplicación

Abrir **http://localhost:8080/login**.

En una base vacía se crean tres cuentas de demostración, todas con la contraseña de `DEMO_PASSWORD`:

| Usuario | Rol |
|---|---|
| `profesor` | Profesor |
| `estudiante.a` | Estudiante |
| `estudiante.b` | Estudiante |

> Las cuentas se crean **solo si la base está vacía**. Cambiar `DEMO_PASSWORD` después no modifica cuentas que ya existen.

Para ver el cambio de contraseña obligatorio, ingresar como `profesor`, abrir **Estudiantes → Incorporar estudiante** y crear un estudiante con cuenta; al ingresar con él se pedirá definir una contraseña personal.

### PostgreSQL

| Dato | Valor |
|---|---|
| Servidor | `localhost` |
| Puerto | `3307` |
| Base | `practicas` |
| Usuario | `u3_app` (contraseña `DB_PASSWORD`) o `practicas` (contraseña `DB_ADMIN_PASSWORD`) |

```sh
docker compose exec postgres psql -U practicas -d practicas
```

Dentro de `psql`, `\q` para salir.

### Redis

No se publica en el computador; solo la aplicación lo alcanza como `redis:6379`. Para revisarlo:

```sh
docker compose exec redis redis-cli
```

y luego `AUTH <REDIS_PASSWORD>`. La aplicación también ofrece la pantalla **Conexiones** (solo profesor) para comprobarlo.

---

## 10. Pruebas

La suite contiene **44 casos** de integración (41 métodos de prueba; uno es parametrizado con tres valores). Solo uno depende de Redis.

### Qué verifican

| Área | Qué se comprueba |
|---|---|
| Permisos | Acceso anónimo redirige al login; el estudiante solo ve lo suyo, no puede suplantar propietarios ni editar/eliminar; solo el profesor entra a los mantenedores. |
| CRUD | El profesor completa crear, leer, actualizar y eliminar; las personas con prácticas no se eliminan. |
| Validaciones | Fechas invertidas, correos inválidos, actividades fuera de límite, empresa con correo y rubro obligatorios. |
| Transacciones | Un fallo en medio de una operación compuesta revierte práctica, empresa, jefe y auditoría. |
| Concurrencia | Los formularios con versión antigua se rechazan sin perder cambios. |
| Herencia | Los subtipos y sus relaciones se recuperan correctamente. |
| Cuenta | Primer ingreso obligatorio, política de contraseñas (mayúscula, minúscula, número, símbolo), edición de perfil sin tocar nombre ni correo. |
| Redis | Escritura, lectura y borrado de una clave temporal (solo con `TEST_REDIS=true`). |

### Modalidad 1: pruebas rápidas con H2 (requiere Java 21)

```sh
./mvnw verify          # Windows: mvnw.cmd verify
```

No necesita Docker, no toca los datos de demostración y omite la prueba de Redis.

### Modalidad 2: integración con PostgreSQL y Redis reales (solo Docker)

```sh
docker compose --profile pruebas run --rm pruebas
```

Corre la suite dentro de la red de Docker, contra la base **`practicas_test`** y el Redis del proyecto. La base `practicas_test` es exclusiva de las pruebas y se crea sola al inicializar el volumen de PostgreSQL. Si el volumen ya existía antes de este cambio, crearla una vez:

```sh
docker compose exec postgres createdb -U practicas -O u3_app practicas_test
```

Al terminar debe aparecer `BUILD SUCCESS`.

---

## 11. Seguridad

| Medida | Detalle |
|---|---|
| Contraseñas | Se almacenan con BCrypt; nunca en texto plano ni en la auditoría. Política: 8+ caracteres con mayúscula, minúscula, número y símbolo. |
| Autorización | Reglas por rol en `Seguridad` y verificación de propiedad en cada servicio. |
| CSRF | Activo en todos los formularios `POST`. |
| Sesión | Cookie `HttpOnly` y `SameSite=Lax`; expira a los 20 minutos de inactividad. |
| Cambio obligatorio | Un interceptor redirige a las cuentas con contraseña inicial hasta que la cambien. |
| Errores | No se muestran mensajes internos ni trazas al usuario. |
| Docker | La aplicación corre como usuario sin privilegios, con sistema de archivos de solo lectura y límite de memoria; PostgreSQL y la aplicación se publican solo en `127.0.0.1`; Redis no se publica. |
| Secretos | En `.env` (ignorado por Git); ninguna contraseña real en el código ni en `compose.yaml`. |

---

## 12. Detener el entorno y conservar los datos

```sh
docker compose down
```

Detiene y elimina los contenedores **pero conserva los volúmenes** `postgres_u3` y `redis_u3`: al volver a ejecutar `docker compose up -d --build` los datos siguen ahí.

Para borrar también los datos y empezar desde cero:

```sh
docker compose down -v
```

Después de modificar el código, `docker compose up -d --build` reconstruye la imagen.

> Las contraseñas de PostgreSQL y Redis se fijan al crear los volúmenes. Si se cambian después en `.env`, ver la siguiente sección.

---

## 13. Solución de problemas

| Síntoma | Causa probable y solución |
|---|---|
| `Definir DB_PASSWORD en .env` | Falta una variable o el archivo no se llama exactamente `.env`. |
| La aplicación se reinicia y el registro menciona `DEMO_PASSWORD` | Tiene menos de 12 caracteres. |
| `port is already allocated` | Otro programa usa el puerto 8080 o 3307. |
| Entro al login pero la contraseña no funciona | Las cuentas de demostración se crearon con otra `DEMO_PASSWORD` cuando la base estaba vacía. Usar esa contraseña o recrear los datos con `docker compose down -v`. |
| `password authentication failed for user "u3_app"` | El volumen de PostgreSQL ya existía con otra contraseña (ver abajo). |

**Contraseña de `u3_app` distinta a la del volumen.** PostgreSQL guarda esa contraseña dentro del volumen la primera vez y el script de inicialización no se repite. Hay tres soluciones:

1. **Conservar los datos con la contraseña antigua:** poner en `.env` el `DB_PASSWORD` con el que se creó el volumen.
2. **Conservar los datos con la contraseña nueva:**
   ```sh
   docker compose exec postgres psql -U practicas -d practicas
   ```
   Dentro de `psql`: `\password u3_app`, escribir el mismo valor que `DB_PASSWORD`, salir con `\q` y ejecutar `docker compose up -d`.
3. **Empezar de cero (borra los datos):** `docker compose down -v` y luego `docker compose up -d --build`.

---

## 14. Evidencias


### E01 · Entorno en ejecución

![E01 · Servicios en ejecución]
<img width="1040" height="173" alt="docker ps" src="https://github.com/user-attachments/assets/92ca8621-d3be-4fa8-95a5-dca7ef93de08" />
<img width="1033" height="932" alt="docker_app" src="https://github.com/user-attachments/assets/c5d22db6-9263-48f7-9d58-60f05e7b74a2" />
### E02 · Inicio de sesión con botón Mostrar/Ocultar

*Profesor*
<img width="971" height="1028" alt="1_login" src="https://github.com/user-attachments/assets/8aa5930d-7d6c-4a9c-8009-7e8f5b683278" />

*Estudiante*
<img width="973" height="545" alt="3_estudiante_login_1" src="https://github.com/user-attachments/assets/81b34fe6-08ea-4a0e-9ec9-74965ac60f61" />


### E03 · Cambio de contraseña obligatorio

*Estudiante*
<img width="972" height="669" alt="3_estudiante_login_2" src="https://github.com/user-attachments/assets/f5769393-227b-4db1-aa19-cc61a5b012a8" />

### E04 · Perfil del estudiante

<img width="972" height="1032" alt="6_perfil_estudiante" src="https://github.com/user-attachments/assets/63695cec-5381-43ed-a718-b0e190726f0b" />

### E05 · Estudiante registra una práctica

<img width="975" height="1029" alt="8_nueva_practica_1" src="https://github.com/user-attachments/assets/4ce12a76-2c30-40e7-92e4-22ea6718f77f" />

<img width="961" height="1033" alt="8_nueva_practica_2" src="https://github.com/user-attachments/assets/d1b6bfdd-d086-425c-a2b4-d8f8812b5001" />

<img width="972" height="1028" alt="8_nueva_practica_3" src="https://github.com/user-attachments/assets/36041361-f4bc-485a-a4e4-b9903f798c11" />

<img width="974" height="1033" alt="8_creacion_practica_exitosa" src="https://github.com/user-attachments/assets/17ebc183-8512-4016-97cd-ac53b3f3d37e" />

### E06 · Validación de fechas

<img width="972" height="1028" alt="8_nueva_practica_3" src="https://github.com/user-attachments/assets/36041361-f4bc-485a-a4e4-b9903f798c11" />

### E07 · Estudiante consulta solo sus prácticas
![E07 · Listado del estudiante]
<img width="975" height="1031" alt="3_estudiante_login_3_lis_pract" src="https://github.com/user-attachments/assets/87cea487-d365-4b82-9983-c143f6594a00" />



### E08 · Profesor ve todas las prácticas

![E08 · Listado del profesor]
<img width="1082" height="1031" alt="lista_pacticas" src="https://github.com/user-attachments/assets/5a6185e2-8abb-46f4-85ac-be56562f9589" />

### E09 · Profesor actualiza una práctica

![E09 · Actualización de una práctica]
<img width="972" height="1030" alt="10_edit_practica" src="https://github.com/user-attachments/assets/d00aae24-6e32-4729-954b-dd527c5e9fac" />
<img width="972" height="1030" alt="10_edit_practica_exitoso" src="https://github.com/user-attachments/assets/1206faf8-f57f-4ece-9e85-72576c886b2d" />
<img width="976" height="1032" alt="10_edit_practica_exitoso_2" src="https://github.com/user-attachments/assets/0e86669f-6789-436a-8e0c-c3758c526c4d" />

### E10 · Profesor elimina una práctica

![E10 · Eliminación de una práctica]
<img width="1082" height="1029" alt="12_practica_eliminada" src="https://github.com/user-attachments/assets/a0672ed7-9284-4150-ad58-e29832daf132" />

### E11 · Mantenedor de estudiantes

![E11 · Mantenedor de estudiantes]
<img width="974" height="1030" alt="6_estudiante_registrado_exitosamente" src="https://github.com/user-attachments/assets/e7e387f8-c652-48c7-a08b-e238daf1cfaa" />

### E12 · Historial de auditoría

![E12 · Historial de auditoría]
<img width="1082" height="1028" alt="14_historial1" src="https://github.com/user-attachments/assets/a586e14f-4d65-4500-9c5a-c9002dba1d4f" />
<img width="1080" height="1030" alt="14_historial2" src="https://github.com/user-attachments/assets/bf72dac6-e1f9-4f85-97bd-d20aa2e1b6d0" />

### E13 · Conexión a Redis

![E13 · Comprobación de Redis]
<img width="1085" height="1028" alt="15_redis" src="https://github.com/user-attachments/assets/0c32f15b-4132-4372-a0c3-7e434e9cf18d" />

### E14 · Estructura en PostgreSQL

![E14 · Tablas en PostgreSQL]
<img width="853" height="884" alt="16_dt_d" src="https://github.com/user-attachments/assets/2c301fdf-17b5-4ac3-ac66-a770acd81a83" />

### E15 · Pruebas rápidas

![E15 · Pruebas con H2]
<img width="1173" height="867" alt="19_verify1" src="https://github.com/user-attachments/assets/9b3b1dfe-0311-47b6-9303-3ea576344eca" />

### E16 · Pruebas de integración

![E16 · Pruebas con PostgreSQL y Redis]
<img width="1178" height="842" alt="20_" src="https://github.com/user-attachments/assets/5584c729-1714-4b56-b271-05c8566f749a" />

### E17 · Persistencia de datos

![E17 · Persistencia tras reiniciar]
<img width="543" height="309" alt="18" src="https://github.com/user-attachments/assets/4bc6e4c1-ccdf-48b3-bbe7-e19f5f7301e6" />



### E18 · Acceso denegado

*Un estudiante no puede ver practicas ajenas*
![E18 · Acceso denegado]
<img width="970" height="479" alt="8_8_error_pract_ajena" src="https://github.com/user-attachments/assets/3549ea10-0ea1-4907-9a67-d3bf765ce97e" />

---
