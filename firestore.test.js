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

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validSettingsPayload(uid, created, updated) {
  return {
    userId: uid,
    designStyle: "MATERIAL_3",
    themeMode: "DARK",
    dynamicColors: true,
    customAccentHex: "#FF3B5C",
    glassTransparency: 0.28,
    glassBlurDp: 18.0,
    cardCornerRadiusDp: 20,
    animationsEnabled: true,
    visualDensity: "STANDARD",
    navMode: "AUTO",
    autoAdaptDevice: true,
    forceDeviceLayout: "AUTO",
    foldableSupport: true,
    tabletColumns: 3,
    homeColumns: 0,
    homeThumbnailSize: "STANDARD",
    homeShowChannel: true,
    homeShowViews: true,
    homeShowDate: true,
    homeShowDuration: true,
    homeMiniPreview: true,
    preferredQualityWifi: "1080P",
    preferredQualityCellular: "720P",
    audioQualityMode: "STUDIO",
    audioVolumePercent: 100,
    autoplayEnabled: true,
    defaultSpeed: 1.0,
    captionsEnabled: false,
    captionSize: "MEDIUM",
    preferredLanguage: "es",
    preferredRegion: "ES",
    backgroundPlayPip: true,
    doubleTapSeekSec: 10,
    controlsHideDelayMs: 3000,
    gesturesEnabled: true,
    cinemaModeDefault: false,
    autoRotatePlayer: true,
    shortsAutoplay: true,
    shortsCompactUi: false,
    shortsShowCreator: true,
    navShowLabels: true,
    thumbnailQuality: "HIGH",
    preloadEnabled: true,
    batterySaverMode: false,
    saveWatchHistory: true,
    saveSearchHistory: true,
    notifySubscriptions: true,
    notifyRecommendations: true,
    notifyReplies: true,
    createdAt: created,
    updatedAt: updated,
  };
}

function validLibraryPayload(uid, videoId, created, updated) {
  return {
    userId: uid,
    profileId: "default",
    videoId: videoId,
    title: "Real YouTube Video",
    channelId: "UC_x5XG1OV2P6uZZ5FSM9Ttw",
    channelTitle: "Google for Developers",
    thumbnailUrl: "https://i.ytimg.com/vi/" + videoId + "/hqdefault.jpg",
    durationText: "10:15",
    durationSeconds: 615,
    viewCountText: "120K views",
    publishedAtText: "2026-12-01",
    aspectRatio: 1.777,
    shortVideo: false,
    liveStream: false,
    watchLater: true,
    savedOffline: true,
    liked: false,
    watched: true,
    lastPositionSec: 42,
    createdAt: created,
    updatedAt: updated,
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

test("Unauthenticated user: denied all reads and writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("library").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("settings").doc("mod_config").set(
      validSettingsPayload(ALICE_UID, now, now)
    )
  );
});

test("Owner: user profile, viewing profiles, settings, library, playlists, subscriptions, search history succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      activeProfileName: "Principal",
      youtubeOAuthConnected: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("profiles").doc("default").set({
      userId: ALICE_UID,
      name: "Principal",
      avatarColorHex: "#FF3B5C",
      iconName: "person",
      kidsSafeMode: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("settings").doc("mod_config").set(
      validSettingsPayload(ALICE_UID, created, created)
    )
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("settings").doc("mod_config").update({
      designStyle: "LIQUID_GLASS",
      themeMode: "LIGHT",
      updatedAt: updated,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("library").doc("default_dQw4w9WgXcQ").set(
      validLibraryPayload(ALICE_UID, "dQw4w9WgXcQ", created, created)
    )
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("playlists").doc("pl_1").set({
      userId: ALICE_UID,
      title: "Favoritos",
      description: "Mis videos",
      videoIds: ["dQw4w9WgXcQ"],
      thumbnailUrl: "https://i.ytimg.com/vi/dQw4w9WgXcQ/hqdefault.jpg",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("subscriptions").doc("UC_x5XG1OV2P6uZZ5FSM9Ttw").set({
      userId: ALICE_UID,
      channelId: "UC_x5XG1OV2P6uZZ5FSM9Ttw",
      channelTitle: "Google for Developers",
      avatarUrl: "https://yt3.ggpht.com/avatar.jpg",
      subscriberCountText: "2.4M",
      notificationsEnabled: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("search_history").doc("sh_1").set({
      userId: ALICE_UID,
      query: "jetpack compose",
      filterType: "ALL",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("library").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("playlists").get());
});

test("Cross-user isolation & negative bounds: Bob cannot access Alice, future timestamps or invalid enums fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("settings").doc("mod_config").set(
      validSettingsPayload(ALICE_UID, created, created)
    )
  );

  // Bob denied reading or listing Alice's subcollections
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("settings").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("settings").doc("mod_config").update({
      designStyle: "FLUENT",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field / @DocumentId 'id' leak
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("playlists").doc("pl_bad").set({
      id: "pl_bad",
      userId: ALICE_UID,
      title: "Bad",
      description: "",
      videoIds: [],
      thumbnailUrl: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject tampered future timestamp
  const future = new Date(Date.now() + 60000);
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("search_history").doc("sh_future").set({
      userId: ALICE_UID,
      query: "future",
      filterType: "ALL",
      createdAt: future,
      updatedAt: future,
    })
  );

  // Reject invalid designStyle enum
  const badSettings = validSettingsPayload(ALICE_UID, created, created);
  badSettings.designStyle = "INVALID_THEME";
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("settings").doc("mod_bad").set(badSettings)
  );

  // Reject immutable createdAt modification
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("settings").doc("mod_config").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
