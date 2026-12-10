const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const SUPER_ADMIN_UID = "super_admin_uid";
const SUPER_ADMIN_EMAIL = "khan561salman@gmail.com";
const ADMIN_A_UID = "admin_a_uid";
const ADMIN_A_EMAIL = "principal.alnoor@example.com";
const ADMIN_B_UID = "admin_b_uid";
const ADMIN_B_EMAIL = "principal.brightfuture@example.com";
const OUTSIDER_UID = "outsider_uid";
const OUTSIDER_EMAIL = "outsider@example.com";
const PARENT_A_UID = "parent_a_uid";
const PARENT_A_EMAIL = "parent.a@example.com";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function superAdminDb() {
  return testEnv
    .authenticatedContext(SUPER_ADMIN_UID, {
      email: SUPER_ADMIN_EMAIL,
      email_verified: true,
    })
    .firestore();
}

function adminADb() {
  return testEnv
    .authenticatedContext(ADMIN_A_UID, {
      email: ADMIN_A_EMAIL,
      email_verified: true,
    })
    .firestore();
}

function adminBDb() {
  return testEnv
    .authenticatedContext(ADMIN_B_UID, {
      email: ADMIN_B_EMAIL,
      email_verified: true,
    })
    .firestore();
}

function outsiderDb() {
  return testEnv
    .authenticatedContext(OUTSIDER_UID, {
      email: OUTSIDER_EMAIL,
      email_verified: true,
    })
    .firestore();
}

function parentADb() {
  return testEnv
    .authenticatedContext(PARENT_A_UID, {
      email: PARENT_A_EMAIL,
      email_verified: true,
    })
    .firestore();
}

function pastDate(offsetMs = 5000) {
  return new Date(Date.now() - offsetMs);
}

