import "./app.css";
import "./i18n.js";
import {mount} from 'svelte';
import App from "./App.svelte";
export default mount(App,{target:document.getElementById("app")});
