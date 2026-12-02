const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_pilot_001";
const BOB_UID = "bob_pilot_002";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    displayName: "قائد النجوم",
    coins: 0,
    fireRateLevel: 1,
    damageLevel: 1,
    highScore: 0,
    highestWave: 1,
    totalEnemiesDestroyed: 0,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user: cannot read, list, or write player profiles", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );
});

test("Authenticated owner: valid Kotlin create payload succeeds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );
});

test("Authenticated owner: rejects shadow/ghost fields, extra id field, negative coins, or future timestamp", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .set(validProfilePayload(ALICE_UID, { isAdmin: true }))
  );

  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .set(validProfilePayload(ALICE_UID, { id: ALICE_UID }))
  );

  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .set(validProfilePayload(ALICE_UID, { coins: -5 }))
  );

  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .set(validProfilePayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000) }))
  );
});

test("Cross-user isolation: Bob cannot read, list, create, update, or delete Alice's profile", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).set(validProfilePayload(BOB_UID))
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({ coins: 9999, updatedAt: new Date(Date.now() - 500) })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).delete());
});

test("Action 1: record battle run rewards succeeds and blocks sneaky level/immutable mutations", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context
      .firestore()
      .collection("users")
      .doc(ALICE_UID)
      .set(validProfilePayload(ALICE_UID, { createdAt: created, updatedAt: created, coins: 100 }));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Valid run reward update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 220,
      highScore: 4500,
      highestWave: 4,
      totalEnemiesDestroyed: 38,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject sneaky fireRateLevel bump during reward update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 300,
      fireRateLevel: 2,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject mutating immutable createdAt
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 300,
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Actions 2 & 3: weapon upgrades deduct coins and increment level by exactly 1", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context
      .firestore()
      .collection("users")
      .doc(ALICE_UID)
      .set(validProfilePayload(ALICE_UID, { createdAt: created, updatedAt: created, coins: 500 }));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Upgrade Fire Rate (1 -> 2, spend 50 coins)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 450,
      fireRateLevel: 2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Upgrade Damage Power (1 -> 2, spend 60 coins)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 390,
      damageLevel: 2,
      updatedAt: new Date(Date.now() - 800),
    })
  );

  // Reject free upgrade (coins did not decrease)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 390,
      fireRateLevel: 3,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject skipping levels (+2)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 200,
      fireRateLevel: 4,
      updatedAt: new Date(Date.now() - 400),
    })
  );
});
