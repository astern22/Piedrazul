FROM node:lts-alpine as build-stage
WORKDIR /app
COPY package*.json ./
RUN npm install
COPY . .

# Configuracion de Keycloak que Vite incrusta en el build (la usa el navegador).
# Se sobrescribe desde docker-compose.yml (build.args).
ARG VITE_KEYCLOAK_URL=http://localhost:8081
ARG VITE_KEYCLOAK_REALM=piedrazul
ARG VITE_KEYCLOAK_CLIENT_ID=piedrazul-frontend
ENV VITE_KEYCLOAK_URL=$VITE_KEYCLOAK_URL \
    VITE_KEYCLOAK_REALM=$VITE_KEYCLOAK_REALM \
    VITE_KEYCLOAK_CLIENT_ID=$VITE_KEYCLOAK_CLIENT_ID

RUN npm run build

# production stage
FROM nginx:stable-alpine AS production-stage

COPY --from=build-stage /app/dist /usr/share/nginx/html

# Origen de Keycloak permitido por la CSP (sin ruta). La imagen oficial procesa la
# plantilla con envsubst al arrancar el contenedor.
ARG VITE_KEYCLOAK_URL=http://localhost:8081
ENV KEYCLOAK_ORIGIN=$VITE_KEYCLOAK_URL
ENV BACKEND_ORIGIN=http://backend:8080
COPY nginx.conf /etc/nginx/templates/default.conf.template

EXPOSE 80

CMD ["nginx", "-g", "daemon off;"]
