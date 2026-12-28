const crypto = require("node:crypto");
const fs = require("node:fs/promises");
const path = require("node:path");

function safeId(value) {
  return typeof value === "string" && /^[A-Za-z0-9_-]{1,128}$/.test(value);
}

function apiSignature(parameters, secret) {
  const serialized = Object.keys(parameters).sort()
    .map(key => `${key}=${parameters[key]}`).join("&");
  return crypto.createHash("sha1").update(serialized + secret).digest("hex");
}

function deliveryUrl(config, asset) {
  if (!Number.isInteger(asset.version) || asset.version < 1
      || !/^[A-Za-z0-9_/-]{1,240}$/.test(asset.publicId)
      || !/^[a-z0-9]{2,6}$/i.test(asset.format)) throw new Error("invalid_asset_reference");
  const versionedPath = `v${asset.version}/${asset.publicId}.${asset.format.toLowerCase()}`;
  const signature = crypto.createHash("sha1")
    .update(versionedPath + config.apiSecret).digest("base64url").slice(0, 8);
  return `https://res.cloudinary.com/${config.cloudName}/image/authenticated/s--${signature}--/${versionedPath}`;
}

async function readBounded(response, maxBytes) {
  const declared = Number(response.headers && response.headers.get("content-length"));
  if (Number.isFinite(declared) && declared > maxBytes) throw new Error("stored_image_too_large");
  const chunks = [];
  let size = 0;
  for await (const chunk of response.body) {
    const part = Buffer.from(chunk);
    size += part.length;
    if (size > maxBytes) throw new Error("stored_image_too_large");
    chunks.push(part);
  }
  return Buffer.concat(chunks);
}

function createImageStorage(options = {}) {
  const env = options.env || process.env;
  const fetchImpl = options.fetchImpl || global.fetch;
  const storageRoot = options.storageRoot || path.join(__dirname, "data", "private_reports");
  const maxBytes = options.maxBytes || 2 * 1024 * 1024;
  const driver = env.FLOODWATCH_STORAGE_DRIVER || "local";
  if (driver === "local") {
    return {
      driver,
      async save(uid, reportId, buffer) {
        if (!safeId(uid) || !safeId(reportId)) throw new Error("invalid_asset_owner");
        const destination = path.join(storageRoot, uid, `${reportId}.jpg`);
        await fs.mkdir(path.dirname(destination), { recursive: true });
        try {
          await fs.writeFile(destination, buffer, { flag: "wx", mode: 0o600 });
        } catch (error) {
          if (error.code !== "EEXIST") throw error;
        }
        return { provider: "local", ownerUid: uid, reportId,
          sha256: crypto.createHash("sha256").update(buffer).digest("hex") };
      },
      async load(asset) {
        if (!safeId(asset.ownerUid) || !safeId(asset.reportId)) throw new Error("invalid_asset_owner");
        const file = path.join(storageRoot, asset.ownerUid, `${asset.reportId}.jpg`);
        const buffer = await fs.readFile(file);
        if (buffer.length > maxBytes) throw new Error("stored_image_too_large");
        return buffer;
      },
      async remove(asset) {
        if (!safeId(asset.ownerUid) || !safeId(asset.reportId)) return;
        await fs.rm(path.join(storageRoot, asset.ownerUid, `${asset.reportId}.jpg`), { force: true });
      }
    };
  }
  if (driver !== "cloudinary") throw new Error("unsupported_storage_driver");
  const config = {
    cloudName: env.CLOUDINARY_CLOUD_NAME || "",
    apiKey: env.CLOUDINARY_API_KEY || "",
    apiSecret: env.CLOUDINARY_API_SECRET || ""
  };
  if (!/^[a-z0-9-]{2,64}$/i.test(config.cloudName)
      || !/^[A-Za-z0-9_-]{4,100}$/.test(config.apiKey)
      || config.apiSecret.length < 8) throw new Error("cloudinary_configuration_incomplete");
  if (typeof fetchImpl !== "function") throw new Error("fetch_unavailable");
  return {
    driver,
    async save(uid, reportId, buffer) {
      if (!safeId(uid) || !safeId(reportId)) throw new Error("invalid_asset_owner");
      if (!Buffer.isBuffer(buffer) || buffer.length < 1 || buffer.length > maxBytes) throw new Error("invalid_asset_size");
      const publicId = `umfloodwatch/reports/${uid}/${reportId}`;
      const parameters = { overwrite: "false", public_id: publicId,
        timestamp: String(Math.floor(Date.now() / 1000)), type: "authenticated" };
      const signature = apiSignature(parameters, config.apiSecret);
      const form = new FormData();
      form.set("file", new Blob([buffer], { type: "image/jpeg" }), `${reportId}.jpg`);
      for (const [key, value] of Object.entries(parameters)) form.set(key, value);
      form.set("api_key", config.apiKey);
      form.set("signature", signature);
      const response = await fetchImpl(`https://api.cloudinary.com/v1_1/${config.cloudName}/image/upload`, {
        method: "POST", body: form, signal: AbortSignal.timeout(30000)
      });
      const result = await response.json().catch(() => ({}));
      if (!response.ok) throw new Error("cloudinary_upload_failed");
      if (result.public_id !== publicId || !Number.isInteger(Number(result.version))
          || !/^[a-z0-9]{2,6}$/i.test(String(result.format || ""))) throw new Error("cloudinary_response_invalid");
      return { provider: "cloudinary", ownerUid: uid, reportId, publicId,
        version: Number(result.version), format: String(result.format).toLowerCase(),
        sha256: crypto.createHash("sha256").update(buffer).digest("hex") };
    },
    async load(asset) {
      if (asset.provider !== "cloudinary" || !safeId(asset.ownerUid) || !safeId(asset.reportId)
          || asset.publicId !== `umfloodwatch/reports/${asset.ownerUid}/${asset.reportId}`) {
        throw new Error("invalid_asset_reference");
      }
      const response = await fetchImpl(deliveryUrl(config, asset), {
        method: "GET", signal: AbortSignal.timeout(20000), redirect: "error"
      });
      if (!response.ok) throw new Error("private_image_unavailable");
      return readBounded(response, maxBytes);
    },
    async remove(asset) {
      if (asset.provider !== "cloudinary" || !safeId(asset.ownerUid) || !safeId(asset.reportId)
          || asset.publicId !== `umfloodwatch/reports/${asset.ownerUid}/${asset.reportId}`) return;
      const parameters = { invalidate: "true", public_id: asset.publicId,
        timestamp: String(Math.floor(Date.now() / 1000)), type: "authenticated" };
      const form = new FormData();
      for (const [key, value] of Object.entries(parameters)) form.set(key, value);
      form.set("api_key", config.apiKey);
      form.set("signature", apiSignature(parameters, config.apiSecret));
      const response = await fetchImpl(`https://api.cloudinary.com/v1_1/${config.cloudName}/image/destroy`, {
        method: "POST", body: form, signal: AbortSignal.timeout(20000)
      });
      if (!response.ok) throw new Error("cloudinary_delete_failed");
    }
  };
}

module.exports = { apiSignature, createImageStorage, deliveryUrl };