/**
 * 어시스턴트가 사용자를 대신해 그날의 식단 글을 적어 넣는 함수.
 *
 * 앱은 분석을 누르기 전까지 적은 글을 Firestore에 저장하지 않는다(분석 결과가 함께 저장된다).
 * 그래서 "점심에 김밥 먹었어"처럼 사용자가 말로 남긴 식단을 앱 화면을 거치지 않고
 * users/{uid}/settlements/{날짜} 에 미리 적어 두려고 만든다. 앱에서는 그날 화면을 열면
 * 적어 둔 글이 입력칸에 채워져 있고, 분석(또는 다시 분석)을 누르면 칼로리가 계산된다.
 *
 * 이 함수는 앱이 아니라 어시스턴트(서버)가 부르므로 Firebase ID 토큰이나 App Check 가 없다.
 * 대신 Secret Manager 의 ASSISTANT_WRITE_KEY 하나만 인증 수단으로 쓰고, 맞으면
 *   - 계정은 ALLOWED_UID 한 명으로 고정
 *   - 날짜 문서는 users/{uid}/settlements/{yyyy-MM-dd} 하나
 *   - 건드리는 필드는 끼니 문자열(breakfast|lunch|dinner|snack), 운동 문자열(exercise),
 *     그에 맞춘 hasExercise, 그리고 remark 뿐
 * 으로 범위를 못박는다. 다른 문서·컬렉션을 고르는 값은 본문에 있어도 400 으로 거절한다.
 * 운동 칸은 meal: "exercise" 로 쓴다. 앱의 운동 칸과 같이 글을 저장할 때 hasExercise 를
 * true 로 맞춘다(MainViewModel.updateField 의 hasExercise = text.isNotBlank()).
 *
 * 기존 문서가 있으면 merge 로 대상 끼니 글만 바꾼다. 이미 분석 결과가 있는 날이면
 * 그 결과(analysisResult·analysisDetail·칼로리)는 지우지 않고 그대로 둔다. 글만 새 내용이
 * 되므로 앱에서 "다시 분석"을 눌러야 숫자가 새 내용에 맞게 바뀐다(응답의 needsReanalysis).
 *
 * ⚠️ 배포 전에 Secret Manager 에 시크릿이 있어야 한다. 없으면 firebase deploy 가 막힌다:
 *   firebase functions:secrets:set ASSISTANT_WRITE_KEY --project daily-net-95d28
 */
const crypto = require("crypto");
const { onRequest } = require("firebase-functions/v2/https");
const admin = require("firebase-admin");

if (admin.apps.length === 0) {
    admin.initializeApp();
}

/** 쓰기를 허용하는 유일한 계정. seok9562@gmail.com 의 Firebase Auth UID */
const ALLOWED_UID = "SrHePU7wmTZf2NjpjyQLb7NPFZY2";

const MEALS = ["breakfast", "lunch", "dinner", "snack"];
/** meal 값으로 고를 수 있는 저장 대상 필드. 운동 칸도 같은 규칙(append/replace·길이 제한)으로 쓴다. */
const WRITABLE_FIELDS = [...MEALS, "exercise"];
const MODES = ["append", "replace"];
const ALLOWED_KEYS = new Set(["date", "meal", "text", "items", "mode", "remark"]);

const MAX_TEXT_CHARS = 1000;
const MAX_REMARK_CHARS = 1000;
const MAX_ITEMS = 30;
const MAX_ITEM_CHARS = 200;
const MAX_MEAL_CHARS = 4000;

/**
 * 분석 전 초안 상태로 새 문서를 만들 때 깔아 두는 값. 앱의 DailyRecordModel 기본값과
 * 실제 저장 문서 모양(0·빈 문자열·false)에 맞춘다. date 와 대상 끼니 글은 호출 쪽에서 채운다.
 */
