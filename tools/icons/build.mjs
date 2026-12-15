#!/usr/bin/env node
// Weave's default icon set: Lucide (ISC licence, pinned) → Compose ImageVectors, one per WeaveIcons role.
// Writes foundation/src/main/kotlin/com/muthukumar/weave/WeaveDefaultIcons.kt. Run: node tools/icons/build.mjs
// To add a role: add it here and to WeaveIcons (foundation), rerun, then ./gradlew :foundation:weaveAbiUpdate.
import { writeFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const VERSION = "0.468.0";
const STROKE = 1.75;
const TIMEOUT_MS = 15_000;
const ROOT = join(dirname(fileURLToPath(import.meta.url)), "..", "..");
const OUT = join(ROOT, "foundation/src/main/kotlin/com/muthukumar/weave/WeaveDefaultIcons.kt");

// role → Lucide icon name. Order is the order of WeaveIcons' constructor.
const ROLES = [
  ["add", "plus"], ["minus", "minus"], ["close", "x"], ["back", "arrow-left"], ["check", "check"], ["more", "ellipsis"],
  ["search", "search"], ["delete", "trash-2"], ["edit", "pencil"], ["chevron", "chevron-right"],
  ["chevronDown", "chevron-down"], ["sort", "arrow-up-down"], ["share", "share-2"], ["copy", "copy"],
  ["settings", "settings"], ["info", "info"], ["warning", "triangle-alert"], ["external", "external-link"],
  ["lock", "lock"], ["globe", "globe"], ["calendar", "calendar"], ["clock", "clock"], ["mic", "mic"],
  ["send", "send"], ["stop", "square"], ["attach", "paperclip"], ["camera", "camera"], ["photo", "image"],
  ["file", "file-text"], ["pin", "pin"], ["archive", "archive"], ["refresh", "refresh-cw"], ["link", "link"],
  ["menu", "menu"], ["thumbsUp", "thumbs-up"], ["thumbsDown", "thumbs-down"],
  ["chevronUp", "chevron-up"], ["forward", "arrow-right"], ["filter", "list-filter"], ["tag", "tag"], ["folder", "folder"],
  ["star", "star"], ["bell", "bell"], ["history", "history"], ["restore", "rotate-ccw"], ["user", "user"],
  ["signOut", "log-out"], ["mail", "mail"], ["visible", "eye"], ["hidden", "eye-off"], ["download", "download"],
  ["upload", "upload"], ["offline", "cloud-off"],
  // F-ICONS: social, media, money, charts, status, appearance, developer, editing.
  ["heart", "heart"], ["bookmark", "bookmark"], ["comment", "message-circle"], ["reply", "corner-up-left"],
  ["repost", "repeat-2"], ["mention", "at-sign"], ["hash", "hash"], ["reaction", "smile-plus"], ["image", "image"],
  ["video", "video"], ["play", "play"], ["pause", "pause"], ["volume", "volume-2"], ["mapPin", "map-pin"],
  ["qrCode", "qr-code"], ["fingerprint", "fingerprint"], ["face", "scan-face"], ["key", "key-round"],
  ["shield", "shield-check"], ["wallet", "wallet"], ["card", "credit-card"], ["receipt", "receipt"],
  ["trendUp", "trending-up"], ["trendDown", "trending-down"], ["incoming", "arrow-down-left"],
  ["outgoing", "arrow-up-right"], ["chartBar", "chart-column"], ["chartPie", "chart-pie"], ["list", "list"],
  ["grid", "layout-grid"], ["board", "square-kanban"], ["timer", "timer"], ["flag", "flag"], ["success", "circle-check"],
  ["error", "circle-x"], ["alert", "circle-alert"], ["pending", "circle-dashed"], ["cloud", "cloud"],
  ["cloudOff", "cloud-off"], ["sun", "sun"], ["moon", "moon"], ["system", "monitor-smartphone"],
  ["terminal", "square-terminal"], ["code", "code"], ["bot", "bot"], ["sparkles", "sparkles"], ["users", "users"],
  ["userPlus", "user-plus"], ["signIn", "log-in"], ["plug", "plug"], ["sliders", "sliders-horizontal"],
  ["dragHandle", "grip-vertical"], ["expand", "maximize-2"], ["collapse", "minimize-2"], ["zoomIn", "zoom-in"],
  ["zoomOut", "zoom-out"], ["undo", "undo-2"], ["redo", "redo-2"], ["bold", "bold"], ["italic", "italic"],
  ["strikethrough", "strikethrough"], ["listOrdered", "list-ordered"], ["listChecks", "list-checks"],
  ["quote", "quote"], ["heading", "heading"], ["keyboard", "keyboard"], ["command", "command"],
  ["help", "circle-help"], ["award", "award"], ["flame", "flame"], ["target", "target"], ["layers", "layers"],
  ["inbox", "inbox"], ["phone", "phone"], ["arrowUp", "arrow-up"], ["arrowDown", "arrow-down"], ["panel", "panel-left"],
  ["diff", "git-compare"], ["crop", "crop"], ["rotate", "rotate-cw"], ["palette", "palette"], ["backspace", "delete"],
];

// The chosen state of a like, favourite, save or vote: the same Lucide shape drawn solid (fill and stroke kept).
const FILLED = [
  ["heartFilled", "heart"],
  ["starFilled", "star"],
  ["bookmarkFilled", "bookmark"],
  ["thumbsUpFilled", "thumbs-up"],
  ["thumbsDownFilled", "thumbs-down"],
];

const num = (v) => parseFloat(v ?? "0");
const attrs = (s) => Object.fromEntries([...s.matchAll(/([\w-]+)="([^"]*)"/g)].map((m) => [m[1], m[2]]));

function toPath(tag, a) {
  switch (tag) {
    case "path": return a.d;
    case "circle": { const [cx, cy, r] = [num(a.cx), num(a.cy), num(a.r)];
      return `M${cx - r},${cy}a${r},${r} 0 1,0 ${2 * r},0a${r},${r} 0 1,0 ${-2 * r},0`; }
    case "ellipse": { const [cx, cy, rx, ry] = [num(a.cx), num(a.cy), num(a.rx), num(a.ry)];
      return `M${cx - rx},${cy}a${rx},${ry} 0 1,0 ${2 * rx},0a${rx},${ry} 0 1,0 ${-2 * rx},0`; }
    case "line": return `M${num(a.x1)},${num(a.y1)}L${num(a.x2)},${num(a.y2)}`;
    case "polyline": case "polygon": {
      const p = a.points.trim().split(/[\s,]+/).map(Number); let d = `M${p[0]},${p[1]}`;
      for (let i = 2; i < p.length; i += 2) d += `L${p[i]},${p[i + 1]}`; return tag === "polygon" ? d + "Z" : d; }
    case "rect": { const [x, y, w, h] = [num(a.x), num(a.y), num(a.width), num(a.height)];
      const r = Math.min(num(a.rx ?? a.ry), w / 2, h / 2);
      if (!r) return `M${x},${y}h${w}v${h}h${-w}Z`;
      return `M${x + r},${y}h${w - 2 * r}a${r},${r} 0 0 1 ${r},${r}v${h - 2 * r}a${r},${r} 0 0 1 ${-r},${r}h${-(w - 2 * r)}a${r},${r} 0 0 1 ${-r},${-r}v${-(h - 2 * r)}a${r},${r} 0 0 1 ${r},${-r}Z`; }
    default: throw new Error("unsupported element " + tag);
  }
}

/** The icon's SVG body, or a clear failure. One retry: a single stalled connection must not fail the build. */
async function iconSource(name) {
  const url = `https://unpkg.com/lucide-static@${VERSION}/icons/${name}.svg`;
  let failure;
  for (let attempt = 0; attempt < 2; attempt++) {
    try {
      const res = await fetch(url, { signal: AbortSignal.timeout(TIMEOUT_MS) });
      if (res.ok) return res.text();
      failure = new Error(`lucide ${name}: HTTP ${res.status}`);
      if (res.status === 404) break; // a wrong name will not appear on a second try
    } catch (e) {
      failure = e;
    }
  }
  throw failure;
}

async function drawing(name) {
  const body = (await iconSource(name)).replace(/<svg[^>]*>/, "").replace(/<\/svg>/, "").replace(/<!--[\s\S]*?-->/g, "");
  return [...body.matchAll(/<(\w+)\s([^>]*?)\/?>/g)].map((m) => toPath(m[1], attrs(m[2])));
}

const lines = [];
for (const [role, name] of ROLES) {
  const paths = await drawing(name);
  lines.push(`    ${role} = lucide("${name}", ${paths.map((p) => JSON.stringify(p)).join(", ")}),`);
}
for (const [role, name] of FILLED) {
  const paths = await drawing(name);
  lines.push(`    ${role} = lucide("${name}-filled", ${paths.map((p) => JSON.stringify(p)).join(", ")}, fill = true),`);
}

const out = `// Generated by tools/icons/build.mjs from lucide-static@${VERSION} (ISC licence, see
// foundation/src/main/assets/licenses/lucide_ISC.txt). Do not edit: change the script and rerun it.
package com.muthukumar.weave

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.dp

/**
 * A Lucide drawing on the 24 grid at a ${STROKE} stroke: [fill] draws the same path solid, for the chosen state of a
 * like, favourite, save or vote.
 */
private fun lucide(name: String, vararg paths: String, fill: Boolean = false): ImageVector =
    ImageVector.Builder("weave-$name", 24.dp, 24.dp, 24f, 24f).apply {
        for (d in paths) {
            addPath(
                addPathNodes(d), fill = if (fill) SolidColor(Color.Black) else null,
                stroke = SolidColor(Color.Black), strokeLineWidth = ${STROKE}f,
                strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round,
            )
        }
    }.build()

/** Lucide ${VERSION} at a ${STROKE} stroke, one vector per role. */
internal fun weaveDefaultIcons(): WeaveIcons = WeaveIcons(
${lines.join("\n")}
)
`;
writeFileSync(OUT, out);
console.log(`icons: ${ROLES.length} roles and ${FILLED.length} filled variants written to ${OUT}`);
