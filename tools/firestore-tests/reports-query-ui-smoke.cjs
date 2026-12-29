const { execFileSync } = require('node:child_process');
const path = require('node:path');

const adb = path.join(process.env.LOCALAPPDATA || '', 'Android', 'Sdk', 'platform-tools', 'adb.exe');
const serial = process.env.ANDROID_SERIAL || 'emulator-5554';
const packageId = 'com.um.floodwatch.dev';
const prefix = `${packageId}:id/`;
const dumpPath = '/sdcard/umfloodwatch-reports-query.xml';
const delay = ms => new Promise(resolve => setTimeout(resolve, ms));

function command(args, timeout = 20000) {
  return execFileSync(adb, ['-s', serial, ...args], {
    encoding: 'utf8', stdio: ['ignore', 'pipe', 'pipe'], timeout, maxBuffer: 8 * 1024 * 1024
  }).trim();
}
function nodes(xml) {
  return [...xml.matchAll(/<node\b[^>]*>/g)].map(match => {
    const attributes = {};
    for (const item of match[0].matchAll(/([\w:-]+)="([^"]*)"/g)) attributes[item[1]] = item[2];
    return attributes;
  });
}
function dump() {
  let lastError;
  for (let attempt = 0; attempt < 4; attempt++) {
    command(['shell', 'uiautomator', 'dump', dumpPath], 45000);
    try { return command(['shell', 'cat', dumpPath], 15000); }
    catch (error) { lastError = error; }
    const waitUntil = Date.now() + 250;
    while (Date.now() < waitUntil) {}
  }
  throw lastError;
}
function find(xml, id) { return nodes(xml).find(node => node['resource-id'] === `${prefix}${id}`); }
async function waitForId(id, timeoutMs = 10000) {
  const endsAt = Date.now() + timeoutMs;
  while (Date.now() < endsAt) {
    try { if (find(dump(), id)) return; }
    catch (_) { /* Wait for the destination fragment to finish creating its view. */ }
    await delay(300);
  }
  throw new Error(`Timed out waiting for UI control ${id}`);
}
async function tapWhenReady(id, attempts = 5) {
  let lastError;
  for (let attempt = 0; attempt < attempts; attempt++) {
    try { await tap(id); return; }
    catch (error) { lastError = error; await delay(350); }
  }
  throw lastError;
}
async function waitForSelected(id, timeoutMs = 6000) {
  const endsAt = Date.now() + timeoutMs;
  while (Date.now() < endsAt) {
    try {
      const item = find(dump(), id);
      if (item && (item.checked === 'true' || item.selected === 'true')) return;
    } catch (_) { /* Wait for the current fragment to finish updating. */ }
    await delay(300);
  }
  throw new Error(`UI control ${id} did not become selected`);
}
async function tap(id) {
  const node = find(dump(), id);
  if (!node) throw new Error(`Visible control not found: ${id}`);
  const bounds = node.bounds.match(/\[(\d+),(\d+)\]\[(\d+),(\d+)\]/);
  if (!bounds) throw new Error(`No visible bounds for ${id}`);
  command(['shell', 'input', 'tap', String(Math.round((+bounds[1] + +bounds[3]) / 2)),
    String(Math.round((+bounds[2] + +bounds[4]) / 2))]);
}
async function enterQuery(query) {
  let input = find(dump(), 'question_input');
  if (!input) throw new Error('Campus Information input is not visible');
  const bounds = input.bounds.match(/\[(\d+),(\d+)\]\[(\d+),(\d+)\]/);
  command(['shell', 'input', 'tap', String(Math.round((+bounds[1] + +bounds[3]) / 2)),
    String(Math.round((+bounds[2] + +bounds[4]) / 2))]);
  command(['shell', 'input', 'keyevent', '123']);
  command(['shell', 'input', 'keyevent', ...Array(100).fill('67')]);
  const encoded = query.replace(/ /g, '%s');
  if (encoded) command(['shell', 'input', 'text', encoded]);
  await delay(100);
  await tap('ask_button');
  await delay(300);
}
function answer() {
  const node = find(dump(), 'advisory_answer');
  if (!node) throw new Error('Campus Information answer is not visible');
  return (node.text || '').replace(/&amp;/g, '&').replace(/&#10;/g, '\n');
}
async function waitForAnswer(expected, forbidden = [], timeoutMs = 12000) {
  const endsAt = Date.now() + timeoutMs;
  let text = '';
  while (Date.now() < endsAt) {
    try {
      text = answer();
      if (text.toLowerCase().includes(expected.toLowerCase())
          && forbidden.every(item => !text.toLowerCase().includes(item.toLowerCase()))) return text;
    } catch (_) { text = ''; }
    await delay(450);
  }
  throw new Error(`Timed out waiting for restored answer “${expected}”; last answer was “${text}”`);
}
async function checkQuery(query, expected, forbidden = []) {
  await enterQuery(query);
  const text = answer();
  if (!text.toLowerCase().includes(expected.toLowerCase())) {
    throw new Error(`Query “${query}” expected “${expected}”, answer was “${text}”`);
  }
  for (const item of forbidden) {
    if (text.toLowerCase().includes(item.toLowerCase())) {
      throw new Error(`Query “${query}” unexpectedly included “${item}”: “${text}”`);
    }
  }
  console.log(`PASS ${query} → ${expected}`);
  return text;
}
async function testRotation() {
  const oldAutoRotate = command(['shell', 'settings', 'get', 'system', 'accelerometer_rotation']);
  const oldRotation = command(['shell', 'settings', 'get', 'system', 'user_rotation']);
  try {
    command(['shell', 'settings', 'put', 'system', 'accelerometer_rotation', '0']);
    command(['shell', 'settings', 'put', 'system', 'user_rotation', '1']);
    await delay(1500);
    let xml = dump();
    if (!find(xml, 'tab_advisory') || !find(xml, 'advisory_panel')) throw new Error('Rotation lost the Advisory panel');
    const rotation = (xml.match(/<hierarchy[^>]*rotation="([^"]+)"/) || [])[1];
    if (rotation !== '1') throw new Error(`Emulator did not enter landscape (rotation=${rotation})`);
    // The Advisory panel becomes a short vertical viewport in landscape and remains scrollable.
    for (let i = 0; i < 3; i++) {
      command(['shell', 'input', 'swipe', '60', '745', '60', '545', '300']);
      await delay(200);
    }
    await waitForAnswer('KL Gate', ['FSKTM']);
    command(['shell', 'settings', 'put', 'system', 'user_rotation', '0']);
    await delay(1300);
    xml = dump();
    const portrait = (xml.match(/<hierarchy[^>]*rotation="([^"]+)"/) || [])[1];
    if (portrait !== '0') throw new Error(`Emulator did not restore portrait (rotation=${portrait})`);
    await waitForAnswer('KL Gate', ['FSKTM']);
    console.log('PASS rotation preserves selected tab, panel and query answer');
  } finally {
    if (oldRotation !== 'null') command(['shell', 'settings', 'put', 'system', 'user_rotation', oldRotation]);
    if (oldAutoRotate !== 'null') command(['shell', 'settings', 'put', 'system', 'accelerometer_rotation', oldAutoRotate]);
  }
}
function assertAdvisoryHidesFeedControls() {
  const xml = dump();
  for (const id of ['sort_filter', 'filter_row', 'filter_row2']) {
    if (find(xml, id)) throw new Error(`Advisory still exposes the report-feed control ${id}`);
  }
  console.log('PASS Advisory hides report-feed sorting and filtering controls');
}

(async () => {
  if (!command(['shell', 'pm', 'path', packageId]).includes('base.apk')) {
    throw new Error(`${packageId} is not installed`);
  }
  command(['shell', 'am', 'start', '-n', `${packageId}/com.um.floodwatch.MainActivity`]);
  await waitForId('nav_reports', 15000);
  await delay(900);
  let reportsReady = false;
  for (let attempt = 0; attempt < 4 && !reportsReady; attempt++) {
    await tapWhenReady('nav_reports');
    try { await waitForId('tab_public', 5000); reportsReady = true; }
    catch (_) { await delay(500); }
  }
  if (!reportsReady) throw new Error('Reports destination did not open from the bottom navigation');
  await tapWhenReady('tab_advisory');
  await waitForSelected('tab_advisory');
  await delay(800);
  assertAdvisoryHidesFeedControls();

  if (process.argv.includes('--rotation-only')) {
    await checkQuery('KL Gate', 'KL Gate', ['FSKTM']);
    await testRotation();
    return;
  }
  if (process.argv.includes('--visibility-only')) return;
  if (process.argv.includes('--empty-only')) {
    await checkQuery('', 'Enter a campus zone or ask about active reports');
    await checkQuery('KL Gate', 'KL Gate', ['FSKTM']);
    return;
  }

  await checkQuery('KL Gate', 'KL Gate', ['FSKTM', 'KK10']);
  await checkQuery('FSKTM', 'FSKTM', ['KL Gate', 'KK10']);
  await checkQuery('KK10', 'No active published reports for', ['KL Gate', 'FSKTM']);
  await checkQuery('abcdefg', 'not recognized', ['KL Gate', 'FSKTM']);
  await checkQuery('KL Gate', 'KL Gate', ['FSKTM', 'KK10']);
  console.log('PASS required in-page sequence KL Gate → FSKTM → KK10 → abcdefg → KL Gate');
  await checkQuery('', 'Enter a campus zone or ask about active reports');

  await checkQuery('kl gate', 'KL Gate', ['FSKTM']);
  await checkQuery('FSKTM', 'FSKTM', ['KL Gate']);
  await checkQuery('KK1', 'No active published reports for', ['KK10']);
  await checkQuery('KK10', 'No active published reports for');
  await checkQuery('Kolej Kediaman Tunku Abdul Rahman KK1', 'No active published reports for', ['KK10']);
  await checkQuery('Faculty of Computer Science and Information Technology FSKTM', 'FSKTM', ['KL Gate']);
  await checkQuery('What reports are at KL Gate?', 'KL Gate', ['FSKTM']);
  await checkQuery('Blocked roads', 'No active published blocked-road reports', ['KL Gate', 'FSKTM']);
  const all = await checkQuery('Show all reports', 'KL Gate');
  if (!all.includes('FSKTM')) throw new Error(`Show all reports did not include FSKTM: “${all}”`);
  await enterQuery('Nearby incidents');
  const nearby = answer().toLowerCase();
  if (!nearby.includes('nearby') && !nearby.includes('near me')) {
    throw new Error(`Nearby incidents shortcut did not return a nearby-specific response: “${nearby}”`);
  }
  console.log('PASS Nearby incidents returns a location-aware result or availability message');

  await tap('quick_search_kl_gate');
  await delay(300);
  if (!answer().includes('KL Gate')) throw new Error('KL Gate quick-search chip did not run the query');
  await tap('quick_search_all_reports');
  await delay(300);
  if (!answer().includes('FSKTM')) throw new Error('All active reports quick-search chip did not return reports');
  console.log('PASS quick-search chips execute their matching searches');

  for (const query of ['KL Gate', 'FSKTM', 'KK10', 'abcdefg', 'KL Gate', 'FSKTM', 'KL Gate']) {
    await enterQuery(query);
  }
  if (!answer().includes('KL Gate') || answer().includes('FSKTM')) {
    throw new Error(`Rapid switching left stale answer content: “${answer()}”`);
  }
  console.log('PASS rapid repeated searches replace previous answer');

  await tap('tab_public');
  await delay(250);
  await tap('tab_advisory');
  await delay(250);
  if (!answer().includes('KL Gate') || answer().includes('FSKTM')) {
    throw new Error(`Returning to Advisory did not retain the current query result: “${answer()}”`);
  }
  console.log('PASS switching Public → Advisory retains current query and public data');

  await testRotation();
})().catch(error => {
  console.error(`FAIL ${error.stack || error.message}`);
  process.exitCode = 1;
});
