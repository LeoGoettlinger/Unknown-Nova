import {invoke as nativeInvoke,isTauri} from '@tauri-apps/api/core';
const PROJECT='https://github.com/LeoGoettlinger/Unknown-Nova';
export async function openUrl(url) {
    if (!isTauri()) throw new Error('Design preview: external actions are disabled.');
    if (url === PROJECT || url.startsWith(PROJECT+'/')) return nativeInvoke('nova_open_project');
    if (/^https:\/\/(?:www\.)?microsoft\.com\/link(?:\?|$)/.test(url) || /^https:\/\/microsoft\.com\/devicelogin$/.test(url))
        return nativeInvoke('nova_open_microsoft',{url});
    throw new Error('External donor service is not connected to Nova.');
}
export async function revealItemInDir() { throw new Error('Opening arbitrary donor paths is not enabled.'); }
