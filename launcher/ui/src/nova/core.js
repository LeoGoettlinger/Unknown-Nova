import {invoke as nativeInvoke, isTauri} from '@tauri-apps/api/core';
import {listen as nativeListen} from '@tauri-apps/api/event';
import {createNovaBridge} from './bridge.js';
export {isTauri};
export const bridge=createNovaBridge({native:isTauri(),command:nativeInvoke,subscribe:nativeListen,language:globalThis.navigator?.language || 'en'});
export const invoke=(name,args)=>bridge.invoke(name,args);
