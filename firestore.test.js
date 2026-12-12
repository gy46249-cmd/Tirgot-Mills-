const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_1";
const BOB_UID = "bob_uid_2";
const EVE_UID = "eve_uid_3";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfilePayload(uid, name = "govind") {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    displayName: name,
    wins: 0,
    losses: 0,
    draws: 0,
    rating: 1000,
    createdAt: now,
    updatedAt: now,
  };
}

function validRoomPayload(hostId, hostName = "govind", publicMatch = false) {
  const now = new Date(Date.now() - 1000);
  return {
    hostId,
    hostName,
    guestId: "",
    guestName: "",
    memberUids: [hostId],
    publicMatch,
    status: "waiting",
    allowFlying: true,
    board: Array(24).fill(""),
    currentPlayer: "IVORY",
    ivoryInHand: 9,
    obsidianInHand: 9,
    ivoryCaptured: 0,
    obsidianCaptured: 0,
    mustRemove: false,
    movesSinceCapture: 0,
    moveCount: 0,
    lastMoveFrom: -1,
    lastMoveTo: -1,
    winner: "",
    drawMatch: false,
    winReason: "",
    lastEmote: "",
    lastEmoteBy: "",
    rematchRoomId: "",
    createdAt: now,
    updatedAt: now,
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

test("Unauthenticated user cannot read or write users or rooms", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID)));
  await assertFails(unauthDb.collection("rooms").doc("M7K4PQ").get());
  await assertFails(unauthDb.collection("rooms").doc("M7K4PQ").set(validRoomPayload(ALICE_UID)));
});

