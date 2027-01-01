const { createInterface } = require('node:readline/promises');
const { join } = require('node:path');
const { communityStatusForVotes } = require('../local-services/community-policy.cjs');

const privacy = { skipLog: { body: true, resBody: true } };
const readString = (doc, key) => doc?.fields?.[key]?.stringValue;
const limit = 100;

async function tally(client, lookupAccounts, base, id, confirm) {
  if (!/^[A-Za-z0-9_-]{1,128}$/.test(id)) throw new Error('Invalid report ID.');
  const source = `${base}/flood_reports/${id}`;
  const target = `${base}/public_reports/${id}`;
  const documents = [source.slice(1), target.slice(1)];
  const { transaction } = (await client.post(`${base}:beginTransaction`, {}, privacy)).body;
  let committed = false;
  try {
    const { body: snapshots } = await client.post(`${base}:batchGet`, { documents, transaction }, privacy);
    const [report, projection] = documents.map(name => snapshots.find(row => row.found?.name === name)?.found);
    const owner = readString(report, 'userId');
    const age = Date.now() - Date.parse(projection?.fields?.publishedAt?.timestampValue
      ?? projection?.fields?.createdAt?.timestampValue ?? report?.fields?.createdAt?.timestampValue);
    if (!owner || !projection?.updateTime || !Number.isFinite(age) || age < 0 || age >= 72 * 60 * 60 * 1000
        || readString(report, 'status') !== 'ACTIVE' || readString(projection, 'status') !== 'ACTIVE'
        || readString(projection, 'publicationStatus') !== 'PUBLISHED'
        || readString(projection, 'publicationMode') !== 'MANUAL_REVIEW'
        || report.fields?.isSyntheticDemo?.booleanValue || projection.fields?.isSyntheticDemo?.booleanValue) {
      throw new Error('Select a current, active incident already published through real manual review.');
    }

    const { body: rows } = await client.post(`${source}:runQuery`, {
      transaction, structuredQuery: { from: [{ collectionId: 'votes' }], limit: limit + 1 }
    }, privacy);
    const votes = rows.flatMap(row => row.document ? [row.document] : []);
    if (votes.length > limit) throw new Error(`More than ${limit} votes. No tally was applied.`);

    const byUid = new Map();
    for (const vote of votes) {
      const uid = vote.name.split('/').pop();
      const type = readString(vote, 'voteType');
      if (uid !== owner && ['CONFIRM', 'CLEARED'].includes(type) && vote.fields?.createdAt?.timestampValue) {
        byUid.set(uid, type);
      }
    }
    const accounts = byUid.size ? await lookupAccounts([...byUid.keys()]) : [];
    let confirmCount = 0;
    let clearedCount = 0;
    for (const account of accounts) {
      const type = byUid.get(account.localId);
      if (!account.emailVerified || account.disabled
          || !/^[^@\s]+@(?:siswa\.um\.edu\.my|um\.edu\.my)$/i.test(account.email || '')
          || !account.providerUserInfo?.some(provider => provider.providerId === 'password')) continue;
      byUid.delete(account.localId);
      if (type === 'CONFIRM') confirmCount++;
      if (type === 'CLEARED') clearedCount++;
    }

    const communityStatus = communityStatusForVotes(confirmCount, clearedCount);
    if (!await confirm({ confirmCount, clearedCount, communityStatus })) return false;
    const fields = {
      confirmCount: { integerValue: String(confirmCount) }, clearedCount: { integerValue: String(clearedCount) },
      communityStatus: { stringValue: communityStatus }
    };
    await client.post(`${base}:commit`, { transaction, writes: [{
      update: { name: target.slice(1), fields },
      updateMask: { fieldPaths: Object.keys(fields) },
      currentDocument: { updateTime: projection.updateTime },
      updateTransforms: [{ fieldPath: 'votesUpdatedAt', setToServerValue: 'REQUEST_TIME' }]
    }] }, privacy);
    committed = true;
    return true;
  } finally {
    if (!committed) await client.post(`${base}:rollback`, { transaction }, privacy).catch(() => {});
  }
}

async function main() {
  const [id, option, ...extra] = process.argv.slice(2);
  if (!id || (option && option !== '--apply') || extra.length) {
    throw new Error('Usage: node Tally-Votes.cjs REPORT_ID [--apply]');
  }
  const project = process.env.UMFLOODWATCH_FIREBASE_PROJECT;
  if (!/^[a-z][a-z0-9-]{4,28}[a-z0-9]$/.test(project || '')) throw new Error('Set the approved Firebase project ID.');
  const cli = join(__dirname, '../firestore-tests/node_modules/firebase-tools/lib');
  const { requireAuth } = require(cli + '/requireAuth');
  const { getGlobalDefaultAccount } = require(cli + '/auth');
  const { Client } = require(cli + '/apiv2');
  const account = getGlobalDefaultAccount();
  delete process.env.FIREBASE_TOKEN;
  if (!account || !await requireAuth({ project, ...account }, true)) {
    throw new Error('Sign in with an authorized Firebase CLI reviewer account first.');
  }
  const client = new Client({ urlPrefix: 'https://firestore.googleapis.com', apiVersion: 'v1' });
  const auth = new Client({ urlPrefix: 'https://identitytoolkit.googleapis.com', apiVersion: 'v1' });
  const lookup = async localId => (await auth.post(`/projects/${project}/accounts:lookup`, { localId }, privacy)).body.users || [];
  const base = `/projects/${project}/databases/(default)/documents`;
  let preview;
  await tally(client, lookup, base, id, async result => {
    preview = JSON.stringify(result);
    console.log(preview);
    return false;
  });
  let approved = false;
  if (option === '--apply') {
    const input = createInterface({ input: process.stdin, output: process.stdout });
    try {
      approved = await input.question(`Type TALLY ${id} within 30 seconds to apply: `, {
        signal: AbortSignal.timeout(30000)
      }) === `TALLY ${id}`;
    } finally {
      input.close();
    }
  }
  const applied = approved && await tally(client, lookup, base, id, async result => {
    if (JSON.stringify(result) !== preview) throw new Error('The vote tally changed. Review a fresh preview.');
    return true;
  });
  console.log(applied ? 'Tally applied to the existing public incident.' : 'No changes applied.');
}

module.exports = { tally };
if (require.main === module) {
  main().catch(error => {
    console.error(error.status ? `Firebase request failed (HTTP ${error.status}). Check reviewer IAM and project.` : error.message);
    process.exitCode = 1;
  });
}
