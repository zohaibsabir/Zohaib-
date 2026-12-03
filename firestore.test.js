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

function validProfile(uid, ts) {
  return {
    userId: uid,
    name: "Ayesha",
    ageRange: "18-24",
    englishLevel: "B1",
    estimatedLevel: "B1",
    nativeLanguage: "Urdu",
    mainGoal: "Speaking fluency",
    dailyGoalMinutes: 15,
    explanationLanguage: "UR",
    onboardingDone: true,
    currentStreak: 1,
    longestStreak: 1,
    totalPracticeDays: 1,
    totalMinutesPracticed: 10,
    minutesPracticedToday: 10,
    lastPracticeDate: "2026-12-03",
    weeklyMinutes: [0, 0, 10, 0, 0, 0, 0],
    latestSpeakingScore: 76,
    wordsLearnedCount: 5,
    lessonsCompletedCount: 1,
    planSummary: "Focus on past tense verbs and daily office speaking.",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validSession(uid, ts) {
  return {
    userId: uid,
    mode: "SPEAKING",
    topic: "Office conversation",
    overallScore: 78,
    grammarScore: 74,
    vocabularyScore: 80,
    fluencyScore: 82,
    structureScore: 75,
    pronunciationScore: 76,
    confidenceScore: 81,
    estimatedLevel: "B1",
    durationMinutes: 6,
    tips: ["Use past tense for completed actions.", "Add linking phrases like 'however'."],
    summaryFeedback: "Natural tone and clear responses.",
    createdAt: ts,
  };
}

function validWord(uid, ts) {
  return {
    userId: uid,
    word: "Profession",
    pronunciation: "/prəˈfeʃ.ən/",
    englishMeaning: "A paid occupation that requires training or skill.",
    urduMeaning: "Pesha / Rozgar",
    exampleSentence: "Software engineering is a rewarding profession.",
    difficultyLevel: "B1",
    mastered: false,
    practiceCount: 1,
    createdAt: ts,
    updatedAt: ts,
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

test("Unauthenticated user cannot read or write user profile, sessions, vocab, or config", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);

  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, ts)));
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("sessions").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("vocabulary").get());
  await assertFails(unauth.collection("app_config").doc("subscription").get());
});

test("Authenticated owner can create and partially update profile; rejects ghost fields & immutable changes", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, created))
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      explanationLanguage: "EN",
      dailyGoalMinutes: 30,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt update
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field (Shadow Update Test)
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      dailyGoalMinutes: 10,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Cross-user isolation: Alice cannot read or modify Bob's profile, sessions, or vocabulary", async () => {
  const created = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.collection("users").doc(BOB_UID).set(validProfile(BOB_UID, created));
    await adminDb.collection("users").doc(BOB_UID).collection("sessions").doc("s1").set(validSession(BOB_UID, created));
    await adminDb.collection("users").doc(BOB_UID).collection("vocabulary").doc("w1").set(validWord(BOB_UID, created));
  });

  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(alice.collection("users").get());
  await assertFails(alice.collection("users").doc(BOB_UID).get());
  await assertFails(alice.collection("users").doc(BOB_UID).update({ name: "Hijacked", updatedAt: new Date(Date.now() - 1000) }));
  await assertFails(alice.collection("users").doc(BOB_UID).collection("sessions").get());
  await assertFails(alice.collection("users").doc(BOB_UID).collection("vocabulary").get());
});

test("Sessions and vocabulary subcollections enforce ownership, schema, and @DocumentId absence", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  // Valid session create & list
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("sessions").doc("sess_1").set(validSession(ALICE_UID, ts))
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("sessions").get()
  );

  // Session update is forbidden (immutable score record)
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("sessions").doc("sess_1").update({ overallScore: 100 })
  );

  // Reject extra `id` field when @DocumentId is used
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("vocabulary").doc("word_bad").set({
      ...validWord(ALICE_UID, ts),
      id: "word_bad",
    })
  );

  // Valid vocabulary create, list, partial update, delete
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("vocabulary").doc("word_1").set(validWord(ALICE_UID, ts))
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("vocabulary").get()
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("vocabulary").doc("word_1").update({
      mastered: true,
      practiceCount: 2,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("vocabulary").doc("word_1").delete()
  );
});

test("Subscription config is read-only for authenticated users and rejects client writes", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("app_config").doc("subscription").set({
      monthlyPriceUsd: 4.99,
      yearlyPriceUsd: 39.99,
      monthlyProductId: "speakmate_pro_monthly",
      yearlyProductId: "speakmate_pro_yearly",
      freeDailyMinutes: 10,
      freeMaxWords: 25,
      yearlyDiscountLabel: "Save 33%",
    });
  });

  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(alice.collection("app_config").doc("subscription").get());
  await assertFails(alice.collection("app_config").get());
  await assertFails(alice.collection("app_config").doc("subscription").update({ monthlyPriceUsd: 0.01 }));
  await assertFails(alice.collection("app_config").doc("other").get());
});
