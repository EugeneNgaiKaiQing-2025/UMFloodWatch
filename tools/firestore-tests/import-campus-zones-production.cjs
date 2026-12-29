#!/usr/bin/env node
"use strict";

// Production-only, create-only importer for the reviewed campus-zone seed.
// Default mode is read-only. Do not run --apply until the user explicitly approves.
// It writes only campus_zones documents and uses Firestore exists=false preconditions.

const fs = require("node:fs");
const path = require("node:path");
const TARGET_PROJECT = "umfloodwatch-5b713";
const COLLECTION = "campus_zones";
const EXPECTED_ZONE_COUNT = 18;
const DATABASE = "(default)";
const API_ROOT = `https://firestore.googleapis.com/v1/projects/${TARGET_PROJECT}/databases/${DATABASE}/documents`;
const args = process.argv.slice(2);

function argumentValue(name) {
  const index = args.indexOf(name);
  return index < 0 ? null : args[index + 1] ?? null;
}

function assertSafeInvocation() {
  if (argumentValue("--project") !== TARGET_PROJECT) {
    throw new Error(`Pass --project ${TARGET_PROJECT}. No other target is accepted.`);
  }
  if (process.env.FIRESTORE_EMULATOR_HOST || process.env.FIREBASE_AUTH_EMULATOR_HOST) {
    throw new Error("Refusing to run while Firebase Emulator host variables are set. Use a fresh terminal for the production dry-run.");
  }
  if (args.includes("--apply") && argumentValue("--confirm-project") !== TARGET_PROJECT) {
    throw new Error(`Apply requires --confirm-project ${TARGET_PROJECT}.`);
  }
  const allowed = new Set(["--project", "--apply", "--confirm-project"]);
  for (let index = 0; index < args.length; index += 1) {
    if (args[index].startsWith("--") && !allowed.has(args[index])) {
      throw new Error(`Unsupported option ${args[index]}.`);
    }
    if (["--project", "--confirm-project"].includes(args[index])) index += 1;
  }
}

function firestoreValue(value) {
  if (value === null) return { nullValue: "NULL_VALUE" };
  if (typeof value === "string") return { stringValue: value };
  if (typeof value === "boolean") return { booleanValue: value };
  throw new Error(`Unsupported dataset value type: ${typeof value}`);
}

function loadAndValidateDataset() {
  const datasetPath = path.resolve(__dirname, "../../app/src/main/assets/um_campus_zones_review.json");
  const dataset = JSON.parse(fs.readFileSync(datasetPath, "utf8"));
  const zones = dataset.campusZones;
  if (!Array.isArray(zones) || zones.length !== EXPECTED_ZONE_COUNT) {
    throw new Error(`Expected exactly ${EXPECTED_ZONE_COUNT} reviewed campus zones.`);
  }
  const ids = new Set();
  for (const zone of zones) {
    if (!/^[A-Za-z0-9_-]{1,128}$/.test(zone.id) || ids.has(zone.id)) {
      throw new Error("Dataset contains an invalid or duplicate zone ID.");
    }
    ids.add(zone.id);
    if (typeof zone.name !== "string" || !["GATE", "FACULTY", "COLLEGE", "ROAD"].includes(zone.zoneType)) {
      throw new Error(`Invalid name or zoneType for ${zone.id}.`);
    }
    if (!Number.isFinite(zone.latitude) || zone.latitude < -90 || zone.latitude > 90
        || !Number.isFinite(zone.longitude) || zone.longitude < -180 || zone.longitude > 180) {
      throw new Error(`Invalid coordinates for ${zone.id}.`);
    }
  }
  return { dataset, zones };
}

async function getAccessToken() {
  const auth = require("firebase-tools/lib/auth.js");
  const scopes = require("firebase-tools/lib/scopes.js");
  const account = auth.getGlobalDefaultAccount();
  if (!account?.tokens?.refresh_token) {
    throw new Error("No authorized Firebase CLI account is available. Run firebase login first.");
  }
  const tokens = await auth.getAccessToken(account.tokens.refresh_token, [scopes.CLOUD_PLATFORM]);
  if (!tokens?.access_token) throw new Error("Firebase CLI could not obtain an access token.");
  return tokens.access_token;
}

