import { defineConfig } from 'vite'

// Served by GitHub Pages at https://<user>.github.io/four-houses-rewards/ (and at
// http://localhost:3000/four-houses-rewards/ by `npm run dev`)
export default defineConfig({
  base: '/four-houses-rewards/',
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
