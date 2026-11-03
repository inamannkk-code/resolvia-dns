const http = require('http');
const fs = require('fs');
const path = require('path');
const os = require('os');

const PORT = 8080;
const RESOLVIA_DIR = path.join(__dirname, 'resolvia');
const APK_PATH = path.join(RESOLVIA_DIR, 'Resolvia_DNS_Manager.apk');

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

const MIME_TYPES = {
  '.html': 'text/html; charset=UTF-8',
  '.png': 'image/png',
  '.jpg': 'image/jpeg',
  '.jpeg': 'image/jpeg',
  '.svg': 'image/svg+xml',
  '.apk': 'application/vnd.android.package-archive',
  '.css': 'text/css',
  '.js': 'application/javascript'
};

const server = http.createServer((req, res) => {
  let urlPath = req.url.split('?')[0];

  // Direct APK aliases
  if (
    urlPath === '/app.apk' ||
    urlPath === '/dns.apk' ||
    urlPath === '/download' ||
    urlPath === '/Resolvia_DNS_Manager.apk'
  ) {
    urlPath = '/Resolvia_DNS_Manager.apk';
  }

  // Root or /resolvia route
  if (urlPath === '/' || urlPath === '/resolvia' || urlPath === '/resolvia/') {
    urlPath = '/index.html';
  }

  // Strip leading slash
  let cleanRel = urlPath.startsWith('/') ? urlPath.slice(1) : urlPath;
  if (cleanRel.startsWith('resolvia/')) {
    cleanRel = cleanRel.replace(/^resolvia\//, '');
  }

  // Check in resolvia folder first, then root folder
  let targetFile = path.join(RESOLVIA_DIR, cleanRel);
  if (!fs.existsSync(targetFile) || !fs.statSync(targetFile).isFile()) {
    targetFile = path.join(__dirname, cleanRel);
  }

  if (fs.existsSync(targetFile) && fs.statSync(targetFile).isFile()) {
    const ext = path.extname(targetFile).toLowerCase();
    const mime = MIME_TYPES[ext] || 'application/octet-stream';
    const stat = fs.statSync(targetFile);

    const headers = {
      'Content-Type': mime,
      'Content-Length': stat.size,
      'Cache-Control': 'no-cache, no-store, must-revalidate',
      'X-Robots-Tag': 'noindex, nofollow, noarchive, nosnippet'
    };

    if (ext === '.apk') {
      headers['Content-Disposition'] = 'attachment; filename="Resolvia_DNS_Manager.apk"';
      headers['Accept-Ranges'] = 'bytes';
    }

    res.writeHead(200, headers);
    fs.createReadStream(targetFile).pipe(res);
    return;
  }

  // Fallback to resolvia/index.html
  const fallbackHtml = path.join(RESOLVIA_DIR, 'index.html');
  if (fs.existsSync(fallbackHtml)) {
    res.writeHead(200, {
      'Content-Type': 'text/html; charset=UTF-8',
      'X-Robots-Tag': 'noindex, nofollow, noarchive, nosnippet'
    });
    fs.createReadStream(fallbackHtml).pipe(res);
    return;
  }

  res.writeHead(404, { 'Content-Type': 'text/plain' });
  res.end('404 Not Found');
});

server.listen(PORT, '0.0.0.0', () => {
  const ips = getLocalIpAddresses();
  console.log(`\n================================================================`);
  console.log(`Resolvia Web Server is LIVE on port ${PORT}!`);
  console.log(`Open in Browser: http://localhost:${PORT}`);
  console.log(`================================================================\n`);
  console.log(`Local Network URLs:`);
  for (const item of ips) {
    console.log(`  http://${item.address}:${PORT}   (${item.name})`);
  }
  console.log(`\nDirect APK Download Link:`);
  for (const item of ips) {
    console.log(`  http://${item.address}:${PORT}/app.apk`);
  }
  console.log(`\n================================================================\n`);
});
