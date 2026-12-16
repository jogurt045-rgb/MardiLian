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
    name: "New HTML Arcade",
    dimension: "HTML",
    thumbnailKey: "rocket",
    stageColorHex: 0xff1e1638,
    sprites: [],
    htmlCode: "<!doctype html><html><body><h1>Hi</h1></body></html>",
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
    name: "Neon Brick HTML",
    description: "HTML5 brick game!",
    dimension: "HTML",
    thumbnailKey: "rocket",
    stageColorHex: 0xff1e1638,
    sprites: [],
    htmlCode: "<!doctype html><html><canvas id='c'></canvas></html>",
    likesCount: 0,
    playsCount: 0,
    moderationApproved: true,
    moderationSummary: "Approved by AI moderator: family-friendly game.",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validProfilePayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    displayName: "Alice Dev",
    handle: "alicedev",
    bio: "Making HTML and 2D games on MardiLian!",
    avatarKey: "seal",
    followersCount: 0,
    followingCount: 0,
    totalLikesCount: 0,
    publicProfile: true,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validPostPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    authorId: uid,
    authorName: "Alice Dev",
    authorAvatarKey: "seal",
    text: "Check out my new HTML5 mini game!",
    attachedGameId: "good_game",
    attachedGameName: "Neon Brick HTML",
    attachedGameDimension: "HTML",
    likesCount: 0,
    commentsCount: 0,
    moderationApproved: true,
    moderationSummary: "Safe post",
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

test("Unauthenticated user cannot read or write projects, community games, posts, or profiles", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("projects").get()
  );
  await assertFails(
    unauthDb.collection("community_games").where("moderationApproved", "==", true).get()
  );
  await assertFails(
    unauthDb.collection("community_posts").where("moderationApproved", "==", true).get()
  );
  await assertFails(
    unauthDb.collection("creator_profiles").where("publicProfile", "==", true).get()
  );
});

test("Owner can create, list, partial update HTML/2D/3D projects, and cross-user access is denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceProjects = aliceDb.collection("users").doc(ALICE_UID).collection("projects");

  await assertSucceeds(aliceProjects.doc("proj_html").set(validProjectPayload(ALICE_UID)));
  await assertSucceeds(aliceProjects.get());
  await assertSucceeds(
    aliceProjects.doc("proj_html").update({
      htmlCode: "<html><body>Updated</body></html>",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("projects").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_html").delete()
  );
  await assertSucceeds(aliceProjects.doc("proj_html").delete());
});

test("Community HTML games enforce moderationApproved=true and safe counters", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertFails(
    aliceDb.collection("community_games").doc("bad").set(
      validCommunityPayload(ALICE_UID, { moderationApproved: false })
    )
  );
  await assertSucceeds(
    aliceDb.collection("community_games").doc("good_game").set(validCommunityPayload(ALICE_UID))
  );
  await assertSucceeds(
    bobDb.collection("community_games").where("moderationApproved", "==", true).get()
  );
  await assertSucceeds(
    bobDb.collection("community_games").doc("good_game").update({ playsCount: 1 })
  );
  await assertFails(
    bobDb.collection("community_games").doc("good_game").update({ playsCount: 50 })
  );
});

test("TikTok creator profiles enforce ownership, non-PII schema, and follower counters", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertFails(
    bobDb.collection("creator_profiles").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb.collection("creator_profiles").doc(ALICE_UID).set(validProfilePayload(ALICE_UID))
  );
  await assertSucceeds(
    bobDb.collection("creator_profiles").where("publicProfile", "==", true).get()
  );
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("following").doc(ALICE_UID).set({
      userId: BOB_UID,
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    bobDb.collection("creator_profiles").doc(ALICE_UID).update({ followersCount: 1 })
  );
  await assertFails(
    bobDb.collection("creator_profiles").doc(ALICE_UID).update({ bio: "Hacked bio" })
  );
});

test("Community posts, comments, and lounge chat enforce AI moderation and ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertFails(
    aliceDb.collection("community_posts").doc("bad_post").set(
      validPostPayload(ALICE_UID, { moderationApproved: false })
    )
  );
  await assertSucceeds(
    aliceDb.collection("community_posts").doc("post_1").set(validPostPayload(ALICE_UID))
  );
  await assertSucceeds(
    bobDb.collection("community_posts").where("moderationApproved", "==", true).get()
  );
  await assertSucceeds(
    bobDb.collection("community_posts").doc("post_1").collection("comments").doc("c_1").set({
      authorId: BOB_UID,
      authorName: "Bob",
      authorAvatarKey: "rocket",
      text: "Super fun game!",
      moderationApproved: true,
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    bobDb.collection("community_posts").doc("post_1").update({ commentsCount: 1 })
  );
  await assertSucceeds(
    bobDb.collection("community_chat").doc("msg_1").set({
      authorId: BOB_UID,
      authorName: "Bob",
      authorAvatarKey: "rocket",
      text: "Hey everyone, anyone building HTML games?",
      replyToAuthor: "",
      moderationApproved: true,
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.collection("community_posts").doc("post_1").delete()
  );
});
