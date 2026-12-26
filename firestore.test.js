const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_trader_01";
const BOB_UID = "bob_trader_02";
const ADMIN_UID = "admin_01";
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users are denied across private and trading collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("wallets").doc(ALICE_UID).get());
  await assertFails(db.collection("trades").where("userId", "==", ALICE_UID).get());
  await assertFails(db.collection("leaderboard").get());
  await assertFails(db.collection("audit_logs").get());
});

test("User account creation enforces trader role and blocks self-escalation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set({
    userId: ALICE_UID,
    email: "alice@example.com",
    displayName: "Alice Trader",
    role: "trader",
    status: "active",
    referralCode: "NOVAALICE",
    preferredLanguage: "en",
    createdAt: now,
    updatedAt: now,
  }));

  await assertFails(aliceDb.collection("users").doc(ALICE_UID).update({
    role: "admin",
    updatedAt: new Date(Date.now() - 500),
  }));

  await assertFails(aliceDb.collection("users").doc(BOB_UID).set({
    userId: BOB_UID,
    displayName: "Spoof",
    role: "admin",
    status: "active",
    referralCode: "SPOOF123",
    preferredLanguage: "en",
    createdAt: now,
    updatedAt: now,
  }));
});

test("Demo wallet starts at 10000 and keeps real trading strictly disabled", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(aliceDb.collection("wallets").doc(ALICE_UID).set({
    userId: ALICE_UID,
    demoBalance: 10000,
    demoDepositedTotal: 10000,
    demoResetCount: 0,
    realBalance: 0,
    realTradingEnabled: false,
    currency: "BDT",
    createdAt: now,
    updatedAt: now,
  }));

  // Cross-user read denied
  await assertFails(bobDb.collection("wallets").doc(ALICE_UID).get());

  // Cannot enable realTradingEnabled or inflate realBalance
  await assertFails(aliceDb.collection("wallets").doc(ALICE_UID).update({
    realTradingEnabled: true,
    updatedAt: new Date(Date.now() - 500),
  }));
  await assertFails(aliceDb.collection("wallets").doc(ALICE_UID).update({
    realBalance: 50000,
    updatedAt: new Date(Date.now() - 500),
  }));

  // Valid demo balance update succeeds
  await assertSucceeds(aliceDb.collection("wallets").doc(ALICE_UID).update({
    demoBalance: 10500,
    updatedAt: new Date(Date.now() - 500),
  }));
});

test("Trades enforce >=5s duration, user isolation, and terminal state lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);
  const openMs = Date.now() - 6000;

  // Reject duration < 5s
  await assertFails(aliceDb.collection("trades").doc("short_trade").set({
    userId: ALICE_UID,
    tradeCode: "NV-1001",
    assetSymbol: "BTC/USD",
    direction: "BUY",
    amount: 500,
    payoutPct: 86,
    entryPrice: 95000,
    exitPrice: 0,
    durationSeconds: 3,
    openedAtMs: openMs,
    expiresAtMs: openMs + 3000,
    status: "OPEN",
    result: "PENDING",
    profitLoss: 0,
    marketMode: "LIVE_CRYPTO",
    createdAt: now,
    updatedAt: now,
  }));

  // Valid trade create
  await assertSucceeds(aliceDb.collection("trades").doc("trade_001").set({
    userId: ALICE_UID,
    tradeCode: "NV-1002",
    assetSymbol: "BTC/USD",
    direction: "BUY",
    amount: 500,
    payoutPct: 86,
    entryPrice: 95000,
    exitPrice: 0,
    durationSeconds: 15,
    openedAtMs: openMs,
    expiresAtMs: openMs + 15000,
    status: "OPEN",
    result: "PENDING",
    profitLoss: 0,
    marketMode: "LIVE_CRYPTO",
    createdAt: now,
    updatedAt: now,
  }));

  // Scoped list query succeeds, unfiltered denied
  await assertSucceeds(aliceDb.collection("trades").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("trades").get());
  await assertFails(bobDb.collection("trades").doc("trade_001").get());

  // Settle trade once
  await assertSucceeds(aliceDb.collection("trades").doc("trade_001").update({
    exitPrice: 95100,
    status: "SETTLED",
    result: "WIN",
    profitLoss: 430,
    updatedAt: new Date(Date.now() - 500),
  }));

  // Terminal state lock: cannot rewrite settled trade
  await assertFails(aliceDb.collection("trades").doc("trade_001").update({
    exitPrice: 95200,
    result: "LOSS",
    profitLoss: -500,
    updatedAt: new Date(Date.now() - 200),
  }));
});

test("Admin role can manage assets and settings; unverified spoofed admin email is rejected", async () => {
  const spoofDb = testEnv.authenticatedContext("spoof_uid", {
    email: "skvai4771@gmail.com",
    email_verified: false,
  }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "skvai4771@gmail.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 1000);

  const assetPayload = {
    symbol: "BTC/USD",
    name: "Bitcoin / US Dollar",
    category: "CRYPTO",
    payoutPct: 86,
    enabled: true,
    feedSource: "LIVE_CRYPTO",
    minAmount: 50,
    maxAmount: 50000,
    createdAt: now,
    updatedAt: now,
  };

  await assertFails(spoofDb.collection("assets").doc("BTCUSD").set(assetPayload));
  await assertSucceeds(adminDb.collection("assets").doc("BTCUSD").set(assetPayload));
  await assertSucceeds(adminDb.collection("admin_settings").doc("global").set({
    realTradingEnabled: false,
    minDurationSeconds: 5,
    defaultDemoBalance: 10000,
    serviceFeePct: 0,
    subscriptionRevenueBdt: 0,
    adRevenueBdt: 0,
    sponsorshipRevenueBdt: 0,
    maintenanceMode: false,
    createdAt: now,
    updatedAt: now,
  }));
  await assertFails(adminDb.collection("admin_settings").doc("global").update({
    realTradingEnabled: true,
    updatedAt: new Date(Date.now() - 500),
  }));
});
