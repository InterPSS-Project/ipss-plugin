import unittest
import json
from pathlib import Path
from tempfile import TemporaryDirectory
from audit_nr_consolidation import collect, compare


def record(outcome="passed", detail="", frames=()):
    return dict(outcome=outcome, exception="AssertionError" if outcome == "failure" else "",
                detail=detail, source_frames=list(frames))


class RegressionIdentityAuditTest(unittest.TestCase):
    def test_module_move_preserves_identity_and_failure_guards(self):
        before = dict(tests={"ipss.plugin.3phase:FeederTest#solve:0": record()})
        identity = "ipss.test.plugin.core:FeederTest#solve:0"
        after = dict(tests={identity: record()})
        self.assertFalse(compare(after, before)["requires_review"])
        self.assertEqual(compare(dict(tests={identity: record("skipped")}), before)["new_skips"], [identity])
        self.assertEqual(compare(dict(tests={identity: record("failure")}), before)["new_failures"], [identity])
        self.assertEqual(compare(dict(tests={}), before)["missing"], [identity])

    def test_relocated_identity_collisions_are_rejected(self):
        with self.assertRaisesRegex(RuntimeError, "Duplicate relocated test identity"):
            compare(dict(tests={"ipss.plugin.3phase:FeederTest#solve:0": record(),
                                "ipss.test.plugin.core:FeederTest#solve:0": record()}), dict(tests={}))

    def test_compatibility_module_can_be_empty_but_executed_modules_are_required(self):
        with TemporaryDirectory() as directory:
            root = Path(directory)
            status = root / "status.json"
            status.write_text(json.dumps(dict(state="completed", exit_code=0)))
            for module in ("ipss.core.test", "ipss.plugin.core", "ipss.test.plugin.core"):
                reports = root / module / "surefire-reports"
                reports.mkdir(parents=True)
                (reports / "TEST-example.xml").write_text(
                    '<testsuite><testcase classname="ExampleTest" name="solve"/></testsuite>')
            self.assertEqual(collect(root, status)["totals"], dict(passed=3))
            legacy = root / "ipss.plugin.3phase" / "surefire-reports"
            legacy.mkdir(parents=True)
            (legacy / "TEST-example.xml").write_text(
                '<testsuite><testcase classname="FeederTest" name="solve"/></testsuite>')
            self.assertEqual(collect(root, status)["totals"], dict(passed=4))
            (root / "ipss.plugin.core/surefire-reports/TEST-example.xml").unlink()
            with self.assertRaisesRegex(RuntimeError, "Missing executed module: ipss.plugin.core"):
                collect(root, status)

    def test_unchanged_baseline_failure_is_retained(self):
        tests = {"old": record("failure", "expected true", ("Example.java:12",))}
        result = compare(dict(tests=tests), dict(tests=tests))
        self.assertFalse(result["requires_review"])

    def test_changed_failure_stage_requires_review(self):
        before = dict(tests={"old": record("failure", "expected true", ("Example.java:12",))})
        after = dict(tests={"old": record("failure", "expected true", ("Example.java:10",))})
        result = compare(after, before)
        self.assertEqual(result["changed_failures"], ["old"])
        self.assertTrue(result["requires_review"])

    def test_missing_unexpected_skip_and_new_failure_are_separate(self):
        before = dict(tests={k: record() for k in ("missing", "skipped", "failed")})
        after = dict(tests={"skipped": record("skipped"), "failed": record("failure")})
        result = compare(after, before)
        self.assertEqual(result["missing"], ["missing"])
        self.assertEqual(result["new_skips"], ["skipped"])
        self.assertEqual(result["new_failures"], ["failed"])

    def test_added_tests_must_execute_successfully(self):
        after = dict(tests={"pass": record(), "skip": record("skipped"), "fail": record("failure")})
        result = compare(after, dict(tests={}))
        self.assertEqual(result["added"], ["fail", "pass", "skip"])
        self.assertEqual(result["new_skips"], ["skip"])
        self.assertEqual(result["new_failures"], ["fail"])
        self.assertTrue(result["requires_review"])


if __name__ == "__main__":
    unittest.main()
