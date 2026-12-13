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

const pastDate = (offsetMs = 5000) => new Date(Date.now() - offsetMs);
const futureDate = () => new Date(Date.now() + 60000);

test("Unauthenticated users cannot read or write any Expense Manager collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("transactions").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("accounts").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("categories").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("budgets").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("savedReports").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("parties").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("recurringRules").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      currency: "₹",
      theme: "system",
      seeded: true,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("User settings: owner create/update succeeds; cross-user, ghost fields, and future timestamps fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      currency: "₹",
      theme: "system",
      seeded: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      currency: "$",
      theme: "dark",
      updatedAt: pastDate(1000),
    })
  );

  // Immutable createdAt cannot be mutated
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  // Shadow update with ghost field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      currency: "€",
      updatedAt: futureDate(),
    })
  );

  // Cross-user access denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      currency: "£",
      updatedAt: pastDate(500),
    })
  );
});

test("Accounts & Categories: owner CRUD and list queries succeed; invalid types & cross-user fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("accounts").doc("a_bank").set({
      userId: ALICE_UID,
      name: "Bank Account",
      type: "bank",
      openingBalance: 40000,
      color: "#3B82F6",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("accounts").doc("a_bank").update({
      name: "Primary Bank",
      openingBalance: 45000.5,
      updatedAt: pastDate(1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("accounts").get()
  );

  // Reject extra `id` field (breaks @DocumentId)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("accounts").doc("a_extra").set({
      id: "a_extra",
      userId: ALICE_UID,
      name: "Bad",
      type: "cash",
      openingBalance: 0,
      color: "#16A34A",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Categories CRUD
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("categories").doc("food").set({
      userId: ALICE_UID,
      name: "Food & Dining",
      type: "expense",
      icon: "restaurant",
      color: "#F97316",
      subs: [{ id: "food_groceries", name: "Groceries" }],
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("categories").doc("food").update({
      subs: [],
      updatedAt: pastDate(1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("categories").get()
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("accounts").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("categories").get());
});

test("Transactions: expense, transfer, optional field omission, and strict validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  // Expense without toAccountId (omitted, matching Kotlin filterValues { it != null })
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").set({
      userId: ALICE_UID,
      type: "expense",
      amount: 1250.5,
      date: "2026-12-09",
      accountId: "a_card",
      categoryId: "food",
      subCategoryId: "food_groceries",
      payer: "Me",
      payee: "FreshMart",
      note: "Weekly groceries",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Transfer without categoryId / subCategoryId
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_2").set({
      userId: ALICE_UID,
      type: "transfer",
      amount: 5000,
      date: "2026-12-09",
      accountId: "a_bank",
      toAccountId: "a_cash",
      payer: "Me",
      payee: "Me",
      note: "ATM",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update on tx_1
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").update({
      amount: 1300,
      note: "Updated groceries",
      updatedAt: pastDate(1000),
    })
  );

  // Reject non-positive amount & invalid ISO date
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_bad").set({
      userId: ALICE_UID,
      type: "expense",
      amount: 0,
      date: "2026-12-09",
      accountId: "a_cash",
      payer: "Me",
      payee: "",
      note: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_bad_date").set({
      userId: ALICE_UID,
      type: "expense",
      amount: 50,
      date: "12/09/2026",
      accountId: "a_cash",
      payer: "Me",
      payee: "",
      note: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Split transaction across multiple categories succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_split").set({
      userId: ALICE_UID,
      type: "expense",
      amount: 1500,
      date: "2026-12-09",
      accountId: "a_card",
      categoryId: "food",
      splits: [
        { categoryId: "food", subCategoryId: "food_groceries", amount: 900 },
        { categoryId: "shopping", amount: 600 },
      ],
      payer: "Me",
      payee: "SuperMart",
      note: "Groceries + household",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Update split transaction succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_split").update({
      splits: [
        { categoryId: "food", amount: 1000 },
        { categoryId: "shopping", amount: 500 },
      ],
      updatedAt: pastDate(1000),
    })
  );

  // Reject single-entry splits array (must have >= 2 splits when present)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_bad_split").set({
      userId: ALICE_UID,
      type: "expense",
      amount: 500,
      date: "2026-12-09",
      accountId: "a_card",
      categoryId: "food",
      splits: [{ categoryId: "food", amount: 500 }],
      payer: "Me",
      payee: "",
      note: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // List query succeeds for owner, fails for Bob
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("transactions").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("transactions").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_1").delete());
});

