const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_owner";
const ADMIN_EMAIL = "rohanraj1234456@gmail.com";
const CUSTOMER_UID = "cust_alice";
const OTHER_UID = "cust_bob";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

function adminCtx() {
  return testEnv
    .authenticatedContext(ADMIN_UID, {
      email: ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();
}

function unverifiedAdminCtx() {
  return testEnv
    .authenticatedContext("spoof_uid", {
      email: ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();
}

function customerCtx(uid = CUSTOMER_UID) {
  return testEnv
    .authenticatedContext(uid, {
      email: `${uid}@example.com`,
      email_verified: true,
    })
    .firestore();
}

function validOrderPayload(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    orderNumber: "JSR-20261221-101",
    userId: uid,
    customerName: "Alice Sharma",
    customerEmail: "alice@example.com",
    customerPhone: "9876543210",
    items: [
      {
        productId: "prod_diya",
        name: "Brass Temple Diya",
        pricePaise: 49900,
        quantity: 2,
        unitLabel: "1 Piece",
        imageUrl: "res:pooja",
      },
    ],
    subtotalPaise: 99800,
    discountPaise: 0,
    deliveryFeePaise: 0,
    totalPaise: 99800,
    paymentMethod: "UPI_ONLY",
    paymentStatus: "PENDING_PAYMENT",
    status: "ORDER_PLACED",
    shippingAddress: "14 Temple Road, Ayodhya, UP - 224123",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

test("Unauthenticated users cannot read or write store data", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("products").get());
  await assertFails(db.collection("orders").get());
  await assertFails(db.collection("users").doc(CUSTOMER_UID).get());
});

test("Verified admin can manage products; customers and unverified spoofers cannot", async () => {
  const now = new Date(Date.now() - 2000);
  const product = {
    name: "Pure Kashmiri Saffron",
    description: "Hand-picked Mongra Grade A saffron strands",
    categoryId: "cat_spices",
    categoryName: "Spices & Saffron",
    pricePaise: 54900,
    mrpPaise: 69900,
    stockQty: 25,
    unitLabel: "1 g",
    active: true,
    featured: true,
    createdAt: now,
    updatedAt: now,
  };

  await assertSucceeds(adminCtx().collection("products").doc("prod_1").set(product));
  await assertFails(customerCtx().collection("products").doc("prod_2").set(product));
  await assertFails(unverifiedAdminCtx().collection("products").doc("prod_3").set(product));
  await assertSucceeds(customerCtx().collection("products").get());
});

test("Orders enforce UPI_ONLY, block fake payment confirmation, and isolate customers", async () => {
  await assertFails(
    customerCtx().collection("orders").doc("ord_cod").set(
      validOrderPayload(CUSTOMER_UID, { paymentMethod: "COD" })
    )
  );
  await assertFails(
    customerCtx().collection("orders").doc("ord_fake").set(
      validOrderPayload(CUSTOMER_UID, {
        paymentStatus: "VERIFIED",
        status: "PAYMENT_CONFIRMED",
      })
    )
  );
  await assertSucceeds(
    customerCtx().collection("orders").doc("ord_ok").set(validOrderPayload(CUSTOMER_UID))
  );

  // Customer may submit UTR reference for owner verification
  await assertSucceeds(
    customerCtx().collection("orders").doc("ord_ok").update({
      upiRefId: "435612345678",
      paymentStatus: "PENDING_VERIFICATION",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Customer CANNOT self-verify payment
  await assertFails(
    customerCtx().collection("orders").doc("ord_ok").update({
      paymentStatus: "VERIFIED",
      status: "PAYMENT_CONFIRMED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Admin CAN verify payment and advance order status
  await assertSucceeds(
    adminCtx().collection("orders").doc("ord_ok").update({
      paymentStatus: "VERIFIED",
      status: "PAYMENT_CONFIRMED",
      trackingNote: "UPI UTR matched on merchant bank statement.",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Cross-customer access denied; owner filtered query allowed; unfiltered denied
  await assertFails(customerCtx(OTHER_UID).collection("orders").doc("ord_ok").get());
  await assertFails(customerCtx(OTHER_UID).collection("orders").get());
  await assertSucceeds(
    customerCtx().collection("orders").where("userId", "==", CUSTOMER_UID).get()
  );
  await assertSucceeds(adminCtx().collection("orders").get());
});

test("Customer profile PII and addresses are isolated to owner and admin", async () => {
  const now = new Date(Date.now() - 2000);
  await assertSucceeds(
    customerCtx().collection("users").doc(CUSTOMER_UID).set({
      userId: CUSTOMER_UID,
      displayName: "Alice Sharma",
      email: "alice@example.com",
      phone: "9876543210",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(customerCtx(OTHER_UID).collection("users").doc(CUSTOMER_UID).get());
  await assertFails(customerCtx(OTHER_UID).collection("users").get());
  await assertSucceeds(adminCtx().collection("users").get());
});
