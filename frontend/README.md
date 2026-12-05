# Winx frontend

React/Vite client for the Student Club Management Platform. See the [root README](../README.md) and [local setup](../docs/final-local-demo.md).

```bash
npm ci
npm run dev
npm run build
npm run lint
```

The development server proxies `/api` to `http://127.0.0.1:8080`. Start the backend separately. For a separately hosted API, set `VITE_API_URL` at build time and configure backend CORS/HTTPS appropriately. `npm run preview` serves the build but is not a production deployment or a substitute for API configuration.
