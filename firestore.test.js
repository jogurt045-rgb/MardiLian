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

function validProjectPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    name: "New project 1",
    dimension: "2D",
    thumbnailKey: "seal",
    stageColorHex: 0xff1e1638,
    sprites: [
      {
        id: "sprite_1",
        name: "Sammy Seal",
        shape: "SEAL",
        colorHex: 0xff8e6ce6,
        x: 0.0,
        y: 0.0,
        sizePercent: 100,
        rotationDeg: 0.0,
        visible: true,
        blocks: [
          {
            id: "blk_1",
            type: "WHEN_SCENE_STARTS",
            num1: 0.0,
            num2: 0.0,
            textValue: "",
          },
        ],
      },
    ],
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validCommunityPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    authorId: uid,
    authorName: "Alice",
    name: "Seal Tapper",
    description: "Tap the seal for points!",
    dimension: "2D",
    thumbnailKey: "seal",
    stageColorHex: 0xff1e1638,
    sprites: [],
    likesCount: 0,
    playsCount: 0,
    moderationApproved: true,
    moderationSummary: "Approved by AI moderator: family-friendly game.",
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

test("Unauthenticated user cannot read or write projects or community games", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("projects").get()
  );
  await assertFails(
    unauthDb
      .collection("community_games")
      .where("moderationApproved", "==", true)
      .get()
  );
});

test("Owner can create, list, partial update, and delete personal projects", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const aliceProjects = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("projects");

  await assertSucceeds(
    aliceProjects.doc("proj_2d").set(validProjectPayload(ALICE_UID))
  );
  await assertSucceeds(aliceProjects.get());
  await assertSucceeds(
    aliceProjects.doc("proj_2d").update({
      name: "Space Tapper 2D",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(aliceProjects.doc("proj_2d").delete());
});

test("Cross-user access to private projects is denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context
      .firestore()
      .collection("users")
      .doc(BOB_UID)
      .collection("projects")
      .doc("bob_proj")
      .set(validProjectPayload(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("projects").get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("projects")
      .doc("bob_proj")
      .delete()
  );
});

test("Community games enforce AI moderationApproved=true, filtered queries, safe like/play increments, and author-only delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Unapproved game must be rejected
  await assertFails(
    aliceDb
      .collection("community_games")
      .doc("bad_game")
      .set(validCommunityPayload(ALICE_UID, { moderationApproved: false }))
  );

  // Approved game publishes cleanly
  await assertSucceeds(
    aliceDb
      .collection("community_games")
      .doc("good_game")
      .set(validCommunityPayload(ALICE_UID))
  );

  // Filtered community list query succeeds; unfiltered query fails
  await assertSucceeds(
    bobDb
      .collection("community_games")
      .where("moderationApproved", "==", true)
      .get()
  );
  await assertFails(bobDb.collection("community_games").get());

  // Bob can increment likesCount by 1 and playsCount by 1, but cannot jump by +10 or hijack name/author
  await assertSucceeds(
    bobDb.collection("community_games").doc("good_game").update({ likesCount: 1 })
  );
  await assertSucceeds(
    bobDb.collection("community_games").doc("good_game").update({ playsCount: 1 })
  );
  await assertFails(
    bobDb.collection("community_games").doc("good_game").update({ likesCount: 99 })
  );
  await assertFails(
    bobDb
      .collection("community_games")
      .doc("good_game")
      .update({ name: "Hacked" })
  );
  await assertFails(
    bobDb.collection("community_games").doc("good_game").delete()
  );

  // Author Alice can delete her published game
  await assertSucceeds(
    aliceDb.collection("community_games").doc("good_game").delete()
  );
});
