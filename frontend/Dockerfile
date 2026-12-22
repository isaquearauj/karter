# Stage 1: build estático do frontend com Node 24 e pnpm (linux/amd64 e linux/arm64)
FROM node:24-alpine AS build

WORKDIR /app

ENV COREPACK_ENABLE_DOWNLOAD_PROMPT=0
RUN corepack enable && corepack prepare pnpm@10 --activate

COPY package.json pnpm-lock.yaml ./
RUN pnpm install --frozen-lockfile

COPY . .

ARG VITE_DEMO_MODE=false
ENV VITE_DEMO_MODE=$VITE_DEMO_MODE

RUN pnpm build

# Stage 2: Nginx servindo a SPA e fazendo proxy reverso para a API
FROM nginx:1.27-alpine AS runtime

# Endereço interno da API usado no template default.conf.template
ENV API_UPSTREAM=http://api:8080
# Restringe envsubst a API_UPSTREAM para preservar $uri, $scheme, $http_host etc.
ENV NGINX_ENVSUBST_FILTER=API_UPSTREAM

COPY --from=build /app/dist /usr/share/nginx/html
COPY nginx.conf /etc/nginx/templates/default.conf.template

EXPOSE 80

HEALTHCHECK --interval=30s --timeout=5s --start-period=10s --retries=3 \
  CMD wget -q -O /dev/null http://127.0.0.1/ || exit 1
