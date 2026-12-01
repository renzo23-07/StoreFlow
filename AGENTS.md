# AGENTS.md — StoreFlow | Contexto y reglas para Codex

> Documento de arranque para cualquier agente que trabaje en StoreFlow.
> Última revisión contextual: 30 de noviembre de 2026.
> **Importante:** este documento recoge decisiones de producto y propuestas técnicas de conversaciones previas. **No certifica que cada archivo, endpoint, migración o prueba exista o funcione en el repositorio local.** Antes de programar, inspecciona el código y la base de datos reales.

## 1. Qué es StoreFlow

**StoreFlow** es un ERP móvil, inicialmente orientado a micro y pequeñas tiendas comerciales, cuyo núcleo es la **gestión de ventas al crédito, cuentas por cobrar y cobranza**. Se quiere administrar múltiples tiendas con una sola cuenta de usuario, registrar clientes y productos, crear ventas al crédito y cuotas, registrar abonos, controlar saldos y vencimientos, generar reportes y, en una etapa posterior, incorporar análisis predictivo de morosidad.

La aplicación móvil será utilizada principalmente por propietarios, administradores y personal autorizado de tiendas. Los clientes también podrán disponer de una cuenta propia para consultar sus deudas y movimientos en las tiendas correspondientes, con aislamiento de datos entre tiendas.

**Idioma funcional:** español. **Contexto inicial:** Perú; moneda habitual PEN y zona horaria `America/Lima`, pero modelar estos datos por tienda para no codificarlos globalmente.

## 2. Tecnologías y arquitectura acordadas (decisiones)

### Backend: `storeflow-api/`
- Java **25**, Spring Boot **4.1.2** (según los registros y la configuración con los que se inició el proyecto).
- Maven, Spring Web MVC, Spring Data JPA / Hibernate, Spring Security, Validation.
- PostgreSQL; base de datos local de desarrollo: `storeflow_db`.
- API REST JSON, prefijo propuesto `/api/v1`.
- Autenticación basada en JWT Bearer (diseño propuesto; verificar su implementación y pruebas).
- **Arquitectura decidida: monolito modular**, con separación por dominios de negocio y responsabilidades por capas.
- Aplicar **SOLID de manera pragmática**, evitando interfaces y capas vacías o sobreingeniería.
- Reglas críticas de negocio en servicios transaccionales; entidades JPA para persistencia; controladores delgados, DTOs de entrada/salida y repositorios de acceso a datos.

### Aplicación móvil: `storeflow-mobile/`
- React Native + **Expo** + **TypeScript**, creado inicialmente con plantilla Expo **SDK 58** (confirmar en `package.json`).
- Editor: VS Code; gestor de paquetes: **pnpm** (`pnpm-lock.yaml`). **No mezclar lockfiles npm y pnpm.**
- Expo Router para navegación; arquitectura frontend **por funcionalidades (feature-based)**.
- Axios como cliente HTTP. Zustand para estado local/global y TanStack Query para estado del servidor cuando aporte valor.
- React Hook Form + Zod para formularios; Expo SecureStore para tokens en dispositivos móviles.
- Desarrollo validado en celular físico con **Expo Go**; la comunicación de prueba con Spring Boot mediante `/api/v1/health` llegó a mostrar `UP` según la conversación.

### Estructura de trabajo esperada
```text
StoreFlow/
├── AGENTS.md                # Este documento. Colocarlo aquí.
├── storeflow-api/           # Spring Boot
└── storeflow-mobile/        # React Native / Expo
```

**No reestructurar masivamente los proyectos sin analizar lo que ya existe.** Si un módulo o archivo ya está implementado, inspeccionarlo y modificarlo en lugar de crear duplicados.

## 3. Reglas de negocio NO NEGOCIABLES

