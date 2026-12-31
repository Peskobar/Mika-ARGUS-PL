import os
import runpy
import unittest
from pathlib import Path

gate = runpy.run_path(str(Path(__file__).with_name("qa-signing-gate.py")))
FP = "a" * 64
ENV = {
    "MIKA_QA_EXPECTED_CERT_SHA256": FP,
    "MIKA_QA_LAST_VERSION_CODE": "100",
    "MIKA_QA_VERSION_CODE": "101",
    **{key: "synthetic-only" for key in gate["REQUIRED_SECRETS"]},
}
SIGNER = "Signer #1 certificate DN: CN=Mika QA Release, O=QA\n" + "Signer #1 certificate SHA-256 digest: " + FP + "\n"
BADGING = "package: name='com.wangzan101.mika.argus.pl.qa' versionCode='101' versionName='1.0'\n"

class GateTest(unittest.TestCase):
    def test_complete_config(self):
        self.assertEqual(gate["check_config"](ENV, True), (FP, 101))
        gate["verify"](ENV, SIGNER, BADGING)

    def test_missing_each_secret(self):
        for key in gate["REQUIRED_SECRETS"]:
            with self.subTest(key=key), self.assertRaises(ValueError):
                gate["check_config"]({**ENV, key: ""}, True)

    def test_missing_fingerprint(self):
        with self.assertRaises(ValueError):
            gate["check_config"]({**ENV, "MIKA_QA_EXPECTED_CERT_SHA256": ""}, True)

    def test_unexpected_signer(self):
        with self.assertRaises(ValueError):
            gate["verify"](ENV, SIGNER.replace(FP, "b" * 64), BADGING)

    def test_missing_or_multiple_signers(self):
        for log in ("", SIGNER + SIGNER.replace("#1", "#2")):
            with self.subTest(log=log), self.assertRaises(ValueError):
                gate["verify"](ENV, log, BADGING)

    def test_debug_subject_even_with_expected_fingerprint(self):
        for dn in ("C=US, O=Android, CN=Android Debug", 'CN = "android debug", O=Android', "CN=Android  Debug"):
            with self.subTest(dn=dn), self.assertRaisesRegex(ValueError, "Debug signer"):
                gate["verify"](ENV, SIGNER.replace("CN=Mika QA Release, O=QA", dn), BADGING)

    def test_reject_known_ephemeral_fingerprint(self):
        with self.assertRaisesRegex(ValueError, "previous ephemeral"):
            gate["check_config"]({**ENV, "MIKA_QA_EXPECTED_CERT_SHA256": gate["BLOCKED_DEBUG_CERT"]}, True)

    def test_missing_duplicate_or_mismatched_subject(self):
        lines = SIGNER.splitlines()
        for log in (lines[1], SIGNER + lines[0], SIGNER.replace("#1 certificate DN", "#2 certificate DN")):
            with self.subTest(log=log), self.assertRaisesRegex(ValueError, "subject missing or ambiguous"):
                gate["verify"](ENV, log, BADGING)

    def test_wrong_package(self):
        with self.assertRaises(ValueError):
            gate["verify"](ENV, SIGNER, BADGING.replace(".qa", ".dev"))

    def test_wrong_apk_version(self):
        with self.assertRaises(ValueError):
            gate["verify"](ENV, SIGNER, BADGING.replace("101", "102"))

    def test_repeated_downgrade_and_invalid_version(self):
        for code in ("100", "99", "", "abc", "2100000001", "0101"):
            with self.subTest(code=code), self.assertRaises(ValueError):
                gate["check_config"]({**ENV, "MIKA_QA_VERSION_CODE": code}, True)

    def test_bad_baseline(self):
        for code in ("99", ""):
            with self.assertRaises(ValueError):
                gate["check_config"]({**ENV, "MIKA_QA_LAST_VERSION_CODE": code}, True)

    def test_normalize_fingerprint(self):
        colon_upper = ":".join([FP[i:i + 2].upper() for i in range(0, 64, 2)])
        self.assertEqual(gate["fingerprint"](colon_upper), FP)

if __name__ == "__main__":
    unittest.main()
