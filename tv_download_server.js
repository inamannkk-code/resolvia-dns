const http = require('http');
const fs = require('fs');
const path = require('path');
const os = require('os');

const PORT = 8080;
const APK_PATH = path.join(__dirname, 'dist', 'Resolvia_DNS_Manager.apk');

function getLocalIpAddresses() {
  const interfaces = os.networkInterfaces();
  const addresses = [];
  for (const name of Object.keys(interfaces)) {
    for (const iface of interfaces[name]) {
      if (iface.family === 'IPv4' && !iface.internal) {
        if (!iface.address.startsWith('169.254.') && !iface.address.startsWith('127.')) {
          addresses.push({ name, address: iface.address });
        }
      }
    }
  }
  return addresses;
}

const server = http.createServer((req, res) => {
  const urlPath = req.url.split('?')[0];

  // Direct APK download routes
  if (
    urlPath === '/Resolvia_DNS_Manager.apk' ||
    urlPath === '/DNS_TV_Quick.apk' ||
    urlPath === '/app.apk' ||
    urlPath === '/dns.apk' ||
    urlPath === '/resolvia.apk' ||
    urlPath === '/download'
  ) {
    if (!fs.existsSync(APK_PATH)) {
      res.writeHead(404, { 'Content-Type': 'text/plain' });
      return res.end('APK file not found. Please build the APK first.');
    }

    const stat = fs.statSync(APK_PATH);
    res.writeHead(200, {
      'Content-Type': 'application/vnd.android.package-archive',
      'Content-Length': stat.size,
      'Content-Disposition': 'attachment; filename="Resolvia_DNS_Manager.apk"',
      'Cache-Control': 'no-cache',
      'Accept-Ranges': 'bytes'
    });

    const readStream = fs.createReadStream(APK_PATH);
    return readStream.pipe(res);
  }

  // Home Page (TV Browser & Mobile Responsive UI)
  const ips = getLocalIpAddresses();
  const primaryIp = ips.length > 0 ? ips[0].address : '127.0.0.1';
  const apkSizeMb = fs.existsSync(APK_PATH)
    ? (fs.statSync(APK_PATH).size / (1024 * 1024)).toFixed(2)
    : '6.7';

  const html = `<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>Resolvia DNS Manager — Craact Technologies</title>
  <style>
    * { box-sizing: border-box; margin: 0; padding: 0; }
    body {
      background-color: #0B0F0E;
      color: #F2F5F3;
      font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Helvetica, Arial, sans-serif;
      display: flex;
      flex-direction: column;
      align-items: center;
      justify-content: center;
      min-height: 100vh;
      padding: 24px;
      text-align: center;
    }
    .card {
      background: #151C19;
      border: 1px solid #23302B;
      border-radius: 16px;
      padding: 36px 28px;
      max-width: 620px;
      width: 100%;
      box-shadow: 0 12px 40px rgba(0, 0, 0, 0.7);
    }
    .badge {
      display: inline-block;
      background: #153326;
      color: #A1F5D2;
      padding: 5px 14px;
      border-radius: 20px;
      font-size: 12px;
      font-weight: 700;
      letter-spacing: 0.5px;
      margin-bottom: 16px;
      border: 1px solid rgba(0, 214, 143, 0.25);
    }
    h1 {
      font-size: 34px;
      margin-bottom: 6px;
      font-weight: 800;
      color: #F2F5F3;
      letter-spacing: -0.5px;
    }
    .tagline {
      color: #00D68F;
      font-size: 13px;
      font-weight: 700;
      letter-spacing: 1px;
      text-transform: uppercase;
      margin-bottom: 12px;
    }
    .craact {
      color: #89958F;
      font-size: 13px;
      margin-bottom: 24px;
      line-height: 1.4;
    }
    .btn-download {
      display: inline-block;
      background: #00D68F;
      color: #0B0F0E;
      font-size: 18px;
      font-weight: 800;
      padding: 16px 44px;
      border-radius: 12px;
      text-decoration: none;
      transition: all 0.15s ease;
      cursor: pointer;
      border: 2px solid transparent;
    }
    .btn-download:hover, .btn-download:focus {
      background: #A1F5D2;
      border-color: #F2F5F3;
      transform: scale(1.03);
      outline: none;
    }
    .info-box {
      margin-top: 26px;
      background: #101614;
      border: 1px solid #23302B;
      border-radius: 12px;
      padding: 18px;
      text-align: left;
    }
    .info-title {
      font-size: 13px;
      font-weight: 700;
      color: #00D68F;
      margin-bottom: 8px;
      text-transform: uppercase;
      letter-spacing: 0.5px;
    }
    .direct-url {
      font-family: monospace;
      font-size: 16px;
      color: #A1F5D2;
      background: #0B0F0E;
      padding: 10px 14px;
      border-radius: 8px;
      word-break: break-all;
      display: block;
      margin-bottom: 12px;
      border: 1px solid #23302B;
    }
    .features-list {
      margin-top: 20px;
      text-align: left;
      display: grid;
      grid-template-columns: 1fr 1fr;
      gap: 10px;
      font-size: 13px;
      color: #89958F;
    }
    .features-list span {
      color: #F2F5F3;
      font-weight: 600;
    }
    .step-list {
      color: #89958F;
      font-size: 13px;
      line-height: 1.6;
      margin-left: 20px;
    }
  </style>
</head>
<body>
  <div class="card">
    <div class="badge">ANDROID TV &bull; GOOGLE TV &bull; MOBILE &bull; TABLET</div>
    <h1>Resolvia</h1>
    <div class="tagline">DNS Manager</div>
    <p class="craact">A product of Craact Technologies — Designing the Core of Tomorrow’s Enterprise</p>

    <a href="/app.apk" class="btn-download" autofocus tabindex="1">
      &darr; DOWNLOAD RESOLVIA (${apkSizeMb} MB)
    </a>

    <div class="info-box">
      <div class="info-title">Direct URL for "Downloader" App or Browser</div>
      <code class="direct-url">http://${primaryIp}:${PORT}/app.apk</code>
      <ol class="step-list">
        <li>On your TV / Mobile, open the <strong>Downloader</strong> app or web browser.</li>
        <li>Enter the URL above and click <strong>Go</strong>.</li>
        <li>The APK will download directly and prompt you to install.</li>
      </ol>
    </div>

    <div class="features-list">
      <div>&check; <span>One-Tap Connect</span> &amp; Restore</div>
      <div>&check; <span>Speed Benchmark</span> &amp; Recommend</div>
      <div>&check; <span>IPv4 &amp; IPv6</span> &amp; DoH Support</div>
      <div>&check; <span>Threat Protection</span> Shield</div>
      <div>&check; <span>Live Activity Log</span> &amp; Auditing</div>
      <div>&check; <span>Auto-Boot</span> &amp; Network Rules</div>
    </div>
  </div>
</body>
</html>`;

  res.writeHead(200, {
    'Content-Type': 'text/html; charset=UTF-8',
    'Cache-Control': 'no-cache'
  });
  res.end(html);
});

server.listen(PORT, '0.0.0.0', () => {
  const ips = getLocalIpAddresses();
  console.log(`\n======================================================`);
  console.log(`Resolvia Download Server is ACTIVE on port ${PORT}!`);
  console.log(`Craact Technologies — Designing the Core of Tomorrow's Enterprise`);
  console.log(`======================================================\n`);
  console.log(`Direct APK Download Link:`);
  for (const item of ips) {
    console.log(`  http://${item.address}:${PORT}/app.apk   (${item.name})`);
  }
  console.log(`\nWeb Page:`);
  for (const item of ips) {
    console.log(`  http://${item.address}:${PORT}   (${item.name})`);
  }
  console.log(`\n======================================================\n`);
});
