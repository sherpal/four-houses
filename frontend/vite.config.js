import { defineConfig } from 'vite'

// Served by GitHub Pages at https://<user>.github.io/FourHousesCup/ (and at
// http://localhost:3000/FourHousesCup/ by `npm run dev`)
export default defineConfig({
  base: '/FourHousesCup/',
  publicDir: './public',
  server: {
    port: 3000,
    // Google only accepts the origins of the OAuth client (see the README)
    strictPort: true
  },
  build: {
    chunkSizeWarningLimit: 2000,
    rolldownOptions: {
      output: {
        codeSplitting: {
          groups: [
            {
              name: 'ui5',
              test: /node_modules[\\/]@ui5/
            }
          ]
        }
      }
    }
  }
})
