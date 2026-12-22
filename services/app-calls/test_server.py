import base64
import hashlib
import hmac
import json
import os
import time
import unittest

from fastapi.testclient import TestClient
from server import app, verify_token


def token(user, device, call="room-1", secret="s" * 40, expiry=None):
    payload = {"user": user, "device": device, "call": call,
               "exp": expiry or int(time.time()) + 120}
    body = base64.urlsafe_b64encode(json.dumps(payload).encode()).decode().rstrip("=")
    sig = base64.urlsafe_b64encode(hmac.new(secret.encode(), body.encode(), hashlib.sha256).digest()).decode().rstrip("=")
    return body + "." + sig


class SignallingTests(unittest.TestCase):
    def setUp(self):
        os.environ["DU_CALL_TOKEN_SECRET"] = "s" * 40

    def tearDown(self):
        os.environ.pop("DU_CALL_TOKEN_SECRET", None)

    def test_token_rejects_tampering_and_expiry(self):
        good = token("alice", "phone")
        self.assertEqual(verify_token(good)["user"], "alice")
        with self.assertRaises(ValueError):
            verify_token(good[:-2] + "aa")
        with self.assertRaises(ValueError):
            verify_token(token("alice", "phone", expiry=int(time.time()) - 2))

    def test_room_relay_stamps_sender(self):
        with TestClient(app) as client:
            with client.websocket_connect("/v1/call", headers={"Authorization": "Bearer " + token("alice", "phone")}) as first:
                with client.websocket_connect("/v1/call", headers={"Authorization": "Bearer " + token("bob", "watch")}) as second:
                    first.send_json({"type": "text", "body": "hello", "from": "forged"})
                    received = second.receive_json()
                    self.assertEqual(received["body"], "hello")
                    self.assertEqual(received["from"], "alice:phone")
                    self.assertIsInstance(received["time"], int)

    def test_turn_credentials_are_short_lived_and_authenticated(self):
        os.environ["DU_TURN_SHARED_SECRET"] = "t" * 40
        os.environ["DU_TURN_HOST"] = "turn.example.org"
        try:
            with TestClient(app) as client:
                self.assertEqual(client.get("/v1/turn").status_code, 403)
                response = client.get("/v1/turn", headers={"Authorization": "Bearer " + token("alice", "phone")})
                self.assertEqual(response.status_code, 200)
                result = response.json()
                self.assertEqual(result["ttl_seconds"], 300)
                self.assertTrue(result["username"].endswith(":alice"))
                self.assertEqual(len(result["credential"]), 28)
        finally:
            os.environ.pop("DU_TURN_SHARED_SECRET", None)
            os.environ.pop("DU_TURN_HOST", None)


if __name__ == "__main__":
    unittest.main()