### 3.1 Usuarios, tiendas y acceso multitienda
1. Un usuario puede crear, poseer o administrar **varias tiendas**.
2. Cada tienda tiene sus propios clientes asociados, cuentas por cobrar, ventas, productos y movimientos. **Toda consulta u operación de datos de tienda debe estar acotada a `storeId` y autorizada.**
3. Una misma persona física puede comprar en **distintas tiendas** de StoreFlow. Los perfiles de cliente por tienda y sus cuentas se mantienen separados; no compartir deuda entre tiendas.
4. El modelo base contempla `User` (identidad global), `Store` y `StoreMember` (membresía + rol por tienda). Roles inicialmente propuestos: `OWNER`, `ADMIN`, `STAFF`.
5. El creador de una tienda debe quedar registrado como miembro `OWNER` **en la misma transacción** que crea la tienda. `createdBy` (autor de creación) no sustituye a la membresía/los permisos actuales.
6. El backend debe derivar la identidad del usuario del principal/JWT validado, **no aceptar arbitrariamente un ID de propietario enviado por el frontend**.
7. Una cuenta de cliente puede estar vinculada a un usuario para consultar **solo sus propias deudas**, sin que ser cliente le otorgue permisos de administración.

### 3.2 Cuenta corriente: eje central del producto
1. Existe una **cuenta corriente consolidada por cliente y por tienda**.
2. Cada venta al crédito **aumenta** la deuda total de esa cuenta.
3. Cada abono o pago presencial, registrado por el propietario o empleado autorizado, **reduce** el saldo consolidado de esa cuenta.
4. **Nunca exigir elegir una venta específica para registrar un abono.** El flujo por defecto es abonar a la cuenta corriente general del cliente.
5. La **imputación del pago a ventas/cuotas particulares es opcional**. Si se implementa reparto automático para conciliación/antigüedad de mora, debe respetar la regla anterior y quedar auditable.
6. Conservar historial individual de ventas, pagos y movimientos, aunque la cuenta muestre un saldo total consolidado.
7. Evitar actualizar saldos financieros manualmente sin registrar su movimiento contable/auditable; las correcciones deben preservar historial (p. ej., reversos), no borrar operaciones financieras sin trazabilidad.
8. Rechazar montos inválidos y proteger contra sobrepagos no contemplados, duplicidad de solicitudes y condiciones de carrera. Usar `BigDecimal` en Java y `NUMERIC/DECIMAL` en PostgreSQL; **no `float`/`double` para dinero**.

### 3.3 Modalidades de crédito y mora
1. Dos modalidades iniciales: **cuotas programadas** y **abonos libres**.
2. Para **abonos libres**, la **fecha límite de pago es opcional**.
3. Si existe fecha límite y la deuda exigible no está pagada, se pueden evaluar reglas de vencimiento/mora.
4. Si **no existe fecha límite**, la deuda permanece pendiente, **pero no debe considerarse automáticamente vencida o morosa** por ausencia de fecha.
5. Deben contemplarse pagos parciales, reprogramación, anulaciones/reversos y un historial consistente.

### 3.4 Productos y precios históricos
1. Puede existir un catálogo de productos por tienda con su precio actual sugerido, modificable en el tiempo.
2. Registrar una venta debe guardar **snapshot de nombre/descripción, cantidad y precio final negociado** en cada línea (`sale_items`). Los precios históricos no cambian si luego cambia el catálogo.
3. Debe ser posible ajustar un precio puntualmente en la venta **sin modificar el precio del catálogo**.
4. Se contempla permitir artículos ad hoc sin obligación de existir en catálogo: la relación de línea de venta con producto puede ser nullable si el diseño SQL lo permite.

### 3.5 Reportes y evolución
- Historial de movimientos por cliente y tienda, estado de cuenta, deuda pendiente, pagos, vencimientos/mora y resumen de cobranzas.
- En una etapa posterior: notificaciones de vencimiento, ranking de riesgo y **análisis predictivo de morosidad** basado en historial real de pagos. **No generar probabilidades ficticias ni presentar un modelo no entrenado como predictivo fiable.**

