const { test } = require("node:test");
const assert = require("node:assert/strict");
const fs = require("node:fs/promises");
const os = require("node:os");
const path = require("node:path");
const { sanitizeJpeg } = require("./image-safety.cjs");
const { apiSignature, createImageStorage, deliveryUrl } = require("./image-storage.cjs");

function metadataJpeg() {
  return Buffer.from([
    0xff,0xd8,
    0xff,0xe1,0x00,0x08,0x45,0x78,0x69,0x66,0x00,0x00,
    0xff,0xfe,0x00,0x05,0x50,0x49,0x49,
    0xff,0xe0,0x00,0x04,0x4a,0x46,
    0xff,0xda,0x00,0x06,0x01,0x01,0x00,0x00,0x23,0x45,0xff,0xd9
  ]);
}

test("JPEG sanitizer strips EXIF and comment segments while retaining scan data", () => {
  const cleaned = sanitizeJpeg(metadataJpeg());
  assert.equal(cleaned[0], 0xff);
  assert.equal(cleaned[1], 0xd8);
  assert.equal(cleaned[cleaned.length - 2], 0xff);
  assert.equal(cleaned[cleaned.length - 1], 0xd9);
  assert.equal(cleaned.includes(Buffer.from("Exif")), false);
  assert.equal(cleaned.includes(Buffer.from("PII")), false);
  assert.equal(cleaned.includes(Buffer.from("JF")), true);
  assert.throws(() => sanitizeJpeg(Buffer.from([0xff, 0xd8, 0x00, 0x00])), /invalid_jpeg/);
});

test("local storage keeps photos under owner-scoped private paths and supports cleanup", async () => {
  const root = await fs.mkdtemp(path.join(os.tmpdir(), "umfw-storage-"));
  try {
    const storage = createImageStorage({ env: { FLOODWATCH_STORAGE_DRIVER: "local" }, storageRoot: root });
    const bytes = sanitizeJpeg(metadataJpeg());
    const asset = await storage.save("owner_1", "report_1", bytes);
    assert.equal(asset.provider, "local");
    assert.deepEqual(await storage.load(asset), bytes);
    await storage.remove(asset);
    await assert.rejects(storage.load(asset), /ENOENT/);
  } finally {
    await fs.rm(root, { recursive: true, force: true });
  }
});

test("Cloudinary private upload is signed server-side and delivery uses an authenticated URL", async () => {
  const secret = "test-only-secret-value";
  const image = sanitizeJpeg(metadataJpeg());
  const calls = [];
  const fakeFetch = async (url, options = {}) => {
    calls.push({ url: String(url), options });
    if (String(url).includes("/image/upload")) {
      return new Response(JSON.stringify({ public_id: "umfloodwatch/reports/owner_1/report_1", version: 42, format: "jpg" }),
        { status: 200, headers: { "content-type": "application/json" } });
    }
    return new Response(image, { status: 200, headers: { "content-type": "image/jpeg", "content-length": String(image.length) } });
  };
  const env = { FLOODWATCH_STORAGE_DRIVER: "cloudinary", CLOUDINARY_CLOUD_NAME: "umfw-test",
    CLOUDINARY_API_KEY: "test-api-key", CLOUDINARY_API_SECRET: secret };
  const storage = createImageStorage({ env, fetchImpl: fakeFetch });
  const asset = await storage.save("owner_1", "report_1", image);
  assert.equal(asset.provider, "cloudinary");
  assert.equal(asset.version, 42);
  const form = calls[0].options.body;
  assert.equal(form.get("type"), "authenticated");
  assert.equal(form.get("overwrite"), "false");
  assert.equal(form.get("api_key"), "test-api-key");
  assert.equal(form.has("api_secret"), false);
  const expected = apiSignature({ overwrite: "false", public_id: asset.publicId,
    timestamp: form.get("timestamp"), type: "authenticated" }, secret);
  assert.equal(form.get("signature"), expected);
  assert.deepEqual(await storage.load(asset), image);
  const url = calls[1].url;
  assert.match(url, /\/image\/authenticated\/s--[A-Za-z0-9_-]{8}--\/v42\//);
  assert.equal(url.includes(secret), false);
  assert.equal(deliveryUrl({ cloudName: "umfw-test", apiSecret: secret }, asset), url);
});

test("Cloudinary mode refuses incomplete secrets and unsafe identifiers", () => {
  assert.throws(() => createImageStorage({ env: { FLOODWATCH_STORAGE_DRIVER: "cloudinary" } }), /cloudinary_configuration_incomplete/);
  const storage = createImageStorage({ env: { FLOODWATCH_STORAGE_DRIVER: "local" }, storageRoot: os.tmpdir() });
  assert.rejects(storage.save("../owner", "report_1", Buffer.from("x")), /invalid_asset_owner/);
});