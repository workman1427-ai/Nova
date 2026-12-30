const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_001";
const BOB_UID = "bob_uid_002";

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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated users cannot read or write any NOVA collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);
  await assertFails(unauth.collection(`users/${ALICE_UID}/memories`).get());
  await assertFails(unauth.collection(`users/${ALICE_UID}/conversations`).get());
  await assertFails(unauth.collection(`users/${ALICE_UID}/tasks`).get());
  await assertFails(
    unauth.collection(`users/${ALICE_UID}/memories`).doc("mem_1").set({
      userId: ALICE_UID,
      category: "PREFERENCE",
      title: "Language",
      content: "Prefers Urdu and English",
      pinned: true,
      source: "USER",
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Cross-user isolation blocks Bob from reading or modifying Alice's data", async () => {
  const past = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().doc(`users/${ALICE_UID}/memories/mem_a`).set({
      userId: ALICE_UID,
      category: "PROFILE",
      title: "Role",
      content: "Android engineer",
      pinned: true,
      source: "USER",
      createdAt: past,
      updatedAt: past,
    });
  });

  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bob.doc(`users/${ALICE_UID}/memories/mem_a`).get());
  await assertFails(bob.collection(`users/${ALICE_UID}/memories`).get());
  await assertFails(
    bob.doc(`users/${ALICE_UID}/memories/mem_a`).update({
      title: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bob.doc(`users/${ALICE_UID}/memories/mem_a`).delete());
});

test("Conversations and messages follow Kotlin payload schemas and ownership", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/conversations/conv_001`).set({
      userId: ALICE_UID,
      title: "Morning Briefing",
      languageCode: "en",
      lastPreview: "Hello NOVA",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject ghost `id` field
  await assertFails(
    alice.doc(`users/${ALICE_UID}/conversations/conv_002`).set({
      id: "conv_002",
      userId: ALICE_UID,
      title: "Bad payload",
      languageCode: "en",
      lastPreview: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid message create
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/conversations/conv_001/messages/msg_001`).set({
      userId: ALICE_UID,
      role: "USER",
      text: "Assalam o Alaikum NOVA, plan my day.",
      emotion: "SMILING",
      languageCode: "ur",
      createdAt: created,
    })
  );

  // Messages are immutable (cannot update)
  await assertFails(
    alice.doc(`users/${ALICE_UID}/conversations/conv_001/messages/msg_001`).update({
      text: "Tampered message",
    })
  );

  // Partial conversation update allowed (preserving createdAt)
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/conversations/conv_001`).update({
      lastPreview: "Here is your plan",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject createdAt mutation
  await assertFails(
    alice.doc(`users/${ALICE_UID}/conversations/conv_001`).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // List subcollection works even on empty or populated
  await assertSucceeds(alice.collection(`users/${ALICE_UID}/conversations`).get());
  await assertSucceeds(alice.collection(`users/${ALICE_UID}/conversations/conv_001/messages`).get());
});

test("Memories validate enums, future timestamps, and partial updates", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 10000);

  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/memories/mem_1`).set({
      userId: ALICE_UID,
      category: "PROJECT",
      title: "NOVA Architecture",
      content: "Obsidian dark theme with emerald and violet accents.",
      pinned: false,
      source: "CHAT",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject future timestamp
  await assertFails(
    alice.doc(`users/${ALICE_UID}/memories/mem_future`).set({
      userId: ALICE_UID,
      category: "KNOWLEDGE",
      title: "Future",
      content: "Invalid timestamp",
      pinned: false,
      source: "USER",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Partial pin toggle succeeds
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/memories/mem_1`).update({
      pinned: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Invalid category rejected
  await assertFails(
    alice.doc(`users/${ALICE_UID}/memories/mem_1`).update({
      category: "INVALID_CAT",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Tasks, StudioProjects, Tools, AuditLogs, and Self-Dev Proposals enforce invariants", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 10000);

  // Task create & step progress update
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/tasks/task_1`).set({
      userId: ALICE_UID,
      title: "Create AI YouTube Video",
      goal: "Produce a short video on AI agents",
      agentRole: "Creative Producer",
      status: "AWAITING_APPROVAL",
      steps: ["Research topic", "Generate script", "Export subtitles"],
      completedSteps: 1,
      requiresApproval: true,
      outputSummary: "Draft ready for review.",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/tasks/task_1`).update({
      completedSteps: 2,
      status: "RUNNING",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Studio project create
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/studioProjects/proj_1`).set({
      userId: ALICE_UID,
      title: "Future of AI",
      prompt: "Make a 60s YouTube Short about AI",
      format: "SHORTS",
      resolution: "1080p",
      voiceStyle: "Natural Female (Warm)",
      script: "Welcome to the future of autonomous AI.",
      scenes: ["00:00 Opening neon city", "00:20 Holographic AI assistant"],
      subtitles: "1\n00:00:00,000 --> 00:00:04,000\nWelcome to the future.",
      musicCue: "Ambient synthwave pulse, 96 BPM",
      thumbnailPrompt: "Futuristic female AI portrait with glowing violet eyes",
      description: "A concise overview of autonomous AI.",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Tool connection
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/tools/tool_browser`).set({
      userId: ALICE_UID,
      toolKey: "browser_agent",
      displayName: "Universal Browser Agent",
      category: "Automation",
      enabled: true,
      statusLabel: "Active (Local WebView)",
      endpointNote: "Built-in sandboxed Android WebView",
      createdAt: past,
      updatedAt: past,
    })
  );

  // Audit log is create/read/delete only (immutable)
  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/auditLogs/log_1`).set({
      userId: ALICE_UID,
      category: "ANDROID_CONTROL",
      action: "Open Display Settings",
      outcome: "APPROVED",
      detail: "User confirmed intent launch",
      createdAt: past,
    })
  );
  await assertFails(
    alice.doc(`users/${ALICE_UID}/auditLogs/log_1`).update({
      outcome: "TAMPERED",
    })
  );

  // Self-dev proposal must start PENDING_REVIEW and locks once APPROVED/REJECTED
  await assertFails(
    alice.doc(`users/${ALICE_UID}/proposals/prop_bad`).set({
      userId: ALICE_UID,
      module: "VoiceEngine",
      title: "Skip Review",
      finding: "Attempted pre-approved",
      recommendation: "Should fail",
      riskLevel: "HIGH",
      status: "APPROVED",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/proposals/prop_1`).set({
      userId: ALICE_UID,
      module: "BrowserAgent",
      title: "Cache Summarized Pages",
      finding: "Repeated page summaries re-run model calls.",
      recommendation: "Store short hash-keyed summaries in user memory.",
      riskLevel: "LOW",
      status: "PENDING_REVIEW",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    alice.doc(`users/${ALICE_UID}/proposals/prop_1`).update({
      status: "APPROVED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Terminal state locking prevents reopening an approved proposal
  await assertFails(
    alice.doc(`users/${ALICE_UID}/proposals/prop_1`).update({
      status: "PENDING_REVIEW",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
