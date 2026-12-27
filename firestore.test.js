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

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfile(uid, overrides = {}) {
  const nowPast = new Date(Date.now() - 5000);
  return {
    userId: uid,
    displayName: "PipMaster",
    bestScore: 0,
    totalCoins: 0,
    totalRuns: 0,
    selectedCharacterId: "pip",
    unlockedCharacterIds: ["pip"],
    musicEnabled: true,
    sfxEnabled: true,
    createdAt: nowPast,
    updatedAt: nowPast,
    ...overrides,
  };
}

function validLeaderboardEntry(uid, overrides = {}) {
  return {
    userId: uid,
    displayName: "PipMaster",
    bestScore: 42,
    selectedCharacterId: "pip",
    updatedAt: new Date(Date.now() - 2000),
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

test("Unauthenticated user: denied read and write on users and leaderboard", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID))
  );
  await assertFails(
    unauthDb
      .collection("leaderboard")
      .where("bestScore", ">=", 0)
      .orderBy("bestScore", "desc")
      .limit(50)
      .get()
  );
  await assertFails(
    unauthDb
      .collection("leaderboard")
      .doc(ALICE_UID)
      .set(validLeaderboardEntry(ALICE_UID))
  );
});

test("PlayerProfile: owner can create, read, and partially update progress", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const profileRef = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(profileRef.set(validProfile(ALICE_UID)));
  await assertSucceeds(profileRef.get());

  // Partial update after a run + character unlock
  await assertSucceeds(
    profileRef.update({
      bestScore: 28,
      totalCoins: 55,
      totalRuns: 3,
      selectedCharacterId: "berry",
      unlockedCharacterIds: ["pip", "berry"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Audio toggle update
  await assertSucceeds(
    profileRef.update({
      musicEnabled: false,
      sfxEnabled: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("PlayerProfile: rejects cross-user access, ghost fields, @DocumentId id, regressions, and invalid characters", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(BOB_UID).set(validProfile(BOB_UID, { bestScore: 10, totalRuns: 2 }));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Cross-user read/write blocked
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).update({ totalCoins: 999 })
  );

  // Create with @DocumentId `id` field blocked
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .set({ ...validProfile(ALICE_UID), id: ALICE_UID })
  );

  // Create with ghost field blocked
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .set({ ...validProfile(ALICE_UID), isAdmin: true })
  );

  // Create valid profile, then try invalid mutations
  const aliceRef = aliceDb.collection("users").doc(ALICE_UID);
  await assertSucceeds(aliceRef.set(validProfile(ALICE_UID, { bestScore: 50, totalRuns: 4 })));

  // Score regression blocked
  await assertFails(
    aliceRef.update({ bestScore: 10, updatedAt: new Date(Date.now() - 500) })
  );

  // Negative coins blocked
  await assertFails(
    aliceRef.update({ totalCoins: -5, updatedAt: new Date(Date.now() - 500) })
  );

  // Invalid character ID blocked
  await assertFails(
    aliceRef.update({
      selectedCharacterId: "hacker_dragon",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Mutating immutable createdAt blocked
  await assertFails(
    aliceRef.update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Future timestamp blocked
  await assertFails(
    aliceRef.update({
      totalCoins: 5,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Leaderboard: signed-in players can query top 50, write only own entry, and never regress score", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb
      .collection("leaderboard")
      .doc(ALICE_UID)
      .set(validLeaderboardEntry(ALICE_UID, { bestScore: 42 }))
  );
  await assertSucceeds(
    bobDb
      .collection("leaderboard")
      .doc(BOB_UID)
      .set(validLeaderboardEntry(BOB_UID, { displayName: "ZuzuAce", bestScore: 88, selectedCharacterId: "zuzu" }))
  );

  // Exact Kotlin repository leaderboard query
  await assertSucceeds(
    aliceDb
      .collection("leaderboard")
      .where("bestScore", ">=", 0)
      .orderBy("bestScore", "desc")
      .limit(50)
      .get()
  );

  // Unbounded query without limit must fail
  await assertFails(
    aliceDb
      .collection("leaderboard")
      .where("bestScore", ">=", 0)
      .get()
  );

  // Cross-user leaderboard overwrite blocked
  await assertFails(
    aliceDb
      .collection("leaderboard")
      .doc(BOB_UID)
      .update({ bestScore: 0, updatedAt: new Date(Date.now() - 500) })
  );

  // Score regression blocked for owner too
  await assertFails(
    aliceDb
      .collection("leaderboard")
      .doc(ALICE_UID)
      .update({ bestScore: 10, updatedAt: new Date(Date.now() - 500) })
  );

  // Updating displayName and equipped character while preserving bestScore succeeds
  await assertSucceeds(
    aliceDb
      .collection("leaderboard")
      .doc(ALICE_UID)
      .update({
        displayName: "PipLegend",
        bestScore: 42,
        selectedCharacterId: "mochi",
        updatedAt: new Date(Date.now() - 500),
      })
  );
});
