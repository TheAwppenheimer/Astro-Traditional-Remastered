import fs from 'node:fs';
import { moonAngle } from './moon-angle.mjs';

// Expand the bundled lunar quarter-event expression in the WFF template.
// Solar sky timing is supplied by the companion's location complication.
const template = new URL('./watchface-template.xml', import.meta.url);
const destination = new URL('../src/main/res/raw/watchface.xml', import.meta.url);
const xml = fs.readFileSync(template, 'utf8').replaceAll('{{moonAngle}}', moonAngle);
fs.writeFileSync(destination, xml);
