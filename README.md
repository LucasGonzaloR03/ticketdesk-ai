# TicketDesk AI

[![CI](https://github.com/LucasGonzaloR03/ticketdesk-ai/actions/workflows/ci.yml/badge.svg)](https://github.com/LucasGonzaloR03/ticketdesk-ai/actions/workflows/ci.yml)

API de tickets de soporte con autenticación JWT, roles, análisis de IA desacoplado del proveedor y detección de duplicados con `pgvector`. Es el backend de una demo de portfolio; el frontend Angular vive en un repositorio separado.

## Stack

- Java 21, Spring Boot 3.5.16, Maven (wrapper incluido).
- PostgreSQL 16 + extensión `pgvector` (Neon en la demo), Flyway para migraciones.
- Spring Security + JWT (`jjwt`), roles `CLIENT`, `AGENT` y `ADMIN`.
- AES-256-GCM para cifrar la API key de IA de cada usuario.
- springdoc/OpenAPI, Spring Boot Actuator (`/health`), JUnit 5 + Mockito.
- CI: GitHub Actions con `bash ./mvnw -B -ntp clean verify`.

## Arquitectura en pocas palabras

- `auth`: login/registro, filtro JWT y configuración de seguridad (CORS configurable).
- `user`: configuración de IA por usuario; la clave se guarda cifrada y sólo se descifra en memoria al usarla.
- `ai`: interfaz `AiProvider`, `MockProvider` por defecto, proveedores HTTP reales (OpenAI, Anthropic y Gemini), catálogo de proveedores/modelos y un resolvedor que elige implementación, modelo y clave.
- `embedding`: genera vectores de 384 dimensiones (hash determinista local) y busca similares con pgvector.
- `ticket` / `comment` / `event`: dominio, comentarios (con versión interna) e historial de cambios.
- `common`: manejo consistente de errores mediante `ProblemDetail`.

La IA está detrás de una abstracción: `classify` y `suggest-reply` **no modifican** el ticket; `summary` sí guarda el resumen. Sin configuración, se usa `MockProvider` y no hace falta clave.

`GET /api/ai/providers` expone el catálogo único de proveedores y modelos que alimenta los selects de la SPA. `MOCK` no pide clave; los proveedores reales sí. Al guardar, el backend valida provider y modelo contra ese catálogo y pasa el modelo elegido a la llamada HTTP. La API key se cifra con AES-GCM, se descifra sólo en memoria justo antes de llamar al proveedor y nunca se loguea: los errores HTTP se devuelven con el estado, sin cuerpo ni cabeceras.

Modelos incluidos (verificados en la documentación oficial):

| Proveedor | Modelos |
| --- | --- |
| `MOCK` | ninguno (respuestas fijas) |
| `OPENAI` | `gpt-6-luna`, `gpt-6.2-sol`, `gpt-6.2-astra` |
| `ANTHROPIC` | `claude-haiku-5-5`, `claude-sonnet-5-5`, `claude-opus-5-5` |
| `GEMINI` | `gemini-3.5-flash-lite`, `gemini-4-hydrogen`, `gemini-4-carbon` |

La arquitectura permite agregar otros proveedores (por ejemplo OpenRouter o Groq) sin tocar `AiService`.

La importación desde PDF (`POST /api/tickets/import`) extrae texto con PDFBox y sugiere título, descripción, categoría y prioridad. Si el usuario configuró un proveedor real con clave, la sugerencia la hace la IA; si no hay clave, el proveedor falla o el JSON viene mal, se usan heurísticas deterministas. En ambos casos el preview incluye `provider` (nombre del proveedor o `null`) y **no crea el ticket**: la SPA muestra un preview editable y confirma con `POST /api/tickets`, marcando `source: 'PDF'`. El archivo original no se persiste y los PDFs escaneados (imágenes) requieren OCR, que no está incluido.

La importación desde correo (`POST /api/tickets/import-email`) acepta archivos `.eml`, extrae asunto, remitente, fecha y cuerpo (texto plano o HTML convertido con jsoup), e ignora los adjuntos. Con clave, la IA sugiere los campos y se conservan las líneas `De:` y `Fecha:` del preview; sin clave se mantienen las heurísticas de siempre. Tampoco crea el ticket: confirma con `source: 'EMAIL'`. No hay IMAP ni soporte para `.msg` de Outlook.

El texto importado viaja dentro del bloque `<datos_no_confiables>` para mitigar prompt injection, y la clave se descifra sólo durante la llamada. La API key nunca se pide en la pantalla de importación: se usa la guardada en Config. IA.

## Usuarios demo

Creados por la migración `V2__seed_demo_users.sql`:

| Email | Rol |
| --- | --- |
| `cliente@ticketdesk.dev` | CLIENT |
| `agente@ticketdesk.dev` | AGENT |
| `admin@ticketdesk.dev` | ADMIN |
| `segundo@ticketdesk.dev` | CLIENT |

Password para todos: `demo1234`.

## Endpoints principales

| Método | Ruta | Permiso |
| --- | --- | --- |
| POST | `/api/auth/register`, `/api/auth/login` | público |
| GET | `/api/tickets` | autenticado (filtrado por usuario/rol) |
| POST | `/api/tickets` | autenticado |
| POST | `/api/tickets/import` (multipart, campo `file`, PDF ≤ 5 MB) | autenticado |
| POST | `/api/tickets/import-email` (multipart, campo `file`, `.eml` ≤ 5 MB) | autenticado |
| GET / PATCH / DELETE | `/api/tickets/{id}` | autenticado / según rol |
| PUT | `/api/tickets/{id}/assignee` | agente/admin |
| GET / POST | `/api/tickets/{id}/comments` | autenticado (comentario interno: agente/admin) |
| GET | `/api/tickets/{id}/events` | agente/admin |
| GET | `/api/tickets/{id}/duplicates?limit=5&minSimilarity=0.80` | autenticado |
| GET | `/api/ai/providers` (catálogo de proveedores y modelos) | autenticado |
| POST | `/api/tickets/{id}/ai/classify`, `/summary`, `/suggest-reply` | agente/admin |
| GET / PUT / DELETE | `/api/me/ai-settings` | autenticado |
| GET | `/health`, `/api/ping` | público |

Documentación interactiva: `/swagger-ui.html`. En Swagger, el botón **Authorize** espera el JWT **sin** el prefijo `Bearer`.

## Ejecutar en local

```bash
cp .env.example .env      # completar DB_URL, JWT_SECRET y MASTER_KEY
.\\mvnw.cmd -B -ntp clean verify
.\\mvnw.cmd spring-boot:run
```

En PowerShell los binarios son `*.cmd`. La API queda en `http://localhost:8080`.

Variables de entorno:

| Variable | Descripción |
| --- | --- |
| `DB_URL` | JDBC de PostgreSQL, con `sslmode=require` si usa Neon. |
| `JWT_SECRET` | Base64 de 32 bytes aleatorios. |
| `JWT_EXPIRATION_MINUTES` | Opcional, default `60`. |
| `MASTER_KEY` | Base64 de 32 bytes para AES-GCM. |
| `CORS_ALLOWED_ORIGINS` | Orígenes permitidos separados por coma; default `http://localhost:4200`. |

`src/main/resources/application.yml` toma todas desde el entorno. `.env` está ignorado por Git: **no versionar secretos**.

## Docker y Render

El `Dockerfile` es multi-stage: compila con JDK 21 y ejecuta con JRE 21, usuario no-root y `HEALTHCHECK /health`. Render inyecta `SERVER_PORT`.

```bash
docker build -t ticketdesk-ai .
docker run --env-file .env -p 8080:8080 ticketdesk-ai
```

`render.yaml` deja armado el Web Service con `healthCheckPath: /health`. Las variables `DB_URL`, `JWT_SECRET`, `MASTER_KEY` y `CORS_ALLOWED_ORIGINS` se cargan en el dashboard de Render (`sync: false`). En producción, `CORS_ALLOWED_ORIGINS` debe ser la URL exacta del frontend en Vercel, sin barra final.

## Demo rápida

1. Entrar con `cliente@ticketdesk.dev` y crear un ticket.
2. Cerrar sesión y entrar con `agente@ticketdesk.dev`.
3. En el panel del agente, tomar el ticket y abrirlo.
4. En la pestaña **IA**, usar `Clasificar`, `Resumir` y `Sugerir respuesta` (con `MockProvider`).
5. En **Historial** se ven `CREATED`/`ASSIGNED`; en **Duplicados**, tickets similares.
6. Un cliente que intente abrir `/agent` es redirigido a `/tickets`.
7. En **Config. IA** se elige proveedor y modelo con selects; con `MOCK` no se pide clave. Si se pega una key de otro proveedor, la SPA sugiere el cambio por prefijo pero espera confirmación.
8. En el frontend, **Importar** permite elegir PDF o correo `.eml`, muestra el preview editable y crea el ticket con `source: 'PDF'` o `'EMAIL'`. Sin clave se ven las heurísticas; si configuraste OpenAI, Anthropic o Gemini, el preview indica `Sugerido por …`.

## Troubleshooting

- Si el navegador marca CORS, revisar que el origin sea `http://localhost:4200` (no `127.0.0.1`) y que `CORS_ALLOWED_ORIGINS` coincida exactamente.
- El Delete de `/api/me/ai-settings` limpia proveedor, modelo y clave: vuelve a usarse `MockProvider`.
- Los proveedores reales se prueban con HTTP simulado; para usarlos en vivo hay que cargar la propia clave en la SPA (este repo no incluye ninguna).
- Testcontainers quedó postergado porque no hay Docker/WSL en el entorno de desarrollo; la CI cubre 105 tests unitarios.
