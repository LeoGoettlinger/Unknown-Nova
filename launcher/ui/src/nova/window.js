import {getCurrentWindow as nativeWindow} from '@tauri-apps/api/window';
import {isTauri} from '@tauri-apps/api/core';
export function getCurrentWindow() {return {close:async()=>{if(isTauri())return nativeWindow().close();}};}
