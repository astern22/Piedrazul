# Piedra Azul

![Java](https://img.shields.io/badge/java-%23ED8B00.svg?style=for-the-badge&logo=openjdk&logoColor=white)
![Spring](https://img.shields.io/badge/spring-%236DB33F.svg?style=for-the-badge&logo=spring&logoColor=white)
![Vue.js](https://img.shields.io/badge/vue.js-%2335495e.svg?style=for-the-badge&logo=vuedotjs&logoColor=%234FC08D)

Sistema web para gestionar pacientes, profesionales, especialidades, disponibilidad y citas médicas. El proyecto está organizado como un monolito modular con arquitectura hexagonal (puertos y adaptadores), API REST y control de acceso por roles.

## Tecnologías

- Backend: Java 21, Spring Boot y PostgreSQL.
- Frontend: Vue 3, Vite y Node.js 22.18 o superior.
- Autenticación y autorización: Keycloak (OpenID Connect, tokens JWT).

## Requisitos

Descargar Docker Desktop y los servicios de Docker CLI.

## Ejecución local

Desde la raíz del proyecto, inicia el backend:

```powershell
.\mvnw.cmd spring-boot:run
```

En otra terminal, inicia el frontend:

```bash
docker compose build --no-cache
```

Despues de crear los contenedores, hay que ejecutarlos:

```bash
docker compose up -d
```

Para apagarlo:

```bash
docker compose down -v
```

Para remover por completo el proyecto:

```bash
docker compose down --rmi all
```

### Usuarios de prueba keycloak

| Usuario      | Contraseña  | Rol                                       |
| ------------ | ----------- | ----------------------------------------- |
| `admin`      | `Admin123!` | ADMIN                                     |
| `medico1`    | `1234`      | PROFESSIONAL                              |
| `paciente1`  | `1234`      | PATIENT                                   |
| `terapeuta1` | `1234`      | PROFESSIONAL (deshabilitado para pruebas) |

## Puertos

- La API del backend se ejecuta en `http://localhost:8080/api`.

- La aplicacion web se ejecuta en `http://localhost:3000`.

- La base de datos de postgres se ejecuta en `http://localhost:5432`.

- Consola de Keycloak: `http://localhost:8081`

## Documentación

- [Arquitectura hexagonal del backend](docs/arquitectura-hexagonal/README.md)
- [Pirámide de pruebas y trazabilidad con los requisitos](docs/pruebas/README.md)
- [Esquema CI/CD](docs/ci-cd/README.md)
- [Diagramas de arquitectura C4](docs/c4/README.md)
- [Vistas 4+1](docs/4%20+%201/README.md)
- [Historias de usuario](docs/historias_usuario/)
- [Informe de seguridad (OWASP ZAP)](docs/seguridad/RESULTADOS_SEGURIDAD.md)
