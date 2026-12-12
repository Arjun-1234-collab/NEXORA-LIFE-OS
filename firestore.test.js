const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_user_123";
const BOB_UID = "bob_user_456";
const FOUNDER1_UID = "founder_arjun_1";
const FOUNDER2_UID = "founder_arjun_2";
const FOUNDER1_EMAIL = "upadhyayarjun2014@gmail.com";
const FOUNDER2_EMAIL = "nexoraarjun@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfile(uid, ts, overrides = {}) {
  return {
    userId: uid,
    displayName: "Alex",
    email: "alex@example.com",
    role: "MEMBER",
    subscriptionPlan: "FREE",
    ownerGrantedPlan: "",
    accentPreset: "ZEN_TERMINAL",
    surfaceStyle: "LIQUID_GLASS",
    darkTheme: true,
    soundChimeEnabled: true,
    dailyTaskLimit: 5,
    focusMinutes: 25,
    shortBreakMinutes: 5,
    longBreakMinutes: 15,
    wakeHour: 7,
    onboardingCompleted: true,
    monthlyBudgetLimit: 0.0,
    xp: 0,
    bestStreak: 0,
    mathSolved: 0,
    logicSolved: 0,
    memoryHighLevel: 0,
    vaultNotes: "",
    explanationPad: "",
    codexNotes: "",
    favoriteGuideIds: [],
    widgetOrder: ["POMODORO_STATUS", "WEEKLY_PROGRESS"],
    hiddenWidgets: [],
    profileData: { focus: "STUDENT", aiPersonalizationEnabled: true },
    lastCompressedRawBytes: 1200,
    lastCompressedBytes: 340,
    lastCompressedSavedPercent: 72,
    createdAt: ts,
    updatedAt: ts,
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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, past)));
  await assertFails(unauthDb.collection("platform_config").doc("main").get());
  await assertFails(unauthDb.collection("user_directory").get());
  await assertFails(unauthDb.collection("admin_audit_logs").get());
});

test("Regular user cannot escalate role to OWNER or self-grant ownerGrantedPlan or spoof email", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alex@example.com",
    email_verified: true,
  }).firestore();
  const spoofFounderDb = testEnv.authenticatedContext("spoof_uid", {
    email: FOUNDER1_EMAIL,
    email_verified: false, // Unverified email must NEVER pass isOwner()
  }).firestore();
  const created = new Date(Date.now() - 10000);

  // Regular user cannot create profile claiming OWNER role
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, created, { role: "OWNER" }))
  );

  // Regular user cannot create profile self-granting ownerGrantedPlan
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, created, { ownerGrantedPlan: "PREMIUM" }))
  );

  // Valid member creation succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, created))
  );

  // Regular user cannot update own role to OWNER or mutate ownerGrantedPlan
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "OWNER",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      ownerGrantedPlan: "PREMIUM",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Unverified spoofed founder email cannot read platform directory or write platform_config
  await assertFails(spoofFounderDb.collection("user_directory").get());
  await assertFails(
    spoofFounderDb.collection("platform_config").doc("main").set({
      configId: "main",
      maintenanceMode: false,
      aiFreeDailyPromptLimit: 99,
      allowSandboxTrials: true,
      enableCustomSurfaceEffectsForFree: true,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Verified Founder Owners can manage platform_config, directory, audit logs, and entitlements; private entries stay isolated", async () => {
  const created = new Date(Date.now() - 10000);
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alex@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const founder1Db = testEnv.authenticatedContext(FOUNDER1_UID, {
    email: FOUNDER1_EMAIL,
    email_verified: true,
  }).firestore();
  const founder2Db = testEnv.authenticatedContext(FOUNDER2_UID, {
    email: FOUNDER2_EMAIL,
    email_verified: true,
  }).firestore();

  // Alice creates her profile, directory summary, and compressed backup entry
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, created)));
  await assertSucceeds(
    aliceDb.collection("user_directory").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alex",
      role: "MEMBER",
      subscriptionPlan: "FREE",
      ownerGrantedPlan: "",
      onboardingCompleted: true,
      focusArea: "STUDENT",
      surfaceStyle: "LIQUID_GLASS",
      lastActiveMillis: Date.now(),
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("entries").doc("COMPRESSED_BACKUP_main").set({
      userId: ALICE_UID,
      domain: "COMPRESSED_BACKUP",
      title: "Compressed Workspace Snapshot",
      payload: {
        gzipBase64: "H4sIAAAAAAAAA6vmUlBQAgB7x1r8BgAAAA==",
        rawBytes: 1200,
        compressedBytes: 36,
        savedPercent: 97,
      },
      createdAt: created,
      updatedAt: created,
    })
  );

  // Alice can update her UI surfaceStyle to LIQUID_MORPHISM
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      surfaceStyle: "LIQUID_MORPHISM",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob cannot access Alice's profile, directory summary, or private entries
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("entries").get());
  await assertFails(bobDb.collection("user_directory").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("user_directory").get());
  await assertFails(bobDb.collection("admin_audit_logs").get());

  // Founder 1 creates platform_config and Founder 2 reads & updates it
  await assertSucceeds(
    founder1Db.collection("platform_config").doc("main").set({
      configId: "main",
      announcementTitle: "Welcome 2.0",
      announcementMessage: "New Morphism UI Styles Live",
      maintenanceMode: false,
      maintenanceBanner: "",
      premiumMonthlyPriceDisplay: "$7 / mo (Sandbox)",
      premiumYearlyPriceDisplay: "$59 / yr (Sandbox)",
      aiFreeDailyPromptLimit: 20,
      allowSandboxTrials: true,
      enableCustomSurfaceEffectsForFree: true,
      updatedByEmail: FOUNDER1_EMAIL,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Signed-in regular user can read global announcement banner, NEVER write it
  await assertSucceeds(aliceDb.collection("platform_config").doc("main").get());
  await assertFails(
    aliceDb.collection("platform_config").doc("main").update({
      maintenanceMode: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Founder 2 lists user_directory and grants Alice PREMIUM override + logs audit record
  await assertSucceeds(founder2Db.collection("user_directory").get());
  await assertSucceeds(
    founder2Db.collection("users").doc(ALICE_UID).update({
      ownerGrantedPlan: "PREMIUM",
      subscriptionPlan: "PREMIUM",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    founder2Db.collection("admin_audit_logs").doc("log_1").set({
      actorUid: FOUNDER2_UID,
      actorEmail: FOUNDER2_EMAIL,
      action: "GRANT_PLAN",
      targetId: ALICE_UID,
      details: "Granted PREMIUM support override",
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // Even a Founder cannot read Alice's private /entries subcollection (zero-trust privacy)
  await assertFails(founder1Db.collection("users").doc(ALICE_UID).collection("entries").get());
});
