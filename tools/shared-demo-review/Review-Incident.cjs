const { createInterface } = require('node:readline/promises');
const { stdin, stdout } = require('node:process');

const project = process.env.UMFLOODWATCH_FIREBASE_PROJECT;
if (!project || !/^[a-z][a-z0-9-]{4,28}[a-z0-9]$/.test(project)) {
  throw new Error('Set UMFLOODWATCH_FIREBASE_PROJECT to the approved Firebase project ID.');
}
const database = `projects/${project}/databases/(default)`;
const base = `/${database}/documents`;
const cli = require('node:path').join(__dirname, '../firestore-tests/node_modules/firebase-tools/lib');
const safeId = /^[A-Za-z0-9_-]{1,128}$/;
const privacy = { skipLog: { body: true, resBody: true } };
const readString = (doc, key) => doc.fields?.[key]?.stringValue;
const str = stringValue => ({ stringValue });

function publicFields(report, id, now = Date.now(), demo = false) {
  const zoneId = readString(report, 'zoneId');
  const incidentType = readString(report, 'incidentType');
  const severity = readString(report, 'reportedSeverity');
  const createdAt = report.fields?.createdAt?.timestampValue;
  const age = now - Date.parse(createdAt);
  if (!safeId.test(zoneId || '') || !['FLOOD', 'BLOCKED_ROAD', 'FALLEN_TREE'].includes(incidentType)
      || !['LOW', 'MEDIUM', 'HIGH'].includes(severity)
      || (!demo && readString(report, 'status') !== 'ACTIVE')
      || !Number.isFinite(age) || age < 0 || (!demo && age >= 24 * 60 * 60 * 1000)) {
    throw new Error('The source must be a valid active report less than 24 hours old.');
  }
  const description = readString(report, 'description') || '';
  if (/^QA-113 /i.test(description)) throw new Error('Private acceptance reports can only be rejected in the Reviewer app.');
  const isTest = report.fields?.isSyntheticDemo?.booleanValue === true
      || /\b(staging|synthetic|demo|simulated|test)\b/i.test(description);
  if (isTest !== demo || report.name !== `${database}/documents/flood_reports/${id}`) {
    throw new Error('The selected report does not match the requested real or demonstration review.');
  }
  return {
    zoneId: str(zoneId), incidentType: str(incidentType), reportedSeverity: str(severity),
    createdAt: { timestampValue: createdAt }, status: str(demo ? 'EXPIRED' : 'ACTIVE'),
    publicationStatus: str('PUBLISHED'), publicationMode: str(demo ? 'SYNTHETIC_DEMO' : 'MANUAL_REVIEW'),
    communityStatus: str(demo ? 'EXPIRED' : 'UNVERIFIED'), confirmCount: { integerValue: '0' },
    clearedCount: { integerValue: '0' },
    ...(demo ? { isSyntheticDemo: { booleanValue: true }, syntheticLabel: str('TEST ONLY – Simulated incident (DEMO)') } : {})
  };
}

function createWrite(collection, id, fields, timestampField) {
  return {
    update: { name: `${database}/documents/${collection}/${id}`, fields },
    currentDocument: { exists: false },
    updateTransforms: [{ fieldPath: timestampField, setToServerValue: 'REQUEST_TIME' }]
  };
}

