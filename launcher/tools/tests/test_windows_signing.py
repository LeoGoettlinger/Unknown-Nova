"""Static Windows signing gate contracts. Not execution, trusted signing or Smart App Control evidence."""
from pathlib import Path
import unittest
ROOT=Path(__file__).resolve().parents[3]

class WindowsSigningPolicy(unittest.TestCase):
    def test_signed_lane_is_manual_protected_and_does_not_publish(self):
        s=(ROOT/'.github/workflows/windows-signing.yml').read_text()
        for part in ['workflow_dispatch:', 'environment: windows-signing','contents: read','if: always()', 'windows-signing.ps1 Cleanup','-- --locked','AUTHENTICODE-VERIFIED-NOT-A-RELEASE']:
            self.assertIn(part,s)
        for part in ['gh release','contents: write','--no-sign','continue-on-error']:
            self.assertNotIn(part,s)
    def test_missing_self_signed_or_wrong_identity_cannot_fall_back_to_unsigned(self):
        s=(ROOT/'launcher/tools/windows-signing.ps1').read_text()
        for part in ['refusing unsigned fallback','Pinned CA-issued code-signing thumbprint','Self-signed certificates are not accepted','1.3.6.1.5.5.7.3.3','RevocationMode]::Online','EphemeralKeySet','PersistKeySet','[Array]::Clear']:
            self.assertIn(part,s)
        self.assertLess(s.index('EphemeralKeySet'),s.index('PersistKeySet'))
    def test_both_exe_and_installer_have_signature_and_timestamp_checks(self):
        s=(ROOT/'launcher/tools/windows-signing.ps1').read_text()
        for part in ['unknown-nova-launcher.exe','*-setup.exe','Get-AuthenticodeSignature',"$signature.Status -ne 'Valid'",'SignerCertificate.Thumbprint','TimeStamperCertificate','signtool.exe verify /pa /all /tw','Algorithm SHA256','Remove-Item -LiteralPath $path -DeleteKey']:
            self.assertIn(part,s)
        for part in ['Set-MpPreference','Set-ExecutionPolicy','Disable-Smart','AllowAll','Unblock-File']:
            self.assertNotIn(part,s)
