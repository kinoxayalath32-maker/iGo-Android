const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_001";
const BOB_UID = "bob_uid_002";
const CHARLIE_UID = "charlie_uid_003";
const ADMIN_UID = "admin_uid_000";
const ADMIN_EMAIL = "kinoxayalath32@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(offsetMs = 2000) {
  return new Date(Date.now() - offsetMs);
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
  await assertFails(unauthDb.collection("users").get());
  await assertFails(unauthDb.collection("groups").doc("IGO123").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      shortId: "IGO-000001",
      createdAt: pastDate(),
      updatedAt: pastDate(),
      lastActiveAt: pastDate(),
    })
  );
});

test("User profile isolation and verified admin directory access", async () => {
  const aliceDb = testEnv
    .authenticatedContext(ALICE_UID, {
      email: "alice@example.com",
      email_verified: true,
    })
    .firestore();
  const bobDb = testEnv
    .authenticatedContext(BOB_UID, {
      email: "bob@example.com",
      email_verified: true,
    })
    .firestore();
  const spoofedAdminDb = testEnv
    .authenticatedContext("spoof_uid", {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();
  const verifiedAdminDb = testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  const ts = pastDate(5000);
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      shortId: "IGO-111111",
      createdAt: ts,
      updatedAt: ts,
      lastActiveAt: ts,
    })
  );

  // Partial update on own profile succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice Updated",
      updatedAt: pastDate(1000),
      lastActiveAt: pastDate(1000),
    })
  );

  // Reject future tampered timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      lastActiveAt: new Date(Date.now() + 60000),
      updatedAt: pastDate(1000),
    })
  );

  // Non-admin Bob cannot read or list Alice's profile
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());

  // Spoofed unverified admin email cannot list users
  await assertFails(spoofedAdminDb.collection("users").get());

  // Verified admin (kinoxayalath32@gmail.com) can list users for user-count analytics
  await assertSucceeds(verifiedAdminDb.collection("users").get());
});

test("Group creation, passcode secret isolation, password joinProof, and query alignment", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const ts = pastDate(5000);

  // Alice creates password-protected group IGO888 in atomic batch matching ShareBillRepository.createGroup
  const createBatch = aliceDb.batch();
  const groupRef = aliceDb.collection("groups").doc("IGO888");
  createBatch.set(groupRef, {
    groupCode: "IGO888",
    name: "Luang Prabang Trip",
    currency: "THB",
    hasPassword: true,
    ownerId: ALICE_UID,
    memberUids: [ALICE_UID],
    memberCount: 1,
    createdAt: ts,
    updatedAt: ts,
  });
  createBatch.set(groupRef.collection("private").doc("secret"), {
    ownerId: ALICE_UID,
    passcode: "secret99",
    updatedAt: ts,
  });
  createBatch.set(groupRef.collection("members").doc(ALICE_UID), {
    userId: ALICE_UID,
    displayName: "Alice",
    shortId: "IGO-111111",
    role: "OWNER",
    activeNow: true,
    lastActiveAt: ts,
    joinedAt: ts,
  });
  await assertSucceeds(createBatch.commit());

  // Unfiltered list on groups must fail for regular users
  await assertFails(bobDb.collection("groups").get());

  // Scoped memberUids query succeeds for Alice
  await assertSucceeds(
    aliceDb.collection("groups").where("memberUids", "array-contains", ALICE_UID).get()
  );

  // Non-member Bob cannot read group passcode secret or members/expenses
  await assertFails(bobDb.collection("groups").doc("IGO888").collection("private").doc("secret").get());
  await assertFails(bobDb.collection("groups").doc("IGO888").collection("members").get());

  // Bob fails to join with wrong passcode
  const wrongBatch = bobDb.batch();
  const bobGroupRef = bobDb.collection("groups").doc("IGO888");
  wrongBatch.set(bobGroupRef.collection("joinProofs").doc(BOB_UID), {
    userId: BOB_UID,
    passcode: "wrongpass",
    createdAt: pastDate(1000),
  });
  wrongBatch.update(bobGroupRef, {
    memberUids: [ALICE_UID, BOB_UID],
    memberCount: 2,
    updatedAt: pastDate(1000),
  });
  wrongBatch.set(bobGroupRef.collection("members").doc(BOB_UID), {
    userId: BOB_UID,
    displayName: "Bob",
    shortId: "IGO-222222",
    role: "MEMBER",
    activeNow: true,
    lastActiveAt: pastDate(1000),
    joinedAt: pastDate(1000),
  });
  await assertFails(wrongBatch.commit());

  // Bob succeeds with exact matching passcode
  const validBatch = bobDb.batch();
  validBatch.set(bobGroupRef.collection("joinProofs").doc(BOB_UID), {
    userId: BOB_UID,
    passcode: "secret99",
    createdAt: pastDate(1000),
  });
  validBatch.update(bobGroupRef, {
    memberUids: [ALICE_UID, BOB_UID],
    memberCount: 2,
    updatedAt: pastDate(1000),
  });
  validBatch.set(bobGroupRef.collection("members").doc(BOB_UID), {
    userId: BOB_UID,
    displayName: "Bob",
    shortId: "IGO-222222",
    role: "MEMBER",
    activeNow: true,
    lastActiveAt: pastDate(1000),
    joinedAt: pastDate(1000),
  });
  await assertSucceeds(validBatch.commit());

  // Joined member Bob can now read group secret & members; non-member Charlie still cannot
  await assertSucceeds(bobGroupRef.collection("private").doc("secret").get());
  await assertSucceeds(bobGroupRef.collection("members").get());
  await assertFails(charlieDb.collection("groups").doc("IGO888").collection("members").get());
});

