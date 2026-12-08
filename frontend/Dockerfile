# The site in production: Vite builds the static files, and Caddy serves them and sends the API
# calls to the backend (see deploy/Caddyfile). Node is only in the build stage.
FROM node:26-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm ci
COPY . .
RUN npm run build

FROM caddy:2
COPY --from=build /app/dist /srv
