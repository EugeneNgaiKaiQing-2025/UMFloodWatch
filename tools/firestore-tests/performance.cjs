const { performance } = require('node:perf_hooks');
const projectId = 'umfloodwatch-5b713';
const base = `http://127.0.0.1:8080/v1/projects/${projectId}/databases/(default)/documents`;

async function seed(path, fields) {
  const response = await fetch(`${base}/${path}`, {
    method: 'PATCH', headers: { Authorization: 'Bearer owner', 'Content-Type': 'application/json' },
    body: JSON.stringify({ fields })
  });
  if (!response.ok) throw new Error(`Emulator seed failed for ${path} with ${response.status}`);
}

async function runConcurrentReads(name, path) {
  const url = `${base}/${path}?pageSize=200`;
  const warmup = await fetch(url, { headers: { Authorization: 'Bearer owner' } });
  if (!warmup.ok) throw new Error(`Warmup failed for ${name} with ${warmup.status}`);
  const samples = await Promise.all(Array.from({ length: 100 }, async () => {
    const start = performance.now();
    try {
      const response = await fetch(url, { headers: { Authorization: 'Bearer owner' }, signal: AbortSignal.timeout(15000) });
      await response.arrayBuffer();
      return { ms: performance.now() - start, ok: response.ok };
    } catch (error) { return { ms: performance.now() - start, ok: false }; }
  }));
  const latencies = samples.map(sample => sample.ms).sort((a, b) => a - b);
  const percentile = value => latencies[Math.min(latencies.length - 1, Math.ceil(value * latencies.length) - 1)];
  const failures = samples.filter(sample => !sample.ok).length;
  const result = { name, requests: samples.length, p50Ms: Math.round(percentile(0.50)),
    p95Ms: Math.round(percentile(0.95)), maxMs: Math.round(latencies[latencies.length - 1]),
    errors: failures, errorRatePercent: Number((failures / samples.length * 100).toFixed(1)) };
  console.log(JSON.stringify(result));
  return result;
}

(async () => {
  const zoneId = `nfr-zone-${Date.now()}`;
  const alertId = `nfr-alert-${Date.now()}`;
  try {
    await seed(`campus_zones/${zoneId}`, {
      name: { stringValue: 'Synthetic performance zone' }, zoneType: { stringValue: 'GATE' },
      location: { geoPointValue: { latitude: 3.12, longitude: 101.65 } },
      pedestrianStatus: { stringValue: 'UNKNOWN' }, vehicleStatus: { stringValue: 'UNKNOWN' },
      updatedAt: { timestampValue: new Date().toISOString() }
    });
    await seed(`alerts/${alertId}`, {
      title: { stringValue: 'Synthetic performance alert' }, message: { stringValue: 'Local load fixture only' },
      isActive: { booleanValue: true }, severity: { stringValue: 'LOW' },
      createdAt: { timestampValue: new Date().toISOString() }
    });
    const start = performance.now();
    const results = await Promise.all([
      runConcurrentReads('campus_zones', 'campus_zones'),
      runConcurrentReads('alerts', 'alerts')
    ]);
    const totalMs = Math.round(performance.now() - start);
    const failed = results.reduce((sum, result) => sum + result.errors, 0);
    console.log(JSON.stringify({ simultaneousUsers: 100, endpointRequests: 200, totalMs, totalErrors: failed,
      scope: 'Local Firestore Emulator REST reads with emulator owner token. Firestore rules, app networking, Android rendering and production contention are not measured.' }));
    if (failed) process.exitCode = 1;
  } finally {
    await fetch(`${base}/campus_zones/${zoneId}`, { method: 'DELETE', headers: { Authorization: 'Bearer owner' } });
    await fetch(`${base}/alerts/${alertId}`, { method: 'DELETE', headers: { Authorization: 'Bearer owner' } });
  }
})().catch(error => { console.error(error.stack || error.message); process.exitCode = 1; });