const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_user_123";
const BOB_UID = "bob_user_456";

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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user cannot read or write user profiles or favorite artists", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      onboardingCompleted: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("favoriteArtists").get()
  );
});

test("Owner can create, read, and partially update UserProfile; shadow fields & immutable mutations fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      onboardingCompleted: false,
      displayName: "Alice",
      favoriteArtistCount: 0,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Partial update matching Kotlin repository
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      onboardingCompleted: true,
      favoriteArtistCount: 3,
      updatedAt: updated,
    })
  );

  // Listing all users is strictly forbidden
  await assertFails(aliceDb.collection("users").get());

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      onboardingCompleted: true,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Changing createdAt rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: updated,
      updatedAt: updated,
    })
  );

  // Ghost field rejected on create
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).set({
      userId: BOB_UID,
      onboardingCompleted: true,
      isAdmin: true,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Owner can create, list, update, and delete favoriteArtists; cross-user access denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  const artistRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("favoriteArtists")
    .doc("artist_abc123");

  // Valid create payload (no @DocumentId `id` field)
  await assertSucceeds(
    artistRef.set({
      userId: ALICE_UID,
      artistId: "artist_abc123",
      name: "Daft Punk",
      handle: "daftpunk",
      photoUrl: "https://example.com/artist.jpg",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid list query on own subcollection
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("favoriteArtists").get()
  );

  // Valid partial update
  await assertSucceeds(
    artistRef.update({
      name: "Daft Punk Official",
      updatedAt: updated,
    })
  );

  // Reject extra `id` field (breaks @DocumentId deserialization)
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("favoriteArtists")
      .doc("artist_extra_id")
      .set({
        id: "artist_extra_id",
        userId: ALICE_UID,
        artistId: "artist_extra_id",
        name: "Invalid",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject mismatched artistId vs doc ID
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("favoriteArtists")
      .doc("artist_one")
      .set({
        userId: ALICE_UID,
        artistId: "artist_two",
        name: "Mismatch",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Reject empty artist name
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("favoriteArtists")
      .doc("artist_empty")
      .set({
        userId: ALICE_UID,
        artistId: "artist_empty",
        name: "",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Cross-user isolation: Bob cannot read, list, update, or delete Alice's artists
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("favoriteArtists").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("favoriteArtists")
      .doc("artist_abc123")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("favoriteArtists")
      .doc("artist_abc123")
      .update({ name: "Hijacked", updatedAt: updated })
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("favoriteArtists")
      .doc("artist_abc123")
      .delete()
  );

  // Owner can delete
  await assertSucceeds(artistRef.delete());
});
