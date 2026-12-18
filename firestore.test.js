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
const CHARLIE_UID = "charlie_uid_789";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validUserPayload(uid, name = "Alice", created = new Date(Date.now() - 5000)) {
  return {
    userId: uid,
    displayName: name,
    gamesPlayed: 0,
    wins: 0,
    totalScore: 0,
    captures: 0,
    createdAt: created,
    updatedAt: created,
  };
}

function validRoomPayload(roomCode, hostUid, created = new Date(Date.now() - 5000)) {
  return {
    roomCode,
    hostUid,
    maxPlayers: 4,
    status: "WAITING",
    memberUids: [hostUid],
    seatUids: [hostUid, "", "", ""],
    seatTypes: ["HUMAN", "EMPTY", "EMPTY", "EMPTY"],
    seatNames: ["Alice", "Open Seat", "Open Seat", "Open Seat"],
    seatScores: [0, 0, 0, 0],
    tokens: Array(16).fill(-1),
    currentTurnSeat: 0,
    turnPhase: "ROLL",
    diceValue: 0,
    consecutiveSixes: 0,
    winnerSeat: -1,
    winnerName: "",
    turnCounter: 0,
    lastActionText: "Alice created room " + roomCode,
    createdAt: created,
    updatedAt: created,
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

test("Unauthenticated users cannot read or write users or rooms", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID))
  );
  await assertFails(unauthDb.collection("rooms").doc("AB12CD").get());
  await assertFails(
    unauthDb.collection("rooms").where("memberUids", "array-contains", ALICE_UID).get()
  );
});

test("Users collection enforces strict ownership, schema, and immutable fields", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID, "Alice", created))
  );

  // Partial update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Queen Alice",
      gamesPlayed: 1,
      wins: 1,
      totalScore: 250,
      captures: 3,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user read/write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable createdAt cannot change
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      ...validUserPayload(BOB_UID, "Bob", created),
      isAdmin: true,
    })
  );

  // Reject @DocumentId `id` field
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).set({
      id: BOB_UID,
      ...validUserPayload(BOB_UID, "Bob", created),
    })
  );
});

test("Rooms: create, join, start, play, finish terminal lock, and filtered query", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const created = new Date(Date.now() - 20000);
  const roomCode = "LUDO99";

  // Host Alice creates room
  await assertSucceeds(
    aliceDb.collection("rooms").doc(roomCode).set(validRoomPayload(roomCode, ALICE_UID, created))
  );

  // Unfiltered rooms list must fail
  await assertFails(aliceDb.collection("rooms").get());

  // Filtered list for Alice succeeds
  await assertSucceeds(
    aliceDb.collection("rooms").where("memberUids", "array-contains", ALICE_UID).get()
  );

  // Bob can get WAITING room by exact code and join
  await assertSucceeds(bobDb.collection("rooms").doc(roomCode).get());
  await assertSucceeds(
    bobDb.collection("rooms").doc(roomCode).update({
      memberUids: [ALICE_UID, BOB_UID],
      seatUids: [ALICE_UID, BOB_UID, "", ""],
      seatTypes: ["HUMAN", "HUMAN", "EMPTY", "EMPTY"],
      seatNames: ["Alice", "Bob", "Open Seat", "Open Seat"],
      lastActionText: "Bob joined the room",
      updatedAt: new Date(Date.now() - 10000),
    })
  );

  // Non-host Bob cannot start the room
  await assertFails(
    bobDb.collection("rooms").doc(roomCode).update({
      status: "PLAYING",
      seatTypes: ["HUMAN", "HUMAN", "AI", "AI"],
      seatNames: ["Alice", "Bob", "Royal Bot 3", "Royal Bot 4"],
      currentTurnSeat: 0,
      turnPhase: "ROLL",
      diceValue: 0,
      consecutiveSixes: 0,
      tokens: Array(16).fill(-1),
      seatScores: [0, 0, 0, 0],
      turnCounter: 1,
      lastActionText: "Match started",
      updatedAt: new Date(Date.now() - 8000),
    })
  );

  // Host Alice starts the match
  await assertSucceeds(
    aliceDb.collection("rooms").doc(roomCode).update({
      status: "PLAYING",
      seatTypes: ["HUMAN", "HUMAN", "AI", "AI"],
      seatNames: ["Alice", "Bob", "Royal Bot 3", "Royal Bot 4"],
      currentTurnSeat: 0,
      turnPhase: "ROLL",
      diceValue: 0,
      consecutiveSixes: 0,
      tokens: Array(16).fill(-1),
      seatScores: [0, 0, 0, 0],
      turnCounter: 1,
      lastActionText: "Match started!",
      updatedAt: new Date(Date.now() - 7000),
    })
  );

  // Non-member Charlie cannot read or update PLAYING room
  await assertFails(charlieDb.collection("rooms").doc(roomCode).get());
  await assertFails(
    charlieDb.collection("rooms").doc(roomCode).update({
      diceValue: 6,
      turnCounter: 2,
      updatedAt: new Date(Date.now() - 6000),
    })
  );

  // Member Bob plays turn and updates board state
  const movedTokens = Array(16).fill(-1);
  movedTokens[0] = 0;
  await assertSucceeds(
    bobDb.collection("rooms").doc(roomCode).update({
      status: "PLAYING",
      currentTurnSeat: 1,
      turnPhase: "ROLL",
      diceValue: 6,
      consecutiveSixes: 0,
      tokens: movedTokens,
      seatScores: [20, 0, 0, 0],
      winnerSeat: -1,
      winnerName: "",
      turnCounter: 2,
      lastActionText: "Alice rolled a 6!",
      updatedAt: new Date(Date.now() - 5000),
    })
  );

  // Finish match -> terminal state lock
  await assertSucceeds(
    aliceDb.collection("rooms").doc(roomCode).update({
      status: "FINISHED",
      currentTurnSeat: 0,
      turnPhase: "GAME_OVER",
      diceValue: 4,
      consecutiveSixes: 0,
      tokens: movedTokens,
      seatScores: [500, 120, 40, 20],
      winnerSeat: 0,
      winnerName: "Alice",
      turnCounter: 3,
      lastActionText: "Alice won the match!",
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Subsequent updates after FINISHED must fail (terminal lock)
  await assertFails(
    aliceDb.collection("rooms").doc(roomCode).update({
      status: "PLAYING",
      turnCounter: 4,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
