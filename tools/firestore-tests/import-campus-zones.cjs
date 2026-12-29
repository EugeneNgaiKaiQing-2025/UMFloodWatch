const fs = require('node:fs');
const path = require('node:path');

const projectId = 'umfloodwatch-5b713';
const apply = process.argv.includes('--apply-local-emulator');
const datasetPath = path.resolve(__dirname, '../../app/src/main/assets/um_campus_zones_review.json');
const dataset = JSON.parse(fs.readFileSync(datasetPath, 'utf8'));
const zones = dataset.campusZones;

function firestoreValue(value) {
  if (value === null) return { nullValue: 'NULL_VALUE' };
  if (typeof value === 'string') return { stringValue: value };
  if (typeof value === 'boolean') return { booleanValue: value };
  if (Number.isInteger(value)) return { integerValue: String(value) };
  if (typeof value === 'number') return { doubleValue: value };
  throw new Error(`Unsupported Firestore value: ${typeof value}`);
}

function fieldsFor(zone) {
  return {
    name: firestoreValue(zone.name),
    zoneType: firestoreValue(zone.zoneType),
    location: { geoPointValue: { latitude: zone.latitude, longitude: zone.longitude } },
    pedestrianStatus: firestoreValue('UNKNOWN'),
    vehicleStatus: firestoreValue('UNKNOWN'),
    isFloodProne: firestoreValue(zone.isFloodProne === true),
    ...(zone.isFloodProne ? {
      historicalRiskNote: firestoreValue(zone.historicalRiskNote),
      historicalSourceUrls: { arrayValue: { values: zone.historicalSourceUrls.map(firestoreValue) } },
      historicalAffectedAreas: { arrayValue: { values: zone.historicalAffectedAreas.map(firestoreValue) } }
    } : {}),
    latestReportId: firestoreValue(null),
    updatedAt: { timestampValue: new Date().toISOString() },
    expiresAt: firestoreValue(null)
  };
}

async function main() {
  console.log(`Dataset ${dataset.metadata.datasetVersion}, OSM snapshot ${dataset.metadata.osmSnapshot}`);
  console.log(`Campus zones: ${zones.length}. All statuses remain UNKNOWN. This tool never targets production.`);
  if (!apply) {
    for (const zone of zones) console.log(`${zone.id}\t${zone.name}\t${zone.latitude},${zone.longitude}\tUNKNOWN`);
    console.log('\nDry run only. Review the dataset before any production upload.');
    return;
  }

  const host = process.env.FIRESTORE_EMULATOR_HOST;
  if (!host || !/^(127\.0\.0\.1|localhost):8080$/.test(host)) {
    throw new Error('--apply-local-emulator requires FIRESTORE_EMULATOR_HOST=127.0.0.1:8080 or localhost:8080');
  }
  const root = `http://${host}/v1/projects/${projectId}/databases/(default)/documents/campus_zones`;
  let created = 0;
  let kept = 0;
  for (const zone of zones) {
    const url = `${root}/${encodeURIComponent(zone.id)}`;
    const existing = await fetch(url, { headers: { Authorization: 'Bearer owner' } });
    if (existing.ok) {
      kept++;
      console.log(`KEEP existing ${zone.id}`);
      continue;
    }
    if (existing.status !== 404) throw new Error(`Could not inspect ${zone.id}: HTTP ${existing.status}`);
    const response = await fetch(url + '?currentDocument.exists=false', {
      method: 'PATCH',
      headers: { Authorization: 'Bearer owner', 'Content-Type': 'application/json' },
      body: JSON.stringify({ fields: fieldsFor(zone) })
    });
    if (!response.ok) throw new Error(`Could not import ${zone.id}: HTTP ${response.status} ${await response.text()}`);
    created++;
    console.log(`CREATE emulator-only ${zone.id}`);
  }
  console.log(`Emulator import complete. Created ${created}, preserved ${kept}. No existing document was overwritten.`);
}

main().catch(error => { console.error(error.message); process.exitCode = 1; });
