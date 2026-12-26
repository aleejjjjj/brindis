const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_brindis_01";
const BOB_UID = "bob_brindis_02";
const CHARLIE_UID = "charlie_brindis_03";
const SHARED_CODE = "BR7K4P9X";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validOutingPayload(uid, overrides = {}) {
  const ts = new Date(Date.now() - 5000);
  return {
    userId: uid,
    title: "Azotea con amigos",
    anecdote: "Atardecer increíble y mil risas.",
    location: "Terraza Norte",
    outingDateMillis: Date.now() - 86400000,
    year: 2026,
    month: 12,
    dayOfWeek: 5,
    mood: "EPICA",
    rating: 5,
    favoriteDrinkName: "Aperol Spritz",
    beerCount: 2,
    wineCount: 0,
    cocktailCount: 2,
    spiritCount: 0,
    mocktailCount: 1,
    otherCount: 0,
    totalDrinks: 5,
    friends: ["Sofía", "Mateo", "Lucas"],
    coverPhotoBase64: "abc123base64thumb",
    photoCount: 1,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validPhotoPayload(uid, outingId, overrides = {}) {
  return {
    userId: uid,
    outingId,
    imageBase64: "fullimagebase64data",
    sortOrder: 0,
    createdAt: new Date(Date.now() - 5000),
    ...overrides,
  };
}

function validSharedPayload(ownerUid, code = SHARED_CODE, overrides = {}) {
  const ts = new Date(Date.now() - 5000);
  return {
    ownerId: ownerUid,
    inviteCode: code,
    memberUids: [ownerUid],
    memberNames: { [ownerUid]: "Alice" },
    title: "Cena compartida",
    anecdote: "Nos juntamos todos.",
    location: "Bar Central",
    outingDateMillis: Date.now() - 3600000,
    year: 2026,
    month: 12,
    dayOfWeek: 5,
    mood: "RISAS",
    rating: 5,
    favoriteDrinkName: "Mojito",
    beerCount: 1,
    wineCount: 1,
    cocktailCount: 2,
    spiritCount: 0,
    mocktailCount: 0,
    otherCount: 0,
    totalDrinks: 4,
    friends: ["Bob"],
    coverPhotoBase64: "thumb_base64",
    photoCount: 0,
    entryCount: 0,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validEntryPayload(sharedId, authorUid, authorName, overrides = {}) {
  return {
    sharedId,
    authorUid,
    authorName,
    text: "¡Qué buena noche!",
    drinkName: "Paloma",
    drinksCount: 2,
    createdAt: new Date(Date.now() - 2000),
    ...overrides,
  };
}

function validSharedPhotoPayload(sharedId, uploaderUid, uploaderName, overrides = {}) {
  return {
    sharedId,
    uploaderUid,
    uploaderName,
    imageBase64: "sharedphoto64data",
    caption: "Brindis en la mesa",
    createdAt: new Date(Date.now() - 2000),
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

test("Unauthenticated user cannot read or write personal or shared outings", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("outings").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("outings").doc("out_1")
      .set(validOutingPayload(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("sharedOutings").where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(
    unauthDb.collection("sharedOutings").doc(SHARED_CODE).set(validSharedPayload(ALICE_UID))
  );
});

test("Owner can manage personal outings and cross-user access is denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const outingsRef = aliceDb.collection("users").doc(ALICE_UID).collection("outings");
  await assertSucceeds(outingsRef.get());
  const payload = validOutingPayload(ALICE_UID);
  delete payload.coverPhotoBase64;
  await assertSucceeds(outingsRef.doc("out_1").set(payload));
  await assertSucceeds(
    outingsRef.doc("out_1").update({ title: "Actualizada", updatedAt: new Date(Date.now() - 1000) })
  );
  await assertSucceeds(outingsRef.orderBy("outingDateMillis", "desc").get());

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("outings").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("outings").doc("out_1").get());
});

test("Personal photos and security bounds still pass", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const photosRef = aliceDb.collection("users").doc(ALICE_UID)
    .collection("outings").doc("out_1").collection("photos");
  await assertSucceeds(photosRef.doc("p_0").set(validPhotoPayload(ALICE_UID, "out_1")));
  await assertFails(photosRef.doc("p_bad").set(validPhotoPayload(ALICE_UID, "wrong_id")));
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("outings").doc("g")
      .set(validOutingPayload(ALICE_UID, { isAdmin: true }))
  );
});

test("Shared outing: owner creates, non-member blocked, friend joins via code and collaborates", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  const aliceSharedRef = aliceDb.collection("sharedOutings").doc(SHARED_CODE);
  const bobSharedRef = bobDb.collection("sharedOutings").doc(SHARED_CODE);
  const charlieSharedRef = charlieDb.collection("sharedOutings").doc(SHARED_CODE);

  // Alice creates shared outing
  await assertSucceeds(aliceSharedRef.set(validSharedPayload(ALICE_UID)));

  // Non-members cannot read or list
  await assertFails(bobSharedRef.get());
  await assertFails(
    bobDb.collection("sharedOutings").where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(bobSharedRef.collection("entries").get());
  await assertFails(bobSharedRef.collection("photos").get());
  await assertFails(bobSharedRef.update({ title: "Hijacked", updatedAt: new Date(Date.now() - 1000) }));

  // Bob CANNOT spoof Alice's name or add Charlie while joining
  await assertFails(
    bobSharedRef.update({
      memberUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      [`memberNames.${BOB_UID}`]: "Bob",
      [`memberNames.${CHARLIE_UID}`]: "Charlie",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobSharedRef.update({
      memberUids: [ALICE_UID, BOB_UID],
      [`memberNames.${ALICE_UID}`]: "HackedAlice",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Bob legitimately joins with his own UID & name (dot-notation map update)
  await assertSucceeds(
    bobSharedRef.update({
      memberUids: [ALICE_UID, BOB_UID],
      [`memberNames.${BOB_UID}`]: "Bob",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Now Bob can get & list HIS shared outings
  await assertSucceeds(bobSharedRef.get());
  await assertSucceeds(
    bobDb.collection("sharedOutings").where("memberUids", "array-contains", BOB_UID).get()
  );

  // Charlie still blocked!
  await assertFails(charlieSharedRef.get());

  // Bob posts a collaborative entry and photo
  await assertSucceeds(
    bobSharedRef.collection("entries").doc("e_bob_1")
      .set(validEntryPayload(SHARED_CODE, BOB_UID, "Bob"))
  );
  await assertSucceeds(
    bobSharedRef.collection("photos").doc("p_bob_1")
      .set(validSharedPhotoPayload(SHARED_CODE, BOB_UID, "Bob"))
  );
  // Bob updates collaborative counters (allowed)
  await assertSucceeds(
    bobSharedRef.update({
      entryCount: 1,
      photoCount: 1,
      totalDrinks: 6,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob CANNOT overwrite owner's metadata or an existing coverPhotoBase64
  await assertFails(
    bobSharedRef.update({
      title: "Cena compartida épica",
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertFails(
    bobSharedRef.update({
      coverPhotoBase64: "overwritten_thumb",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Owner Alice CAN edit outing title/metadata
  await assertSucceeds(
    aliceSharedRef.update({
      title: "Cena compartida épica",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Ordered + limited + year-filtered queries match client code
  await assertSucceeds(
    bobDb.collection("sharedOutings")
      .where("memberUids", "array-contains", BOB_UID)
      .orderBy("outingDateMillis", "desc")
      .limit(30)
      .get()
  );
  await assertSucceeds(
    bobDb.collection("sharedOutings")
      .where("memberUids", "array-contains", BOB_UID)
      .where("year", "==", 2026)
      .orderBy("outingDateMillis", "desc")
      .limit(30)
      .get()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("outings")
      .where("year", "==", 2026)
      .orderBy("outingDateMillis", "desc")
      .limit(50)
      .get()
  );

  // Bob cannot delete Alice's outing or spoof Alice's authorUid
  await assertFails(bobSharedRef.delete());
  await assertFails(
    bobSharedRef.collection("entries").doc("e_spoof")
      .set(validEntryPayload(SHARED_CODE, ALICE_UID, "Alice"))
  );

  // Alice can read Bob's entry and photo with server-side ordering and limits
  await assertSucceeds(aliceSharedRef.collection("entries").orderBy("createdAt", "desc").limit(50).get());
  await assertSucceeds(aliceSharedRef.collection("photos").orderBy("createdAt", "desc").limit(15).get());

  // Alice creates her own entry; Bob cannot delete Alice's entry
  await assertSucceeds(
    aliceSharedRef.collection("entries").doc("e_alice_1")
      .set(validEntryPayload(SHARED_CODE, ALICE_UID, "Alice"))
  );
  await assertFails(bobSharedRef.collection("entries").doc("e_alice_1").delete());

  // Bob can delete his own entry
  await assertSucceeds(bobSharedRef.collection("entries").doc("e_bob_1").delete());

  // Owner Alice can moderate & delete Bob's photo
  await assertSucceeds(aliceSharedRef.collection("photos").doc("p_bob_1").delete());

  // Bob CANNOT leave without removing his key from memberNames too
  await assertFails(
    bobSharedRef.update({
      memberUids: [ALICE_UID],
      updatedAt: new Date(Date.now() - 250),
    })
  );

  // Bob leaves cleanly (removing only self from both memberUids and memberNames)
  await assertSucceeds(
    bobSharedRef.update({
      memberUids: [ALICE_UID],
      memberNames: { [ALICE_UID]: "Alice" },
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertFails(bobSharedRef.get());

  // Owner Alice can delete the shared outing
  await assertSucceeds(aliceSharedRef.delete());
});

test("Shared outing rejects invalid create, ghost fields, empty entries, owner leaving, and supports atomic batch create", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ref = aliceDb.collection("sharedOutings").doc(SHARED_CODE);

  // Wrong inviteCode
  await assertFails(ref.set(validSharedPayload(ALICE_UID, "WRONGCODE")));

  // Ghost field
  await assertFails(ref.set(validSharedPayload(ALICE_UID, SHARED_CODE, { isAdmin: true })));

  // Mismatched memberUids / memberNames size
  await assertFails(
    ref.set(validSharedPayload(ALICE_UID, SHARED_CODE, {
      memberNames: { [ALICE_UID]: "Alice", [BOB_UID]: "Bob" },
    }))
  );

  // Atomic batch create: parent sharedOuting + initial photo in ONE commit
  const batch = aliceDb.batch();
  batch.set(ref, validSharedPayload(ALICE_UID, SHARED_CODE, { photoCount: 1 }));
  batch.set(
    ref.collection("photos").doc("p_init_0"),
    validSharedPhotoPayload(SHARED_CODE, ALICE_UID, "Alice")
  );
  await assertSucceeds(batch.commit());

  // Atomic batch create with non-empty personal outing + photo
  const personalRef = aliceDb.collection("users").doc(ALICE_UID).collection("outings").doc("out_atomic");
  const personalBatch = aliceDb.batch();
  personalBatch.set(personalRef, validOutingPayload(ALICE_UID));
  personalBatch.set(
    personalRef.collection("photos").doc("photo_0"),
    validPhotoPayload(ALICE_UID, "out_atomic")
  );
  await assertSucceeds(personalBatch.commit());

  // Empty entry rejected
  await assertFails(
    ref.collection("entries").doc("e_empty")
      .set(validEntryPayload(SHARED_CODE, ALICE_UID, "Alice", { text: "", drinkName: "", drinksCount: 0 }))
  );

  // Immutable inviteCode change rejected
  await assertFails(
    ref.update({ inviteCode: "NEWCODE1", updatedAt: new Date(Date.now() - 500) })
  );

  // Owner cannot leave own shared outing
  await assertFails(
    ref.update({
      memberUids: [],
      memberNames: {},
      updatedAt: new Date(Date.now() - 400),
    })
  );
});

test("Non-owner member can set coverPhotoBase64 only when none exists yet", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceRef = aliceDb.collection("sharedOutings").doc(SHARED_CODE);
  const bobRef = bobDb.collection("sharedOutings").doc(SHARED_CODE);

  const noCover = validSharedPayload(ALICE_UID);
  delete noCover.coverPhotoBase64;
  await assertSucceeds(aliceRef.set(noCover));

  await assertSucceeds(
    bobRef.update({
      memberUids: [ALICE_UID, BOB_UID],
      [`memberNames.${BOB_UID}`]: "Bob",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Setting first cover photo succeeds when empty
  await assertSucceeds(
    bobRef.update({
      photoCount: 1,
      coverPhotoBase64: "first_cover_thumb",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Overwriting existing cover photo fails for non-owner
  await assertFails(
    bobRef.update({
      coverPhotoBase64: "hijacked_cover_thumb",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});
