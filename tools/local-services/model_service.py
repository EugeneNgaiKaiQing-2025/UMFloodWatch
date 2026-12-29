from __future__ import annotations

import io
import json
import os
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from typing import Any

import torch
from PIL import Image, UnidentifiedImageError
from transformers import AutoImageProcessor, SiglipForImageClassification

MODEL_ID = "prithivMLmods/Flood-Image-Detection"
MODEL_REVISION = "1fb5408"
HOST = "127.0.0.1"
PORT = int(os.environ.get("FLOODWATCH_MODEL_PORT", "8788"))
MAX_IMAGE_BYTES = 2 * 1024 * 1024

print(f"Loading {MODEL_ID}@{MODEL_REVISION} on CPU. The image model is downloaded to the local Hugging Face cache.", flush=True)
processor = AutoImageProcessor.from_pretrained(MODEL_ID, revision=MODEL_REVISION)
model = SiglipForImageClassification.from_pretrained(MODEL_ID, revision=MODEL_REVISION)
model.eval()


def classify(payload: bytes) -> dict[str, Any]:
    if not payload or len(payload) > MAX_IMAGE_BYTES:
        raise ValueError("Image size is outside the development limit")
    try:
        with Image.open(io.BytesIO(payload)) as opened:
            if opened.width * opened.height > 16_000_000:
                raise ValueError("Image dimensions exceed the processing limit")
            image = opened.convert("RGB")
    except (UnidentifiedImageError, OSError) as error:
        raise ValueError("Unsupported image content") from error
    inputs = processor(images=image, return_tensors="pt")
    with torch.inference_mode():
        logits = model(**inputs).logits
        probabilities = torch.softmax(logits, dim=1)[0]
    labels = model.config.id2label
    index = int(torch.argmax(probabilities).item())
    label = str(labels.get(index, labels.get(str(index), "")))
    confidence = float(probabilities[index].item())
    if label not in ("Flooded Scene", "Non Flooded"):
        raise RuntimeError("The configured model label map is not recognized")
    return {"label": label, "confidence": confidence, "model": MODEL_ID, "revision": MODEL_REVISION}


class Handler(BaseHTTPRequestHandler):
    def send_json(self, status: int, body: dict[str, Any]) -> None:
        encoded = json.dumps(body, separators=(",", ":")).encode("utf-8")
        self.send_response(status)
        self.send_header("Content-Type", "application/json; charset=utf-8")
        self.send_header("Content-Length", str(len(encoded)))
        self.send_header("Cache-Control", "no-store")
        self.end_headers()
        self.wfile.write(encoded)

    def do_GET(self) -> None:
        if self.path == "/health":
            self.send_json(200, {"ready": True, "model": MODEL_ID, "revision": MODEL_REVISION})
        else:
            self.send_json(404, {"error": "not_found"})

    def do_POST(self) -> None:
        if self.path != "/assess":
            self.send_json(404, {"error": "not_found"})
            return
        try:
            size = int(self.headers.get("Content-Length", "0"))
            if size <= 0 or size > MAX_IMAGE_BYTES:
                self.send_json(413, {"error": "image_size_rejected"})
                return
            self.send_json(200, classify(self.rfile.read(size)))
        except (ValueError, RuntimeError) as error:
            self.send_json(422, {"error": str(error)})
        except Exception:
            self.send_json(500, {"error": "analysis_failed"})

    def log_message(self, fmt: str, *args: Any) -> None:
        print("model-service " + fmt % args, flush=True)


if __name__ == "__main__":
    server = ThreadingHTTPServer((HOST, PORT), Handler)
    print(f"Local flood-image model listening only on {HOST}:{PORT}", flush=True)
    server.serve_forever()
