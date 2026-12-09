import http from 'node:http';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);
const PORT = Number(process.env.DEFAULT_APP_PORT || 3000);

const GRADLE_FILE = path.join(__dirname, 'app', 'build.gradle.kts');
const APK_CANDIDATES = [
  path.join(__dirname, '.build-outputs', 'app-debug.apk'),
  path.join(__dirname, 'app', 'build', 'outputs', 'apk', 'debug', 'app-debug.apk'),
];

function escapeHtml(value) {
  return String(value)
    .replaceAll('&', '&amp;')
    .replaceAll('<', '&lt;')
    .replaceAll('>', '&gt;')
    .replaceAll('"', '&quot;')
    .replaceAll("'", '&#39;');
}

function readGradleMeta() {
  const fallback = {
    applicationId: 'com.aistudio.ecourtsai.kvnrtx',
    versionName: '4.0.0',
    versionCode: '40',
    minSdk: '26',
    targetSdk: '36',
  };
  try {
    const text = fs.readFileSync(GRADLE_FILE, 'utf8');
    const match = (regex, def) => {
      const m = text.match(regex);
      return m && m[1] ? m[1].trim() : def;
    };
    return {
      applicationId: match(/applicationId\s*=\s*"([^"]+)"/, fallback.applicationId),
      versionName: match(/versionName\s*=\s*"([^"]+)"/, fallback.versionName),
      versionCode: match(/versionCode\s*=\s*(\d+)/, fallback.versionCode),
      minSdk: match(/minSdk\s*=\s*(\d+)/, fallback.minSdk),
      targetSdk: match(/targetSdk\s*=\s*(\d+)/, fallback.targetSdk),
    };
  } catch {
    return fallback;
  }
}

function resolveApkInfo() {
  for (const candidate of APK_CANDIDATES) {
    try {
      const stat = fs.statSync(candidate);
      if (stat.isFile() && stat.size > 0) {
        return {
          available: true,
          filePath: candidate,
          sizeBytes: stat.size,
          sizeLabel: `${(stat.size / (1024 * 1024)).toFixed(1)} MB`,
          updatedAt: stat.mtime.toISOString(),
        };
      }
    } catch {
      // Try next candidate
    }
  }
  return {
    available: false,
    filePath: null,
    sizeBytes: 0,
    sizeLabel: 'Pending build',
    updatedAt: null,
  };
}