test("Budgets & SavedReports: owner create, update, list, delete succeed; cross-user fails", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("budgets").doc("food").set({
      userId: ALICE_UID,
      categoryId: "food",
      amount: 12000,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("budgets").doc("food").update({
      amount: 15000,
      updatedAt: pastDate(1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("savedReports").doc("rep_1").set({
      userId: ALICE_UID,
      name: "Monthly Food",
      title: "Monthly Food",
      period: "month",
      types: ["expense"],
      categoryIds: ["food"],
      subIds: [],
      accountIds: [],
      payers: [],
      payees: [],
      minAmount: 100,
      keyword: "",
      groupBy: "subcategory",
      metric: "sum",
      sort: "value",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("savedReports").doc("rep_1").update({
      name: "Q4 Food",
      title: "Q4 Food",
      period: "last3",
      updatedAt: pastDate(1000),
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("budgets").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("savedReports").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("budgets").doc("food").delete());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("savedReports").doc("rep_1").delete());

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("budgets").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("savedReports").get());
});

test("Parties (Payers & Payees): owner CRUD, negative opening balance, role validation, and cross-user denial", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("parties").doc("pty_alex").set({
      userId: ALICE_UID,
      name: "Alex",
      role: "both",
      openingBalance: 1500.5,
      color: "#0E8F6E",
      note: "Roommate",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Partial update with negative opening balance (you owe them)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("parties").doc("pty_alex").update({
      role: "payer",
      openingBalance: -750,
      note: "Settled part 1",
      updatedAt: pastDate(1000),
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("parties").get());

  // Reject invalid role
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("parties").doc("pty_bad_role").set({
      userId: ALICE_UID,
      name: "Bad Role",
      role: "vendor",
      openingBalance: 0,
      color: "#3B82F6",
      note: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject extra `id` field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("parties").doc("pty_extra_id").set({
      id: "pty_extra_id",
      userId: ALICE_UID,
      name: "Extra Id",
      role: "payee",
      openingBalance: 0,
      color: "#3B82F6",
      note: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Cross-user access denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("parties").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("parties").doc("pty_alex").delete());

  // Owner delete succeeds
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("parties").doc("pty_alex").delete());
});

test("Auto-Accounting Fields & RecurringRules: Employer/Credit Party roles, Transaction tags, and RecurringRule CRUD", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastDate(10000);

  // Create EMPLOYER party with expectedMonthlySalary & salaryCycleDay
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("parties").doc("pty_emp").set({
      userId: ALICE_UID,
      name: "Acme Corp",
      role: "payer",
      partyRole: "EMPLOYER",
      expectedMonthlySalary: 75000,
      salaryCycleDay: 5,
      openingBalance: 0,
      color: "#0E8F6E",
      note: "Monthly salary",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject invalid partyRole
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("parties").doc("pty_bad_acct_role").set({
      userId: ALICE_UID,
      name: "Bad",
      role: "payer",
      partyRole: "BOSS",
      expectedMonthlySalary: 1000,
      salaryCycleDay: 1,
      openingBalance: 0,
      color: "#0E8F6E",
      note: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Transaction with accountingTag & recurringRuleId succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_salary_1").set({
      userId: ALICE_UID,
      type: "income",
      amount: 25000,
      date: "2026-12-10",
      accountId: "a_bank",
      categoryId: "salary",
      payer: "Acme Corp",
      payee: "Me",
      note: "Mid-month advance",
      accountingTag: "SALARY_ADVANCE",
      recurringRuleId: "rec_salary_1",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject invalid accountingTag
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("transactions").doc("tx_bad_tag").set({
      userId: ALICE_UID,
      type: "income",
      amount: 1000,
      date: "2026-12-10",
      accountId: "a_bank",
      payer: "Acme Corp",
      payee: "Me",
      note: "",
      accountingTag: "BONUS_HACK",
      createdAt: created,
      updatedAt: created,
    })
  );

  // RecurringRule CRUD
  const nextRun = Date.now() + 86400000;
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("recurringRules").doc("rec_salary_1").set({
      userId: ALICE_UID,
      title: "Monthly Salary",
      type: "income",
      amount: 75000,
      categoryId: "salary",
      accountId: "a_bank",
      partyId: "pty_emp",
      partyName: "Acme Corp",
      frequency: "MONTHLY",
      dayOfMonth: 5,
      nextRunDate: nextRun,
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Pause & advance nextRunDate succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("recurringRules").doc("rec_salary_1").update({
      active: false,
      nextRunDate: nextRun + 86400000 * 30,
      updatedAt: pastDate(1000),
    })
  );

  // Reject invalid frequency
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("recurringRules").doc("rec_bad_freq").set({
      userId: ALICE_UID,
      title: "Hourly",
      type: "expense",
      amount: 10,
      accountId: "a_cash",
      partyName: "",
      frequency: "HOURLY",
      dayOfMonth: 1,
      nextRunDate: nextRun,
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Owner list & cross-user denial
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("recurringRules").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("recurringRules").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("recurringRules").doc("rec_salary_1").delete());

  // Owner delete succeeds
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("recurringRules").doc("rec_salary_1").delete());
});


