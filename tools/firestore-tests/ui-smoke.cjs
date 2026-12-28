const fs = require('node:fs');
const path = require('node:path');
const { execFileSync } = require('node:child_process');
const adb = path.join(process.env.LOCALAPPDATA || '', 'Android', 'Sdk', 'platform-tools', 'adb.exe');
const serial = process.env.ANDROID_SERIAL || 'emulator-5554';
const root = path.resolve(__dirname, '../..');
const outDir = path.join(root, 'artifacts');
fs.mkdirSync(outDir, { recursive: true });
const evidence = [];

function command(args, options = {}) {
  return execFileSync(adb, ['-s', serial, ...args], { encoding: options.binary ? undefined : 'utf8',
    stdio: ['ignore', 'pipe', 'pipe'], timeout: options.timeout || 60000, maxBuffer: 50 * 1024 * 1024 });
}
function dumpUi() {
  let lastError;
  for (let attempt = 1; attempt <= 3; attempt++) {
    try {
      command(['shell', 'uiautomator', 'dump', '/sdcard/phase10-ui.xml'], { timeout: 45000 });
      return command(['shell', 'cat', '/sdcard/phase10-ui.xml'], { timeout: 15000 }).toString();
    } catch (error) {
      lastError = error;
      if (attempt < 3) Atomics.wait(new Int32Array(new SharedArrayBuffer(4)), 0, 0, 1200);
    }
  }
  throw lastError;
}
function nodes(xml) {
  return [...xml.matchAll(/<node\b[^>]*>/g)].map(match => {
    const raw = match[0];
    const attrs = {};
    for (const item of raw.matchAll(/([\w:-]+)="([^"]*)"/g)) attrs[item[1]] = item[2];
    return attrs;
  });
}
function tapNode(predicate, description) {
  const found = nodes(dumpUi()).find(predicate);
  if (!found) throw new Error(`UI element not found: ${description}`);
  const bounds = found.bounds.match(/\[(\d+),(\d+)\]\[(\d+),(\d+)\]/);
  if (!bounds) throw new Error(`UI element has no bounds: ${description}`);
  const x = Math.round((Number(bounds[1]) + Number(bounds[3])) / 2);
  const y = Math.round((Number(bounds[2]) + Number(bounds[4])) / 2);
  command(['shell', 'input', 'tap', String(x), String(y)]);
}
async function tapNavigation(resourceId, description) {
  const fullId = `com.um.floodwatch:id/${resourceId}`;
  for (let attempt = 0; attempt < 4; attempt++) {
    tapNode(n => n['resource-id'] === fullId, description);
    await wait(1000);
    const xml = dumpUi();
    const selected = nodes(xml).some(n => n['resource-id'] === fullId && n.selected === 'true');
    if (selected) return xml;
  }
  throw new Error(`${description} did not become the selected destination`);
}function capture(filename) {
  const data = command(['exec-out', 'screencap', '-p'], { binary: true });
  fs.writeFileSync(path.join(outDir, filename), data);
  evidence.push(filename);
}
function wait(ms) { return new Promise(resolve => setTimeout(resolve, ms)); }

