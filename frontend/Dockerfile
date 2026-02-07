# Build Stage
FROM node:20-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN npm install
COPY . .
RUN npm run build

# Serve Stage
FROM nginx:alpine
COPY --from=build /app/dist /usr/share/nginx/html
# Custom nginx config to handle React Router if needed, or default is fine for basic SPA if / routes to index.html
# We'll use a simple trick to copy a custom default.conf if we had one, but strict default nginx might 404 on refresh.
# For simplicity, we'll strip the default config and add a try_files directive inline or just use default.
# Better to include a simple nginx config block or just let it be.
# Let's add a simple config to support client-side routing.
RUN echo 'server { \
    listen 80; \
    location / { \
    root /usr/share/nginx/html; \
    index index.html index.htm; \
    try_files $uri $uri/ /index.html; \
    } \
    }' > /etc/nginx/conf.d/default.conf

EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]
