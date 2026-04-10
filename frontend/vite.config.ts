import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'
import vueDevTools from 'vite-plugin-vue-devtools'

// https://vite.dev/config/
export default defineConfig({
  plugins: [vue(),  vueDevTools()],
  server: {
    proxy: {
      '^/images': {
        target: 'http://localhost:8080' // Spring boot backend address
      },
      '^/register': 'http://localhost:8080',
      '^/login': {
        target: 'http://localhost:8080'
      },
      '^/logout': 'http://localhost:8080',
      '^/session': 'http://localhost:8080',
      '^/keywords': {    
    target: 'http://localhost:8080'
      },
      '/profile': {
        target: 'http://localhost:8080',
        changeOrigin: true,
      }
    }
  }
})
