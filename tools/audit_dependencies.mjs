import { spawnSync } from "node:child_process";
import { resolve } from "node:path";
import { pathToFileURL } from "node:url";

const SEVERITIES = new Set(["info", "low", "moderate", "high", "critical"]);

export function evaluateAudit(report) {
  if (report?.auditReportVersion !== 2 || report.error || !report.vulnerabilities
    || typeof report.vulnerabilities !== "object" || Array.isArray(report.vulnerabilities)) {
    throw new Error("Invalid dependency audit input.");
  }
  const findings = report.vulnerabilities;
  for (const finding of Object.values(findings)) {
    if (!finding || !SEVERITIES.has(finding.severity)) throw new Error("Invalid dependency audit finding.");
  }
  const blocking = Object.entries(findings)
    .filter(([, finding]) => ["high", "critical"].includes(finding.severity))
    .map(([name]) => name);
  return { blocking, reported: Object.keys(findings) };
}

if (process.argv[1] && import.meta.url === pathToFileURL(resolve(process.argv[1])).href) {
  try {
    const result = spawnSync("npm", ["audit", "--json"], {
      encoding: "utf8", timeout: 120_000, maxBuffer: 16 * 1024 * 1024,
    });
    if (result.error || ![0, 1].includes(result.status)) throw new Error("npm audit could not complete.");
    const report = JSON.parse(result.stdout);
    const { blocking, reported } = evaluateAudit(report);
    for (const name of reported) console.log(`${name}: ${report.vulnerabilities[name].severity}`);
    if (blocking.length) throw new Error(`Blocking dependency findings: ${blocking.join(", ")}.`);
    console.log("Dependency audit passed: no high or critical findings.");
  } catch (cause) {
    console.error(cause instanceof Error ? cause.message : "Dependency audit failed.");
    process.exitCode = 1;
  }
}
