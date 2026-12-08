# Microservicio de Usuarios

Proyecto de la Semana 8 de Desarrollo Full Stack III, continuando el trabajo de las semanas 2 y 5. Es parte de un sistema de foros en línea y se encarga del registro, inicio de sesión y administración de usuarios.

El objetivo es practicar una API con Spring Boot, guardar los datos en Oracle y comprobar su funcionamiento desde Postman. Este servicio utiliza el puerto **8081**. El otro proyecto, Foro, consulta a Usuarios para validar las cuentas que publican o comentan.

## Qué permite hacer

- Registrar una cuenta con rol `USUARIO`.
- Iniciar sesión y consultar el perfil, sin mostrar la contraseña.
- Consultar, modificar y eliminar la cuenta propia.
- Como `ADMIN`, listar usuarios, gestionar otras cuentas y cambiar sus roles.

Las contraseñas se guardan con BCrypt. La autenticación de las solicitudes se realiza con Basic Auth.

## Tecnologías y organización

Se utiliza Java 21 como versión de compilación, Spring Boot, Spring Web MVC, Spring Data JPA, Spring Security, Validation y Oracle Cloud. Maven Wrapper viene incluido.

| Carpeta | Contenido |
| --- | --- |
| `src/main/java/usuario/service/model` | Entidad Usuario y roles |
| `src/main/java/usuario/service/repository` | Acceso a los datos |
| `src/main/java/usuario/service/service` | Reglas y operaciones de usuarios |
| `src/main/java/usuario/service/web` | Rutas HTTP y manejo de errores |
| `src/main/java/usuario/service/security` | Autenticación y permisos |
| `sql` | Creación de la tabla y datos de demostración |
| `src/test` | Pruebas automatizadas |

## Configurar Oracle

Se necesita un JDK compatible con Java 21, acceso a Oracle y la wallet de Usuarios. En otro equipo hay que copiar la wallet y completar los accesos locales.

1. Dejar la carpeta `Wallet_usuario` junto a `pom.xml` y `mvnw.cmd`.
2. Copiar `config/application-local.example.properties` como `config/application-local.properties`, si el archivo privado todavía no existe.
3. Completar el usuario y la contraseña de la base de datos. La configuración sigue este formato:

```properties
spring.datasource.username=ADMIN
spring.datasource.password=CLAVE_DE_LA_BASE
spring.datasource.url=jdbc:oracle:thin:@usuarios_low?TNS_ADMIN=./Wallet_usuario
```

La contraseña anterior es un ejemplo para reemplazar. No corresponde a la contraseña de la wallet ni a las cuentas usadas en Postman. La wallet y el archivo privado están excluidos de Git y se entregan por separado.

En una base nueva, ejecutar primero `sql/schema.sql` y después `sql/datos-demo.sql`. Si la tabla y los datos ya están cargados, no repetir estos scripts. La configuración `ddl-auto=validate` comprueba las tablas existentes al iniciar.

## Iniciar desde Visual Studio Code

Abrir una terminal PowerShell en la carpeta `usuarios`, donde está `pom.xml`:

```powershell
cd "C:\Users\Elwer\Documents\Duoc\FullStack lll\Semana 8\usuarios"
.\mvnw.cmd spring-boot:run
```

Si Java no está configurado, establecer `JAVA_HOME` antes de iniciar. Esta es la ruta del equipo de desarrollo; ajustarla según el JDK instalado:

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-27.0.1.0.3"
```

Esperar el mensaje `Started ServiceApplication`. La dirección base es `http://localhost:8081`. Mantener la terminal abierta y usar **Ctrl + C** para detener el servicio. Es una API que se prueba desde Postman.

## Cuentas de demostración

Estas cuentas se incluyen en `sql/datos-demo.sql`:

| Correo | Contraseña de demostración | Rol |
| --- | --- | --- |
| `admin@foro.cl` | `AdminDemo2026!` | ADMIN |
| `ana@foro.cl` | `AnaDemo2026!` | USUARIO |
| `luis@foro.cl` | `LuisDemo2026!` | USUARIO |

Son accesos académicos de la aplicación. En Postman seleccionar **Authorization > Basic Auth**, usar el correo como Username y escribir la contraseña sin espacios. Los servicios están configurados para ejecutarse en el equipo local.

## Rutas principales

Agregar estas rutas a `http://localhost:8081` y reemplazar `{id}` por un ID existente:

| Método | Ruta | Permiso |
| --- | --- | --- |
| POST | `/auth/login` | Cuenta autenticada |
| POST | `/usuarios` | Público; registra con rol USUARIO |
| GET | `/usuarios` | ADMIN |
| GET | `/usuarios/{id}` | Cuenta propia o ADMIN |
| PUT | `/usuarios/{id}` | Cuenta propia o ADMIN |
| DELETE | `/usuarios/{id}` | Cuenta propia o ADMIN |
| PUT | `/usuarios/{id}/rol` | ADMIN |