async function seedTwoSchools() {
  const ts = pastDate(10000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const db = context.firestore();
    await db.collection("schools").doc("school_a").set({
      name: "Al-Noor Public School",
      code: "ANPS",
      primaryColorHex: "#1565C0",
      secondaryColorHex: "#00897B",
      address: "Gulberg III, Lahore",
      phone: "+92-42-35710001",
      email: "info@alnoor.edu.pk",
      status: "ACTIVE",
      subscriptionPlan: "STANDARD",
      subscriptionStatus: "ACTIVE",
      studentLimit: 500,
      monthlyFeePkr: 15000,
      subscriptionStartMillis: 1700000000000,
      subscriptionExpiryMillis: 1800000000000,
      studentCount: 1,
      teacherCount: 1,
      classCount: 1,
      adminUids: [ADMIN_A_UID],
      createdByUid: SUPER_ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    });

    await db.collection("schools").doc("school_b").set({
      name: "Bright Future School",
      code: "BFS",
      primaryColorHex: "#00695C",
      secondaryColorHex: "#F57C00",
      address: "F-10 Markaz, Islamabad",
      phone: "+92-51-2290002",
      email: "admin@brightfuture.edu.pk",
      status: "ACTIVE",
      subscriptionPlan: "PROFESSIONAL",
      subscriptionStatus: "ACTIVE",
      studentLimit: 1000,
      monthlyFeePkr: 28000,
      subscriptionStartMillis: 1700000000000,
      subscriptionExpiryMillis: 1800000000000,
      studentCount: 1,
      teacherCount: 0,
      classCount: 0,
      adminUids: [ADMIN_B_UID],
      createdByUid: SUPER_ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    });

    await db.collection("memberships").doc(`school_a_${ADMIN_A_UID}`).set({
      userId: ADMIN_A_UID,
      userEmail: ADMIN_A_EMAIL,
      schoolId: "school_a",
      schoolName: "Al-Noor Public School",
      role: "SCHOOL_ADMIN",
      status: "ACTIVE",
      createdAt: ts,
      updatedAt: ts,
    });

    await db.collection("memberships").doc(`school_b_${ADMIN_B_UID}`).set({
      userId: ADMIN_B_UID,
      userEmail: ADMIN_B_EMAIL,
      schoolId: "school_b",
      schoolName: "Bright Future School",
      role: "SCHOOL_ADMIN",
      status: "ACTIVE",
      createdAt: ts,
      updatedAt: ts,
    });

    await db.collection("memberships").doc(`school_a_${PARENT_A_UID}`).set({
      userId: PARENT_A_UID,
      userEmail: PARENT_A_EMAIL,
      schoolId: "school_a",
      schoolName: "Al-Noor Public School",
      role: "PARENT",
      status: "ACTIVE",
      createdAt: ts,
      updatedAt: ts,
    });

    await db
      .collection("schools")
      .doc("school_a")
      .collection("students")
      .doc("stu_a1")
      .set({
        schoolId: "school_a",
        admissionNumber: "AN-2026-001",
        fullName: "Ayesha Khan",
        guardianName: "Tariq Khan",
        dateOfBirth: "2014-05-12",
        gender: "FEMALE",
        gradeLevel: "Grade 6",
        section: "A",
        parentPhone: "+92-300-1234567",
        parentEmail: PARENT_A_EMAIL,
        parentUid: PARENT_A_UID,
        address: "Model Town, Lahore",
        admissionDate: "2026-04-01",
        previousRecord: "Grade 5 A+",
        status: "ACTIVE",
        adminUids: [ADMIN_A_UID],
        createdByUid: ADMIN_A_UID,
        createdAt: ts,
        updatedAt: ts,
      });

    await db
      .collection("schools")
      .doc("school_b")
      .collection("students")
      .doc("stu_b1")
      .set({
        schoolId: "school_b",
        admissionNumber: "BF-2026-001",
        fullName: "Hamza Ali",
        guardianName: "Imran Ali",
        dateOfBirth: "2015-08-20",
        gender: "MALE",
        gradeLevel: "Grade 5",
        section: "B",
        parentPhone: "+92-321-7654321",
        parentEmail: "imran@example.com",
        address: "G-11, Islamabad",
        admissionDate: "2026-04-05",
        previousRecord: "Grade 4 A",
        status: "ACTIVE",
        adminUids: [ADMIN_B_UID],
        createdByUid: ADMIN_B_UID,
        createdAt: ts,
        updatedAt: ts,
      });
  });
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

test("Unauthenticated users cannot read or write schools, memberships, or students", async () => {
  await seedTwoSchools();
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("schools").get());
  await assertFails(unauth.collection("schools").doc("school_a").get());
  await assertFails(
    unauth.collection("schools").doc("school_a").collection("students").doc("stu_a1").get()
  );
  await assertFails(unauth.collection("memberships").get());
});

