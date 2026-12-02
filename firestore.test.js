const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";
const ADMIN_UID = "admin_uid_999";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validRoundPayload(overrides = {}) {
  const now = new Date(Date.now() - 5000);
  return {
    title: "Flagship Titanium Pro Kit",
    subtitle: "Unlocked 256GB + Studio Buds",
    category: "Flagship Tech",
    imageKey: "img_hero_flagship",
    msrpCents: 119900,
    procurementCostCents: 89000,
    voucherPackPriceCents: 199,
    voucherCreditCents: 200,
    ticketsPerPack: 1,
    totalShares: 500,
    soldShares: 120,
    perUserCap: 20,
    roundNumber: 101,
    autoRestock: true,
    status: "ACTIVE",
    visibility: "PUBLIC",
    valueA: 0,
    valueB: 0,
    externalSourceLabel: "S&P 500 Closing Index Tail",
    externalSourceUrl: "https://www.spglobal.com/spdji/",
    winningTicketNumber: 0,
    winnerUserId: "",
    winnerAlias: "",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validUserPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 5000);
  return {
    userId: uid,
    displayName: "Alice M.",
    email: "alice@example.com",
    storeCreditCents: 500,
    amoeStreakDays: 0,
    lastAmoeCheckInDate: "",
    accountStatus: "ACTIVE",
    riskScore: 0,
    deviceIntegrity: "VERIFIED",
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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("rounds").where("visibility", "==", "PUBLIC").get());
  await assertFails(unauthDb.collection("store_items").where("catalogVisibility", "==", "PUBLIC").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));
});

test("User account creation, partial update, and privilege escalation guards", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Owner cannot mint initial storeCreditCents != 500 or set FROZEN on create
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID, { storeCreditCents: 900 }))
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID, { accountStatus: "FROZEN" }))
  );

  // Valid create (500 cents welcome credit)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID))
  );

  // Valid owner update (e.g. acquiring $2.00 store credit + AMOE check-in)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      storeCreditCents: 700,
      amoeStreakDays: 1,
      lastAmoeCheckInDate: "2026-11-30",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject owner trying to alter riskScore or accountStatus
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      riskScore: 99,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read/write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ displayName: "Hacked" }));
});

test("Admin bootstrapping, email_verified spoofing guard, and rounds CRUD", async () => {
  const verifiedAdminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "mythgenious@gmail.com",
    email_verified: true,
  }).firestore();

  const spoofedAdminDb = testEnv.authenticatedContext("spoof_uid", {
    email: "mythgenious@gmail.com",
    email_verified: false,
  }).firestore();

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Spoofed unverified admin & regular user cannot create rounds
  await assertFails(spoofedAdminDb.collection("rounds").doc("round_1").set(validRoundPayload()));
  await assertFails(aliceDb.collection("rounds").doc("round_1").set(validRoundPayload()));

  // Verified admin creates round + audit record atomically in a single WriteBatch
  const batch = verifiedAdminDb.batch();
  const roundRef = verifiedAdminDb.collection("rounds").doc("round_1");
  batch.set(roundRef, validRoundPayload());
  batch.set(roundRef.collection("audit_records").doc("seed_1"), {
    roundId: "round_1",
    userId: ADMIN_UID,
    alias: "M***a",
    ticketNumber: 10000001,
    timestampDisplay: "10:15:22.411",
    timeFactorValue: 101522411,
    entryMethod: "VOUCHER_PACK",
    auditVisibility: "PUBLIC",
    createdAt: new Date(Date.now() - 5000),
  });
  await assertSucceeds(batch.commit());

  // Filtered public list query succeeds; unfiltered query fails
  await assertSucceeds(aliceDb.collection("rounds").where("visibility", "==", "PUBLIC").get());
  await assertFails(aliceDb.collection("rounds").get());
});

