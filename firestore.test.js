const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_101";
const BOB_UID = "bob_uid_202";
const CHARLIE_UID = "charlie_uid_303";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function nowPast() {
  return new Date(Date.now() - 2000);
}

function validUserPayload(uid, code, username) {
  const ts = nowPast();
  return {
    userId: uid,
    playerCode: code,
    username: username,
    usernameLower: username.toLowerCase(),
    avatarUrl: "preset:crown",
    level: 1,
    xp: 0,
    coins: 10000,
    gamesPlayed: 0,
    gamesWon: 0,
    dailySentCoins: 0,
    lastTransferDay: "2026-11-26",
    lastDailyClaimDay: "",
    lastSpinDay: "",
    onlineStatus: "online",
    discoverable: true,
    lastSeenAt: ts,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validPublicProfile(uid, code, username, discoverable = true) {
  const ts = nowPast();
  return {
    userId: uid,
    playerCode: code,
    username: username,
    usernameLower: username.toLowerCase(),
    avatarUrl: "preset:crown",
    level: 1,
    coins: 10000,
    gamesWon: 0,
    onlineStatus: "online",
    discoverable,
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

test("Unauthenticated users are blocked from all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("public_profiles").where("discoverable", "==", true).get());
  await assertFails(unauthDb.collection("game_rooms").where("privateRoom", "==", false).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID, "RP1001", "Alice")));
});

test("User account creation enforces starter coins=10000 and owner isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID, "RP1001", "Alice")));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Cross-user read/write blocked
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ username: "Hacked", updatedAt: nowPast() }));

  // Forged starter balance blocked
  const forged = validUserPayload(BOB_UID, "RP2002", "Bob");
  forged.coins = 9999999;
  await assertFails(bobDb.collection("users").doc(BOB_UID).set(forged));

  // Unfiltered list on users blocked
  await assertFails(aliceDb.collection("users").get());
});

test("Public profiles honor discoverable flag on list and get", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(aliceDb.collection("public_profiles").doc(ALICE_UID).set(validPublicProfile(ALICE_UID, "RP1001", "Alice", true)));
  await assertSucceeds(bobDb.collection("public_profiles").doc(BOB_UID).set(validPublicProfile(BOB_UID, "RP2002", "Bob", false)));

  // Filtered discoverable query succeeds
  await assertSucceeds(aliceDb.collection("public_profiles").where("discoverable", "==", true).get());
  // Unfiltered list fails
  await assertFails(aliceDb.collection("public_profiles").get());
  // Non-discoverable profile cannot be fetched by others
  await assertFails(aliceDb.collection("public_profiles").doc(BOB_UID).get());
  // Owner can still fetch own hidden profile
  await assertSucceeds(bobDb.collection("public_profiles").doc(BOB_UID).get());
});

