const [action, reportOrZoneId, ...args] = process.argv.slice(2);
const token = process.env.FLOODWATCH_LOCAL_MODERATOR_TOKEN;
if (!token || token.length < 32) {
  console.error("Set FLOODWATCH_LOCAL_MODERATOR_TOKEN in this terminal before using local moderation.");
  process.exit(2);
}
if (!action || (action !== "expire-stale" && (!reportOrZoneId || !/^[A-Za-z0-9_-]{1,128}$/.test(reportOrZoneId)))) {
  console.error("Usage: node moderate.cjs publish <reportId> <reason> <httpsSourceUrl> | publish-demo <reportId> | resolve <reportId> <reason> <httpsSourceUrl> | zone <zoneId> <pedestrianStatus> <vehicleStatus> <reason> <httpsSourceUrl> [expiryMinutes] | expire-stale");
  process.exit(2);
}
let path;
let body;
if (action === "publish" && args.length === 2) {
  path = `/v1/moderation/reports/${reportOrZoneId}/publish`;
  body = { reason: args[0], sourceUrl: args[1] };
} else if (action === "publish-demo" && args.length === 0) {
  path = `/v1/moderation/reports/${reportOrZoneId}/publish-demo`;
  body = {};
} else if (action === "expire-stale" && args.length === 0) {
  path = "/v1/moderation/expire-stale";
  body = {};
} else if (action === "resolve" && args.length >= 2) {
  path = `/v1/moderation/reports/${reportOrZoneId}/resolve`;
  body = { reason: args[0], sourceUrl: args[1] };
} else if (action === "zone" && args.length >= 4) {
  path = `/v1/moderation/zones/${reportOrZoneId}/status`;
  body = { pedestrianStatus: args[0], vehicleStatus: args[1], reason: args[2], sourceUrl: args[3], expiresInMinutes: Number(args[4] || 60) };
} else {
  console.error("Invalid moderation command. Use one of the documented commands.");
  process.exit(2);
}
fetch(`http://127.0.0.1:${process.env.FLOODWATCH_LOCAL_PORT || 8787}${path}`, {
  method: "POST", headers: { "x-local-moderator-token": token, "content-type": "application/json" },
  body: body ? JSON.stringify(body) : undefined
}).then(async response => {
  const result = await response.json().catch(() => ({}));
  console.log(JSON.stringify({ status: response.status, result }, null, 2));
  if (!response.ok) process.exitCode = 1;
}).catch(error => {
  console.error(`Local moderation request failed: ${error.message}`);
  process.exitCode = 1;
});