test("Round participation increments soldShares, writes audit_record and user entry, blocks price tampering", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("rounds").doc("round_1").set(validRoundPayload({ soldShares: 499, totalShares: 500 }));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Regular user cannot tamper with msrpCents or totalShares
  await assertFails(
    aliceDb.collection("rounds").doc("round_1").update({
      soldShares: 500,
      msrpCents: 1,
      updatedAt: now,
    })
  );

  // Valid final-share reveal update on round
  await assertSucceeds(
    aliceDb.collection("rounds").doc("round_1").update({
      soldShares: 500,
      status: "REVEALED",
      valueA: 1122334455,
      valueB: 58391,
      winningTicketNumber: 10000412,
      winnerUserId: ALICE_UID,
      winnerAlias: "Alice M.",
      updatedAt: now,
    })
  );

  // Public audit record creation & filtered query
  await assertSucceeds(
    aliceDb.collection("rounds").doc("round_1").collection("audit_records").doc("rec_1").set({
      roundId: "round_1",
      userId: ALICE_UID,
      alias: "Al***",
      ticketNumber: 10000500,
      timestampDisplay: "22:30:11.412",
      timeFactorValue: 223011412,
      entryMethod: "AMOE_DAILY",
      auditVisibility: "PUBLIC",
      createdAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("rounds").doc("round_1").collection("audit_records")
      .where("auditVisibility", "==", "PUBLIC").get()
  );

  // User entry creation & cross-user isolation
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("entries").doc("entry_1").set({
      userId: ALICE_UID,
      roundId: "round_1",
      roundTitle: "Flagship Titanium Pro Kit",
      imageKey: "img_hero_flagship",
      entryMethod: "VOUCHER_PACK",
      ticketStart: 10000500,
      ticketCount: 1,
      creditGrantedCents: 200,
      paidCents: 199,
      status: "WON",
      winningTicketNumber: 10000500,
      createdAt: now,
      updatedAt: now,
    })
  );

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("entries").get());
});

test("Winner claims PII isolation, store items/orders, reviews, and admin-only risk_events", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const now = new Date(Date.now() - 5000);
    await db.collection("rounds").doc("round_1").set(validRoundPayload());
    await db.collection("store_items").doc("item_1").set({
      title: "65W GaN Fast Charger",
      description: "Dual USB-C compact power adapter",
      category: "Power",
      imageKey: "img_prod_gear",
      creditCostCents: 2400,
      stockCount: 15,
      catalogVisibility: "PUBLIC",
      createdAt: now,
      updatedAt: now,
    });
    await db.collection("users").doc(ALICE_UID).collection("entries").doc("entry_1").set({
      userId: ALICE_UID,
      roundId: "round_1",
      roundTitle: "Flagship Titanium Pro Kit",
      imageKey: "img_hero_flagship",
      entryMethod: "VOUCHER_PACK",
      ticketStart: 10000001,
      ticketCount: 1,
      creditGrantedCents: 200,
      paidCents: 199,
      status: "WON",
      winningTicketNumber: 10000001,
      createdAt: now,
      updatedAt: now,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "mythgenious@gmail.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 1000);

  // Alice creates her overseas prize claim (PII)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("claims").doc("claim_1").set({
      userId: ALICE_UID,
      entryId: "entry_1",
      roundId: "round_1",
      roundTitle: "Flagship Titanium Pro Kit",
      claimType: "PHYSICAL_SHIPPING",
      creditExchangeCents: 0,
      recipientName: "Alice Mercer",
      phone: "+1-415-555-0192",
      country: "United States",
      stateProvince: "CA",
      city: "San Francisco",
      postalCode: "94107",
      streetAddress: "500 Howard St Apt 4B",
      carrier: "YunExpress",
      trackingNumber: "YT2431980028194",
      logisticsStatus: "IN_TRANSIT",
      reviewSubmitted: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot read Alice's PII claim
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("claims").doc("claim_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("claims").get());

  // Store item query + order creation
  await assertSucceeds(aliceDb.collection("store_items").where("catalogVisibility", "==", "PUBLIC").get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("orders").doc("order_1").set({
      userId: ALICE_UID,
      itemId: "item_1",
      itemTitle: "65W GaN Fast Charger",
      imageKey: "img_prod_gear",
      creditUsedCents: 2400,
      shippingAddressSummary: "San Francisco, CA, US",
      status: "CONFIRMED",
      trackingNumber: "VD-ORD-8821",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Community review
  await assertSucceeds(
    aliceDb.collection("reviews").doc("rev_1").set({
      userId: ALICE_UID,
      authorAlias: "Alice M.",
      roundTitle: "Flagship Titanium Pro Kit",
      rating: 5,
      comment: "Delivered via YunExpress in 5 days! Verified the draw math myself.",
      photoLabel: "Unboxing Photo Attached",
      moderationStatus: "APPROVED",
      createdAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("reviews").where("moderationStatus", "==", "APPROVED").get());

  // Risk events strictly admin-only
  await assertFails(aliceDb.collection("risk_events").get());
  await assertSucceeds(
    adminDb.collection("risk_events").doc("risk_1").set({
      userId: BOB_UID,
      userAlias: "Bob_Test",
      eventType: "VELOCITY_AMOE",
      severity: "HIGH",
      summary: "Rapid AMOE requests detected across duplicate device fingerprint",
      resolution: "OPEN",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(adminDb.collection("risk_events").get());
});
