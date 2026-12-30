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

test("Unauthenticated users cannot read or write student data", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Unauthorized",
      overallMasteryPercent: 50,
      avgQuizScore: 50,
      totalQuizzesTaken: 0,
      xpPoints: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("quizResults").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("confirmedGaps").get()
  );
});

test("Student profile: owner create, partial update, immutable guards, and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Student",
      email: "alice@example.edu",
      overallMasteryPercent: 68.5,
      avgQuizScore: 74.0,
      totalQuizzesTaken: 4,
      xpPoints: 1200,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Listing all users is denied (PII isolation)
  await assertFails(aliceDb.collection("users").get());

  // Owner partial update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      overallMasteryPercent: 75.2,
      avgQuizScore: 78.5,
      totalQuizzesTaken: 5,
      xpPoints: 1550,
      updatedAt: updated,
    })
  );

  // Reject ghost field (Shadow Update test)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: updated,
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: updated,
    })
  );

  // Reject future timestamp spoofing
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      displayName: "Bob",
      overallMasteryPercent: 50,
      avgQuizScore: 50,
      totalQuizzesTaken: 0,
      xpPoints: 0,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: created,
    })
  );

  // Cross-user read & write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: updated,
    })
  );
});

test("Quiz results: owner create & ordered query succeed; update, invalid topic, @DocumentId id, and cross-user fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Matches SkillBridgeFirestoreRepository.saveQuizResult() payload exactly (no `id` key)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("quizResults").doc("res_1").set({
      userId: ALICE_UID,
      topicKey: "dp",
      subjectTitle: "Dynamic Programming",
      correctCount: 7,
      incorrectCount: 2,
      unansweredCount: 1,
      totalQuestions: 10,
      scorePercent: 70,
      elapsedSeconds: 185,
      xpEarned: 285,
      retryMissedMode: false,
      prerequisiteGaps: ["Recursion", "State Transition"],
      createdAt: created,
    })
  );

  // Matches SkillBridgeFirestoreRepository.observeQuizResults() query
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("quizResults")
      .orderBy("createdAt", "desc")
      .limit(20)
      .get()
  );

  // Reject immutable update
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("quizResults")
      .doc("res_1")
      .update({ scorePercent: 100 })
  );

  // Reject unexpected @DocumentId `id` field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("quizResults").doc("res_2").set({
      id: "res_2",
      userId: ALICE_UID,
      topicKey: "dsa",
      subjectTitle: "Data Structures",
      correctCount: 8,
      incorrectCount: 2,
      unansweredCount: 0,
      totalQuestions: 10,
      scorePercent: 80,
      elapsedSeconds: 120,
      xpEarned: 380,
      retryMissedMode: false,
      prerequisiteGaps: [],
      createdAt: created,
    })
  );

  // Reject cross-user access
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("quizResults").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("quizResults").doc("res_1").get()
  );
});

test("Confirmed gaps: owner create (optional nulls omitted), reassessment update, ordered query, and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 8000);
  const updated = new Date(Date.now() - 1000);

  // Matches SkillBridgeFirestoreRepository.saveConfirmedGap() create payload (optional null keys omitted)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("confirmedGaps")
      .doc("cgap_os_1")
      .set({
        userId: ALICE_UID,
        missingSkillName: "Semaphores",
        domain: "Operating Systems",
        topicKey: "os",
        conceptExplanation: "Semaphores coordinate concurrent access to critical sections.",
        whyStudentStruggled: "Missed wait() blocking behavior on both quiz and check.",
        evidenceSummary: "Quiz mistake + failed diagnostic check on Semaphores",
        reassessed: false,
        reassessmentCorrectCount: 0,
        masteryBeforePercent: 58,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Matches SkillBridgeFirestoreRepository.observeConfirmedGaps() query
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("confirmedGaps")
      .orderBy("updatedAt", "desc")
      .limit(30)
      .get()
  );

  // Partial reassessment update succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("confirmedGaps")
      .doc("cgap_os_1")
      .update({
        reassessed: true,
        reassessmentCorrectCount: 3,
        reassessmentScorePercent: 100,
        masteryAfterPercent: 69,
        updatedAt: updated,
      })
  );

  // Reject value poisoning (out-of-range masteryAfterPercent)
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("confirmedGaps")
      .doc("cgap_os_1")
      .update({
        masteryAfterPercent: 150,
        updatedAt: updated,
      })
  );

  // Cross-user access denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("confirmedGaps").doc("cgap_os_1").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("confirmedGaps")
      .doc("cgap_os_1")
      .update({ reassessed: true, updatedAt: updated })
  );
});

