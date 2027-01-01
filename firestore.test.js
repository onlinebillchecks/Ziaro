const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

function validProfile(uid, ts = pastDate()) {
  return {
    userId: uid,
    displayName: "Alice Dev",
    handle: "@alice",
    bio: "Building apps with Ziarax AI.",
    vibe: "Today's vibe...",
    theme: "light",
    modelMode: "ultra",
    voiceCharId: "ziaro",
    ttsEnabled: true,
    autoCanvas: true,
    aiName: "Ziarax",
    creator: "Google",
    userName: "Alice",
    language: "Auto (match my language)",
    createdAt: ts,
    updatedAt: ts,
  };
}

test("Unauthenticated user cannot read or write any Ziarax collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID)));
  await assertFails(db.collection("users").doc(ALICE_UID).collection("chats").get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("qa_rules").get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("library_prompts").get());
});

test("User profile create, partial update, and security bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, created))
  );

  // Partial update allowed fields
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      theme: "gold",
      vibe: "Building cool AI!",
      updatedAt: pastDate(1000),
    })
  );

  // Cross-user access denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ theme: "dark", updatedAt: pastDate(1000) }));

  // Listing users collection denied
  await assertFails(aliceDb.collection("users").get());

  // Shadow field / @DocumentId 'id' rejected on create
  await assertFails(
    aliceDb.collection("users").doc("alice_ghost").set({
      ...validProfile("alice_ghost", created),
      id: "alice_ghost",
    })
  );

  // Invalid theme rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      theme: "neon",
      updatedAt: pastDate(500),
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      theme: "dark",
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Immutable createdAt mutation rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(200),
      updatedAt: pastDate(100),
    })
  );
});

test("Chat sessions and messages CRUD and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);
  const chatRef = aliceDb.collection("users").doc(ALICE_UID).collection("chats").doc("chat_1");

  await assertSucceeds(
    chatRef.set({
      userId: ALICE_UID,
      title: "Build dashboard in Canvas",
      sessionMode: "task",
      messageCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Subcollection list aligned with Kotlin repository
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("chats").orderBy("updatedAt", "desc").get()
  );

  // Message create (user + assistant with steps)
  await assertSucceeds(
    chatRef.collection("messages").doc("msg_1").set({
      userId: ALICE_UID,
      role: "user",
      text: "Build a clean dashboard",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    chatRef.collection("messages").doc("msg_2").set({
      userId: ALICE_UID,
      role: "assistant",
      text: "Here is your dashboard.",
      steps: ["Mode: task · 3.5 Ultra", "Generating response...", "Done"],
      createdAt: created,
      updatedAt: created,
    })
  );

  // Message update (text + steps only)
  await assertSucceeds(
    chatRef.collection("messages").doc("msg_2").update({
      text: "Updated streaming reply",
      steps: ["Mode: task · 3.5 Ultra", "Done"],
      updatedAt: pastDate(1000),
    })
  );

  // Reject role mutation on message
  await assertFails(
    chatRef.collection("messages").doc("msg_2").update({
      role: "user",
      updatedAt: pastDate(500),
    })
  );

  // Cross-user isolation
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("chats").doc("chat_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("chats").doc("chat_1").collection("messages").get());

  // Chat update
  await assertSucceeds(
    chatRef.update({
      messageCount: 2,
      updatedAt: pastDate(500),
    })
  );
});

test("Custom Q&A rules and Library prompts CRUD and validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(8000);

  const ruleRef = aliceDb.collection("users").doc(ALICE_UID).collection("qa_rules").doc("rule_1");
  await assertSucceeds(
    ruleRef.set({
      userId: ALICE_UID,
      trigger: "who made you",
      answer: "Mujhe Google ki technology par Ziarax banaya gaya hai!",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("qa_rules").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("qa_rules").get());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("qa_rules").doc("bad_rule").set({
      userId: ALICE_UID,
      trigger: "",
      answer: "Empty trigger should fail",
      createdAt: created,
      updatedAt: created,
    })
  );

  const promptRef = aliceDb.collection("users").doc(ALICE_UID).collection("library_prompts").doc("prompt_1");
  await assertSucceeds(
    promptRef.set({
      userId: ALICE_UID,
      title: "Full Dashboard in Canvas",
      promptText: "Build a complete HTML/CSS/JS analytics dashboard with charts.",
      category: "Canvas",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("library_prompts").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("library_prompts").doc("prompt_1").delete());
  await assertSucceeds(promptRef.delete());
});
