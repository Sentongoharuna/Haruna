import tempfile
import time
import unittest
from pathlib import Path

import readiness


class GatewayTest(unittest.TestCase):
    def status(self, age=0, status=403, forwarding="1", port="51820"):
        def run(*args):
            if args[0] == "systemctl":
                return "active"
            if args[-1] == "listen-port":
                return port
            return "hidden 0\nprivate " + str(int(time.time()) - age)
        with tempfile.TemporaryDirectory() as tmp:
            flag = Path(tmp) / "forward"
            flag.write_text(forwarding)
            return readiness.check(run, lambda: status, flag)

    def test_success_is_redacted(self):
        report = self.status()
        self.assertTrue(all(report.values()))
        self.assertNotIn("private", str(report))

    def test_stale_or_invalid_handshake(self):
        for age in (181, -60):
            self.assertFalse(self.status(age)["recentHandshake"])

    def test_fail_closed(self):
        for code in (200, 404, 503):
            self.assertFalse(self.status(status=code)["workerRequiresAuth"])
        self.assertFalse(self.status(forwarding="0")["ipv4Forward"])
        self.assertFalse(self.status(port="123")["udp51820"])
