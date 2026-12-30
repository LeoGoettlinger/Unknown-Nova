export async function writeText(text) {
    if (typeof text !== 'string' || text.length > 8192) throw new Error('Invalid clipboard text');
    if (!globalThis.navigator?.clipboard) throw new Error('Clipboard unavailable');
    return navigator.clipboard.writeText(text);
}
