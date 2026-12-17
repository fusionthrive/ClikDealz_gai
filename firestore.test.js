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
const SUPER_ADMIN_UID = "super_admin_001";
const SUPER_ADMIN_EMAIL = "rizwanaqlife@gmail.com";
const ADMIN_UID = "admin_002";
const CONTENT_MGR_UID = "content_003";
const COUNTRY_MGR_UID = "country_004";
const MODERATOR_UID = "mod_005";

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

async function seedAdminRole(uid, email, role, assignedCountries = ["qa"]) {
  const superAdminDb = testEnv.authenticatedContext(SUPER_ADMIN_UID, {
    email: SUPER_ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 5000);
  await assertSucceeds(
    superAdminDb.collection("adminUsers").doc(uid).set({
      uid,
      email,
      displayName: role,
      role,
      active: true,
      assignedCountries,
      createdAt: now,
      updatedAt: now,
    })
  );
}

test("1. Unauthenticated users are completely blocked from reads and writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("offers").where("published", "==", true).get());
  await assertFails(unauthDb.collection("categories").where("active", "==", true).get());
  await assertFails(unauthDb.collection("countries").where("active", "==", true).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("adminUsers").doc(SUPER_ADMIN_UID).get());
  await assertFails(
    unauthDb.collection("analytics").doc("metrics_qa").set({
      countryId: "qa",
      totalViews: 1,
      totalClicks: 0,
      totalCouponCopies: 0,
      active: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    unauthDb.collection("shoppingLists").doc("list_1").set({
      userId: ALICE_UID,
      title: "Groceries",
      itemCount: 0,
      completedCount: 0,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("2. Customer profile: PII isolation, shadow-field & status-escalation protection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 5000);

  // Reject ghost field during registration
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      preferredLanguage: "en",
      preferredCountryId: "qa",
      preferredRegionId: "qa_doha",
      status: "ACTIVE",
      role: "SUPER_ADMIN",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject suspended status self-assignment on create
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      preferredLanguage: "en",
      preferredCountryId: "qa",
      preferredRegionId: "qa_doha",
      status: "SUSPENDED",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid customer registration
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      preferredLanguage: "en",
      preferredCountryId: "qa",
      preferredRegionId: "qa_doha",
      status: "ACTIVE",
      notifyNewOffers: true,
      notifyPromotions: true,
      notifyFlyers: true,
      notifyFavStores: true,
      notifyExpiring: true,
      notifyCoupons: true,
      notifyAnnouncements: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Partial preference update allowed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "ar",
      preferredRegionId: "qa_al_rayyan",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject status escalation & ghost field & unsafe photoUrl
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      status: "SUSPENDED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      photoUrl: "javascript:alert(1)",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user isolation & unfiltered list protection
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
  await assertSucceeds(bobDb.collection("users").where("userId", "==", BOB_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("3. Privilege escalation, unverified email spoofing & public admin-table protection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const now = new Date(Date.now() - 5000);

  // Customer cannot self-grant adminUsers
  await assertFails(
    aliceDb.collection("adminUsers").doc(ALICE_UID).set({
      uid: ALICE_UID,
      email: "alice@example.com",
      role: "SUPER_ADMIN",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Unverified spoof claim matching bootstrap admin email must fail
  const spoofDb = testEnv.authenticatedContext("spoof_uid", {
    email: SUPER_ADMIN_EMAIL,
    email_verified: false,
  }).firestore();
  await assertFails(
    spoofDb.collection("adminUsers").doc("spoof_uid").set({
      uid: "spoof_uid",
      email: SUPER_ADMIN_EMAIL,
      role: "SUPER_ADMIN",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Seed legitimate admin record for ADMIN_UID
  await seedAdminRole(ADMIN_UID, "admin@clikdealz.app", "ADMIN");

  // Customer cannot read ADMIN_UID's adminUsers doc or list all adminUsers or read roles doc
  await assertFails(aliceDb.collection("adminUsers").doc(ADMIN_UID).get());
  await assertFails(aliceDb.collection("adminUsers").get());
  await assertFails(aliceDb.collection("roles").doc("SUPER_ADMIN").get());
  await assertFails(aliceDb.collection("auditLogs").get());

  // Secondary ADMIN (not SUPER_ADMIN) cannot promote self or another user to SUPER_ADMIN
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, {
    email: "admin@clikdealz.app",
    email_verified: true,
  }).firestore();
  await assertFails(
    adminDb.collection("adminUsers").doc(ADMIN_UID).update({
      role: "SUPER_ADMIN",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    adminDb.collection("appSettings").doc("global").set({
      appName: "Hijacked",
      defaultCountryId: "qa",
      defaultCurrency: "QAR",
      defaultLanguage: "en",
      maintenanceMode: true,
      active: true,
      updatedAt: now,
    })
  );
  // ADMIN CAN update customer status only (and cannot rewrite user email)
  await aliceDb.collection("users").doc(ALICE_UID).set({
    userId: ALICE_UID,
    displayName: "Alice",
    email: "alice@example.com",
    preferredLanguage: "en",
    preferredCountryId: "qa",
    preferredRegionId: "qa_doha",
    status: "ACTIVE",
    createdAt: now,
    updatedAt: now,
  });
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      status: "SUSPENDED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    adminDb.collection("users").doc(ALICE_UID).update({
      email: "evil@attacker.com",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("4. Fine-grained RBAC across COUNTRY_MANAGER, CONTENT_MANAGER, MODERATOR & Super Admin", async () => {
  await seedAdminRole(SUPER_ADMIN_UID, SUPER_ADMIN_EMAIL, "SUPER_ADMIN", ["qa", "sa", "ae"]);
  await seedAdminRole(CONTENT_MGR_UID, "content@clikdealz.app", "CONTENT_MANAGER", ["qa"]);
  await seedAdminRole(COUNTRY_MGR_UID, "qatar@clikdealz.app", "COUNTRY_MANAGER", ["qa"]);
  await seedAdminRole(MODERATOR_UID, "mod@clikdealz.app", "MODERATOR", ["qa"]);

  const superDb = testEnv.authenticatedContext(SUPER_ADMIN_UID, {
    email: SUPER_ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const contentDb = testEnv.authenticatedContext(CONTENT_MGR_UID).firestore();
  const countryDb = testEnv.authenticatedContext(COUNTRY_MGR_UID).firestore();
  const modDb = testEnv.authenticatedContext(MODERATOR_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // Super Admin seeds country, category, brand, product, banner
  await assertSucceeds(
    superDb.collection("countries").doc("qa").set({
      code: "QA",
      nameEn: "Qatar",
      nameAr: "قطر",
      currencyCode: "QAR",
      active: true,
      sortOrder: 1,
    })
  );
  await assertSucceeds(
    superDb.collection("categories").doc("electronics").set({
      nameEn: "Electronics",
      nameAr: "الإلكترونيات",
      iconKey: "devices",
      active: true,
      sortOrder: 1,
    })
  );
  await assertSucceeds(
    superDb.collection("brands").doc("samsung").set({
      nameEn: "Samsung",
      nameAr: "سامسونج",
      active: true,
    })
  );

  // COUNTRY_MANAGER: CAN create region & store in assigned country ("qa"), CANNOT write in "ae" or edit global categories/banners or delete stores
  await assertSucceeds(
    countryDb.collection("regions").doc("qa_doha").set({
      countryId: "qa",
      nameEn: "Doha",
      nameAr: "الدوحة",
      active: true,
      sortOrder: 1,
    })
  );
  await assertFails(
    countryDb.collection("regions").doc("ae_dubai").set({
      countryId: "ae",
      nameEn: "Dubai",
      nameAr: "دبي",
      active: true,
      sortOrder: 1,
    })
  );
  await assertSucceeds(
    countryDb.collection("stores").doc("store_lulu_qa").set({
      nameEn: "LuLu Qatar",
      nameAr: "لولو قطر",
      countryId: "qa",
      logoUrl: "https://example.com/logo.png",
      website: "https://www.luluhypermarket.com",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    countryDb.collection("categories").doc("bad_cat").set({
      nameEn: "Hack",
      nameAr: "اختراق",
      iconKey: "devices",
      active: true,
      sortOrder: 99,
    })
  );
  await assertFails(countryDb.collection("stores").doc("store_lulu_qa").delete());

  // CONTENT_MANAGER: CAN manage banners, products, offers & delete offers; CANNOT edit countries or adminUsers
  await assertSucceeds(
    contentDb.collection("homepageBanners").doc("banner_1").set({
      titleEn: "Qatar Deals",
      titleAr: "عروض قطر",
      countryId: "qa",
      imageUrl: "https://example.com/banner.jpg",
      active: true,
      sortOrder: 1,
    })
  );
  await assertFails(
    contentDb.collection("countries").doc("sa").set({
      code: "SA",
      nameEn: "Saudi Arabia",
      nameAr: "السعودية",
      currencyCode: "SAR",
      active: true,
      sortOrder: 2,
    })
  );
  await assertSucceeds(
    contentDb.collection("offers").doc("offer_1").set({
      titleEn: "QLED TV Deal",
      titleAr: "عرض تلفزيون",
      categoryId: "electronics",
      storeId: "store_lulu_qa",
      countryId: "qa",
      originalPrice: 4000,
      discountedPrice: 2500,
      discountPercent: 38,
      currency: "QAR",
      externalUrl: "https://www.luluhypermarket.com",
      published: false,
      status: "PENDING",
      expiresAtMillis: Date.now() + 86400000,
      createdAt: now,
      updatedAt: now,
    })
  );

  // URL scheme & inverted discount price checks
  await assertFails(
    contentDb.collection("offers").doc("offer_xss").set({
      titleEn: "Bad URL Offer",
      titleAr: "عرض سيء",
      categoryId: "electronics",
      storeId: "store_lulu_qa",
      countryId: "qa",
      originalPrice: 100,
      discountedPrice: 50,
      discountPercent: 50,
      currency: "QAR",
      externalUrl: "javascript:alert(1)",
      published: false,
      status: "DRAFT",
      expiresAtMillis: Date.now() + 86400000,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    contentDb.collection("offers").doc("offer_bad_price").set({
      titleEn: "Bad Price Offer",
      titleAr: "سعر غير صحيح",
      categoryId: "electronics",
      storeId: "store_lulu_qa",
      countryId: "qa",
      originalPrice: 100,
      discountedPrice: 200,
      discountPercent: 0,
      currency: "QAR",
      published: false,
      status: "DRAFT",
      expiresAtMillis: Date.now() + 86400000,
      createdAt: now,
      updatedAt: now,
    })
  );

  // MODERATOR: CAN approve/publish offer status, CANNOT alter offer price or create/delete stores or products
  await assertSucceeds(
    modDb.collection("offers").doc("offer_1").update({
      status: "PUBLISHED",
      published: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    modDb.collection("offers").doc("offer_1").update({
      discountedPrice: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    modDb.collection("products").doc("prod_mod").set({
      nameEn: "Mod Product",
      nameAr: "منتج",
      categoryId: "electronics",
      storeId: "store_lulu_qa",
      countryId: "qa",
      basePrice: 50,
      currency: "QAR",
      active: true,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(modDb.collection("offers").doc("offer_1").delete());

  // Audit logs append-only
  await assertSucceeds(
    superDb.collection("auditLogs").doc("log_1").set({
      actorId: SUPER_ADMIN_UID,
      actorEmail: SUPER_ADMIN_EMAIL,
      action: "APPROVE_OFFER",
      entityType: "offers",
      entityId: "offer_1",
      summary: "Published offer_1",
      createdAt: now,
    })
  );
  await assertFails(superDb.collection("auditLogs").doc("log_1").update({ summary: "tampered" }));
  await assertFails(superDb.collection("auditLogs").doc("log_1").delete());
});

test("5. All customer CatalogRepository queries succeed with rule alignment & drafts remain hidden", async () => {
  const superDb = testEnv.authenticatedContext(SUPER_ADMIN_UID, {
    email: SUPER_ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  await assertSucceeds(
    superDb.collection("flyers").doc("flyer_live").set({
      titleEn: "Weekend Flyer",
      titleAr: "كتالوج نهاية الأسبوع",
      storeId: "store_lulu_qa",
      countryId: "qa",
      coverImageUrl: "https://example.com/cover.jpg",
      pdfUrl: "https://example.com/flyer.pdf",
      approved: true,
      published: true,
      status: "PUBLISHED",
      validUntilMillis: Date.now() + 86400000,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    superDb.collection("flyers").doc("flyer_pending").set({
      titleEn: "Unapproved Flyer",
      titleAr: "كتالوج قيد المراجعة",
      storeId: "store_lulu_qa",
      countryId: "qa",
      coverImageUrl: "https://example.com/cover.jpg",
      pdfUrl: "https://example.com/flyer.pdf",
      approved: false,
      published: false,
      status: "PENDING",
      validUntilMillis: Date.now() + 86400000,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    superDb.collection("coupons").doc("cp_live").set({
      titleEn: "Save 15%",
      titleAr: "وفر 15%",
      code: "DOHA15",
      storeId: "store_lulu_qa",
      countryId: "qa",
      approved: true,
      published: true,
      expiresAtMillis: Date.now() + 86400000,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Customer queries matching CatalogRepository succeed
  await assertSucceeds(aliceDb.collection("countries").where("active", "==", true).get());
  await assertSucceeds(aliceDb.collection("regions").where("active", "==", true).where("countryId", "==", "qa").get());
  await assertSucceeds(aliceDb.collection("categories").where("active", "==", true).get());
  await assertSucceeds(aliceDb.collection("brands").where("active", "==", true).get());
  await assertSucceeds(aliceDb.collection("stores").where("active", "==", true).where("countryId", "==", "qa").get());
  await assertSucceeds(aliceDb.collection("storeBranches").where("active", "==", true).where("storeId", "==", "store_lulu_qa").get());
  await assertSucceeds(aliceDb.collection("products").where("active", "==", true).where("countryId", "==", "qa").get());
  await assertSucceeds(aliceDb.collection("offers").where("published", "==", true).where("countryId", "==", "qa").get());
  await assertSucceeds(aliceDb.collection("flyers").where("approved", "==", true).where("published", "==", true).where("countryId", "==", "qa").get());
  await assertSucceeds(aliceDb.collection("coupons").where("approved", "==", true).where("published", "==", true).where("countryId", "==", "qa").get());
  await assertSucceeds(aliceDb.collection("homepageBanners").where("active", "==", true).where("countryId", "==", "qa").get());
  await assertSucceeds(aliceDb.collection("appSettings").where("active", "==", true).get());

  // Unfiltered list queries & direct read of pending flyer fail for customers
  await assertFails(aliceDb.collection("offers").get());
  await assertFails(aliceDb.collection("flyers").get());
  await assertFails(aliceDb.collection("flyers").doc("flyer_pending").get());
  await assertFails(aliceDb.collection("coupons").get());
});

test("6. Analytics telemetry allows tamper-proof +1 increments only and blocks customer reads/spoofing", async () => {
  const superDb = testEnv.authenticatedContext(SUPER_ADMIN_UID, {
    email: SUPER_ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // Customer can seed metrics_qa with exact initial 1 view (cannot read, cannot spoof 9999 views)
  await assertFails(
    aliceDb.collection("analytics").doc("metrics_qa").set({
      countryId: "qa",
      totalViews: 9999,
      totalClicks: 0,
      totalCouponCopies: 0,
      active: true,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("analytics").doc("metrics_qa").set({
      countryId: "qa",
      totalViews: 1,
      totalClicks: 0,
      totalCouponCopies: 0,
      active: true,
      updatedAt: now,
    })
  );

  // Customer can increment by exactly +1 on one counter; cannot decrement, jump +10, read, or list
  await assertSucceeds(
    aliceDb.collection("analytics").doc("metrics_qa").update({
      totalClicks: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("analytics").doc("metrics_qa").update({
      totalViews: 50,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("analytics").doc("metrics_qa").update({
      totalViews: 0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(aliceDb.collection("analytics").doc("metrics_qa").get());
  await assertFails(aliceDb.collection("analytics").where("active", "==", true).get());

  // Super Admin can read & list analytics
  await assertSucceeds(superDb.collection("analytics").doc("metrics_qa").get());
  await assertSucceeds(superDb.collection("analytics").where("active", "==", true).get());
});

test("7. Shopping lists, favourites, notifications, and business submissions isolation", async () => {
  const superDb = testEnv.authenticatedContext(SUPER_ADMIN_UID, {
    email: SUPER_ADMIN_EMAIL,
    email_verified: true,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 5000);

  // Shopping list & items owner isolation + ghost field denial
  await assertSucceeds(
    aliceDb.collection("shoppingLists").doc("list_1").set({
      userId: ALICE_UID,
      title: "Ramadan Groceries",
      itemCount: 0,
      completedCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("shoppingLists").doc("list_1").collection("items").doc("item_1").set({
      listId: "list_1",
      userId: ALICE_UID,
      name: "Basmati Rice 5kg",
      quantity: "2",
      storeName: "Al Meera",
      checked: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    bobDb.collection("shoppingLists").doc("list_1").collection("items").doc("item_hack").set({
      listId: "list_1",
      userId: BOB_UID,
      name: "Hijack Item",
      checked: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("shoppingLists").where("userId", "==", ALICE_UID).get());
  await assertFails(bobDb.collection("shoppingLists").doc("list_1").get());

  // Favourites isolation
  await assertSucceeds(
    aliceDb.collection("favourites").doc("fav_1").set({
      userId: ALICE_UID,
      targetId: "offer_1",
      targetType: "OFFER",
      title: "QLED TV Deal",
      createdAt: now,
    })
  );
  await assertFails(bobDb.collection("favourites").doc("fav_1").delete());

  // Broadcast notifications: admin creates, customer can read/list broadcast, customer cannot mutate or delete broadcast
  await assertSucceeds(
    superDb.collection("notifications").doc("notif_1").set({
      userId: SUPER_ADMIN_UID,
      broadcast: true,
      type: "ANNOUNCEMENT",
      titleEn: "Weekend Deals Live",
      titleAr: "عروض نهاية الأسبوع متاحة",
      bodyEn: "Save up to 55% in Doha",
      bodyAr: "وفر حتى 55% في الدوحة",
      targetRoute: "offers",
      read: false,
      createdAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("notifications").where("broadcast", "==", true).get());
  await assertFails(aliceDb.collection("notifications").doc("notif_1").update({ read: true }));
  await assertFails(aliceDb.collection("notifications").doc("notif_1").delete());
  await assertFails(
    aliceDb.collection("notifications").doc("notif_fake").set({
      userId: ALICE_UID,
      broadcast: true,
      type: "ANNOUNCEMENT",
      titleEn: "Spam",
      titleAr: "سبام",
      bodyEn: "Fake",
      bodyAr: "مزيف",
      read: false,
      createdAt: now,
    })
  );

  // Business submissions: customer creates PENDING only, cannot self-approve
  await assertFails(
    aliceDb.collection("businessSubmissions").doc("sub_hack").set({
      submittedBy: ALICE_UID,
      submissionType: "STORE",
      title: "Instant Approved Store",
      countryId: "qa",
      status: "APPROVED",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    aliceDb.collection("businessSubmissions").doc("sub_1").set({
      submittedBy: ALICE_UID,
      submissionType: "STORE",
      title: "Doha Electronics Corner",
      countryId: "qa",
      notes: "West Bay branch opening",
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("businessSubmissions").doc("sub_1").update({
      status: "APPROVED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(bobDb.collection("businessSubmissions").doc("sub_1").get());
});
