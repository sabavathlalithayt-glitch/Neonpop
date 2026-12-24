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

function validProfile(uid, now) {
  return {
    userId: uid,
    displayName: "Neon Player",
    email: "player@example.com",
    coins: 100,
    highestUnlockedLevel: 1,
    fireballsOwned: 0,
    bombsOwned: 0,
    unlockedSkins: ["neon_default"],
    equippedSkinId: "neon_default",
    musicMuted: false,
    sfxMuted: false,
    totalWins: 0,
    totalAdsWatched: 0,
    createdAt: now,
    updatedAt: now,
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

test("Unauthenticated user cannot read or write user data", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, now)));
});

test("Owner can create valid profile, win round (+35), watch ad (+20), buy fireball (50), and save level score", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const later = new Date(Date.now() - 1000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, created)));

  // Win round: +35 coins, unlock level 2
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 135,
      highestUnlockedLevel: 2,
      totalWins: 1,
      updatedAt: later,
    })
  );

  // Watch ad: +20 coins
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 155,
      totalAdsWatched: 1,
      lastAdRewardAt: later,
      updatedAt: later,
    })
  );

  // Buy fireball: -50 coins, +1 fireball
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 105,
      fireballsOwned: 1,
      updatedAt: later,
    })
  );

  // Save level score
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("levelScores").doc("level_1").set({
      userId: ALICE_UID,
      levelNumber: 1,
      stars: 3,
      highScore: 1200,
      createdAt: created,
      updatedAt: later,
    })
  );

  // List subcollection
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("levelScores").get()
  );
});

test("Coin forging and cross-user access are denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ...validProfile(ALICE_UID, created),
      coins: 99999,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, created)));

  // Arbitrary coin jump denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 5000,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read & write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ coins: 10, updatedAt: created }));
});

test("UPI coin order validates exact pack pairing, UPI ID, and PENDING status", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Valid order
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("coinOrders").doc("ord_1").set({
      userId: ALICE_UID,
      packId: "pack_50",
      amountInr: 50,
      coinsRequested: 500,
      upiId: "9347718394@fam",
      utrReference: "435612349876",
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Self-approval denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("coinOrders").doc("ord_2").set({
      userId: ALICE_UID,
      packId: "pack_50",
      amountInr: 50,
      coinsRequested: 500,
      upiId: "9347718394@fam",
      utrReference: "435612349877",
      status: "APPROVED",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Mismatched price/coins denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("coinOrders").doc("ord_3").set({
      userId: ALICE_UID,
      packId: "pack_5",
      amountInr: 5,
      coinsRequested: 1000,
      upiId: "9347718394@fam",
      utrReference: "435612349878",
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Immutable order update denied
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("coinOrders").doc("ord_1").update({
      status: "APPROVED",
    })
  );
});

test("Level score accepts level 200 and rejects level 201", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("levelScores").doc("level_200").set({
      userId: ALICE_UID,
      levelNumber: 200,
      stars: 3,
      highScore: 4500,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("levelScores").doc("level_201").set({
      userId: ALICE_UID,
      levelNumber: 201,
      stars: 3,
      highScore: 4500,
      createdAt: now,
      updatedAt: now,
    })
  );
});
