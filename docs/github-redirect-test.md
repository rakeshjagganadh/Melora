# GitHub release-asset redirect test (NOT YET PERFORMED)

This is a plan only. No test release has been created and no real GitHub
redirect has been observed. Synthetic redirect fixtures used by unit tests are
not evidence for this test. Do not use the production Prepare/Review/Publish
workflows for this test, and do not create a production release or merge a test
metadata PR into production `main`.

## Setup

1. Use a disposable public repository, e.g. `rakeshjagganadh/Melora-Update-Test`, never the production release.
2. Create a pre-release containing only a throwaway APK whose bytes are already known locally. No production signing key, no production package ID, and no user data.
3. Build an isolated test APK whose update URL points at that disposable release asset. Keep it outside production source.
4. Run the test on a device or emulator with network capture enabled; do not install the downloaded APK.

## Capture

For the asset URL, record every response `Location` header and every subsequent request URL:
- status code and redirect count
- scheme, host, port and path for each hop
- query-parameter **names** only; redact all `X-Amz-*` values and signatures
- final response status and byte count
- final APK SHA-256 and size

A `curl -IL` trace with query values redacted is acceptable evidence if it shows the same chain as the app.

## Pass criteria

- Initial URL is the exact approved `https://github.com/<owner>/<repo>/releases/download/<tag>/<file>.apk` form.
- Every hop is HTTPS, port 443, no userinfo, no localhost/private/IP literal, no traversal.
- Redirect hosts are only `github.com` (exact original path), `release-assets.githubusercontent.com`, or `objects.githubusercontent.com`.
- CDN paths start `/github-production-release-asset`.
- Signed query parameters survive to the final request; their values need not be read or logged.
- Redirect count is <= 5.
- `UpdateRedirectPolicy` accepts every hop without modification.
- Final bytes match the manifest SHA-256 and size; APK package/version/signer pass existing checks.

## Evidence required before calling this successful

- Redacted redirect trace from a real GitHub release in the disposable repository.
- App log showing manifest validation success and no rejected redirect.
- Checksum/size verification success for the downloaded bytes.
- Explicit statement of the hosts and path prefixes observed.

Until this is done, compatibility is based on GitHub documentation/support reports and synthetic fixtures only.
