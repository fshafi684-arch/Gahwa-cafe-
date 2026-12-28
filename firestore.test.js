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
const MANAGER_UID = "manager_cafe_uid";
const CAFE_A_ID = "GHW-CAFE1";
const CAFE_B_ID = "GHW-CAFE2";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);
const pastTs = () => new Date(Date.now() - 2000);
const futureTs = () => new Date(Date.now() + 60000);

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

async function seedCafeWorkspace(db, cafeId, cafeName, managerUid) {
  await db.collection("cafes").doc(cafeId).set({
    cafeId,
    cafeName,
    managerUid,
    createdAt: pastTs(),
    updatedAt: pastTs(),
  });
}

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("app_devices").doc("DEV-8F92A").get());
  await assertFails(unauthDb.collection("app_devices").get());
  await assertFails(unauthDb.collection("cafes").doc(CAFE_A_ID).get());
  await assertFails(unauthDb.collection("orders").get());
  await assertFails(unauthDb.collection("bank_deposits").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
});

test("Customer auto-registers app_devices with isAllowed=false and updates telemetry, but cannot self-set isAllowed=true", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const docRef = aliceDb.collection("app_devices").doc("DEV-8F92A");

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

  await assertSucceeds(
    docRef.update({
      status: "LOCKED",
      daysElapsed: 14,
      updatedAt: pastTs(),
    })
  );

  await assertFails(
    docRef.update({
      isAllowed: true,
      updatedAt: pastTs(),
    })
  );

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

test("Orders isolation: staff sees only own orders; approved Manager sees & updates all staff orders within own cafe", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await seedCafeWorkspace(db, CAFE_A_ID, "Bole Roastery", MANAGER_UID);
    await db.collection("users").doc(MANAGER_UID).set({
      cafeId: CAFE_A_ID,
      cafeName: "Bole Roastery",
      userId: MANAGER_UID,
      fullName: "Dawit Manager",
      email: "manager@gahwa.com",
      phone: "0911112222",
      role: "Manager (ስራ አስኪያጅ)",
      isManager: true,
      approvalStatus: "approved",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    });
    await db.collection("users").doc(ALICE_UID).set({
      cafeId: CAFE_A_ID,
      cafeName: "Bole Roastery",
      userId: ALICE_UID,
      fullName: "Alice Waiter",
      email: "alice@gahwa.com",
      phone: "0911223344",
      role: "Waiter (አስተናጋጅ)",
      isManager: false,
      approvalStatus: "approved",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    });
    await db.collection("users").doc(BOB_UID).set({
      cafeId: CAFE_A_ID,
      cafeName: "Bole Roastery",
      userId: BOB_UID,
      fullName: "Bob Waiter",
      email: "bob@gahwa.com",
      phone: "0933334444",
      role: "Waiter (አስተናጋጅ)",
      isManager: false,
      approvalStatus: "pending",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const managerDb = testEnv.authenticatedContext(MANAGER_UID).firestore();

  // Staff Alice writes full Kotlin-mirrored order + transaction payload tagged with CAFE_A_ID
  await assertSucceeds(
    aliceDb.collection("orders").doc("ord_alice_1").set({
      id: "ord_alice_1",
      cafeId: CAFE_A_ID,
      orderNumber: 101,
      tableNumber: 3,
      tableLocation: "Main room",
      waiterName: "Alice Waiter",
      status: "SERVED",
      totalAmount: 250.0,
      totalSalePrice: 250.0,
      cogs: 100.0,
      netProfit: 150.0,
      isTakeaway: false,
      takeawayFee: 0.0,
      paymentStatus: "PAID",
      paymentMethod: "TELEBIRR",
      amountTendered: 250.0,
      changeGiven: 0.0,
      transactionRef: "TXN-998877",
      bankTransferRef: "TXN-998877",
      paidAt: 1700000010000,
      cashierVerified: true,
      cashierVerifiedBy: "Bob Cashier",
      cashierVerifiedAt: 1700000005000,
      cashierVerificationMethod: "TELEBIRR",
      cashierNote: "Verified receipt",
      timestamp: 1700000000000,
      userId: ALICE_UID,
      items: [
        {
          menuItemId: "m1",
          name: "coffee (ቡና)",
          quantity: 2,
          unitPrice: 125.0,
          unitCost: 50.0,
          isPackaged: false,
          packagedQuantity: 0,
        },
      ],
      updatedAt: pastTs(),
    })
  );

  // Staff Bob writes his own order in CAFE_A_ID
  await assertSucceeds(
    bobDb.collection("orders").doc("ord_bob_1").set({
      id: "ord_bob_1",
      cafeId: CAFE_A_ID,
      userId: BOB_UID,
      status: "PREPARING",
      totalAmount: 180.0,
      waiterName: "Bob",
      updatedAt: pastTs(),
    })
  );

  // Regular staff can query their own cafe orders, CANNOT run unfiltered collection("orders").get() or read other staff's orders
  await assertSucceeds(
    aliceDb.collection("orders")
      .where("cafeId", "==", CAFE_A_ID)
      .where("userId", "==", ALICE_UID)
      .get()
  );
  await assertFails(aliceDb.collection("orders").where("cafeId", "==", CAFE_A_ID).get());
  await assertFails(bobDb.collection("orders").doc("ord_alice_1").get());
  await assertFails(bobDb.collection("orders").get());

  // Cross-cafe write forgery MUST fail
  await assertFails(
    aliceDb.collection("orders").doc("ord_forged_cafe").set({
      id: "ord_forged_cafe",
      cafeId: CAFE_B_ID,
      userId: ALICE_UID,
      status: "PREPARING",
      totalAmount: 50,
      updatedAt: pastTs(),
    })
  );

  // Shadow field & invalid paymentMethod & future updatedAt MUST fail
  await assertFails(
    aliceDb.collection("orders").doc("ord_bad_1").set({
      id: "ord_bad_1",
      cafeId: CAFE_A_ID,
      userId: ALICE_UID,
      status: "PREPARING",
      totalAmount: 50,
      ghostField: "hack",
      updatedAt: pastTs(),
    })
  );
  await assertFails(
    aliceDb.collection("orders").doc("ord_bad_2").set({
      id: "ord_bad_2",
      cafeId: CAFE_A_ID,
      userId: ALICE_UID,
      status: "PREPARING",
      totalAmount: 50,
      paymentMethod: "CRYPTO",
      updatedAt: pastTs(),
    })
  );
  await assertFails(
    aliceDb.collection("orders").doc("ord_bad_3").set({
      id: "ord_bad_3",
      cafeId: CAFE_A_ID,
      userId: ALICE_UID,
      status: "PREPARING",
      totalAmount: 50,
      updatedAt: futureTs(),
    })
  );

  // Approved Manager CAN list all orders scoped to their cafeId
  const allOrdersSnap = await assertSucceeds(
    managerDb.collection("orders").where("cafeId", "==", CAFE_A_ID).get()
  );
  if (allOrdersSnap.size !== 2) {
    throw new Error(`Expected Manager to receive 2 cafe orders, got ${allOrdersSnap.size}`);
  }
  await assertSucceeds(managerDb.collection("orders").doc("ord_alice_1").get());
  await assertSucceeds(managerDb.collection("orders").doc("ord_bob_1").get());

  // Approved Manager can update order status while preserving original userId & cafeId, but CANNOT reassign userId
  await assertSucceeds(
    managerDb.collection("orders").doc("ord_bob_1").update({
      status: "READY",
      updatedAt: pastTs(),
    })
  );
  await assertFails(
    managerDb.collection("orders").doc("ord_bob_1").update({
      userId: MANAGER_UID,
      updatedAt: pastTs(),
    })
  );

  // Pending (unapproved) Manager CANNOT list all orders
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc("pending_mgr").set({
      cafeId: CAFE_A_ID,
      cafeName: "Bole Roastery",
      userId: "pending_mgr",
      fullName: "Pending Manager",
      email: "pending_mgr@gahwa.com",
      phone: "0955556666",
      role: "Manager (ስራ አስኪያጅ)",
      isManager: true,
      approvalStatus: "pending",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    });
  });
  const pendingMgrDb = testEnv.authenticatedContext("pending_mgr").firestore();
  await assertFails(pendingMgrDb.collection("orders").where("cafeId", "==", CAFE_A_ID).get());
  await assertFails(pendingMgrDb.collection("orders").doc("ord_alice_1").get());
});

