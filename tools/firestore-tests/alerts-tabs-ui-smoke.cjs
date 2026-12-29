const { execFileSync } = require('node:child_process');
const path = require('node:path');

const adb = path.join(process.env.LOCALAPPDATA || '', 'Android', 'Sdk', 'platform-tools', 'adb.exe');
const serial = process.env.ANDROID_SERIAL || 'emulator-5554';
const packageId = 'com.um.floodwatch.dev';
const resourcePrefix = `${packageId}:id/`;
const dumpPath = '/sdcard/umfloodwatch-alert-tabs.xml';
const delay = ms => new Promise(resolve => setTimeout(resolve, ms));

function command(args, timeout = 20000) {
  return execFileSync(adb, ['-s', serial, ...args], {
    encoding: 'utf8', stdio: ['ignore', 'pipe', 'pipe'], timeout, maxBuffer: 8 * 1024 * 1024
  }).trim();
}
function parseNodes(xml) {
  return [...xml.matchAll(/<node\b[^>]*>/g)].map(match => {
    const attributes = {};
    for (const attribute of match[0].matchAll(/([\w:-]+)="([^"]*)"/g)) attributes[attribute[1]] = attribute[2];
    return attributes;
  });
}
function dumpUi() {
  command(['shell', 'uiautomator', 'dump', dumpPath], 45000);
  return command(['shell', 'cat', dumpPath], 15000);
}
function nodeFor(xml, id) {
  return parseNodes(xml).find(node => node['resource-id'] === `${resourcePrefix}${id}`);
}
async function tapId(id, label) {
  const node = nodeFor(dumpUi(), id);
  if (!node) throw new Error(`Missing visible control ${label} (${id})`);
  const match = node.bounds.match(/\[(\d+),(\d+)\]\[(\d+),(\d+)\]/);
  if (!match) throw new Error(`No tap bounds for ${label}`);
  const x = Math.round((Number(match[1]) + Number(match[3])) / 2);
  const y = Math.round((Number(match[2]) + Number(match[4])) / 2);
  command(['shell', 'input', 'tap', String(x), String(y)]);
}
function assertChecked(xml, id, label) {
  const button = nodeFor(xml, id);
  if (!button || button.checked !== 'true') {
    throw new Error(`${label} is not checked (state=${button?.checked ?? 'missing'})`);
  }
}
const panelMarkers = {
  alerts: ['alerts_list', 'alerts_message'],
  routes: ['destination_gate', 'travel_mode'],
  contacts: ['contacts_panel', 'contact_list']
};
function assertPanel(expected, label) {
  const xml = dumpUi();
  assertChecked(xml, `tab_${expected}`, `${label} selected tab`);
  const visible = Object.entries(panelMarkers)
    .filter(([, ids]) => ids.some(id => nodeFor(xml, id)))
    .map(([name]) => name);
  if (visible.length !== 1 || visible[0] !== expected) {
    throw new Error(`${label}: selected ${expected}, visible panels=${visible.join(',') || 'none'}`);
  }
  return xml;
}
async function choosePanel(name, label, waitMs = 180) {
  await tapId(`tab_${name}`, label);
  await delay(waitMs);
  assertPanel(name, label);
}
async function chooseDestination(name, label) {
  await tapId(`nav_${name}`, label);
  await delay(650);
}
function readSetting(key) {
  return command(['shell', 'settings', 'get', 'system', key]);
}
function setSetting(key, value) {
  command(['shell', 'settings', 'put', 'system', key, String(value)]);
}