const NEW_RECORD_DEFAULTS = Object.freeze({
    title: "",
    breakfast: "",
    lunch: "",
    dinner: "",
    snack: "",
    exercise: "",
    remark: "",
    steps: 0,
    stepsManual: false,
    // 앱의 Kotlin 프로퍼티 isMale 은 Firestore 에 male 로 저장된다(실제 문서와 같은 이름).
    male: true,
    netCalories: 0,
    hasExercise: false,
    weight: 0,
    tags: [],
    note: "",
    details: [],
    finalized: false,
    analyzing: false,
    analysisResult: "",
    breakfastKcal: 0,
    lunchKcal: 0,
    dinnerKcal: 0,
    snackKcal: 0,
    exerciseKcal: 0,
    carbGram: 0,
    proteinGram: 0,
    fatGram: 0,
    bmr: 0,
    resultEdited: false
});

class RequestError extends Error {
    constructor(code, message) {
        super(message);
        this.code = code;
        this.status = 400;
    }
}

/** 서울 기준 오늘 날짜(yyyy-MM-dd). 함수 런타임은 UTC 라 그냥 Date 를 쓰면 하루가 9시간 어긋난다. */
function seoulToday(now = new Date()) {
    return new Intl.DateTimeFormat("en-CA", {
        timeZone: "Asia/Seoul",
        year: "numeric",
        month: "2-digit",
        day: "2-digit"
    }).format(now);
}

function isValidDateString(value) {
    if (typeof value !== "string") return false;
    const match = /^(\d{4})-(\d{2})-(\d{2})$/.exec(value);
    if (!match) return false;
    const year = Number(match[1]);
    const month = Number(match[2]);
    const day = Number(match[3]);
    if (year < 2000) return false;
    const date = new Date(Date.UTC(year, month - 1, day));
    return date.getUTCFullYear() === year && date.getUTCMonth() === month - 1 && date.getUTCDate() === day;
}

function headerValue(req, name) {
    if (typeof req.get === "function") {
        const value = req.get(name);
        if (value) return value;
    }
    const headers = req.headers || {};
    const key = Object.keys(headers).find((k) => k.toLowerCase() === name.toLowerCase());
    return key ? headers[key] : "";
}

/**
 * Authorization: Bearer <ASSISTANT_WRITE_KEY> 를 상수 시간으로 비교한다.
 * 길이가 다른 값을 그대로 timingSafeEqual 에 넣으면 예외가 나므로 양쪽을 SHA-256 해시로
 * 같은 32바이트로 만든 뒤 비교한다.
 */
function authorize(req, env) {
    const configured = String((env && env.ASSISTANT_WRITE_KEY) || "").trim();
    if (!configured) {
        // 시크릿이 없으면 막는다(빈 키로 통과시키지 않는다).
        return { ok: false, status: 500, error: "server_misconfigured", message: "ASSISTANT_WRITE_KEY is not configured" };
    }

    const header = String(headerValue(req, "authorization") || "").trim();
    const match = /^Bearer\s+(.+)$/i.exec(header);
    const presented = match ? match[1].trim() : "";
    if (!presented) {
        return { ok: false, status: 401, error: "unauthorized", message: "Bearer token required" };
    }

    const presentedHash = crypto.createHash("sha256").update(presented, "utf8").digest();
    const configuredHash = crypto.createHash("sha256").update(configured, "utf8").digest();
    if (!crypto.timingSafeEqual(presentedHash, configuredHash)) {
        return { ok: false, status: 401, error: "unauthorized", message: "invalid token" };
    }
    return { ok: true };
}

/** 제어문자를 지우고 앞뒤 공백을 정리한다. 줄바꿈·탭은 남긴다(앱 입력칸과 같은 글). */
function cleanText(raw, field, max) {
    if (typeof raw !== "string") throw new RequestError("invalid_request", `${field} must be a string`);
    const cleaned = raw
        .replace(/\r\n?/g, "\n")
        .replace(/[\u0000-\u0008\u000B\u000C\u000E-\u001F\u007F]/g, "")
        .trim();
    if (!cleaned) throw new RequestError("invalid_request", `${field} must not be empty`);
    if (cleaned.length > max) throw new RequestError("invalid_request", `${field} is too long (max ${max} chars)`);
    return cleaned;
}

/**
 * 본문을 검증해 저장할 값만 뽑는다. 허용한 키 밖의 값이 하나라도 있으면 거절한다
 * (다른 문서 경로·다른 계정을 고르려는 시도를 조용히 무시하지 않는다).
 */
