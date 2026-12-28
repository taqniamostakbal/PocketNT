import contextlib
import io
import unittest

from nttrace import analyze


class TraceTest(unittest.TestCase):
    def run_log(self, lines, **options):
        out, err = io.StringIO(), io.StringIO()
        with contextlib.redirect_stdout(out), contextlib.redirect_stderr(err):
            result = analyze(lines.splitlines(), **options)
        return result, out.getvalue(), err.getvalue()

    def test_nested_and_interleaved(self):
        log = """[child] 10.125 [nt1] 1 2 1 0001 NtOuter enter
[nt1] 3 2 1 0001 NtOuter enter
[nt1] 1 2 2 0002 NtInner enter
[nt1] 1 2 2 0002 NtInner replaced
[nt1] 1 2 1 0001 NtOuter return 00000000"""
        result, out, err = self.run_log(log)
        self.assertEqual((result, err), (0, ""))
        self.assertIn("open 3:2 #1 NtOuter", out)
        self.assertEqual(out.count("open "), 1)
        _, out, _ = self.run_log(log, thread="1:2", replay=True)
        self.assertEqual([line.split()[2] for line in out.splitlines()], ["#1", "#2", "#2", "#1"])
        self.assertIn("replaced", out)

    def test_errors_without_entries(self):
        log = """[nt1] 1 2 1 0001 ? missing c0000002
[nt1] 1 2 2 0002 NtProbe return c0000002
[nt1] 1 2 3 0002 NtProbe return c0000002
[nt1] 1 2 4 0003 NtWarn return 80000005"""
        _, out, _ = self.run_log(log)
        self.assertIn("1 ? 0x0001 missing 0xc0000002 STATUS_NOT_IMPLEMENTED", out)
        self.assertIn("2 NtProbe 0x0002 return", out)
        self.assertNotIn("NtWarn", out)

    def test_incomplete(self):
        result, _, err = self.run_log("[nt1] 1 2\n[log] detail limit reached")
        self.assertEqual(result, 1)
        self.assertIn("capped=True, malformed=1", err)


if __name__ == "__main__":
    unittest.main()
