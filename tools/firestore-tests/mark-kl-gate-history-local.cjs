const fs = require('node:fs');
const path = require('node:path');

const host = process.env.FIRESTORE_EMULATOR_HOST;
if (!host || !/^(127\.0\.0\.1|localhost):8080$/.test(host)) {
  throw new Error('This updater requires FIRESTORE_EMULATOR_HOST=127.0.0.1:8080 or localhost:8080.');
}
const projectId = 'umfloodwatch-5b713';
const asset = path.resolve(__dirname, '../../app/src/main/assets/um_campus_zones_review.json');
const zone = JSON.parse(fs.readFileSync(asset, 'utf8')).campusZones.find((item) => item.id === 'gate-kl');
if (!zone || !zone.isFloodProne || !zone.historicalRiskNote) {
  throw new Error('The reviewed KL Gate historical evidence is absent from the local reference asset.');
}

function value(input) {
  if (typeof input === 'string') return { stringValue: input };
  if (typeof input === 'boolean') return { booleanValue: input };
  throw new Error('Unsupported historical field type.');
}

async function main() {
  const url = 'http://' + host + '/v1/projects/' + projectId
    + '/databases/(default)/documents/campus_zones/gate-kl';
  const existing = await fetch(url, { headers: { Authorization: 'Bearer owner' } });
  if (existing.status === 404) throw new Error('campus_zones/gate-kl is absent. No document was created.');
  if (!existing.ok) throw new Error('Could not inspect existing gate-kl document: HTTP ' + existing.status);

  const mask = new URLSearchParams({ "currentDocument.exists": "true" });
  for (const field of ['isFloodProne', 'historicalRiskNote', 'historicalSourceUrls', 'historicalAffectedAreas']) {
    mask.append('updateMask.fieldPaths', field);
  }
  const fields = {
    isFloodProne: value(true),
    historicalRiskNote: value(zone.historicalRiskNote),
    historicalSourceUrls: { arrayValue: { values: zone.historicalSourceUrls.map(value) } },
    historicalAffectedAreas: { arrayValue: { values: zone.historicalAffectedAreas.map(value) } }
  };
  const response = await fetch(url + '?' + mask.toString(), {
    method: 'PATCH',
    headers: { Authorization: 'Bearer owner', 'Content-Type': 'application/json' },
    body: JSON.stringify({ fields })
  });
  if (!response.ok) throw new Error('Could not update gate-kl history: HTTP ' + response.status + ' ' + await response.text());
  console.log('Updated only historical fields on existing campus_zones/gate-kl in the local Firestore Emulator.');
  console.log('Existing coordinates, status, reports, profiles and subscriptions were not changed.');
}

main().catch((error) => {
  console.error(error.message);
  process.exitCode = 1;
});