## 4. Módulos de negocio propuestos

| Módulo | Responsabilidad |
| --- | --- |
| `identity` | Usuarios, registro, login, perfil y relación con autenticación. |
| `stores` | Tiendas, membresías, roles y autorización por tienda. |
| `customers` | Clientes de cada tienda; vinculación opcional con usuario global. |
| `products` | Catálogo de productos/precios por tienda. |
| `sales` | Ventas y detalle histórico de artículos. |
| `credits` | Cuentas corrientes, cargos, cuotas y movimientos. |
| `payments` | Abonos, pagos, imputaciones opcionales y reversos. |
| `reports` | Consultas y reportes de negocio. |
| `notifications` | Alertas y recordatorios futuros. |
| `analytics` | Predicción de morosidad futura (fase posterior). |

No tratar los módulos como microservicios; forman parte del mismo despliegue Spring Boot y pueden usar transacciones de base de datos, manteniendo límites de responsabilidades.

## 5. Modelo de datos conceptual (verificar contra PostgreSQL real)

Se ha discutido un diseño inicial de aproximadamente estas tablas:

- `users`: identidad global, correo único, hash de contraseña, estado y fechas.
- `stores`: información de tienda, usuario creador, moneda, zona horaria, estado.
- `store_members`: `store_id`, `user_id`, rol, estado, fecha de incorporación; membresía única por par tienda/usuario.
- `store_customers`: ficha de cliente **dentro de una tienda**, opcional vínculo a `users`.
- `current_accounts`: una cuenta por par tienda/cliente.
- `products`: catálogo por tienda y precio vigente sugerido.
- `sales`: cabecera de venta, cliente/tienda, total, modalidad de crédito, fechas.
- `sale_items`: detalle inmutable/snapshot de producto, cantidad, precio negociado y subtotal.
- `installments`: programación de cuotas cuando aplique.
- `payments`: abonos efectuados a la cuenta corriente, fecha e importe.
- `payment_allocations`: imputaciones opcionales de pago a ventas/cuotas.
- `account_movements`: cargos, abonos y reversos para historial/auditoría.

**Estos nombres y atributos son contexto de diseño, no un esquema físico verificado.** Antes de escribir entidades nuevas, inspeccionar migraciones SQL, constraints, claves foráneas y tipos reales. Si ya hay tablas creadas, **no asumir que Hibernate debe generarlas**. Preferir migraciones versionadas para cambios de esquema. No usar `ddl-auto=create`, `create-drop` o `update` en una BD con datos sin autorización explícita.

Relaciones fundamentales:
- `User 1:N Store` como creador; `User 1:N StoreMember`; `Store 1:N StoreMember`.
- `Store 1:N StoreCustomer`; un cliente por tienda puede vincularse a una identidad global sin fusionar automáticamente cuentas.
- `StoreCustomer 1:1 CurrentAccount` **dentro de la tienda**.
- `Store 1:N Product`; `StoreCustomer 1:N Sale` dentro de la tienda.
- `Sale 1:N SaleItem`; cuotas opcionales por venta; `CurrentAccount 1:N Payment/AccountMovement` según el esquema definitivo.

## 6. Convenciones para backend (Spring Boot)

Estructura propuesta, siempre adaptada a lo que ya exista:

```text
storeflow-api/src/main/java/com/storeflow/api/
├── StoreflowApiApplication.java
├── config/
│   └── SecurityConfig.java
├── security/
│   ├── JwtConfig.java
│   └── JwtTokenService.java
├── identity/
│   ├── controller/
│   ├── dto/
│   ├── entity/
│   ├── repository/
│   └── service/
├── stores/
│   ├── controller/
│   ├── dto/
│   ├── entity/
│   ├── repository/
│   └── service/
├── customers/
├── products/
├── sales/
├── credits/
├── payments/
├── reports/
└── shared/
    ├── exception/
    └── response/
```