function parseMealWrite(rawBody, today) {
    if (!rawBody || typeof rawBody !== "object" || Array.isArray(rawBody)) {
        throw new RequestError("invalid_request", "body must be a JSON object");
    }
    for (const key of Object.keys(rawBody)) {
        if (!ALLOWED_KEYS.has(key)) {
            throw new RequestError("invalid_request", `unknown field: ${key}`);
        }
    }

    let date;
    if (rawBody.date === undefined) {
        date = today;
    } else {
        if (!isValidDateString(rawBody.date)) {
            throw new RequestError("invalid_request", "date must be a valid yyyy-MM-dd");
        }
        date = rawBody.date;
    }

    if (typeof rawBody.meal !== "string" || !WRITABLE_FIELDS.includes(rawBody.meal)) {
        throw new RequestError("invalid_request", "meal must be one of breakfast, lunch, dinner, snack, exercise");
    }
    const meal = rawBody.meal;

    const parts = [];
    if (rawBody.text !== undefined) {
        parts.push(cleanText(rawBody.text, "text", MAX_TEXT_CHARS));
    }
    if (rawBody.items !== undefined) {
        if (!Array.isArray(rawBody.items)) {
            throw new RequestError("invalid_request", "items must be an array of strings");
        }
        if (rawBody.items.length === 0) {
            throw new RequestError("invalid_request", "items must not be empty");
        }
        if (rawBody.items.length > MAX_ITEMS) {
            throw new RequestError("invalid_request", `items is too long (max ${MAX_ITEMS} items)`);
        }
        rawBody.items.forEach((item, index) => {
            parts.push(cleanText(item, `items[${index}]`, MAX_ITEM_CHARS));
        });
    }
    if (parts.length === 0) {
        throw new RequestError("invalid_request", "text or items is required");
    }
    const entry = parts.join(", ");

    let mode = "append";
    if (rawBody.mode !== undefined) {
        if (typeof rawBody.mode !== "string" || !MODES.includes(rawBody.mode)) {
            throw new RequestError("invalid_request", "mode must be append or replace");
        }
        mode = rawBody.mode;
    }

    let remark = null;
    if (rawBody.remark !== undefined) {
        remark = cleanText(rawBody.remark, "remark", MAX_REMARK_CHARS);
    }

    return { date, meal, entry, mode, remark };
}

/** 기존 글 뒤에 ", " 로 이어 붙인다. 앱의 즐겨찾기 추가(FavoriteRank.appendAll)와 같은 구분자다. */
function appendEntry(existing, addition) {
    const base = typeof existing === "string" ? existing.trim().replace(/[\s,]+$/, "") : "";
    if (!base) return addition;
    return `${base}, ${addition}`;
}

