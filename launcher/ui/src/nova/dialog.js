export async function message(text) { globalThis.alert?.(String(text)); }
export async function confirm(text) { return globalThis.confirm?.(String(text)) === true; }
export async function open() { throw new Error('Native file selection is not yet connected to the Nova transaction flow; no file imported.'); }