async function firestoreRequest(token, url, options = {}) {
  const response = await fetch(url, {
    ...options,
    headers: {
      Authorization: `Bearer ${token}`,
      ...(options.headers ?? {})
    },
    signal: AbortSignal.timeout(30000)
  });
  if (!response.ok) {
    throw new Error(`Firestore REST request failed with HTTP ${response.status}. No response body or credential was logged.`);
  }
  return response.status === 204 ? null : response.json();
}

async function listCampusZones(token) {
  const documents = [];
  let pageToken = "";
  do {
    const url = new URL(`${API_ROOT}/${COLLECTION}`);
    url.searchParams.set("pageSize", "100");
    if (pageToken) url.searchParams.set("pageToken", pageToken);
    const page = await firestoreRequest(token, url);
    documents.push(...(page.documents ?? []));
    pageToken = page.nextPageToken ?? "";
  } while (pageToken);
  return documents;
}

function zoneFields(zone, importTime) {
  return {
    name: firestoreValue(zone.name),
    zoneType: firestoreValue(zone.zoneType),
    location: { geoPointValue: { latitude: zone.latitude, longitude: zone.longitude } },
    pedestrianStatus: firestoreValue("UNKNOWN"),
    vehicleStatus: firestoreValue("UNKNOWN"),
    // The reviewed seed's false value means no verified hotspot flag is available.
    // It is not evidence that flooding never occurred or that the location is safe.
    isFloodProne: firestoreValue(false),
    latestReportId: firestoreValue(null),
    updatedAt: { timestampValue: importTime },
    expiresAt: firestoreValue(null)
  };
}

async function main() {
  assertSafeInvocation();
  const { zones } = loadAndValidateDataset();
  const token = await getAccessToken();
  const before = await listCampusZones(token);
  const beforeIds = new Set(before.map(document => document.name.split("/").pop()));
  const missing = zones.filter(zone => !beforeIds.has(zone.id));
  const existing = zones.filter(zone => beforeIds.has(zone.id));

  console.log(`Target project: ${TARGET_PROJECT}`);
  console.log(`Collection: ${COLLECTION}`);
  console.log(`Current production documents: ${before.length}`);
  console.log(`Dataset zones: ${zones.length}`);
  console.log(`Existing IDs preserved without changes: ${existing.length}`);
  console.log(`Missing IDs planned for create-only import: ${missing.length}`);
  for (const zone of missing) console.log(`CREATE_ONLY ${zone.id} | ${zone.name}`);
  for (const zone of existing) console.log(`SKIP_EXISTING ${zone.id}`);

  if (!args.includes("--apply")) {
    console.log("Dry run only. No production documents were written.");
    console.log(`Approval is required before running with --apply --confirm-project ${TARGET_PROJECT}.`);
    return;
  }

  if (missing.length === 0) {
    console.log("No missing zone IDs. Nothing to create.");
    return;
  }

  const importTime = new Date().toISOString();
  const writes = missing.map(zone => ({
    update: {
      name: `projects/${TARGET_PROJECT}/databases/${DATABASE}/documents/${COLLECTION}/${zone.id}`,
      fields: zoneFields(zone, importTime)
    },
    currentDocument: { exists: false }
  }));
  await firestoreRequest(token, `${API_ROOT}:commit`, {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({ writes })
  });

  const after = await listCampusZones(token);
  const afterById = new Map(after.map(document => [document.name.split("/").pop(), document]));
  for (const zone of missing) {
    const document = afterById.get(zone.id);
    if (!document
        || document.fields?.pedestrianStatus?.stringValue !== "UNKNOWN"
        || document.fields?.vehicleStatus?.stringValue !== "UNKNOWN"
        || document.fields?.name?.stringValue !== zone.name) {
      throw new Error(`Post-write verification failed for ${zone.id}.`);
    }
  }
  console.log(`Create-only import and read-back verification succeeded for ${missing.length} new campus zones.`);
  console.log(`Production campus_zones count after import: ${after.length}`);
}

main().catch(error => {
  console.error(error.message);
  process.exitCode = 1;
});
