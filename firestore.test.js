const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const SCHOOL_ID = "cardiff_charar_2017";
const PRINCIPAL_UID = "principal_uid";
const TEACHER_UID = "teacher_uid";
const PARENT_UID = "parent_uid";
const OTHER_UID = "other_uid";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function principalDb() {
  return testEnv.authenticatedContext(PRINCIPAL_UID, {
    email: "adeeirafonab@gmail.com",
    email_verified: true,
  }).firestore();
}

function spoofedEmailDb() {
  return testEnv.authenticatedContext("spoof_uid", {
    email: "adeeirafonab@gmail.com",
    email_verified: false,
  }).firestore();
}

function teacherDb() {
  return testEnv.authenticatedContext(TEACHER_UID, {
    email: "teacher@thecardiffschool.com",
    email_verified: true,
  }).firestore();
}

function parentDb() {
  return testEnv.authenticatedContext(PARENT_UID, {
    email: "parent@example.com",
    email_verified: true,
  }).firestore();
}

function otherDb() {
  return testEnv.authenticatedContext(OTHER_UID, {
    email: "other@example.com",
    email_verified: true,
  }).firestore();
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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("faculty").where("schoolId", "==", SCHOOL_ID).get());
  await assertFails(unauth.collection("notices").where("schoolId", "==", SCHOOL_ID).get());
  await assertFails(unauth.collection("users").doc(PARENT_UID).get());
  await assertFails(
    unauth.collection("admissions").doc("adm1").set({
      schoolId: SCHOOL_ID,
      parentUid: PARENT_UID,
      studentName: "Test",
      parentName: "Parent",
      phone: "9999999999",
      email: "a@b.com",
      applyingForClass: "Class 1",
      previousSchool: "",
      address: "Gulshan Abad",
      dob: "2019-01-01",
      status: "SUBMITTED",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Email spoofing test: unverified principal email cannot access admin operations", async () => {
  const spoof = spoofedEmailDb();
  await assertFails(spoof.collection("users").get());
  await assertFails(
    spoof.collection("school_config").doc("live_settings").set({
      schoolId: SCHOOL_ID,
      bannerTitle: "Hacked",
      bannerMessage: "Hacked",
      bannerActive: true,
      latestAppVersionCode: 99,
      latestAppVersionName: "99.0",
      updateNotes: "Hacked",
      forceUpdateBanner: true,
      tuitionFeePerTerm: 100,
      transportFeePerTerm: 100,
      annualCharges: 100,
      updatedBy: "Spoof",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Role registration & privilege escalation prevention on /users/{userId}", async () => {
  const parent = parentDb();
  const ts = new Date(Date.now() - 5000);

  // Parent registration succeeds with ACTIVE status
  await assertSucceeds(
    parent.collection("users").doc(PARENT_UID).set({
      userId: PARENT_UID,
      displayName: "Tariq Parent",
      email: "parent@example.com",
      role: "PARENT",
      approvalStatus: "ACTIVE",
      blocked: false,
      linkedEnrollmentId: "TCS-2026-001",
      faceLocked: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Parent cannot self-escalate to PRINCIPAL or change blocked/approvalStatus
  await assertFails(
    parent.collection("users").doc(PARENT_UID).update({
      role: "PRINCIPAL",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Ghost field rejected (Shadow Update Test)
  await assertFails(
    otherDb().collection("users").doc(OTHER_UID).set({
      userId: OTHER_UID,
      displayName: "Other",
      email: "other@example.com",
      role: "PARENT",
      approvalStatus: "ACTIVE",
      blocked: false,
      faceLocked: false,
      isAdmin: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Teacher registration must start as PENDING (cannot self-approve as ACTIVE)
  const teacher = teacherDb();
  await assertFails(
    teacher.collection("users").doc(TEACHER_UID).set({
      userId: TEACHER_UID,
      displayName: "Teacher",
      email: "teacher@thecardiffschool.com",
      role: "TEACHER",
      approvalStatus: "ACTIVE",
      blocked: false,
      faceLocked: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    teacher.collection("users").doc(TEACHER_UID).set({
      userId: TEACHER_UID,
      displayName: "Teacher Bilal",
      email: "teacher@thecardiffschool.com",
      role: "TEACHER",
      approvalStatus: "PENDING",
      blocked: false,
      subject: "Mathematics",
      designation: "Senior Teacher",
      faceLocked: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Cross-user read rejected
  await assertFails(parent.collection("users").doc(TEACHER_UID).get());
});

test("Principal approves teacher, teacher locks biometric face once and checks in", async () => {
  const ts = new Date(Date.now() - 10000);
  const teacher = teacherDb();
  const principal = principalDb();

  await assertSucceeds(
    teacher.collection("users").doc(TEACHER_UID).set({
      userId: TEACHER_UID,
      displayName: "Ms. Nusrat",
      email: "teacher@thecardiffschool.com",
      role: "TEACHER",
      approvalStatus: "PENDING",
      blocked: false,
      faceLocked: false,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Unapproved teacher cannot submit biometric attendance
  await assertFails(
    teacher.collection("teacher_attendance").doc("att_1").set({
      schoolId: SCHOOL_ID,
      teacherUid: TEACHER_UID,
      teacherName: "Ms. Nusrat",
      dateKey: "2026-12-08",
      checkInTimeText: "09:05 AM",
      faceConfidence: 0.96,
      faceVerified: true,
      status: "PRESENT",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Principal approves teacher
  await assertSucceeds(
    principal.collection("users").doc(TEACHER_UID).update({
      approvalStatus: "ACTIVE",
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Teacher locks reference face signature once
  await assertSucceeds(
    teacher.collection("users").doc(TEACHER_UID).update({
      faceLocked: true,
      faceSignature: "0.710,0.920,0.650,0.648,0.410",
      updatedAt: new Date(Date.now() - 1500),
    })
  );

  // Teacher cannot overwrite locked faceSignature afterwards
  await assertFails(
    teacher.collection("users").doc(TEACHER_UID).update({
      faceSignature: "0.999,0.999,0.999,0.999,0.999",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Approved teacher checks in with verified face
  await assertSucceeds(
    teacher.collection("teacher_attendance").doc("att_1").set({
      schoolId: SCHOOL_ID,
      teacherUid: TEACHER_UID,
      teacherName: "Ms. Nusrat",
      dateKey: "2026-12-08",
      checkInTimeText: "09:05 AM",
      faceConfidence: 0.96,
      faceVerified: true,
      status: "PRESENT",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Teacher filtered query succeeds; unfiltered fails
  await assertSucceeds(
    teacher.collection("teacher_attendance").where("teacherUid", "==", TEACHER_UID).get()
  );
  await assertFails(teacher.collection("teacher_attendance").get());
});

test("Parent fee records >=3000 INR alert, admissions, and cross-user isolation", async () => {
  const ts = new Date(Date.now() - 5000);
  const parent = parentDb();
  const other = otherDb();
  const principal = principalDb();

  await assertSucceeds(
    parent.collection("fee_records").doc("fee_1").set({
      schoolId: SCHOOL_ID,
      parentUid: PARENT_UID,
      memberUids: [PARENT_UID],
      studentEnrollmentId: "TCS-2026-001",
      studentName: "Ayan Mir",
      className: "Class 5",
      termLabel: "2026-27 Academic Term",
      totalFee: 12400,
      paidAmount: 0,
      pendingBalance: 12400,
      lastPaymentAmount: 0,
      feeAlertTriggered: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Parent pays 3000 INR
  await assertSucceeds(
    parent.collection("fee_records").doc("fee_1").update({
      paidAmount: 3000,
      pendingBalance: 9400,
      lastPaymentAmount: 3000,
      feeAlertTriggered: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Other user cannot read or tamper with parent's fee record
  await assertFails(other.collection("fee_records").doc("fee_1").get());
  await assertFails(
    other.collection("fee_records").where("memberUids", "array-contains", PARENT_UID).get()
  );

  // Filtered query succeeds for owner
  await assertSucceeds(
    parent.collection("fee_records").where("memberUids", "array-contains", PARENT_UID).get()
  );

  // Parent submits admission, Principal reviews
  await assertSucceeds(
    parent.collection("admissions").doc("adm_1").set({
      schoolId: SCHOOL_ID,
      parentUid: PARENT_UID,
      studentName: "Zainab Mir",
      parentName: "Tariq Parent",
      phone: "+91-9419000001",
      email: "parent@example.com",
      applyingForClass: "Class 1",
      previousSchool: "Little Buds",
      address: "Gulshan Abad, Charar-i-Sharief",
      dob: "2020-05-01",
      status: "SUBMITTED",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(
    parent.collection("admissions").doc("adm_1").update({
      status: "APPROVED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    principal.collection("admissions").doc("adm_1").update({
      status: "APPROVED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Principal live school_config OTA push, feature toggles, and shared filtered queries", async () => {
  const ts = new Date(Date.now() - 5000);
  const principal = principalDb();
  const parent = parentDb();

  await assertSucceeds(
    principal.collection("school_config").doc("live_settings").set({
      schoolId: SCHOOL_ID,
      bannerTitle: "Winter Timing Notice",
      bannerMessage: "School timing starts 9:30 AM from Monday.",
      bannerActive: true,
      latestAppVersionCode: 3,
      latestAppVersionName: "1.0.2",
      updateNotes: "Live OTA toggles & fee push enabled.",
      apkDownloadUrl: "https://github.com/cardiffschool/app/releases/latest/download/app-debug.apk",
      forceUpdateBanner: true,
      tuitionFeePerTerm: 6500,
      transportFeePerTerm: 2400,
      annualCharges: 3500,
      feeAlertThresholdInr: 3000,
      contactEmail: "admin@thecardiffschool.com",
      academicCalendarNote: "Session 2026-27 • Term 1 Active",
      admissionsOpen: true,
      feePortalEnabled: true,
      faceAttendanceEnabled: true,
      examResultsEnabled: true,
      updatedBy: "Dr. Owais Mattoo (MBA, UK)",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Principal can toggle feature flags live via update
  await assertSucceeds(
    principal.collection("school_config").doc("live_settings").update({
      admissionsOpen: false,
      feeAlertThresholdInr: 3500,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Ghost field on update is rejected
  await assertFails(
    principal.collection("school_config").doc("live_settings").update({
      injectedField: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Parent cannot mutate school_config
  await assertFails(
    parent.collection("school_config").doc("live_settings").update({
      admissionsOpen: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    parent.collection("school_config").where("schoolId", "==", SCHOOL_ID).get()
  );
  await assertFails(parent.collection("school_config").get());
});
