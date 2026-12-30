const { Buffer } = require("node:buffer");

const isMetadata = (marker) => (marker >= 0xe0 && marker <= 0xef) || marker === 0xfe;

function sanitizeJpeg(value) {
  const input = Buffer.isBuffer(value) ? value : Buffer.from(value || []);
  if (input.length < 6 || input[0] !== 0xff || input[1] !== 0xd8
      || input[input.length - 2] !== 0xff || input[input.length - 1] !== 0xd9) {
    throw new Error("invalid_jpeg");
  }
  const parts = [input.subarray(0, 2)];
  let offset = 2;
  let hasScan = false;
  while (offset < input.length) {
    const markerStart = offset;
    if (input[offset] !== 0xff) throw new Error("invalid_jpeg_marker");
    while (offset < input.length && input[offset] === 0xff) offset++;
    if (offset >= input.length) throw new Error("truncated_jpeg_marker");
    const marker = input[offset++];
    if (marker === 0x00) throw new Error("invalid_jpeg_marker");
    if (marker === 0xd9) {
      parts.push(input.subarray(markerStart, offset));
      break;
    }
    if (marker === 0xda) {
      if (offset + 2 > input.length) throw new Error("truncated_jpeg_scan");
      const segmentLength = input.readUInt16BE(offset);
      if (segmentLength < 2 || offset + segmentLength > input.length) throw new Error("invalid_jpeg_segment");
      parts.push(input.subarray(markerStart));
      hasScan = true;
      break;
    }
    const standalone = marker === 0xd8 || marker === 0x01 || (marker >= 0xd0 && marker <= 0xd7);
    if (standalone) {
      parts.push(input.subarray(markerStart, offset));
      continue;
    }
    if (offset + 2 > input.length) throw new Error("truncated_jpeg_segment");
    const segmentLength = input.readUInt16BE(offset);
    if (segmentLength < 2 || offset + segmentLength > input.length) throw new Error("invalid_jpeg_segment");
    const end = offset + segmentLength;
    if (!isMetadata(marker)) parts.push(input.subarray(markerStart, end));
    offset = end;
  }
  if (!hasScan) throw new Error("jpeg_scan_missing");
  return Buffer.concat(parts);
}

module.exports = { sanitizeJpeg };
