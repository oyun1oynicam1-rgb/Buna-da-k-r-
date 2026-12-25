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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("rooms").where("status", "==", "LIVE").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("moments").where("status", "==", "ACTIVE").get());
});

test("User profile enforces ownership, PII isolation, and role non-escalation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      numericVoraId: "849201",
      displayName: "Alice",
      bio: "Voice host",
      avatarKey: "hero",
      frameStyle: "AURORA",
      vipLevel: 0,
      aristocracyTier: "NONE",
      coins: 1200,
      diamonds: 0,
      followersCount: 0,
      followingCount: 0,
      role: "USER",
      status: "ACTIVE",
      language: "tr",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Self-escalation to ADMIN blocked
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "ADMIN",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Private PII doc isolated from other users
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("private").doc("account").set({
      userId: ALICE_UID,
      email: "alice@example.com",
      notifyMessages: true,
      notifyLikes: true,
      notifyRooms: true,
      audioQuality: "HIGH",
      darkTheme: true,
      kvkkAccepted: true,
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("private").doc("account").get());
});

test("Voice rooms align with Kotlin queries and protect moderation status", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("rooms").doc("room_1").set({
      ownerId: ALICE_UID,
      ownerName: "Alice",
      title: "Gece Sohbeti",
      topic: "Müzik ve kahve",
      mode: "VOICE",
      coverKey: "cafe",
      locked: false,
      privacyHidden: false,
      inviteCode: "VORA77",
      onlineCount: 1,
      status: "LIVE",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(bobDb.collection("rooms").where("status", "==", "LIVE").get());
  await assertFails(bobDb.collection("rooms").get());
  await assertFails(
    bobDb.collection("rooms").doc("room_1").update({
      status: "BANNED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Direct conversations isolate access to memberUids", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_789").firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("conversations").doc("conv_ab").set({
      memberUids: [ALICE_UID, BOB_UID],
      peerDisplayName: "Bob",
      lastMessage: "Selam!",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(bobDb.collection("conversations").doc("conv_ab").get());
  await assertFails(charlieDb.collection("conversations").doc("conv_ab").get());
});