### Reglas de implementación
- Controladores REST **delgados**: validación de solicitudes, llamada al caso de uso, respuesta/estado HTTP. No exponer entidades JPA directamente en respuestas públicas; usar DTOs.
- Servicios: reglas y coordinación de casos de uso; `@Transactional` en operaciones que combinan múltiples cambios. Definir explícitamente límites de transacción, autorización y errores.
- Repositorios: Spring Data JPA, consultas enfocadas; evitar N+1 y cargas EAGER indiscriminadas.
- Entidades: `jakarta.persistence`, constructores compatibles con JPA, estado encapsulado; evitar relaciones bidireccionales por defecto si no aportan valor.
- Inyección por constructor y dependencias `final`; interfaces solo si son contratos útiles. Aplicar SRP/OCP/LSP/ISP/DIP sin ceremonias innecesarias.
- Usar `record` para DTOs inmutables cuando sea apropiado y `@Valid` para validar entradas.
- Manejar fechas/instantes con tipos de `java.time`; considerar zona horaria de la tienda al calcular vencimientos.
- Contraseñas: guardar solo hashes robustos (`PasswordEncoder`, p. ej. BCrypt); jamás texto plano.
- JWT: validar firma y expiración en el backend; autorizar acceso por tienda, recurso y rol. **Autenticación no equivale a autorización.** No confiar en `storeId` o `userId` enviados por cliente.
- Configuración sensible mediante variables de entorno; nunca publicar claves JWT, contraseñas ni tokens.
- Revisar versiones y firmas reales de clases de Spring Boot 4 / Spring Security antes de pegar ejemplos antiguos.

### Archivos que se propusieron en conversaciones previas
- Entidades: `identity/entity/User.java`; `stores/entity/{Store,StoreMember,StoreRole}.java`.
- Repositorios: `UserRepository`, `StoreRepository`, `StoreMemberRepository`.
- Servicio: `StoreService.createStore(...)`, para registrar tienda y membresía `OWNER` transaccionalmente.
- Autenticación: `RegisterRequest`, `LoginRequest`, `AuthResponse`, `AuthService`, `AuthController`, `JwtConfig`, `JwtTokenService`, `SecurityConfig`.
- Endpoints **propuestos**: `POST /api/v1/auth/register`, `POST /api/v1/auth/login`, `GET /api/v1/auth/me`, `GET /api/v1/health` y los CRUD restringidos de `/api/v1/stores`.

**No dar por confirmado que estas clases/endpoints se hayan pegado, compilado o probado.** La existencia real debe verificarse en el repositorio. El endpoint `GET /api/v1/health` sí fue probado desde el celular con respuesta `UP` según el usuario.

## 7. Convenciones para frontend (React Native / Expo)

Estructura propuesta:

```text
storeflow-mobile/
├── src/
│   ├── app/                 # Expo Router; rutas y layouts, sin lógica de negocio extensa
│   ├── features/
│   │   ├── auth/
│   │   │   ├── screens/
│   │   │   ├── services/
│   │   │   ├── hooks/
│   │   │   ├── stores/
│   │   │   ├── schemas/
│   │   │   └── types/
│   │   ├── stores/
│   │   ├── customers/
│   │   ├── products/
│   │   ├── sales/
│   │   ├── credits/
│   │   └── payments/
│   ├── infrastructure/
│   │   ├── http/api.ts
│   │   └── storage/secure-storage.ts
│   ├── shared/
│   ├── theme/
│   └── providers/
├── app.json
├── package.json
└── pnpm-lock.yaml
```

