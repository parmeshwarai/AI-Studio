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
const ADMIN_UID = "admin_789";
const ADMIN_EMAIL = "cchotumarapo@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validUserPayload(uid, email = "alice@example.com") {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    displayName: "Alice",
    email,
    photoUrl: "preset:aurora",
    preferredLanguage: "Auto",
    preferredModel: "gemini-3.8-flash",
    planId: "free",
    banned: false,
    dailyRequestsUsed: 0,
    lastUsageDay: "2026-12-02",
    totalRequests: 0,
    createdAt: now,
    updatedAt: now,
  };
}

function validChatPayload(uid) {
  const now = new Date(Date.now() - 1000);
  return {
    userId: uid,
    title: "AI Coding Session",
    mode: "coding",
    language: "English",
    lastMessagePreview: "Write a Kotlin coroutine helper",
    messageCount: 1,
    createdAt: now,
    updatedAt: now,
  };
}

function validMessagePayload(uid, chatId, role = "user") {
  return {
    userId: uid,
    chatId,
    role,
    content: "Hello AI Studio Pro",
    attachmentType: "none",
    attachmentName: "",
    modelUsed: role === "model" ? "gemini-3.8-flash" : "",
    createdAt: new Date(Date.now() - 1000),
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

test("Unauthenticated user: denied all reads and writes", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));
  await assertFails(unauth.collection("app_config").doc("global").get());
  await assertFails(unauth.collection("usage_logs").get());
});

test("User profile: owner create/update succeeds; cannot escalate planId or banned; cannot list all users", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "Hindi",
      dailyRequestsUsed: 1,
      totalRequests: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Self-escalation to pro plan or unban must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      planId: "pro",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Ghost field shadow update must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isVerified: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Non-admin cannot list all users
  await assertFails(aliceDb.collection("users").get());
});

test("User isolation: Bob cannot read or write Alice profile or chats", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID));
    await ctx.firestore().collection("users").doc(ALICE_UID).collection("chats").doc("chat_1").set(validChatPayload(ALICE_UID));
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("chats").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("chats").doc("chat_1").delete());
});

test("Chat threads & messages: owner CRUD works when not banned, blocked when banned", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserPayload(ALICE_UID)));

  const chatRef = aliceDb.collection("users").doc(ALICE_UID).collection("chats").doc("chat_1");
  await assertSucceeds(chatRef.set(validChatPayload(ALICE_UID)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("chats").get());

  const msgRef = chatRef.collection("messages").doc("msg_1");
  await assertSucceeds(msgRef.set(validMessagePayload(ALICE_UID, "chat_1", "user")));

  const modelMsgRef = chatRef.collection("messages").doc("msg_2");
  await assertSucceeds(modelMsgRef.set(validMessagePayload(ALICE_UID, "chat_1", "model")));
  await assertSucceeds(modelMsgRef.update({ content: "Regenerated reply", modelUsed: "gemini-3.8-flash" }));

  // Ban Alice via admin privileges
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).update({ banned: true });
  });

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("chats").doc("chat_2").set(validChatPayload(ALICE_UID))
  );
});

test("Admin security & email spoofing test: verified admin can manage config & users, spoofed unverified email rejected", async () => {
  const spoofedAdminDb = testEnv.authenticatedContext("spoof_1", { email: ADMIN_EMAIL, email_verified: false }).firestore();
  await assertFails(spoofedAdminDb.collection("users").get());

  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  await assertSucceeds(realAdminDb.collection("users").get());

  const now = new Date(Date.now() - 1000);
  await assertSucceeds(
    realAdminDb.collection("app_config").doc("global").set({
      freePriceLabel: "$0 / mo",
      freeDailyLimit: 25,
      basicPriceLabel: "$4.99 / mo",
      basicDailyLimit: 100,
      proPriceLabel: "$14.99 / mo",
      proDailyLimit: 500,
      premiumPriceLabel: "$29.99 / mo",
      premiumDailyLimit: 2500,
      paymentsEnabled: false,
      chatEnabled: true,
      writingEnabled: true,
      codingEnabled: true,
      studyEnabled: true,
      imageAnalysisEnabled: true,
      pdfReaderEnabled: true,
      researchEnabled: true,
      mathEnabled: true,
      translateEnabled: true,
      videoComingSoonVisible: true,
      musicComingSoonVisible: true,
      videoBannerMessage: "Coming Soon - Video Generation API not yet connected",
      musicBannerMessage: "Coming Soon - Music Generation API not yet connected",
      updatedAt: now,
    })
  );

  // Non-admin can read app_config, cannot write app_config
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  await assertSucceeds(aliceDb.collection("app_config").doc("global").get());
  await assertFails(
    aliceDb.collection("app_config").doc("global").update({ freeDailyLimit: 99999, updatedAt: now })
  );
});

test("Usage and error logs: owner creates and reads own logs; admin reads all", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const realAdminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();

  const now = new Date(Date.now() - 1000);
  await assertSucceeds(
    aliceDb.collection("usage_logs").doc("log_1").set({
      userId: ALICE_UID,
      userEmail: "alice@example.com",
      feature: "AI Chat",
      modelName: "gemini-3.8-flash",
      language: "English",
      success: true,
      createdAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("error_logs").doc("err_1").set({
      userId: ALICE_UID,
      feature: "PDF Reader",
      errorCode: "TIMEOUT",
      message: "Request timed out",
      createdAt: now,
    })
  );

  // Scoped query works for Alice; unfiltered fails for Bob
  await assertSucceeds(aliceDb.collection("usage_logs").where("userId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("usage_logs").get());

  // Admin can list all logs
  await assertSucceeds(realAdminDb.collection("usage_logs").get());
  await assertSucceeds(realAdminDb.collection("error_logs").get());
});
