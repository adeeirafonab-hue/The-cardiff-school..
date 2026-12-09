/**
 * The Cardiff School — Free Online Cloud Backend (Google Apps Script + Google Sheets)
 *
 * Deployment steps (takes ~30 seconds):
 * 1. Open https://sheets.new to create a Google Sheet named "The Cardiff School Database".
 * 2. Click Extensions -> Apps Script, delete any default code, and paste this entire file.
 * 3. Click Deploy -> New deployment -> Web app:
 *    - Execute as: Me
 *    - Who has access: Anyone
 * 4. Copy the Web App URL (https://script.google.com/macros/s/.../exec) and paste it into
 *    The Cardiff School app -> Cloud Backend Settings.
 */

const SHEETS = {
  users: ["userId", "displayName", "email", "role", "approvalStatus", "blocked", "linkedEnrollmentId", "phone", "subject", "designation", "faceLocked", "faceSignature", "updatedAt"],
  school_config: ["id", "schoolId", "bannerTitle", "bannerMessage", "bannerActive", "latestAppVersionCode", "latestAppVersionName", "updateNotes", "forceUpdateBanner", "tuitionFeePerTerm", "transportFeePerTerm", "annualCharges", "updatedBy", "updatedAt"],
  faculty: ["id", "schoolId", "ownerId", "name", "designation", "subject", "qualification", "experienceYears", "onLeaveToday", "updatedAt"],
  notices: ["id", "schoolId", "authorId", "authorName", "authorRole", "title", "body", "category", "targetRole", "updatedAt"],
  homework: ["id", "schoolId", "teacherUid", "teacherName", "className", "subject", "title", "description", "dueDate", "updatedAt"],
  academic_schedules: ["id", "schoolId", "authorUid", "className", "pastClass", "nextClass", "pastSubjects", "currentSubjects", "upcomingSyllabus", "timetableSummary", "updatedAt"],
  teacher_leaves: ["id", "schoolId", "teacherUid", "teacherName", "subject", "leaveType", "fromDate", "toDate", "daysCount", "reason", "status", "reviewedBy", "reviewNote", "updatedAt"],
  teacher_attendance: ["id", "schoolId", "teacherUid", "teacherName", "dateKey", "checkInTimeText", "faceConfidence", "faceVerified", "status", "updatedAt"],
  student_attendance: ["id", "schoolId", "teacherUid", "memberUids", "studentEnrollmentId", "studentName", "className", "dateKey", "present", "remarks", "updatedAt"],
  exam_marks: ["id", "schoolId", "teacherUid", "memberUids", "studentEnrollmentId", "studentName", "className", "subject", "examName", "marksObtained", "maxMarks", "grade", "remarks", "updatedAt"],
  fee_records: ["id", "schoolId", "parentUid", "memberUids", "studentEnrollmentId", "studentName", "className", "termLabel", "totalFee", "paidAmount", "pendingBalance", "lastPaymentAmount", "feeAlertTriggered", "updatedAt"],
  admissions: ["id", "schoolId", "parentUid", "studentName", "parentName", "phone", "email", "applyingForClass", "previousSchool", "address", "dob", "status", "updatedAt"]
};

function getOrCreateSheet(name) {
  const ss = SpreadsheetApp.getActiveSpreadsheet();
  let sheet = ss.getSheetByName(name);
  if (!sheet) {
    sheet = ss.insertSheet(name);
    sheet.appendRow(SHEETS[name]);
  } else if (sheet.getLastRow() === 0) {
    sheet.appendRow(SHEETS[name]);
  }
  return sheet;
}

function readRows(name) {
  const sheet = getOrCreateSheet(name);
  const values = sheet.getDataRange().getValues();
  if (values.length <= 1) return [];
  const headers = values[0];
  return values.slice(1).map(row => {
    const obj = {};
    headers.forEach((h, i) => {
      let val = row[i];
      if (val === "true") val = true;
      if (val === "false") val = false;
      obj[h] = val;
    });
    return obj;
  });
}

function upsertRow(name, keyCol, record) {
  const sheet = getOrCreateSheet(name);
  const headers = SHEETS[name];
  const values = sheet.getDataRange().getValues();
  const keyIdx = headers.indexOf(keyCol);
  record.updatedAt = new Date().toISOString();
  const rowData = headers.map(h => {
    const v = record[h];
    if (Array.isArray(v)) return v.join(",");
    return v === undefined || v === null ? "" : v;
  });
  for (let r = 1; r < values.length; r++) {
    if (String(values[r][keyIdx]) === String(record[keyCol])) {
      sheet.getRange(r + 1, 1, 1, headers.length).setValues([rowData]);
      return;
    }
  }
  sheet.appendRow(rowData);
}

function updateFields(name, keyCol, keyVal, patch) {
  const rows = readRows(name);
  const existing = rows.find(r => String(r[keyCol]) === String(keyVal));
  if (!existing) return false;
  upsertRow(name, keyCol, Object.assign({}, existing, patch));
  return true;
}

function jsonOut(obj) {
  return ContentService.createTextOutput(JSON.stringify(obj))
    .setMimeType(ContentService.MimeType.JSON);
}

