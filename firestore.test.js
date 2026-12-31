const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_EMAIL = "fatimabegumhanif@gmail.com";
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

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

function validTrack(createdBy, offsetMs = -5000) {
  const ts = new Date(Date.now() + offsetMs);
  return {
    title: "Soft Night Rain",
    artist: "Smilesleep Studio",
    category: "Rain & Nature",
    audioUrl: "https://cdn.example.com/audio/soft-rain.mp3",
    thumbnailUrl: "https://cdn.example.com/images/soft-rain.jpg",
    durationMs: 180000,
    createdBy,
    createdAt: ts,
    updatedAt: ts,
  };
}

test("unauthenticated users cannot read or write explore_tracks or users", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("explore_tracks").doc("track-1").get());
  await assertFails(unauth.collection("explore_tracks").get());
  await assertFails(
    unauth.collection("explore_tracks").doc("track-1").set(validTrack("anon"))
  );
  await assertFails(unauth.collection("users").doc("u1").get());
});

test("signed-in non-admin can read and list explore_tracks but cannot write", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx
      .firestore()
      .collection("explore_tracks")
      .doc("track-1")
      .set(validTrack("admin-uid"));
  });

  const user = testEnv
    .authenticatedContext("user-1", {
      email: "listener@example.com",
      email_verified: true,
    })
    .firestore();

  await assertSucceeds(user.collection("explore_tracks").doc("track-1").get());
  await assertSucceeds(user.collection("explore_tracks").get());
  await assertFails(
    user.collection("explore_tracks").doc("track-2").set(validTrack("user-1"))
  );
  await assertFails(
    user.collection("explore_tracks").doc("track-1").update({
      title: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(user.collection("explore_tracks").doc("track-1").delete());
});

test("unverified admin email cannot write explore_tracks", async () => {
  const spoofAdmin = testEnv
    .authenticatedContext("spoof-1", {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();

  await assertFails(
    spoofAdmin
      .collection("explore_tracks")
      .doc("track-1")
      .set(validTrack("spoof-1"))
  );
});

test("verified admin can create, partially update, and delete explore_tracks", async () => {
  const admin = testEnv
    .authenticatedContext("admin-1", {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  const ref = admin.collection("explore_tracks").doc("track_01");
  await assertSucceeds(ref.set(validTrack("admin-1", -10000)));

  await assertSucceeds(
    ref.update({
      title: "Gentle Night Rain (Extended)",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Immutable createdBy / createdAt cannot be altered
  await assertFails(
    ref.update({
      createdBy: "someone-else",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    ref.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(ref.delete());
});

test("delegate admin via /admins/{uid} document can publish and delete tracks", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("admins").doc("delegate-admin").set({});
  });

  const delegate = testEnv
    .authenticatedContext("delegate-admin", {
      email: "helper@example.com",
      email_verified: true,
    })
    .firestore();

  await assertSucceeds(
    delegate.collection("admins").doc("delegate-admin").get()
  );
  await assertFails(delegate.collection("admins").doc("other-admin").get());
  await assertFails(delegate.collection("admins").doc("new-admin").set({}));

  const ref = delegate.collection("explore_tracks").doc("track_02");
  const noThumb = validTrack("delegate-admin");
  delete noThumb.thumbnailUrl;
  await assertSucceeds(ref.set(noThumb));
  await assertSucceeds(ref.delete());
});

test("rejects insecure URLs, invalid category, future timestamp, and extra id field", async () => {
  const admin = testEnv
    .authenticatedContext("admin-1", {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  await assertFails(
    admin.collection("explore_tracks").doc("bad-http").set({
      ...validTrack("admin-1"),
      audioUrl: "http://insecure.example.com/audio.mp3",
    })
  );

  await assertFails(
    admin.collection("explore_tracks").doc("bad-cat").set({
      ...validTrack("admin-1"),
      category: "Unknown Category",
    })
  );

  await assertFails(
    admin.collection("explore_tracks").doc("future-ts").set({
      ...validTrack("admin-1", 60 * 60 * 1000),
    })
  );

  await assertFails(
    admin.collection("explore_tracks").doc("extra-id").set({
      ...validTrack("admin-1"),
      id: "extra-id",
    })
  );

  await assertFails(
    admin.collection("explore_tracks").doc("bad-thumb").set({
      ...validTrack("admin-1"),
      thumbnailUrl: "javascript:alert(1)",
    })
  );

  await assertFails(
    admin.collection("explore_tracks").doc("null-thumb").set({
      ...validTrack("admin-1"),
      thumbnailUrl: null,
    })
  );
});

test("user profile and favorites are strictly owner-isolated", async () => {
  const alice = testEnv
    .authenticatedContext("alice-1", {
      email: "alice@example.com",
      email_verified: true,
    })
    .firestore();
  const bob = testEnv
    .authenticatedContext("bob-1", {
      email: "bob@example.com",
      email_verified: true,
    })
    .firestore();

  const past = new Date(Date.now() - 5000);
  await assertSucceeds(
    alice.collection("users").doc("alice-1").set({
      displayName: "Alice",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(alice.collection("users").doc("alice-1").get());
  await assertFails(bob.collection("users").doc("alice-1").get());
  await assertFails(alice.collection("users").get());

  await assertSucceeds(
    alice
      .collection("users")
      .doc("alice-1")
      .collection("favorites")
      .doc("track-1")
      .set({
        title: "Soft Night Rain",
        artist: "Smilesleep Studio",
        category: "Rain & Nature",
        audioUrl: "https://cdn.example.com/audio/soft-rain.mp3",
        durationMs: 180000,
        createdAt: past,
      })
  );

  await assertSucceeds(
    alice.collection("users").doc("alice-1").collection("favorites").get()
  );
  await assertFails(
    bob.collection("users").doc("alice-1").collection("favorites").get()
  );
  await assertFails(
    bob
      .collection("users")
      .doc("alice-1")
      .collection("favorites")
      .doc("track-1")
      .delete()
  );
  await assertSucceeds(
    alice
      .collection("users")
      .doc("alice-1")
      .collection("favorites")
      .doc("track-1")
      .delete()
  );
});

test("sleep_stories allows signed-in reads and admin-only validated writes", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const user = testEnv
    .authenticatedContext("listener-1", {
      email: "listener@example.com",
      email_verified: true,
    })
    .firestore();
  const admin = testEnv
    .authenticatedContext("admin-1", {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  const past = new Date(Date.now() - 5000);
  const validStory = {
    title: "Quiet Night Breathing",
    subtitle: "A gentle 3-minute wind-down routine for busy minds.",
    body: "Sit comfortably and inhale slowly for 4 seconds, hold for 7, and exhale for 8.",
    category: "Evening Ritual",
    authorName: "Ismail Mohammed",
    coverImageUrl: "https://cdn.example.com/images/night.jpg",
    readMinutes: 3,
    createdBy: "admin-1",
    createdAt: past,
    updatedAt: past,
  };

  await assertFails(unauth.collection("sleep_stories").get());
  await assertFails(user.collection("sleep_stories").doc("s1").set({ ...validStory, createdBy: "listener-1" }));
  await assertSucceeds(admin.collection("sleep_stories").doc("s1").set(validStory));
  await assertSucceeds(user.collection("sleep_stories").get());
  await assertFails(
    admin.collection("sleep_stories").doc("s_bad").set({
      ...validStory,
      coverImageUrl: "http://insecure.example.com/pic.jpg",
    })
  );
  await assertSucceeds(
    admin.collection("sleep_stories").doc("s1").update({
      title: "Quiet Night Breathing (Updated)",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Signed-in story owner can publish (approved), edit their own story, and delete it
  const aliceStory = {
    ...validStory,
    authorUid: "listener-1",
    createdBy: "listener-1",
    moderationStatus: "approved",
  };
  await assertSucceeds(user.collection("sleep_stories").doc("s_user_1").set(aliceStory));
  await assertSucceeds(
    user.collection("sleep_stories").doc("s_user_1").update({
      title: "Quiet Night Breathing (Edited)",
      moderationStatus: "approved",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(user.collection("sleep_stories").doc("s_user_1").delete());

  await assertFails(user.collection("sleep_stories").doc("s1").delete());
  await assertSucceeds(admin.collection("sleep_stories").doc("s1").delete());
});

test("music_recommendations allows user create/read-own and admin review/approve", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const alice = testEnv
    .authenticatedContext("alice-1", { email: "alice@example.com", email_verified: true })
    .firestore();
  const bob = testEnv
    .authenticatedContext("bob-1", { email: "bob@example.com", email_verified: true })
    .firestore();
  const admin = testEnv
    .authenticatedContext("admin-1", { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  const past = new Date(Date.now() - 5000);
  const rec = {
    title: "Ocean Piano Lullaby",
    kind: "YouTube Link",
    mediaUrl: "https://youtu.be/abc123xyz",
    note: "So peaceful for sleep!",
    submittedByUid: "alice-1",
    submittedByName: "Alice",
    status: "pending",
    createdAt: past,
    updatedAt: past,
  };

  await assertFails(unauth.collection("music_recommendations").doc("r1").set(rec));
  await assertSucceeds(alice.collection("music_recommendations").doc("r1").set(rec));
  await assertFails(bob.collection("music_recommendations").doc("r1").get());
  await assertSucceeds(alice.collection("music_recommendations").doc("r1").get());
  await assertSucceeds(admin.collection("music_recommendations").get());
  await assertFails(
    alice.collection("music_recommendations").doc("r1").update({
      status: "approved",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    admin.collection("music_recommendations").doc("r1").update({
      status: "approved",
      adminMessage: "Thank you! Adding this soon.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bob.collection("music_recommendations").doc("r1").delete());
  await assertSucceeds(admin.collection("music_recommendations").doc("r1").delete());
});

test("bug_reports allows owner create/read-own and admin approve/notify", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const alice = testEnv
    .authenticatedContext("alice-1", { email: "alice@example.com", email_verified: true })
    .firestore();
  const bob = testEnv
    .authenticatedContext("bob-1", { email: "bob@example.com", email_verified: true })
    .firestore();
  const admin = testEnv
    .authenticatedContext("admin-1", { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  const past = new Date(Date.now() - 5000);
  const report = {
    title: "Alarm sound stops when Bluetooth disconnects",
    category: "Alarm / Prayer",
    importance: "Very Important",
    description: "When headphones disconnect overnight, morning alarm volume drops.",
    recommendedSolution: "Force alarm stream through device speaker.",
    screenshotBase64: "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJ",
    submittedByUid: "alice-1",
    submittedByName: "Alice",
    status: "pending",
    createdAt: past,
    updatedAt: past,
  };

  await assertFails(unauth.collection("bug_reports").doc("bug_1").set(report));
  await assertSucceeds(alice.collection("bug_reports").doc("bug_1").set(report));
  await assertFails(bob.collection("bug_reports").doc("bug_1").get());
  await assertSucceeds(alice.collection("bug_reports").doc("bug_1").get());
  await assertSucceeds(admin.collection("bug_reports").get());
  await assertFails(
    alice.collection("bug_reports").doc("bug_1").update({
      status: "approved",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    admin.collection("bug_reports").doc("bug_1").update({
      status: "approved",
      adminMessage: "Approved! Fixing speaker fallback in next update.",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bob.collection("bug_reports").doc("bug_1").delete());
  await assertSucceeds(admin.collection("bug_reports").doc("bug_1").delete());
});

test("users subscription entitlement is strictly owner-isolated and schema-validated", async () => {
  const alice = testEnv
    .authenticatedContext("alice-1", { email: "alice@example.com", email_verified: true })
    .firestore();
  const bob = testEnv
    .authenticatedContext("bob-1", { email: "bob@example.com", email_verified: true })
    .firestore();

  const past = new Date(Date.now() - 5000);
  const subDoc = {
    planType: "free",
    aiCredits: 50,
    proExpiresAtMs: 0,
    creditsResetAtMs: Date.now() + 30 * 86400000,
    adsWatched: 0,
    countryCode: "BD",
    updatedAt: past,
  };

  await assertSucceeds(
    alice.collection("users").doc("alice-1").collection("subscription").doc("entitlement").set(subDoc)
  );
  await assertSucceeds(
    alice.collection("users").doc("alice-1").collection("subscription").doc("entitlement").get()
  );
  await assertFails(
    bob.collection("users").doc("alice-1").collection("subscription").doc("entitlement").get()
  );
  await assertFails(
    bob.collection("users").doc("alice-1").collection("subscription").doc("entitlement").set(subDoc)
  );
  // Reject invalid docId or invalid planType
  await assertFails(
    alice.collection("users").doc("alice-1").collection("subscription").doc("other").set(subDoc)
  );
  await assertFails(
    alice.collection("users").doc("alice-1").collection("subscription").doc("entitlement").set({
      ...subDoc,
      planType: "hacked_plan",
    })
  );
});

test("chat arena profiles, unique handles, private phones, and DM isolation", async () => {
  const alice = testEnv
    .authenticatedContext("alice-1", { email: "alice@example.com", email_verified: true })
    .firestore();
  const bob = testEnv
    .authenticatedContext("bob-1", { email: "bob@example.com", email_verified: true })
    .firestore();
  const carol = testEnv
    .authenticatedContext("carol-1", { email: "carol@example.com", email_verified: true })
    .firestore();
  const admin = testEnv
    .authenticatedContext("admin-1", { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  const past = new Date(Date.now() - 5000);
  const aliceProfile = {
    handle: "alice_moon",
    displayName: "Alice",
    phoneNumber: "+8801711111111",
    phoneNormalized: "8801711111111",
    birthDate: "2000-05-10",
    bio: "Calm sleeper",
    isPro: true,
    proRingStyle: "aurora",
    proAnimStyle: "orbit",
    bubbleTintId: "sky",
    todaySleepMinutes: 435,
    avgSleepMinutes: 410,
    lastSeenMs: Date.now(),
    createdAt: past,
    updatedAt: past,
  };

  await assertSucceeds(alice.collection("arena_profiles").doc("alice-1").set(aliceProfile));
  await assertSucceeds(bob.collection("arena_profiles").doc("alice-1").get());
  await assertFails(bob.collection("arena_profiles").get()); // list disallowed for phone privacy
  await assertFails(bob.collection("arena_profiles").doc("alice-1").set(aliceProfile));

  // Handle & Phone lookup reservation
  await assertSucceeds(
    alice.collection("arena_handles").doc("alice_moon").set({
      userId: "alice-1",
      displayName: "Alice",
      updatedAt: past,
    })
  );
  await assertFails(
    bob.collection("arena_handles").doc("alice_moon").set({
      userId: "bob-1",
      displayName: "Bob",
      updatedAt: past,
    })
  );
  await assertSucceeds(
    alice.collection("arena_phones").doc("8801711111111").set({
      userId: "alice-1",
      handle: "alice_moon",
      displayName: "Alice",
      updatedAt: past,
    })
  );
  await assertSucceeds(bob.collection("arena_phones").doc("8801711111111").get());
  await assertFails(bob.collection("arena_phones").get());

  // Admin-only arena event banners
  const eventDoc = {
    title: "7-Night Fajr & Calm Challenge",
    subtitle: "Complete 7 peaceful nights to earn Emerald Aura.",
    category: "Sleep Challenge",
    rewardLabel: "+100 XP",
    createdBy: "admin-1",
    createdAt: past,
    updatedAt: past,
  };
  await assertFails(alice.collection("arena_events").doc("ev_1").set(eventDoc));
  await assertSucceeds(admin.collection("arena_events").doc("ev_1").set(eventDoc));
  await assertSucceeds(bob.collection("arena_events").get());

  // DM messages: sender writes, peer reacts & marks read, outsider Carol blocked
  const dmId = "dm_alice-1_bob-1";
  const msgDoc = {
    chatId: dmId,
    memberUids: ["alice-1", "bob-1"],
    senderUid: "alice-1",
    senderName: "Alice",
    senderHandle: "alice_moon",
    senderIsPro: true,
    text: "Salaam! Ready for tonight's sleep challenge?",
    messageType: "TEXT",
    isEdited: false,
    deletedForEveryone: false,
    deletedForUids: [],
    reactions: {},
    deliveredToUids: ["alice-1"],
    readByUids: ["alice-1"],
    createdAt: past,
    updatedAt: past,
  };
  await assertSucceeds(
    alice.collection("arena_chats").doc(dmId).collection("messages").doc("msg_1").set(msgDoc)
  );
  await assertFails(
    carol.collection("arena_chats").doc(dmId).collection("messages").doc("msg_1").get()
  );
  // Bob cannot edit Alice's text, but CAN add reaction and read receipt
  await assertFails(
    bob.collection("arena_chats").doc(dmId).collection("messages").doc("msg_1").update({
      text: "Tampered",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    bob.collection("arena_chats").doc(dmId).collection("messages").doc("msg_1").update({
      reactions: { "bob-1": "🌙" },
      deliveredToUids: ["alice-1", "bob-1"],
      readByUids: ["alice-1", "bob-1"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Alice CAN edit her own message
  await assertSucceeds(
    alice.collection("arena_chats").doc(dmId).collection("messages").doc("msg_1").update({
      text: "Salaam! Ready for tonight's Fajr sleep challenge?",
      isEdited: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Alice creates DM room doc and deletes message + room; Carol cannot delete
  await assertSucceeds(
    alice.collection("arena_chats").doc(dmId).set({
      isGlobal: false,
      isEvent: false,
      title: "Alice & Bob",
      memberUids: ["alice-1", "bob-1"],
      lastMessageText: "Hello",
      lastMessageSenderUid: "alice-1",
      lastMessageSenderName: "Alice",
      lastMessageId: "msg_1",
      lastMessageAtMs: Date.now(),
      updatedAt: past,
    })
  );
  // Listing DM messages MUST include memberUids array-contains (matches FirestoreArenaRepository.deleteChatMessagesAndRoom)
  await assertFails(
    alice.collection("arena_chats").doc(dmId).collection("messages").limit(200).get()
  );
  await assertSucceeds(
    alice.collection("arena_chats").doc(dmId).collection("messages").where("memberUids", "array-contains", "alice-1").limit(200).get()
  );
  await assertFails(
    carol.collection("arena_chats").doc(dmId).collection("messages").doc("msg_1").delete()
  );
  await assertSucceeds(
    bob.collection("arena_chats").doc(dmId).collection("messages").doc("msg_1").delete()
  );
  await assertFails(carol.collection("arena_chats").doc(dmId).delete());
  await assertSucceeds(alice.collection("arena_chats").doc(dmId).delete());
});

test("users/following and arena_follows enforce ownership and allow signed-in count queries", async () => {
  const alice = testEnv
    .authenticatedContext("alice-1", { email: "alice@example.com", email_verified: true })
    .firestore();
  const bob = testEnv
    .authenticatedContext("bob-1", { email: "bob@example.com", email_verified: true })
    .firestore();

  const nowMs = Date.now();
  await assertSucceeds(
    alice.collection("users").doc("alice-1").collection("following").doc("bob-1").set({
      followedAt: nowMs,
      targetName: "Bob",
    })
  );
  await assertSucceeds(
    alice.collection("arena_follows").doc("alice-1_bob-1").set({
      followerUid: "alice-1",
      targetUid: "bob-1",
      targetName: "Bob",
      followedAt: nowMs,
    })
  );
  // Cannot follow self or spoof another follower
  await assertFails(
    alice.collection("arena_follows").doc("alice-1_alice-1").set({
      followerUid: "alice-1",
      targetUid: "alice-1",
      targetName: "Alice",
      followedAt: nowMs,
    })
  );
  await assertFails(
    bob.collection("arena_follows").doc("alice-1_bob-1").delete()
  );
  await assertSucceeds(
    bob.collection("arena_follows").where("targetUid", "==", "bob-1").get()
  );
  await assertSucceeds(
    alice.collection("arena_follows").doc("alice-1_bob-1").delete()
  );
});

test("admin_config/security salted password allows secondary account unlock into /admins/{uid}", async () => {
  const crypto = require("node:crypto");
  const primary = testEnv
    .authenticatedContext("admin-1", { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const alice = testEnv
    .authenticatedContext("alice-1", { email: "alice@example.com", email_verified: true })
    .firestore();

  const salt = "9f2a4c6e8b0d1234";
  const hash = crypto.createHash("sha256").update(`${salt}:SuperSecretAdmin`).digest("hex");
  const wrongHash = crypto.createHash("sha256").update(`${salt}:WrongPassword`).digest("hex");
  const past = new Date(Date.now() - 2000);

  // Non-primary user cannot write admin_config/security
  await assertFails(
    alice.collection("admin_config").doc("security").set({
      passwordSalt: salt,
      passwordHash: hash,
      updatedBy: "alice-1",
      updatedAt: past,
    })
  );

  // Primary admin writes salted hash
  await assertSucceeds(
    primary.collection("admin_config").doc("security").set({
      passwordSalt: salt,
      passwordHash: hash,
      updatedBy: "admin-1",
      updatedAt: past,
    })
  );

  // Wrong hash fails to unlock /admins/alice-1
  await assertFails(
    alice.collection("admins").doc("alice-1").set({
      passwordHash: wrongHash,
      unlockedAt: new Date(Date.now() - 1000),
    })
  );

  // Cannot unlock someone else's UID even with right hash
  await assertFails(
    alice.collection("admins").doc("bob-1").set({
      passwordHash: hash,
      unlockedAt: new Date(Date.now() - 1000),
    })
  );

  // Valid salted hash unlocks /admins/alice-1
  await assertSucceeds(
    alice.collection("admins").doc("alice-1").set({
      passwordHash: hash,
      unlockedAt: new Date(Date.now() - 1000),
    })
  );

  // Unlocked alice can now publish an arena wallpaper
  await assertSucceeds(
    alice.collection("arena_wallpapers").doc("wp_1").set({
      title: "Midnight Aurora",
      imageUrl: "https://cdn.example.com/aurora-portrait.jpg",
      isProOnly: true,
      createdBy: "alice-1",
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("arena_wallpapers, IMAGE messages, and admin global message search & delete", async () => {
  const admin = testEnv
    .authenticatedContext("admin-1", { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const alice = testEnv
    .authenticatedContext("alice-1", { email: "alice@example.com", email_verified: true })
    .firestore();
  const bob = testEnv
    .authenticatedContext("bob-1", { email: "bob@example.com", email_verified: true })
    .firestore();
  const past = new Date(Date.now() - 4000);

  // User cannot write arena_wallpapers; admin can publish and toggle Free/Pro; users can read
  await assertFails(
    alice.collection("arena_wallpapers").doc("wp_bad").set({
      title: "User Wallpaper",
      imageUrl: "https://cdn.example.com/wp.jpg",
      isProOnly: false,
      createdBy: "alice-1",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(
    admin.collection("arena_wallpapers").doc("wp_1").set({
      title: "",
      imageUrl: "https://cdn.example.com/wp.jpg",
      isProOnly: false,
      createdBy: "admin-1",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertSucceeds(alice.collection("arena_wallpapers").get());

  // IMAGE message creation succeeds; admin can list DM rooms/messages and hard-delete any message
  const dmId = "dm_alice-1_bob-1";
  await assertSucceeds(
    alice.collection("arena_chats").doc(dmId).set({
      isGlobal: false,
      isEvent: false,
      title: "Alice & Bob",
      memberUids: ["alice-1", "bob-1"],
      lastMessageText: "Photo",
      lastMessageSenderUid: "alice-1",
      lastMessageSenderName: "Alice",
      lastMessageId: "img_1",
      lastMessageAtMs: Date.now(),
      updatedAt: past,
    })
  );
  await assertSucceeds(
    bob.collection("arena_chats").doc(dmId).collection("messages").doc("img_1").set({
      chatId: dmId,
      memberUids: ["alice-1", "bob-1"],
      senderUid: "bob-1",
      senderName: "Bob",
      senderHandle: "bob_rest",
      senderIsPro: false,
      text: "Check out this calm sky",
      messageType: "IMAGE",
      mediaBase64: "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJ",
      mediaMime: "image/jpeg",
      mediaName: "sky.jpg",
      isEdited: false,
      deletedForEveryone: false,
      deletedForUids: [],
      reactions: {},
      deliveredToUids: ["bob-1"],
      readByUids: ["bob-1"],
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(admin.collection("arena_chats").get());
  await assertSucceeds(admin.collection("arena_chats").doc(dmId).collection("messages").get());
  await assertSucceeds(admin.collection("arena_chats").doc(dmId).collection("messages").doc("img_1").delete());
});

test("directory contacts with empty phoneNumber, auto-responder/homeServer fields, and user_surveys", async () => {
  const admin = testEnv
    .authenticatedContext("admin-1", { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const alice = testEnv
    .authenticatedContext("alice-1", { email: "alice@example.com", email_verified: true })
    .firestore();
  const bob = testEnv
    .authenticatedContext("bob-1", { email: "bob@example.com", email_verified: true })
    .firestore();
  const past = new Date(Date.now() - 4000);

  // Saving contact from public directory with empty phoneNumber now succeeds!
  await assertSucceeds(
    alice.collection("users").doc("alice-1").collection("arena_contacts").doc("bob-1").set({
      handle: "bob_rest",
      displayName: "Bob",
      phoneNumber: "",
      nickname: "Best Friend",
      isPro: false,
      proRingStyle: "classic",
      proAnimStyle: "none",
      updatedAt: past,
    })
  );

  // Invalid short non-empty phoneNumber still rejected
  await assertFails(
    alice.collection("users").doc("alice-1").collection("arena_contacts").doc("charlie-1").set({
      handle: "charlie_z",
      displayName: "Charlie",
      phoneNumber: "123",
      nickname: "",
      isPro: false,
      proRingStyle: "classic",
      proAnimStyle: "none",
      updatedAt: past,
    })
  );

  // Profile supports optional auto-responder & homeServer fields
  await assertSucceeds(
    alice.collection("arena_profiles").doc("alice-1").set({
      handle: "alice_calm",
      displayName: "Alice",
      phoneNumber: "+8801700000001",
      phoneNormalized: "8801700000001",
      birthDate: "2000-01-01",
      isPro: false,
      proRingStyle: "classic",
      proAnimStyle: "none",
      bubbleTintId: "sky",
      autoReplyEnabled: true,
      autoReplyText: "I am resting now, reply soon!",
      autoReplyImageUrl: "",
      homeServerCode: "BD",
      homeServerJoinedAtMs: Date.now() - 5000,
      lastSeenMs: Date.now() - 5000,
      createdAt: past,
      updatedAt: past,
    })
  );

  // User submits feedback survey; cannot read other users' surveys; admin can read, review, delete
  await assertSucceeds(
    alice.collection("user_surveys").doc("srv_1").set({
      userId: "alice-1",
      userName: "Alice",
      userEmail: "alice@example.com",
      countryCode: "BD",
      rating: "Extremely well",
      note: "Love the calm animations!",
      triggerContext: "visited_4_pages",
      reviewed: false,
      createdAtMs: Date.now() - 2000,
      createdAt: past,
    })
  );
  await assertFails(bob.collection("user_surveys").doc("srv_1").get());
  await assertFails(
    alice.collection("user_surveys").doc("srv_2").set({
      userId: "bob-1",
      userName: "Spoof",
      rating: "Very well",
      createdAtMs: Date.now() - 2000,
    })
  );
  await assertSucceeds(admin.collection("user_surveys").get());
  await assertSucceeds(admin.collection("user_surveys").doc("srv_1").update({ reviewed: true }));
  await assertSucceeds(admin.collection("user_surveys").doc("srv_1").delete());
});

test("verified offline DM auto-reply and server switching quota fields", async () => {
  const alice = testEnv
    .authenticatedContext("alice-1", { email: "alice@example.com", email_verified: true })
    .firestore();
  const bob = testEnv
    .authenticatedContext("bob-1", { email: "bob@example.com", email_verified: true })
    .firestore();
  const past = new Date(Date.now() - 4000);
  const nowMs = Date.now() - 3000;

  // Bob enables TEXT-only auto-reply AND stores server switching quota fields
  await assertSucceeds(
    bob.collection("arena_profiles").doc("bob-1").set({
      handle: "bob_calm",
      displayName: "Bob",
      phoneNumber: "+8801700000002",
      phoneNormalized: "8801700000002",
      birthDate: "1999-02-02",
      isPro: true,
      proRingStyle: "classic",
      proAnimStyle: "none",
      bubbleTintId: "sky",
      autoReplyEnabled: true,
      autoReplyText: "Asleep right now, I will reply in the morning.",
      homeServerCode: "BD",
      homeServerJoinedAtMs: nowMs,
      homeServerSwitchTimestamps: [nowMs - 86400000, nowMs],
      homeServerSwitchAdsWatched: 2,
      lastSeenMs: nowMs,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Too many ads watched fails
  await assertFails(
    bob.collection("arena_profiles").doc("bob-1").update({
      homeServerSwitchAdsWatched: 15,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  const dmId = "dm_alice-1_bob-1";
  const baseAutoMsg = {
    chatId: dmId,
    memberUids: ["alice-1", "bob-1"],
    senderUid: "bob-1",
    senderName: "Bob",
    senderHandle: "bob_calm",
    senderIsPro: true,
    text: "Asleep right now, I will reply in the morning.",
    messageType: "TEXT",
    isAutoReply: true,
    isEdited: false,
    deletedForEveryone: false,
    deletedForUids: [],
    reactions: {},
    deliveredToUids: ["bob-1", "alice-1"],
    readByUids: ["bob-1", "alice-1"],
    createdAt: past,
    updatedAt: past,
  };

  // Alice can post Bob's exact verified offline TEXT auto-reply (even when autoReplyImageUrl is omitted)
  await assertSucceeds(
    alice.collection("arena_chats").doc(dmId).collection("messages").doc("auto_ok_1").set(baseAutoMsg)
  );

  // Alice CANNOT spoof different text
  await assertFails(
    alice.collection("arena_chats").doc(dmId).collection("messages").doc("auto_spoof").set({
      ...baseAutoMsg,
      text: "Spoofed message!",
    })
  );

  // Alice CANNOT post auto-reply into a Lounge chat
  await assertFails(
    alice.collection("arena_chats").doc("lounge_bd").collection("messages").doc("auto_lounge").set({
      ...baseAutoMsg,
      chatId: "lounge_bd",
    })
  );

  // Bob enables IMAGE auto-reply with blank text -> expects 'Auto-reply' fallback
  await assertSucceeds(
    bob.collection("arena_profiles").doc("bob-1").update({
      autoReplyText: "",
      autoReplyImageUrl: "https://cdn.example.com/sleeping.jpg",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    alice.collection("arena_chats").doc(dmId).collection("messages").doc("auto_img_ok").set({
      ...baseAutoMsg,
      messageType: "IMAGE",
      text: "Auto-reply",
      mediaUrl: "https://cdn.example.com/sleeping.jpg",
      mediaName: "auto_reply.jpg",
    })
  );

  // When Bob turns auto-reply off, Alice can no longer post it
  await assertSucceeds(
    bob.collection("arena_profiles").doc("bob-1").update({
      autoReplyEnabled: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    alice.collection("arena_chats").doc(dmId).collection("messages").doc("auto_disabled").set({
      ...baseAutoMsg,
      messageType: "IMAGE",
      text: "Auto-reply",
      mediaUrl: "https://cdn.example.com/sleeping.jpg",
    })
  );
});

test("admin can list suspended arena_profiles, revive user, and restore arena_directory while non-admins cannot", async () => {
  const admin = testEnv
    .authenticatedContext("admin-1", { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const alice = testEnv
    .authenticatedContext("alice-1", { email: "alice@example.com", email_verified: true })
    .firestore();
  const bob = testEnv
    .authenticatedContext("bob-1", { email: "bob@example.com", email_verified: true })
    .firestore();
  const past = new Date(Date.now() - 5000);
  const nowMs = Date.now() - 3000;

  await assertSucceeds(
    bob.collection("arena_profiles").doc("bob-1").set({
      handle: "bob_revive",
      displayName: "Bob",
      phoneNumber: "+8801700000009",
      phoneNormalized: "8801700000009",
      birthDate: "1998-03-03",
      isPro: false,
      proRingStyle: "classic",
      proAnimStyle: "none",
      bubbleTintId: "sky",
      homeServerCode: "BD",
      countryCode: "BD",
      lastSeenMs: nowMs,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Admin suspends Bob
  await assertSucceeds(
    admin.collection("arena_profiles").doc("bob-1").update({
      suspended: true,
      suspendReason: "Test suspension",
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Admin can query suspended profiles; non-admin Alice cannot list arena_profiles
  await assertSucceeds(admin.collection("arena_profiles").where("suspended", "==", true).get());
  await assertFails(alice.collection("arena_profiles").get());

  // Admin revives Bob (clears suspended & restores directory entry)
  await assertSucceeds(
    admin.collection("arena_profiles").doc("bob-1").update({
      suspended: false,
      suspendReason: "",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    admin.collection("arena_directory").doc("bob-1").set({
      handle: "bob_revive",
      displayName: "Bob",
      countryCode: "BD",
      homeServerCode: "BD",
      homeServerJoinedAtMs: nowMs,
      isPro: false,
      lastSeenMs: nowMs,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("private_keys/openrouter is strictly owner-only (blocks unauth, other users, and admins)", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const alice = testEnv
    .authenticatedContext("alice-1", {
      email: "alice@example.com",
      email_verified: true,
    })
    .firestore();
  const bob = testEnv
    .authenticatedContext("bob-1", {
      email: "bob@example.com",
      email_verified: true,
    })
    .firestore();
  const admin = testEnv
    .authenticatedContext("admin-1", {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();

  const past = new Date(Date.now() - 2000);
  const validPayload = {
    apiKey: "sk-or-v1-testkeyvalue1234567890",
    keyHint: "sk-or-••••7890",
    label: "Smile Claw Key",
    verified: true,
    updatedAt: past,
  };

  const docRef = (db) =>
    db.collection("users").doc("alice-1").collection("private_keys").doc("openrouter");

  await assertFails(docRef(unauth).get());
  await assertFails(docRef(unauth).set(validPayload));

  // Owner can write, read, update
  await assertSucceeds(docRef(alice).set(validPayload));
  await assertSucceeds(docRef(alice).get());

  // Other users AND admins are denied
  await assertFails(docRef(bob).get());
  await assertFails(docRef(bob).set(validPayload));
  await assertFails(docRef(bob).delete());
  await assertFails(docRef(admin).get());
  await assertFails(docRef(admin).delete());

  // Reject wrong provider doc id, short key, and extra fields
  await assertFails(
    alice
      .collection("users")
      .doc("alice-1")
      .collection("private_keys")
      .doc("other_provider")
      .set(validPayload)
  );
  await assertFails(
    docRef(alice).set({
      ...validPayload,
      apiKey: "short",
    })
  );
  await assertFails(
    docRef(alice).set({
      ...validPayload,
      extra: true,
    })
  );

  // Owner can delete
  await assertSucceeds(docRef(alice).delete());
});

test("shared_knowledge enforces YouTube ID validation, signed-in reads, view increments, loves, and owner/admin deletes", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const alice = testEnv
    .authenticatedContext("alice-1", { email: "alice@example.com", email_verified: true })
    .firestore();
  const bob = testEnv
    .authenticatedContext("bob-1", { email: "bob@example.com", email_verified: true })
    .firestore();
  const admin = testEnv
    .authenticatedContext("admin-1", { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  const now = new Date(Date.now() - 2000);
  const validItem = {
    videoId: "dQw4w9WgXcQ",
    youtubeUrl: "https://www.youtube.com/watch?v=dQw4w9WgXcQ",
    isShort: false,
    title: "Useful Learning Video",
    valuableNote: "Great explanation of core fundamentals.",
    category: "Learning",
    authorUid: "alice-1",
    authorName: "Alice",
    authorHandle: "alice",
    authorIsPro: true,
    viewCount: 0,
    viewedByUids: [],
    lovedByUids: [],
    createdAt: now,
    updatedAt: now,
  };

  // Unauthenticated denied
  await assertFails(unauth.collection("shared_knowledge").doc("sk_1").get());
  await assertFails(unauth.collection("shared_knowledge").doc("sk_1").set(validItem));

  // Invalid videoId denied
  await assertFails(
    alice.collection("shared_knowledge").doc("sk_bad").set({
      ...validItem,
      videoId: "invalid!",
    })
  );

  // Forged authorUid denied
  await assertFails(
    bob.collection("shared_knowledge").doc("sk_forge").set(validItem)
  );

  // Valid create succeeds
  await assertSucceeds(alice.collection("shared_knowledge").doc("sk_1").set(validItem));

  // Signed-in read & first unique view by Bob succeeds
  await assertSucceeds(bob.collection("shared_knowledge").doc("sk_1").get());
  await assertSucceeds(
    bob.collection("shared_knowledge").doc("sk_1").update({ viewCount: 1, viewedByUids: ["bob-1"] })
  );

  // Duplicate view by Bob is denied
  await assertFails(
    bob.collection("shared_knowledge").doc("sk_1").update({ viewCount: 2, viewedByUids: ["bob-1"] })
  );

  // Arbitrary viewCount jump without unique UID denied
  await assertFails(
    bob.collection("shared_knowledge").doc("sk_1").update({ viewCount: 100 })
  );

  // Love toggle succeeds
  await assertSucceeds(
    bob.collection("shared_knowledge").doc("sk_1").update({ lovedByUids: ["bob-1"] })
  );

  // Non-owner edit & delete denied
  await assertFails(
    bob.collection("shared_knowledge").doc("sk_1").update({
      title: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bob.collection("shared_knowledge").doc("sk_1").delete());

  // Admin can delete
  await assertSucceeds(admin.collection("shared_knowledge").doc("sk_1").delete());
});

test("utility_recommendations enforces owner create/read-own and admin-only review", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const alice = testEnv
    .authenticatedContext("alice-1", { email: "alice@example.com", email_verified: true })
    .firestore();
  const bob = testEnv
    .authenticatedContext("bob-1", { email: "bob@example.com", email_verified: true })
    .firestore();
  const admin = testEnv
    .authenticatedContext("admin-1", { email: ADMIN_EMAIL, email_verified: true })
    .firestore();

  const past = new Date(Date.now() - 5000);
  const rec = {
    title: "Shake for Flashlight",
    description: "Toggle flashlight quickly when double-shaking the device.",
    imageUrl: "https://example.com/ref.png",
    submittedByUid: "alice-1",
    submittedByName: "Alice",
    submittedByEmail: "alice@example.com",
    submittedByHandle: "alice",
    status: "pending",
    createdAt: past,
    updatedAt: past,
  };

  await assertFails(unauth.collection("utility_recommendations").doc("u1").set(rec));
  await assertFails(bob.collection("utility_recommendations").doc("u1").set(rec));
  await assertSucceeds(alice.collection("utility_recommendations").doc("u1").set(rec));
  await assertFails(bob.collection("utility_recommendations").doc("u1").get());
  await assertSucceeds(alice.collection("utility_recommendations").doc("u1").get());
  await assertSucceeds(admin.collection("utility_recommendations").get());
  await assertFails(
    alice.collection("utility_recommendations").doc("u1").update({
      status: "done",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    admin.collection("utility_recommendations").doc("u1").update({
      status: "done",
      adminMessage: "Added in Smart Controls!",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bob.collection("utility_recommendations").doc("u1").delete());
  await assertSucceeds(admin.collection("utility_recommendations").doc("u1").delete());
});

test("users/{userId}/alarms enforces strictly owner-only CRUD and alarm schema validation", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const alice = testEnv
    .authenticatedContext("alice-1", { email: "alice@example.com", email_verified: true })
    .firestore();
  const bob = testEnv
    .authenticatedContext("bob-1", { email: "bob@example.com", email_verified: true })
    .firestore();

  const past = new Date(Date.now() - 2000);
  const validAlarm = {
    label: "Sleep Wake-Up #1",
    hour: 6,
    minute: 30,
    repeatDaysMask: 0,
    enabled: true,
    ringtoneUri: "chime:sunrise",
    ringtoneTitle: "Gentle Sunrise Chime",
    fadeInSeconds: 15,
    snoozeMinutes: 9,
    vibrate: true,
    oneShotSleepWake: true,
    challengeJson: "",
    localCreatedAt: 1735200000000,
    updatedAt: past,
  };

  const docRef = (db) =>
    db.collection("users").doc("alice-1").collection("alarms").doc("alarm_1735200000000");

  await assertFails(docRef(unauth).get());
  await assertFails(docRef(unauth).set(validAlarm));
  await assertFails(docRef(bob).get());
  await assertFails(docRef(bob).set(validAlarm));

  await assertSucceeds(docRef(alice).set(validAlarm));
  await assertSucceeds(alice.collection("users").doc("alice-1").collection("alarms").get());

  await assertSucceeds(
    docRef(alice).update({
      hour: 6,
      minute: 45,
      enabled: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject out-of-range hour and future timestamp
  await assertFails(docRef(alice).update({ hour: 25, updatedAt: new Date(Date.now() - 500) }));
  await assertFails(docRef(alice).update({ updatedAt: new Date(Date.now() + 60000) }));

  await assertFails(docRef(bob).delete());
  await assertSucceeds(docRef(alice).delete());
});

test("arena_profiles sleep history sync and arena_chats delivery/read state", async () => {
  const alice = testEnv
    .authenticatedContext("alice-1", { email: "alice@example.com", email_verified: true })
    .firestore();
  const bob = testEnv
    .authenticatedContext("bob-1", { email: "bob@example.com", email_verified: true })
    .firestore();

  const past = new Date(Date.now() - 3000);
  await assertSucceeds(
    alice.collection("arena_profiles").doc("alice-1").set({
      handle: "alice_sleep",
      displayName: "Alice",
      phoneNumber: "1234567890",
      phoneNormalized: "1234567890",
      birthDate: "2000-01-01",
      isPro: false,
      proRingStyle: "classic",
      proAnimStyle: "none",
      bubbleTintId: "sky",
      dailySleepJson: '{"2026-12-27":420,"2026-12-28":390}',
      sleepMoodJson: '{"2026-12-27":"rested"}',
      lastSeenMs: Date.now() - 2000,
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    alice.collection("arena_profiles").doc("alice-1").update({
      todaySleepMinutes: 390,
      avgSleepMinutes: 405,
      dailySleepJson: '{"2026-12-27":420,"2026-12-28":390}',
      sleepMoodJson: '{"2026-12-27":"rested","2026-12-28":"calm"}',
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  const dmRef = (db) => db.collection("arena_chats").doc("dm_alice-1_bob-1");
  await assertSucceeds(
    dmRef(alice).set({
      isGlobal: false,
      title: "Alice & Bob",
      memberUids: ["alice-1", "bob-1"],
      lastMessageText: "Goodnight!",
      lastMessageSenderUid: "alice-1",
      lastMessageSenderName: "Alice",
      lastMessageId: "msg_1",
      lastMessageAtMs: Date.now() - 2000,
      lastMessageDeliveredToUids: ["alice-1"],
      lastMessageReadByUids: ["alice-1"],
      updatedAt: past,
    })
  );

  await assertSucceeds(
    dmRef(bob).update({
      lastMessageDeliveredToUids: ["alice-1", "bob-1"],
      lastMessageReadByUids: ["alice-1", "bob-1"],
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("pro_gifts: sender creates, outsider denied, recipient opens and redeems", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const alice = testEnv
    .authenticatedContext("alice-1", { email: "alice@example.com", email_verified: true })
    .firestore();
  const bob = testEnv
    .authenticatedContext("bob-1", { email: "bob@example.com", email_verified: true })
    .firestore();
  const eve = testEnv
    .authenticatedContext("eve-1", { email: "eve@example.com", email_verified: true })
    .firestore();

  const past = new Date(Date.now() - 3000);
  const giftId = "gift_alice_to_bob_1";
  const validGift = {
    senderUid: "alice-1",
    senderName: "Alice",
    senderHandle: "alice",
    recipientUid: "bob-1",
    recipientName: "Bob",
    recipientHandle: "bob",
    planType: "monthly",
    giftName: "Pro Subscription",
    giftImageUrl: "https://oaicc5ypfj.ufs.sh/f/ras2cg6mWciq6LZvG9M0ctDLClpg57WVnIzUFZSmRX9Oajwf",
    message: "Sleep peacefully tonight!",
    status: "sent",
    openedAtMs: 0,
    redeemedAtMs: 0,
    createdAt: past,
    updatedAt: past,
  };

  // Unauth cannot read or create
  await assertFails(unauth.collection("pro_gifts").doc(giftId).get());
  await assertFails(unauth.collection("pro_gifts").doc(giftId).set(validGift));

  // Self-gift denied
  await assertFails(
    alice.collection("pro_gifts").doc("self_gift_1").set({
      ...validGift,
      recipientUid: "alice-1",
    })
  );

  // Invalid plan denied
  await assertFails(
    alice.collection("pro_gifts").doc("bad_plan_1").set({
      ...validGift,
      planType: "yearly_free",
    })
  );

  // Valid gift created by sender
  await assertSucceeds(alice.collection("pro_gifts").doc(giftId).set(validGift));

  // Outsider denied read/list/update
  await assertFails(eve.collection("pro_gifts").doc(giftId).get());
  await assertFails(
    eve.collection("pro_gifts").where("recipientUid", "==", "bob-1").get()
  );
  await assertFails(
    eve.collection("pro_gifts").doc(giftId).update({
      status: "redeemed",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Recipient can query their own gifts and sender can query sent gifts
  await assertSucceeds(
    bob.collection("pro_gifts").where("recipientUid", "==", "bob-1").get()
  );
  await assertSucceeds(
    alice.collection("pro_gifts").where("senderUid", "==", "alice-1").get()
  );

  // Sender cannot redeem own sent gift
  await assertFails(
    alice.collection("pro_gifts").doc(giftId).update({
      status: "redeemed",
      redeemedAtMs: Date.now() - 500,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Recipient cannot mutate immutable planType
  await assertFails(
    bob.collection("pro_gifts").doc(giftId).update({
      planType: "lifetime",
      status: "opened",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Recipient opens then redeems gift
  await assertSucceeds(
    bob.collection("pro_gifts").doc(giftId).update({
      status: "opened",
      openedAtMs: Date.now() - 1000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    bob.collection("pro_gifts").doc(giftId).update({
      status: "redeemed",
      redeemedAtMs: Date.now() - 500,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cannot re-open an already redeemed gift
  await assertFails(
    bob.collection("pro_gifts").doc(giftId).update({
      status: "opened",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("app_config/payment_controls allows public get, blocks list & non-admin writes, enforces schema for admin", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const alice = testEnv
    .authenticatedContext("alice-1", { email: "alice@example.com", email_verified: true })
    .firestore();
  const admin = testEnv
    .authenticatedContext("admin-1", { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const past = new Date(Date.now() - 2000);
  const validPayload = {
    onlinePaymentEnabled: false,
    localPaymentEnabled: true,
    updatedAtMs: Date.now() - 1000,
    updatedBy: "admin-1",
    updatedAt: past,
  };

  // List denied
  await assertFails(alice.collection("app_config").get());

  // Non-admin write denied
  await assertFails(
    alice.collection("app_config").doc("payment_controls").set({
      ...validPayload,
      updatedBy: "alice-1",
    })
  );

  // Admin missing field denied
  await assertFails(
    admin.collection("app_config").doc("payment_controls").set({
      onlinePaymentEnabled: false,
      updatedAtMs: Date.now() - 1000,
      updatedBy: "admin-1",
      updatedAt: past,
    })
  );

  // Admin spoofed updatedBy denied
  await assertFails(
    admin.collection("app_config").doc("payment_controls").set({
      ...validPayload,
      updatedBy: "someone-else",
    })
  );

  // Admin valid write succeeds
  await assertSucceeds(
    admin.collection("app_config").doc("payment_controls").set(validPayload)
  );

  // Public unauth get succeeds (so checkout screens can read kill-switches immediately)
  await assertSucceeds(unauth.collection("app_config").doc("payment_controls").get());
  await assertSucceeds(alice.collection("app_config").doc("payment_controls").get());

  // Non-admin delete denied; admin delete allowed
  await assertFails(alice.collection("app_config").doc("payment_controls").delete());
  await assertSucceeds(admin.collection("app_config").doc("payment_controls").delete());
});

test("robo_broadcasts requires sign-in to read, admin-only validated writes, max 4 buttons & https image", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const alice = testEnv
    .authenticatedContext("alice-1", { email: "alice@example.com", email_verified: true })
    .firestore();
  const admin = testEnv
    .authenticatedContext("admin-1", { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const past = new Date(Date.now() - 2000);
  const validBc = {
    message: "Welcome to our calm winter event!",
    imageUrl: "https://cdn.example.com/banner.jpg",
    tag: "EVENT",
    buttons: [
      { label: "Open Events", target: "ARENA_EVENTS", isExternal: false },
      { label: "Visit Site", target: "https://smilesleep.example.com", isExternal: true },
    ],
    audienceType: "country",
    targetCountryCode: "BD",
    createdBy: "admin-1",
    createdAtMs: Date.now() - 1000,
    createdAt: past,
  };

  // Unauth read & write denied
  await assertFails(unauth.collection("robo_broadcasts").get());
  await assertFails(unauth.collection("robo_broadcasts").doc("bc_1").set(validBc));

  // Non-admin write denied
  await assertFails(
    alice.collection("robo_broadcasts").doc("bc_1").set({ ...validBc, createdBy: "alice-1" })
  );

  // Too many buttons denied
  await assertFails(
    admin.collection("robo_broadcasts").doc("bc_too_many").set({
      ...validBc,
      buttons: [
        { label: "1", target: "explore", isExternal: false },
        { label: "2", target: "nightly", isExternal: false },
        { label: "3", target: "alarm", isExternal: false },
        { label: "4", target: "prayer", isExternal: false },
        { label: "5", target: "library", isExternal: false },
      ],
    })
  );

  // Non-https image denied
  await assertFails(
    admin.collection("robo_broadcasts").doc("bc_http").set({
      ...validBc,
      imageUrl: "http://insecure.example.com/pic.jpg",
    })
  );

  // Missing country code when audienceType == country denied
  await assertFails(
    admin.collection("robo_broadcasts").doc("bc_nocountry").set({
      ...validBc,
      targetCountryCode: "",
    })
  );

  // Valid admin create succeeds; signed-in user reads; non-admin delete denied; admin delete succeeds
  await assertSucceeds(admin.collection("robo_broadcasts").doc("bc_1").set(validBc));
  await assertSucceeds(alice.collection("robo_broadcasts").get());
  await assertFails(alice.collection("robo_broadcasts").doc("bc_1").delete());
  await assertSucceeds(admin.collection("robo_broadcasts").doc("bc_1").delete());
});

test("admin_notifications isolates user-targeted notices and allows admin management", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const alice = testEnv
    .authenticatedContext("alice-1", { email: "alice@example.com", email_verified: true })
    .firestore();
  const bob = testEnv
    .authenticatedContext("bob-1", { email: "bob@example.com", email_verified: true })
    .firestore();
  const admin = testEnv
    .authenticatedContext("admin-1", { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const past = new Date(Date.now() - 2000);

  const userNotif = {
    title: "Account Update",
    message: "Your custom sleep reward is ready.",
    imageUrl: "",
    audienceType: "user",
    targetUid: "alice-1",
    targetDisplayName: "Alice",
    targetCountryCode: "",
    createdBy: "admin-1",
    createdAtMs: Date.now() - 1500,
    createdAt: past,
  };
  const allNotif = {
    ...userNotif,
    audienceType: "all",
    targetUid: "",
    targetDisplayName: "",
  };
  const countryNotif = {
    ...userNotif,
    audienceType: "country",
    targetUid: "",
    targetDisplayName: "",
    targetCountryCode: "BD",
  };

  // Unauth & non-admin writes denied
  await assertFails(unauth.collection("admin_notifications").doc("n1").set(allNotif));
  await assertFails(
    alice.collection("admin_notifications").doc("n1").set({ ...allNotif, createdBy: "alice-1" })
  );

  // Admin publishes all 3 audience types
  await assertSucceeds(admin.collection("admin_notifications").doc("n_user").set(userNotif));
  await assertSucceeds(admin.collection("admin_notifications").doc("n_all").set(allNotif));
  await assertSucceeds(admin.collection("admin_notifications").doc("n_country").set(countryNotif));

  // Bob CANNOT read Alice's private user notification or query unfiltered list
  await assertFails(bob.collection("admin_notifications").doc("n_user").get());
  await assertFails(bob.collection("admin_notifications").get());

  // Alice CAN read her own targeted notification + 'all' + 'country' queries
  await assertSucceeds(alice.collection("admin_notifications").doc("n_user").get());
  await assertSucceeds(
    alice.collection("admin_notifications").where("targetUid", "==", "alice-1").get()
  );
  await assertSucceeds(
    alice.collection("admin_notifications").where("audienceType", "==", "all").get()
  );
  await assertSucceeds(
    alice.collection("admin_notifications").where("audienceType", "==", "country").get()
  );

  // Admin can list all and delete
  await assertSucceeds(admin.collection("admin_notifications").get());
  await assertFails(alice.collection("admin_notifications").doc("n_user").delete());
  await assertSucceeds(admin.collection("admin_notifications").doc("n_user").delete());
});

