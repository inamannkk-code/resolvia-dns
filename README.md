# Resolvia — DNS Manager

> **A product of Craact Technologies — Designing the Core of Tomorrow’s Enterprise**

**Resolvia** is a premium, ultra-lightweight, and secure DNS Manager built natively for Android TV, Google TV, Fire TV, and Android Mobile/Tablet devices. It enables one-tap DNS switching, DNS speed benchmarking, local threat and tracking protection, IPv4 and IPv6 routing, network rule automation, and live query auditing.

---

## 🎨 Brand Design & UI/UX

Built strictly adhering to the Craact Technologies enterprise design specification:
- **Obsidian (`#0B0F0E`)**: Main deep background
- **Charcoal (`#151C19`)**: Clean cards and panels with 1px subtle borders (`#23302B`)
- **Emerald (`#00D68F`)**: Primary actions, active connection states, and highlights
- **Mint (`#A1F5D2`)**: Badges, recommended providers, and success metrics
- **Soft White (`#F2F5F3`)**: Headings and primary text
- **Muted Gray (`#89958F`)**: Secondary text and details
- **Restrained Motion & Borders**: 10–14px rounded corners, crisp D-Pad focus indicators, no tacky glass or oversaturated glow effects.

---

## ✨ Features

1. **One-Tap DNS Switching & Instant Restore**:
   - One-tap connect to any DNS profile.
   - "Restore Original Settings" button reverts instantly to default ISP DNS.
2. **Speed Benchmark & Smart Recommendation**:
   - Measures live response times across popular DNS servers simultaneously.
   - Compares latency, reliability, and lookup status.
   - Highlights the fastest provider and lets you apply it with one click.
3. **Comprehensive Profile Presets**:
   - **Default**: Clean ISP default
   - **Ad Blocking**: VortexShield / AdGuard (`94.140.14.14` • `94.140.15.15`)
   - **Gaming**: Cloudflare (`1.1.1.1` • `1.0.0.1`) for lowest ping and jitter
   - **Privacy**: Quad9 (`9.9.9.9` • `149.112.112.112`)
   - **Family**: CleanBrowsing (`185.228.168.168` • `185.228.169.168`)
   - **Custom**: User-defined IPv4, IPv6, and DoH configurations
4. **Full IPv4, IPv6 & DoH Support**:
   - Supports dual-stack IPv4 and IPv6 upstream resolution.
   - DNS-over-HTTPS (DoH) encrypted lookup support.
5. **Local Threat Protection Shield**:
   - Built-in local domain blocker for known phishing, malware, telemetry, and tracking domains.
   - Blocks queries locally at 0ms without hitting the internet.
6. **Live DNS Activity Log**:
   - Real-time audit trail of domains, response latency, and blocked threats.
   - Pause, Clear, and Private Mode controls.
7. **Connection Health Check**:
   - Tests packet drop, DNS reachability, and network interface status.
   - Suggests actionable fixes instead of cryptic error codes.
8. **Network Rules & Automation**:
   - Auto-detects Wi-Fi, Ethernet, and Mobile Data transitions and re-binds seamlessly.
   - Auto-start on boot (`RECEIVE_BOOT_COMPLETED`).
9. **Backup & Restore**:
   - Export custom profiles as JSON to clipboard.
   - Import profiles from JSON.

---

## 📥 Direct Download Links

The local server is active and accessible across your network:

- **Direct APK Download Link (for Downloader app)**:
  ```
  http://192.168.1.86:8080/app.apk
  ```
- **Web Download Page (for TV Browser / Mobile Browser)**:
  ```
  http://192.168.1.86:8080
  ```

---

## 🛠️ Build Artifacts

- **Compiled APK**: `dist/Resolvia_DNS_Manager.apk`
- **Source Code**: `DnsChangerTV/`
