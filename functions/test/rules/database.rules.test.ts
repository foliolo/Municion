import { readFileSync } from "node:fs";
import { fileURLToPath } from "node:url";
import {
  assertFails,
  assertSucceeds,
  initializeTestEnvironment,
  type RulesTestEnvironment,
} from "@firebase/rules-unit-testing";
import firebase from "firebase/compat/app";
import "firebase/compat/database";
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

  // Older clients wrote outside db/; any such path is now rejected, so generic ones prove it.
  it.each(["legacyProfileField", "legacyAdsFlag", "settings/legacyAdsFlag"])(
    "sugerencias-y-valoracion AC12 an older client's path %s outside db is no longer accepted",
    async (legacyPath) => {
      await assertFails(ownerDb().ref(userPath(legacyPath)).set("legacy"));
    },
  );

  it("sugerencias-y-valoracion AC12 the 3.x ads_removed flag must be a boolean", async () => {
    await assertFails(ownerDb().ref(userPath("settings/ads_removed")).set("yes"));
  });
});

// ----- Feedback (sugerencias-y-valoracion) -----

const serverTimestamp = () => firebase.database.ServerValue.TIMESTAMP;

const technicalFields = {
  platform: "android",
  appVersion: "4.2.0",
  appBuild: "48",
  osVersion: "15",
  deviceModel: "Google Pixel 8",
};

/** The multi-path update the app sends to `users/{uid}`: the message and the throttle stamp together. */
function feedbackUpdate(
  key: string,
  fields: Record<string, unknown> = {},
  options: { technical?: boolean; lastAt?: unknown } = {},
): Record<string, unknown> {
  const message: Record<string, unknown> = {
    type: "suggestion",
    message: "Me gustaría exportar las compras a CSV",
    createdAt: serverTimestamp(),
    locale: "es-ES",
    ...(options.technical === false ? {} : technicalFields),
    ...fields,
  };
  const update: Record<string, unknown> = {};
  for (const [name, value] of Object.entries(message)) {
    if (value !== undefined) update[`feedback/${key}/${name}`] = value;
  }
  if (options.lastAt !== undefined) update["feedbackMeta/lastAt"] = options.lastAt;
  else update["feedbackMeta/lastAt"] = serverTimestamp();
  update["feedbackMeta/lastId"] = key;
  return update;
}

const sendAs = (db: ReturnType<typeof ownerDb>, update: Record<string, unknown>) =>
  db.ref(`users/${OWNER}`).update(update);

async function seed(path: string, value: unknown) {
  await env.withSecurityRulesDisabled(async (context) => {
    await context.database().ref(userPath(path)).set(value);
  });
}

describe("sending feedback", () => {
  it("sugerencias-y-valoracion AC4 AC3 the owner sends a message with technical data in one update", async () => {
    await assertSucceeds(sendAs(ownerDb(), feedbackUpdate("k1")));
  });

  it("sugerencias-y-valoracion AC4 AC3 the owner sends a message without technical data", async () => {
    await assertSucceeds(sendAs(ownerDb(), feedbackUpdate("k1", {}, { technical: false })));
  });

  it("sugerencias-y-valoracion AC4 the owner reads their own messages", async () => {
    await sendAs(ownerDb(), feedbackUpdate("k1"));
    await assertSucceeds(ownerDb().ref(userPath("feedback")).get());
  });

  it("sugerencias-y-valoracion AC7 a message can be sent again a minute after the last one", async () => {
    await seed("feedbackMeta/lastAt", Date.now() - 61_000);
    await assertSucceeds(sendAs(ownerDb(), feedbackUpdate("k2")));
  });
});