(async () => {
  const installed = command(['shell', 'pm', 'path', packageId]);
  if (!installed.includes('base.apk')) throw new Error(`${packageId} is not installed`);
  command(['shell', 'am', 'start', '-n', `${packageId}/com.um.floodwatch.MainActivity`]);
  await delay(1000);
  await chooseDestination('alerts', 'Open Alerts destination');
  assertPanel('alerts', 'Initial Alerts panel');

  await choosePanel('routes', 'Alerts to Routes');
  await choosePanel('alerts', 'Routes to Alerts');
  console.log('PASS Alerts → Routes → Alerts');

  await choosePanel('contacts', 'Alerts to Contacts');
  await choosePanel('alerts', 'Contacts to Alerts');
  console.log('PASS Alerts → Contacts → Alerts');

  await choosePanel('routes', 'Select Routes');
  await choosePanel('contacts', 'Routes to Contacts');
  await choosePanel('routes', 'Contacts to Routes');
  console.log('PASS Routes → Contacts → Routes');

  await choosePanel('contacts', 'Select Contacts');
  await choosePanel('routes', 'Contacts to Routes');
  await choosePanel('alerts', 'Routes to Alerts');
  console.log('PASS Contacts → Routes → Alerts');

  const rapid = ['routes', 'alerts', 'contacts', 'routes', 'contacts', 'alerts',
    'contacts', 'alerts', 'routes', 'alerts', 'contacts', 'routes', 'alerts'];
  for (const name of rapid) await choosePanel(name, `Rapid switch to ${name}`, 70);
  await delay(900);
  assertPanel('alerts', 'Rapid switching final state after async updates');
  console.log('PASS rapid switching and asynchronous data updates');

  const oldAutoRotate = readSetting('accelerometer_rotation');
  const oldRotation = readSetting('user_rotation');
  try {
    await choosePanel('routes', 'Select Routes before rotation');
    setSetting('accelerometer_rotation', 0);
    setSetting('user_rotation', 1);
    await delay(1800);
    const landscapeXml = assertPanel('routes', 'Landscape restoration');
    const landscapeRotation = (landscapeXml.match(/<hierarchy[^>]*rotation="([^"]+)"/) || [])[1];
    if (landscapeRotation !== '1') throw new Error(`Emulator did not enter landscape (rotation=${landscapeRotation})`);
    setSetting('user_rotation', 0);
    await delay(1500);
    assertPanel('routes', 'Portrait restoration');
  } finally {
    if (oldRotation !== 'null') setSetting('user_rotation', oldRotation);
    if (oldAutoRotate !== 'null') setSetting('accelerometer_rotation', oldAutoRotate);
  }
  console.log('PASS screen rotation preserves selected tab and matching panel');

  await chooseDestination('reports', 'Return to Reports');
  await tapId('tab_public', 'Reports Public tab');
  await delay(180);
  let reportsXml = dumpUi();
  assertChecked(reportsXml, 'tab_public', 'Reports Public tab');
  if (!nodeFor(reportsXml, 'report_list') || nodeFor(reportsXml, 'advisory_panel'))
    throw new Error('Reports Public tab does not show only the report feed');
  await tapId('tab_mine', 'Reports My reports tab');
  await delay(180);
  reportsXml = dumpUi();
  assertChecked(reportsXml, 'tab_mine', 'Reports My reports tab');
  if (!nodeFor(reportsXml, 'report_list') || nodeFor(reportsXml, 'advisory_panel'))
    throw new Error('Reports My reports tab does not show the report feed');
  await tapId('tab_public', 'Reports Public tab');
  await delay(180);
  reportsXml = dumpUi();
  assertChecked(reportsXml, 'tab_public', 'Reports Public tab');
  if (!nodeFor(reportsXml, 'report_list') || nodeFor(reportsXml, 'advisory_panel'))
    throw new Error('Reports Public tab did not restore the report feed');
  await tapId('tab_advisory', 'Reports Advisory tab');
  await delay(180);
  reportsXml = dumpUi();
  assertChecked(reportsXml, 'tab_advisory', 'Reports Advisory tab');
  if (nodeFor(reportsXml, 'report_list') || !nodeFor(reportsXml, 'advisory_panel'))
    throw new Error('Reports Advisory tab does not show only the advisory panel');
  await tapId('tab_public', 'Reports Public tab again');
  await delay(180);
  reportsXml = dumpUi();
  assertChecked(reportsXml, 'tab_public', 'Reports Public tab again');
  if (!nodeFor(reportsXml, 'report_list') || nodeFor(reportsXml, 'advisory_panel'))
    throw new Error('Reports Public tab did not restore the report feed');
  console.log('PASS Reports MaterialButtonToggleGroup transitions');

  await chooseDestination('map', 'Leave Alerts for Map');
  await chooseDestination('alerts', 'Return from Map to Alerts');
  assertPanel('routes', 'Alerts subtab retained after returning from Map');
  await chooseDestination('reports', 'Leave Alerts for Reports');
  await chooseDestination('alerts', 'Return from Reports to Alerts');
  assertPanel('routes', 'Alerts subtab retained after returning from Reports');
  await choosePanel('alerts', 'Leave app ready on Alerts');
  console.log('PASS returning from other destinations preserves a consistent Alerts panel');
})().catch(error => {
  console.error(`FAIL ${error.stack || error.message}`);
  process.exitCode = 1;
});
