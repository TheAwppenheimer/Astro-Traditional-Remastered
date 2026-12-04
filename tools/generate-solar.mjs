import fs from 'node:fs';
import { moonAngle } from './moon-angle.mjs';
const template = new URL('./watchface-template.xml', import.meta.url);
const destination = new URL('../src/main/res/raw/watchface.xml', import.meta.url);

// NOAA general solar position equations evaluated at local noon.
// The opt-in scene uses central Amman coordinates and the watch's local date and offset.
const leap = '([YEAR] % 4 == 0 &amp;&amp; ([YEAR] % 100 != 0 || [YEAR] % 400 == 0) ? 366.0 : 365.0)';
const phase = `(6.28318530718 * ([DAY_OF_YEAR] - 1) / ${leap})`;
const eot = `(229.18 * (0.000075 + 0.001868 * cos(${phase}) - 0.032077 * sin(${phase}) - 0.014615 * cos(2 * ${phase}) - 0.040849 * sin(2 * ${phase})))`;
const decl = `(0.006918 - 0.399912 * cos(${phase}) + 0.070257 * sin(${phase}) - 0.006758 * cos(2 * ${phase}) + 0.000907 * sin(2 * ${phase}) - 0.002697 * cos(3 * ${phase}) + 0.00148 * sin(3 * ${phase}))`;
const latitude = (31.9539 * Math.PI / 180).toFixed(10);
const angle = `deg(acos(clamp(-0.01453808 / (cos(${latitude}) * cos(${decl})) - tan(${latitude}) * tan(${decl}), -1, 1)))`;
const noon = `(720 - 4 * 35.9106 - ${eot} + [TIMEZONE_OFFSET_MINUTES_DST])`;
const rise = `(${noon} - 4 * ${angle})`;
const set = `(${noon} + 4 * ${angle})`;
const time = '([SECONDS_IN_DAY] / 60.0)';
const morning = `${time} &gt;= ${rise} &amp;&amp; ${time} &lt; 720`;
const afternoon = `${time} &gt;= 720 &amp;&amp; ${time} &lt; ${set}`;
const dusk = `${time} &gt;= ${set} &amp;&amp; ${time} &lt; ${set} + 5`;
const daylight = `${time} &gt;= ${rise} &amp;&amp; ${time} &lt; ${set} + 5`;
const height = `${time} &lt; 720 ? 445.333 - 240 * ((${time} - ${rise}) / (720 - ${rise})) : 205.333 - 240 * ((${time} - 720) / (${set} - 720))`;

let xml = fs.readFileSync(template, 'utf8');
for (const [name, value] of Object.entries({morning, afternoon, dusk, daylight, height, moonAngle})) {
  xml = xml.replaceAll(`{{${name}}}`, value);
}
fs.writeFileSync(destination, xml);