Para probar el login, enviar `POST http://localhost:8081/auth/login` con Basic Auth y sin cuerpo. Devuelve el perfil con código **200**. No genera un token: Basic Auth se utiliza también en las siguientes solicitudes protegidas.

Para registrar una cuenta, enviar `POST http://localhost:8081/usuarios`, con **No Auth** y **Body > raw > JSON**:

```json
{
  "nombre": "Marcos Video",
  "correo": "marcos.video@foro.cl",
  "clave": "MarcosDemo2026!"
}
```

La respuesta **201** entrega el ID generado. Guardarlo para las pruebas siguientes y usar otro correo si ese ya existe. Para actualizar, enviar el mismo formato mediante `PUT /usuarios/{id}`, cambiando los datos y usando la autenticación del propietario o de ADMIN.

Para cambiar el rol, ADMIN envía `PUT /usuarios/{id}/rol` con `{"rol":"ADMIN"}` o `{"rol":"USUARIO"}`. Modificar el nombre o correo de una cuenta no cambia su rol.

## Comprobar el funcionamiento

1. Validar el login del administrador.
2. Crear un usuario temporal, consultarlo y actualizar su nombre.
3. Consultar `GET /usuarios` con ADMIN: debe devolver **200**. Con USUARIO debe devolver **403**.
4. Revisar en Oracle el cambio guardado:

```sql
SELECT id, nombre, correo, rol FROM usuarios ORDER BY id;
```

5. Eliminar únicamente el usuario temporal: debe devolver **204**, sin cuerpo. Consultar después ese ID con ADMIN: debe devolver **404**.

Para ejecutar las pruebas automatizadas desde esta carpeta:

```powershell
.\mvnw.cmd test
```

Utilizan H2 y no modifican Oracle. La colección de este servicio está en `postman/usuarios.postman_collection.json`; las instrucciones están en `postman/README.md`. Seguir su orden y usar los IDs que devuelven los POST; no asumir que comienzan en 1.

## Problemas frecuentes

| Situación | Qué revisar |
| --- | --- |
| No reconoce `mvnw.cmd` | Entrar en `Semana 8/usuarios`, donde está `mvnw.cmd` |
| 401 | Basic Auth, correo y contraseña sin espacios ni tabulaciones |
| 403 | Rol o permiso sobre la cuenta consultada |
| 404 | ID real devuelto al crear; PUT actualiza registros existentes |
| 409 al registrar | El correo ya puede estar registrado |
| Error de conexión Oracle | Base disponible, wallet y accesos del archivo privado |

La [guía general](../README.md) explica cómo trabajar con ambos microservicios.


## Semana 5: patrón, arquetipo y AWS

Aplicamos Builder al crear usuarios. El servicio construye una entidad nueva con los campos permitidos; el ID lo genera la base. Los cambios de un registro existente siguen usando PUT y verifican sus permisos.

El arquetipo Maven está en `arquetipo`. La [guía de generación](arquetipo/README.md) permite instalar la plantilla y crear un proyecto con otro nombre y paquete. Se generó y probó un proyecto independiente: 5 pruebas H2 aprobadas. La plantilla contiene SQL, pruebas y Dockerfile; excluye wallets y accesos privados.

Dirección AWS: http://3.86.216.48/api/usuarios/. La IP puede cambiar al reiniciar el laboratorio y el acceso HTTP está restringido a la IP autorizada. Usuarios debe estar iniciado para las operaciones protegidas de Foro.

El workflow `.github/workflows/semana5.yml` está preparado para generar el proyecto desde el arquetipo, probarlo y construir su imagen Docker desde esas fuentes. Todavía debe publicarse y ejecutarse en GitHub para demostrar el flujo completo. Los commits requieren autorización; mensaje acordado: `Sumativa semana 5`.

## Cambios de Semana 8

| Método | Ruta | Acceso | Acción |
| --- | --- | --- | --- |
| POST | `/auth/recuperar` | Público | Recibe `{"correo"}` y devuelve un código válido por 10 minutos |
| POST | `/auth/recuperar/confirmar` | Público | Recibe `{"correo","codigo","clave"}` y cambia la contraseña |
| GET | `/usuarios/nombres` | Público | Lista solo `id` y `nombre`, para mostrar autores |

La contraseña exige 10 a 64 caracteres, mayúscula, minúscula, número, símbolo y sin espacios. Al modificar el perfil, si no se envía `clave` se conserva la actual. El código de recuperación se entrega en la respuesta porque no hay servidor de correo; en un sistema real se enviaría por correo.
