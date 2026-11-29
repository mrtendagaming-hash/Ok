const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_commander_1";
const BOB_UID = "bob_commander_2";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validCommanderPayload(uid, nowDate) {
  return {
    userId: uid,
    commanderName: "Dr. Emily",
    wood: 120,
    metal: 90,
    food: 75,
    water: 60,
    medicine: 12,
    coins: 40,
    cards: 2,
    spinCount: 0,
    garageRestored: false,
    medicalCenterRestored: false,
    trainingGroundRestored: false,
    researchLabRestored: false,
    garageLevel: 1,
    medicalCenterLevel: 1,
    trainingGroundLevel: 1,
    researchLabLevel: 1,
    survivorsRescuedDaily: 0,
    woodCollectedDaily: 0,
    patientsTreatedDaily: 0,
    bossesDefeatedWeekly: 0,
    buildingsUpgradedWeekly: 0,
    survivorsRescuedWeekly: 0,
    dailyRescueClaimed: false,
    dailyWoodClaimed: false,
    dailyTreatClaimed: false,
    weeklyBossClaimed: false,
    weeklyUpgradeClaimed: false,
    weeklyRescueClaimed: false,
    dailyPackClaimedDate: "",
    patientsWaiting: 2,
    playerX: 0.0,
    playerZ: 2.0,
    createdAt: nowDate,
    updatedAt: nowDate,
  };
}

function validHeroPayload(uid, nowDate) {
  return {
    userId: uid,
    heroKey: "dr_emily",
    name: "Dr. Emily",
    rarity: "SR",
    role: "Medic",
    attack: 120,
    defense: 260,
    hp: 1800,
    level: 1,
    copies: 1,
    skill: "Field Treatment",
    createdAt: nowDate,
    updatedAt: nowDate,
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

test("Unauthenticated user cannot read or write any user state, heroes, or logs", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validCommanderPayload(ALICE_UID, past))
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("heroes").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("logs").get());
});

test("Authenticated owner can create and partially update CommanderState", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validCommanderPayload(ALICE_UID, created))
  );

  // Map position partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      playerX: 4.5,
      playerZ: -2.0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Gameplay progression partial update
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      wood: 145,
      woodCollectedDaily: 25,
      medicalCenterRestored: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject ghost field shadow update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject negative resources
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      wood: -10,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      playerX: 1.0,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Cross-user isolation prevents Bob from reading or modifying Alice's compound or heroes", async () => {
  const past = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(ALICE_UID).set(validCommanderPayload(ALICE_UID, past));
    await db
      .collection("users")
      .doc(ALICE_UID)
      .collection("heroes")
      .doc("dr_emily")
      .set(validHeroPayload(ALICE_UID, past));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      wood: 9999,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("heroes").get());
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("heroes")
      .doc("captain_alex")
      .set(validHeroPayload(BOB_UID, past))
  );
});

test("Hero roster and field log subcollections validate schema, list queries, and reject extra @DocumentId field", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("heroes")
      .doc("dr_emily")
      .set(validHeroPayload(ALICE_UID, past))
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("heroes").get()
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("heroes")
      .doc("dr_emily")
      .update({
        attack: 145,
        defense: 285,
        hp: 1950,
        level: 2,
        copies: 2,
        updatedAt: new Date(Date.now() - 1000),
      })
  );

  // Reject invalid rarity
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("heroes")
      .doc("bad_hero")
      .set({
        ...validHeroPayload(ALICE_UID, past),
        rarity: "MYTHIC",
      })
  );

  // Reject extra id field (@DocumentId collision)
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("heroes")
      .doc("extra_id")
      .set({
        ...validHeroPayload(ALICE_UID, past),
        id: "extra_id",
      })
  );

  // Valid FieldLogEntry create + list
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("logs").doc("log_1").set({
      userId: ALICE_UID,
      category: "RECRUIT",
      message: "Recruited Dr. Emily [SR] to compound.",
      createdAt: past,
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("logs").orderBy("createdAt", "desc").limit(20).get()
  );
});
