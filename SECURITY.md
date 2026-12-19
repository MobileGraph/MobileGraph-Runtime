# Security Policy

## Reporting a Vulnerability

If you discover a security vulnerability in MobileGraph Runtime, please report it responsibly.

**Do NOT open a public GitHub issue for security vulnerabilities.**

Instead, please email: security@mobilegraph.io

### What to Include

- Description of the vulnerability
- Steps to reproduce
- Potential impact
- Suggested fix (if any)

### Response Timeline

- **Acknowledgment:** Within 48 hours
- **Assessment:** Within 1 week
- **Fix:** Based on severity (critical: ASAP, high: 2 weeks, medium: 1 month)

## Security Considerations

### On-Device Inference

MobileGraph Runtime runs inference locally. Key security properties:

- **No data exfiltration:** Model inputs/outputs never leave the device
- **No network calls:** The runtime operates entirely offline (except serving the local API)
- **Local API only:** By default, the server binds to `127.0.0.1` (localhost only)

### Network Exposure

If you bind the server to `0.0.0.0`, the API becomes accessible on the local network. Consider:

- Enabling CORS restrictions
- Adding authentication (not built-in; use a reverse proxy)
- Restricting to trusted networks only

### Model Security

- Only load models from trusted sources
- Verify model file integrity (checksums) before loading
- Be aware that malicious model files could exploit backend vulnerabilities

## Supported Versions

| Version | Supported |
|:--|:--|
| 0.1.x (alpha) | ✅ |
