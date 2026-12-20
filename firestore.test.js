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
const ROOM_HASH = "rm_a1b2c3d4e5f60718293a4b5c6d7e8f90";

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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("notes").get());
  await assertFails(unauthDb.collection("chatRooms").doc(ROOM_HASH).get());
  await assertFails(
    unauthDb
      .collection("chatRooms")
      .doc(ROOM_HASH)
      .collection("messages")
      .where("roomId", "==", ROOM_HASH)
      .get()
  );
});

test("Owner can create and update user profile; role escalation is rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      username: "fatima",
      displayName: "فاطمة",
      passwordHash: "a".repeat(64),
      passwordSalt: "salt123456",
      recoveryQuestion: "ما اسم أول مكان التقينا فيه؟",
      recoveryAnswerHash: "b".repeat(64),
      role: "user",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "فاطمة الغالية",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject role escalation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read rejected
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
});

test("Personal subcollections enforce strict ownership, schema, and timestamp immutability", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Note create & partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").set({
      userId: ALICE_UID,
      title: "رسالة صغيرة",
      content: "كل لحظة معك حكاية حب لاتنتهي",
      colorHex: "#3D1631",
      pinned: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").update({
      pinned: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Reject @DocumentId `id` injection
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_2").set({
      id: "note_2",
      userId: ALICE_UID,
      title: "Bad",
      content: "Should fail",
      colorHex: "#3D1631",
      pinned: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  // Reject cross-user list
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("notes").get());
  // Owner list succeeds
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("notes").get());

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_bad").set({
      userId: ALICE_UID,
      title: "Future",
      priority: "HIGH",
      category: "حب",
      completed: false,
      dueDateIso: "2026-12-20",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: now,
    })
  );

  // Valid Task
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").set({
      userId: ALICE_UID,
      title: "إرسال رسالة صباحية",
      priority: "HIGH",
      category: "يومي",
      completed: false,
      dueDateIso: "2026-12-20",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid App Customization (Admin Panel)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("appSettings").doc("main").set({
      userId: ALICE_UID,
      appTitle: "MoFatForeverapp",
      welcomeTitle: "كل لحظة معك حكاية حب لاتنتهي",
      welcomeSubtitle: "عالمنا المميز",
      loveBanner: "أحبك دائماً",
      themePreset: "VELVET_ROSE",
      animationMode: "ALL",
      sectionTitles: { album: "ألبومنا" },
      hiddenSections: [],
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Secret-code chat rooms block global listing and allow paired code messaging", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Listing all chat rooms is strictly denied
  await assertFails(aliceDb.collection("chatRooms").get());

  // Alice creates room with hashed code ID
  await assertSucceeds(
    aliceDb.collection("chatRooms").doc(ROOM_HASH).set({
      roomId: ROOM_HASH,
      creatorId: ALICE_UID,
      title: "غرفتنا السرية",
      memberUids: [ALICE_UID],
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob joins room with same code hash
  await assertSucceeds(
    bobDb.collection("chatRooms").doc(ROOM_HASH).update({
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Alice posts message
  await assertSucceeds(
    aliceDb
      .collection("chatRooms")
      .doc(ROOM_HASH)
      .collection("messages")
      .doc("msg_1")
      .set({
        roomId: ROOM_HASH,
        senderId: ALICE_UID,
        senderName: "محمد",
        text: "كل عام وأنتِ بخير يا عمري",
        moodEmoji: "❤️",
        createdAt: now,
        updatedAt: now,
      })
  );

  // Bob reads room messages via exact roomId filter
  await assertSucceeds(
    bobDb
      .collection("chatRooms")
      .doc(ROOM_HASH)
      .collection("messages")
      .where("roomId", "==", ROOM_HASH)
      .get()
  );

  // Bob cannot edit or delete Alice's message
  await assertFails(
    bobDb
      .collection("chatRooms")
      .doc(ROOM_HASH)
      .collection("messages")
      .doc("msg_1")
      .update({
        text: "hacked",
        updatedAt: new Date(Date.now() - 500),
      })
  );
  await assertFails(
    bobDb
      .collection("chatRooms")
      .doc(ROOM_HASH)
      .collection("messages")
      .doc("msg_1")
      .delete()
  );

  // Alice can delete her own message
  await assertSucceeds(
    aliceDb
      .collection("chatRooms")
      .doc(ROOM_HASH)
      .collection("messages")
      .doc("msg_1")
      .delete()
  );
});
