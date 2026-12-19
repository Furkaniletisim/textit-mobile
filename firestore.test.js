const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE = "alice_uid_123";
const BOB = "bob_uid_456";
const CHARLIE = "charlie_uid_789";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validAvatar() {
  return {
    skinTone: "#E0B18F",
    faceShape: "OVAL",
    hairStyle: "CURTAIN",
    hairColor: "#2B1E1A",
    eyeStyle: "DEFAULT",
    eyeColor: "#4E7AC7",
    browStyle: "NEUTRAL",
    mouthStyle: "SMILE",
    accessory: "NONE",
    outfitColor: "#4DA3FF",
    backgroundStart: "#233B55",
    backgroundEnd: "#1A1D26",
  };
}

function validProfile(uid, usernameLower = "alice", discoverable = true) {
  const now = new Date(Date.now() - 2000);
  return {
    id: uid,
    name: "Alice Doe",
    username: `@${usernameLower}`,
    usernameLower,
    bio: "Snapping all day",
    avatar: validAvatar(),
    streakCount: 0,
    streakExpiringSoon: false,
    isOnline: true,
    isDiscoverable: discoverable,
    snapScore: 0,
    lastActiveLabel: "now",
    joinedAt: Date.now() - 5000,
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users are denied across all collections", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE).get());
  await assertFails(db.collection("users").where("isDiscoverable", "==", true).get());
  await assertFails(db.collection("friendships").where("memberIds", "array-contains", ALICE).get());
  await assertFails(db.collection("threads").where("memberIds", "array-contains", ALICE).get());
  await assertFails(db.collection("stories").where("audienceIds", "array-contains", ALICE).get());
});

test("User profile & isolated PII privacy rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE).set(validProfile(ALICE, "alice")));
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).collection("private").doc("info").set({
      uid: ALICE,
      email: "alice@example.com",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob can view discoverable public profile but NOT private PII
  await assertSucceeds(bobDb.collection("users").doc(ALICE).get());
  await assertSucceeds(bobDb.collection("users").where("isDiscoverable", "==", true).get());
  await assertFails(bobDb.collection("users").doc(ALICE).collection("private").doc("info").get());
  await assertFails(bobDb.collection("users").doc(ALICE).update({ bio: "Hacked" }));

  // Alice can update allowed fields only
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).update({
      name: "Alice K",
      bio: "Updated bio",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Reject future timestamp & ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE).update({
      bio: "Future",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE).update({
      streakCount: 999,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Friendships, threads, messages, and stories member gating", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE).firestore();
  const now = new Date(Date.now() - 2000);
  const fId = `${ALICE}__${BOB}`;

  // Alice creates pending friendship
  await assertSucceeds(
    aliceDb.collection("friendships").doc(fId).set({
      id: fId,
      userA: ALICE,
      userB: BOB,
      memberIds: [ALICE, BOB],
      status: "pending",
      requestedBy: ALICE,
      streakCount: 0,
      streakExpiringSoon: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice cannot self-accept; Bob can accept
  await assertFails(
    aliceDb.collection("friendships").doc(fId).update({
      status: "accepted",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    bobDb.collection("friendships").doc(fId).update({
      status: "accepted",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Charlie cannot read
  await assertFails(charlieDb.collection("friendships").doc(fId).get());

  // Thread + message
  const threadId = "thread_ab";
  await assertSucceeds(
    aliceDb.collection("threads").doc(threadId).set({
      id: threadId,
      isGroup: false,
      title: "Alice & Bob",
      memberIds: [ALICE, BOB],
      adminId: null,
      groupEmoji: "💬",
      lastMessagePreview: "Hey!",
      lastMessageTime: Date.now() - 1000,
      unreadByUser: { [BOB]: 1 },
      createdAt: now,
      updatedAt: now,
    })
  );

  const msgId = "msg_1";
  await assertSucceeds(
    aliceDb.collection("threads").doc(threadId).collection("messages").doc(msgId).set({
      id: msgId,
      threadId,
      senderId: ALICE,
      senderName: "Alice",
      type: "TEXT",
      text: "Hey Bob!",
      timestamp: Date.now() - 1000,
      isSaved: false,
      replyToId: null,
      replyPreview: null,
      replySenderName: null,
      reactions: {},
      snap: null,
      stickerMood: null,
      createdAt: now,
    })
  );

  await assertSucceeds(bobDb.collection("threads").doc(threadId).collection("messages").get());
  await assertSucceeds(
    bobDb.collection("threads").doc(threadId).collection("messages").doc(msgId).update({
      isSaved: true,
    })
  );
  await assertFails(charlieDb.collection("threads").doc(threadId).get());
  await assertFails(charlieDb.collection("threads").doc(threadId).collection("messages").get());

  // Filtered queries match allow list
  await assertSucceeds(aliceDb.collection("threads").where("memberIds", "array-contains", ALICE).get());
  await assertFails(aliceDb.collection("threads").get());

  // Stories
  const storyId = "story_1";
  await assertSucceeds(
    aliceDb.collection("stories").doc(storyId).set({
      id: storyId,
      userId: ALICE,
      authorName: "Alice",
      audienceIds: [ALICE, BOB],
      timestamp: Date.now() - 1000,
      caption: "Rooftop sunset",
      sourceResKey: "sunset_roof",
      sourceUri: null,
      filter: "WARM",
      doodles: [],
      stickers: [],
      viewedByIds: [ALICE],
      createdAt: now,
    })
  );
  await assertSucceeds(bobDb.collection("stories").where("audienceIds", "array-contains", BOB).get());
  await assertFails(charlieDb.collection("stories").doc(storyId).get());
});
