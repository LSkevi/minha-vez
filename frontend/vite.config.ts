import { defineConfig } from "vite";
import react from "@vitejs/plugin-react";

// During local dev, proxy API calls to the Spring Boot backend so the SPA can call
// relative /api paths without CORS wiring (SPEC section 7).
export default defineConfig({
  plugins: [react()],
  server: {
    port: 5173,
    proxy: {
      "/api": {
        target: process.env.VITE_API_TARGET ?? "http://localhost:8080",
        changeOrigin: true,
      },
    },
  },
});
