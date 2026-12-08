// Reuses LiquidLauncher's retained German progress translations and speed-display
// concept (CCBlueX and contributors, GPL-3.0-or-later), without its old UI runtime.
import german from '../locales/de.json' with { type: 'json' };

export function progressLabel(label) {
  const template = Object.hasOwn(german.progress, label?.key) ? german.progress[label.key] : 'Vorgang wird ausgeführt …';
  return template.replace(/\{(\w+)\}/g, (_, key) => {
    const value = label?.values?.[key];
    return typeof value === 'string' || typeof value === 'number'
      ? String(value).replace(/[\u0000-\u001f\u007f]/g, '').slice(0, 160) : '…';
  });
}
export function downloadSpeed(bytesPerSecond) {
  if (typeof bytesPerSecond !== 'number' || !Number.isFinite(bytesPerSecond) || bytesPerSecond <= 0) return '';
  const units = ['B/s', 'KiB/s', 'MiB/s', 'GiB/s'];
  let value = bytesPerSecond, unit = 0;
  while (value >= 1024 && unit < units.length - 1) { value /= 1024; unit++; }
  return `${new Intl.NumberFormat('de-DE', {maximumFractionDigits: unit && value < 100 ? 1 : 0}).format(value)} ${units[unit]}`;
}
