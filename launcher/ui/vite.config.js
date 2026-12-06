import { defineConfig } from 'vite'
import { svelte } from '@sveltejs/vite-plugin-svelte'

// https://vitejs.dev/config/
export default defineConfig({
    publicDir: "nova-public",
    server: { host: "0.0.0.0", allowedHosts: true },
    plugins: [
        svelte()
    ]
})