async function handleAddMeal(req, res, deps = {}) {
    const env = deps.env || process.env;
    const now = deps.now || (() => new Date());

    if (req.method !== "POST") {
        res.set("Allow", "POST");
        return res.status(405).json({ ok: false, error: "method_not_allowed", message: "use POST" });
    }

    const auth = authorize(req, env);
    if (!auth.ok) {
        if (auth.status >= 500) console.error(`[addMealFromAssistant] ${auth.message}`);
        return res.status(auth.status).json({ ok: false, error: auth.error, message: auth.message });
    }

    let input;
    try {
        input = parseMealWrite(req.body, seoulToday(now()));
    } catch (error) {
        if (error instanceof RequestError) {
            return res.status(error.status).json({ ok: false, error: error.code, message: error.message });
        }
        console.error("[addMealFromAssistant] request parse failed:", error.message);
        return res.status(500).json({ ok: false, error: "invalid_request", message: "failed to read request" });
    }

    const db = deps.db || admin.firestore();
    const ref = db.collection("users").doc(ALLOWED_UID).collection("settlements").doc(input.date);

    try {
        const result = await db.runTransaction(async (tx) => {
            const snap = await tx.get(ref);
            const exists = snap.exists === true;
            const current = exists ? (snap.data() || {}) : {};

            const field = input.meal;
            const isExercise = field === "exercise";
            const beforeMeal = typeof current[field] === "string" ? current[field] : "";
            const afterMeal = input.mode === "replace" ? input.entry : appendEntry(beforeMeal, input.entry);
            if (afterMeal.length > MAX_MEAL_CHARS) {
                throw new RequestError("invalid_request", `${field} would be too long (max ${MAX_MEAL_CHARS} chars)`);
            }

            const update = {};
            if (exists) {
                update[field] = afterMeal;
            } else {
                Object.assign(update, NEW_RECORD_DEFAULTS, { tags: [], details: [] });
                update.date = input.date;
                update[field] = afterMeal;
            }
            // 앱은 운동 칸 글을 저장할 때 hasExercise = text.isNotBlank() 로 맞춘다.
            // 초안 기본값(false)과 기존 문서의 false 를 운동 글을 쓴 날에는 true 로 올린다.
            if (isExercise) {
                update.hasExercise = afterMeal.trim().length > 0;
            }

            const beforeRemark = typeof current.remark === "string" ? current.remark : "";
            let afterRemark = beforeRemark;
            if (input.remark) {
                afterRemark = input.mode === "replace" ? input.remark : appendEntry(beforeRemark, input.remark);
                if (afterRemark.length > MAX_REMARK_CHARS) {
                    throw new RequestError("invalid_request", `remark would be too long (max ${MAX_REMARK_CHARS} chars)`);
                }
                update.remark = afterRemark;
            }

            tx.set(ref, update, { merge: true });

            // 앱은 analysisResult 가 비어 있지 않거나 finalized 면 "다시 분석" 버튼을 보여준다.
            const analyzed = exists && (
                current.finalized === true ||
                (typeof current.analysisResult === "string" && current.analysisResult.trim().length > 0) ||
                current.analysisDetail != null
            );

            return { exists, beforeMeal, afterMeal, beforeRemark, afterRemark, analyzed, finalized: current.finalized === true, hasExercise: isExercise ? update.hasExercise : null };
        });

        const needsReanalysis = result.exists && result.analyzed;
        let message;
        if (!result.exists) {
            message = "저장했습니다. 앱에서 이 날짜를 열고 분석 버튼을 눌러야 칼로리가 계산됩니다.";
        } else if (needsReanalysis) {
            message = "저장했습니다. 기존 분석 결과가 있는 날이라 앱에서 '다시 분석'을 눌러야 칼로리·리포트가 새 내용으로 바뀝니다.";
        } else {
            message = "저장했습니다. 앱에서 분석 버튼을 누르면 칼로리가 계산됩니다.";
        }

        console.log(`[addMealFromAssistant] date=${input.date} meal=${input.meal} mode=${input.mode} created=${!result.exists} needsReanalysis=${needsReanalysis}`);
        const response = {
            ok: true,
            path: `users/${ALLOWED_UID}/settlements/${input.date}`,
            date: input.date,
            meal: input.meal,
            mode: input.mode,
            created: !result.exists,
            added: input.entry,
            before: result.beforeMeal,
            after: result.afterMeal,
            finalized: result.finalized,
            needsReanalysis,
            message
        };
        if (input.remark) response.remark = result.afterRemark;
        if (input.meal === "exercise") response.hasExercise = result.hasExercise === true;
        return res.status(200).json(response);
    } catch (error) {
        if (error instanceof RequestError) {
            return res.status(error.status).json({ ok: false, error: error.code, message: error.message });
        }
        console.error("[addMealFromAssistant] write failed:", error.message);
        return res.status(500).json({ ok: false, error: "write_failed", message: "failed to save meal" });
    }
}

const addMealFromAssistant = onRequest({
    region: "asia-northeast3",
    secrets: ["ASSISTANT_WRITE_KEY"],
    timeoutSeconds: 15
}, (req, res) => handleAddMeal(req, res));

module.exports = {
    addMealFromAssistant,
    handleAddMeal,
    authorize,
    parseMealWrite,
    appendEntry,
    seoulToday,
    isValidDateString,
    ALLOWED_UID,
    MEALS,
    WRITABLE_FIELDS,
    MAX_TEXT_CHARS,
    MAX_ITEMS,
    MAX_ITEM_CHARS,
    MAX_MEAL_CHARS,
    MAX_REMARK_CHARS
};