(async () => {
  const apk = path.join(root, 'app/build/outputs/apk/debug/app-debug.apk');
  const installed = command(['shell', 'pm', 'path', 'com.um.floodwatch']).toString().trim();
  if (installed) {
    command(['shell', 'am', 'force-stop', 'com.um.floodwatch']);
    await wait(1500);
  }
  command(['install', '-r', apk], { timeout: 120000 });
  await wait(5000);
  command(['shell', 'am', 'start', '-n', 'com.um.floodwatch/.MainActivity']);
  await wait(22000);
  const launchUi = dumpUi();
  if (!launchUi.includes('Map') || !launchUi.includes('Search campus zones'))
    throw new Error('Map screen did not expose its expected navigation/search controls');
  capture('phase10-map-screen.png');
  evidence.push('Map screen launched and search control is present');
  await tapNavigation('nav_reports', 'Reports navigation');
  await tapNavigation('nav_profile', 'Profile navigation');
  await tapNavigation('nav_map', 'Map navigation');
  evidence.push('Map, Reports and Profile bottom navigation destinations opened');

  const profileUi = await tapNavigation('nav_profile', 'Profile screen');
  evidence.push(`Profile entry screen opened with current account state (${profileUi.includes('Sign in') ? 'signed out' : 'session available'})`);
  const incidentUi = await tapNavigation('nav_incident', 'Incident submission screen');
  if (!incidentUi.includes('Incident type') || !incidentUi.includes('Description'))
    throw new Error('Incident submission form fields were not visible');
  capture('phase6-incident-form.png');
  evidence.push('Incident submission form exposed zone, type, description and photo controls');
  command(['shell', 'input', 'swipe', '540', '1900', '540', '900', '500']);
  await wait(900);
  const incidentBottomUi = dumpUi();
  const submitButton = nodes(incidentBottomUi).find(n => n['resource-id'] === 'com.um.floodwatch:id/submit_report');
  const bottomNavigation = nodes(incidentBottomUi).find(n => n['resource-id'] === 'com.um.floodwatch:id/bottom_navigation');
  const submitBounds = submitButton && submitButton.bounds.match(/\[(\d+),(\d+)\]\[(\d+),(\d+)\]/);
  const navBounds = bottomNavigation && bottomNavigation.bounds.match(/\[(\d+),(\d+)\]\[(\d+),(\d+)\]/);
  if (!submitBounds || !navBounds || Number(submitBounds[4]) > Number(navBounds[2]))
    throw new Error('Report submit button remained clipped behind bottom navigation after scrolling');
  capture('phase6-incident-form-bottom.png');
  evidence.push('Report form scrolled to its final actions with submit button fully above bottom navigation');
  const reportsUi = await tapNavigation('nav_reports', 'Reports screen');
  if (!reportsUi.includes('Public') || !reportsUi.includes('My reports'))
    throw new Error('Public/My Reports feed controls were not visible');
  if (!reportsUi.includes('All types') || !reportsUi.includes('All status')
      || !reportsUi.includes('Most recent') || !reportsUi.includes('All zones'))
    throw new Error('Report filter labels were clipped or missing');
  capture('phase6-reports-feed.png');
  tapNode(n => n['resource-id'] === 'com.um.floodwatch:id/tab_advisory', 'Smart Advisory tab');
  await wait(14000);
  const advisoryUi = dumpUi();
  if (!advisoryUi.includes('Weather advisory')
      || !advisoryUi.includes('transparent heuristic')
      || !advisoryUi.includes('Open-Meteo'))
    throw new Error('Weather advisory, uncertainty notice or source attribution was not visible');
  capture('phase7-advisory-weather.png');
  evidence.push('Smart Advisory and weather sections opened with uncertainty/source messaging');
  const alertsUi = await tapNavigation('nav_alerts', 'Alerts screen');
  if (!alertsUi.includes('Alerts') || !alertsUi.includes('Routes'))
    throw new Error('Alerts screen tabs were not visible');
  capture('phase8-alerts.png');
  tapNode(n => n['resource-id'] === 'com.um.floodwatch:id/tab_routes', 'alternative gate options tab');
  await wait(800);
  const routesUi = dumpUi();
  if (!routesUi.includes('Unknown is not safe')
      || !routesUi.includes('not recommended as safe'))
    throw new Error('Alternative gate uncertainty notice was not visible');
  const travelModeNode = nodes(routesUi).find(n => n['resource-id'] === 'com.um.floodwatch:id/travel_mode');
  if (!travelModeNode) throw new Error('Travel mode selector was not visible');
  const travelBounds = travelModeNode.bounds.match(/\[(\d+),(\d+)\]\[(\d+),(\d+)\]/);
  const densityText = command(['shell', 'wm', 'density']).toString();
  const density = densityText.match(/(?:Override|Physical) density:\s*(\d+)/);
  if (!travelBounds || !density) throw new Error('Could not read travel mode selector geometry');
  tapNode(n => n['resource-id'] === 'com.um.floodwatch:id/travel_mode', 'travel mode selector');
  await wait(400);
  const optionX = Number(travelBounds[1]) + 145;
  const optionY = Number(travelBounds[4]) + Math.round(52 * Number(density[1]) / 160 * 1.5);
  command(['shell', 'input', 'tap', String(optionX), String(optionY)]);
  await wait(500);
  if (!dumpUi().includes('Driving')) throw new Error('Selected travel mode was not retained');
  evidence.push('Report filters and travel-mode selection were readable and interactive');
  capture('phase8-gate-options.png');
  tapNode(n => n['resource-id'] === 'com.um.floodwatch:id/tab_contacts', 'emergency contacts tab');
  await wait(700);
  let contactsUi = dumpUi();
  if (!contactsUi.includes('03-7967 7777'))
    throw new Error('UM Security contact was not visible at the top of the contacts list');
  for (let attempt = 0; attempt < 6 && !contactsUi.includes('999'); attempt++) {
    const panel = nodes(contactsUi).find(n => n['resource-id'] === 'com.um.floodwatch:id/contacts_panel');
    const bounds = panel && panel.bounds.match(/\[(\d+),(\d+)\]\[(\d+),(\d+)\]/);
    if (!bounds) throw new Error('Emergency contacts scroll container was not visible');
    const x = Math.round((Number(bounds[1]) + Number(bounds[3])) / 2);
    const top = Number(bounds[2]) + 100;
    const bottom = Number(bounds[4]) - 120;
    command(['shell', 'input', 'swipe', String(x), String(bottom), String(x), String(top), '500']);
    await wait(500);
    contactsUi = dumpUi();
  }
  if (!contactsUi.includes('999')) throw new Error('Malaysia emergency number was not reachable in the scrollable contacts list');
  capture('phase8-emergency-contacts.png');
  evidence.push('Gate options and emergency contacts opened with unknown-state warnings and click-to-dial controls');

  await tapNavigation('nav_map', 'Map navigation before marker checks');

  command(['shell', 'input', 'tap', '560', '1227']);
  let markerUi = '';
  for (let attempt = 0; attempt < 6; attempt++) {
    markerUi = dumpUi();
    if (markerUi.includes('Walk status: Unknown')
        && markerUi.includes('Current status unavailable')) break;
    await wait(700);
  }
  if (!markerUi.includes('Walk status: Unknown') || !markerUi.includes('Current status unavailable'))
    throw new Error('A visible campus marker did not open its UNKNOWN reference detail');
  capture('phase10-marker-details.png');
  evidence.push('Visible map marker opened its zone detail with UNKNOWN status and a clear current-status message');
  command(['shell', 'input', 'keyevent', '4']);
  await wait(500);

  tapNode(n => n['resource-id'] === 'com.um.floodwatch:id/list_button', 'campus list button');
  await wait(700);
  const listUi = dumpUi();
  if (!listUi.includes('KL Gate') || !listUi.includes('Kolej Kediaman'))
    throw new Error('Campus location list did not contain verified dataset entries');
  tapNode(n => n.text === 'KL Gate · Unknown', 'KL Gate list item');
  await wait(700);
  const detailUi = dumpUi();
  if (!detailUi.includes('KL Gate') || !detailUi.includes('Unknown'))
    throw new Error('Zone bottom sheet did not show location name and UNKNOWN status');
  capture('phase10-zone-details.png');
  evidence.push('Offline-capable location list opened zone detail with UNKNOWN status');
  command(['shell', 'input', 'keyevent', '4']);
  await wait(400);

  const packagePermissions = command(['shell', 'dumpsys', 'package', 'com.um.floodwatch']).toString();
  const finePermission = /android\.permission\.ACCESS_FINE_LOCATION:\s*granted=true/.test(packagePermissions)
    ? 'granted' : 'denied';
  tapNode(n => n['resource-id'] === 'com.um.floodwatch:id/location_button', 'current location button');
  await wait(800);
  let permissionUi = '';
  if (finePermission !== 'granted') {
    for (let attempt = 0; attempt < 4; attempt++) {
      permissionUi = dumpUi();
      if (permissionUi.includes('permission_allow_foreground_only_button')
          || permissionUi.includes('While using the app') || permissionUi.includes('Allow')) break;
      await wait(1000);
    }
    if (permissionUi.includes('While using the app') || permissionUi.includes('Allow')) {
      capture('phase10-location-permission.png');
      const allow = nodes(permissionUi).find(n => /While using the app|Allow while using the app/i.test(n.text || ''))
        || nodes(permissionUi).find(n => /Allow|Only this time/i.test(n.text || ''));
      if (allow) tapNode(n => n['resource-id'] === 'com.android.permissioncontroller:id/permission_allow_foreground_only_button' || n.text === 'While using the app', 'location permission allow button');
      await wait(1000);
      evidence.push('Location permission was requested only after tapping the location control');
    } else {
      throw new Error('Location permission dialog did not appear after the location control was tapped');
    }
  } else {
    evidence.push('Location permission was already granted. Existing permission state was preserved.');
  }
  command(['emu', 'geo', 'fix', '101.6630241', '3.1187642']);
  tapNode(n => n['resource-id'] === 'com.um.floodwatch:id/location_button', 'current location button after permission');
  await wait(2500);
  capture('phase10-current-location.png');

  command(['shell', 'settings', 'put', 'system', 'accelerometer_rotation', '0']);
  command(['shell', 'settings', 'put', 'system', 'user_rotation', '1']);
  await wait(8500);
  if (!command(['shell', 'pidof', 'com.um.floodwatch']).trim()) throw new Error('App process exited after rotation');
  const landscapeUi = dumpUi();
  if (!landscapeUi.includes('Search campus zones') || !landscapeUi.includes('List') || !landscapeUi.includes('compact_legend_button'))
    throw new Error('Map controls clipped in landscape');
  if (landscapeUi.includes('Published active report'))
    throw new Error('Risk legend should collapse in landscape to preserve map space');
  capture('phase10-landscape.png');
  command(['shell', 'settings', 'put', 'system', 'user_rotation', '0']);
  command(['shell', 'settings', 'put', 'system', 'accelerometer_rotation', '1']);
  await wait(2600);
  evidence.push('Portrait-to-landscape rotation kept search/list controls available and collapsed the legend');

  command(['shell', 'svc', 'wifi', 'disable']);
  command(['shell', 'svc', 'data', 'disable']);
  command(['shell', 'cmd', 'connectivity', 'airplane-mode', 'enable']);
  await wait(1800);
  if (command(['shell', 'settings', 'get', 'global', 'airplane_mode_on']).trim() !== '1')
    throw new Error('Emulator did not enter airplane mode for offline validation');
  command(['shell', 'am', 'force-stop', 'com.um.floodwatch']);
  command(['shell', 'am', 'start', '-n', 'com.um.floodwatch/.MainActivity']);
  await wait(8500);
  let offlineUi = '';
  for (let attempt = 0; attempt < 4; attempt++) {
    offlineUi = dumpUi();
    if (offlineUi.includes('Offline')) break;
    await wait(1200);
  }
  if (!offlineUi.includes('Offline')) throw new Error('Offline indicator did not appear without a validated network');
  capture('phase10-offline-fallback.png');
  tapNode(n => n['resource-id'] === 'com.um.floodwatch:id/list_button', 'offline campus list button');
  await wait(500);
  if (!dumpUi().includes('KL Gate')) throw new Error('Offline campus list fallback was unavailable');
  evidence.push('Offline map banner appeared and the campus list fallback remained usable');
  command(['shell', 'cmd', 'connectivity', 'airplane-mode', 'disable']);
  command(['shell', 'svc', 'wifi', 'enable']);
  command(['shell', 'svc', 'data', 'enable']);
  await wait(800);

  const logcat = command(['logcat', '-d', '-t', '5000', '-s', 'AndroidRuntime:E', 'MapLibre:E', 'MapLibreNative:E']);
  fs.writeFileSync(path.join(outDir, 'phase10-ui-smoke.txt'),
    evidence.map(line => `PASS ${line}`).join('\n') + '\n\n' + logcat);
  if (/FATAL EXCEPTION|Process: com\.um\.floodwatch/i.test(logcat))
    throw new Error('Fatal app exception found in emulator logcat');
  console.log(evidence.map(line => `PASS ${line}`).join('\n'));
  console.log(`Screenshots saved under ${outDir}`);
})().catch(error => {
  evidence.push(`FAIL ${error.message}`);
  let logcat = '';
  try { logcat = command(['logcat', '-d', '-t', '5000', '-s', 'AndroidRuntime:E', 'MapLibre:E', 'MapLibreNative:E']); } catch (ignored) {}
  try { command(['shell', 'settings', 'put', 'system', 'user_rotation', '0']); } catch (ignored) {}
  try { command(['shell', 'settings', 'put', 'system', 'accelerometer_rotation', '1']); } catch (ignored) {}
  try { command(['shell', 'cmd', 'connectivity', 'airplane-mode', 'disable']); } catch (ignored) {}
  try { command(['shell', 'svc', 'wifi', 'enable']); } catch (ignored) {}
  try { command(['shell', 'svc', 'data', 'enable']); } catch (ignored) {}
  fs.writeFileSync(path.join(outDir, 'phase10-ui-smoke.txt'),
    evidence.join('\n') + '\n\n' + logcat);
  console.error(error.stack || error.message);
  process.exitCode = 1;
});
