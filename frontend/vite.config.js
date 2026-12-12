import path from 'node:path'
import tailwindcss from '@tailwindcss/vite'
import react from '@vitejs/plugin-react'
import { defineConfig } from 'vite'

// https://vite.dev/config/
export default defineConfig({
  plugins: [react(), tailwindcss()],
  resolve: {
    // "@/components/ui/button" thay cho đường dẫn tương đối (shadcn/ui dùng alias này)
    alias: { '@': path.resolve(import.meta.dirname, './src') },
  },
})
