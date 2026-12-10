import { readFileSync } from "node:fs";
import { fileURLToPath } from "node:url";
import {
  assertFails,
  assertSucceeds,
  initializeTestEnvironment,
  type RulesTestEnvironment,
} from "@firebase/rules-unit-testing";
import { afterAll, beforeAll, beforeEach, describe, it } from "vitest";

// Runs only against the Database emulator, under the demo project:
//   firebase emulators:exec --only database --project demo-municion "npm --prefix functions run test:rules"
const PROJECT_ID = "demo-municion";
const RULES = readFileSync(fileURLToPath(new URL("../../../database.rules.json", import.meta.url)), "utf8");

const OWNER = "alice";
const OTHER = "bob";

let env: RulesTestEnvironment;

const ownerDb = () => env.authenticatedContext(OWNER).database();
const otherDb = () => env.authenticatedContext(OTHER).database();
const userPath = (path: string) => `users/${OWNER}/${path}`;

// The shape the 4.x sync writes with `setValue` (encodeDefaults); iOS stores booleans as 0/1.
const syncRecord = (syncId: string, extra: Record<string, unknown> = {}) => ({
  syncId,
  updatedAt: 1_765_000_000_000,
  deleted: false,
  ...extra,
});

beforeAll(async () => {
  env = await initializeTestEnvironment({ projectId: PROJECT_ID, database: { rules: RULES } });
});

beforeEach(async () => {
  await env.clearDatabase();
});

afterAll(async () => {
  await env.cleanup();
});

describe("sync under users/{uid}/db (regression for R1)", () => {
  it.each(["licencias", "guias", "compras", "tiradas"])(
    "sugerencias-y-valoracion AC12 the owner writes a %s record",
    async (collection) => {
      const key = "3b9d0c55-2a1e-4f7b-9c3d-5e6f7a8b9c0d";
      await assertSucceeds(ownerDb().ref(userPath(`db/${collection}/${key}`)).set(syncRecord(key)));
    },
  );

  it("sugerencias-y-valoracion AC12 the owner writes a guia with cupo, gastado and an iOS 0/1 deleted flag", async () => {
    const key = "guia-1";
    await assertSucceeds(
      ownerDb()
        .ref(userPath(`db/guias/${key}`))
        .set(syncRecord(key, { deleted: 1, cupo: 1000, gastado: 650, ajusteGastado: 0, ajusteAnio: 2026 })),
    );
  });

  it("sugerencias-y-valoracion AC12 the owner writes a compra with unidades", async () => {
    const key = "compra-1";
    await assertSucceeds(ownerDb().ref(userPath(`db/compras/${key}`)).set(syncRecord(key, { unidades: 50 })));
  });

  it("sugerencias-y-valoracion AC12 the owner bumps db/_meta/format_version", async () => {
    await assertSucceeds(ownerDb().ref(userPath("db/_meta/format_version")).set(2));
  });

  it("sugerencias-y-valoracion AC12 the 3.x ads_removed flag can be set and cleared by its owner", async () => {
    await assertSucceeds(ownerDb().ref(userPath("settings/ads_removed")).set(true));
    await assertSucceeds(ownerDb().ref(userPath("settings/ads_removed")).remove());
  });

  it("sugerencias-y-valoracion AC12 the owner reads their own data", async () => {
    await assertSucceeds(ownerDb().ref(`users/${OWNER}`).get());
  });

  it("sugerencias-y-valoracion AC12 a guia with cupo 0 is rejected", async () => {
    const key = "guia-0";
    await assertFails(ownerDb().ref(userPath(`db/guias/${key}`)).set(syncRecord(key, { cupo: 0 })));
  });

  it("sugerencias-y-valoracion AC12 a record whose syncId does not match its key is rejected", async () => {
    await assertFails(ownerDb().ref(userPath("db/licencias/k1")).set(syncRecord("k2")));
  });

  it("sugerencias-y-valoracion AC12 another user cannot write the owner's data", async () => {
    await assertFails(otherDb().ref(userPath("db/licencias/k1")).set(syncRecord("k1")));
    await assertFails(otherDb().ref(userPath("settings/ads_removed")).set(true));
  });

  it("sugerencias-y-valoracion AC12 another user cannot read the owner's data", async () => {
    await assertFails(otherDb().ref(`users/${OWNER}`).get());
  });

  it("sugerencias-y-valoracion AC12 a signed-out client can neither read nor write", async () => {
    const anonymous = env.unauthenticatedContext().database();
    await assertFails(anonymous.ref(`users/${OWNER}`).get());
    await assertFails(anonymous.ref(userPath("db/licencias/k1")).set(syncRecord("k1")));
  });
});

describe("writes outside users/{uid}/db (R1)", () => {
  it("sugerencias-y-valoracion AC12 the owner cannot write an unknown path outside db", async () => {
    await assertFails(ownerDb().ref(userPath("notes")).set("hola"));
    await assertFails(ownerDb().ref(`users/${OWNER}`).set({ db: {} }));
  });

  it("sugerencias-y-valoracion AC12 the owner cannot delete the whole user node", async () => {
    await assertFails(ownerDb().ref(`users/${OWNER}`).remove());
  });

  it.each(["email", "pass", "settings/ads"])(
    "sugerencias-y-valoracion AC12 the 1.x/2.x path %s is no longer accepted",
    async (legacyPath) => {
      await assertFails(ownerDb().ref(userPath(legacyPath)).set("legacy"));
    },
  );

  it("sugerencias-y-valoracion AC12 the 3.x ads_removed flag must be a boolean", async () => {
    await assertFails(ownerDb().ref(userPath("settings/ads_removed")).set("yes"));
  });
});