test("Bank deposits sync: cashier writes own deposit, non-manager blocked from others, approved Manager lists cafe deposits", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await seedCafeWorkspace(db, CAFE_A_ID, "Bole Roastery", MANAGER_UID);
    await db.collection("users").doc(MANAGER_UID).set({
      cafeId: CAFE_A_ID,
      cafeName: "Bole Roastery",
      userId: MANAGER_UID,
      fullName: "Dawit Manager",
      email: "manager@gahwa.com",
      phone: "0911112222",
      role: "Manager (ስራ አስኪያጅ)",
      isManager: true,
      approvalStatus: "approved",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    });
    await db.collection("users").doc(ALICE_UID).set({
      cafeId: CAFE_A_ID,
      cafeName: "Bole Roastery",
      userId: ALICE_UID,
      fullName: "Alice Cashier",
      email: "alice@gahwa.com",
      phone: "0911223344",
      role: "Cashier (ካሼር)",
      isManager: false,
      approvalStatus: "approved",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    });
    await db.collection("users").doc(BOB_UID).set({
      cafeId: CAFE_A_ID,
      cafeName: "Bole Roastery",
      userId: BOB_UID,
      fullName: "Bob Waiter",
      email: "bob@gahwa.com",
      phone: "0933334444",
      role: "Waiter (አስተናጋጅ)",
      isManager: false,
      approvalStatus: "approved",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const managerDb = testEnv.authenticatedContext(MANAGER_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("bank_deposits").doc("dep_1").set({
      id: "dep_1",
      cafeId: CAFE_A_ID,
      userId: ALICE_UID,
      timestamp: 1700000020000,
      amount: 4500.0,
      bankName: "CBE (የኢትዮጵያ ንግድ ባንክ)",
      accountNumber: "1000123456789",
      referenceNumber: "FT24001122",
      cashierName: "Alice Cashier",
      note: "Evening cash deposit",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );

  await assertSucceeds(
    aliceDb.collection("bank_deposits")
      .where("cafeId", "==", CAFE_A_ID)
      .where("userId", "==", ALICE_UID)
      .get()
  );
  await assertFails(bobDb.collection("bank_deposits").doc("dep_1").get());
  await assertFails(bobDb.collection("bank_deposits").where("cafeId", "==", CAFE_A_ID).get());

  const mgrDeposits = await assertSucceeds(
    managerDb.collection("bank_deposits").where("cafeId", "==", CAFE_A_ID).get()
  );
  if (mgrDeposits.size !== 1) {
    throw new Error(`Expected Manager to receive 1 bank deposit, got ${mgrDeposits.size}`);
  }
});

test("User registration via Cafe Join Code defaults to pending, blocks self-approval, and lets that cafe's Manager approve", async () => {
  const STAFF_UID = ALICE_UID;

  const managerDb = testEnv.authenticatedContext(MANAGER_UID).firestore();
  await assertSucceeds(
    managerDb.collection("cafes").doc(CAFE_A_ID).set({
      cafeId: CAFE_A_ID,
      cafeName: "Bole Roastery",
      managerUid: MANAGER_UID,
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );
  await assertSucceeds(
    managerDb.collection("users").doc(MANAGER_UID).set({
      cafeId: CAFE_A_ID,
      cafeName: "Bole Roastery",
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

  const staffDb = testEnv.authenticatedContext(STAFF_UID).firestore();
  // Staff checks cafe code exists before joining
  const cafeSnap = await assertSucceeds(staffDb.collection("cafes").doc(CAFE_A_ID).get());
  if (!cafeSnap.exists || cafeSnap.data().cafeName !== "Bole Roastery") {
    throw new Error("Expected staff to look up cafe by exact join code");
  }
  // Listing all cafes is strictly denied
  await assertFails(staffDb.collection("cafes").get());

  // Joining a nonexistent cafe MUST fail
  await assertFails(
    staffDb.collection("users").doc(STAFF_UID).set({
      cafeId: "GHW-NONE9",
      cafeName: "Ghost Cafe",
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

  // Self-approving MUST fail
  await assertFails(
    staffDb.collection("users").doc(STAFF_UID).set({
      cafeId: CAFE_A_ID,
      cafeName: "Bole Roastery",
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

  await assertSucceeds(
    staffDb.collection("users").doc(STAFF_UID).set({
      cafeId: CAFE_A_ID,
      cafeName: "Bole Roastery",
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
      cafeId: CAFE_A_ID,
      cafeName: "Bole Roastery",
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

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(STAFF_UID).get());
  await assertFails(bobDb.collection("staff_accounts").doc("acc_abebe").get());

  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("staff_accounts").doc("acc_abebe").get());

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

test("Serveware and EOD shift reconciliations enforce waiter ownership and Cashier/Manager verification within same cafe", async () => {
  const CASHIER_UID = "cashier_uid_1";
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await seedCafeWorkspace(db, CAFE_A_ID, "Bole Roastery", MANAGER_UID);
    await db.collection("users").doc(MANAGER_UID).set({
      cafeId: CAFE_A_ID,
      cafeName: "Bole Roastery",
      userId: MANAGER_UID,
      fullName: "Dawit Manager",
      email: "manager@gahwa.com",
      phone: "0911112222",
      role: "Manager (ስራ አስኪያጅ)",
      isManager: true,
      approvalStatus: "approved",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    });
    await db.collection("users").doc(CASHIER_UID).set({
      cafeId: CAFE_A_ID,
      cafeName: "Bole Roastery",
      userId: CASHIER_UID,
      fullName: "Sara Cashier",
      email: "sara@gahwa.com",
      phone: "0922223333",
      role: "Cashier (ካሼር)",
      isManager: false,
      approvalStatus: "approved",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    });
    await db.collection("users").doc(ALICE_UID).set({
      cafeId: CAFE_A_ID,
      cafeName: "Bole Roastery",
      userId: ALICE_UID,
      fullName: "Alice Waiter",
      email: "alice@gahwa.com",
      phone: "0944445555",
      role: "Waiter (አስተናጋጅ)",
      isManager: false,
      approvalStatus: "approved",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    });
    await db.collection("users").doc(BOB_UID).set({
      cafeId: CAFE_A_ID,
      cafeName: "Bole Roastery",
      userId: BOB_UID,
      fullName: "Bob Waiter",
      email: "bob@gahwa.com",
      phone: "0966667777",
      role: "Waiter (አስተናጋጅ)",
      isManager: false,
      approvalStatus: "approved",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const cashierDb = testEnv.authenticatedContext(CASHIER_UID).firestore();
  const managerDb = testEnv.authenticatedContext(MANAGER_UID).firestore();

  // Waiter Alice creates an ISSUED serveware record for order ord_alice_1
  await assertSucceeds(
    aliceDb.collection("serveware_records").doc("sw_ord_alice_1").set({
      id: "sw_ord_alice_1",
      cafeId: CAFE_A_ID,
      userId: ALICE_UID,
      orderId: "ord_alice_1",
      orderNumber: 101,
      tableNumber: 3,
      tableLocation: "Main room",
      waiterName: "Alice Waiter",
      foodSummary: "2x coffee, 1x Shiro Wot",
      expectedDishes: 1,
      expectedCups: 2,
      expectedForks: 0,
      expectedSpoons: 3,
      expectedJuiceGlasses: 0,
      waiterDishes: 0,
      waiterCups: 0,
      waiterForks: 0,
      waiterSpoons: 0,
      waiterJuiceGlasses: 0,
      cashierDishes: 0,
      cashierCups: 0,
      cashierForks: 0,
      cashierSpoons: 0,
      cashierJuiceGlasses: 0,
      status: "ISSUED",
      createdAt: 1700000000000,
      waiterNote: "",
      cashierNote: "",
      updatedAt: pastTs(),
    })
  );

  // Waiter marks serveware collected
  await assertSucceeds(
    aliceDb.collection("serveware_records").doc("sw_ord_alice_1").update({
      waiterDishes: 1,
      waiterCups: 2,
      waiterSpoons: 3,
      status: "WAITER_COLLECTED",
      collectedByWaiterAt: 1700000100000,
      waiterNote: "Returned to counter",
      updatedAt: pastTs(),
    })
  );

  // Waiter CANNOT self-verify as CASHIER_VERIFIED
  await assertFails(
    aliceDb.collection("serveware_records").doc("sw_ord_alice_1").update({
      status: "CASHIER_VERIFIED",
      cashierDishes: 1,
      cashierCups: 2,
      cashierSpoons: 3,
      updatedAt: pastTs(),
    })
  );

  // Stranger Bob (non-cashier) CANNOT read or verify Alice's serveware
  await assertFails(bobDb.collection("serveware_records").doc("sw_ord_alice_1").get());

  // Approved Cashier verifies returned serveware
  await assertSucceeds(
    cashierDb.collection("serveware_records").doc("sw_ord_alice_1").update({
      cashierDishes: 1,
      cashierCups: 2,
      cashierSpoons: 3,
      status: "CASHIER_VERIFIED",
      verifiedByCashierName: "Sara Cashier",
      verifiedAt: 1700000200000,
      cashierNote: "All intact",
      updatedAt: pastTs(),
    })
  );

  // Waiter Alice submits EOD shift reconciliation with cashierVerified=false
  await assertSucceeds(
    aliceDb.collection("shift_reconciliations").doc("recon_2026_11_27_alice").set({
      id: "recon_2026_11_27_alice",
      cafeId: CAFE_A_ID,
      userId: ALICE_UID,
      waiterId: "Alice Waiter",
      waiterName: "Alice Waiter",
      dateLabel: "2026-11-27",
      totalOrders: 4,
      totalRevenue: 650.0,
      cashOrdersCount: 2,
      cashRevenue: 350.0,
      telebirrOrdersCount: 1,
      telebirrRevenue: 150.0,
      cbeOrdersCount: 1,
      cbeRevenue: 150.0,
      takeawayFees: 0.0,
      unpaidOrdersCount: 0,
      unpaidRevenue: 0.0,
      countedCash: 350.0,
      discrepancy: 0.0,
      isSubmitted: true,
      submittedTimestamp: 1700000300000,
      note: "Shift complete",
      cashierVerified: false,
      collectedCashByCashier: 0.0,
      verifiedDigitalAmount: 0.0,
      cashierNote: "",
      updatedAt: pastTs(),
    })
  );

  // Waiter CANNOT self-verify EOD payment collection
  await assertFails(
    aliceDb.collection("shift_reconciliations").doc("recon_2026_11_27_alice").update({
      cashierVerified: true,
      collectedCashByCashier: 350.0,
      updatedAt: pastTs(),
    })
  );

  // Approved Cashier collects & verifies EOD payment
  await assertSucceeds(
    cashierDb.collection("shift_reconciliations").doc("recon_2026_11_27_alice").update({
      cashierVerified: true,
      cashierVerifiedBy: "Sara Cashier",
      cashierVerifiedAt: 1700000400000,
      collectedCashByCashier: 350.0,
      verifiedDigitalAmount: 300.0,
      cashierNote: "Cash handed over in full",
      updatedAt: pastTs(),
    })
  );

  // Approved Manager & Cashier list serveware records and shift reconciliations scoped to cafeId
  await assertSucceeds(managerDb.collection("serveware_records").where("cafeId", "==", CAFE_A_ID).get());
  await assertSucceeds(managerDb.collection("shift_reconciliations").where("cafeId", "==", CAFE_A_ID).get());
  await assertSucceeds(cashierDb.collection("serveware_records").where("cafeId", "==", CAFE_A_ID).get());
});

test("Manager-pre-added staff links staffUid and /users profile on Google Sign-In via verified email with zero Cafe Code", async () => {
  const SARA_UID = "sara_google_uid";
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await seedCafeWorkspace(db, CAFE_A_ID, "Bole Roastery", MANAGER_UID);
    await db.collection("users").doc(MANAGER_UID).set({
      cafeId: CAFE_A_ID,
      cafeName: "Bole Roastery",
      userId: MANAGER_UID,
      fullName: "Dawit Manager",
      email: "manager@gahwa.com",
      phone: "0911112222",
      role: "Manager (ስራ አስኪያጅ)",
      isManager: true,
      approvalStatus: "approved",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    });
  });

  const managerDb = testEnv.authenticatedContext(MANAGER_UID, {
    email: "manager@gahwa.com",
    email_verified: true,
  }).firestore();

  // Manager pre-adds Cashier Sara before Sara has signed in (staffUid is empty, pre-approved)
  await assertSucceeds(
    managerDb.collection("staff_accounts").doc("acc_preadded_cashier").set({
      id: "acc_preadded_cashier",
      cafeId: CAFE_A_ID,
      cafeName: "Bole Roastery",
      ownerUid: MANAGER_UID,
      staffUid: "",
      fullName: "Sara Cashier",
      email: "sara.cashier@gmail.com",
      phone: "0944556677",
      role: "Cashier / ገንዘብ ያዥ",
      isManager: false,
      approvalStatus: "approved",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );

  // Unrelated Bob with verified different email cannot read or claim Sara's pre-added account
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@gmail.com",
    email_verified: true,
  }).firestore();
  await assertFails(
    bobDb.collection("staff_accounts").where("email", "==", "sara.cashier@gmail.com").get()
  );
  await assertFails(
    bobDb.collection("staff_accounts").doc("acc_preadded_cashier").update({
      staffUid: BOB_UID,
      updatedAt: pastTs(),
    })
  );

  // Unverified email token cannot read or claim Sara's pre-added account
  const unverifiedSaraDb = testEnv.authenticatedContext(SARA_UID, {
    email: "sara.cashier@gmail.com",
    email_verified: false,
  }).firestore();
  await assertFails(
    unverifiedSaraDb.collection("staff_accounts").where("email", "==", "sara.cashier@gmail.com").get()
  );

  // Verified Google Sign-In Sara CAN query her pre-added account by email
  const saraDb = testEnv.authenticatedContext(SARA_UID, {
    email: "Sara.Cashier@gmail.com",
    email_verified: true,
  }).firestore();
  const matchedSnap = await assertSucceeds(
    saraDb.collection("staff_accounts").where("email", "==", "sara.cashier@gmail.com").get()
  );
  if (matchedSnap.size !== 1) {
    throw new Error(`Expected 1 matched pre-added staff account, got ${matchedSnap.size}`);
  }

  // Claiming staffUid MUST fail if attempting to escalate isManager/role/approvalStatus
  await assertFails(
    saraDb.collection("staff_accounts").doc("acc_preadded_cashier").update({
      staffUid: SARA_UID,
      isManager: true,
      updatedAt: pastTs(),
    })
  );

  // Claiming staffUid succeeds cleanly
  await assertSucceeds(
    saraDb.collection("staff_accounts").doc("acc_preadded_cashier").update({
      staffUid: SARA_UID,
      updatedAt: pastTs(),
    })
  );

  // Creating /users/{SARA_UID} with forged role or forged cafeId fails
  await assertFails(
    saraDb.collection("users").doc(SARA_UID).set({
      cafeId: CAFE_A_ID,
      cafeName: "Bole Roastery",
      userId: SARA_UID,
      staffAccountId: "acc_preadded_cashier",
      fullName: "Sara Cashier",
      email: "sara.cashier@gmail.com",
      phone: "0944556677",
      role: "Manager / ስራ አስኪያጅ",
      isManager: true,
      approvalStatus: "approved",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );
  await assertFails(
    saraDb.collection("users").doc(SARA_UID).set({
      cafeId: CAFE_B_ID,
      cafeName: "Piassa Espresso",
      userId: SARA_UID,
      staffAccountId: "acc_preadded_cashier",
      fullName: "Sara Cashier",
      email: "sara.cashier@gmail.com",
      phone: "0944556677",
      role: "Cashier / ገንዘብ ያዥ",
      isManager: false,
      approvalStatus: "approved",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );

  // Linking with matching approved Cashier role and Cafe A succeeds
  await assertSucceeds(
    saraDb.collection("users").doc(SARA_UID).set({
      cafeId: CAFE_A_ID,
      cafeName: "Bole Roastery",
      userId: SARA_UID,
      staffAccountId: "acc_preadded_cashier",
      fullName: "Sara Cashier",
      email: "sara.cashier@gmail.com",
      phone: "0944556677",
      role: "Cashier / ገንዘብ ያዥ",
      isManager: false,
      approvalStatus: "approved",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );

  // Now Sara passes isApprovedCashierForCafe(CAFE_A_ID) and can read Cafe A's serveware_records, NOT Cafe B's
  await assertSucceeds(saraDb.collection("serveware_records").where("cafeId", "==", CAFE_A_ID).get());
  await assertFails(saraDb.collection("serveware_records").where("cafeId", "==", CAFE_B_ID).get());
});

test("Multi-cafe isolation: separate cafes share the APK independently and cannot read, list, approve, or modify each other's data", async () => {
  const MGR_A = "manager_cafe_a";
  const MGR_B = "manager_cafe_b";
  const WAITER_A = "waiter_cafe_a";
  const WAITER_B = "waiter_cafe_b";

  const mgrADb = testEnv.authenticatedContext(MGR_A, { email: "mgra@cafea.com", email_verified: true }).firestore();
  const mgrBDb = testEnv.authenticatedContext(MGR_B, { email: "mgrb@cafeb.com", email_verified: true }).firestore();
  const waiterADb = testEnv.authenticatedContext(WAITER_A, { email: "waitera@cafea.com", email_verified: true }).firestore();
  const waiterBDb = testEnv.authenticatedContext(WAITER_B, { email: "waiterb@cafeb.com", email_verified: true }).firestore();

  // Manager A creates Cafe A workspace independently
  await assertSucceeds(
    mgrADb.collection("cafes").doc(CAFE_A_ID).set({
      cafeId: CAFE_A_ID,
      cafeName: "Bole Gahwa",
      managerUid: MGR_A,
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );
  await assertSucceeds(
    mgrADb.collection("users").doc(MGR_A).set({
      cafeId: CAFE_A_ID,
      cafeName: "Bole Gahwa",
      userId: MGR_A,
      fullName: "Manager A",
      email: "mgra@cafea.com",
      phone: "0911000001",
      role: "Manager (ስራ አስኪያጅ)",
      isManager: true,
      approvalStatus: "approved",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );

  // Manager B creates Cafe B workspace independently on the same shared APK!
  await assertSucceeds(
    mgrBDb.collection("cafes").doc(CAFE_B_ID).set({
      cafeId: CAFE_B_ID,
      cafeName: "Piassa Bunna",
      managerUid: MGR_B,
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );
  await assertSucceeds(
    mgrBDb.collection("users").doc(MGR_B).set({
      cafeId: CAFE_B_ID,
      cafeName: "Piassa Bunna",
      userId: MGR_B,
      fullName: "Manager B",
      email: "mgrb@cafeb.com",
      phone: "0911000002",
      role: "Manager (ስራ አስኪያጅ)",
      isManager: true,
      approvalStatus: "approved",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );

  // Manager B CANNOT overwrite Cafe A or self-register as a second Manager inside Cafe A
  await assertFails(
    mgrBDb.collection("cafes").doc(CAFE_A_ID).set({
      cafeId: CAFE_A_ID,
      cafeName: "Hijacked",
      managerUid: MGR_B,
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );
  const intruderDb = testEnv.authenticatedContext("intruder_uid", { email: "intruder@gmail.com", email_verified: true }).firestore();
  await assertFails(
    intruderDb.collection("users").doc("intruder_uid").set({
      cafeId: CAFE_A_ID,
      cafeName: "Bole Gahwa",
      userId: "intruder_uid",
      fullName: "Fake Mgr",
      email: "intruder@gmail.com",
      phone: "0999000000",
      role: "Manager (ስራ አስኪያጅ)",
      isManager: true,
      approvalStatus: "approved",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );

  // Waiter A joins Cafe A (pending) and Waiter B joins Cafe B (pending)
  await assertSucceeds(
    waiterADb.collection("users").doc(WAITER_A).set({
      cafeId: CAFE_A_ID,
      cafeName: "Bole Gahwa",
      userId: WAITER_A,
      fullName: "Waiter A",
      email: "waitera@cafea.com",
      phone: "0922000001",
      role: "Waiter (አስተናጋጅ)",
      isManager: false,
      approvalStatus: "pending",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );
  await assertSucceeds(
    waiterADb.collection("staff_accounts").doc("acc_waiter_a").set({
      id: "acc_waiter_a",
      cafeId: CAFE_A_ID,
      cafeName: "Bole Gahwa",
      ownerUid: WAITER_A,
      staffUid: WAITER_A,
      fullName: "Waiter A",
      email: "waitera@cafea.com",
      phone: "0922000001",
      role: "Waiter (አስተናጋጅ)",
      isManager: false,
      approvalStatus: "pending",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );
  await assertSucceeds(
    waiterBDb.collection("users").doc(WAITER_B).set({
      cafeId: CAFE_B_ID,
      cafeName: "Piassa Bunna",
      userId: WAITER_B,
      fullName: "Waiter B",
      email: "waiterb@cafeb.com",
      phone: "0922000002",
      role: "Waiter (አስተናጋጅ)",
      isManager: false,
      approvalStatus: "pending",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    })
  );

  // Manager B CANNOT read or approve Waiter A from Cafe A!
  await assertFails(mgrBDb.collection("users").doc(WAITER_A).get());
  await assertFails(mgrBDb.collection("users").where("cafeId", "==", CAFE_A_ID).get());
  await assertFails(mgrBDb.collection("staff_accounts").where("cafeId", "==", CAFE_A_ID).get());
  await assertFails(
    mgrBDb.collection("users").doc(WAITER_A).update({
      approvalStatus: "approved",
      updatedAt: pastTs(),
    })
  );

  // Manager A CAN list Cafe A staff & approve Waiter A
  const cafeAStaff = await assertSucceeds(mgrADb.collection("staff_accounts").where("cafeId", "==", CAFE_A_ID).get());
  if (cafeAStaff.size !== 1) {
    throw new Error(`Expected Manager A to see 1 staff in Cafe A, got ${cafeAStaff.size}`);
  }
  await assertSucceeds(
    mgrADb.collection("users").doc(WAITER_A).update({
      approvalStatus: "approved",
      updatedAt: pastTs(),
    })
  );

  // Waiter A writes an order in Cafe A; Waiter B writes an order in Cafe B
  await assertSucceeds(
    waiterADb.collection("orders").doc("ord_cafe_a_1").set({
      id: "ord_cafe_a_1",
      cafeId: CAFE_A_ID,
      userId: WAITER_A,
      status: "PREPARING",
      totalAmount: 120.0,
      updatedAt: pastTs(),
    })
  );
  await assertSucceeds(
    waiterBDb.collection("orders").doc("ord_cafe_b_1").set({
      id: "ord_cafe_b_1",
      cafeId: CAFE_B_ID,
      userId: WAITER_B,
      status: "PREPARING",
      totalAmount: 240.0,
      updatedAt: pastTs(),
    })
  );

  // Manager A sees ONLY Cafe A orders; Manager B sees ONLY Cafe B orders; cross-tenant queries FAIL
  const mgrAOrders = await assertSucceeds(mgrADb.collection("orders").where("cafeId", "==", CAFE_A_ID).get());
  if (mgrAOrders.size !== 1 || mgrAOrders.docs[0].id !== "ord_cafe_a_1") {
    throw new Error(`Expected Manager A to see only ord_cafe_a_1`);
  }
  const mgrBOrders = await assertSucceeds(mgrBDb.collection("orders").where("cafeId", "==", CAFE_B_ID).get());
  if (mgrBOrders.size !== 1 || mgrBOrders.docs[0].id !== "ord_cafe_b_1") {
    throw new Error(`Expected Manager B to see only ord_cafe_b_1`);
  }
  await assertFails(mgrADb.collection("orders").doc("ord_cafe_b_1").get());
  await assertFails(mgrBDb.collection("orders").doc("ord_cafe_a_1").get());
  await assertFails(mgrADb.collection("orders").where("cafeId", "==", CAFE_B_ID).get());
  await assertFails(mgrBDb.collection("orders").get());

  // Cross-cafe bank deposits, serveware, and shift reconciliations are also strictly isolated
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("bank_deposits").doc("dep_cafe_b").set({
      id: "dep_cafe_b",
      cafeId: CAFE_B_ID,
      userId: MGR_B,
      timestamp: 1700000020000,
      amount: 1200.0,
      bankName: "CBE",
      accountNumber: "1000",
      referenceNumber: "REF-B",
      cashierName: "Mgr B",
      createdAt: pastTs(),
      updatedAt: pastTs(),
    });
    await db.collection("serveware_records").doc("sw_cafe_a").set({
      id: "sw_cafe_a",
      cafeId: CAFE_A_ID,
      userId: WAITER_A,
      orderId: "ord_cafe_a_1",
      orderNumber: 1,
      tableNumber: 1,
      tableLocation: "Main",
      waiterName: "Waiter A",
      foodSummary: "1x Bunna",
      expectedDishes: 0,
      expectedCups: 1,
      expectedForks: 0,
      expectedSpoons: 1,
      expectedJuiceGlasses: 0,
      waiterDishes: 0,
      waiterCups: 0,
      waiterForks: 0,
      waiterSpoons: 0,
      waiterJuiceGlasses: 0,
      cashierDishes: 0,
      cashierCups: 0,
      cashierForks: 0,
      cashierSpoons: 0,
      cashierJuiceGlasses: 0,
      status: "ISSUED",
      createdAt: 1700000000000,
      waiterNote: "",
      cashierNote: "",
      updatedAt: pastTs(),
    });
    await db.collection("shift_reconciliations").doc("recon_cafe_a").set({
      id: "recon_cafe_a",
      cafeId: CAFE_A_ID,
      userId: WAITER_A,
      waiterId: "Waiter A",
      waiterName: "Waiter A",
      dateLabel: "2026-12-03",
      totalOrders: 1,
      totalRevenue: 120.0,
      cashOrdersCount: 1,
      cashRevenue: 120.0,
      telebirrOrdersCount: 0,
      telebirrRevenue: 0.0,
      cbeOrdersCount: 0,
      cbeRevenue: 0.0,
      takeawayFees: 0.0,
      unpaidOrdersCount: 0,
      unpaidRevenue: 0.0,
      countedCash: 120.0,
      discrepancy: 0.0,
      isSubmitted: true,
      note: "",
      cashierVerified: false,
      collectedCashByCashier: 0.0,
      verifiedDigitalAmount: 0.0,
      cashierNote: "",
      updatedAt: pastTs(),
    });
  });

  await assertFails(mgrADb.collection("bank_deposits").doc("dep_cafe_b").get());
  await assertFails(mgrADb.collection("bank_deposits").where("cafeId", "==", CAFE_B_ID).get());
  await assertFails(mgrBDb.collection("serveware_records").doc("sw_cafe_a").get());
  await assertFails(mgrBDb.collection("serveware_records").where("cafeId", "==", CAFE_A_ID).get());
  await assertFails(mgrBDb.collection("shift_reconciliations").doc("recon_cafe_a").get());
  await assertFails(mgrBDb.collection("shift_reconciliations").where("cafeId", "==", CAFE_A_ID).get());
  await assertSucceeds(mgrADb.collection("serveware_records").where("cafeId", "==", CAFE_A_ID).get());
  await assertSucceeds(mgrADb.collection("shift_reconciliations").where("cafeId", "==", CAFE_A_ID).get());
});

test("Cashier-only order deletion and unique single-use personal staff invites", async () => {
  const MGR = "mgr_del_test";
  const WAITER = "waiter_del_test";
  const CASHIER = "cashier_del_test";
  const OTHER_STAFF = "other_staff_invite_test";
  const INVITE_CODE = "GHW-8K2M-9P4Q";

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await seedCafeWorkspace(db, CAFE_A_ID, "Bole Gahwa", MGR);
    await db.collection("users").doc(MGR).set({
      cafeId: CAFE_A_ID, cafeName: "Bole Gahwa", userId: MGR,
      fullName: "Mgr", email: "mgr@cafe.com", phone: "0911000001",
      role: "Manager / ስራ አስኪያጅ", isManager: true, approvalStatus: "approved",
      createdAt: pastTs(), updatedAt: pastTs(),
    });
    await db.collection("users").doc(WAITER).set({
      cafeId: CAFE_A_ID, cafeName: "Bole Gahwa", userId: WAITER,
      fullName: "Waiter", email: "waiter@cafe.com", phone: "0911000002",
      role: "Waitstaff / አስተናጋጅ", isManager: false, approvalStatus: "approved",
      createdAt: pastTs(), updatedAt: pastTs(),
    });
    await db.collection("users").doc(CASHIER).set({
      cafeId: CAFE_A_ID, cafeName: "Bole Gahwa", userId: CASHIER,
      fullName: "Cashier", email: "cashier@cafe.com", phone: "0911000003",
      role: "Cashier / ገንዘብ ያዥ", isManager: false, approvalStatus: "approved",
      createdAt: pastTs(), updatedAt: pastTs(),
    });
  });

  const mgrDb = testEnv.authenticatedContext(MGR, { email: "mgr@cafe.com", email_verified: true }).firestore();
  const waiterDb = testEnv.authenticatedContext(WAITER, { email: "waiter@cafe.com", email_verified: true }).firestore();
  const cashierDb = testEnv.authenticatedContext(CASHIER, { email: "cashier@cafe.com", email_verified: true }).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_STAFF, { email: "newstaff@cafe.com", email_verified: true }).firestore();

  // Waiter places an unverified order -> Waiter and Manager CANNOT delete it; Cashier CAN cancel/delete it
  await assertSucceeds(
    waiterDb.collection("orders").doc("ord_cashier_delete_check").set({
      id: "ord_cashier_delete_check", cafeId: CAFE_A_ID, userId: WAITER,
      status: "PREPARING", totalAmount: 100.0, cashierVerified: false, updatedAt: pastTs(),
    })
  );
  await assertFails(waiterDb.collection("orders").doc("ord_cashier_delete_check").delete());
  await assertFails(mgrDb.collection("orders").doc("ord_cashier_delete_check").delete());
  await assertSucceeds(cashierDb.collection("orders").doc("ord_cashier_delete_check").delete());

  // Verified order CANNOT be hard-deleted (even by Cashier); it CAN be archived instead
  await assertSucceeds(
    waiterDb.collection("orders").doc("ord_verified_archive_check").set({
      id: "ord_verified_archive_check", cafeId: CAFE_A_ID, userId: WAITER,
      status: "SERVED", totalAmount: 250.0, cashierVerified: true, updatedAt: pastTs(),
    })
  );
  await assertFails(cashierDb.collection("orders").doc("ord_verified_archive_check").delete());
  await assertSucceeds(
    cashierDb.collection("orders").doc("ord_verified_archive_check").update({
      status: "ARCHIVED", updatedAt: pastTs(),
    })
  );
  await assertFails(cashierDb.collection("orders").doc("ord_verified_archive_check").delete());
  await assertFails(mgrDb.collection("orders").doc("ord_verified_archive_check").delete());

  // Waiter CANNOT create a personal staff invite; Manager CAN
  await assertFails(
    waiterDb.collection("staff_invites").doc(INVITE_CODE).set({
      code: INVITE_CODE, cafeId: CAFE_A_ID, cafeName: "Bole Gahwa",
      staffName: "New Staff", assignedRole: "Waitstaff / አስተናጋጅ", waiterSection: "ውስጥ",
      createdByUid: WAITER, status: "unused", usedByUid: "", usedByEmail: "",
      createdAtMs: 1700000000000, createdAt: pastTs(), updatedAt: pastTs(),
    })
  );
  await assertSucceeds(
    mgrDb.collection("staff_invites").doc(INVITE_CODE).set({
      code: INVITE_CODE, cafeId: CAFE_A_ID, cafeName: "Bole Gahwa",
      staffName: "New Staff", assignedRole: "Waitstaff / አስተናጋጅ", waiterSection: "ውስጥ",
      createdByUid: MGR, status: "unused", usedByUid: "", usedByEmail: "",
      createdAtMs: 1700000000000, createdAt: pastTs(), updatedAt: pastTs(),
    })
  );

  // Staff redeems personal code once; second redemption MUST fail
  await assertSucceeds(otherDb.collection("staff_invites").doc(INVITE_CODE).get());
  await assertSucceeds(
    otherDb.collection("staff_invites").doc(INVITE_CODE).update({
      status: "used", usedByUid: OTHER_STAFF, usedByEmail: "newstaff@cafe.com", updatedAt: pastTs(),
    })
  );
  await assertFails(
    waiterDb.collection("staff_invites").doc(INVITE_CODE).update({
      status: "used", usedByUid: WAITER, usedByEmail: "waiter@cafe.com", updatedAt: pastTs(),
    })
  );
});

test("menu_items and inventory: manager edits all, approved staff updates stock only, cross-cafe denied", async () => {
  const MGR = "stock_mgr_uid";
  const WAITER = "stock_waiter_uid";
  const OTHER_MGR = "other_cafe_mgr_uid";
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await seedCafeWorkspace(db, CAFE_A_ID, "Bole Gahwa", MGR);
    await seedCafeWorkspace(db, CAFE_B_ID, "Piassa Gahwa", OTHER_MGR);
    await db.collection("users").doc(MGR).set({
      userId: MGR, cafeId: CAFE_A_ID, cafeName: "Bole Gahwa", fullName: "Manager",
      email: "mgr@a.com", phone: "+251911000001", role: "Manager / ስራ አስኪያጅ",
      isManager: true, approvalStatus: "approved", createdAt: pastTs(), updatedAt: pastTs(),
    });
    await db.collection("users").doc(WAITER).set({
      userId: WAITER, cafeId: CAFE_A_ID, cafeName: "Bole Gahwa", fullName: "Waiter",
      email: "w@a.com", phone: "+251911000002", role: "Waitstaff / አስተናጋጅ",
      isManager: false, approvalStatus: "approved", createdAt: pastTs(), updatedAt: pastTs(),
    });
    await db.collection("users").doc(OTHER_MGR).set({
      userId: OTHER_MGR, cafeId: CAFE_B_ID, cafeName: "Piassa Gahwa", fullName: "Other Mgr",
      email: "mgr@b.com", phone: "+251911000003", role: "Manager / ስራ አስኪያጅ",
      isManager: true, approvalStatus: "approved", createdAt: pastTs(), updatedAt: pastTs(),
    });
  });

  const mgrDb = testEnv.authenticatedContext(MGR).firestore();
  const waiterDb = testEnv.authenticatedContext(WAITER).firestore();
  const otherMgrDb = testEnv.authenticatedContext(OTHER_MGR).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  const menuDocId = `${CAFE_A_ID}__m1`;
  const invDocId = `${CAFE_A_ID}__inv_0123456789abcdef01234567`;

  // Unauthenticated denied
  await assertFails(unauthDb.collection("menu_items").doc(menuDocId).get());
  await assertFails(unauthDb.collection("inventory").doc(invDocId).get());

  // Waiter cannot create menu item or inventory item
  await assertFails(
    waiterDb.collection("menu_items").doc(menuDocId).set({
      id: "m1", cafeId: CAFE_A_ID, userId: WAITER, name: "Coffee", category: "Hot",
      price: 35, description: "Hot", isAvailable: true, imageRes: "", costPrice: 14,
      stockQuantity: 80, trackStock: true, lowStockThreshold: 10, updatedAtMs: 1700000000000, updatedAt: pastTs(),
    })
  );

  // Manager creates menu item and inventory item
  await assertSucceeds(
    mgrDb.collection("menu_items").doc(menuDocId).set({
      id: "m1", cafeId: CAFE_A_ID, userId: MGR, name: "Coffee", category: "Hot",
      price: 35, description: "Hot", isAvailable: true, imageRes: "", costPrice: 14,
      stockQuantity: 80, trackStock: true, lowStockThreshold: 10, updatedAtMs: 1700000000000, updatedAt: pastTs(),
    })
  );
  await assertSucceeds(
    mgrDb.collection("inventory").doc(invDocId).set({
      docId: invDocId, cafeId: CAFE_A_ID, userId: MGR, itemName: "Coffee Beans",
      currentStock: 45, unitCost: 250, lowStockThreshold: 5, unit: "kg",
      updatedAtMs: 1700000000000, updatedAt: pastTs(),
    })
  );

  // Waiter can list cafe menu/inventory and update ONLY stock fields
  await assertSucceeds(waiterDb.collection("menu_items").where("cafeId", "==", CAFE_A_ID).get());
  await assertSucceeds(waiterDb.collection("inventory").where("cafeId", "==", CAFE_A_ID).get());
  await assertSucceeds(
    waiterDb.collection("menu_items").doc(menuDocId).update({
      stockQuantity: 78, isAvailable: true, updatedAtMs: 1700000001000, updatedAt: pastTs(), userId: WAITER,
    })
  );
  await assertSucceeds(
    waiterDb.collection("inventory").doc(invDocId).update({
      currentStock: 44.5, updatedAtMs: 1700000001000, updatedAt: pastTs(), userId: WAITER,
    })
  );

  // Waiter cannot change price or cost
  await assertFails(
    waiterDb.collection("menu_items").doc(menuDocId).update({
      price: 1, updatedAtMs: 1700000002000, updatedAt: pastTs(), userId: WAITER,
    })
  );
  await assertFails(
    waiterDb.collection("inventory").doc(invDocId).update({
      unitCost: 1, updatedAtMs: 1700000002000, updatedAt: pastTs(), userId: WAITER,
    })
  );

  // Other cafe manager cannot read, edit, or delete
  await assertFails(otherMgrDb.collection("menu_items").doc(menuDocId).get());
  await assertFails(otherMgrDb.collection("inventory").doc(invDocId).delete());
});




