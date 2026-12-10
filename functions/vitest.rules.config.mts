import { defineConfig } from "vitest/config";

// Security rules tests: run inside `firebase emulators:exec --only database --project demo-municion`.
export default defineConfig({
  test: {
    include: ["test/rules/**/*.test.ts"],
    fileParallelism: false,
    testTimeout: 20_000,
    hookTimeout: 20_000,
  },
});
