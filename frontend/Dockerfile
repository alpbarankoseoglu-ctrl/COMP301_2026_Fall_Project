FROM node:24-alpine AS build
WORKDIR /ui
COPY frontend/package*.json ./
RUN npm ci
COPY frontend/ .
RUN npm run build
FROM nginx:alpine
COPY infra/default.conf /etc/nginx/conf.d/default.conf
COPY infra/routes.conf /etc/nginx/routes.conf
COPY --from=build /ui/dist /usr/share/nginx/html
