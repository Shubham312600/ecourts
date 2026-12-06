const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_advocate_1";
const BOB_UID = "bob_litigant_2";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validCasePayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    caseNumber: "CS/142/2026",
    title: "Sharma vs State of NCT Delhi",
    courtTier: "DISTRICT_COURT",
    state: "Delhi",
    district: "Central",
    status: "PENDING",
    cnrNumber: "DLCT010045122026",
    caseType: "Civil Suit",
    petitioner: "Rajesh Sharma",
    respondent: "State of NCT Delhi",
    advocate: "Adv. Meera Nair",
    courtComplex: "Tis Hazari Courts Complex",
    courtHall: "Court Room 14",
    nextHearingDate: "2026-12-10",
    stage: "Arguments",
    notes: "Carry certified sale deed copy.",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validPrefsPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    defaultCourtTier: "DISTRICT_COURT",
    defaultState: "Delhi",
    defaultDistrict: "Central",
    defaultCourtComplex: "Tis Hazari Courts Complex",
    themeMode: "SYSTEM",
    voiceAutoSend: true,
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

test("Unauthenticated user cannot read or write cases or preferences", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("cases").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("cases")
      .doc("case_1")
      .set(validCasePayload(ALICE_UID))
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("preferences")
      .doc("profile")
      .set(validPrefsPayload(ALICE_UID))
  );
});

test("Authenticated owner can create, list, partially update, and delete cases", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const caseRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("cases")
    .doc("case_1");

  // Create valid Kotlin payload (no @DocumentId `id` field)
  await assertSucceeds(caseRef.set(validCasePayload(ALICE_UID)));

  // List own subcollection
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("cases").get()
  );

  // Partial update on pending case preserving createdAt
  await assertSucceeds(
    caseRef.update({
      nextHearingDate: "2026-12-18",
      stage: "Final Hearing",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Dispose case
  await assertSucceeds(
    caseRef.update({
      status: "DISPOSED",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Disposed case allows notes update
  await assertSucceeds(
    caseRef.update({
      notes: "Judgment copy applied.",
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Disposed case blocks mutating title directly without restoring
  await assertFails(
    caseRef.update({
      title: "Tampered Title After Disposal",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reopen disposed case explicitly
  await assertSucceeds(
    caseRef.update({
      status: "PENDING",
      stage: "Restored on Appeal",
      nextHearingDate: "2027-01-12",
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Delete own case
  await assertSucceeds(caseRef.delete());
});

test("Rejects shadow fields, @DocumentId 'id', immutable mutations, and future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const casesCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("cases");

  // Shadow/ghost field rejected
  await assertFails(
    casesCol.doc("case_ghost").set(
      validCasePayload(ALICE_UID, {
        isVerified: true,
      })
    )
  );

  // Extra 'id' field rejected
  await assertFails(
    casesCol.doc("case_extra_id").set(
      validCasePayload(ALICE_UID, {
        id: "case_extra_id",
      })
    )
  );

  // Future timestamp rejected
  await assertFails(
    casesCol.doc("case_future").set(
      validCasePayload(ALICE_UID, {
        createdAt: new Date(Date.now() + 60000),
      })
    )
  );

  // Invalid courtTier rejected
  await assertFails(
    casesCol.doc("case_bad_tier").set(
      validCasePayload(ALICE_UID, {
        courtTier: "SUPREME_INVALID",
      })
    )
  );

  // Mutating immutable createdAt rejected
  await assertSucceeds(casesCol.doc("case_imm").set(validCasePayload(ALICE_UID)));
  await assertFails(
    casesCol.doc("case_imm").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Cross-user isolation: Alice cannot access or modify Bob's cases or preferences", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const adminDb = context.firestore();
    await adminDb
      .collection("users")
      .doc(BOB_UID)
      .collection("cases")
      .doc("bob_case_1")
      .set(validCasePayload(BOB_UID));
    await adminDb
      .collection("users")
      .doc(BOB_UID)
      .collection("preferences")
      .doc("profile")
      .set(validPrefsPayload(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("cases").get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("cases")
      .doc("bob_case_1")
      .get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("cases")
      .doc("bob_case_1")
      .update({ notes: "Hijacked", updatedAt: new Date(Date.now() - 500) })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("preferences")
      .doc("profile")
      .get()
  );
});

test("Preferences profile document creation, update, and ID enforcement", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const prefsCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("preferences");

  // Non-'profile' doc ID rejected
  await assertFails(prefsCol.doc("other").set(validPrefsPayload(ALICE_UID)));

  // Valid 'profile' create & update including customizationJson
  await assertSucceeds(prefsCol.doc("profile").set(validPrefsPayload(ALICE_UID)));
  await assertSucceeds(
    prefsCol.doc("profile").update({
      defaultCourtTier: "HIGH_COURT",
      themeMode: "DARK",
      voiceAutoSend: false,
      customizationJson: JSON.stringify({ hiddenTabs: ["CAUSE_LIST"], minimalModeEnabled: false }),
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Oversized customizationJson (> 24000 chars) rejected
  await assertFails(
    prefsCol.doc("profile").update({
      customizationJson: "x".repeat(24001),
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

function validHolidayPayload(uid, dateIso = "2027-01-26", overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    dateIso,
    reason: "Republic Day Court Holiday",
    courtScope: "All Courts",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

test("Calendar holidays: owner CRUD succeeds, unauthenticated/cross-user/invalid payloads fail", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const aliceHolidays = aliceDb.collection("users").doc(ALICE_UID).collection("holidays");

  // Unauthenticated denied
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("holidays").doc("2027-01-26").set(validHolidayPayload(ALICE_UID))
  );

  // Invalid doc ID / mismatched dateIso denied
  await assertFails(aliceHolidays.doc("not-a-date").set(validHolidayPayload(ALICE_UID, "2027-01-26")));
  await assertFails(aliceHolidays.doc("2027-01-27").set(validHolidayPayload(ALICE_UID, "2027-01-26")));

  // Empty reason or shadow field denied
  await assertFails(aliceHolidays.doc("2027-01-26").set(validHolidayPayload(ALICE_UID, "2027-01-26", { reason: "" })));
  await assertFails(aliceHolidays.doc("2027-01-26").set(validHolidayPayload(ALICE_UID, "2027-01-26", { extraFlag: true })));

  // Valid create, list, update, delete
  await assertSucceeds(aliceHolidays.doc("2027-01-26").set(validHolidayPayload(ALICE_UID, "2027-01-26")));
  await assertSucceeds(aliceHolidays.get());
  await assertSucceeds(
    aliceHolidays.doc("2027-01-26").update({
      reason: "Republic Day (Gazetted Holiday)",
      courtScope: "District Court, Palwal",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Cross-user read/update/delete denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("holidays").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("holidays").doc("2027-01-26").delete()
  );

  // Owner delete succeeds
  await assertSucceeds(aliceHolidays.doc("2027-01-26").delete());
});
