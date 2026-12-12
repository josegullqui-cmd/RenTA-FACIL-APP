const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const OWNER_UID = "owner_jose_123";
const OTHER_UID = "intruder_456";
const OWNER_EMAIL = "josegullqui27@gmail.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function ownerDb() {
  return testEnv
    .authenticatedContext(OWNER_UID, {
      email: OWNER_EMAIL,
      email_verified: true,
    })
    .firestore();
}

function unverifiedOwnerDb() {
  return testEnv
    .authenticatedContext(OWNER_UID, {
      email: OWNER_EMAIL,
      email_verified: false,
    })
    .firestore();
}

function otherEmailDb() {
  return testEnv
    .authenticatedContext(OTHER_UID, {
      email: "otro@gmail.com",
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

test("Unauthenticated, non-owner email, and unverified email are strictly denied", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const other = otherEmailDb();
  const spoof = unverifiedOwnerDb();
  const now = new Date(Date.now() - 2000);

  await assertFails(unauth.collection("users").doc(OWNER_UID).get());
  await assertFails(
    unauth.collection("users").doc(OWNER_UID).collection("properties").get()
  );

  await assertFails(
    other
      .collection("users")
      .doc(OTHER_UID)
      .set({
        userId: OTHER_UID,
        email: "otro@gmail.com",
        onboardingCompleted: false,
        createdAt: now,
        updatedAt: now,
      })
  );

  // Email spoofing test (email matches but email_verified == false)
  await assertFails(
    spoof
      .collection("users")
      .doc(OWNER_UID)
      .set({
        userId: OWNER_UID,
        email: OWNER_EMAIL,
        onboardingCompleted: false,
        createdAt: now,
        updatedAt: now,
      })
  );
  await assertFails(
    spoof.collection("users").doc(OWNER_UID).collection("properties").get()
  );
});

test("Verified owner can CRUD profile, properties, units, tenants, payments, and expenses in atomic batch and individually", async () => {
  const db = ownerDb();
  const now = new Date(Date.now() - 5000);
  const later = new Date(Date.now() - 1000);
  const userRef = db.collection("users").doc(OWNER_UID);

  // 1. User profile
  await assertSucceeds(
    userRef.set({
      userId: OWNER_UID,
      email: OWNER_EMAIL,
      displayName: "Jose",
      onboardingCompleted: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    userRef.update({
      onboardingCompleted: true,
      updatedAt: later,
    })
  );

  // 2. Atomic batch seed (property + unit + tenant + payment + expense)
  const batch = db.batch();
  const propRef = userRef.collection("properties").doc("prop_1");
  const unitRef = userRef.collection("units").doc("unit_1");
  const tenantRef = userRef.collection("tenants").doc("tenant_1");
  const paymentRef = userRef.collection("payments").doc("pay_1");
  const expenseRef = userRef.collection("expenses").doc("exp_1");

  batch.set(propRef, {
    name: "Residencia La Carolina",
    address: "Av. Naciones Unidas 420",
    city: "Quito",
    propertyType: "EDIFICIO_DEPARTAMENTOS",
    targetMarginPercent: 78,
    notes: "Medidores independientes",
    createdAt: now,
    updatedAt: now,
  });
  batch.set(unitRef, {
    propertyId: "prop_1",
    code: "101",
    floor: "Piso 1",
    unitType: "DEPARTAMENTO_EXCLUSIVO",
    suggestedRentCents: 45000,
    status: "OCUPADO",
    description: "2 dormitorios",
    createdAt: now,
    updatedAt: now,
  });
  batch.set(tenantRef, {
    fullName: "Camila Mendoza",
    phone: "0991234567",
    occupationOrEmail: "camila@correo.ec",
    referenceContact: "Carlos Mendoza (Papá)",
    referencePhone: "0987654321",
    propertyId: "prop_1",
    unitId: "unit_1",
    billingFrequency: "MENSUAL",
    dueDay: 5,
    startDate: "2026-01-05",
    endDate: "2026-12-31",
    depositCents: 45000,
    depositStatus: "RECIBIDO",
    baseRentCents: 45000,
    extraChargesCents: 2500,
    discountsCents: 0,
    contractStatus: "ACTIVO",
    createdAt: now,
    updatedAt: now,
  });
  batch.set(paymentRef, {
    period: "2026-12",
    tenantId: "tenant_1",
    propertyId: "prop_1",
    unitId: "unit_1",
    folio: "REC-202612-001",
    baseRentCents: 45000,
    extraChargesCents: 2500,
    discountsCents: 0,
    totalDueCents: 47500,
    amountPaidCents: 47500,
    balanceDueCents: 0,
    paymentMethod: "TRANSFERENCIA_BANCARIA",
    referenceNumber: "PICH-998811",
    paymentDate: "2026-12-04",
    dueDate: "2026-12-05",
    manualNotes: "Comprobante recibido por WhatsApp",
    createdAt: now,
    updatedAt: now,
  });
  batch.set(expenseRef, {
    period: "2026-12",
    propertyId: "prop_1",
    category: "LUZ_ELECTRICA",
    amountCents: 3850,
    paymentDate: "2026-12-03",
    meterReference: "EEQ-55412",
    paidBy: "PROPIETARIO",
    notes: "Factura áreas comunes",
    createdAt: now,
    updatedAt: now,
  });
  await assertSucceeds(batch.commit());

  // 3. List queries matching Kotlin snapshot listeners
  await assertSucceeds(userRef.collection("properties").get());
  await assertSucceeds(userRef.collection("units").get());
  await assertSucceeds(userRef.collection("tenants").get());
  await assertSucceeds(userRef.collection("payments").get());
  await assertSucceeds(userRef.collection("expenses").get());

  // 4. Partial updates (end lease & release unit)
  const endLeaseBatch = db.batch();
  endLeaseBatch.update(tenantRef, {
    contractStatus: "FINALIZADO",
    updatedAt: later,
  });
  endLeaseBatch.update(unitRef, {
    status: "DISPONIBLE",
    updatedAt: later,
  });
  await assertSucceeds(endLeaseBatch.commit());

  // 5. Partial payment update
  await assertSucceeds(
    paymentRef.update({
      amountPaidCents: 20000,
      balanceDueCents: 27500,
      updatedAt: later,
    })
  );

  // 6. Delete cleanup
  await assertSucceeds(expenseRef.delete());
  await assertSucceeds(paymentRef.delete());
  await assertSucceeds(tenantRef.delete());
  await assertSucceeds(unitRef.delete());
  await assertSucceeds(propRef.delete());
});

test("Rejects ghost fields, @DocumentId id injection, immutable field tampering, future timestamps, and orphaned units", async () => {
  const db = ownerDb();
  const now = new Date(Date.now() - 5000);
  const future = new Date(Date.now() + 60000);
  const userRef = db.collection("users").doc(OWNER_UID);

  // Ghost field & id field rejected
  await assertFails(
    userRef.collection("properties").doc("prop_bad").set({
      id: "prop_bad",
      name: "Test",
      address: "Calle 1",
      city: "Quito",
      propertyType: "CONJUNTO_SUITES",
      targetMarginPercent: 70,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Future timestamp rejected
  await assertFails(
    userRef.collection("properties").doc("prop_future").set({
      name: "Test",
      address: "Calle 1",
      city: "Quito",
      propertyType: "CONJUNTO_SUITES",
      targetMarginPercent: 70,
      createdAt: future,
      updatedAt: future,
    })
  );

  // Orphaned unit without parent property rejected
  await assertFails(
    userRef.collection("units").doc("unit_orphan").set({
      propertyId: "non_existent_prop",
      code: "1A",
      floor: "1",
      unitType: "SUITE_INDIVIDUAL",
      suggestedRentCents: 30000,
      status: "DISPONIBLE",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Immutable createdAt mutation rejected
  await assertSucceeds(
    userRef.collection("properties").doc("prop_valid").set({
      name: "Casa Norte",
      address: "Av. Shyris",
      city: "Quito",
      propertyType: "CASA_GRANDE_COMPARTIDA",
      targetMarginPercent: 80,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    userRef.collection("properties").doc("prop_valid").update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-UID access denied even with owner email
  await assertFails(
    db.collection("users").doc(OTHER_UID).collection("properties").get()
  );
});
