import fs from 'node:fs';

// Quarter events in UTC, with the original Samsung mapping: 45 degrees per interval.
const events = JSON.parse(fs.readFileSync(new URL('./moon-quarters.json', import.meta.url), 'utf8'))
  .map(([iso, quarter]) => ({seconds: Date.parse(iso) / 1000, quarter}));
const time = '[SECONDS_SINCE_EPOCH]';
const phaseAngle = event => 91 + 45 * event.quarter;
for (let i = 0; i < events.length; i++) {
  const {seconds, quarter} = events[i];
  if (!Number.isSafeInteger(seconds) || !Number.isInteger(quarter) || quarter < 0 || quarter > 3) {
    throw new Error(`Invalid lunar event at index ${i}`);
  }
  if (i && (seconds <= events[i - 1].seconds || quarter !== (events[i - 1].quarter + 1) % 4)) {
    throw new Error(`Non-consecutive lunar phases at index ${i}`);
  }
}
function lunarTree(first, end) {
  if (end - first === 1) {
    const start = events[first];
    const duration = events[end].seconds - start.seconds;
    return `(${phaseAngle(start)} + 45.0 * ((${time} - ${start.seconds}) / ${duration}.0))`;
  }
  const mid = Math.floor((first + end) / 2);
  return `(${time} &lt; ${events[mid].seconds} ? ${lunarTree(first, mid)} : ${lunarTree(mid, end)})`;
}

export const moonAngle = `(${time} &lt; ${events[0].seconds} || ${time} &gt;= ${events.at(-1).seconds} ? 91 + [MOON_PHASE_POSITION] * 6.428571 : ${lunarTree(0, events.length - 1)})`;