function renderLandingPage() {
  const meta = readGradleMeta();
  const apk = resolveApkInfo();
  const updatedDisplay = apk.updatedAt
    ? new Date(apk.updatedAt).toUTCString().replace('GMT', 'UTC')
    : 'Not yet compiled';

  return `<!doctype html>
<html lang="en">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>eCourts AI</title>
  <meta name="description" content="AI-powered Indian court case status, cause list, and personal case tracker with full-app Gemini voice and chat control." />
  <meta property="og:title" content="eCourts AI" />
  <meta property="og:description" content="AI-powered Indian court case status, cause list, and personal case tracker with full-app Gemini voice and chat control." />
  <style>
    :root {
      color-scheme: dark;
      --bg: #070d19;
      --surface: #0f172a;
      --surface-elevated: #162138;
      --border: rgba(212, 175, 55, 0.22);
      --border-subtle: rgba(148, 163, 184, 0.16);
      --text: #f8fafc;
      --muted: #94a3b8;
      --gold: #e5c158;
      --gold-strong: #d4af37;
      --emerald: #34d399;
      --cyan: #38bdf8;
    }
    * { box-sizing: border-box; }
    body {
      margin: 0;
      min-height: 100vh;
      font-family: -apple-system, BlinkMacSystemFont, "Segoe UI", Roboto, Inter, sans-serif;
      background:
        radial-gradient(circle at 14% 12%, rgba(212, 175, 55, 0.14), transparent 42%),
        radial-gradient(circle at 86% 8%, rgba(56, 189, 248, 0.12), transparent 38%),
        var(--bg);
      color: var(--text);
      line-height: 1.55;
      padding: 28px 20px 44px;
    }
    .shell {
      max-width: 960px;
      margin: 0 auto;
    }
    .hero {
      background: linear-gradient(150deg, rgba(22, 33, 56, 0.94), rgba(11, 18, 34, 0.96));
      border: 1px solid var(--border);
      border-radius: 20px;
      padding: 32px;
      box-shadow: 0 24px 60px rgba(2, 6, 23, 0.55);
    }
    .eyebrow {
      display: inline-flex;
      align-items: center;
      gap: 8px;
      font-size: 12px;
      letter-spacing: 0.1em;
      text-transform: uppercase;
      color: var(--gold);
      font-weight: 700;
      margin-bottom: 12px;
    }
    .dot {
      width: 8px;
      height: 8px;
      border-radius: 50%;
      background: var(--emerald);
      box-shadow: 0 0 10px rgba(52, 211, 153, 0.8);
    }
    h1 {
      margin: 0 0 10px;
      font-size: clamp(28px, 4vw, 40px);
      line-height: 1.15;
      letter-spacing: -0.02em;
      font-weight: 800;
    }
    .subtitle {
      margin: 0 0 24px;
      color: var(--muted);
      font-size: 15px;
      max-width: 68ch;
    }
    .actions {
      display: flex;
      flex-wrap: wrap;
      align-items: center;
      gap: 14px;
      margin-bottom: 24px;
    }
    .btn-primary {
      display: inline-flex;
      align-items: center;
      gap: 10px;
      padding: 13px 22px;
      border-radius: 12px;
      background: linear-gradient(135deg, var(--gold), var(--gold-strong));
      color: #090d16;
      font-weight: 700;
      font-size: 14px;
      text-decoration: none;
      box-shadow: 0 10px 24px rgba(212, 175, 55, 0.28);
      transition: transform 0.16s ease, filter 0.16s ease;
    }
    .btn-primary:hover {
      transform: translateY(-1px);
      filter: brightness(1.05);
    }
    .btn-disabled {
      display: inline-flex;
      align-items: center;
      padding: 13px 22px;
      border-radius: 12px;
      background: rgba(148, 163, 184, 0.14);
      color: var(--muted);
      font-weight: 600;
      font-size: 14px;
    }
    .meta-strip {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(175px, 1fr));
      gap: 12px;
      padding-top: 20px;
      border-top: 1px solid var(--border-subtle);
    }
    .meta-item {
      background: rgba(7, 13, 25, 0.55);
      border: 1px solid var(--border-subtle);
      border-radius: 12px;
      padding: 12px 14px;
    }
    .meta-label {
      font-size: 11px;
      text-transform: uppercase;
      letter-spacing: 0.08em;
      color: var(--muted);
      margin-bottom: 4px;
    }
    .meta-value {
      font-size: 13px;
      font-weight: 600;
      color: var(--text);
      word-break: break-all;
    }
    .grid {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(260px, 1fr));
      gap: 16px;
      margin-top: 22px;
    }
    .card {
      background: var(--surface);
      border: 1px solid var(--border-subtle);
      border-radius: 16px;
      padding: 20px;
    }
    .card h2 {
      margin: 0 0 8px;
      font-size: 16px;
      font-weight: 700;
      color: var(--text);
    }
    .card p {
      margin: 0;
      font-size: 13.5px;
      color: var(--muted);
    }
    .install-box {
      margin-top: 22px;
      background: var(--surface);
      border: 1px solid var(--border-subtle);
      border-radius: 16px;
      padding: 20px 22px;
    }
    .install-box h3 {
      margin: 0 0 8px;
      font-size: 14px;
      font-weight: 700;
      color: var(--gold);
    }
    .code {
      margin: 10px 0 0;
      padding: 12px 14px;
      border-radius: 10px;
      background: #050912;
      border: 1px solid var(--border-subtle);
      font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
      font-size: 12.5px;
      color: var(--cyan);
      overflow-x: auto;
    }
  </style>
</head>
<body>
  <main class="shell">
    <section class="hero">
      <div class="eyebrow">
        <span class="dot" aria-hidden="true"></span>
        Native Android Jetpack Compose Suite
      </div>
      <h1>eCourts AI &amp; eVehicle</h1>
      <p class="subtitle">
        This project is a native Android application compiled via Gradle. Download the signed debug APK below to install on an Android device or emulator.
      </p>
      <div class="actions">
        ${
          apk.available
            ? `<a class="btn-primary" href="/download/app-debug.apk" download="eCourts-AI-v${escapeHtml(meta.versionName)}-debug.apk">Download Android APK (${escapeHtml(apk.sizeLabel)})</a>`
            : `<span class="btn-disabled">APK build pending</span>`
        }
      </div>
      <div class="meta-strip">
        <div class="meta-item">
          <div class="meta-label">Application ID</div>
          <div class="meta-value">${escapeHtml(meta.applicationId)}</div>
        </div>
        <div class="meta-item">
          <div class="meta-label">Version</div>
          <div class="meta-value">v${escapeHtml(meta.versionName)} (Build ${escapeHtml(meta.versionCode)})</div>
        </div>
        <div class="meta-item">
          <div class="meta-label">Android SDK</div>
          <div class="meta-value">minSdk ${escapeHtml(meta.minSdk)} &middot; targetSdk ${escapeHtml(meta.targetSdk)}</div>
        </div>
        <div class="meta-item">
          <div class="meta-label">Last Compiled</div>
          <div class="meta-value">${escapeHtml(updatedDisplay)}</div>
        </div>
      </div>
    </section>

    <section class="grid" aria-label="Included Android Modules">
      <article class="card">
        <h2>eCourts Judicial Suite</h2>
        <p>Live Case Status, CNR lookup, Cause List Smart Switcher with exact bench isolation, My Cases docket, Limitation Calculator, and Law Converter.</p>
      </article>
      <article class="card">
        <h2>eVehicle RTO Live Hub</h2>
        <p>Plate-only Virtual Traffic Court eChallan lookup with zero last-5 chassis friction, official Parivahan RC status bridge, My Garage, and Insurance tracker.</p>
      </article>
      <article class="card">
        <h2>AI Command Center &amp; Widgets</h2>
        <p>Voice and chat AI control for both eCourts and eVehicle with inline RTO lookup cards, Firestore cloud chat sync, and 5 Android home screen widgets.</p>
      </article>
    </section>

    <section class="install-box">
      <h3>Install on Android Device or Emulator</h3>
      <p style="margin:0;font-size:13.5px;color:var(--muted);">
        Sideload the downloaded APK directly on Android ${escapeHtml(meta.minSdk)}+ or install via ADB:
      </p>
      <pre class="code">adb install -r eCourts-AI-v${escapeHtml(meta.versionName)}-debug.apk</pre>
    </section>
  </main>
</body>
</html>`;
}

