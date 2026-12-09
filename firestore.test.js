const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_EMAIL = "hrhridoychaudhary2.0@gmail.com";
const ADMIN_UID = "admin_owner_1";
const ALICE_UID = "alice_customer_1";
const BOB_UID = "bob_mama_2";
const CHARLIE_UID = "charlie_outsider_3";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

function futureDate(offsetMs = 60000) {
  return new Date(Date.now() + offsetMs);
}

const SAMPLE_IMG_B64 = "A".repeat(48);

function validSimProfilePayload(uid, overrides = {}) {
  const ts = pastDate(10000);
  return {
    userId: uid,
    name: "করিম সাহেব",
    simPhone: "01712345678",
    simOperator: "gp",
    role: "customer",
    area: "মিরপুর",
    phoneType: "smartphone",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validVerificationPayload(uid, overrides = {}) {
  const ts = pastDate(10000);
  return {
    userId: uid,
    driverName: "রহিম মামা",
    simPhone: "01712345678",
    area: "মিরপুর",
    vanType: "battery_van",
    nidNumber: "1995123456789",
    profilePhotoBase64: SAMPLE_IMG_B64,
    nidFrontBase64: SAMPLE_IMG_B64,
    nidBackBase64: SAMPLE_IMG_B64,
    status: "pending",
    submittedAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

async function seedApprovedDriver(uid) {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const ts = pastDate(20000);
    await ctx
      .firestore()
      .collection("driver_verifications")
      .doc(uid)
      .set(validVerificationPayload(uid, { status: "approved", reviewedAt: ts }));
  });
}

function validMamaPayload(uid, overrides = {}) {
  const ts = pastDate(10000);
  return {
    userId: uid,
    name: "রহিম মামা",
    phone: "01712345678",
    area: "মিরপুর",
    location: "মিরপুর ১০ গোলচত্বর",
    vanType: "battery_van",
    phoneType: "button_phone",
    status: "available",
    registeredByAdmin: false,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validTripPayload(uid, overrides = {}) {
  const ts = pastDate(10000);
  return {
    userId: uid,
    customerName: "করিম সাহেব",
    customerPhone: "01812345678",
    area: "ধানমন্ডি",
    pickupLocation: "ধানমন্ডি ২৭, রোড ১৬",
    dropLocation: "ফার্মগেট আনন্দ হলের সামনে",
    pickupOption: "ground_gate",
    dropOption: "gate_drop",
    cargoType: "ফার্নিচার / খাট-আলমারি",
    fareBdt: 350,
    fareType: "negotiable",
    status: "pending_approval",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validTripBidPayload(tripId, customerUid, driverUid, overrides = {}) {
  const ts = pastDate(6000);
  return {
    tripId,
    customerUid,
    driverUid,
    driverName: "রহিম মামা",
    driverPhone: "01712345678",
    driverArea: "মিরপুর",
    vanType: "battery_van",
    offerFareBdt: 320,
    note: "১০ মিনিটে পৌঁছাবো",
    status: "pending",
    lastOfferBy: "driver",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validDealPayload(tripId, customerUid, driverUid, agreedFareBdt, overrides = {}) {
  const ts = pastDate(3000);
  return {
    tripId,
    driverUid,
    driverName: "রহিম মামা",
    driverArea: "মিরপুর",
    customerUid,
    agreedFareBdt,
    originalFareBdt: 350,
    status: "active",
    dayKey: "2026-12-08",
    monthKey: "2026-12",
    yearKey: "2026",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validMessagePayload(tripId, senderUid, customerUid, mamaUid, overrides = {}) {
  return {
    tripId,
    senderUid,
    senderName: senderUid === customerUid ? "করিম সাহেব" : "রহিম মামা",
    senderRole: senderUid === customerUid ? "customer" : "mama",
    customerUid,
    mamaUid,
    text: "আমি গেটের সামনে এসেছি।",
    createdAt: pastDate(2000),
    ...overrides,
  };
}

function validSupportChatPayload(userId, overrides = {}) {
  const ts = pastDate(4000);
  return {
    userId,
    userName: "করিম সাহেব",
    userPhone: "01812345678",
    userRole: "customer",
    lastMessageText: "আমার টিপটি অনুমোদন করুন",
    lastSenderRole: "customer",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validSupportChatMsgPayload(chatUserId, senderUid, overrides = {}) {
  return {
    chatUserId,
    senderUid,
    senderName: "করিম সাহেব",
    senderRole: "customer",
    text: "আমার টিপটি অনুমোদন করুন",
    createdAt: pastDate(2000),
    ...overrides,
  };
}

function adminDb() {
  return testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();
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

// --- 1. UNAUTHENTICATED ACCESS DENIAL ---

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").get());
  await assertFails(unauth.collection("driver_verifications").doc(BOB_UID).get());
  await assertFails(unauth.collection("driver_verifications").get());
  await assertFails(unauth.collection("mamas").where("status", "==", "available").get());
  await assertFails(unauth.collection("trips").where("status", "==", "open").get());
  await assertFails(unauth.collection("trips").doc("t1").collection("bids").get());
  await assertFails(unauth.collection("trips").doc("t1").collection("messages").get());
  await assertFails(unauth.collection("driver_deals").where("status", "in", ["active", "completed"]).get());
  await assertFails(unauth.collection("conversations").doc("c1").get());
  await assertFails(unauth.collection("conversations").get());
  await assertFails(unauth.collection("conversations").doc("c1").collection("messages").get());
  await assertFails(unauth.collection("support_contacts").where("active", "==", true).get());
  await assertFails(unauth.collection("support_contacts").doc("s1").get());
  await assertFails(unauth.collection("support_chats").doc(ALICE_UID).get());
  await assertFails(unauth.collection("support_chats").get());
  await assertFails(unauth.collection("support_chats").doc(ALICE_UID).collection("messages").get());
  await assertFails(unauth.collection("mamas").doc("m1").set(validMamaPayload(BOB_UID)));
  await assertFails(unauth.collection("trips").doc("t1").set(validTripPayload(ALICE_UID)));
  await assertFails(unauth.collection("admin_settings").doc(ADMIN_UID).get());
  await assertFails(unauth.collection("unknown_col").doc("x").get());
});

// --- 2. /users/{uid} SIM NUMBER REGISTRATION PROFILE ISOLATION ---

test("SIM profile (/users/{uid}): owner CRUD succeeds; email anti-spoofing, cross-user PII read/list/write & ghost fields fail", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const admin = adminDb();

  // Alice CANNOT spoof someone else's Gmail address on create
  await assertFails(
    alice.collection("users").doc(ALICE_UID).set(validSimProfilePayload(ALICE_UID, { email: "other@example.com" }))
  );

  // Alice CAN save her own verified Gmail alongside SIM phone
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set(validSimProfilePayload(ALICE_UID, { email: "alice@example.com" }))
  );
  await assertSucceeds(alice.collection("users").doc(ALICE_UID).get());

  // Cross-user isolation: Bob CANNOT read/list/update/delete Alice's Gmail or phone
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(bob.collection("users").get());
  await assertFails(
    bob.collection("users").doc(ALICE_UID).update({ name: "Spoof", updatedAt: pastDate(500) })
  );
  await assertFails(bob.collection("users").doc(ALICE_UID).delete());
  await assertFails(
    bob.collection("users").doc(ALICE_UID).set(validSimProfilePayload(BOB_UID))
  );

  await assertFails(
    bob.collection("users").doc(BOB_UID).set(validSimProfilePayload(BOB_UID, { simOperator: "verizon" }))
  );
  await assertFails(
    bob.collection("users").doc(BOB_UID).set(validSimProfilePayload(BOB_UID, { role: "admin" }))
  );
  await assertFails(
    bob.collection("users").doc(BOB_UID).set(validSimProfilePayload(BOB_UID, { isAdmin: true }))
  );

  // Alice CANNOT spoof another Gmail on update
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({ email: "spoof@example.com", updatedAt: pastDate(600) })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      email: "alice@example.com",
      simPhone: "01812345678",
      simOperator: "robi",
      role: "mama",
      area: "উত্তরা",
      phoneType: "button_phone",
      updatedAt: pastDate(500),
    })
  );

  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({ userId: BOB_UID, updatedAt: pastDate(400) })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({ createdAt: pastDate(400), updatedAt: pastDate(400) })
  );

  // Only verified Admin can list & inspect all customer/driver Gmail + phone records
  await assertSucceeds(admin.collection("users").get());
  await assertSucceeds(admin.collection("users").doc(ALICE_UID).get());
});

// --- 3. MAMA CRUD (GATED BY APPROVED DRIVER KYC) ---

test("Mama owner: unapproved driver blocked; approved driver CRUD succeeds; spoofing & ghost fields fail", async () => {
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const charlie = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  // Unapproved driver CANNOT publish a mama profile
  await assertFails(charlie.collection("mamas").doc("mama_unapproved").set(validMamaPayload(CHARLIE_UID)));

  // Approve Bob's NID verification
  await seedApprovedDriver(BOB_UID);

  await assertSucceeds(bob.collection("mamas").doc("mama_1").set(validMamaPayload(BOB_UID)));
  await assertFails(
    bob.collection("mamas").doc("mama_id_bad").set(validMamaPayload(BOB_UID, { id: "mama_id_bad" }))
  );
  await assertFails(
    bob.collection("mamas").doc("mama_ghost").set(validMamaPayload(BOB_UID, { isVerified: true }))
  );
  await assertFails(
    bob.collection("mamas").doc("mama_forge").set(validMamaPayload(BOB_UID, { registeredByAdmin: true }))
  );
  await assertFails(
    bob.collection("mamas").doc("mama_spoof").set(validMamaPayload(ALICE_UID))
  );
  await assertFails(
    bob.collection("mamas").doc("mama_future").set(validMamaPayload(BOB_UID, { createdAt: futureDate() }))
  );
  await assertFails(
    bob.collection("mamas").doc("mama_badphone").set(validMamaPayload(BOB_UID, { phone: "abc-invalid" }))
  );

  await assertSucceeds(
    bob.collection("mamas").doc("mama_1").update({
      status: "busy",
      updatedAt: pastDate(1000),
    })
  );

  await assertFails(alice.collection("mamas").doc("mama_1").get());
  await assertFails(
    alice.collection("mamas").doc("mama_1").update({ name: "Hijacked", updatedAt: pastDate(500) })
  );
  await assertFails(alice.collection("mamas").doc("mama_1").delete());

  await assertFails(
    bob.collection("mamas").doc("mama_1").update({ createdAt: pastDate(500), updatedAt: pastDate(500) })
  );
  await assertFails(
    bob.collection("mamas").doc("mama_1").update({ userId: ALICE_UID, updatedAt: pastDate(500) })
  );

  await assertSucceeds(
    bob.collection("mamas").doc("mama_1").update({
      name: "রহিম উদ্দিন মামা",
      phone: "01799999999",
      area: "মিরপুর",
      location: "মিরপুর ১১ বাস স্ট্যান্ড",
      vanType: "pickup_van",
      phoneType: "button_phone",
      status: "available",
      note: "সকাল ৭টা - রাত ১০টা",
      updatedAt: pastDate(500),
    })
  );

  await assertSucceeds(alice.collection("mamas").doc("mama_1").get());
  await assertSucceeds(alice.collection("mamas").where("status", "==", "available").get());
  await assertFails(alice.collection("mamas").get());
  await assertSucceeds(bob.collection("mamas").where("userId", "==", BOB_UID).get());
  await assertSucceeds(bob.collection("mamas").doc("mama_1").delete());
});

// --- 4. TRIP CREATE & ADMIN MODERATION (pending_approval -> open / rejected) ---

test("Customer trip starts pending_approval; cannot self-approve; admin accepts/rejects; edit & terminal lock enforced", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const admin = adminDb();

  // Customer CANNOT bypass admin approval by creating directly as 'open'
  await assertFails(
    alice.collection("trips").doc("trip_bypass").set(validTripPayload(ALICE_UID, { status: "open" }))
  );

  // Admin CAN create directly as 'open'
  await assertSucceeds(
    admin.collection("trips").doc("trip_admin_open").set(validTripPayload(ADMIN_UID, { status: "open" }))
  );

  // Valid customer create in 'pending_approval' with GPS coordinates
  await assertSucceeds(
    alice.collection("trips").doc("trip_1").set(
      validTripPayload(ALICE_UID, {
        pickupLat: 23.7465,
        pickupLng: 90.376,
      })
    )
  );

  // Non-owner Bob CANNOT see Alice's pending_approval trip before admin approves it
  await assertFails(bob.collection("trips").doc("trip_1").get());

  // Customer CANNOT self-approve their pending_approval trip to 'open'
  await assertFails(
    alice.collection("trips").doc("trip_1").update({
      status: "open",
      updatedAt: pastDate(4000),
    })
  );

  // Reject missing required fields, bad fare bounds, bad option, bad GPS
  const missingFare = validTripPayload(ALICE_UID);
  delete missingFare.fareBdt;
  await assertFails(alice.collection("trips").doc("trip_nofare").set(missingFare));

  const missingPickupOpt = validTripPayload(ALICE_UID);
  delete missingPickupOpt.pickupOption;
  await assertFails(alice.collection("trips").doc("trip_nopick").set(missingPickupOpt));

  await assertFails(
    alice.collection("trips").doc("trip_lowfare").set(validTripPayload(ALICE_UID, { fareBdt: 10 }))
  );
  await assertFails(
    alice.collection("trips").doc("trip_highfare").set(validTripPayload(ALICE_UID, { fareBdt: 999999 }))
  );
  await assertFails(
    alice.collection("trips").doc("trip_badopt").set(validTripPayload(ALICE_UID, { dropOption: "rooftop" }))
  );
  await assertFails(
    alice.collection("trips").doc("trip_badgps").set(validTripPayload(ALICE_UID, { pickupLat: 199.0 }))
  );
  await assertFails(
    alice.collection("trips").doc("trip_bad_status").set(validTripPayload(ALICE_UID, { status: "completed" }))
  );

  // Owner edits pending_approval trip
  await assertSucceeds(
    alice.collection("trips").doc("trip_1").update({
      customerName: "করিম সাহেব",
      customerPhone: "01812345678",
      area: "ধানমন্ডি",
      pickupLocation: "ধানমন্ডি ২৭, বাসা ১০",
      dropLocation: "কারওয়ান বাজার",
      pickupOption: "upstairs_carry",
      dropOption: "shop_drop",
      cargoType: "বাসা বদলের মাল",
      cargoNote: "৩য় তলা",
      fareBdt: 650,
      fareType: "fixed",
      updatedAt: pastDate(3000),
    })
  );

  // Admin approves pending_approval -> open
  await assertSucceeds(
    admin.collection("trips").doc("trip_1").update({
      status: "open",
      adminNote: "",
      updatedAt: pastDate(2500),
    })
  );

  // Query alignment: Bob can read approved open trip, not unfiltered list
  await assertSucceeds(bob.collection("trips").doc("trip_1").get());
  await assertSucceeds(bob.collection("trips").where("status", "==", "open").get());
  await assertFails(bob.collection("trips").get());
  await assertSucceeds(alice.collection("trips").where("userId", "==", ALICE_UID).get());

  // Owner CANNOT mark an unassigned open trip completed (must be assigned first!)
  await assertFails(
    alice.collection("trips").doc("trip_1").update({
      status: "completed",
      completedAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  // Owner CAN cancel an open trip (terminal state)
  await assertSucceeds(
    alice.collection("trips").doc("trip_1").update({
      status: "cancelled",
      updatedAt: pastDate(1000),
    })
  );

  // Terminal State Lock
  await assertFails(
    alice.collection("trips").doc("trip_1").update({ status: "open", updatedAt: pastDate(500) })
  );
  await assertFails(
    alice.collection("trips").doc("trip_1").update({ cargoNote: "late edit", updatedAt: pastDate(500) })
  );

  // Admin rejects another pending trip with adminNote
  await assertSucceeds(alice.collection("trips").doc("trip_reject_1").set(validTripPayload(ALICE_UID)));
  await assertSucceeds(
    admin.collection("trips").doc("trip_reject_1").update({
      status: "rejected",
      adminNote: "ঠিকানা অসম্পূর্ণ",
      updatedAt: pastDate(400),
    })
  );
  await assertFails(bob.collection("trips").doc("trip_reject_1").get());

  // Admin CAN override terminal state
  await assertSucceeds(
    admin.collection("trips").doc("trip_1").update({
      status: "open",
      assignedMamaName: "রহিম মামা",
      assignedMamaPhone: "01712345678",
      updatedAt: pastDate(300),
    })
  );
});

// --- 5. MAMA ACCEPT (TIER 2c), RELEASE & COMPLETE (TIER 2d) + ATOMIC /driver_deals ---

test("Trip Accept / Release / Complete: KYC-approved driver atomically writes /driver_deals; re-assignment works", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlie = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const admin = adminDb();

  await assertSucceeds(alice.collection("trips").doc("trip_accept_1").set(validTripPayload(ALICE_UID)));
  await assertSucceeds(
    admin.collection("trips").doc("trip_accept_1").update({ status: "open", updatedAt: pastDate(4500) })
  );

  // Unapproved Bob CANNOT accept trip
  await assertFails(
    bob.collection("trips").doc("trip_accept_1").update({
      status: "assigned",
      assignedMamaUid: BOB_UID,
      assignedMamaName: "রহিম মামা",
      assignedMamaPhone: "01712345678",
      fareBdt: 350,
      agreedFareBdt: 350,
      acceptedAt: pastDate(4000),
      updatedAt: pastDate(4000),
    })
  );

  await seedApprovedDriver(BOB_UID);
  await seedApprovedDriver(CHARLIE_UID);

  // Bob CANNOT spoof another driver's UID while accepting
  await assertFails(
    bob.collection("trips").doc("trip_accept_1").update({
      status: "assigned",
      assignedMamaUid: CHARLIE_UID,
      assignedMamaName: "রহিম মামা",
      assignedMamaPhone: "01712345678",
      fareBdt: 350,
      agreedFareBdt: 350,
      acceptedAt: pastDate(3500),
      updatedAt: pastDate(3500),
    })
  );

  // Bob accepts atomically with /driver_deals/{tripId}
  const acceptBatch = bob.batch();
  const ts1 = pastDate(3000);
  acceptBatch.update(bob.collection("trips").doc("trip_accept_1"), {
    status: "assigned",
    assignedMamaUid: BOB_UID,
    assignedMamaName: "রহিম মামা",
    assignedMamaPhone: "01712345678",
    fareBdt: 350,
    agreedFareBdt: 350,
    acceptedAt: ts1,
    updatedAt: ts1,
  });
  acceptBatch.set(
    bob.collection("driver_deals").doc("trip_accept_1"),
    validDealPayload("trip_accept_1", ALICE_UID, BOB_UID, 350, { createdAt: ts1, updatedAt: ts1 })
  );
  await assertSucceeds(acceptBatch.commit());

  await assertSucceeds(bob.collection("trips").where("assignedMamaUid", "==", BOB_UID).get());

  // Outsider Charlie CANNOT view or hijack an already-assigned trip
  await assertFails(charlie.collection("trips").doc("trip_accept_1").get());
  await assertFails(
    charlie.collection("trips").doc("trip_accept_1").update({
      status: "assigned",
      assignedMamaUid: CHARLIE_UID,
      assignedMamaName: "হাইজ্যাকার",
      assignedMamaPhone: "01912345678",
      fareBdt: 350,
      agreedFareBdt: 350,
      acceptedAt: pastDate(2000),
      updatedAt: pastDate(2000),
    })
  );

  // Bob CANNOT alter fareBdt during complete
  await assertFails(
    bob.collection("trips").doc("trip_accept_1").update({
      status: "completed",
      fareBdt: 9999,
      completedAt: pastDate(2000),
      updatedAt: pastDate(2000),
    })
  );

  // Bob releases trip back to open & cancels deal atomically
  const releaseBatch = bob.batch();
  const ts2 = pastDate(1500);
  releaseBatch.update(bob.collection("trips").doc("trip_accept_1"), {
    status: "open",
    assignedMamaUid: "",
    assignedMamaName: "",
    assignedMamaPhone: "",
    agreedFareBdt: 0,
    updatedAt: ts2,
  });
  releaseBatch.update(bob.collection("driver_deals").doc("trip_accept_1"), {
    status: "cancelled",
    updatedAt: ts2,
  });
  await assertSucceeds(releaseBatch.commit());

  // Charlie cannot read Bob's cancelled deal doc directly, yet CAN re-claim via batch.update!
  await assertFails(charlie.collection("driver_deals").doc("trip_accept_1").get());
  const reclaimBatch = charlie.batch();
  const ts3 = pastDate(1000);
  reclaimBatch.update(charlie.collection("trips").doc("trip_accept_1"), {
    status: "assigned",
    assignedMamaUid: CHARLIE_UID,
    assignedMamaName: "জব্বার মামা",
    assignedMamaPhone: "01912345678",
    fareBdt: 350,
    agreedFareBdt: 350,
    acceptedAt: ts3,
    updatedAt: ts3,
  });
  reclaimBatch.update(charlie.collection("driver_deals").doc("trip_accept_1"), {
    driverUid: CHARLIE_UID,
    driverName: "জব্বার মামা",
    driverArea: "উত্তরা",
    customerUid: ALICE_UID,
    agreedFareBdt: 350,
    originalFareBdt: 350,
    status: "active",
    dayKey: "2026-12-08",
    monthKey: "2026-12",
    yearKey: "2026",
    updatedAt: ts3,
  });
  await assertSucceeds(reclaimBatch.commit());

  // Charlie completes trip + marks deal completed atomically
  const doneBatch = charlie.batch();
  const ts4 = pastDate(500);
  doneBatch.update(charlie.collection("trips").doc("trip_accept_1"), {
    status: "completed",
    completedAt: ts4,
    updatedAt: ts4,
  });
  doneBatch.update(charlie.collection("driver_deals").doc("trip_accept_1"), {
    status: "completed",
    updatedAt: ts4,
  });
  await assertSucceeds(doneBatch.commit());
});

// --- 6. PRIVATE 1-ON-1 OFFLINE-READY MESSENGER SUBCOLLECTION ---

test("Private Messenger (/trips/{tripId}/messages): only customer & assigned mama can chat; outsider & edits blocked", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlie = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const admin = adminDb();

  await seedApprovedDriver(BOB_UID);

  await assertSucceeds(alice.collection("trips").doc("trip_chat").set(validTripPayload(ALICE_UID)));
  await assertSucceeds(
    admin.collection("trips").doc("trip_chat").update({ status: "open", updatedAt: pastDate(5000) })
  );
  await assertFails(
    alice
      .collection("trips")
      .doc("trip_chat")
      .collection("messages")
      .doc("m_early")
      .set(validMessagePayload("trip_chat", ALICE_UID, ALICE_UID, BOB_UID))
  );

  await assertSucceeds(
    bob.collection("trips").doc("trip_chat").update({
      status: "assigned",
      assignedMamaUid: BOB_UID,
      assignedMamaName: "রহিম মামা",
      assignedMamaPhone: "01712345678",
      fareBdt: 350,
      agreedFareBdt: 350,
      acceptedAt: pastDate(4000),
      updatedAt: pastDate(4000),
    })
  );

  await assertSucceeds(
    alice
      .collection("trips")
      .doc("trip_chat")
      .collection("messages")
      .doc("m1")
      .set(validMessagePayload("trip_chat", ALICE_UID, ALICE_UID, BOB_UID))
  );
  await assertSucceeds(
    alice
      .collection("trips")
      .doc("trip_chat")
      .collection("messages")
      .where("customerUid", "==", ALICE_UID)
      .get()
  );

  await assertSucceeds(
    bob
      .collection("trips")
      .doc("trip_chat")
      .collection("messages")
      .doc("m2")
      .set(validMessagePayload("trip_chat", BOB_UID, ALICE_UID, BOB_UID, { text: "৫ মিনিটে আসছি।" }))
  );
  await assertSucceeds(
    bob
      .collection("trips")
      .doc("trip_chat")
      .collection("messages")
      .where("mamaUid", "==", BOB_UID)
      .get()
  );

  await assertFails(alice.collection("trips").doc("trip_chat").collection("messages").get());
  await assertFails(bob.collection("trips").doc("trip_chat").collection("messages").get());
  await assertFails(charlie.collection("trips").doc("trip_chat").collection("messages").doc("m1").get());
  await assertFails(charlie.collection("trips").doc("trip_chat").collection("messages").get());
  await assertFails(
    charlie.collection("trips").doc("trip_chat").collection("messages").where("customerUid", "==", ALICE_UID).get()
  );
  await assertFails(
    charlie.collection("trips").doc("trip_chat").collection("messages").where("mamaUid", "==", BOB_UID).get()
  );
  const charlieOwnSnap = await assertSucceeds(
    charlie.collection("trips").doc("trip_chat").collection("messages").where("customerUid", "==", CHARLIE_UID).get()
  );
  if (!charlieOwnSnap.empty) {
    throw new Error("Expected outsider query to return 0 messages");
  }
  await assertFails(
    charlie
      .collection("trips")
      .doc("trip_chat")
      .collection("messages")
      .doc("m_intrude")
      .set(validMessagePayload("trip_chat", CHARLIE_UID, ALICE_UID, BOB_UID))
  );
  await assertFails(
    charlie
      .collection("trips")
      .doc("trip_chat")
      .collection("messages")
      .doc("m_spoof")
      .set(validMessagePayload("trip_chat", CHARLIE_UID, ALICE_UID, CHARLIE_UID))
  );
  await assertFails(
    alice
      .collection("trips")
      .doc("trip_chat")
      .collection("messages")
      .doc("m_forge_admin")
      .set(validMessagePayload("trip_chat", ALICE_UID, ALICE_UID, BOB_UID, { senderRole: "admin" }))
  );

  await assertFails(
    alice.collection("trips").doc("trip_chat").collection("messages").doc("m1").update({ text: "edited" })
  );
  await assertFails(
    admin.collection("trips").doc("trip_chat").collection("messages").doc("m1").update({ text: "admin edit" })
  );
  await assertSucceeds(admin.collection("trips").doc("trip_chat").collection("messages").get());
});

// --- 7. EMAIL SPOOFING & ADMIN PANEL AUTHORIZATION ---

test("Email spoofing attack (unverified admin email) is strictly rejected", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("mamas").doc("busy_m").set(
      validMamaPayload(BOB_UID, { status: "busy" })
    );
    await ctx.firestore().collection("users").doc(ALICE_UID).set(
      validSimProfilePayload(ALICE_UID)
    );
    await ctx.firestore().collection("driver_verifications").doc(BOB_UID).set(
      validVerificationPayload(BOB_UID)
    );
  });

  const spoofedAdmin = testEnv
    .authenticatedContext("attacker_uid", {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();

  await assertFails(spoofedAdmin.collection("users").get());
  await assertFails(spoofedAdmin.collection("driver_verifications").get());
  await assertFails(spoofedAdmin.collection("driver_verifications").doc(BOB_UID).get());
  await assertFails(spoofedAdmin.collection("mamas").get());
  await assertFails(spoofedAdmin.collection("trips").get());
  await assertFails(spoofedAdmin.collection("support_chats").get());
  await assertFails(spoofedAdmin.collection("mamas").doc("busy_m").get());
  await assertFails(spoofedAdmin.collection("mamas").doc("busy_m").delete());
  await assertFails(spoofedAdmin.collection("admin_settings").doc("attacker_uid").get());
});

test("Verified admin can register button-phone mama, view all records, edit/delete any, and manage salted SHA-256 PIN", async () => {
  const admin = adminDb();
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("mamas").doc("bob_busy").set(
      validMamaPayload(BOB_UID, { status: "busy" })
    );
    await ctx.firestore().collection("trips").doc("alice_done").set(
      validTripPayload(ALICE_UID, { status: "completed" })
    );
  });

  await assertSucceeds(
    admin.collection("mamas").doc("btn_mama_1").set(
      validMamaPayload(ADMIN_UID, {
        name: "জব্বার মামা",
        phoneType: "button_phone",
        registeredByAdmin: true,
      })
    )
  );

  await assertSucceeds(admin.collection("mamas").get());
  await assertSucceeds(admin.collection("trips").get());
  await assertSucceeds(admin.collection("mamas").doc("bob_busy").delete());
  await assertSucceeds(admin.collection("trips").doc("alice_done").delete());

  const sampleHash = "a".repeat(64);
  const sampleSalt = "b".repeat(32);
  const ts = pastDate(5000);
  await assertSucceeds(
    admin.collection("admin_settings").doc(ADMIN_UID).set({
      userId: ADMIN_UID,
      pinHash: sampleHash,
      pinSalt: sampleSalt,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    admin.collection("admin_settings").doc(ADMIN_UID).update({
      pinHash: "c".repeat(64),
      pinSalt: "d".repeat(32),
      updatedAt: pastDate(1000),
    })
  );

  await assertFails(alice.collection("admin_settings").doc(ADMIN_UID).get());
  await assertFails(alice.collection("admin_settings").get());
  await assertFails(
    alice.collection("admin_settings").doc(ALICE_UID).set({
      userId: ALICE_UID,
      pinHash: sampleHash,
      pinSalt: sampleSalt,
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

// --- 8. RESOURCE POISONING (ID LENGTH & INVALID CHARS) ---

test("Oversized document IDs and oversized string payloads are rejected", async () => {
  await seedApprovedDriver(BOB_UID);
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const hugeId = "a".repeat(130);
  await assertFails(bob.collection("mamas").doc(hugeId).set(validMamaPayload(BOB_UID)));
  await assertFails(bob.collection("mamas").doc("bad.id!").set(validMamaPayload(BOB_UID)));
  await assertFails(
    bob.collection("mamas").doc("huge_name").set(validMamaPayload(BOB_UID, { name: "x".repeat(65) }))
  );
});

// --- 9. SEPARATE 1-ON-1 DIRECT MESSAGING (/conversations + /messages) ---

function validConversationPayload(customerUid, driverUid, overrides = {}) {
  const ts = pastDate(5000);
  const participants = customerUid === driverUid ? [customerUid] : [customerUid, driverUid].sort();
  return {
    participantIds: participants,
    customerUid,
    driverUid,
    customerName: "করিম সাহেব",
    customerPhone: "01812345678",
    driverName: "রহিম মামা",
    driverPhone: "01712345678",
    topic: "মিরপুর • ব্যাটারি ভ্যান",
    lastMessageText: "ভাই ফ্রি আছেন?",
    lastSenderName: "করিম সাহেব",
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

function validDirectMessagePayload(convId, senderUid, participantIds, overrides = {}) {
  return {
    conversationId: convId,
    senderUid,
    senderName: senderUid === ALICE_UID ? "করিম সাহেব" : "রহিম মামা",
    senderRole: senderUid === ALICE_UID ? "customer" : "driver",
    participantIds,
    text: "ভাই ফ্রি আছেন?",
    createdAt: pastDate(2000),
    ...overrides,
  };
}

test("Direct 1-on-1 Conversations (/conversations): atomic batch create+msg, participant list, admin audit & outsider denial", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlie = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const admin = adminDb();

  const convId = `dm_${ALICE_UID}_${BOB_UID}`;
  const participants = [ALICE_UID, BOB_UID].sort();

  const batch = alice.batch();
  const convRef = alice.collection("conversations").doc(convId);
  batch.set(convRef, validConversationPayload(ALICE_UID, BOB_UID));
  batch.set(convRef.collection("messages").doc("dm_m1"), validDirectMessagePayload(convId, ALICE_UID, participants));
  await assertSucceeds(batch.commit());

  await assertSucceeds(alice.collection("conversations").doc(convId).get());
  await assertSucceeds(bob.collection("conversations").doc(convId).get());
  await assertSucceeds(
    alice.collection("conversations").where("participantIds", "array-contains", ALICE_UID).get()
  );
  await assertSucceeds(
    bob.collection("conversations").doc(convId).collection("messages").where("participantIds", "array-contains", BOB_UID).get()
  );

  await assertFails(alice.collection("conversations").get());
  await assertFails(charlie.collection("conversations").doc(convId).get());
  await assertFails(charlie.collection("conversations").where("participantIds", "array-contains", ALICE_UID).get());
  await assertFails(
    charlie.collection("conversations").doc(convId).collection("messages").doc("dm_intrude").set(
      validDirectMessagePayload(convId, CHARLIE_UID, participants)
    )
  );
  await assertFails(
    alice.collection("conversations").doc(convId).collection("messages").doc("dm_m1").update({ text: "tampered" })
  );

  // Verified admin CAN audit all conversations and messages
  await assertSucceeds(admin.collection("conversations").get());
  await assertSucceeds(admin.collection("conversations").doc(convId).collection("messages").get());
});

// --- 10. ADMIN-MANAGED SUPPORT / HELPLINE CONTACTS (/support_contacts) ---

function validSupportPayload(adminUid, overrides = {}) {
  const ts = pastDate(5000);
  return {
    userId: adminUid,
    title: "২৪/৭ হেল্পলাইন",
    phone: "01712345678",
    category: "helpline",
    serviceHours: "২৪ ঘণ্টা খোলা",
    note: "যেকোনো জরুরি ভ্যান বুকিং সহায়তার জন্য কল করুন।",
    active: true,
    displayOrder: 0,
    createdAt: ts,
    updatedAt: ts,
    ...overrides,
  };
}

test("Support contacts (/support_contacts): admin CRUD succeeds; users read active only; non-admin writes denied", async () => {
  const admin = adminDb();
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();

  await assertSucceeds(admin.collection("support_contacts").doc("sup_1").set(validSupportPayload(ADMIN_UID)));
  await assertSucceeds(
    admin.collection("support_contacts").doc("sup_hidden").set(validSupportPayload(ADMIN_UID, { active: false }))
  );

  await assertFails(
    admin.collection("support_contacts").doc("sup_badcat").set(validSupportPayload(ADMIN_UID, { category: "marketing" }))
  );
  await assertSucceeds(alice.collection("support_contacts").where("active", "==", true).get());
  await assertFails(alice.collection("support_contacts").doc("sup_hidden").get());
  await assertFails(alice.collection("support_contacts").get());
  await assertFails(alice.collection("support_contacts").doc("sup_alice").set(validSupportPayload(ALICE_UID)));
  await assertFails(
    alice.collection("support_contacts").doc("sup_1").update({ phone: "01999999999", updatedAt: pastDate(500) })
  );
  await assertSucceeds(admin.collection("support_contacts").doc("sup_1").update({ active: false, updatedAt: pastDate(500) }));
  await assertFails(alice.collection("support_contacts").doc("sup_1").get());
});

// --- 11. PRIVATE DRIVER NID & PHOTO KYC (/driver_verifications/{uid}) ---

test("Driver KYC (/driver_verifications/{uid}): strict PII isolation, no self-approve/unsuspend, admin review & rejected resubmit", async () => {
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const admin = adminDb();

  // Driver CANNOT self-approve on create
  await assertFails(
    bob.collection("driver_verifications").doc(BOB_UID).set(validVerificationPayload(BOB_UID, { status: "approved" }))
  );
  // Invalid short NID rejected
  await assertFails(
    bob.collection("driver_verifications").doc(BOB_UID).set(validVerificationPayload(BOB_UID, { nidNumber: "123" }))
  );
  // Cannot create under another UID
  await assertFails(
    bob.collection("driver_verifications").doc(ALICE_UID).set(validVerificationPayload(BOB_UID))
  );

  // Valid pending KYC create
  await assertSucceeds(
    bob.collection("driver_verifications").doc(BOB_UID).set(validVerificationPayload(BOB_UID))
  );
  await assertSucceeds(bob.collection("driver_verifications").doc(BOB_UID).get());

  // Strict PII isolation: Alice (customer/outsider) CANNOT get, list, update, or delete Bob's NID/photos
  await assertFails(alice.collection("driver_verifications").doc(BOB_UID).get());
  await assertFails(alice.collection("driver_verifications").get());
  await assertFails(bob.collection("driver_verifications").get());
  await assertFails(alice.collection("driver_verifications").doc(BOB_UID).delete());

  // Driver CANNOT self-approve on update
  await assertFails(
    bob.collection("driver_verifications").doc(BOB_UID).update({
      status: "approved",
      updatedAt: pastDate(3000),
    })
  );

  // Admin lists & rejects Bob's KYC with a note
  await assertSucceeds(admin.collection("driver_verifications").get());
  await assertSucceeds(
    admin.collection("driver_verifications").doc(BOB_UID).update({
      status: "rejected",
      adminNote: "NID ছবি ঝাপসা",
      reviewedAt: pastDate(2500),
      updatedAt: pastDate(2500),
    })
  );

  // Bob CAN resubmit when rejected (resetting status to 'pending')
  await assertSucceeds(
    bob.collection("driver_verifications").doc(BOB_UID).update({
      driverName: "রহিম উদ্দিন মামা",
      simPhone: "01712345678",
      area: "মিরপুর",
      vanType: "battery_van",
      nidNumber: "1995123456789",
      profilePhotoBase64: "B".repeat(48),
      nidFrontBase64: "B".repeat(48),
      nidBackBase64: "B".repeat(48),
      status: "pending",
      updatedAt: pastDate(2000),
    })
  );

  // Admin approves -> Bob CANNOT overwrite approved KYC
  await assertSucceeds(
    admin.collection("driver_verifications").doc(BOB_UID).update({
      status: "approved",
      adminNote: "",
      reviewedAt: pastDate(1500),
      updatedAt: pastDate(1500),
    })
  );
  await assertFails(
    bob.collection("driver_verifications").doc(BOB_UID).update({
      nidNumber: "1999999999999",
      status: "pending",
      updatedAt: pastDate(1200),
    })
  );

  // Admin suspends -> Bob CANNOT self-unsuspend!
  await assertSucceeds(
    admin.collection("driver_verifications").doc(BOB_UID).update({
      status: "suspended",
      adminNote: "অভিযোগ তদন্তাধীন",
      reviewedAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    bob.collection("driver_verifications").doc(BOB_UID).update({
      status: "pending",
      updatedAt: pastDate(800),
    })
  );
  await assertFails(
    bob.collection("driver_verifications").doc(BOB_UID).update({
      status: "approved",
      updatedAt: pastDate(800),
    })
  );
});

// --- 12. TRIP BIDDING, COUNTER-OFFERS & ANTI-INFLATION DEAL LEDGER ---

test("Trip Bidding (/trips/{id}/bids): approved driver bids, customer counters, atomic deal verified by getAfter", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlie = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const admin = adminDb();

  await assertSucceeds(alice.collection("trips").doc("trip_bid_1").set(validTripPayload(ALICE_UID)));
  await assertSucceeds(
    admin.collection("trips").doc("trip_bid_1").update({ status: "open", updatedAt: pastDate(8000) })
  );

  // Unapproved Bob CANNOT place a bid
  await assertFails(
    bob
      .collection("trips")
      .doc("trip_bid_1")
      .collection("bids")
      .doc(BOB_UID)
      .set(validTripBidPayload("trip_bid_1", ALICE_UID, BOB_UID))
  );

  await seedApprovedDriver(BOB_UID);

  // Bob submits bid of ৳320
  await assertSucceeds(
    bob
      .collection("trips")
      .doc("trip_bid_1")
      .collection("bids")
      .doc(BOB_UID)
      .set(validTripBidPayload("trip_bid_1", ALICE_UID, BOB_UID))
  );

  // Outsider Charlie CANNOT view Bob's bid
  await assertFails(charlie.collection("trips").doc("trip_bid_1").collection("bids").doc(BOB_UID).get());
  await assertFails(
    charlie.collection("trips").doc("trip_bid_1").collection("bids").where("customerUid", "==", ALICE_UID).get()
  );

  // Customer Alice lists all bids on her trip & sends counter-offer of ৳290
  await assertSucceeds(
    alice.collection("trips").doc("trip_bid_1").collection("bids").where("customerUid", "==", ALICE_UID).get()
  );
  await assertSucceeds(
    alice.collection("trips").doc("trip_bid_1").collection("bids").doc(BOB_UID).update({
      counterFareBdt: 290,
      note: "২৯০ টাকায় যাবেন?",
      status: "countered",
      lastOfferBy: "customer",
      updatedAt: pastDate(4000),
    })
  );

  // Bob CANNOT accept trip at a forged inflated fare (৳900) ignoring counter-offer (৳290)
  await assertFails(
    bob.collection("trips").doc("trip_bid_1").update({
      status: "assigned",
      assignedMamaUid: BOB_UID,
      assignedMamaName: "রহিম মামা",
      assignedMamaPhone: "01712345678",
      fareBdt: 900,
      agreedFareBdt: 900,
      acceptedAt: pastDate(3000),
      updatedAt: pastDate(3000),
    })
  );

  // Bob CANNOT write a standalone unbacked fake /driver_deals doc to inflate leaderboard
  await assertFails(
    bob
      .collection("driver_deals")
      .doc("trip_bid_1")
      .set(validDealPayload("trip_bid_1", ALICE_UID, BOB_UID, 50000))
  );

  // Bob accepts Alice's verified ৳290 counter-offer atomically (bid + trip + driver_deals)
  const batch = bob.batch();
  const ts = pastDate(2000);
  batch.update(bob.collection("trips").doc("trip_bid_1").collection("bids").doc(BOB_UID), {
    status: "accepted",
    updatedAt: ts,
  });
  batch.update(bob.collection("trips").doc("trip_bid_1"), {
    status: "assigned",
    assignedMamaUid: BOB_UID,
    assignedMamaName: "রহিম মামা",
    assignedMamaPhone: "01712345678",
    fareBdt: 290,
    agreedFareBdt: 290,
    acceptedAt: ts,
    updatedAt: ts,
  });
  batch.set(
    bob.collection("driver_deals").doc("trip_bid_1"),
    validDealPayload("trip_bid_1", ALICE_UID, BOB_UID, 290, { createdAt: ts, updatedAt: ts })
  );
  await assertSucceeds(batch.commit());

  // Any authenticated user can query zero-PII active/completed leaderboard deals
  await assertSucceeds(
    charlie.collection("driver_deals").where("status", "in", ["active", "completed"]).get()
  );
  // Cannot create a mismatched deal fare inside batch either
  await assertSucceeds(alice.collection("trips").doc("trip_bid_2").set(validTripPayload(ALICE_UID)));
  await assertSucceeds(
    admin.collection("trips").doc("trip_bid_2").update({ status: "open", updatedAt: pastDate(1500) })
  );
  const badBatch = bob.batch();
  const tsBad = pastDate(1000);
  badBatch.update(bob.collection("trips").doc("trip_bid_2"), {
    status: "assigned",
    assignedMamaUid: BOB_UID,
    assignedMamaName: "রহিম মামা",
    assignedMamaPhone: "01712345678",
    fareBdt: 350,
    agreedFareBdt: 350,
    acceptedAt: tsBad,
    updatedAt: tsBad,
  });
  badBatch.set(
    bob.collection("driver_deals").doc("trip_bid_2"),
    validDealPayload("trip_bid_2", ALICE_UID, BOB_UID, 9999, { createdAt: tsBad, updatedAt: tsBad })
  );
  await assertFails(badBatch.commit());
});

// --- 13. LIVE 1-ON-1 SUPPORT CHAT DIRECTLY WITH ADMIN (/support_chats/{userId}) ---

test("Live Support Chat (/support_chats/{uid}): owner + admin only, outsider denied, admin replies, messages immutable", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const charlie = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const admin = adminDb();

  // Atomic create of support chat thread + first message
  const b1 = alice.batch();
  const chatRef = alice.collection("support_chats").doc(ALICE_UID);
  b1.set(chatRef, validSupportChatPayload(ALICE_UID));
  b1.set(chatRef.collection("messages").doc("sm1"), validSupportChatMsgPayload(ALICE_UID, ALICE_UID));
  await assertSucceeds(b1.commit());

  // Non-admin CANNOT forge senderRole: 'admin'
  await assertFails(
    alice
      .collection("support_chats")
      .doc(ALICE_UID)
      .collection("messages")
      .doc("sm_fake_admin")
      .set(validSupportChatMsgPayload(ALICE_UID, ALICE_UID, { senderRole: "admin" }))
  );

  // Owner reads own thread & messages via chatUserId filter
  await assertSucceeds(alice.collection("support_chats").doc(ALICE_UID).get());
  await assertSucceeds(
    alice.collection("support_chats").doc(ALICE_UID).collection("messages").where("chatUserId", "==", ALICE_UID).get()
  );

  // Outsider Charlie CANNOT get, list, or send to Alice's live support chat
  await assertFails(charlie.collection("support_chats").doc(ALICE_UID).get());
  await assertFails(charlie.collection("support_chats").get());
  await assertFails(charlie.collection("support_chats").doc(ALICE_UID).collection("messages").doc("sm1").get());
  await assertFails(
    charlie
      .collection("support_chats")
      .doc(ALICE_UID)
      .collection("messages")
      .doc("sm_intrude")
      .set(validSupportChatMsgPayload(ALICE_UID, CHARLIE_UID))
  );

  // Admin lists all support chats & replies directly
  await assertSucceeds(admin.collection("support_chats").get());
  await assertSucceeds(admin.collection("support_chats").doc(ALICE_UID).collection("messages").get());
  const replyBatch = admin.batch();
  replyBatch.update(admin.collection("support_chats").doc(ALICE_UID), {
    lastMessageText: "অনুমোদন করে দিয়েছি ভাই!",
    lastSenderRole: "admin",
    updatedAt: pastDate(500),
  });
  replyBatch.set(
    admin.collection("support_chats").doc(ALICE_UID).collection("messages").doc("sm2"),
    validSupportChatMsgPayload(ALICE_UID, ADMIN_UID, {
      senderName: "VanMama অ্যাডমিন",
      senderRole: "admin",
      text: "অনুমোদন করে দিয়েছি ভাই!",
    })
  );
  await assertSucceeds(replyBatch.commit());

  // Messages are strictly immutable (even for admin)
  await assertFails(
    alice.collection("support_chats").doc(ALICE_UID).collection("messages").doc("sm1").update({ text: "edit" })
  );
  await assertFails(
    admin.collection("support_chats").doc(ALICE_UID).collection("messages").doc("sm2").update({ text: "edit" })
  );
});
