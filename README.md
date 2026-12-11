# 🇫🇷 Atelier de Français — Traductor Español-Francés con Groq AI y TTS

Aplicación web desarrollada con **Java 21/25** y **Spring Boot** que traduce frases del español al francés mediante la API de **Groq** (`openai/gpt-oss-20b`) y reproduce su pronunciación nativa en el navegador utilizando **Google TTS**. El proyecto está completamente contenedorizado con **Docker** y **Docker Compose**.

---

## 🏗️ Arquitectura del Sistema

La aplicación sigue una arquitectura monolítica ligera en Spring Boot que actúa como orquestador entre la interfaz web, el modelo de lenguaje (LLM) y el servicio de síntesis de voz (TTS):

```text
┌───────────────────┐      GET /api/v1/getChisteTematico?tema=...      ┌──────────────────────────┐
│                   │ ───────────────────────────────────────────────► │                          │
│   Frontend Web    │                                                  │   GroqAIController.java  │
│  (HTML / JS / CSS)│ ◄─────────────────────────────────────────────── │   (Spring Boot REST)     │
│                   │      Texto traducido limpio en francés           │                          │
└─────────┬─────────┘                                                  └────────────┬─────────────┘
          │                                                                         │
          │ GET /api/v1/audio?texto=...                                             │ POST /v1/chat/completions
          ▼                                                                         ▼
┌───────────────────┐      GET translate_tts (UriComponentsBuilder)    ┌──────────────────────────┐
│  Reproductor MP3  │ ◄─────────────────────────────────────────────── │    API de Groq Cloud     │
│  (Audio Nativo)   │      Flujo binario audio/mpeg (24 kHz Mono)      │  (openai/gpt-oss-20b)    │
└───────────────────┘                                                  └──────────────────────────┘
```

### Componentes principales
* **`GroqAIController.java`**: Expone los endpoints REST bajo `/api/v1`. Gestiona la petición de traducción y construye de forma segura la URI hacia Google TTS mediante `UriComponentsBuilder` y `buildAndExpand()`, evitando errores de doble codificación en apóstrofos, espacios y caracteres acentuados del francés.
* **`GroqAIServiceImpl.java`**: Implementa la comunicación HTTP mediante `RestClient` hacia `https://api.groq.com/openai/v1/chat/completions`, aplicando ingeniería de *prompts* (*system prompt* restrictivo + ejemplos *few-shot*) y control de hiperparámetros (`reasoning_effort: "low"`, `temperature: 0.1`, `top_p: 0.5`).
* **`index.html`**: Interfaz de usuario que gestiona las llamadas asíncronas (`fetch`) y reproduce el flujo MP3 devuelto por el backend.

---

## 🛠️ Requisitos Previos

* **Docker** y **Docker Compose** instalados en el sistema (o **JDK 21+** y **Maven** para ejecución local sin contenedores).
* Una clave de API válida de **Groq Cloud** (`GROQ_API_KEY`).

---

## 🚀 Despliegue con Docker (Recomendado)

### 1. Configurar la variable de entorno
Crea un archivo `.env` en la raíz del proyecto (este archivo está excluido del control de versiones en `.gitignore`):

```bash
echo "GROQ_API_KEY=gsk_tu_clave_real_de_groq" > .env
```

### 2. Construir y levantar el contenedor
Ejecuta el siguiente comando en la raíz del repositorio para compilar la aplicación mediante construcción multietapa (*multi-stage build*) y levantar el servicio en segundo plano:

```bash
sudo docker compose up -d --build
```

La aplicación quedará disponible en: **`http://localhost:8090/`**

### 3. Comandos útiles de gestión Docker

| Acción | Comando |
| :--- | :--- |
| **Comprobar estado del contenedor** | `sudo docker ps` |
| **Ver logs en tiempo real** | `sudo docker logs -f atelier-frances` |
| **Detener y eliminar el contenedor** | `sudo docker compose down` |
| **Arrancar el contenedor existente** | `sudo docker compose up -d` |
| **Verificar inyección de API Key** | `sudo docker exec atelier-frances printenv GROQ_API_KEY` |

---

## 💻 Ejecución en Local (Sin Docker)

Si deseas ejecutar la aplicación directamente con Maven:

```bash
export GROQ_API_KEY=gsk_tu_clave_real_de_groq
./mvnw clean spring-boot:run
```

---

## 📊 Estudio Comparativo: `temperature` y `top_p`

Para ajustar la precisión de las traducciones en `openai/gpt-oss-20b`, se evaluó el comportamiento del modelo ante expresiones idiomáticas en español (*"Hoy hace un frío que pela y no tengo ganas de salir"*) a lo largo de 3 ejecuciones consecutivas por cada configuración:

| Configuración | `temperature` | `top_p` | Salidas obtenidas (3 intentos) | Análisis técnico del comportamiento |
| :--- | :---: | :---: | :--- | :--- |
| **A — Determinista** | `0.0` | `0.1` | 1. *"Aujourd'hui il fait un froid qui pelé et je n'ai pas envie de sortir"*<br>2. *"Aujourd'hui il fait un froid qui pelé et je n'ai pas envie de sortir"*<br>3. *"Aujourd'hui il fait un froid qui pelé et je n'ai pas envie de sortir"* | **Consistencia absoluta (0 % variación).** Al seleccionar siempre el token más probable, realiza un calco literal palabra por palabra del español (*"un froid qui pelé"*), manteniendo incluso la discordancia ortográfica (*pelé* en lugar de *pèle*). |
| **B — Equilibrada** | `0.3` | `0.6` | 1. *"Aujourd'hui il fait un froid qui fait mal et je n'ai pas envie de sortir."*<br>2. *"Aujourd'hui il fait un froid qui fait mal et je n'ai pas envie de sortir"*<br>3. *"Aujourd'hui il fait un froid qui pelé et je n'ai pas envie de sortir"* | **Variación controlada.** El modelo explora alternativas cercanas de alta probabilidad (*"qui fait mal"*), alternando entre una adaptación comprensible en francés y el calco literal, con ligeras variaciones en la puntuación final. |
| **C — Creativa** | `1.2` | `0.95` | 1. *"Aujourd’hui il fait un froid qui crève et je n’ai pas envie de sortir."*<br>2. *"Aujourd'hui il fait un froid qui pèle et je n'ai pas envie de sortir"*<br>3. *"Il fait un froid de galère aujourd’hui et je n’ai pas envie de sortir."* | **Alta diversidad léxica y sintáctica.** En cada ejecución modifica tanto el registro coloquial (*"qui crève"*, *"qui pèle"*, *"un froid de galère"*) como la estructura sintáctica de la frase (desplazando *"aujourd'hui"* en el tercer intento). |

### Conclusión del ajuste
Para un entorno de aprendizaje de idiomas, se estableció en producción **`temperature = 0.1`** y **`top_p = 0.5`**: esta combinación evita tanto la rigidez de los calcos literales de `temperature = 0.0` como la variabilidad impredecible de temperaturas elevadas.

---

## 🔒 Seguridad

* Las credenciales de la API nunca se almacenan en el código fuente (`application.properties` referencia `${GROQ_API_KEY}`).
* El archivo `.env` y los artefactos compilados (`target/`) están bloqueados mediante `.gitignore`.