test("Friend request flow and bidirectional friend approval with batch", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const ts = nowPast();
  const reqId = `${ALICE_UID}_${BOB_UID}`;

  await assertSucceeds(
    aliceDb.collection("friend_requests").doc(reqId).set({
      fromUid: ALICE_UID,
      fromUsername: "Alice",
      fromPlayerCode: "RP1001",
      fromAvatarUrl: "preset:crown",
      toUid: BOB_UID,
      toUsername: "Bob",
      toPlayerCode: "RP2002",
      toAvatarUrl: "preset:crown",
      participantUids: [ALICE_UID, BOB_UID],
      status: "pending",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Charlie cannot read or hijack friend request
  await assertFails(charlieDb.collection("friend_requests").doc(reqId).get());
  await assertFails(charlieDb.collection("friend_requests").get());

  // Bob accepts and adds both friend entries in atomic batch
  const batch = bobDb.batch();
  batch.update(bobDb.collection("friend_requests").doc(reqId), { status: "accepted", updatedAt: nowPast() });
  batch.set(bobDb.collection("users").doc(BOB_UID).collection("friends").doc(ALICE_UID), {
    friendUid: ALICE_UID,
    friendCode: "RP1001",
    friendUsername: "Alice",
    friendAvatarUrl: "preset:crown",
    status: "accepted",
    requestId: reqId,
    createdAt: nowPast(),
    updatedAt: nowPast(),
  });
  batch.set(bobDb.collection("users").doc(ALICE_UID).collection("friends").doc(BOB_UID), {
    friendUid: BOB_UID,
    friendCode: "RP2002",
    friendUsername: "Bob",
    friendAvatarUrl: "preset:crown",
    status: "accepted",
    requestId: reqId,
    createdAt: nowPast(),
    updatedAt: nowPast(),
  });
  await assertSucceeds(batch.commit());
});

test("Virtual coin transfer validates friendship, atomic balance deduction, and settlement", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID, "RP1001", "Alice")));
  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).set(validUserPayload(BOB_UID, "RP2002", "Bob")));
  await assertSucceeds(charlieDb.collection("users").doc(CHARLIE_UID).set(validUserPayload(CHARLIE_UID, "RP3003", "Charlie")));

  // Establish Alice-Bob friendship
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).collection("friends").doc(BOB_UID).set({
      friendUid: BOB_UID,
      friendCode: "RP2002",
      friendUsername: "Bob",
      status: "accepted",
      requestId: "req_1",
      createdAt: nowPast(),
      updatedAt: nowPast(),
    });
  });

  // Transfer to non-friend Charlie MUST FAIL
  const badTransferId = "tx_non_friend";
  const badBatch = aliceDb.batch();
  badBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    coins: 9500,
    dailySentCoins: 500,
    lastTransferDay: "2026-11-26",
    updatedAt: nowPast(),
  });
  badBatch.set(aliceDb.collection("coin_transfers").doc(badTransferId), {
    senderId: ALICE_UID,
    senderUsername: "Alice",
    senderPlayerCode: "RP1001",
    recipientId: CHARLIE_UID,
    recipientUsername: "Charlie",
    recipientPlayerCode: "RP3003",
    amount: 500,
    note: "Gift",
    participantUids: [ALICE_UID, CHARLIE_UID],
    creditedToRecipient: false,
    clientRequestId: badTransferId,
    createdAt: nowPast(),
    updatedAt: nowPast(),
  });
  await assertFails(badBatch.commit());

  // Transfer to friend Bob without deducting Alice's balance MUST FAIL
  await assertFails(
    aliceDb.collection("coin_transfers").doc("tx_cheat").set({
      senderId: ALICE_UID,
      senderUsername: "Alice",
      senderPlayerCode: "RP1001",
      recipientId: BOB_UID,
      recipientUsername: "Bob",
      recipientPlayerCode: "RP2002",
      amount: 500,
      participantUids: [ALICE_UID, BOB_UID],
      creditedToRecipient: false,
      clientRequestId: "tx_cheat",
      createdAt: nowPast(),
      updatedAt: nowPast(),
    })
  );

  // Valid atomic transfer to friend Bob succeeds
  const validTransferId = "tx_valid_1";
  const goodBatch = aliceDb.batch();
  goodBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    coins: 9500,
    dailySentCoins: 500,
    lastTransferDay: "2026-11-26",
    updatedAt: nowPast(),
  });
  goodBatch.set(aliceDb.collection("coin_transfers").doc(validTransferId), {
    senderId: ALICE_UID,
    senderUsername: "Alice",
    senderPlayerCode: "RP1001",
    recipientId: BOB_UID,
    recipientUsername: "Bob",
    recipientPlayerCode: "RP2002",
    amount: 500,
    note: "Good luck!",
    participantUids: [ALICE_UID, BOB_UID],
    creditedToRecipient: false,
    clientRequestId: validTransferId,
    createdAt: nowPast(),
    updatedAt: nowPast(),
  });
  await assertSucceeds(goodBatch.commit());

  // Bob settles incoming transfer atomically
  const settleBatch = bobDb.batch();
  settleBatch.update(bobDb.collection("coin_transfers").doc(validTransferId), {
    creditedToRecipient: true,
    updatedAt: nowPast(),
  });
  settleBatch.update(bobDb.collection("users").doc(BOB_UID), {
    coins: 10500,
    lastClaimedTransferId: validTransferId,
    updatedAt: nowPast(),
  });
  await assertSucceeds(settleBatch.commit());
});

test("Game rooms and moderated chat enforce membership and schema bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const ts = nowPast();

  await assertSucceeds(
    aliceDb.collection("game_rooms").doc("RP4829").set({
      roomCode: "RP4829",
      hostUid: ALICE_UID,
      gameMode: "private_room",
      privateRoom: true,
      bootAmount: 100,
      potAmount: 100,
      currentStake: 100,
      status: "waiting",
      roundNumber: 0,
      turnUid: ALICE_UID,
      winnerUid: "",
      winnerSummary: "",
      playerUids: [ALICE_UID],
      seats: {
        [ALICE_UID]: {
          uid: ALICE_UID,
          username: "Alice",
          ready: true,
          packed: false,
          seenCards: false,
          cards: [],
        },
      },
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Bob joins by Room ID
  await assertSucceeds(
    bobDb.collection("game_rooms").doc("RP4829").update({
      playerUids: [ALICE_UID, BOB_UID],
      seats: {
        [ALICE_UID]: { uid: ALICE_UID, username: "Alice", ready: true, packed: false, seenCards: false, cards: [] },
        [BOB_UID]: { uid: BOB_UID, username: "Bob", ready: false, packed: false, seenCards: false, cards: [] },
      },
      updatedAt: nowPast(),
    })
  );

  // Bob can post chat inside joined room; Charlie cannot
  await assertSucceeds(
    bobDb.collection("game_rooms").doc("RP4829").collection("chat").doc("msg1").set({
      roomId: "RP4829",
      senderUid: BOB_UID,
      senderUsername: "Bob",
      text: "Nice hand!",
      memberUids: [ALICE_UID, BOB_UID],
      createdAt: nowPast(),
    })
  );
  await assertFails(
    charlieDb.collection("game_rooms").doc("RP4829").collection("chat").doc("msg2").set({
      roomId: "RP4829",
      senderUid: CHARLIE_UID,
      senderUsername: "Charlie",
      text: "Intruder",
      memberUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      createdAt: nowPast(),
    })
  );

  // Unfiltered list on game_rooms fails
  await assertFails(charlieDb.collection("game_rooms").get());
  // Public waiting rooms list succeeds
  await assertSucceeds(charlieDb.collection("game_rooms").where("privateRoom", "==", false).get());
});