### Reglas frontend
- TypeScript estricto; tipos de request/response explícitos y alineados con API real.
- Expo Router: rutas públicas/protegidas según sesión, pero **las restricciones del frontend no reemplazan la autorización en backend**.
- Axios centralizado; servicios por feature para HTTP; hooks para coordinación de UI, no mezclar consultas directamente en componentes grandes.
- JWT en Expo SecureStore (dispositivos), no en texto plano ni en variables `EXPO_PUBLIC_*`; Zustand mantiene la sesión en memoria. Comprobar vencimiento y 401; evitar registrar tokens en consola.
- `EXPO_PUBLIC_API_URL` se utiliza solo para datos **públicos/no secretos**. Mantener `.env.example`; no incluir secretos en el repositorio.
- En celular físico no usar `localhost` para acceder a Spring Boot en la PC: usar IP LAN de la PC (misma red), firewall limitado a red privada. En emulador Android, usualmente `10.0.2.2:8080`.
- Durante desarrollo se usó HTTP local para prueba de salud; para login real fuera de un entorno de prueba aislado y para producción, **HTTPS obligatorio**.
- pnpm para instalar dependencias; preferir `pnpm expo install <paquete>` para paquetes ligados a Expo SDK.
- Diseñar pantallas accesibles, formularios con validación, indicadores de carga y errores claros; no bloquear la interfaz al aparecer el teclado móvil.

### Archivos frontend previamente descritos (no necesariamente implementados)
- `src/theme/colors.ts`, `src/features/auth/screens/WelcomeScreen.tsx`, `src/app/index.tsx`, `src/app/_layout.tsx`.
- `src/infrastructure/http/api.ts` con Axios y `EXPO_PUBLIC_API_URL`.
- Primera prueba de conectividad mediante botón `Probar conexión` que consultaba `/health`; usuario confirmó que funcionó.
- Login propuesto: `features/auth/{types/auth.types.ts,services/auth.service.ts,stores/auth.store.ts,hooks/useLogin.ts,schemas/login.schema.ts,screens/LoginScreen.tsx}`; `infrastructure/storage/secure-storage.ts` y pantalla temporal `app/stores.tsx`.
- La **implementación real del login y su verificación aún no están confirmadas**. No suponer que JWT, logout, restauración de sesión, redirecciones protegidas o registro móvil ya funcionan.

## 8. Estado real conocido y pendientes (a fecha del contexto)

### Confirmado por el usuario o logs
- Spring Boot pudo arrancar exitosamente con PostgreSQL y Tomcat en puerto 8080; base de datos `storeflow_db`.
- Proyecto móvil `storeflow-mobile` creado con pnpm y Expo; primer `pnpm install` presentó timeouts pero después el usuario confirmó que el proyecto quedó instalado y visible en Expo Go.
- La aplicación React Native se ejecuta en el celular físico.
- El usuario confirmó respuesta correcta en la prueba de comunicación entre Expo Go y la API (`UP`).
- Se acordaron monolito modular + SOLID, modelo multitienda y cuenta corriente por tienda/cliente.

### No comprobado directamente; inspeccionar antes de actuar
- Existencia y mapeo exacto de tablas SQL, migraciones, entidades y repositorios.
- Que JWT/login/register de backend estén realmente funcionando y sean seguros.
- Que el login, SecureStore, Zustand, Expo Router protegido y formularios del frontend estén completos.
- Existencia de tests y sus resultados. No marcar tareas como terminadas por haber recibido código de ejemplo.

### Orden recomendado de trabajo
1. Inspeccionar repositorios y establecer inventario de archivos reales, dependencias, variables de entorno y comandos de arranque; identificar errores.
2. Validar mapeos JPA contra el esquema PostgreSQL; preparar migraciones versionadas si hacen falta.
3. Completar/verificar identidad + autenticación JWT end-to-end (API y móvil); controles de acceso y pruebas.
4. Completar módulo `stores`: crear tienda + asignar `OWNER` transaccionalmente; listar mis tiendas; seleccionar tienda; autorización por `storeId`.
5. Implementar módulo `customers` con alcance por tienda y posible vinculación de cuenta de cliente global.
6. Implementar catálogo `products` y snapshots de precio de `sale_items`.
7. Implementar cuenta corriente (`credits`) y ventas, con abonos libres y cuotas; pruebas transaccionales.
8. Implementar pagos con saldo consolidado, imputación opcional, reversos y reportes.
9. Incorporar notificaciones y, más adelante, análisis predictivo con datos verificables.

