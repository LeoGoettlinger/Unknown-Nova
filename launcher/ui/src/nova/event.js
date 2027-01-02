import {onDestroy} from 'svelte';
import {bridge} from './core.js';
export function listen(name,handler) {
    const result=bridge.listen(name,handler);
    // Original donor listeners are created during component initialization.
    try {onDestroy(()=>{result.then(unlisten=>unlisten());});} catch { /* non-component callers own unlisten */ }
    return result;
}
