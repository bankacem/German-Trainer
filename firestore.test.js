const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_learner_1";
const BOB_UID = "bob_learner_2";
const OWNER_UID = "owner_dhaichione_uid";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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

test("Unauthenticated user cannot read or write /users/{userId}", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Unauthorized",
      xp: 0,
      streakDays: 1,
      lastActiveDate: "2026-11-18",
      completedWordIds: [],
      completedUnitsCount: 0,
      totalQuizzesTaken: 0,
      bestQuizScore: 0,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Authenticated owner: valid Kotlin create & partial update payloads succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Mirror UserProgressFirestoreRepository create payload (no @DocumentId `id` field)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Amina Learner",
      email: "amina@example.com",
      xp: 45,
      streakDays: 3,
      lastActiveDate: "2026-11-18",
      completedWordIds: [101, 102, 103],
      completedUnitsCount: 0,
      totalQuizzesTaken: 1,
      bestQuizScore: 8,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Mirror partial update payload preserving userId & createdAt
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      xp: 60,
      streakDays: 4,
      completedWordIds: [101, 102, 103, 104],
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Rejects immutable field changes, shadow fields, @DocumentId id field, and future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  // Reject extra ghost field (Shadow Update test)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      xp: 10,
      streakDays: 1,
      lastActiveDate: "2026-11-18",
      completedWordIds: [],
      completedUnitsCount: 0,
      totalQuizzesTaken: 0,
      bestQuizScore: 0,
      isAdmin: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject including @DocumentId `id` key in body
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      id: ALICE_UID,
      userId: ALICE_UID,
      displayName: "Alice",
      xp: 10,
      streakDays: 1,
      lastActiveDate: "2026-11-18",
      completedWordIds: [],
      completedUnitsCount: 0,
      totalQuizzesTaken: 0,
      bestQuizScore: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject tampered future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      xp: 10,
      streakDays: 1,
      lastActiveDate: "2026-11-18",
      completedWordIds: [],
      completedUnitsCount: 0,
      totalQuizzesTaken: 0,
      bestQuizScore: 0,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: created,
    })
  );

  // Seed valid doc then reject immutable createdAt mutation
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      xp: 10,
      streakDays: 1,
      lastActiveDate: "2026-11-18",
      completedWordIds: [],
      completedUnitsCount: 0,
      totalQuizzesTaken: 0,
      bestQuizScore: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Cross-user isolation: Alice cannot read, list, update, or delete Bob's progress", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      email: "bob@example.com",
      xp: 120,
      streakDays: 5,
      lastActiveDate: "2026-11-18",
      completedWordIds: [101],
      completedUnitsCount: 0,
      totalQuizzesTaken: 2,
      bestQuizScore: 9,
      createdAt: new Date(Date.now() - 10000),
      updatedAt: new Date(Date.now() - 10000),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).update({
      xp: 9999,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(aliceDb.collection("users").doc(BOB_UID).delete());
});

test("Private daily list: verified owner (Dhaichione@gmail.com) can create, list, update, and delete", async () => {
  const ownerDb = testEnv
    .authenticatedContext(OWNER_UID, {
      email: "Dhaichione@gmail.com",
      email_verified: true,
    })
    .firestore();
  const created = new Date(Date.now() - 10000);
  const colRef = ownerDb.collection("users").doc(OWNER_UID).collection("privateDailySentences");

  // Empty list query matches repository observePrivateSentences()
  await assertSucceeds(colRef.orderBy("orderIndex", "asc").get());

  // Seed / add item (no @DocumentId id field)
  await assertSucceeds(
    colRef.doc("daily_01").set({
      userId: OWNER_UID,
      germanText: "Ich fahre einen Lkw.",
      arabicTranslation: "أنا أقود شاحنة.",
      focusWord: "einen Lkw",
      stableWordId: 900001,
      orderIndex: 1,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(colRef.doc("daily_01").get());
  await assertSucceeds(colRef.orderBy("orderIndex", "asc").get());

  // Partial edit
  await assertSucceeds(
    colRef.doc("daily_01").update({
      germanText: "Ich fahre heute einen Lkw.",
      arabicTranslation: "أنا أقود شاحنة اليوم.",
      focusWord: "einen Lkw",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable stableWordId mutation
  await assertFails(
    colRef.doc("daily_01").update({
      stableWordId: 900099,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject shadow field on create
  await assertFails(
    colRef.doc("daily_02").set({
      userId: OWNER_UID,
      germanText: "Ich trinke Wasser.",
      arabicTranslation: "أنا أشرب الماء.",
      focusWord: "Wasser",
      stableWordId: 900002,
      orderIndex: 2,
      isPublic: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(colRef.doc("daily_01").delete());
});

test("Private daily list: non-owner emails, unverified email spoofing, and unauthenticated requests fail", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context
      .firestore()
      .collection("users")
      .doc(OWNER_UID)
      .collection("privateDailySentences")
      .doc("daily_01")
      .set({
        userId: OWNER_UID,
        germanText: "Ich fahre einen Lkw.",
        arabicTranslation: "أنا أقود شاحنة.",
        focusWord: "einen Lkw",
        stableWordId: 900001,
        orderIndex: 1,
        createdAt: new Date(Date.now() - 10000),
        updatedAt: new Date(Date.now() - 10000),
      });
  });

  const created = new Date(Date.now() - 5000);

  // 1. Another verified Google user cannot access owner's list OR even create one under their own UID
  const otherUserDb = testEnv
    .authenticatedContext(ALICE_UID, {
      email: "alice@gmail.com",
      email_verified: true,
    })
    .firestore();

  await assertFails(
    otherUserDb.collection("users").doc(OWNER_UID).collection("privateDailySentences").get()
  );
  await assertFails(
    otherUserDb
      .collection("users")
      .doc(OWNER_UID)
      .collection("privateDailySentences")
      .doc("daily_01")
      .get()
  );
  await assertFails(
    otherUserDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("privateDailySentences")
      .doc("daily_01")
      .set({
        userId: ALICE_UID,
        germanText: "Ich bin Fahrer.",
        arabicTranslation: "أنا سائق.",
        focusWord: "Fahrer",
        stableWordId: 900001,
        orderIndex: 1,
        createdAt: created,
        updatedAt: created,
      })
  );
  await assertFails(
    otherUserDb.collection("users").doc(ALICE_UID).collection("privateDailySentences").get()
  );

  // 2. Spoofed unverified email token matching dhaichione@gmail.com must fail
  const spoofedDb = testEnv
    .authenticatedContext(OWNER_UID, {
      email: "dhaichione@gmail.com",
      email_verified: false,
    })
    .firestore();
  await assertFails(
    spoofedDb.collection("users").doc(OWNER_UID).collection("privateDailySentences").get()
  );
  await assertFails(
    spoofedDb
      .collection("users")
      .doc(OWNER_UID)
      .collection("privateDailySentences")
      .doc("daily_02")
      .set({
        userId: OWNER_UID,
        germanText: "Der Bus kommt.",
        arabicTranslation: "الحافلة قادمة.",
        focusWord: "Der Bus",
        stableWordId: 900002,
        orderIndex: 2,
        createdAt: created,
        updatedAt: created,
      })
  );

  // 3. Unauthenticated context fails
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(OWNER_UID).collection("privateDailySentences").get()
  );
});
