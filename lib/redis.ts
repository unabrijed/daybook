import { Redis } from "@upstash/redis";

// Server-side only. Load DayBook's .env before importing this module.
if (!process.env.UPSTASH_REDIS_REST_URL || !process.env.UPSTASH_REDIS_REST_TOKEN) {
  throw new Error("Set UPSTASH_REDIS_REST_URL and UPSTASH_REDIS_REST_TOKEN.");
}

export const redis = Redis.fromEnv();
