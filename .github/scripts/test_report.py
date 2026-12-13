import contextlib
import io
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

import report


class ReportTest(unittest.TestCase):
    def setUp(self):
        self.directory = tempfile.TemporaryDirectory()
        self.addCleanup(self.directory.cleanup)
        self.target = Path(self.directory.name)
        target_patch = patch.object(report, "TARGET", self.target)
        target_patch.start()
        self.addCleanup(target_patch.stop)

    def write_report(self, name, content):
        path = self.target / name
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_text(content, encoding="utf-8")

    def test_surefire_summary_includes_failed_and_skipped_tests(self):
        self.write_report(
            "surefire-reports/TEST-example.xml",
            '<testsuite name="example" tests="3" failures="1" errors="0" skipped="1">'
            '<testcase classname="example" name="broken"><failure message="bad | value"/>'
            '</testcase></testsuite>',
        )
        summary = "\n".join(report.tests())
        self.assertIn("3 test(s), 1 failure(s), 0 error(s), 1 skipped", summary)
        self.assertIn("example.broken", summary)
        self.assertIn(r"bad \| value", summary)

    def test_annotations_use_backend_paths_and_escape_properties(self):
        path = report.ROOT / "backend/src/main/java/Example.java"
        self.write_report(
            "checkstyle-result.xml",
            f'<checkstyle><file name="{path}"><error line="4" severity="error" '
            'source="rules.Check" message="problem"/></file></checkstyle>',
        )
        self.write_report(
            "spotbugsXml.xml",
            '<BugCollection><BugInstance priority="1" category="TEST" type="BAD">'
            '<SourceLine sourcepath="Example.java" start="5"/>'
            '</BugInstance></BugCollection>',
        )
        output = io.StringIO()
        with contextlib.redirect_stdout(output):
            report.checkstyle()
            report.spotbugs()
            report.annotate("warning", "a,b%.java", "1", "test: title", "a\nb")
        annotations = output.getvalue()
        self.assertIn("file=backend/src/main/java/Example.java,line=4", annotations)
        self.assertIn("file=backend/src/main/java/Example.java,line=5", annotations)
        self.assertIn("file=a%2Cb%25.java,line=1,title=test%3A title::a%0Ab", annotations)

    def test_missing_reports_are_explicit(self):
        self.assertIn("No Surefire", report.tests()[0])
        self.assertIn("No Checkstyle", report.checkstyle()[0])
        self.assertIn("No JaCoCo", report.jacoco()[0])
        self.assertIn("No SpotBugs", report.spotbugs()[0])


if __name__ == "__main__":
    unittest.main()