const server = http.createServer((req, res) => {
  const url = new URL(req.url || '/', `http://${req.headers.host || 'localhost'}`);

  if (url.pathname === '/health') {
    res.writeHead(200, { 'Content-Type': 'application/json; charset=utf-8' });
    res.end(JSON.stringify({ ok: true }));
    return;
  }

  if (url.pathname === '/api/apk-info') {
    const meta = readGradleMeta();
    const apk = resolveApkInfo();
    res.writeHead(200, { 'Content-Type': 'application/json; charset=utf-8' });
    res.end(
      JSON.stringify({
        ...meta,
        apkAvailable: apk.available,
        apkSizeBytes: apk.sizeBytes,
        apkSizeLabel: apk.sizeLabel,
        updatedAt: apk.updatedAt,
      })
    );
    return;
  }

  if (url.pathname === '/download/app-debug.apk') {
    const apk = resolveApkInfo();
    if (!apk.available || !apk.filePath) {
      res.writeHead(404, { 'Content-Type': 'text/plain; charset=utf-8' });
      res.end('Debug APK not found. Please compile the Android project first.');
      return;
    }
    const meta = readGradleMeta();
    const safeVersion = meta.versionName.replace(/[^0-9A-Za-z._-]/g, '');
    res.writeHead(200, {
      'Content-Type': 'application/vnd.android.package-archive',
      'Content-Disposition': `attachment; filename="eCourts-AI-v${safeVersion}-debug.apk"`,
      'Content-Length': String(apk.sizeBytes),
      'Cache-Control': 'no-cache',
    });
    fs.createReadStream(apk.filePath).pipe(res);
    return;
  }

  res.writeHead(200, {
    'Content-Type': 'text/html; charset=utf-8',
    'Cache-Control': 'no-cache',
  });
  res.end(renderLandingPage());
});

server.listen(PORT, '0.0.0.0', () => {
  console.log(`eCourts AI Android preview server listening on http://0.0.0.0:${PORT}`);
});

function shutdown() {
  server.close(() => process.exit(0));
}

process.on('SIGTERM', shutdown);
process.on('SIGINT', shutdown);
