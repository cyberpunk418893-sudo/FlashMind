const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_101";
const BOB_UID = "bob_uid_202";
const ADMIN_UID = "admin_uid_999";
const ADMIN_EMAIL = "cyberpunk418893@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validSlide(num = 1) {
  return {
    slideNumber: num,
    title: "Introduction to Quantum Computing",
    subtitle: "Core principles and hardware",
    layoutType: "SPLIT_PHOTO_RIGHT",
    bullets: ["Qubits leverage superposition", "Entanglement enables parallelism"],
    highlightMetric: "1000x",
    highlightLabel: "Speedup Potential",
    imagePrompt: "Photorealistic quantum computer dilution refrigerator in a clean laboratory",
    imageFileName: `slide_${num}.jpg`,
    speakerNotes: "Explain superposition clearly."
  };
}

function validDeckPayload(uid, createdDate) {
  return {
    userId: uid,
    topic: "Quantum Computing Fundamentals",
    studentName: "Aarav Sharma",
    rollNumber: "CS-2026-042",
    course: "B.Tech Computer Science",
    institution: "NIT Delhi",
    themeId: "OBSIDIAN_GOLD",
    photoStyle: "DSLR_PHOTOJOURNALISM",
    status: "GENERATED",
    slideCount: 1,
    slides: [validSlide(1)],
    createdAt: createdDate,
    updatedAt: createdDate,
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

test("Unauthenticated user: denied on all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);
  await assertFails(unauthDb.collection("presentations").where("userId", "==", ALICE_UID).get());
  await assertFails(unauthDb.collection("presentations").doc("deck_1").set(validDeckPayload(ALICE_UID, past)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("admin_settings").doc("global").get());
  await assertFails(unauthDb.collection("curated_templates").get());
});

test("Presentations: owner can create, read, query, partial update, and delete; cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const past = new Date(Date.now() - 5000);

  // Alice creates valid deck (NO @DocumentId id field)
  await assertSucceeds(aliceDb.collection("presentations").doc("deck_alice_1").set(validDeckPayload(ALICE_UID, past)));

  // V20 Quantum Infinity and Nebula Pulse themes succeed
  await assertSucceeds(aliceDb.collection("presentations").doc("deck_alice_v20").set({
    ...validDeckPayload(ALICE_UID, past),
    themeId: "QUANTUM_INFINITY_V20",
  }));
  await assertSucceeds(aliceDb.collection("presentations").doc("deck_alice_v20_2").set({
    ...validDeckPayload(ALICE_UID, past),
    themeId: "NEBULA_PULSE_V20",
  }));
  await assertFails(aliceDb.collection("presentations").doc("deck_alice_bad_theme").set({
    ...validDeckPayload(ALICE_UID, past),
    themeId: "NON_EXISTENT_THEME",
  }));

  // Reject ghost field / @DocumentId 'id' field
  await assertFails(aliceDb.collection("presentations").doc("deck_alice_bad").set({
    ...validDeckPayload(ALICE_UID, past),
    id: "deck_alice_bad",
  }));

  // Reject user creating deck with status APPROVED directly
  await assertFails(aliceDb.collection("presentations").doc("deck_alice_hack").set({
    ...validDeckPayload(ALICE_UID, past),
    status: "APPROVED",
  }));

  // Alice partial update succeeds
  await assertSucceeds(aliceDb.collection("presentations").doc("deck_alice_1").update({
    topic: "Quantum Computing Updated",
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Alice cannot change createdAt
  await assertFails(aliceDb.collection("presentations").doc("deck_alice_1").update({
    createdAt: new Date(Date.now() - 1000),
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Alice filtered query succeeds; unfiltered query fails
  await assertSucceeds(aliceDb.collection("presentations").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("presentations").get());

  // Bob cannot read, update, or delete Alice's deck
  await assertFails(bobDb.collection("presentations").doc("deck_alice_1").get());
  await assertFails(bobDb.collection("presentations").doc("deck_alice_1").update({
    topic: "Hijacked",
    updatedAt: new Date(Date.now() - 1000),
  }));
  await assertFails(bobDb.collection("presentations").doc("deck_alice_1").delete());

  // Alice can delete her own deck
  await assertSucceeds(aliceDb.collection("presentations").doc("deck_alice_1").delete());
});

test("Users PII isolation: owner read/write only, no list, no cross-user access", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set({
    userId: ALICE_UID,
    studentName: "Aarav Sharma",
    rollNumber: "CS-042",
    course: "Computer Science",
    institution: "NIT Delhi",
    preferredThemeId: "ROYAL_INDIGO",
    createdAt: past,
    updatedAt: past,
  }));

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("users").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).set({
    userId: ALICE_UID,
    studentName: "Spoof",
    rollNumber: "999",
    preferredThemeId: "ROYAL_INDIGO",
    createdAt: past,
    updatedAt: past,
  }));
});

test("Admin Panel: verified admin email manages settings, templates, and moderates decks; spoofed email & non-admin denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const spoofAdminDb = testEnv.authenticatedContext(BOB_UID, { email: ADMIN_EMAIL, email_verified: false }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const past = new Date(Date.now() - 5000);

  // Alice creates a deck
  await assertSucceeds(aliceDb.collection("presentations").doc("deck_student_1").set(validDeckPayload(ALICE_UID, past)));

  // Non-admin & unverified spoofed admin cannot write admin_settings or curated_templates
  const settingsPayload = {
    institutionName: "IIT Bombay",
    defaultDepartment: "AI & Data Science",
    defaultThemeId: "OBSIDIAN_GOLD",
    defaultSlideCount: 6,
    photoRealismStyle: "DSLR_PHOTOJOURNALISM",
    footerWatermark: "Official Academic Deck",
    publicTemplatesEnabled: true,
    updatedBy: ADMIN_UID,
    updatedAt: past,
  };
  await assertFails(aliceDb.collection("admin_settings").doc("global").set({ ...settingsPayload, updatedBy: ALICE_UID }));
  await assertFails(spoofAdminDb.collection("admin_settings").doc("global").set({ ...settingsPayload, updatedBy: BOB_UID }));
  await assertFails(spoofAdminDb.collection("presentations").get());

  // Verified admin succeeds
  await assertSucceeds(adminDb.collection("admin_settings").doc("global").set(settingsPayload));
  await assertSucceeds(aliceDb.collection("admin_settings").doc("global").get());

  // Admin creates curated template
  await assertSucceeds(adminDb.collection("curated_templates").doc("tmpl_ai_health").set({
    title: "AI in Modern Healthcare",
    category: "Technology",
    description: "Diagnostic imaging and clinical decision support.",
    suggestedSlideCount: 6,
    recommendedThemeId: "EMERALD_EDITORIAL",
    createdBy: ADMIN_UID,
    createdAt: past,
    updatedAt: past,
  }));

  // Regular user can list curated templates but cannot create/delete them
  await assertSucceeds(aliceDb.collection("curated_templates").get());
  await assertFails(aliceDb.collection("curated_templates").doc("tmpl_hack").set({
    title: "Hack",
    category: "Tech",
    suggestedSlideCount: 6,
    recommendedThemeId: "OBSIDIAN_GOLD",
    createdBy: ALICE_UID,
    createdAt: past,
    updatedAt: past,
  }));

  // Admin can list all presentations and approve Alice's deck
  await assertSucceeds(adminDb.collection("presentations").get());
  await assertSucceeds(adminDb.collection("presentations").doc("deck_student_1").update({
    status: "APPROVED",
    adminNote: "Well structured slides and realistic visuals.",
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Once APPROVED, non-admin owner cannot overwrite approved state back to GENERATED
  await assertFails(aliceDb.collection("presentations").doc("deck_student_1").update({
    status: "GENERATED",
    updatedAt: new Date(Date.now() - 500),
  }));

  // Non-admin cannot self-promote to /admins/{uid}
  await assertFails(aliceDb.collection("admins").doc(ALICE_UID).set({
    email: "alice@example.com",
    grantedBy: ALICE_UID,
    createdAt: past,
  }));
});

test("Owner vs Half-Control Admin RBAC: Owner creates/appoints admin; admin gets half control only", async () => {
  const ownerDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const past = new Date(Date.now() - 5000);

  // Bob creates a deck
  await assertSucceeds(bobDb.collection("presentations").doc("deck_bob_1").set(validDeckPayload(BOB_UID, past)));

  // Owner invites Alice by email AND directly appoints a UID admin
  await assertSucceeds(ownerDb.collection("admin_invites").doc("inv_alice").set({
    email: "alice@example.com",
    displayName: "Alice TA",
    role: "HALF_ADMIN",
    grantedBy: ADMIN_UID,
    createdAt: past,
  }));

  // Alice can read/list her own invite, claim /admins/{ALICE_UID}, and Bob cannot claim Alice's invite
  await assertSucceeds(aliceDb.collection("admin_invites").where("email", "==", "alice@example.com").get());
  await assertFails(bobDb.collection("admin_invites").doc("inv_alice").get());
  await assertFails(bobDb.collection("admins").doc(BOB_UID).set({
    email: "bob@example.com",
    role: "HALF_ADMIN",
    inviteId: "inv_alice",
    grantedBy: ADMIN_UID,
    createdAt: past,
  }));
  await assertSucceeds(aliceDb.collection("admins").doc(ALICE_UID).set({
    email: "alice@example.com",
    displayName: "Alice TA",
    role: "HALF_ADMIN",
    inviteId: "inv_alice",
    grantedBy: ADMIN_UID,
    createdAt: past,
  }));

  // Half-Control Admin Alice CAN list/moderate Bob's deck and create her own curated template
  await assertSucceeds(aliceDb.collection("presentations").get());
  await assertSucceeds(aliceDb.collection("presentations").doc("deck_bob_1").update({
    status: "APPROVED",
    adminNote: "Reviewed by TA Alice",
    updatedAt: new Date(Date.now() - 1000),
  }));
  await assertSucceeds(aliceDb.collection("curated_templates").doc("tmpl_by_alice").set({
    title: "Green Hydrogen Systems",
    category: "Energy",
    suggestedSlideCount: 6,
    recommendedThemeId: "EMERALD_EDITORIAL",
    createdBy: ALICE_UID,
    createdAt: past,
    updatedAt: past,
  }));

  // Half-Control Admin Alice CANNOT delete Bob's deck, edit global settings, or appoint/remove admins
  await assertFails(aliceDb.collection("presentations").doc("deck_bob_1").delete());
  await assertFails(aliceDb.collection("admin_settings").doc("global").set({
    institutionName: "Hijacked College",
    defaultThemeId: "NORDIC_MINIMAL",
    defaultSlideCount: 6,
    photoRealismStyle: "DSLR_PHOTOJOURNALISM",
    publicTemplatesEnabled: true,
    updatedBy: ALICE_UID,
    updatedAt: past,
  }));
  await assertFails(aliceDb.collection("admins").doc(BOB_UID).set({
    email: "bob@example.com",
    role: "HALF_ADMIN",
    grantedBy: ALICE_UID,
    createdAt: past,
  }));
  await assertFails(aliceDb.collection("admin_invites").doc("inv_bob").set({
    email: "bob@example.com",
    role: "HALF_ADMIN",
    grantedBy: ALICE_UID,
    createdAt: past,
  }));

  // Owner CAN revoke Alice's admin role and delete Bob's deck
  await assertSucceeds(ownerDb.collection("admins").doc(ALICE_UID).delete());
  await assertSucceeds(ownerDb.collection("presentations").doc("deck_bob_1").delete());
});

test("Classroom QR Shares: joinCode direct get allowed, owner writes share, non-owner denied write or unfiltered list", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const past = new Date(Date.now() - 5000);

  const sharePayload = {
    joinCode: "AYZ742",
    deckId: "deck_alice_share",
    ownerUid: ALICE_UID,
    ownerName: "Aarav Sharma",
    topic: "Quantum Computing Fundamentals",
    studentName: "Aarav Sharma",
    rollNumber: "CS-2026-042",
    course: "B.Tech CS",
    institution: "NIT Delhi",
    themeId: "AYZENIX_CYBER",
    photoStyle: "DSLR_PHOTOJOURNALISM",
    status: "APPROVED",
    slideCount: 1,
    slides: [validSlide(1)],
    active: true,
    createdAt: past,
    updatedAt: past,
  };

  // Alice creates classroom share
  await assertSucceeds(aliceDb.collection("classroom_shares").doc("AYZ742").set(sharePayload));

  // Bob can read the specific share by joinCode (QR scan / join code lookup)
  await assertSucceeds(bobDb.collection("classroom_shares").doc("AYZ742").get());

  // Bob cannot list all classroom shares or tamper with Alice's share
  await assertFails(bobDb.collection("classroom_shares").get());
  await assertFails(bobDb.collection("classroom_shares").doc("AYZ742").update({
    active: false,
    updatedAt: new Date(Date.now() - 1000),
  }));
  await assertFails(bobDb.collection("classroom_shares").doc("AYZ742").delete());

  // Alice can deactivate or delete her own share
  await assertSucceeds(aliceDb.collection("classroom_shares").doc("AYZ742").update({
    active: false,
    updatedAt: new Date(Date.now() - 1000),
  }));
  await assertSucceeds(aliceDb.collection("classroom_shares").doc("AYZ742").delete());
});

test("Broadcasts & FCM Devices: Owner-only broadcasts, students read; self-only FCM device token registration", async () => {
  const ownerDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const past = new Date(Date.now() - 5000);

  // Student cannot publish broadcast
  await assertFails(aliceDb.collection("broadcasts").doc("bcast_hack").set({
    title: "Fake Notice",
    message: "Should fail",
    audience: "ALL_STUDENTS",
    priority: "URGENT",
    senderUid: ALICE_UID,
    createdAt: past,
  }));

  // Owner publishes broadcast; signed-in students can read
  await assertSucceeds(ownerDb.collection("broadcasts").doc("bcast_1").set({
    title: "Midterm Slide Submission Open",
    message: "Upload your AI decks before Friday 5 PM.",
    audience: "ALL_STUDENTS",
    priority: "URGENT",
    joinCode: "AYZ742",
    senderUid: ADMIN_UID,
    senderName: "AYZENIX Owner",
    createdAt: past,
  }));
  await assertSucceeds(aliceDb.collection("broadcasts").get());
  await assertFails(aliceDb.collection("broadcasts").doc("bcast_1").delete());

  // Student registers own FCM device token; cross-user read/write blocked; Owner can list
  await assertSucceeds(aliceDb.collection("fcm_devices").doc(ALICE_UID).set({
    userId: ALICE_UID,
    fcmToken: "fcm_sample_token_alice_1234567890",
    email: "alice@example.com",
    displayName: "Alice",
    topicSubscribed: true,
    platform: "android",
    appVersion: "1.0",
    updatedAt: past,
  }));
  await assertFails(bobDb.collection("fcm_devices").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("fcm_devices").get());
  await assertFails(bobDb.collection("fcm_devices").doc(ALICE_UID).set({
    userId: ALICE_UID,
    fcmToken: "fcm_hijack_token_9999999999",
    topicSubscribed: true,
    platform: "android",
    updatedAt: past,
  }));
  await assertSucceeds(ownerDb.collection("fcm_devices").get());
});

test("Multi-Tier RBAC & Design Themes: Half-Admin appoints Sub-Admin/Moderator/Editor; strict 25% and 12% bounds enforced", async () => {
  const ownerDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const halfAdminUid = "half_admin_uid";
  const subAdminUid = "sub_admin_uid";
  const modUid = "moderator_uid";
  const editorUid = "editor_uid";
  const carolUid = "carol_uid";

  const halfAdminDb = testEnv.authenticatedContext(halfAdminUid, { email: "half@example.com", email_verified: true }).firestore();
  const subAdminDb = testEnv.authenticatedContext(subAdminUid, { email: "sub@example.com", email_verified: true }).firestore();
  const modDb = testEnv.authenticatedContext(modUid, { email: "mod@example.com", email_verified: true }).firestore();
  const editorDb = testEnv.authenticatedContext(editorUid, { email: "editor@example.com", email_verified: true }).firestore();
  const carolDb = testEnv.authenticatedContext(carolUid, { email: "carol@example.com", email_verified: true }).firestore();
  const past = new Date(Date.now() - 5000);

  // Student saves decks using new design themes EXECUTIVE_NAVY & OXFORD_SCHOLAR
  await assertSucceeds(carolDb.collection("presentations").doc("deck_exec_1").set({
    ...validDeckPayload(carolUid, past),
    themeId: "EXECUTIVE_NAVY",
  }));
  await assertSucceeds(carolDb.collection("presentations").doc("deck_oxford_1").set({
    ...validDeckPayload(carolUid, past),
    themeId: "OXFORD_SCHOLAR",
  }));

  // Owner appoints Half-Admin (50%)
  await assertSucceeds(ownerDb.collection("admins").doc(halfAdminUid).set({
    email: "half@example.com",
    displayName: "Half Admin",
    role: "HALF_ADMIN",
    grantedBy: ADMIN_UID,
    createdAt: past,
  }));

  // Half-Admin CAN invite & appoint Sub-Admin (25%), Moderator (12%), Editor (12%)
  await assertSucceeds(halfAdminDb.collection("admin_invites").doc("inv_sub").set({
    email: "sub@example.com",
    displayName: "Sub Admin",
    role: "SUB_ADMIN",
    grantedBy: halfAdminUid,
    createdAt: past,
  }));
  await assertSucceeds(halfAdminDb.collection("admins").doc(modUid).set({
    email: "mod@example.com",
    displayName: "Mod User",
    role: "MODERATOR",
    grantedBy: halfAdminUid,
    createdAt: past,
  }));
  await assertSucceeds(halfAdminDb.collection("admins").doc(editorUid).set({
    email: "editor@example.com",
    displayName: "Editor User",
    role: "EDITOR",
    grantedBy: halfAdminUid,
    createdAt: past,
  }));

  // Half-Admin CANNOT appoint or invite another HALF_ADMIN or revoke another HALF_ADMIN
  await assertFails(halfAdminDb.collection("admins").doc(carolUid).set({
    email: "carol@example.com",
    role: "HALF_ADMIN",
    grantedBy: halfAdminUid,
    createdAt: past,
  }));
  await assertFails(halfAdminDb.collection("admin_invites").doc("inv_hack_half").set({
    email: "carol@example.com",
    role: "HALF_ADMIN",
    grantedBy: halfAdminUid,
    createdAt: past,
  }));

  // Sub-Admin cannot escalate invite role when claiming inv_sub; must claim as SUB_ADMIN
  await assertFails(subAdminDb.collection("admins").doc(subAdminUid).set({
    email: "sub@example.com",
    role: "HALF_ADMIN",
    inviteId: "inv_sub",
    grantedBy: halfAdminUid,
    createdAt: past,
  }));
  await assertSucceeds(subAdminDb.collection("admins").doc(subAdminUid).set({
    email: "sub@example.com",
    displayName: "Sub Admin",
    role: "SUB_ADMIN",
    inviteId: "inv_sub",
    grantedBy: halfAdminUid,
    createdAt: past,
  }));

  // Sub-Admin (25%) CAN approve student decks & create templates, but CANNOT mark FEATURED or appoint anyone
  await assertSucceeds(subAdminDb.collection("presentations").doc("deck_exec_1").update({
    status: "APPROVED",
    adminNote: "Approved by Sub-Admin",
    updatedAt: new Date(Date.now() - 1000),
  }));
  await assertFails(subAdminDb.collection("presentations").doc("deck_exec_1").update({
    status: "FEATURED",
    adminNote: "Trying to feature",
    updatedAt: new Date(Date.now() - 1000),
  }));
  await assertSucceeds(subAdminDb.collection("curated_templates").doc("tmpl_sub").set({
    title: "Thesis Structure",
    category: "Academic",
    suggestedSlideCount: 6,
    recommendedThemeId: "OXFORD_SCHOLAR",
    createdBy: subAdminUid,
    createdAt: past,
    updatedAt: past,
  }));
  await assertFails(subAdminDb.collection("admins").doc(carolUid).set({
    email: "carol@example.com",
    role: "MODERATOR",
    grantedBy: subAdminUid,
    createdAt: past,
  }));

  // Moderator (12%) CAN moderate presentations but CANNOT create curated_templates
  await assertSucceeds(modDb.collection("presentations").doc("deck_oxford_1").update({
    status: "APPROVED",
    adminNote: "Reviewed by Moderator",
    updatedAt: new Date(Date.now() - 1000),
  }));
  await assertFails(modDb.collection("curated_templates").doc("tmpl_mod").set({
    title: "Blocked Template",
    category: "Tech",
    suggestedSlideCount: 6,
    recommendedThemeId: "EXECUTIVE_NAVY",
    createdBy: modUid,
    createdAt: past,
    updatedAt: past,
  }));

  // Editor (12%) CAN create own templates but CANNOT list or moderate presentations
  await assertSucceeds(editorDb.collection("curated_templates").doc("tmpl_editor").set({
    title: "Corporate Pitch Deck",
    category: "Business",
    suggestedSlideCount: 6,
    recommendedThemeId: "EXECUTIVE_NAVY",
    createdBy: editorUid,
    createdAt: past,
    updatedAt: past,
  }));
  await assertFails(editorDb.collection("presentations").get());
  await assertFails(editorDb.collection("presentations").doc("deck_oxford_1").update({
    status: "APPROVED",
    adminNote: "Blocked",
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Half-Admin CAN revoke Sub-Admin / Moderator / Editor, CANNOT revoke Owner or Half-Admin
  await assertSucceeds(halfAdminDb.collection("admins").doc(subAdminUid).delete());
  await assertSucceeds(halfAdminDb.collection("admins").doc(modUid).delete());
  await assertSucceeds(halfAdminDb.collection("admins").doc(editorUid).delete());
});

test("Presentation Drafts Auto-Save: owner creates/updates/deletes cloud draft & DRAFT deck checkpoints; cross-user denied", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const past = new Date(Date.now() - 5000);

  const draftPayload = {
    userId: ALICE_UID,
    topic: "AI Ethics & Accountability",
    studentName: "Aarav Sharma",
    rollNumber: "CS-2026-042",
    course: "B.Tech CSE",
    institution: "NIT Delhi",
    themeId: "EXECUTIVE_NAVY",
    photoStyle: "DSLR_PHOTOJOURNALISM",
    slideCount: 6,
    activeDraftDeckId: "",
    generationStage: "EDITING",
    completedSlides: 0,
    totalSlides: 6,
    createdAt: past,
    updatedAt: past,
  };

  // Unauthenticated denied
  await assertFails(unauthDb.collection("presentation_drafts").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("presentation_drafts").doc(ALICE_UID).set(draftPayload));

  // Alice creates her own presentation draft backup
  await assertSucceeds(aliceDb.collection("presentation_drafts").doc(ALICE_UID).set(draftPayload));
  await assertSucceeds(aliceDb.collection("presentation_drafts").doc(ALICE_UID).get());

  // List queries blocked for strict PII isolation
  await assertFails(aliceDb.collection("presentation_drafts").get());

  // Cross-user access blocked
  await assertFails(bobDb.collection("presentation_drafts").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("presentation_drafts").doc(ALICE_UID).update({
    topic: "Hijacked Draft",
    updatedAt: new Date(Date.now() - 1000),
  }));
  await assertFails(bobDb.collection("presentation_drafts").doc(ALICE_UID).delete());

  // Invalid slideCount or ghost field or createdAt tamper rejected
  await assertFails(aliceDb.collection("presentation_drafts").doc(ALICE_UID).update({
    slideCount: 99,
    updatedAt: new Date(Date.now() - 1000),
  }));
  await assertFails(aliceDb.collection("presentation_drafts").doc(ALICE_UID).update({
    createdAt: new Date(Date.now() - 1000),
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Alice creates a DRAFT presentation mid-generation and updates it periodically, then promotes to GENERATED
  await assertSucceeds(aliceDb.collection("presentations").doc("deck_draft_1").set({
    ...validDeckPayload(ALICE_UID, past),
    status: "DRAFT",
  }));
  await assertSucceeds(aliceDb.collection("presentation_drafts").doc(ALICE_UID).update({
    activeDraftDeckId: "deck_draft_1",
    generationStage: "PHOTOS",
    completedSlides: 1,
    updatedAt: new Date(Date.now() - 2000),
  }));
  await assertSucceeds(aliceDb.collection("presentations").doc("deck_draft_1").update({
    status: "GENERATED",
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Alice cleans up her draft
  await assertSucceeds(aliceDb.collection("presentation_drafts").doc(ALICE_UID).delete());
});

test("Presentation Sessions (Resume Metadata): owner creates/updates/deletes; cross-user & invalid index denied", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const past = new Date(Date.now() - 5000);

  const sessionPayload = {
    userId: ALICE_UID,
    deckId: "deck_alice_edit_1",
    topic: "Renewable Energy Microgrids",
    studentName: "Aarav Sharma",
    rollNumber: "CS-2026-042",
    course: "B.Tech CSE",
    institution: "NIT Delhi",
    themeId: "EMERALD_EDITORIAL",
    photoStyle: "DSLR_PHOTOJOURNALISM",
    slideCount: 6,
    lastSlideIndex: 2,
    editingNote: "Editing Slide 3",
    createdAt: past,
    updatedAt: past,
  };

  // Unauthenticated denied
  await assertFails(unauthDb.collection("presentation_sessions").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("presentation_sessions").doc(ALICE_UID).set(sessionPayload));

  // Alice creates & gets her resume session metadata
  await assertSucceeds(aliceDb.collection("presentation_sessions").doc(ALICE_UID).set(sessionPayload));
  await assertSucceeds(aliceDb.collection("presentation_sessions").doc(ALICE_UID).get());

  // Unfiltered list denied
  await assertFails(aliceDb.collection("presentation_sessions").get());

  // Cross-user access denied
  await assertFails(bobDb.collection("presentation_sessions").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("presentation_sessions").doc(ALICE_UID).update({
    lastSlideIndex: 4,
    updatedAt: new Date(Date.now() - 1000),
  }));
  await assertFails(bobDb.collection("presentation_sessions").doc(ALICE_UID).delete());

  // Out-of-bounds slide index or createdAt tamper rejected
  await assertFails(aliceDb.collection("presentation_sessions").doc(ALICE_UID).update({
    lastSlideIndex: 25,
    updatedAt: new Date(Date.now() - 1000),
  }));
  await assertFails(aliceDb.collection("presentation_sessions").doc(ALICE_UID).update({
    createdAt: new Date(Date.now() - 1000),
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Valid partial update succeeds
  await assertSucceeds(aliceDb.collection("presentation_sessions").doc(ALICE_UID).update({
    lastSlideIndex: 4,
    editingNote: "Auto-Refined Slide 5",
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Alice clears resume bookmark
  await assertSucceeds(aliceDb.collection("presentation_sessions").doc(ALICE_UID).delete());
});

test("Online Study Sessions & Doubts: mentor creates/updates/ends live class; student reads & posts doubts; cross-user tampering denied", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const mentorDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const studentDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const ownerDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const past = new Date(Date.now() - 5000);

  const sessionPayload = {
    instructorUid: ALICE_UID,
    instructorName: "Ayush Mentor",
    title: "Live Bootcamp: Zero-Trust Security + Kotlin + PPT Mastery",
    track: "ALL_IN_ONE",
    liveStatus: "LIVE",
    blackboardNotes: "Today we cover Firestore rules, JWT hardening & 16:9 slide balance.",
    codeSnippet: "allow update: if isSignedIn() && existing().instructorUid == request.auth.uid;",
    meetingLink: "https://meet.google.com/abc-defg-hij",
    pptTopicHint: "Zero-Trust Cloud Security Architecture",
    createdAt: past,
    updatedAt: past,
  };

  // Unauthenticated denied
  await assertFails(unauthDb.collection("study_sessions").get());
  await assertFails(unauthDb.collection("study_sessions").doc("cls_live_1").set(sessionPayload));

  // Mentor creates live class
  await assertSucceeds(mentorDb.collection("study_sessions").doc("cls_live_1").set(sessionPayload));

  // Student can read & list live classes, but cannot tamper with mentor's class
  await assertSucceeds(studentDb.collection("study_sessions").get());
  await assertSucceeds(studentDb.collection("study_sessions").doc("cls_live_1").get());
  await assertFails(studentDb.collection("study_sessions").doc("cls_live_1").update({
    blackboardNotes: "Hijacked notes",
    updatedAt: new Date(Date.now() - 1000),
  }));
  await assertFails(studentDb.collection("study_sessions").doc("cls_live_1").delete());

  // Mentor updates live blackboard, camera/mic, whiteboard, slide stage & ends class
  await assertSucceeds(mentorDb.collection("study_sessions").doc("cls_live_1").update({
    blackboardNotes: "Updated: Always check email_verified in Owner rules!",
    inAppRoomEnabled: true,
    cameraLive: true,
    micLive: true,
    liveStageMode: "WHITEBOARD",
    liveTranscriptLine: "Dhyan se dekho ye zero-trust rule hai.",
    whiteboardJson: "[{\"c\":\"CYAN\",\"pts\":[[0.1,0.2],[0.8,0.5]]}]",
    liveSlidePayloadJson: "{\"title\":\"Intro Slide\",\"slideIndex\":0,\"slideCount\":6,\"bullets\":[\"Point A\"]}",
    liveStatus: "ARCHIVED",
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Mentor attaches post-class AI Recap PPT beside the session cleanly
  await assertSucceeds(mentorDb.collection("study_sessions").doc("cls_live_1").update({
    recapDeckId: "deck_recap_cls_1",
    recapJoinCode: "CLS915",
    recapDeckTitle: "Zero-Trust Security Bootcamp Recap",
    recapSlideCount: 6,
    updatedAt: new Date(Date.now() - 950),
  }));

  // Invalid recapJoinCode or student tampering with recap link is rejected
  await assertFails(mentorDb.collection("study_sessions").doc("cls_live_1").update({
    recapJoinCode: "bad!",
    updatedAt: new Date(Date.now() - 940),
  }));
  await assertFails(studentDb.collection("study_sessions").doc("cls_live_1").update({
    recapDeckId: "hijack_deck",
    recapJoinCode: "HACK99",
    updatedAt: new Date(Date.now() - 930),
  }));

  // Invalid liveStageMode is rejected
  await assertFails(mentorDb.collection("study_sessions").doc("cls_live_1").update({
    liveStageMode: "HACK_MODE",
    updatedAt: new Date(Date.now() - 900),
  }));

  // V15 Themes accepted on presentations
  await assertSucceeds(mentorDb.collection("presentations").doc("deck_v15_theme_ok").set({
    userId: ALICE_UID,
    topic: "V15 Titanium Deck",
    studentName: "Alice Mentor",
    rollNumber: "CS-15",
    themeId: "TITANIUM_V15",
    photoStyle: "DSLR_PHOTOJOURNALISM",
    status: "GENERATED",
    slideCount: 1,
    slides: [{ slideNumber: 1, title: "Intro", bullets: ["Point 1"] }],
    createdAt: past,
    updatedAt: past,
  }));
  await assertSucceeds(mentorDb.collection("presentations").doc("deck_v15_pulse_ok").set({
    userId: ALICE_UID,
    topic: "V15 Quantum Pulse Deck",
    studentName: "Alice Mentor",
    rollNumber: "CS-16",
    themeId: "QUANTUM_PULSE_V15",
    photoStyle: "CINEMATIC_STUDIO",
    status: "GENERATED",
    slideCount: 1,
    slides: [{ slideNumber: 1, title: "Intro", bullets: ["Point 1"] }],
    createdAt: past,
    updatedAt: past,
  }));

  // Participant presence & hand-raise subcollection tests
  const studentParticipant = {
    sessionId: "cls_live_1",
    uid: BOB_UID,
    displayName: "Bob Student",
    roleLabel: "STUDENT",
    handRaised: false,
    micActive: false,
    cameraActive: false,
    joinedAt: past,
    lastSeenAt: past,
  };
  await assertSucceeds(
    studentDb.collection("study_sessions").doc("cls_live_1").collection("participants").doc(BOB_UID).set(studentParticipant)
  );
  // Student cannot spoof another user's participant doc
  await assertFails(
    studentDb.collection("study_sessions").doc("cls_live_1").collection("participants").doc(ALICE_UID).set({
      ...studentParticipant,
      uid: ALICE_UID,
    })
  );
  // Student can raise hand on own participant doc
  await assertSucceeds(
    studentDb.collection("study_sessions").doc("cls_live_1").collection("participants").doc(BOB_UID).update({
      handRaised: true,
      lastSeenAt: new Date(Date.now() - 700),
    })
  );
  // Instructor can lower student's raised hand
  await assertSucceeds(
    mentorDb.collection("study_sessions").doc("cls_live_1").collection("participants").doc(BOB_UID).update({
      handRaised: false,
      lastSeenAt: new Date(Date.now() - 600),
    })
  );

  // Student posts a live doubt
  const doubtPayload = {
    sessionId: "cls_live_1",
    sessionInstructorUid: ALICE_UID,
    studentUid: BOB_UID,
    studentName: "Bob Student",
    question: "How does ServerTimestampBehavior.ESTIMATE prevent null crashes?",
    instructorReply: "",
    resolved: false,
    createdAt: past,
    updatedAt: past,
  };
  await assertSucceeds(
    studentDb.collection("study_sessions").doc("cls_live_1").collection("doubts").doc("dbt_1").set(doubtPayload)
  );
  await assertSucceeds(
    mentorDb.collection("study_sessions").doc("cls_live_1").collection("doubts").get()
  );

  // Student cannot mark their own doubt as resolved or impersonate instructor reply
  await assertFails(
    studentDb.collection("study_sessions").doc("cls_live_1").collection("doubts").doc("dbt_1").update({
      instructorReply: "Fake self reply",
      resolved: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Instructor answers & resolves the doubt
  await assertSucceeds(
    mentorDb.collection("study_sessions").doc("cls_live_1").collection("doubts").doc("dbt_1").update({
      instructorReply: "ESTIMATE returns an immediate local estimate while pending server commit.",
      resolved: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Owner can clean up any session
  await assertSucceeds(ownerDb.collection("study_sessions").doc("cls_live_1").delete());
});

test("Feedback & Support Tickets: user submits ticket & sees own only; Owner/Moderator replies & resolves; cross-user & status spoof denied", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const ownerDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const past = new Date(Date.now() - 5000);

  const ticketPayload = {
    userId: ALICE_UID,
    userName: "Aarav Sharma",
    userEmail: "alice@example.com",
    category: "BUG_REPORT",
    priority: "HIGH",
    status: "OPEN",
    rating: 5,
    subject: "PPTX export chart alignment feedback",
    message: "Loving AYZENIX! Would love even faster PPTX downloads on older devices.",
    deviceSummary: "Android 14 • App 1.0",
    adminReply: "",
    repliedBy: "",
    createdAt: past,
    updatedAt: past,
  };

  // Unauthenticated denied
  await assertFails(unauthDb.collection("support_tickets").doc("tkt_1").set(ticketPayload));
  await assertFails(unauthDb.collection("support_tickets").get());

  // User cannot forge status RESOLVED or invalid rating on creation
  await assertFails(aliceDb.collection("support_tickets").doc("tkt_bad_status").set({
    ...ticketPayload,
    status: "RESOLVED",
  }));
  await assertFails(aliceDb.collection("support_tickets").doc("tkt_bad_rating").set({
    ...ticketPayload,
    rating: 9,
  }));

  // Alice submits valid support ticket & queries own tickets
  await assertSucceeds(aliceDb.collection("support_tickets").doc("tkt_1").set(ticketPayload));
  await assertSucceeds(aliceDb.collection("support_tickets").where("userId", "==", ALICE_UID).get());

  // Unfiltered list or reading Alice's ticket by Bob is denied
  await assertFails(bobDb.collection("support_tickets").get());
  await assertFails(bobDb.collection("support_tickets").doc("tkt_1").get());
  await assertFails(bobDb.collection("support_tickets").doc("tkt_1").delete());

  // Alice cannot self-approve/self-reply with status RESOLVED
  await assertFails(aliceDb.collection("support_tickets").doc("tkt_1").update({
    status: "RESOLVED",
    adminReply: "Self resolved",
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Owner lists all tickets, posts reply, and marks ticket RESOLVED
  await assertSucceeds(ownerDb.collection("support_tickets").get());
  await assertSucceeds(ownerDb.collection("support_tickets").doc("tkt_1").update({
    status: "RESOLVED",
    adminReply: "Thanks Aarav! Optimized PPTX zip buffering & live export progress dialog added.",
    repliedBy: "AYZENIX Owner",
    updatedAt: new Date(Date.now() - 500),
  }));

  // Once RESOLVED, Alice cannot mutate ticket fields
  await assertFails(aliceDb.collection("support_tickets").doc("tkt_1").update({
    subject: "Changed after close",
    updatedAt: new Date(Date.now() - 200),
  }));

  // Alice or Owner can delete the ticket
  await assertSucceeds(aliceDb.collection("support_tickets").doc("tkt_1").delete());
});

test("Owner-only Support Social Links (Instagram, WhatsApp, Facebook) & Presentation Layout Template validation", async () => {
  const ownerDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const halfAdminUid = "half_admin_social_uid";
  const halfAdminDb = testEnv.authenticatedContext(halfAdminUid, { email: "half_social@example.com", email_verified: true }).firestore();
  const newStudentDb = testEnv.authenticatedContext("brand_new_student_uid", { email: "newbie@example.com", email_verified: true }).firestore();
  const past = new Date(Date.now() - 5000);

  // Appoint Half-Admin
  await assertSucceeds(ownerDb.collection("admins").doc(halfAdminUid).set({
    email: "half_social@example.com",
    role: "HALF_ADMIN",
    grantedBy: ADMIN_UID,
    createdAt: past,
  }));

  const globalWithSocial = {
    institutionName: "AYZENIX Academy",
    defaultDepartment: "AI & Cybersecurity",
    defaultThemeId: "AYZENIX_CYBER",
    defaultSlideCount: 6,
    photoRealismStyle: "DSLR_PHOTOJOURNALISM",
    footerWatermark: "AYZENIX Official",
    publicTemplatesEnabled: true,
    supportInstagramUrl: "https://instagram.com/ayzenix.official",
    supportWhatsAppUrl: "https://wa.me/917631452816",
    supportFacebookUrl: "https://facebook.com/ayzenix.official",
    updatedBy: ADMIN_UID,
    updatedAt: past,
  };

  // Non-owners (students & even Half-Admin) CANNOT set/change Owner support social links
  await assertFails(newStudentDb.collection("admin_settings").doc("global").set({
    ...globalWithSocial,
    updatedBy: "brand_new_student_uid",
  }));
  await assertFails(halfAdminDb.collection("admin_settings").doc("global").set({
    ...globalWithSocial,
    updatedBy: halfAdminUid,
  }));

  // Owner saves initial social links
  await assertSucceeds(ownerDb.collection("admin_settings").doc("global").set(globalWithSocial));

  // Brand-new signed-in account can read them immediately
  const snap = await assertSucceeds(newStudentDb.collection("admin_settings").doc("global").get());
  if (snap.data().supportInstagramUrl !== "https://instagram.com/ayzenix.official") {
    throw new Error("Expected new student to read Owner supportInstagramUrl");
  }

  // Half-Admin & student cannot tamper with existing links via update
  await assertFails(halfAdminDb.collection("admin_settings").doc("global").update({
    supportWhatsAppUrl: "https://wa.me/910000000000",
    updatedBy: halfAdminUid,
    updatedAt: new Date(Date.now() - 1000),
  }));
  await assertFails(newStudentDb.collection("admin_settings").doc("global").update({
    supportInstagramUrl: "https://instagram.com/hijacked",
    updatedBy: "brand_new_student_uid",
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Owner updates Instagram/WhatsApp/Facebook links anytime
  await assertSucceeds(ownerDb.collection("admin_settings").doc("global").update({
    supportInstagramUrl: "https://instagram.com/ayush.cyber.lab",
    supportWhatsAppUrl: "https://wa.me/919988776655",
    supportFacebookUrl: "https://facebook.com/ayush.cyber.lab",
    updatedBy: ADMIN_UID,
    updatedAt: new Date(Date.now() - 500),
  }));

  // Student saves presentation with explicit chosen layoutTemplateId, invalid layoutTemplateId fails
  await assertSucceeds(newStudentDb.collection("presentations").doc("deck_tmpl_ok").set({
    ...validDeckPayload("brand_new_student_uid", past),
    layoutTemplateId: "DATA_METRICS_FOCUS",
  }));
  await assertFails(newStudentDb.collection("presentations").doc("deck_tmpl_bad").set({
    ...validDeckPayload("brand_new_student_uid", past),
    layoutTemplateId: "INVALID_TEMPLATE_XYZ",
  }));
});

test("Digital Identity Card Numbers: invite issuance, transfer on claim, Owner/Half-Admin assignment, and tamper rejection", async () => {
  const ownerDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const past = new Date(Date.now() - 5000);

  // Owner invites Alice with pre-assigned ID Card Number AYZ-ADM-0007
  await assertSucceeds(ownerDb.collection("admin_invites").doc("inv_id_alice").set({
    email: "alice@example.com",
    displayName: "Alice Admin",
    role: "HALF_ADMIN",
    idCardNumber: "AYZ-ADM-0007",
    grantedBy: ADMIN_UID,
    createdAt: past,
  }));

  // Alice CANNOT tamper with idCardNumber while claiming her invite
  await assertFails(aliceDb.collection("admins").doc(ALICE_UID).set({
    email: "alice@example.com",
    displayName: "Alice Admin",
    role: "HALF_ADMIN",
    idCardNumber: "AYZ-HCK-0001",
    inviteId: "inv_id_alice",
    grantedBy: ADMIN_UID,
    createdAt: past,
  }));

  // Alice claims invite with the exact issued idCardNumber
  await assertSucceeds(aliceDb.collection("admins").doc(ALICE_UID).set({
    email: "alice@example.com",
    displayName: "Alice Admin",
    role: "HALF_ADMIN",
    idCardNumber: "AYZ-ADM-0007",
    inviteId: "inv_id_alice",
    grantedBy: ADMIN_UID,
    createdAt: past,
  }));

  // Alice (Half-Admin) appoints Bob as SUB_ADMIN with ID Card Number AYZ-SUB-1024
  await assertSucceeds(aliceDb.collection("admins").doc(BOB_UID).set({
    email: "bob@example.com",
    displayName: "Bob Sub-Admin",
    role: "SUB_ADMIN",
    idCardNumber: "AYZ-SUB-1024",
    grantedBy: ALICE_UID,
    createdAt: past,
  }));

  // Bob CANNOT edit his own ID Card Number or escalate role
  await assertFails(bobDb.collection("admins").doc(BOB_UID).update({
    idCardNumber: "AYZ-HCK-0001",
  }));

  // Alice CANNOT edit her own HALF_ADMIN ID Card Number (Owner only for HALF_ADMIN)
  await assertFails(aliceDb.collection("admins").doc(ALICE_UID).update({
    idCardNumber: "AYZ-ADM-9999",
  }));

  // Alice (Half-Admin) CAN update subordinate Bob's ID Card Number, Owner CAN update Alice's ID Card Number
  await assertSucceeds(aliceDb.collection("admins").doc(BOB_UID).update({
    idCardNumber: "AYZ-SUB-2048",
  }));
  await assertSucceeds(ownerDb.collection("admins").doc(ALICE_UID).update({
    idCardNumber: "AYZ-ADM-0001",
  }));

  // Student saves PresenterProfile with idCardNumber cleanly
  const studentUid = "student_id_card_uid";
  const studentDb = testEnv.authenticatedContext(studentUid, { email: "stu@example.com", email_verified: true }).firestore();
  await assertSucceeds(studentDb.collection("users").doc(studentUid).set({
    userId: studentUid,
    studentName: "Rohan Verma",
    rollNumber: "CS-101",
    preferredThemeId: "AYZENIX_CYBER",
    idCardNumber: "AYZ-STU-4512",
    createdAt: past,
    updatedAt: past,
  }));
});

test("Wireless App Update Release Center: Owner publishes OTA update notice cleanly; non-https URLs & non-owners rejected", async () => {
  const ownerDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const halfAdminUid = "half_admin_ota_uid";
  const halfAdminDb = testEnv.authenticatedContext(halfAdminUid, { email: "half_ota@example.com", email_verified: true }).firestore();
  const studentDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(ownerDb.collection("admins").doc(halfAdminUid).set({
    email: "half_ota@example.com",
    role: "HALF_ADMIN",
    grantedBy: ADMIN_UID,
    createdAt: past,
  }));

  // Non-HTTPS URL rejected even for Owner
  await assertFails(ownerDb.collection("admin_settings").doc("global").set({
    institutionName: "AYZENIX Institute",
    defaultThemeId: "AYZENIX_CYBER",
    defaultSlideCount: 6,
    photoRealismStyle: "DSLR_PHOTOJOURNALISM",
    publicTemplatesEnabled: true,
    latestVersionCode: 7,
    latestVersionName: "5.2.0",
    updateApkUrl: "http://insecure.example.com/ayzenix.apk",
    updateChangelog: "Wireless update test",
    forceUpdate: false,
    updatedBy: ADMIN_UID,
    updatedAt: past,
  }));

  // Owner publishes valid HTTPS OTA release info
  await assertSucceeds(ownerDb.collection("admin_settings").doc("global").set({
    institutionName: "AYZENIX Institute",
    defaultThemeId: "AYZENIX_CYBER",
    defaultSlideCount: 6,
    photoRealismStyle: "DSLR_PHOTOJOURNALISM",
    publicTemplatesEnabled: true,
    latestVersionCode: 7,
    latestVersionName: "5.2.0",
    updateApkUrl: "https://github.com/ayush/ayzenix/releases/download/v5.2.0/ayzenix.apk",
    updateChangelog: "Added Wireless OTA Update Center & Hacker Terminal upgrades.",
    forceUpdate: false,
    updatedBy: ADMIN_UID,
    updatedAt: past,
  }));

  // Signed-in users can read the latest release notice
  const snap = await assertSucceeds(studentDb.collection("admin_settings").doc("global").get());
  if (snap.data().latestVersionCode !== 7 || snap.data().latestVersionName !== "5.2.0") {
    throw new Error("Expected student to read Owner-published OTA release version");
  }

  // Half-Admin & student CANNOT hijack updateApkUrl
  await assertFails(halfAdminDb.collection("admin_settings").doc("global").update({
    updateApkUrl: "https://evil.example.com/fake.apk",
    updatedBy: halfAdminUid,
    updatedAt: new Date(Date.now() - 1000),
  }));
  await assertFails(studentDb.collection("admin_settings").doc("global").update({
    latestVersionCode: 999,
    updatedBy: ALICE_UID,
    updatedAt: new Date(Date.now() - 1000),
  }));
});

test("Security Hardening: unverified admin token denied; dangerous URL schemes blocked on social links and study meetingLink", async () => {
  const ownerDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const unverifiedStaffUid = "unverified_staff_uid";
  const unverifiedStaffDb = testEnv.authenticatedContext(unverifiedStaffUid, { email: "staff@example.com", email_verified: false }).firestore();
  const past = new Date(Date.now() - 5000);

  // Appoint staff UID
  await assertSucceeds(ownerDb.collection("admins").doc(unverifiedStaffUid).set({
    email: "staff@example.com",
    role: "HALF_ADMIN",
    grantedBy: ADMIN_UID,
    createdAt: past,
  }));

  // Unverified email_verified=false cannot exercise admin privileges on other users' decks or templates
  await assertFails(unverifiedStaffDb.collection("presentations").get());
  await assertFails(unverifiedStaffDb.collection("curated_templates").doc("tmpl_unverified").set({
    title: "Spoof Template",
    category: "Tech",
    suggestedSlideCount: 6,
    recommendedThemeId: "AYZENIX_CYBER",
    createdBy: unverifiedStaffUid,
    createdAt: past,
    updatedAt: past,
  }));

  // Owner cannot save javascript:/http:/intent: links in support social URLs
  await assertFails(ownerDb.collection("admin_settings").doc("global").set({
    institutionName: "AYZENIX Institute",
    defaultThemeId: "AYZENIX_CYBER",
    defaultSlideCount: 6,
    photoRealismStyle: "DSLR_PHOTOJOURNALISM",
    publicTemplatesEnabled: true,
    supportInstagramUrl: "javascript:alert(1)",
    updatedBy: ADMIN_UID,
    updatedAt: past,
  }));
  await assertFails(ownerDb.collection("admin_settings").doc("global").set({
    institutionName: "AYZENIX Institute",
    defaultThemeId: "AYZENIX_CYBER",
    defaultSlideCount: 6,
    photoRealismStyle: "DSLR_PHOTOJOURNALISM",
    publicTemplatesEnabled: true,
    supportFacebookUrl: "http://insecure.example.com/fb",
    updatedBy: ADMIN_UID,
    updatedAt: past,
  }));

  // Study session rejects http:// and javascript: meeting links while allowing https://
  await assertFails(aliceDb.collection("study_sessions").doc("cls_bad_link").set({
    instructorUid: ALICE_UID,
    instructorName: "Alice Mentor",
    title: "Insecure Link Test",
    track: "CODING",
    liveStatus: "LIVE",
    meetingLink: "http://insecure.example.com/room",
    createdAt: past,
    updatedAt: past,
  }));
  await assertFails(aliceDb.collection("study_sessions").doc("cls_js_link").set({
    instructorUid: ALICE_UID,
    instructorName: "Alice Mentor",
    title: "JS Link Test",
    track: "CODING",
    liveStatus: "LIVE",
    meetingLink: "javascript:alert(1)",
    createdAt: past,
    updatedAt: past,
  }));
  await assertSucceeds(aliceDb.collection("study_sessions").doc("cls_https_ok").set({
    instructorUid: ALICE_UID,
    instructorName: "Alice Mentor",
    title: "Secure Class",
    track: "CYBERSECURITY",
    liveStatus: "LIVE",
    meetingLink: "https://meet.google.com/xyz-uvwx-rst",
    createdAt: past,
    updatedAt: past,
  }));
});

test("Admin Console Parity: Owner lists/edits/deletes students, cleans FCM devices, and saves v30 themes & BYOK settings; student isolation preserved", async () => {
  const ownerDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const past = new Date(Date.now() - 5000);

  // Alice creates her own profile and FCM registration
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set({
    userId: ALICE_UID,
    studentName: "Alice Student",
    rollNumber: "CS-10",
    course: "B.Tech",
    institution: "NIT",
    preferredThemeId: "HYPERNOVA_V30",
    idCardNumber: "AYZ-STU-1010",
    createdAt: past,
    updatedAt: past,
  }));
  await assertSucceeds(aliceDb.collection("fcm_devices").doc(ALICE_UID).set({
    userId: ALICE_UID,
    fcmToken: "fcm_token_alice_0987654321",
    email: "alice@example.com",
    displayName: "Alice Student",
    topicSubscribed: true,
    platform: "android",
    appVersion: "1.0",
    updatedAt: past,
  }));

  // Regular user still cannot list users or inspect Bob/Alice cross-profiles
  await assertFails(bobDb.collection("users").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("fcm_devices").doc(ALICE_UID).delete());

  // Owner CAN list all students, edit student details, list & delete stale FCM devices, and save white-label BYOK settings
  await assertSucceeds(ownerDb.collection("users").get());
  await assertSucceeds(ownerDb.collection("users").doc(ALICE_UID).update({
    studentName: "Alice Updated",
    rollNumber: "CS-10-HONS",
    updatedAt: new Date(Date.now() - 1000),
  }));
  await assertSucceeds(ownerDb.collection("admin_settings").doc("global").set({
    brandName: "AYZENIX",
    brandTagline: "HyperNova Sovereign v30",
    customApiKey: "",
    customSupportPhone: "917631452816",
    institutionName: "AYZENIX Institute",
    defaultThemeId: "CHROME_NOIR_V30",
    defaultSlideCount: 6,
    photoRealismStyle: "DSLR_PHOTOJOURNALISM",
    publicTemplatesEnabled: true,
    updatedBy: ADMIN_UID,
    updatedAt: past,
  }));
  await assertSucceeds(ownerDb.collection("fcm_devices").doc(ALICE_UID).delete());
  await assertSucceeds(ownerDb.collection("users").doc(ALICE_UID).delete());
});

test("AI Admin Sentinel User Activity Logs: self-create enforced, cross-user isolated, admin review allowed, tamper denied", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const modUid = "mod_sentinel_uid";
  const modDb = testEnv.authenticatedContext(modUid, { email: "mod@example.com", email_verified: true }).firestore();
  const ownerDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(ownerDb.collection("admins").doc(modUid).set({
    email: "mod@example.com",
    role: "MODERATOR",
    grantedBy: ADMIN_UID,
    createdAt: past,
  }));

  const aliceLog = {
    userId: ALICE_UID,
    userName: "Alice Student",
    userEmail: "alice@example.com",
    category: "DECK_CREATE",
    severity: "INFO",
    actionTitle: "Generated AI Deck",
    detail: "Created 6-slide presentation on Quantum Computing.",
    targetId: "deck_q1",
    reviewedByAdmin: false,
    createdAt: past,
    updatedAt: past,
  };

  // Unauthenticated denied
  await assertFails(unauthDb.collection("user_activity_logs").get());
  await assertFails(unauthDb.collection("user_activity_logs").doc("log_unauth").set(aliceLog));

  // User cannot forge reviewedByAdmin=true or spoof another user's UID
  await assertFails(aliceDb.collection("user_activity_logs").doc("log_spoof_rev").set({
    ...aliceLog,
    reviewedByAdmin: true,
  }));
  await assertFails(bobDb.collection("user_activity_logs").doc("log_spoof_uid").set(aliceLog));

  // Alice creates valid activity log and reads her own filtered logs
  await assertSucceeds(aliceDb.collection("user_activity_logs").doc("log_alice_1").set(aliceLog));
  await assertSucceeds(aliceDb.collection("user_activity_logs").where("userId", "==", ALICE_UID).get());

  // Bob cannot list all logs or read/delete Alice's log
  await assertFails(bobDb.collection("user_activity_logs").get());
  await assertFails(bobDb.collection("user_activity_logs").doc("log_alice_1").get());
  await assertFails(bobDb.collection("user_activity_logs").doc("log_alice_1").delete());

  // Regular user cannot mark own log reviewedByAdmin or mutate after create
  await assertFails(aliceDb.collection("user_activity_logs").doc("log_alice_1").update({
    reviewedByAdmin: true,
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Moderator & Owner can list all logs and review/annotate Alice's activity log
  await assertSucceeds(modDb.collection("user_activity_logs").get());
  await assertSucceeds(modDb.collection("user_activity_logs").doc("log_alice_1").update({
    reviewedByAdmin: true,
    severity: "WATCH",
    adminResolutionNote: "Reviewed by AI Admin Sentinel",
    updatedAt: new Date(Date.now() - 500),
  }));

  // Moderator cannot delete log; Owner can delete log
  await assertFails(modDb.collection("user_activity_logs").doc("log_alice_1").delete());
  await assertSucceeds(ownerDb.collection("user_activity_logs").doc("log_alice_1").delete());
});

test("AURIX SSO Profile & Admin Settings: binds verified AURIX identity safely and blocks unsafe portal URLs", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const ownerDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const past = new Date(Date.now() - 5000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set({
    userId: ALICE_UID,
    studentName: "Alice Aurix",
    rollNumber: "AURIX-009",
    preferredThemeId: "CHROME_NOIR_V30",
    ssoProvider: "AURIX_SSO",
    aurixSsoId: "alice@aurix.id",
    aurixWorkspace: "AURIX Core",
    aurixAccountsBackup: "AURIX_V1\nalice%40aurix.id|Alice+Aurix|AURIX+Core|alice%40example.com|AURIX-009|0|1000",
    createdAt: past,
    updatedAt: past,
  }));

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).update({
    aurixAccountsBackup: "AURIX_V1\nalice%40aurix.id|Alice+Aurix|AURIX+Core||AURIX-009|0|2000",
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Reject oversized backup or cross-user tamper
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).update({
    aurixAccountsBackup: "x".repeat(4001),
    updatedAt: new Date(Date.now() - 1000),
  }));
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).update({
    ssoProvider: "FAKE_PROVIDER",
    updatedAt: new Date(Date.now() - 1000),
  }));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({
    aurixSsoId: "hijack@aurix.id",
    updatedAt: new Date(Date.now() - 1000),
  }));

  // Owner sets valid AURIX SSO settings; insecure http:// or non-owner rejected
  await assertFails(aliceDb.collection("admin_settings").doc("global").set({
    institutionName: "Hacked",
    defaultThemeId: "CHROME_NOIR_V30",
    defaultSlideCount: 6,
    photoRealismStyle: "DSLR_PHOTOJOURNALISM",
    publicTemplatesEnabled: true,
    aurixSsoEnabled: true,
    aurixSsoPortalUrl: "https://sso.aurix.id/auth",
    updatedBy: ALICE_UID,
    updatedAt: past,
  }));
  await assertFails(ownerDb.collection("admin_settings").doc("global").set({
    institutionName: "AURIX Lab",
    defaultThemeId: "CHROME_NOIR_V30",
    defaultSlideCount: 6,
    photoRealismStyle: "DSLR_PHOTOJOURNALISM",
    publicTemplatesEnabled: true,
    aurixSsoEnabled: true,
    aurixSsoDomain: "aurix.id",
    aurixSsoPortalUrl: "http://insecure.aurix.id/sso",
    updatedBy: ADMIN_UID,
    updatedAt: past,
  }));
  await assertSucceeds(ownerDb.collection("admin_settings").doc("global").set({
    institutionName: "AURIX Lab",
    defaultThemeId: "CHROME_NOIR_V30",
    defaultSlideCount: 6,
    photoRealismStyle: "DSLR_PHOTOJOURNALISM",
    publicTemplatesEnabled: true,
    aurixSsoEnabled: true,
    aurixSsoDomain: "aurix.id",
    aurixSsoPortalUrl: "https://sso.aurix.id/authorize",
    updatedBy: ADMIN_UID,
    updatedAt: past,
  }));
});