## 9. Pruebas y comandos

### Backend (Windows CMD, dentro de `storeflow-api`)
```bat
mvnw.cmd test
mvnw.cmd spring-boot:run
```
- Tests Java en `src/test/java`, reflejando módulos como `com/storeflow/api/stores/service/StoreServiceIntegrationTest.java`.
- Unit tests para reglas puras; tests de integración para JPA, transacciones, endpoints y autorización.
- **Preferir base de datos de pruebas independiente**, nunca ejecutar tests destructivos contra producción.
- Si existen tests legacy o en blanco, no inventar que cubren funcionalidades reales.

### Frontend (Windows CMD, dentro de `storeflow-mobile`)
```bat
pnpm install
pnpm expo start
```
- Antes de agregar dependencias, revisar `package.json` y versiones compatibles con el Expo SDK realmente instalado.
- Ejecutar lint/typecheck/test usando los scripts que realmente existan en `package.json`; no asumir comandos configurados.

## 10. Protocolo de trabajo que debe seguir Codex

1. **Primero leer e inspeccionar:** `AGENTS.md`, árbol real de ambos proyectos, `pom.xml`, `application.properties` (sin imprimir secretos), `package.json`, código de arranque, entidades y rutas.
2. **Comparar lo implementado con este documento** e indicar explícitamente: confirmado, faltante, inconsistente y propuesto. El repositorio actual prevalece para conocer el estado de implementación; las reglas de negocio de la sección 3 prevalecen para preservar el producto.
3. **No hacer cambios destructivos** en base de datos, migraciones, dependencias o estructura sin explicar impacto y pedir autorización cuando corresponda. No borrar datos existentes ni sustituir toda la arquitectura.
4. **Implementar de forma incremental**, una funcionalidad completa por vez; ajustar código real en vez de duplicarlo.
5. **Defender aislamiento multitienda y consistencia financiera** como criterios de aceptación obligatorios. Revisar autorización y límites transaccionales en cada cambio relacionado.
6. **Ejecutar las verificaciones disponibles** después de cambios, e informar con precisión qué corrió, qué falló y qué no pudo probarse (sin inventar resultados).
7. En cada entrega, explicar en **español**: archivos modificados, propósito, decisiones SOLID, comandos para probar y siguiente paso.
8. **No usar otros proyectos no relacionados como referencia para StoreFlow.** Trabajar únicamente con los repositorios de StoreFlow y este contexto.
9. Si algún requisito no está definido (por ejemplo, asignación automática exacta de pagos a cuotas), **no inventar reglas contables irreversibles**: proponer alternativas y solicitar decisión antes de consolidar un diseño.
10. Mantener actualizado este documento cuando se adopten decisiones de arquitectura o reglas de negocio permanentes; diferenciar claramente decisiones de ideas pendientes.

## 11. Primera tarea sugerida al abrir Codex

> Lee `AGENTS.md` y revisa en modo lectura `storeflow-api/` y `storeflow-mobile/`. Haz un inventario de módulos, archivos, dependencias, endpoints, entidades y pruebas realmente existentes. Compara el estado del código con las reglas de negocio de este documento, identifica inconsistencias o riesgos y propón los próximos tres pasos concretos. No modifiques archivos todavía.

---

**Principio rector:** StoreFlow debe permitir cobrar y consultar deudas de forma confiable **por tienda y por cliente**, sin perder trazabilidad de ventas, pagos y vencimientos, y sin mezclar la información de diferentes negocios.
