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

function validHabitPayload(userId, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId,
    title: "Morning Meditation",
    cue: "After boiling the kettle",
    category: "MIND",
    accentKey: "VERMILION",
    targetDays: ["MON", "TUE", "WED", "THU", "FRI"],
    reminderEnabled: true,
    reminderHour: 7,
    reminderMinute: 30,
    completedDates: [],
    bestStreak: 0,
    totalCompletions: 0,
    archived: false,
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

test("Unauthenticated user cannot read or write habits or preferences", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("habits").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("habits")
      .doc("habit_1")
      .set(validHabitPayload(ALICE_UID))
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
});

test("Owner can create, list, toggle completion, update reminder, edit, archive, and delete habits", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const habitsCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("habits");

  // Empty collection list query must succeed
  await assertSucceeds(habitsCol.get());

  // Create matching Kotlin HabitRepository payload (NO @DocumentId id field)
  await assertSucceeds(habitsCol.doc("habit_1").set(validHabitPayload(ALICE_UID)));

  // List non-empty collection
  await assertSucceeds(habitsCol.get());

  // Toggle completion partial update
  await assertSucceeds(
    habitsCol.doc("habit_1").update({
      completedDates: ["2026-12-30"],
      bestStreak: 1,
      totalCompletions: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reminder partial update
  await assertSucceeds(
    habitsCol.doc("habit_1").update({
      reminderEnabled: false,
      reminderHour: 8,
      reminderMinute: 15,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Edit habit details partial update
  await assertSucceeds(
    habitsCol.doc("habit_1").update({
      title: "Quiet Breathing",
      cue: "Before opening laptop",
      category: "REST",
      accentKey: "FOREST",
      targetDays: ["MON", "WED", "FRI"],
      reminderEnabled: true,
      reminderHour: 9,
      reminderMinute: 0,
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Archive partial update
  await assertSucceeds(
    habitsCol.doc("habit_1").update({
      archived: true,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Delete habit
  await assertSucceeds(habitsCol.doc("habit_1").delete());
});

test("Cross-user isolation blocks reading, listing, modifying, and deleting another user's habits", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context
      .firestore()
      .collection("users")
      .doc(BOB_UID)
      .collection("habits")
      .doc("bob_habit")
      .set(validHabitPayload(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobHabits = aliceDb
    .collection("users")
    .doc(BOB_UID)
    .collection("habits");

  await assertFails(bobHabits.get());
  await assertFails(bobHabits.doc("bob_habit").get());
  await assertFails(
    bobHabits.doc("bob_habit").update({
      title: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobHabits.doc("bob_habit").delete());
});

test("Validation rejects shadow fields, @DocumentId id field, oversized text, invalid enums, future timestamps, and immutable field mutation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const habitsCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("habits");

  // Extra @DocumentId 'id' field rejected
  await assertFails(
    habitsCol.doc("habit_id_leak").set(validHabitPayload(ALICE_UID, { id: "habit_id_leak" }))
  );

  // Ghost shadow field rejected
  await assertFails(
    habitsCol.doc("habit_ghost").set(validHabitPayload(ALICE_UID, { isAdmin: true }))
  );

  // Oversized title (> 60 chars) rejected
  await assertFails(
    habitsCol.doc("habit_long").set(validHabitPayload(ALICE_UID, { title: "a".repeat(61) }))
  );

  // Invalid category rejected
  await assertFails(
    habitsCol.doc("habit_cat").set(validHabitPayload(ALICE_UID, { category: "OTHER" }))
  );

  // Invalid weekday rejected
  await assertFails(
    habitsCol.doc("habit_day").set(validHabitPayload(ALICE_UID, { targetDays: ["FUNDAY"] }))
  );

  // Future timestamp rejected
  await assertFails(
    habitsCol
      .doc("habit_future")
      .set(validHabitPayload(ALICE_UID, { createdAt: new Date(Date.now() + 60000) }))
  );

  // Valid seed for update tests
  await assertSucceeds(habitsCol.doc("habit_ok").set(validHabitPayload(ALICE_UID)));

  // Mutating createdAt rejected
  await assertFails(
    habitsCol.doc("habit_ok").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Mutating userId rejected
  await assertFails(
    habitsCol.doc("habit_ok").update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("User preferences enforces ownership and schema bounds without list access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      dailyGoal: 5,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("users").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      dailyGoal: 100,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
