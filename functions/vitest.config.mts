import { defineConfig } from "vitest/config";

// Unit tests only: the rules tests need the Database emulator (see vitest.rules.config.mts).
export default defineConfig({
  test: {
    include: ["test/**/*.test.ts"],
    exclude: ["test/rules/**", "node_modules/**"],
  },
});