describe("rejected feedback", () => {
  it("sugerencias-y-valoracion AC7 nobody writes in another user's account", async () => {
    await assertFails(sendAs(otherDb(), feedbackUpdate("k1")));
  });

  it("sugerencias-y-valoracion AC7 nobody reads another user's messages", async () => {
    await seed("feedback/k1", { type: "bug", message: "Un mensaje de prueba", createdAt: 1, locale: "es" });
    await assertFails(otherDb().ref(userPath("feedback")).get());
    await assertFails(otherDb().ref(userPath("feedback/k1")).get());
  });

  it.each<[string, Record<string, unknown>]>([
    ["an unknown type", { type: "praise" }],
    ["a type that is not a string", { type: 1 }],
    ["a 9-character message", { message: "123456789" }],
    ["a 2001-character message", { message: "a".repeat(2001) }],
    ["a message that is not a string", { message: 1234567890 }],
    ["a client clock in createdAt", { createdAt: 1_765_000_000_000 }],
    ["an empty locale", { locale: "" }],
    ["a 65-character locale", { locale: "x".repeat(65) }],
    ["an unknown platform", { platform: "windows" }],
    ["an empty appVersion", { appVersion: "" }],
    ["a 65-character appBuild", { appBuild: "1".repeat(65) }],
    ["an osVersion that is not a string", { osVersion: 15 }],
    ["a 65-character deviceModel", { deviceModel: "m".repeat(65) }],
    ["an extra field", { rating: "5" }],
    ["a missing type", { type: undefined }],
    ["a missing message", { message: undefined }],
    ["a missing createdAt", { createdAt: undefined }],
    ["a missing locale", { locale: undefined }],
  ])("sugerencias-y-valoracion AC7 a message with %s is rejected", async (_name, fields) => {
    await assertFails(sendAs(ownerDb(), feedbackUpdate("k1", fields)));
  });

  it("sugerencias-y-valoracion AC7 a message without the throttle stamp of the same write is rejected", async () => {
    const update = feedbackUpdate("k1");
    delete update["feedbackMeta/lastAt"];
    await assertFails(sendAs(ownerDb(), update));
  });

  it("sugerencias-y-valoracion AC7 a throttle stamp from the client clock is rejected", async () => {
    await assertFails(sendAs(ownerDb(), feedbackUpdate("k1", {}, { lastAt: Date.now() })));
  });

  it("sugerencias-y-valoracion AC7 a sent message cannot be edited", async () => {
    await seed("feedback/k1", { type: "bug", message: "Un mensaje de prueba", createdAt: 1, locale: "es" });
    await assertFails(ownerDb().ref(userPath("feedback/k1/message")).set("Otro texto distinto"));
    await assertFails(sendAs(ownerDb(), feedbackUpdate("k1")));
  });

  it("sugerencias-y-valoracion AC7 a sent message cannot be deleted", async () => {
    await seed("feedback/k1", { type: "bug", message: "Un mensaje de prueba", createdAt: 1, locale: "es" });
    await assertFails(ownerDb().ref(userPath("feedback/k1")).remove());
    await assertFails(ownerDb().ref(userPath("feedback")).remove());
  });

  it("sugerencias-y-valoracion AC7 the throttle stamp cannot be deleted", async () => {
    await seed("feedbackMeta/lastAt", Date.now() - 120_000);
    await assertFails(ownerDb().ref(userPath("feedbackMeta/lastAt")).remove());
    await assertFails(ownerDb().ref(userPath("feedbackMeta")).remove());
  });

  it("sugerencias-y-valoracion AC7 a second message within a minute is rejected", async () => {
    await seed("feedbackMeta/lastAt", Date.now() - 10_000);
    await assertFails(sendAs(ownerDb(), feedbackUpdate("k2")));
  });

  it("sugerencias-y-valoracion AC7 a message that lastId does not name is rejected", async () => {
    const update = feedbackUpdate("k1");
    delete update["feedbackMeta/lastId"];
    await assertFails(sendAs(ownerDb(), update));
    await assertFails(sendAs(ownerDb(), { ...feedbackUpdate("k1"), "feedbackMeta/lastId": "k9" }));
  });

  it("sugerencias-y-valoracion AC7 lastId cannot change without a fresh throttle stamp", async () => {
    await seed("feedbackMeta/lastAt", Date.now() - 120_000);
    await assertFails(ownerDb().ref(userPath("feedbackMeta/lastId")).set("k9"));
  });

  it("sugerencias-y-valoracion AC7 two messages in one write are rejected", async () => {
    await assertFails(sendAs(ownerDb(), { ...feedbackUpdate("k1"), ...feedbackUpdate("k2") }));
  });

  it("sugerencias-y-valoracion AC7 nothing else can be written under feedbackMeta", async () => {
    await assertFails(ownerDb().ref(userPath("feedbackMeta/count")).set(1));
  });
});
