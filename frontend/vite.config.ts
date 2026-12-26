import { fileURLToPath } from 'node:url'
import vue from '@vitejs/plugin-vue'
import { defineConfig, normalizePath } from 'vite'

const here = (path: string) => normalizePath(fileURLToPath(new URL(path, import.meta.url)))
const root = here('../src/main/resources/static/')
const entry = here('./src/main.ts')

// Spring and the dev server share the same HTML, coach and settings scripts.
export default defineConfig({
  root,
  publicDir: false,
  resolve: { alias: { vue: here('./node_modules/vue/dist/vue.runtime.esm-bundler.js') } },
  cacheDir: here('./node_modules/.vite'),
  plugins: [
    vue(),
    {
      name: 'desk-dev-entry',
      apply: 'serve',
      transformIndexHtml: {
        order: 'pre',
        handler: html => html.replace('/desk/app.js', '/@fs/' + entry)
          .replace('<link rel="stylesheet" href="/desk/app.css">', ''),
      },
    },
  ],
  server: {
    fs: { allow: [root, here('./')] },
    proxy: { '/api': { target: process.env.MASTERY_API || 'http://127.0.0.1:8080' } },
  },
  build: {
    outDir: 'desk',
    cssCodeSplit: false,
    rollupOptions: {
      input: entry,
      output: {
        entryFileNames: 'app.js',
        assetFileNames: asset => asset.names.some(name => name.endsWith('.css')) ? 'app.css' : '[name]-[hash][extname]',
      },
    },
  },
  base: './',
})