test("Expenses with frozen allocations, remainderStats, calculationHistory, and settlements", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const admin = context.firestore();
    const ts = pastDate(10000);
    await admin.collection("groups").doc("IGO555").set({
      groupCode: "IGO555",
      name: "Dinner",
      currency: "THB",
      hasPassword: false,
      ownerId: ALICE_UID,
      memberUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      memberCount: 3,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const ts = pastDate(2000);

  // Alice adds an expense + allocations + remainderStats + history
  const expBatch = aliceDb.batch();
  const gRef = aliceDb.collection("groups").doc("IGO555");
  expBatch.set(gRef.collection("expenses").doc("exp_1"), {
    groupId: "IGO555",
    description: "Coffee",
    amount: 100.0,
    paidByUid: ALICE_UID,
    paidByName: "Alice",
    participantUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
    allocations: [
      { userId: ALICE_UID, allocatedMinorUnits: 3334, allocatedAmount: 33.34, remainderUnits: 1 },
      { userId: BOB_UID, allocatedMinorUnits: 3333, allocatedAmount: 33.33, remainderUnits: 0 },
      { userId: CHARLIE_UID, allocatedMinorUnits: 3333, allocatedAmount: 33.33, remainderUnits: 0 },
    ],
    createdByUid: ALICE_UID,
    createdAt: ts,
    updatedAt: ts,
  });
  expBatch.set(gRef.collection("remainderStats").doc(ALICE_UID), {
    userId: ALICE_UID,
    opportunityCount: 1,
    receivedUnits: 1,
    lastReceivedAt: Date.now() - 2000,
    rotationOrder: 0,
    updatedAt: ts,
  });
  expBatch.set(gRef.collection("calculationHistory").doc("hist_1"), {
    expenseId: "exp_1",
    groupCode: "IGO555",
    originalAmount: 100.0,
    totalMinorUnits: 10000,
    minorUnitsPerMajor: 100,
    currency: "THB",
    participantUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
    baseMinorUnits: 3333,
    remainderMinorUnits: 1,
    allocationsSummary: "alice:3334:+1;bob:3333:+0;charlie:3333:+0",
    calculatedAt: ts,
  });
  expBatch.update(gRef, { updatedAt: ts });
  await assertSucceeds(expBatch.commit());

  // Bob submits settlement request to Alice
  await assertSucceeds(
    bobDb.collection("groups").doc("IGO555").collection("settlements").doc("settle_1").set({
      groupId: "IGO555",
      fromUid: BOB_UID,
      fromName: "Bob",
      toUid: ALICE_UID,
      toName: "Alice",
      amount: 33.33,
      note: "BCEL One",
      status: "PENDING",
      createdByUid: BOB_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Third-party Charlie cannot approve Bob->Alice settlement
  await assertFails(
    charlieDb.collection("groups").doc("IGO555").collection("settlements").doc("settle_1").update({
      status: "APPROVED",
      updatedAt: pastDate(500),
    })
  );

  // Shadow update mutating settlement amount fails even for receiver Alice
  await assertFails(
    aliceDb.collection("groups").doc("IGO555").collection("settlements").doc("settle_1").update({
      status: "APPROVED",
      amount: 999999.0,
      updatedAt: pastDate(500),
    })
  );

  // Receiver Alice approves settlement cleanly
  await assertSucceeds(
    aliceDb.collection("groups").doc("IGO555").collection("settlements").doc("settle_1").update({
      status: "APPROVED",
      updatedAt: pastDate(500),
    })
  );

  // Group owner Alice CANNOT create an immediately APPROVED settlement where Charlie is the recipient
  await assertFails(
    aliceDb.collection("groups").doc("IGO555").collection("settlements").doc("settle_owner_auto").set({
      groupId: "IGO555",
      fromUid: BOB_UID,
      fromName: "Bob",
      toUid: CHARLIE_UID,
      toName: "Charlie",
      amount: 10.0,
      note: "Owner bypass attempt",
      status: "APPROVED",
      createdByUid: ALICE_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob submits a PENDING settlement to Charlie
  await assertSucceeds(
    bobDb.collection("groups").doc("IGO555").collection("settlements").doc("settle_2").set({
      groupId: "IGO555",
      fromUid: BOB_UID,
      fromName: "Bob",
      toUid: CHARLIE_UID,
      toName: "Charlie",
      amount: 15.0,
      note: "PromptPay",
      status: "PENDING",
      createdByUid: BOB_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Group owner Alice CANNOT approve or reject Bob->Charlie settlement (only recipient Charlie can)
  await assertFails(
    aliceDb.collection("groups").doc("IGO555").collection("settlements").doc("settle_2").update({
      status: "APPROVED",
      updatedAt: pastDate(400),
    })
  );
  await assertFails(
    aliceDb.collection("groups").doc("IGO555").collection("settlements").doc("settle_2").update({
      status: "REJECTED",
      updatedAt: pastDate(400),
    })
  );

  // Recipient Charlie approves Bob->Charlie settlement cleanly
  await assertSucceeds(
    charlieDb.collection("groups").doc("IGO555").collection("settlements").doc("settle_2").update({
      status: "APPROVED",
      updatedAt: pastDate(400),
    })
  );
});