function doGet(e) {
  const action = (e && e.parameter && e.parameter.action) || "sync";
  if (action === "ping") {
    return jsonOut({ ok: true, message: "The Cardiff School Google Sheets Cloud Connected" });
  }
  const configs = readRows("school_config");
  return jsonOut({
    ok: true,
    users: readRows("users"),
    schoolConfig: configs.length ? configs[0] : null,
    faculty: readRows("faculty"),
    notices: readRows("notices").reverse(),
    homework: readRows("homework").reverse(),
    academicSchedules: readRows("academic_schedules"),
    teacherLeaves: readRows("teacher_leaves").reverse(),
    teacherAttendance: readRows("teacher_attendance").reverse(),
    studentAttendance: readRows("student_attendance").reverse(),
    examMarks: readRows("exam_marks").reverse(),
    feeRecords: readRows("fee_records").reverse(),
    admissions: readRows("admissions").reverse()
  });
}

function doPost(e) {
  const data = JSON.parse(e.postData.contents);
  const action = data.action;
  switch (action) {
    case "registerUser":
      upsertRow("users", "userId", data);
      break;
    case "updateEnrollmentLink":
      updateFields("users", "userId", data.userId, { linkedEnrollmentId: data.linkedEnrollmentId, phone: data.phone });
      break;
    case "lockTeacherFace":
      updateFields("users", "userId", data.userId, { faceLocked: true, faceSignature: data.faceSignature });
      break;
    case "recordTeacherAttendance":
      upsertRow("teacher_attendance", "id", data);
      break;
    case "submitLeave":
      upsertRow("teacher_leaves", "id", data);
      break;
    case "markStudentAttendance":
      upsertRow("student_attendance", "id", data);
      break;
    case "uploadExamMark":
      upsertRow("exam_marks", "id", data);
      break;
    case "postHomework":
      upsertRow("homework", "id", data);
      break;
    case "postNotice":
      upsertRow("notices", "id", data);
      break;
    case "submitAdmission":
      upsertRow("admissions", "id", data);
      break;
    case "createFeeRecord":
      upsertRow("fee_records", "id", data);
      break;
    case "recordFeePayment":
      updateFields("fee_records", "id", data.id, {
        paidAmount: data.paidAmount,
        pendingBalance: data.pendingBalance,
        lastPaymentAmount: data.lastPaymentAmount,
        feeAlertTriggered: data.feeAlertTriggered
      });
      break;
    case "approveOrRejectTeacher":
      updateFields("users", "userId", data.userId, { approvalStatus: data.approve ? "ACTIVE" : "REJECTED" });
      if (data.approve) {
        upsertRow("faculty", "id", {
          id: "fac_" + data.userId,
          schoolId: data.schoolId,
          ownerId: data.actorUid,
          name: data.displayName || "Faculty Member",
          designation: data.designation || "Subject Teacher",
          subject: data.subject || "General Studies",
          qualification: "B.Ed / Post-Graduate",
          experienceYears: 3,
          onLeaveToday: false
        });
      }
      break;
    case "setUserBlocked":
      updateFields("users", "userId", data.userId, { blocked: !!data.blocked });
      break;
    case "reviewLeave":
      updateFields("teacher_leaves", "id", data.id, {
        status: data.approve ? "APPROVED" : "REJECTED",
        reviewedBy: data.reviewedBy,
        reviewNote: data.reviewNote || (data.approve ? "Leave approved by Principal." : "Leave declined by Principal.")
      });
      if (data.approve) {
        upsertRow("notices", "id", {
          id: "nt_lv_" + Date.now(),
          schoolId: data.schoolId,
          authorId: data.actorUid,
          authorName: data.reviewedBy,
          authorRole: "PRINCIPAL",
          title: "Faculty Leave Notice: " + data.teacherName,
          body: data.teacherName + " (" + data.subject + ") is on leave from " + data.fromDate + " to " + data.toDate + ". Substitute arrangements are active.",
          category: "TEACHER_LEAVE",
          targetRole: "ALL"
        });
      }
      break;
    case "reviewAdmission":
      updateFields("admissions", "id", data.id, { status: data.status });
      break;
    case "publishLiveConfig":
      upsertRow("school_config", "id", Object.assign({ id: "live_settings" }, data));
      break;
    case "seedOfficialSchoolData":
      upsertRow("school_config", "id", {
        id: "live_settings",
        schoolId: data.schoolId,
        bannerTitle: "Admissions Open 2026-27 • The Cardiff School",
        bannerMessage: "Welcome to our Charar-i-Sharief campus portal. Check timetables, fee alerts, and notices live.",
        bannerActive: true,
        latestAppVersionCode: data.currentAppVersionCode || 2,
        latestAppVersionName: data.currentAppVersionName || "1.0.1",
        updateNotes: "Live Google Sheets cloud sync enabled.",
        forceUpdateBanner: false,
        tuitionFeePerTerm: 6500,
        transportFeePerTerm: 2400,
        annualCharges: 3500,
        updatedBy: data.principalName
      });
      upsertRow("faculty", "id", {
        id: "fac_principal",
        schoolId: data.schoolId,
        ownerId: data.actorUid,
        name: data.principalName,
        designation: "Founder & Principal",
        subject: "Leadership & Global Studies",
        qualification: "Ph.D / MBA (UK)",
        experienceYears: 12,
        onLeaveToday: false
      });
      break;
    default:
      return jsonOut({ ok: false, error: "Unknown action: " + action });
  }
  return jsonOut({ ok: true });
}
