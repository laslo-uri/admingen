import { defineConfig } from 'vite'
import react from '@vitejs/plugin-react'

export default defineConfig({
  plugins: [react()],
  server: {
    host: '127.0.0.1',
    port: 5100,
    strictPort: true,
    proxy: {
<#list models as model>
      '/${model.slug}/api': {
        target: 'http://127.0.0.1:${model.serverPort?c}',
        rewrite: (path) => path.replace(/^\/${model.slug}/, '')
      }<#if model?has_next>,</#if>
</#list>
    }
  }
})