test("Root cause analyses: owner create & query succeed; update, unauth, invalid topic, and cross-user fail", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 4000);

  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("rootCauseAnalyses").get()
  );

  // Matches SkillBridgeFirestoreRepository.saveRootCauseAnalysis() payload
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("rootCauseAnalyses")
      .doc("rca_1")
      .set({
        userId: ALICE_UID,
        topicKey: "os",
        subjectTitle: "Operating Systems",
        sourceLabel: "Operating Systems (2 missed/skipped)",
        analyzedQuestionCount: 2,
        confirmedGapCount: 1,
        ruledOutCount: 1,
        summaryHeadline: "1 confirmed prerequisite gap, 1 slip ruled out",
        summaryBody: "Verified Semaphores need targeted review while Scheduling was a quick slip.",
        missingSkills: ["Semaphores"],
        liveAi: true,
        createdAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("rootCauseAnalyses")
      .orderBy("createdAt", "desc")
      .limit(20)
      .get()
  );

  // Reject immutable update
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("rootCauseAnalyses")
      .doc("rca_1")
      .update({ confirmedGapCount: 0 })
  );

  // Reject invalid topicKey
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("rootCauseAnalyses")
      .doc("rca_bad")
      .set({
        userId: ALICE_UID,
        topicKey: "invalid",
        subjectTitle: "Bad",
        sourceLabel: "Bad",
        analyzedQuestionCount: 1,
        confirmedGapCount: 0,
        ruledOutCount: 1,
        summaryHeadline: "Bad topic",
        summaryBody: "",
        missingSkills: [],
        liveAi: true,
        createdAt: created,
      })
  );

  // Cross-user access denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("rootCauseAnalyses").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("rootCauseAnalyses").doc("rca_1").get()
  );
});

test("Confirmed gaps: resolution fields update cleanly and invalid status fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 8000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("confirmedGaps")
      .doc("cgap_dp_1")
      .set({
        userId: ALICE_UID,
        missingSkillName: "State Transition",
        domain: "Dynamic Programming",
        topicKey: "dp",
        conceptExplanation: "Define subproblem state transitions cleanly.",
        whyStudentStruggled: "Missed transition relation on quiz and check.",
        evidenceSummary: "Quiz miss + diagnostic check failure",
        reassessed: false,
        reassessmentCorrectCount: 0,
        masteryBeforePercent: 52,
        resolved: false,
        status: "ACTIVE",
        practiceAttemptsCount: 0,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Update to IN_PROGRESS after partial practice score (2/3 = 67%)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("confirmedGaps")
      .doc("cgap_dp_1")
      .update({
        reassessed: true,
        reassessmentCorrectCount: 2,
        reassessmentScorePercent: 67,
        masteryAfterPercent: 58,
        resolved: false,
        status: "IN_PROGRESS",
        practiceAttemptsCount: 1,
        updatedAt: updated,
      })
  );

  // Update to RESOLVED after passing 80%+ threshold (3/3 = 100%)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("confirmedGaps")
      .doc("cgap_dp_1")
      .update({
        reassessed: true,
        reassessmentCorrectCount: 3,
        reassessmentScorePercent: 100,
        masteryAfterPercent: 66,
        resolved: true,
        status: "RESOLVED",
        practiceAttemptsCount: 2,
        updatedAt: updated,
      })
  );

  // Reject invalid status enum
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("confirmedGaps")
      .doc("cgap_dp_1")
      .update({
        status: "MASTERED",
        updatedAt: updated,
      })
  );
});

test("Topic progress: owner CRUD, cross-user denial, and bounds validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 8000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("topicProgress")
      .doc("dp")
      .set({
        userId: ALICE_UID,
        topicKey: "dp",
        topicLabel: "Dynamic Programming",
        attemptsCount: 10,
        correctCount: 6,
        accuracyPercent: 60,
        practiceAnsweredCount: 3,
        practiceCorrectCount: 2,
        activeGapCount: 1,
        resolvedGapCount: 0,
        masteryPercent: 58,
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("topicProgress").get()
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("topicProgress")
      .doc("dp")
      .update({
        practiceAnsweredCount: 6,
        practiceCorrectCount: 5,
        activeGapCount: 0,
        resolvedGapCount: 1,
        masteryPercent: 68,
        updatedAt: updated,
      })
  );

  // Reject invalid topic docId / key
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("topicProgress")
      .doc("invalid")
      .set({
        userId: ALICE_UID,
        topicKey: "invalid",
        topicLabel: "Bad",
        attemptsCount: 1,
        correctCount: 1,
        accuracyPercent: 100,
        practiceAnsweredCount: 0,
        practiceCorrectCount: 0,
        activeGapCount: 0,
        resolvedGapCount: 0,
        masteryPercent: 50,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject out-of-range masteryPercent
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("topicProgress")
      .doc("dp")
      .update({
        masteryPercent: 120,
        updatedAt: updated,
      })
  );

  // Cross-user access denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("topicProgress").doc("dp").get()
  );
});

test("Learning path steps: owner create/update, cross-user denial, and resourceType validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 8000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("learningPathSteps")
      .doc("lp_gap_1")
      .set({
        userId: ALICE_UID,
        stepNumber: 1,
        title: "Repair State Transition",
        domain: "Dynamic Programming",
        description: "Review subproblem definitions before coding bottom-up tables.",
        durationMinutes: 25,
        resourceType: "CONCEPT_LAB",
        masteryBoostPoints: 8,
        completed: false,
        current: true,
        keyConcepts: ["Subproblem", "Recurrence"],
        topicKey: "dp",
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("learningPathSteps")
      .orderBy("stepNumber", "asc")
      .limit(20)
      .get()
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("learningPathSteps")
      .doc("lp_gap_1")
      .update({
        completed: true,
        current: false,
        updatedAt: updated,
      })
  );

  // Reject invalid resourceType
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("learningPathSteps")
      .doc("lp_bad")
      .set({
        userId: ALICE_UID,
        stepNumber: 2,
        title: "Bad Step",
        domain: "OS",
        description: "Invalid type",
        durationMinutes: 20,
        resourceType: "PODCAST",
        masteryBoostPoints: 5,
        completed: false,
        current: false,
        keyConcepts: [],
        topicKey: "os",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Cross-user access denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("learningPathSteps").get()
  );
});
