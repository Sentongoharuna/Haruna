"""Authenticated, in-memory signalling relay for app-owned calls.

Deploy behind TLS. A trusted identity service issues short-lived HMAC tokens;
the relay deliberately offers no anonymous account or token-mint endpoint.
This is not a media server, TURN relay or durable messaging service.
"""

import asyncio
import base64
import hashlib
import hmac
import json
import os
import time
from collections import defaultdict
from fastapi import FastAPI, WebSocket, WebSocketDisconnect, Header, HTTPException

app = FastAPI(title="DU App Calls signalling")
peers: dict[str, dict[str, WebSocket]] = defaultdict(dict)
lock = asyncio.Lock()
EVENTS = {"offer", "answer", "ice", "hangup", "text", "handoff_request", "handoff_ready", "consent"}
MAX_EVENT_BYTES = 16_384


def verify_token(token: str) -> dict:
    secret = os.environ.get("DU_CALL_TOKEN_SECRET", "")
    if len(secret) < 32:
        raise ValueError("Server secret not configured")
    payload64, signature64 = token.split(".", 1)
    expected = hmac.new(secret.encode(), payload64.encode(), hashlib.sha256).digest()
    signature = base64.urlsafe_b64decode(signature64 + "=" * (-len(signature64) % 4))
    if not hmac.compare_digest(expected, signature):
        raise ValueError("Invalid signature")
    payload = json.loads(base64.urlsafe_b64decode(payload64 + "=" * (-len(payload64) % 4)))
    if not all(isinstance(payload.get(key), str) and payload[key] for key in ("call", "user", "device")):
        raise ValueError("Missing identity")
    if not isinstance(payload.get("exp"), (int, float)) or not time.time() < payload["exp"] <= time.time() + 3600:
        raise ValueError("Expired or overlong token")
    return payload


@app.get("/health")
def health():
    return {"service": "signalling", "ready": len(os.environ.get("DU_CALL_TOKEN_SECRET", "")) >= 32}


@app.get("/v1/turn")
def turn_credentials(authorization: str = Header(default="")):
    """Issue per-call, five-minute coturn REST credentials to an authenticated device."""
    try:
        if not authorization.startswith("Bearer "):
            raise ValueError("Missing token")
        identity = verify_token(authorization[7:])
        secret = os.environ["DU_TURN_SHARED_SECRET"]
        host = os.environ["DU_TURN_HOST"]
        if len(secret) < 32 or not host or ":" in host or "/" in host:
            raise ValueError("TURN unavailable")
    except (ValueError, KeyError, TypeError):
        raise HTTPException(status_code=403, detail="TURN credentials unavailable")
    username = f"{int(time.time()) + 300}:{identity['user']}"
    password = base64.b64encode(hmac.new(secret.encode(), username.encode(), hashlib.sha1).digest()).decode()
    return {"urls": [f"turn:{host}:3478?transport=udp", f"turn:{host}:3478?transport=tcp"],
            "username": username, "credential": password, "ttl_seconds": 300}


@app.websocket("/v1/call")
async def call_socket(socket: WebSocket):
    # Use the Authorization header; never place a bearer token in a URL or logs.
    auth = socket.headers.get("authorization", "")
    try:
        if not auth.startswith("Bearer "):
            raise ValueError("No bearer token")
        identity = verify_token(auth[7:])
    except (ValueError, TypeError, KeyError, json.JSONDecodeError):
        await socket.close(code=1008)
        return
    call_id, user_id, device_id = (identity[key] for key in ("call", "user", "device"))
    peer_id = user_id + ":" + device_id
    async with lock:
        room = peers[call_id]
        if peer_id in room or len(room) >= 4:
            await socket.close(code=1008)
            return
        await socket.accept()
        room[peer_id] = socket
    try:
        while True:
            incoming = await socket.receive_text()
            if len(incoming.encode()) > MAX_EVENT_BYTES:
                await socket.close(code=1009)
                break
            try:
                event = json.loads(incoming)
                if not isinstance(event, dict) or event.get("type") not in EVENTS:
                    continue
                # The relay supplies the sender; clients cannot impersonate another peer.
                event.pop("from", None)
                event["from"] = peer_id
                event["time"] = int(time.time() * 1000)
                encoded = json.dumps(event, separators=(",", ":"))
            except (ValueError, TypeError):
                continue
            async with lock:
                recipients = [peer for key, peer in peers.get(call_id, {}).items() if key != peer_id]
            for recipient in recipients:
                try:
                    await recipient.send_text(encoded)
                except (RuntimeError, WebSocketDisconnect):
                    pass
    except WebSocketDisconnect:
        pass
    finally:
        async with lock:
            room = peers.get(call_id)
            if room and room.get(peer_id) is socket:
                del room[peer_id]
                if not room:
                    del peers[call_id]