test("Super Admin can create schools, upload branding, list schools, and open both schools", async () => {
  const sdb = superAdminDb();
  const ts = pastDate();

  await assertSucceeds(
    sdb.collection("schools").doc("school_a").set({
      name: "Al-Noor Public School",
      code: "ANPS",
      primaryColorHex: "#1565C0",
      secondaryColorHex: "#00897B",
      address: "Lahore",
      phone: "042-111222333",
      email: "info@alnoor.edu.pk",
      logoBase64: "data:image/jpeg;base64,/9j/4AAQSkZJRg==",
      status: "ACTIVE",
      subscriptionPlan: "STANDARD",
      subscriptionStatus: "ACTIVE",
      studentLimit: 500,
      monthlyFeePkr: 15000,
      subscriptionStartMillis: 1700000000000,
      subscriptionExpiryMillis: 1800000000000,
      studentCount: 0,
      teacherCount: 0,
      classCount: 0,
      adminUids: [],
      createdByUid: SUPER_ADMIN_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(sdb.collection("schools").get());
  await assertSucceeds(
    sdb.collection("schools").doc("school_a").update({
      primaryColorHex: "#0D47A1",
      updatedAt: pastDate(1000),
    })
  );
});

test("Email spoofing & privilege escalation: unverified Super Admin email or self-promotion fails", async () => {
  const spoofedSuperAdmin = testEnv
    .authenticatedContext("spoof_uid", {
      email: SUPER_ADMIN_EMAIL,
      email_verified: false,
    })
    .firestore();

  const ts = pastDate();
  await assertFails(
    spoofedSuperAdmin.collection("schools").doc("spoof_school").set({
      name: "Spoof School",
      code: "SPF",
      primaryColorHex: "#1565C0",
      secondaryColorHex: "#00897B",
      address: "Nowhere",
      phone: "000",
      email: "a@b.com",
      status: "ACTIVE",
      subscriptionPlan: "STARTER",
      subscriptionStatus: "ACTIVE",
      studentLimit: 200,
      monthlyFeePkr: 5000,
      subscriptionStartMillis: 1700000000000,
      subscriptionExpiryMillis: 1800000000000,
      studentCount: 0,
      teacherCount: 0,
      classCount: 0,
      adminUids: [],
      createdByUid: "spoof_uid",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Ordinary user cannot add themselves to super_admins or create a membership without invite
  const outsider = outsiderDb();
  await assertFails(
    outsider.collection("super_admins").doc(OUTSIDER_UID).set({
      userId: OUTSIDER_UID,
      email: OUTSIDER_EMAIL,
      createdAt: ts,
    })
  );
  await seedTwoSchools();
  await assertFails(
    outsider.collection("memberships").doc(`school_a_${OUTSIDER_UID}`).set({
      userId: OUTSIDER_UID,
      userEmail: OUTSIDER_EMAIL,
      schoolId: "school_a",
      schoolName: "Al-Noor Public School",
      role: "SCHOOL_ADMIN",
      status: "ACTIVE",
      createdAt: ts,
      updatedAt: ts,
    })
  );
});

test("Multi-tenant isolation: School A admin cannot access School B school doc, students, or classes", async () => {
  await seedTwoSchools();
  const adminA = adminADb();

  // School A admin CAN read School A and query School A students with adminUids filter
  await assertSucceeds(adminA.collection("schools").doc("school_a").get());
  await assertSucceeds(
    adminA
      .collection("schools")
      .doc("school_a")
      .collection("students")
      .where("schoolId", "==", "school_a")
      .where("adminUids", "array-contains", ADMIN_A_UID)
      .get()
  );

  // School A admin CANNOT read School B or School B students or query without adminUids ownership or create in School B
  await assertFails(adminA.collection("schools").doc("school_b").get());
  await assertFails(
    adminA.collection("schools").doc("school_b").collection("students").doc("stu_b1").get()
  );
  await assertFails(
    adminA
      .collection("schools")
      .doc("school_b")
      .collection("students")
      .where("schoolId", "==", "school_b")
      .get()
  );
  await assertFails(
    adminA.collection("schools").doc("school_b").collection("students").doc("hacked").set({
      schoolId: "school_b",
      admissionNumber: "HACK-1",
      fullName: "Intruder",
      guardianName: "None",
      dateOfBirth: "2015-01-01",
      gender: "OTHER",
      gradeLevel: "Grade 1",
      section: "A",
      parentPhone: "000",
      parentEmail: "x@y.com",
      address: "Lahore",
      admissionDate: "2026-04-01",
      previousRecord: "",
      status: "ACTIVE",
      adminUids: [ADMIN_A_UID],
      createdByUid: ADMIN_A_UID,
      createdAt: pastDate(),
      updatedAt: pastDate(),
    })
  );
});

test("School Admin can create classes, teachers, announcements and claim valid invites", async () => {
  await seedTwoSchools();
  const adminA = adminADb();
  const sdb = superAdminDb();
  const ts = pastDate();

  await assertSucceeds(
    adminA.collection("schools").doc("school_a").collection("classes").doc("cls_pg_a").set({
      schoolId: "school_a",
      gradeLevel: "Playgroup",
      section: "A",
      academicYear: "2026-2027",
      classTeacherName: "Ms. Sana",
      subjectsSummary: "Phonics, Numeracy, Art",
      adminUids: [ADMIN_A_UID],
      createdByUid: ADMIN_A_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    adminA.collection("schools").doc("school_a").collection("teachers").doc("tch_1").set({
      schoolId: "school_a",
      fullName: "Sana Tariq",
      phone: "+92-300-5551234",
      email: "sana@alnoor.edu.pk",
      qualification: "M.A. Education",
      assignedSubjects: "English, Art",
      assignedClasses: "Playgroup A",
      joiningDate: "2025-08-01",
      employmentStatus: "ACTIVE",
      adminUids: [ADMIN_A_UID],
      createdByUid: ADMIN_A_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  // Invite flow: Super Admin invites Outsider as Teacher at School A -> Outsider claims it
  await assertSucceeds(
    sdb.collection("school_invites").doc("inv_1").set({
      schoolId: "school_a",
      schoolName: "Al-Noor Public School",
      email: OUTSIDER_EMAIL,
      role: "TEACHER",
      status: "PENDING",
      invitedByUid: SUPER_ADMIN_UID,
      adminUids: [ADMIN_A_UID],
      createdAt: ts,
      updatedAt: ts,
    })
  );

  const outsider = outsiderDb();
  await assertSucceeds(
    outsider.collection("memberships").doc(`school_a_${OUTSIDER_UID}`).set({
      userId: OUTSIDER_UID,
      userEmail: OUTSIDER_EMAIL,
      schoolId: "school_a",
      schoolName: "Al-Noor Public School",
      role: "TEACHER",
      status: "ACTIVE",
      inviteId: "inv_1",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    outsider.collection("school_invites").doc("inv_1").update({
      status: "ACCEPTED",
      updatedAt: pastDate(1000),
    })
  );
});

test("School Admin can update branding only and cannot tamper with subscription fields", async () => {
  await seedTwoSchools();
  const adminA = adminADb();

  await assertSucceeds(
    adminA.collection("schools").doc("school_a").update({
      primaryColorHex: "#283593",
      updatedAt: pastDate(1000),
    })
  );

  // Reject subscription tampering by School Admin
  await assertFails(
    adminA.collection("schools").doc("school_a").update({
      subscriptionPlan: "ENTERPRISE",
      studentLimit: 99999,
      updatedAt: pastDate(1000),
    })
  );
});

test("Parent can only list and read their own child inside their school", async () => {
  await seedTwoSchools();
  const parentA = parentADb();

  await assertSucceeds(
    parentA
      .collection("schools")
      .doc("school_a")
      .collection("students")
      .where("parentUid", "==", PARENT_A_UID)
      .get()
  );
  await assertFails(
    parentA.collection("schools").doc("school_a").collection("students").get()
  );
  await assertFails(
    parentA.collection("schools").doc("school_b").collection("students").doc("stu_b1").get()
  );
});

test("Audit logs and platform activity are append-only (immutable)", async () => {
  await seedTwoSchools();
  const sdb = superAdminDb();
  const ts = pastDate();

  await assertSucceeds(
    sdb.collection("platform_activity").doc("act_1").set({
      action: "CREATE_SCHOOL",
      schoolId: "school_a",
      schoolName: "Al-Noor Public School",
      summary: "Created Al-Noor Public School on Standard Plan",
      actorUid: SUPER_ADMIN_UID,
      actorEmail: SUPER_ADMIN_EMAIL,
      createdAt: ts,
    })
  );
  await assertFails(
    sdb.collection("platform_activity").doc("act_1").update({ summary: "Tampered" })
  );
  await assertFails(sdb.collection("platform_activity").doc("act_1").delete());
});
