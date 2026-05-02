#!/usr/bin/env node
/**
 * check-redis.mjs — Verify ml:jobs in Redis Cloud and pretty-print the jobs.
 *
 * Usage:
 *   REDIS_URL="rediss://:password@host:port" npx --yes redis@4 -- node check-redis.mjs
 *
 * Or install once:
 *   npm install redis
 *   REDIS_URL="rediss://:password@host:port" node check-redis.mjs
 */

import { createClient } from "redis";

const url = process.env.REDIS_URL;
if (!url) {
  console.error("Error: REDIS_URL env var is not set.");
  console.error('  export REDIS_URL="rediss://:password@host:port"');
  process.exit(1);
}

const client = createClient({ url });

client.on("error", (err) => {
  console.error("Redis client error:", err.message);
});

await client.connect();
console.log("Connected to Redis.\n");

const raw = await client.get("ml:jobs");

if (raw === null) {
  console.log("Key ml:jobs does not exist (or is empty).");
} else {
  let jobs;
  try {
    jobs = JSON.parse(raw);
  } catch {
    console.error("Failed to parse ml:jobs as JSON:");
    console.error(raw);
    await client.disconnect();
    process.exit(1);
  }

  console.log(`ml:jobs  →  ${jobs.length} job(s)\n`);

  for (const job of jobs) {
    const ts = new Date(job.timestamp * 1000).toISOString();
    console.log(`┌─ job_id      : ${job.job_id}`);
    console.log(`│  experiment  : ${job.experiment_id}`);
    console.log(`│  name        : ${job.name}`);
    console.log(`│  status      : ${job.status}`);
    console.log(`│  type        : ${job.type}`);
    console.log(`│  priority    : ${job.priority}`);
    console.log(`│  poll_time   : ${job.poll_time ?? "(not set)"}s`);
    console.log(`│  timestamp   : ${ts}`);
    console.log(`│  tags        : ${(job.tags ?? []).join(", ") || "(none)"}`);
    console.log(`│  notif.title : ${job.notif?.title ?? "(none)"}`);
    console.log(`│  components  : ${(job.data ?? []).map((c) => `${c.type}(${c.title})`).join(", ") || "(none)"}`);
    console.log(`└${"─".repeat(60)}`);
    console.log();
  }
}

await client.disconnect();
