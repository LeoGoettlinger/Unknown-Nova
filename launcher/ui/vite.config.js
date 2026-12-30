import {defineConfig} from 'vite';
import {svelte} from '@sveltejs/vite-plugin-svelte';
import {fileURLToPath} from 'node:url';
export default defineConfig({
    resolve:{alias:{'@nova':fileURLToPath(new URL('./src/nova',import.meta.url))}},
    server:{host:'0.0.0.0',allowedHosts:true},
    plugins:[svelte()]
});
