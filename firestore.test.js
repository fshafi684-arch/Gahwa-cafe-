const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_cafe_uid";
const BOB_UID = "bob_cafe_uid";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);
const pastTs = () => new Date(Date.now() - 2000);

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

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("app_devices").doc("DEV-8F92A").get());
  await assertFails(unauthDb.collection("app_devices").get());
  await assertFails(unauthDb.collection("orders").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
});

test("Customer auto-registers app_devices with isAllowed=false and updates telemetry, but cannot self-set isAllowed=true", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const docRef = aliceDb.collection("app_devices").doc("DEV-8F92A");

  // Valid auto-registration on trial start succeeds
  await assertSucceeds(
    docRef.set({
      deviceId: "DEV-8F92A",
      userId: ALICE_UID,
      cafeName: "Gahwa Bole",
      status: "TRIAL",
      plan: "TRIAL_14D",
      isAllowed: false,
      trialStartMs: 1700000000000,
      daysElapsed: 0,
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );

  // Customer updating daysElapsed & status -> LOCKED succeeds
  await assertSucceeds(
    docRef.update({
      status: "LOCKED",
      daysElapsed: 14,
      updatedAt: pastTs(),
    })
  );

  // Customer attempting to set isAllowed = true MUST fail
  await assertFails(
    docRef.update({
      isAllowed: true,
      updatedAt: pastTs(),
    })
  );

  // Customer attempting to create pre-allowed device MUST fail
  await assertFails(
    aliceDb.collection("app_devices").doc("DEV-99999").set({
      deviceId: "DEV-99999",
      userId: ALICE_UID,
      status: "ACTIVATED",
      plan: "LIFETIME",
      isAllowed: true,
      trialStartMs: 1700000000000,
      daysElapsed: 0,
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );

  // Shadow update with ghost field MUST fail
  await assertFails(
    docRef.update({
      daysElapsed: 2,
      ghostField: true,
      updatedAt: pastTs(),
    })
  );
});

test("Cross-user isolation blocks Bob from reading, listing, or updating Alice app_devices doc", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("app_devices").doc("DEV-8F92A").set({
      deviceId: "DEV-8F92A",
      userId: ALICE_UID,
      status: "LOCKED",
      plan: "TRIAL_14D",
      isAllowed: false,
      trialStartMs: 1700000000000,
      daysElapsed: 14,
      createdAt: pastTs(),
      updatedAt: pastTs(),
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("app_devices").doc("DEV-8F92A").get());
  await assertFails(bobDb.collection("app_devices").get());
  await assertFails(
    bobDb.collection("app_devices").doc("DEV-8F92A").update({
      cafeName: "Hacked",
      updatedAt: pastTs(),
    })
  );

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(
    aliceDb.collection("app_devices").where("userId", "==", ALICE_UID).get()
  );
});

test("Firebase Console owner changing isAllowed from false to true unlocks Alice device", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("app_devices").doc("DEV-8F92A").set({
      deviceId: "DEV-8F92A",
      userId: ALICE_UID,
      cafeName: "Gahwa Addis",
      status: "LOCKED",
      plan: "TRIAL_14D",
      isAllowed: false,
      trialStartMs: 1700000000000,
      daysElapsed: 14,
      createdAt: pastTs(),
      updatedAt: pastTs(),
    });
  });

  // Simulate Owner toggling isAllowed = true directly in Firebase Console
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("app_devices").doc("DEV-8F92A").update({
      isAllowed: true,
      updatedAt: pastTs(),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const snap = await assertSucceeds(aliceDb.collection("app_devices").doc("DEV-8F92A").get());
  if (!snap.data() || snap.data().isAllowed !== true) {
    throw new Error("Expected isAllowed to be true after Firebase Console save");
  }
});

test("Firebase Console pre-created unclaimed doc with isAllowed=true can be read and claimed", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("app_devices").doc("DEV-NEW77").set({
      deviceId: "DEV-NEW77",
      userId: "",
      cafeName: "Customer Telegram Order",
      status: "ACTIVATED",
      plan: "LIFETIME",
      isAllowed: true,
      trialStartMs: 0,
      daysElapsed: 0,
      createdAt: pastTs(),
      updatedAt: pastTs(),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection("app_devices").doc("DEV-NEW77").get());
  await assertSucceeds(
    aliceDb.collection("app_devices").doc("DEV-NEW77").update({
      userId: ALICE_UID,
      updatedAt: pastTs(),
    })
  );
});

test("Orders collection requires authenticated ownership query filter", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("orders").doc("ord_1").set({
      id: "ord_1",
      userId: ALICE_UID,
      status: "PREPARING",
      totalAmount: 150,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("orders").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("orders").get());
  await assertFails(bobDb.collection("orders").doc("ord_1").get());
});

test("User registration defaults to pending, blocks self-approval, and lets approved Manager toggle approvalStatus", async () => {
  const MANAGER_UID = "manager_cafe_uid";
  const STAFF_UID = ALICE_UID;

  // Manager registers as sole approved manager
  const managerDb = testEnv.authenticatedContext(MANAGER_UID).firestore();
  await assertSucceeds(
    managerDb.collection("users").doc(MANAGER_UID).set({
      userId: MANAGER_UID,
      fullName: "Dawit Manager",
      email: "manager@gahwa.com",
      phone: "0911112222",
      role: "Manager (ስራ አስኪያጅ)",
      isManager: true,
      approvalStatus: "approved",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );

  // Staff member cannot create non-manager profile pre-approved
  const staffDb = testEnv.authenticatedContext(STAFF_UID).firestore();
  await assertFails(
    staffDb.collection("users").doc(STAFF_UID).set({
      userId: STAFF_UID,
      fullName: "Abebe Waiter",
      email: "abebe@gahwa.com",
      phone: "0922223333",
      role: "Waiter (አስተናጋጅ)",
      isManager: false,
      approvalStatus: "approved",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );

  // Staff member registers with pending approvalStatus
  await assertSucceeds(
    staffDb.collection("users").doc(STAFF_UID).set({
      userId: STAFF_UID,
      fullName: "Abebe Waiter",
      email: "abebe@gahwa.com",
      phone: "0922223333",
      role: "Waiter (አስተናጋጅ)",
      isManager: false,
      approvalStatus: "pending",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );

  await assertSucceeds(
    staffDb.collection("staff_accounts").doc("acc_abebe").set({
      id: "acc_abebe",
      ownerUid: STAFF_UID,
      staffUid: STAFF_UID,
      fullName: "Abebe Waiter",
      email: "abebe@gahwa.com",
      phone: "0922223333",
      role: "Waiter (አስተናጋጅ)",
      isManager: false,
      approvalStatus: "pending",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );

  // Staff member cannot self-approve their user profile or staff_account
  await assertFails(
    staffDb.collection("users").doc(STAFF_UID).update({
      approvalStatus: "approved",
      updatedAt: pastTs(),
    })
  );
  await assertFails(
    staffDb.collection("staff_accounts").doc("acc_abebe").update({
      approvalStatus: "approved",
      updatedAt: pastTs(),
    })
  );

  // Another unrelated staff user (Bob) cannot read Abebe's user profile or staff_account
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(STAFF_UID).get());
  await assertFails(bobDb.collection("staff_accounts").doc("acc_abebe").get());

  // Unauthenticated client cannot read or write staff_accounts
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("staff_accounts").doc("acc_abebe").get());

  // Approved Manager can approve Abebe in both /users and /staff_accounts
  await assertSucceeds(
    managerDb.collection("users").doc(STAFF_UID).update({
      approvalStatus: "approved",
      updatedAt: pastTs(),
    })
  );
  await assertSucceeds(
    managerDb.collection("staff_accounts").doc("acc_abebe").update({
      approvalStatus: "approved",
      updatedAt: pastTs(),
    })
  );

  const approvedSnap = await assertSucceeds(staffDb.collection("staff_accounts").doc("acc_abebe").get());
  if (!approvedSnap.data() || approvedSnap.data().approvalStatus !== "approved") {
    throw new Error("Expected approvalStatus to be approved after Manager update");
  }
});
