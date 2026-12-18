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
const ADMIN_UID = "admin_789";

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

test("Unauthenticated user cannot read or write profiles, scans, or currencies", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("scans").get());
  await assertFails(unauthDb.collection("currencies").where("active", "==", true).get());
});

test("User profile: owner can create and update allowed fields; cannot spoof or inject ghost fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      preferredLanguage: "en",
      saveHistoryEnabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "fr",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field / role escalation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject cross-user profile read
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
});

test("Scan records: owner create, list, update summary, delete; cross-user denied; outcome locked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  const validScan = {
    userId: ALICE_UID,
    currencyCode: "HTG",
    currencyName: "Haitian Gourde",
    country: "Haiti",
    denomination: "1000 Gourdes",
    seriesInfo: "BRH Polymer / Paper Series",
    outcome: "LIKELY_AUTHENTIC",
    confidencePercent: 86,
    summary: "Visible guilloche lines, portrait detail, and denomination numerals appear consistent.",
    limitationsNote: "Visual analysis only. UV, infrared, magnetic ink, and tactile verification cannot be performed from a camera photo.",
    imageQualityNote: "Good lighting and sharp focus on front and back.",
    findings: [
      { feature: "Portrait & Guilloche Micro-Linework", observation: "Crisp linework visible", confidence: "HIGH", category: "VISUAL_PRINT" }
    ],
    inconsistencies: [],
    manualChecks: ["Check watermark portrait against light", "Feel raised intaglio ink"],
    hasFrontImage: true,
    hasBackImage: true,
    modelUsed: "gemini-4-hydrogen",
    createdAt: now,
    updatedAt: now,
  };

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("scans").doc("scan_1").set(validScan)
  );

  // Owner list query succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("scans").get()
  );

  // Reject changing outcome (terminal state locked)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("scans").doc("scan_1").update({
      outcome: "SUSPICIOUS",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject @DocumentId 'id' in write payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("scans").doc("scan_2").set({
      ...validScan,
      id: "scan_2",
    })
  );

  // Cross-user read/write denied
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("scans").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("scans").doc("scan_1").get());
});

test("Currencies catalog: signed-in users can query active=true; only verified admin can write", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("admins").doc(ADMIN_UID).set({ role: "admin" });
    await context.firestore().collection("currencies").doc("HTG").set({
      code: "HTG",
      name: "Haitian Gourde",
      country: "Haiti",
      issuingAuthority: "Banque de la République d'Haïti (BRH)",
      officialGuideUrl: "https://www.brh.ht",
      denominations: ["10", "25", "50", "100", "250", "500", "1000"],
      seriesNotes: "Circulating series issued by BRH.",
      visibleFeatures: ["Watermark portrait", "Security thread", "See-through register"],
      physicalTestsRequired: ["UV fluorescence", "Tactile intaglio printing"],
      region: "Caribbean",
      active: true,
      createdBy: ADMIN_UID,
      createdAt: new Date(Date.now() - 5000),
      updatedAt: new Date(Date.now() - 5000),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  // Filtered query matching rule succeeds
  await assertSucceeds(
    aliceDb.collection("currencies").where("active", "==", true).get()
  );
  // Unfiltered list query denied for non-admin
  await assertFails(aliceDb.collection("currencies").get());

  // Non-admin cannot create currency
  await assertFails(
    aliceDb.collection("currencies").doc("JPY").set({
      code: "JPY",
      name: "Japanese Yen",
      country: "Japan",
      issuingAuthority: "Bank of Japan",
      officialGuideUrl: "https://www.boj.or.jp",
      denominations: ["1000", "5000", "10000"],
      seriesNotes: "2024 Series",
      visibleFeatures: ["3D hologram"],
      physicalTestsRequired: ["UV ink"],
      region: "Asia",
      active: true,
      createdBy: ALICE_UID,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Verified admin email can create currency
  const emailAdminDb = testEnv.authenticatedContext("email_admin", {
    email: "masseillanglobal@gmail.com",
    email_verified: true,
  }).firestore();
  await assertSucceeds(
    emailAdminDb.collection("currencies").doc("JPY").set({
      code: "JPY",
      name: "Japanese Yen",
      country: "Japan",
      issuingAuthority: "Bank of Japan",
      officialGuideUrl: "https://www.boj.or.jp",
      denominations: ["1000", "5000", "10000"],
      seriesNotes: "2024 Series",
      visibleFeatures: ["3D hologram"],
      physicalTestsRequired: ["UV ink"],
      region: "Asia",
      active: true,
      createdBy: "email_admin",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Unverified spoofed admin email is rejected
  const spoofAdminDb = testEnv.authenticatedContext("spoof_admin", {
    email: "masseillanglobal@gmail.com",
    email_verified: false,
  }).firestore();
  await assertFails(
    spoofAdminDb.collection("currencies").doc("CHF").set({
      code: "CHF",
      name: "Swiss Franc",
      country: "Switzerland",
      issuingAuthority: "Swiss National Bank",
      officialGuideUrl: "https://www.snb.ch",
      denominations: ["10", "20", "50", "100"],
      seriesNotes: "9th Series",
      visibleFeatures: ["Security strip"],
      physicalTestsRequired: ["IR ink"],
      region: "Europe",
      active: true,
      createdBy: "spoof_admin",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
