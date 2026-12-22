const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("leaderboard").get());
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(
    db.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Anon",
      bestScore: 100,
      wins: 1,
      totalMatches: 1,
      skinId: "classic",
      favoriteMap: "CITY",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create and partially update their own user profile; cross-user blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      nickname: "Alice",
      coins: 250,
      unlockedSkinIds: ["classic"],
      selectedSkinId: "classic",
      selectedMapId: "CITY",
      selectedMode: "CLASSIC",
      bestScore: 0,
      wins: 0,
      totalMatches: 0,
      totalSwallowed: 0,
      soundEnabled: true,
      vibrationEnabled: true,
      useJoystick: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 400,
      bestScore: 320,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ coins: 9999 }));
  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Owner can write match history and list their own matches", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("matches").doc("m_1").set({
      mode: "CLASSIC",
      mapId: "CITY",
      rank: 1,
      score: 420,
      swallowed: 98,
      rivalsEaten: 3,
      coinsEarned: 190,
      createdAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("matches").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("matches").get());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("matches").doc("m_1").update({ score: 9999 })
  );
});

test("Global leaderboard: signed-in users can read all; only owner can write valid entry", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 4000);

  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      bestScore: 510,
      wins: 2,
      totalMatches: 4,
      skinId: "galaxy",
      favoriteMap: "CITY",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob can read leaderboard & query ordered by bestScore
  await assertSucceeds(
    bobDb.collection("leaderboard").orderBy("bestScore", "desc").limit(50).get()
  );

  // Bob cannot hijack Alice's entry
  await assertFails(
    bobDb.collection("leaderboard").doc(ALICE_UID).update({
      bestScore: 99999,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Future timestamp rejected
  await assertFails(
    bobDb.collection("leaderboard").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      bestScore: 100,
      wins: 0,
      totalMatches: 1,
      skinId: "classic",
      favoriteMap: "DESERT",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});
