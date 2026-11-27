const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const CUSTOMER_UID = "cust_alice_123";
const VENDOR_UID = "vend_bilal_456";
const OTHER_UID = "other_zara_789";
const ADMIN_UID = "admin_hamza_001";
const ADMIN_EMAIL = "hamzazahooryts@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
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

test("Unauthenticated users are blocked from all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("products").where("active", "==", true).where("moderationStatus", "==", "APPROVED").get());
  await assertFails(unauthDb.collection("users").doc(CUSTOMER_UID).get());
  await assertFails(unauthDb.collection("orders").where("customerId", "==", CUSTOMER_UID).get());
});

test("User profile: owner can register as CUSTOMER and update allowed fields, but cannot self-escalate role or read other users' PII", async () => {
  const aliceDb = testEnv.authenticatedContext(CUSTOMER_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const created = pastDate(10000);

  // Valid customer profile create (matches Kotlin UserProfile map without @DocumentId `id`)
  await assertSucceeds(
    aliceDb.collection("users").doc(CUSTOMER_UID).set({
      uid: CUSTOMER_UID,
      displayName: "Alice Khan",
      email: "alice@example.com",
      role: "CUSTOMER",
      accountStatus: "ACTIVE",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject self-assigned ADMIN role
  const bobDb = testEnv.authenticatedContext(OTHER_UID, { email: "bob@example.com", email_verified: true }).firestore();
  await assertFails(
    bobDb.collection("users").doc(OTHER_UID).set({
      uid: OTHER_UID,
      displayName: "Bob",
      email: "bob@example.com",
      role: "ADMIN",
      accountStatus: "ACTIVE",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject email spoofing (unverified admin email)
  const spoofDb = testEnv.authenticatedContext(OTHER_UID, { email: ADMIN_EMAIL, email_verified: false }).firestore();
  await assertFails(spoofDb.collection("users").doc(CUSTOMER_UID).get());

  // Cross-user PII blocked
  await assertFails(bobDb.collection("users").doc(CUSTOMER_UID).get());
  await assertFails(aliceDb.collection("users").get());

  // Allowed partial update by owner
  await assertSucceeds(
    aliceDb.collection("users").doc(CUSTOMER_UID).update({
      phone: "+92 300 1234567",
      updatedAt: pastDate(1000),
    })
  );

  // Shadow update & role escalation rejected
  await assertFails(
    aliceDb.collection("users").doc(CUSTOMER_UID).update({
      role: "ADMIN",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(CUSTOMER_UID).update({
      isVerified: true,
      updatedAt: pastDate(500),
    })
  );
});

test("User subcollections (addresses, cartItems, wishlistItems) enforce strict owner isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const ts = pastDate(3000);

  await assertSucceeds(
    aliceDb.collection("users").doc(CUSTOMER_UID).collection("addresses").doc("addr_home").set({
      label: "Home",
      recipientName: "Alice Khan",
      phone: "+92 300 1112233",
      streetAddress: "House 14, Block C, Gulberg III",
      city: "Lahore",
      province: "Punjab",
      postalCode: "54660",
      defaultAddress: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(CUSTOMER_UID).collection("addresses").get());
  await assertFails(otherDb.collection("users").doc(CUSTOMER_UID).collection("addresses").get());
  await assertFails(otherDb.collection("users").doc(CUSTOMER_UID).collection("addresses").doc("addr_home").get());

  await assertSucceeds(
    aliceDb.collection("users").doc(CUSTOMER_UID).collection("cartItems").doc("cart_1").set({
      productId: "prod_1",
      vendorId: "vend_1",
      vendorOwnerUid: VENDOR_UID,
      vendorName: "Khaas Craft",
      productName: "Indigo Denim Jacket",
      imageKey: "denim",
      unitPricePkr: 6500,
      originalPricePkr: 8500,
      quantity: 2,
      selectedSize: "M",
      selectedColor: "Indigo",
      selected: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(CUSTOMER_UID).collection("cartItems").doc("cart_1").update({
      quantity: 3,
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(otherDb.collection("users").doc(CUSTOMER_UID).collection("cartItems").get());
});

test("Vendor application, admin approval, product creation, and cross-vendor isolation", async () => {
  const vendorDb = testEnv.authenticatedContext(VENDOR_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const ts = pastDate(8000);

  // Vendor cannot self-approve on creation
  await assertFails(
    vendorDb.collection("vendors").doc("vend_bilal").set({
      ownerUid: VENDOR_UID,
      ownerName: "Bilal Studio",
      storeName: "Indus Apparel",
      slug: "indus-apparel",
      description: "Curated contemporary Pakistani apparel and outerwear.",
      city: "Lahore",
      province: "Punjab",
      businessCategory: "Fashion",
      applicationStatus: "APPROVED",
      active: true,
      featured: false,
      commissionRate: 10.0,
      rating: 4.8,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Valid vendor submission
  await assertSucceeds(
    vendorDb.collection("vendors").doc("vend_bilal").set({
      ownerUid: VENDOR_UID,
      ownerName: "Bilal Studio",
      storeName: "Indus Apparel",
      slug: "indus-apparel",
      description: "Curated contemporary Pakistani apparel and outerwear.",
      city: "Lahore",
      province: "Punjab",
      businessCategory: "Fashion",
      applicationStatus: "SUBMITTED",
      active: false,
      featured: false,
      commissionRate: 10.0,
      rating: 5.0,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Unapproved vendor cannot create products
  await assertFails(
    vendorDb.collection("products").doc("prod_jacket").set({
      vendorId: "vend_bilal",
      vendorOwnerUid: VENDOR_UID,
      vendorName: "Indus Apparel",
      name: "Urban Denim Jacket",
      brand: "Indus",
      description: "Tailored heavyweight selvedge denim jacket.",
      material: "Premium Combed Cotton",
      categoryId: "cat_fashion",
      categoryName: "Fashion",
      sku: "IND-DNM-001",
      imageKey: "denim",
      pricePkr: 7500,
      originalPricePkr: 9500,
      stock: 20,
      incomingStock: 10,
      sizes: ["S", "M", "L", "XL"],
      colors: ["Indigo", "Charcoal"],
      rating: 4.9,
      reviewCount: 0,
      moderationStatus: "PENDING",
      featured: false,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Admin approves vendor
  await assertSucceeds(
    adminDb.collection("vendors").doc("vend_bilal").update({
      applicationStatus: "APPROVED",
      active: true,
      updatedAt: pastDate(4000),
    })
  );

  // Approved vendor creates product (starts PENDING)
  await assertSucceeds(
    vendorDb.collection("products").doc("prod_jacket").set({
      vendorId: "vend_bilal",
      vendorOwnerUid: VENDOR_UID,
      vendorName: "Indus Apparel",
      name: "Urban Denim Jacket",
      brand: "Indus",
      description: "Tailored heavyweight selvedge denim jacket.",
      material: "Premium Combed Cotton",
      categoryId: "cat_fashion",
      categoryName: "Fashion",
      sku: "IND-DNM-001",
      imageKey: "denim",
      pricePkr: 7500,
      originalPricePkr: 9500,
      stock: 20,
      incomingStock: 10,
      sizes: ["S", "M", "L", "XL"],
      colors: ["Indigo", "Charcoal"],
      rating: 4.9,
      reviewCount: 0,
      moderationStatus: "PENDING",
      featured: false,
      active: true,
      createdAt: pastDate(3000),
      updatedAt: pastDate(3000),
    })
  );

  // Vendor cannot self-approve product; other user cannot modify vendor's product
  await assertFails(
    vendorDb.collection("products").doc("prod_jacket").update({
      moderationStatus: "APPROVED",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    otherDb.collection("products").doc("prod_jacket").update({
      pricePkr: 100,
      updatedAt: pastDate(1000),
    })
  );

  // Admin approves product
  await assertSucceeds(
    adminDb.collection("products").doc("prod_jacket").update({
      moderationStatus: "APPROVED",
      featured: true,
      updatedAt: pastDate(1000),
    })
  );

  // Customer filtered product query succeeds; unfiltered query fails
  const customerDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  await assertSucceeds(
    customerDb.collection("products")
      .where("active", "==", true)
      .where("moderationStatus", "==", "APPROVED")
      .get()
  );
  await assertFails(customerDb.collection("products").get());
});

test("Multi-vendor atomic order creation, vendor fulfillment isolation, immutable ledger, and payout rules", async () => {
  const ts = pastDate(10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("vendors").doc("vend_bilal").set({
      ownerUid: VENDOR_UID,
      ownerName: "Bilal Studio",
      storeName: "Indus Apparel",
      slug: "indus-apparel",
      description: "Curated Pakistani apparel.",
      city: "Lahore",
      province: "Punjab",
      businessCategory: "Fashion",
      applicationStatus: "APPROVED",
      active: true,
      featured: true,
      commissionRate: 10.0,
      rating: 4.8,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  const customerDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const vendorDb = testEnv.authenticatedContext(VENDOR_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();

  // Non-COD payment method is rejected on new order creation (COD-only policy)
  await assertFails(
    customerDb.collection("orders").doc("ord_non_cod").set({
      orderNumber: "SS-9999",
      receiptNumber: "RCP-9999",
      trackingNumber: "TRK-PK-9999",
      customerId: CUSTOMER_UID,
      customerName: "Alice Khan",
      recipientName: "Alice Khan",
      recipientPhone: "+92 300 1112233",
      itemSubtotalPkr: 7500,
      discountTotalPkr: 0,
      shippingTotalPkr: 250,
      grandTotalPkr: 7750,
      currency: "PKR",
      shippingLabel: "Home",
      shippingAddressLine: "House 14, Gulberg III",
      shippingCity: "Lahore",
      paymentMethod: "JAZZCASH",
      paymentStatus: "PENDING_VERIFICATION",
      orderStatus: "PENDING_CONFIRMATION",
      vendorCount: 1,
      itemCount: 1,
      primaryItemName: "Urban Denim Jacket",
      primaryItemImageKey: "denim",
      createdAt: pastDate(2000),
      updatedAt: pastDate(2000),
    })
  );

  // Atomic batch creating parent order + child vendorOrder + immutable ledger entry with receipt & tracking ID
  const batch = customerDb.batch();
  batch.set(customerDb.collection("orders").doc("ord_1001"), {
    orderNumber: "SS-1001",
    receiptNumber: "RCP-1001",
    trackingNumber: "TRK-PK-1001",
    customerId: CUSTOMER_UID,
    customerName: "Alice Khan",
    recipientName: "Alice Khan",
    recipientPhone: "+92 300 1112233",
    itemSubtotalPkr: 7500,
    discountTotalPkr: 500,
    shippingTotalPkr: 250,
    grandTotalPkr: 7250,
    currency: "PKR",
    couponCode: "WELCOME10",
    shippingLabel: "Home",
    shippingAddressLine: "House 14, Gulberg III",
    shippingCity: "Lahore",
    paymentMethod: "COD",
    paymentStatus: "PENDING_COD",
    orderStatus: "PENDING_CONFIRMATION",
    vendorCount: 1,
    itemCount: 1,
    primaryItemName: "Urban Denim Jacket",
    primaryItemImageKey: "denim",
    createdAt: pastDate(2000),
    updatedAt: pastDate(2000),
  });
  batch.set(customerDb.collection("vendorOrders").doc("vord_1001"), {
    parentOrderId: "ord_1001",
    orderNumber: "SS-1001",
    customerId: CUSTOMER_UID,
    customerName: "Alice Khan",
    vendorId: "vend_bilal",
    vendorOwnerUid: VENDOR_UID,
    vendorName: "Indus Apparel",
    itemsSummary: "1x Urban Denim Jacket (M, Indigo)",
    itemCount: 1,
    primaryItemName: "Urban Denim Jacket",
    primaryItemImageKey: "denim",
    subtotalPkr: 7500,
    discountPkr: 500,
    shippingFeePkr: 250,
    commissionRate: 10.0,
    commissionPkr: 700,
    vendorNetPkr: 6300,
    fulfillmentStatus: "PENDING_CONFIRMATION",
    trackingNumber: "TRK-PK-1001-V1",
    shippingCity: "Lahore",
    paymentMethod: "COD",
    createdAt: pastDate(2000),
    updatedAt: pastDate(2000),
  });
  batch.set(customerDb.collection("ledgerEntries").doc("led_1001"), {
    vendorId: "vend_bilal",
    vendorOwnerUid: VENDOR_UID,
    parentOrderId: "ord_1001",
    vendorOrderId: "vord_1001",
    entryType: "SALE_CREDIT",
    grossAmountPkr: 7000,
    commissionPkr: 700,
    netAmountPkr: 6300,
    note: "Order SS-1001 settlement credit",
    createdAt: pastDate(2000),
  });
  await assertSucceeds(batch.commit());

  // Vendor can list and advance their own sub-order, but cannot alter commission
  await assertSucceeds(vendorDb.collection("vendorOrders").where("vendorOwnerUid", "==", VENDOR_UID).get());
  await assertSucceeds(
    vendorDb.collection("vendorOrders").doc("vord_1001").update({
      fulfillmentStatus: "SHIPPED",
      trackingNumber: "TCS-PK-88412",
      updatedAt: pastDate(1000),
    })
  );
  await assertFails(
    vendorDb.collection("vendorOrders").doc("vord_1001").update({
      commissionPkr: 0,
      updatedAt: pastDate(500),
    })
  );

  // Other user cannot read or touch vendor order or ledger
  await assertFails(otherDb.collection("vendorOrders").doc("vord_1001").get());
  await assertFails(otherDb.collection("ledgerEntries").doc("led_1001").get());

  // Ledger entries are strictly immutable (even for admin)
  await assertFails(adminDb.collection("ledgerEntries").doc("led_1001").delete());

  // Vendor requests payout; cannot self-approve; admin approves & completes
  await assertSucceeds(
    vendorDb.collection("payoutRequests").doc("pay_1").set({
      vendorId: "vend_bilal",
      vendorOwnerUid: VENDOR_UID,
      vendorName: "Indus Apparel",
      amountPkr: 5000,
      bankAccountLabel: "Meezan Bank ****4421",
      status: "REQUESTED",
      createdAt: pastDate(2000),
      updatedAt: pastDate(2000),
    })
  );
  await assertFails(
    vendorDb.collection("payoutRequests").doc("pay_1").update({
      status: "COMPLETED",
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    adminDb.collection("payoutRequests").doc("pay_1").update({
      status: "COMPLETED",
      referenceCode: "IBFT-992831",
      updatedAt: pastDate(1000),
    })
  );
});

test("Tampered future timestamp is rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const future = new Date(Date.now() + 120000);
  await assertFails(
    aliceDb.collection("users").doc(CUSTOMER_UID).set({
      uid: CUSTOMER_UID,
      displayName: "Future User",
      email: "future@example.com",
      role: "CUSTOMER",
      accountStatus: "ACTIVE",
      createdAt: future,
      updatedAt: future,
    })
  );
});

test("Extended profile updates, avatar data URI, support tickets, and store builder metadata", async () => {
  const aliceDb = testEnv.authenticatedContext(CUSTOMER_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(OTHER_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const created = pastDate(8000);

  await assertSucceeds(
    aliceDb.collection("users").doc(CUSTOMER_UID).set({
      uid: CUSTOMER_UID,
      displayName: "Alice Khan",
      email: "alice@example.com",
      phone: "+92 300 5551234",
      city: "Lahore",
      province: "Punjab",
      acceptedTerms: true,
      role: "CUSTOMER",
      accountStatus: "ACTIVE",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(CUSTOMER_UID).update({
      photoUrl: "data:image/jpeg;base64,/9j/4AAQSkZJRgABAQAAAQABAAD/",
      bio: "Fashion & tech shopper in Lahore",
      gender: "Female",
      dateOfBirth: "1998-05-14",
      updatedAt: pastDate(2000),
    })
  );

  // Support ticket creation + cross-user denial + admin reply
  await assertSucceeds(
    aliceDb.collection("users").doc(CUSTOMER_UID).collection("supportTickets").doc("tkt_1").set({
      userId: CUSTOMER_UID,
      userEmail: "alice@example.com",
      category: "Order Issue",
      subject: "Need delivery update",
      message: "Please confirm when my parcel will arrive in Lahore.",
      status: "OPEN",
      createdAt: pastDate(3000),
      updatedAt: pastDate(3000),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(CUSTOMER_UID).collection("supportTickets").doc("tkt_1").get()
  );
  await assertFails(
    aliceDb.collection("users").doc(CUSTOMER_UID).collection("supportTickets").doc("tkt_1").update({
      status: "RESOLVED",
      updatedAt: pastDate(1000),
    })
  );
  await assertSucceeds(
    adminDb.collection("users").doc(CUSTOMER_UID).collection("supportTickets").doc("tkt_1").update({
      status: "RESOLVED",
      adminReply: "Your parcel is scheduled for delivery tomorrow morning.",
      updatedAt: pastDate(1000),
    })
  );

  // Store Builder submission with supportPhone & logoData
  await assertSucceeds(
    aliceDb.collection("vendors").doc("store_alice_1").set({
      ownerUid: CUSTOMER_UID,
      ownerName: "Alice Khan",
      storeName: "Alice Atelier",
      slug: "alice-atelier",
      description: "Curated ethnic and modern wardrobe crafted in Lahore.",
      city: "Lahore",
      province: "Punjab",
      businessCategory: "Fashion",
      supportPhone: "+92 321 9876543",
      logoData: "data:image/jpeg;base64,/9j/4AAQSkZJRgABAQAAAQABAAD/",
      applicationStatus: "SUBMITTED",
      active: false,
      featured: false,
      commissionRate: 10.0,
      rating: 4.8,
      createdAt: pastDate(2000),
      updatedAt: pastDate(2000),
    })
  );

  // Missing product/category feedback submission + cross-user denial
  await assertSucceeds(
    aliceDb.collection("users").doc(CUSTOMER_UID).collection("productRequests").doc("req_1").set({
      userId: CUSTOMER_UID,
      userName: "Alice Khan",
      requestType: "BOTH",
      missingCategory: "Kitchen Appliances",
      missingProductName: "Air Fryer 5L",
      preferredPriceRange: "Rs 5,000 - 15,000",
      details: "Would love digital air fryers with local warranty.",
      status: "SUBMITTED",
      createdAt: pastDate(1500),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(CUSTOMER_UID).collection("productRequests").doc("req_1").get()
  );
  await assertFails(
    aliceDb.collection("users").doc(CUSTOMER_UID).collection("productRequests").doc("req_1").update({
      status: "ADDED",
    })
  );
  await assertSucceeds(
    adminDb.collection("users").doc(CUSTOMER_UID).collection("productRequests").doc("req_1").update({
      status: "ADDED",
    })
  );
});

test("User notifications and honest reviews with received product photos enforce ownership and schema validation", async () => {
  const aliceDb = testEnv.authenticatedContext(CUSTOMER_UID, { email: "alice@example.com", email_verified: true }).firestore();
  const bobDb = testEnv.authenticatedContext(OTHER_UID, { email: "bob@example.com", email_verified: true }).firestore();
  const ts = pastDate(5000);

  // Seed an approved product so review creation can verify product existence
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("products").doc("prod_jacket").set({
      vendorId: "vend_1",
      vendorOwnerUid: VENDOR_UID,
      vendorName: "Indus Apparel",
      name: "Urban Denim Jacket",
      brand: "Indus",
      description: "Selvedge denim jacket",
      material: "100% Cotton",
      categoryId: "cat_fashion",
      categoryName: "Apparel",
      sku: "IND-001",
      imageKey: "denim",
      pricePkr: 7500,
      originalPricePkr: 9500,
      stock: 10,
      incomingStock: 5,
      sizes: ["M", "L"],
      colors: ["Indigo"],
      rating: 4.8,
      reviewCount: 1,
      moderationStatus: "APPROVED",
      featured: true,
      active: true,
      createdAt: ts,
      updatedAt: ts,
    });
  });

  // Notifications: owner creates, marks read, deletes; another user is blocked
  await assertSucceeds(
    aliceDb.collection("users").doc(CUSTOMER_UID).collection("notifications").doc("notif_1").set({
      userId: CUSTOMER_UID,
      type: "ORDER",
      title: "Order Confirmed",
      message: "Your COD order SS-204101 is confirmed with Tracking ID TRK-PK-204101.",
      read: false,
      relatedId: "ord_204101",
      createdAt: pastDate(2000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(CUSTOMER_UID).collection("notifications").doc("notif_1").update({
      read: true,
    })
  );
  await assertFails(
    bobDb.collection("users").doc(CUSTOMER_UID).collection("notifications").doc("notif_1").get()
  );
  await assertFails(
    bobDb.collection("users").doc(CUSTOMER_UID).collection("notifications").doc("notif_2").set({
      userId: CUSTOMER_UID,
      type: "PROMO",
      title: "Spoof",
      message: "Unauthorized alert",
      read: false,
      createdAt: pastDate(1000),
    })
  );

  // Honest review with attached received product photo
  await assertSucceeds(
    aliceDb.collection("reviews").doc("rev_photo_1").set({
      productId: "prod_jacket",
      productName: "Urban Denim Jacket",
      customerId: CUSTOMER_UID,
      customerName: "Alice Khan",
      rating: 5,
      comment: "Received exactly as shown! Stitching and denim weight feel premium.",
      photoDataUri: "data:image/jpeg;base64,/9j/4AAQSkZJRgABAQAAAQABAAD/",
      verifiedPurchase: true,
      honestRatingTag: "Exactly as Pictured",
      qualityScore: 5,
      deliveryScore: 5,
      visible: true,
      createdAt: pastDate(1500),
    })
  );

  // Another user cannot spoof customerId or delete Alice's review
  await assertFails(
    bobDb.collection("reviews").doc("rev_spoof").set({
      productId: "prod_jacket",
      customerId: CUSTOMER_UID,
      customerName: "Fake Alice",
      rating: 1,
      comment: "Impersonated review",
      visible: true,
      createdAt: pastDate(1000),
    })
  );
  await assertFails(bobDb.collection("reviews").doc("rev_photo_1").delete());
  await assertSucceeds(
    bobDb.collection("reviews")
      .where("productId", "==", "prod_jacket")
      .where("visible", "==", true)
      .get()
  );
});