test("User profile: owner create, partial update, and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfilePayload(ALICE_UID, "govind"))
  );

  // Update displayName and stats
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "GovindPro",
      wins: 1,
      rating: 1020,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field / shadow update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt overwrite
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot read or modify Alice's profile
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Room lifecycle: create, friend join, play move, emote, finish, rematch, and lock terminal state", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const eveDb = testEnv.authenticatedContext(EVE_UID).firestore();

  // Alice creates a private friend room
  await assertSucceeds(
    aliceDb.collection("rooms").doc("M7K4PQ").set(validRoomPayload(ALICE_UID, "govind", false))
  );

  // Host cannot join their own room as guest
  await assertFails(
    aliceDb.collection("rooms").doc("M7K4PQ").update({
      guestId: ALICE_UID,
      guestName: "govind",
      memberUids: [ALICE_UID, ALICE_UID],
      status: "playing",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob joins Alice's room
  await assertSucceeds(
    bobDb.collection("rooms").doc("M7K4PQ").update({
      guestId: BOB_UID,
      guestName: "Rohan",
      memberUids: [ALICE_UID, BOB_UID],
      status: "playing",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Eve (non-member) cannot make moves or send emotes in Alice & Bob's room
  await assertFails(
    eveDb.collection("rooms").doc("M7K4PQ").update({
      lastEmote: "👋",
      lastEmoteBy: EVE_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Alice plays first move
  const nextBoard = Array(24).fill("");
  nextBoard[0] = "IVORY";
  await assertSucceeds(
    aliceDb.collection("rooms").doc("M7K4PQ").update({
      board: nextBoard,
      currentPlayer: "OBSIDIAN",
      ivoryInHand: 8,
      obsidianInHand: 9,
      ivoryCaptured: 0,
      obsidianCaptured: 0,
      mustRemove: false,
      movesSinceCapture: 0,
      moveCount: 1,
      lastMoveFrom: -1,
      lastMoveTo: 0,
      winner: "",
      drawMatch: false,
      winReason: "",
      status: "playing",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob sends a quick emote
  await assertSucceeds(
    bobDb.collection("rooms").doc("M7K4PQ").update({
      lastEmote: "👋",
      lastEmoteBy: BOB_UID,
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Match finishes
  await assertSucceeds(
    aliceDb.collection("rooms").doc("M7K4PQ").update({
      board: nextBoard,
      currentPlayer: "IVORY",
      ivoryInHand: 8,
      obsidianInHand: 9,
      ivoryCaptured: 0,
      obsidianCaptured: 0,
      mustRemove: false,
      movesSinceCapture: 0,
      moveCount: 1,
      lastMoveFrom: -1,
      lastMoveTo: 0,
      winner: "IVORY",
      drawMatch: false,
      winReason: "Rohan resigned.",
      status: "finished",
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Terminal state locking: board/winner cannot be mutated once finished
  await assertFails(
    bobDb.collection("rooms").doc("M7K4PQ").update({
      winner: "OBSIDIAN",
      status: "playing",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Rematch room link can be set once
  await assertSucceeds(
    aliceDb.collection("rooms").doc("M7K4PQ").update({
      rematchRoomId: "X9P2WR",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});

test("Room list queries: public matchmaking and memberUids queries succeed; unfiltered fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("rooms").doc("PUB123").set(validRoomPayload(ALICE_UID, "govind", true))
  );
  await assertSucceeds(
    aliceDb.collection("rooms").doc("PRV123").set(validRoomPayload(ALICE_UID, "govind", false))
  );

  // Quick match query: public waiting rooms
  await assertSucceeds(
    bobDb
      .collection("rooms")
      .where("status", "==", "waiting")
      .where("publicMatch", "==", true)
      .get()
  );

  // My rooms query: memberUids contains caller
  await assertSucceeds(
    aliceDb.collection("rooms").where("memberUids", "array-contains", ALICE_UID).get()
  );

  // Unfiltered list must fail
  await assertFails(bobDb.collection("rooms").get());
  // Querying another user's private rooms must fail
  await assertFails(
    bobDb.collection("rooms").where("memberUids", "array-contains", ALICE_UID).get()
  );
});

test("Friends subcollection: owner can add/update/list/delete friends; cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("friends").doc(BOB_UID).set({
      friendUid: BOB_UID,
      friendName: "Rohan",
      friendFlag: "🇮🇳",
      avatarIndex: 2,
      elo: 1050,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("friends").get()
  );

  // Partial update allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("friends").doc(BOB_UID).update({
      friendName: "RohanPro",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read & write rejected
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("friends").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("friends").doc(EVE_UID).set({
      friendUid: EVE_UID,
      friendName: "Eve",
      friendFlag: "🇺🇸",
      avatarIndex: 1,
      elo: 1000,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("friends").doc(BOB_UID).delete()
  );
});

test("Room chat messages: members can send & query; non-members and spoofed sender fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const eveDb = testEnv.authenticatedContext(EVE_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("rooms").doc("CHAT99").set(validRoomPayload(ALICE_UID, "govind", false))
  );
  await assertSucceeds(
    bobDb.collection("rooms").doc("CHAT99").update({
      guestId: BOB_UID,
      guestName: "Rohan",
      memberUids: [ALICE_UID, BOB_UID],
      status: "playing",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("rooms").doc("CHAT99").collection("messages").doc("msg_1").set({
      senderId: ALICE_UID,
      senderName: "govind",
      memberUids: [ALICE_UID, BOB_UID],
      text: "Good luck!",
      createdAt: new Date(Date.now() - 500),
    })
  );

  // Filtered member query succeeds for Bob
  await assertSucceeds(
    bobDb
      .collection("rooms")
      .doc("CHAT99")
      .collection("messages")
      .where("memberUids", "array-contains", BOB_UID)
      .get()
  );

  // Non-member Eve cannot read or write
  await assertFails(
    eveDb
      .collection("rooms")
      .doc("CHAT99")
      .collection("messages")
      .where("memberUids", "array-contains", EVE_UID)
      .get()
  );
  await assertFails(
    eveDb.collection("rooms").doc("CHAT99").collection("messages").doc("msg_bad").set({
      senderId: EVE_UID,
      senderName: "Eve",
      memberUids: [ALICE_UID, BOB_UID],
      text: "Intruder",
      createdAt: new Date(Date.now() - 400),
    })
  );
});

test("Direct chats & messages: participants exchange messages; outsiders rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const eveDb = testEnv.authenticatedContext(EVE_UID).firestore();
  const chatId = `${ALICE_UID}_${BOB_UID}`;
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("directChats").doc(chatId).set({
      memberUids: [ALICE_UID, BOB_UID],
      lastMessage: "Hey, rematch?",
      lastSenderId: ALICE_UID,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("directChats").doc(chatId).collection("messages").doc("dm_1").set({
      chatId,
      senderId: ALICE_UID,
      senderName: "govind",
      memberUids: [ALICE_UID, BOB_UID],
      text: "Hey, rematch?",
      createdAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    bobDb.collection("directChats").where("memberUids", "array-contains", BOB_UID).get()
  );
  await assertSucceeds(
    bobDb
      .collection("directChats")
      .doc(chatId)
      .collection("messages")
      .where("memberUids", "array-contains", BOB_UID)
      .get()
  );

  // Eve cannot access Alice & Bob's direct chat
  await assertFails(eveDb.collection("directChats").doc(chatId).get());
  await assertFails(
    eveDb.collection("directChats").doc(chatId).collection("messages").doc("dm_eve").set({
      chatId,
      senderId: EVE_UID,
      senderName: "Eve",
      memberUids: [ALICE_UID, BOB_UID],
      text: "Spy",
      createdAt: new Date(Date.now() - 400),
    })
  );
});

