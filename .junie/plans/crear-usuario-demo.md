---
sessionId: session-261205-185456-hnta
---

# Requisitos

### Objetivo
Al iniciar la API para una presentación local, disponer de un administrador y una cuenta colaboradora con la que probar el acceso. La carga de sectores y cultivos que ya existe debe continuar funcionando.

### Alcance y criterios
- Mantener la creación de `ADMIN` en `AdminBootstrap`, usando sus variables `BOOTSTRAP_ADMIN_*` existentes.
- Añadir una cuenta de muestra `COLABORADOR` a la carga de demo unificada en `DemoDataBootstrap`.
- Mantener la cuenta demo desactivada por defecto y habilitarla explícitamente en el entorno local.
- No duplicar ni sobrescribir una cuenta cuyo correo ya exista; almacenar contraseñas codificadas en la base de datos. Para facilitar la demo académica, documentar en `README.md` la línea local completa con los valores proporcionados por el usuario y advertir que no deben usarse fuera de esta demo.
- No cambiar el registro público, los roles disponibles ni los permisos de seguridad.

# Diseño técnico

### Implementación actual
`AdminBootstrap` (`src/main/java/com/example/huertasaludable/api/config/AdminBootstrap.java`) implementa `ApplicationRunner`, crea el administrador solo con `BOOTSTRAP_ADMIN_*`, normaliza el correo y usa `PasswordEncoder`. `DemoDataBootstrap` (`src/main/java/com/example/huertasaludable/api/config/DemoDataBootstrap.java`) carga tres sectores y cuatro cultivos, pero su retorno temprano actual depende de que ambas tablas estén vacías. `Usuario` (`.../usuario/Usuario.java`) requiere nombre, correo, contraseña, rol y taller/grupo; `UsuarioRepository` (`.../usuario/UsuarioRepository.java`) ya ofrece `existsByEmailIgnoreCase`. `SecurityConfig` protege la gestión de usuarios para `ADMIN`; el registro público en `AuthService` solo asigna `COLABORADOR`.

### Decisión
Seguir la opción elegida: incorporar la carga de la cuenta colaboradora en `DemoDataBootstrap`, manteniendo `AdminBootstrap` separado para la cuenta administrativa. Separar las condiciones de carga de horticultura y usuario para que tener sectores o cultivos existentes no omita la cuenta demo.

### Cambios previstos
- En `src/main/resources/application.properties`, declarar configuración para la cuenta colaboradora mediante variables de entorno y mantenerla deshabilitada por defecto (`DEMO_USERS_ENABLED=false`). Exigir nombre, correo y contraseña únicamente cuando se habilite la carga.
- En `DemoDataBootstrap`, inyectar `UsuarioRepository` y `PasswordEncoder`. Crear un usuario `COLABORADOR` activo con el taller/grupo configurado, normalizar su correo y codificar la contraseña; omitir la inserción si ese correo ya existe.
- Mantener independiente la carga hortícola existente, que actualmente se omite si ya hay sectores o cultivos. La cuenta administrativa seguirá configurándose por las variables documentadas para `AdminBootstrap`.
- En `README.md`, documentar cómo habilitar ambas cuentas con la línea completa de variables proporcionada por el usuario, indicando que esos valores son solo para la demo local académica.

# Pruebas

### Validaciones
Ampliar `src/test/java/com/example/huertasaludable/api/config/DemoDataBootstrapTest.java`, usando el patrón existente de JUnit 5, Mockito y `ArgumentCaptor`.

- Cuando la carga de usuarios está habilitada y el correo no existe, comprobar que se persiste un `COLABORADOR` con los datos configurados y contraseña codificada por `PasswordEncoder`.
- Comprobar que un correo existente no se sobrescribe y que una carga deshabilitada no consulta ni guarda usuarios.
- Comprobar que el usuario puede crearse aunque ya existan sectores o cultivos, y que las pruebas actuales de sectores/cultivos siguen pasando.
- Ejecutar ` .\mvnw.cmd test` y verificar que no haya errores de formato con `git diff --check`.

# Delivery Steps

### ✓ Step 1: Añadir la cuenta colaboradora configurable a la carga demo
`DemoDataBootstrap` puede crear una cuenta colaboradora local sin alterar la carga existente de sectores y cultivos.
- Declara en `src/main/resources/application.properties` las propiedades de nombre, correo, taller/grupo y contraseña, además del interruptor `DEMO_USERS_ENABLED` desactivado por defecto.
- Inyecta `UsuarioRepository` y `PasswordEncoder` en `DemoDataBootstrap`.
- Separa la condición de carga del usuario de la condición que exige tablas hortícolas vacías.
- Crea el usuario con rol `COLABORADOR`, estado activo, correo normalizado y contraseña codificada; omite el guardado si el correo ya está registrado.
- Deja `AdminBootstrap` y su configuración existente como única vía para crear el administrador.

### ✓ Step 2: Probar y documentar el flujo de demo local
Las pruebas confirman que la carga es segura e idempotente, y el README explica cómo habilitarla en local.
- Amplía `DemoDataBootstrapTest` para cubrir creación, rol, codificación de contraseña, correo preexistente, carga deshabilitada y tablas de sectores/cultivos ya pobladas.
- Actualiza `README.md` con la línea completa de variables proporcionada por el usuario para la demo local y aclara que no se debe reutilizar fuera de esta demo académica.
- Ejecuta ` .\mvnw.cmd test` y `git diff --check`.