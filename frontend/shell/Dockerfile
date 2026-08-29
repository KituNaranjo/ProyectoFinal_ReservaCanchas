# syntax=docker/dockerfile:1

# ---------- Etapa 1: compilacion del bundle ----------
FROM node:22-alpine AS build
WORKDIR /app

# Las URL publicas se fijan en tiempo de compilacion porque Module Federation
# necesita saber desde donde servir cada remoteEntry.
ARG PUBLIC_URL=http://localhost:3000
ARG API_URL=http://localhost:8080
ARG MF_RESERVAS_URL=http://localhost:3001
ARG MF_ADMINISTRACION_URL=http://localhost:3002
ARG MF_REPORTES_URL=http://localhost:3003
ENV PUBLIC_URL=$PUBLIC_URL \
    API_URL=$API_URL \
    MF_RESERVAS_URL=$MF_RESERVAS_URL \
    MF_ADMINISTRACION_URL=$MF_ADMINISTRACION_URL \
    MF_REPORTES_URL=$MF_REPORTES_URL

COPY package.json package-lock.json ./
RUN npm ci
COPY . .
RUN npm run build

# ---------- Etapa 2: servidor estatico ----------
FROM nginx:1.27-alpine
COPY --from=build /app/dist /usr/share/nginx/html
COPY nginx.conf /etc/nginx/conf.d/default.conf
EXPOSE 80
