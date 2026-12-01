# SRMS frontend

React + TypeScript + Vite UI for the Mahadev EV showroom management backend.

## Run

```bash
npm install
npm run dev
```

Opens on http://localhost:5173. Requests to `/api` are forwarded to the Spring Boot backend
(`http://localhost:8080` by default; copy `.env.example` to `.env.local` to change it), so start the
backend too when a screen needs data.

## Stack

- React Router for pages, TanStack Query for API data, Tailwind CSS for styling
- `src/lib/api.ts` — fetch wrapper that turns backend problem responses into `ApiError`