async function review(client, input, id, demo = false) {
  const reportPath = `${base}/flood_reports/${id}`;
  const original = (await client.get(reportPath, privacy)).body;
  const fields = publicFields(original, id, Date.now(), demo);
  const zonePath = `${base}/campus_zones/${fields.zoneId.stringValue}`;
  const zone = (await client.get(zonePath, privacy)).body;
  console.log(JSON.stringify({
    reportId: id, zone: readString(zone, 'name') || fields.zoneId.stringValue,
    type: fields.incidentType.stringValue, reportedSeverity: fields.reportedSeverity.stringValue,
    reportedAt: fields.createdAt.timestampValue
  }, null, 2));
  if (!original.updateTime || !zone.updateTime) throw new Error('Source version unavailable.');

  const record = { reportId: str(id) };
  if (demo) {
    console.log('DEMO only. EXPIRED; no activity marker, alert, photo, or AI result.');
    const approval = await input.question(`Type PUBLISH DEMO ${id} to confirm: `);
    if (approval !== `PUBLISH DEMO ${id}`) return false;
    record.reason = str('Reviewer explicitly approved publication of a simulated, expired display-only sample.');
  } else {
    const reason = (await input.question('Independent review reason (20-500 characters, Enter to cancel): ')).trim();
    if (!reason) return false;
    if (reason.length < 20 || reason.length > 500) throw new Error('Invalid review reason.');
    const sourceUrl = (await input.question('HTTPS source confirming the actual incident: ')).trim();
    let source;
    try { source = new URL(sourceUrl); } catch { throw new Error('Invalid source URL.'); }
    if (source.protocol !== 'https:' || source.username || source.password || source.hostname.length < 4
        || sourceUrl.length > 2000) throw new Error('Invalid source URL.');
    const approval = await input.question(`I verified a real incident. Type PUBLISH ${id} to confirm: `);
    if (approval !== `PUBLISH ${id}`) return false;
    record.reason = str(reason);
    record.sourceUrl = str(sourceUrl);
  }
  const { transaction } = (await client.post(`${base}:beginTransaction`, {}, privacy)).body;
  let committed = false;
  try {
    const documents = [reportPath.slice(1), zonePath.slice(1)];
    const response = await client.post(`${base}:batchGet`, { documents, transaction }, privacy);
    const snapshots = response.body.map(item => item.found);
    const [fresh, freshZone] = documents.map(name => snapshots.find(doc => doc?.name === name));
    if (!fresh || !freshZone) throw new Error('Source report or zone no longer exists.');
    const summary = publicFields(fresh, id, Date.now(), demo);
    if (fresh.updateTime !== original.updateTime || freshZone.updateTime !== zone.updateTime) {
      throw new Error('The report or zone changed. Run a new review.');
    }
    const writes = [
      createWrite('public_reports', id, summary, 'publishedAt'),
      createWrite('report_publication_reviews', id, record, 'reviewedAt')
    ];
    await client.post(`${base}:commit`, { writes, transaction }, privacy);
    committed = true;
    return true;
  } finally {
    if (!committed) await client.post(`${base}:rollback`, { transaction }, privacy).catch(() => {});
  }
}

async function main() {
  const demo = process.argv[2] === '--demo';
  const { requireAuth } = require(cli + '/requireAuth');
  const { getGlobalDefaultAccount } = require(cli + '/auth');
  const { Client } = require(cli + '/apiv2');
  const account = getGlobalDefaultAccount();
  if (!account) throw new Error('Sign in to Firebase CLI with an authorized reviewer account first.');
  const input = createInterface({ input: stdin, output: stdout });
  try {
    console.log(`Manual incident review in ${project}. The signed-in Firebase CLI account needs Firestore IAM access.`);
    const id = (await input.question('Report ID: ')).trim();
    if (!safeId.test(id)) throw new Error('Invalid report ID.');
    delete process.env.FIREBASE_TOKEN;
    if (!await requireAuth({ project, ...account }, true)) {
      throw new Error('No authenticated Firebase CLI reviewer is available.');
    }
    const client = new Client({ urlPrefix: 'https://firestore.googleapis.com', apiVersion: 'v1' });
    if (await review(client, input, id, demo)) console.log('Published. Open Reports > Public in the existing APK.');
    else console.log('Review cancelled. No publication requested.');
  } finally {
    input.close();
  }
}

module.exports = { publicFields, createWrite, review };
if (require.main === module) {
  main().catch(error => {
    const status = error.status || error.context?.response?.statusCode;
    console.error(status ? `Firestore request failed (HTTP ${status}). Check IAM or existing publication before retrying.` : error.message);
    process.exitCode = 1;
  });
}
