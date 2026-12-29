/**
 * 어시스턴트 식단 쓰기(addMealFromAssistant.js) 검증.
 *
 * Cloud Functions·Firestore·Secret Manager 를 부르지 않는다. 가짜 req/res/Firestore 로
 * 인증(상수 시간 비교 포함), 입력 검증, 계정·문서 경로 고정, merge·append 규칙, 초안 생성,
 * 분석 결과가 있는 날의 needsReanalysis 판정을 확인한다.
 */
const test = require("node:test");
const assert = require("node:assert/strict");

process.env.GCLOUD_PROJECT = process.env.GCLOUD_PROJECT || "demo";
process.env.FIREBASE_CONFIG =
    process.env.FIREBASE_CONFIG || JSON.stringify({ projectId: "demo" });

const {
    handleAddMeal,
    appendEntry,
    seoulToday,
    isValidDateString,
    ALLOWED_UID,
    MAX_TEXT_CHARS,
    MAX_ITEMS,
    MAX_ITEM_CHARS,
    MAX_MEAL_CHARS,
    MAX_REMARK_CHARS
} = require("../addMealFromAssistant");

const KEY = "test-write-key-1234";
const TODAY_NOW = () => new Date("2026-12-29T01:00:00Z"); // 한국 2026-12-29 10:00

function fakeReq({ method = "POST", body = {}, key = null, headers } = {}) {
    const h = { ...(headers || {}) };
    if (key !== null) h.authorization = `Bearer ${key}`;
    return {
        method,
        body,
        headers: h,
        get: (name) => {
            const found = Object.keys(h).find((k) => k.toLowerCase() === name.toLowerCase());
            return found ? h[found] : undefined;
        }
    };
}

function fakeRes() {
    const res = { statusCode: null, body: null, headers: {} };
    res.status = (code) => { res.statusCode = code; return res; };
    res.json = (payload) => { res.body = payload; return res; };
    res.set = (k, v) => { res.headers[k] = v; return res; };
    return res;
}

function fakeDb(initial = null) {
    const store = { existing: initial ? { ...initial } : null };
    const writes = [];
    const reads = [];

    function makeDoc(segments) {
        return {
            path: segments.join("/"),
            collection: (name) => makeCollection([...segments, name])
        };
    }
    function makeCollection(segments) {
        return { doc: (id) => makeDoc([...segments, id]) };
    }

    return {
        store,
        writes,
        reads,
        collection: (name) => makeCollection([name]),
        async runTransaction(fn) {
            const tx = {
                async get(ref) {
                    reads.push(ref.path);
                    return {
                        exists: store.existing !== null,
                        data: () => (store.existing ? { ...store.existing } : undefined)
                    };
                },
                set(ref, data, options) {
                    writes.push({ path: ref.path, data, options });
                    if (options && options.merge && store.existing) {
                        store.existing = { ...store.existing, ...data };
                    } else {
                        store.existing = { ...data };
                    }
                }
            };
            return fn(tx);
        }
    };
}

async function call({
    body,
    key = KEY,
    method = "POST",
    existing = null,
    env = { ASSISTANT_WRITE_KEY: KEY },
    now = TODAY_NOW,
    headers
} = {}) {
    const db = fakeDb(existing);
    const res = fakeRes();
    await handleAddMeal(fakeReq({ method, body, key, headers }), res, { db, env, now });
    return { res, db };
}

const validBody = () => ({ date: "2026-12-29", meal: "dinner", text: "삼겹살 200g" });

test("인증 — ASSISTANT_WRITE_KEY Bearer 만 통과한다", async (t) => {
    await t.test("토큰이 없으면 401, 아무것도 쓰지 않는다", async () => {
        const { res, db } = await call({ body: validBody(), key: null });
        assert.equal(res.statusCode, 401);
        assert.equal(res.body.error, "unauthorized");
        assert.equal(db.writes.length, 0);
    });

    await t.test("틀린 키는 401 (길이가 달라도 예외 없이 거절)", async () => {
        for (const key of ["wrong", "x".repeat(200), `${KEY}-extra`]) {
            const { res, db } = await call({ body: validBody(), key });
            assert.equal(res.statusCode, 401, `key=${key.slice(0, 20)}`);
            assert.equal(res.body.error, "unauthorized");
            assert.equal(db.writes.length, 0);
        }
    });

    await t.test("Bearer 접두사가 아니면 401", async () => {
        const { res } = await call({ body: validBody(), key: null, headers: { authorization: `Basic ${KEY}` } });
        assert.equal(res.statusCode, 401);
    });

    await t.test("시크릿이 비어 있으면 키가 맞아도 막는다(빈 키 통과 없음)", async () => {
        for (const env of [{}, { ASSISTANT_WRITE_KEY: "" }, { ASSISTANT_WRITE_KEY: "   " }]) {
            const { res, db } = await call({ body: validBody(), key: null, env });
            assert.equal(res.statusCode, 500);
            assert.equal(res.body.error, "server_misconfigured");
            assert.equal(db.writes.length, 0);
        }
    });

    await t.test("시크릿이 비어 있으면 맞는 키를 보내도 막는다", async () => {
        const { res } = await call({ body: validBody(), key: KEY, env: { ASSISTANT_WRITE_KEY: "" } });
        assert.equal(res.statusCode, 500);
    });

    await t.test("맞는 키는 통과한다", async () => {
        const { res } = await call({ body: validBody(), key: KEY });
        assert.equal(res.statusCode, 200);
        assert.equal(res.body.ok, true);
    });
});

test("메서드 — POST 만 받는다", async () => {
    for (const method of ["GET", "PUT", "PATCH", "DELETE"]) {
        const { res, db } = await call({ method, body: validBody() });
        assert.equal(res.statusCode, 405, method);
        assert.equal(res.headers.Allow, "POST");
        assert.equal(db.writes.length, 0);
    }
});

test("입력 검증 — 허용한 필드와 값만 받는다", async (t) => {
    const badBodies = [
        ["본문이 없다", null],
        ["배열", [validBody()]],
        ["문자열", "hello"],
        ["허용하지 않은 필드 uid", { ...validBody(), uid: "other" }],
        ["허용하지 않은 필드 collection", { ...validBody(), collection: "users" }],
        ["허용하지 않은 필드 path", { ...validBody(), path: "x/y" }],
        ["허용하지 않은 필드 breakfast", { date: "2026-12-29", breakfast: "떡" }],
        ["날짜 형식", { date: "2026-12-9", meal: "lunch", text: "김밥" }],
        ["날짜 형식 점 없음", { date: "20261229", meal: "lunch", text: "김밥" }],
        ["날짜 숫자", { date: 20261229, meal: "lunch", text: "김밥" }],
        ["없는 날짜 2월 30일", { date: "2026-02-30", meal: "lunch", text: "김밥" }],
        ["날짜 범위 밖", { date: "1999-12-31", meal: "lunch", text: "김밥" }],
        ["경로가 섞인 날짜", { date: "2026-12-29/../x", meal: "lunch", text: "김밥" }],
        ["끼니 없음", { date: "2026-12-29", text: "김밥" }],
        ["끼니 이름", { date: "2026-12-29", meal: "brunch", text: "김밥" }],
        ["끼니 숫자", { date: "2026-12-29", meal: 1, text: "김밥" }],
        ["대상 이름 workout", { date: "2026-12-30", meal: "workout", text: "복싱" }],
        ["운동에 허용하지 않은 필드 uid", { date: "2026-12-30", meal: "exercise", text: "복싱", uid: "other" }],
        ["운동 text 없음", { date: "2026-12-30", meal: "exercise" }],
        ["text·items 둘 다 없음", { date: "2026-12-29", meal: "lunch" }],
        ["text 빈 문자열", { date: "2026-12-29", meal: "lunch", text: "   " }],
        ["text 숫자", { date: "2026-12-29", meal: "lunch", text: 123 }],
        ["text 너무 김", { date: "2026-12-29", meal: "lunch", text: "가".repeat(MAX_TEXT_CHARS + 1) }],
        ["items 배열 아님", { date: "2026-12-29", meal: "lunch", items: "김밥" }],
        ["items 빈 배열", { date: "2026-12-29", meal: "lunch", items: [] }],
        ["items 항목 수 초과", { date: "2026-12-29", meal: "lunch", items: Array.from({ length: MAX_ITEMS + 1 }, (_, i) => `음식${i}`) }],
        ["items 항목 숫자", { date: "2026-12-29", meal: "lunch", items: ["김밥", 2] }],
        ["items 항목 빈 글", { date: "2026-12-29", meal: "lunch", items: ["김밥", "  "] }],
        ["items 항목 너무 김", { date: "2026-12-29", meal: "lunch", items: ["가".repeat(MAX_ITEM_CHARS + 1)] }],
        ["mode 이름", { ...validBody(), mode: "delete" }],
        ["remark 빈 글", { ...validBody(), remark: "  " }],
        ["remark 숫자", { ...validBody(), remark: 42 }],
        ["remark 너무 김", { ...validBody(), remark: "가".repeat(MAX_REMARK_CHARS + 1) }]
    ];

    for (const [label, body] of badBodies) {
        await t.test(`${label} → 400`, async () => {
            const { res, db } = await call({ body });
            assert.equal(res.statusCode, 400, label);
            assert.equal(res.body.ok, false);
            assert.equal(res.body.error, "invalid_request");
            assert.equal(db.reads.length, 0);
            assert.equal(db.writes.length, 0);
        });
    }
});

test("날짜 — 없으면 한국 시간 오늘, 자정을 넘긴 UTC 도 한국 날짜를 쓴다", async () => {
    const a = await call({ body: { meal: "lunch", text: "김밥" } });
    assert.equal(a.res.statusCode, 200);
    assert.equal(a.res.body.date, "2026-12-29");
    assert.equal(a.db.writes[0].path, `users/${ALLOWED_UID}/settlements/2026-12-29`);

    // UTC 16:00 은 한국 다음 날 01:00
    const lateUtc = () => new Date("2026-12-29T16:00:00Z");
    const b = await call({ body: { meal: "lunch", text: "김밥" }, now: lateUtc });
    assert.equal(b.res.statusCode, 200);
    assert.equal(b.res.body.date, "2026-12-30");
    assert.equal(b.db.writes[0].path, `users/${ALLOWED_UID}/settlements/2026-12-30`);

    // 한국 2026-12-29 23:59
    const beforeMidnight = () => new Date("2026-12-29T14:59:00Z");
    assert.equal(seoulToday(beforeMidnight()), "2026-12-29");

    assert.equal(isValidDateString("2024-02-29"), true); // 윤년
    assert.equal(isValidDateString("2026-02-29"), false);
    assert.equal(isValidDateString("2026-13-01"), false);
});

test("날짜 — 미래 날짜도 그 날짜 문서에 쓴다", async () => {
    for (const date of ["2026-12-30", "2027-01-15"]) {
        const { res, db } = await call({ body: { date, meal: "lunch", text: "김밥" } });
        assert.equal(res.statusCode, 200, date);
        assert.equal(res.body.date, date);
        assert.equal(res.body.created, true);
        assert.equal(db.writes.length, 1);
        assert.equal(db.writes[0].path, `users/${ALLOWED_UID}/settlements/${date}`);
    }
});

test("새 기록 — 분석 전 초안 상태로 만들고 지정한 끼니 글만 채운다", async () => {
    const { res, db } = await call({ body: { date: "2026-12-29", meal: "dinner", text: "삼겹살 200g, 소주 2잔" } });
    assert.equal(res.statusCode, 200);
    assert.equal(res.body.ok, true);
    assert.equal(res.body.created, true);
    assert.equal(res.body.meal, "dinner");
    assert.equal(res.body.before, "");
    assert.equal(res.body.after, "삼겹살 200g, 소주 2잔");
    assert.equal(res.body.needsReanalysis, false);
    assert.equal(res.body.finalized, false);
    assert.equal(res.body.path, `users/${ALLOWED_UID}/settlements/2026-12-29`);
    assert.equal(res.body.remark, undefined);

    assert.equal(db.reads.length, 1);
    assert.equal(db.reads[0], `users/${ALLOWED_UID}/settlements/2026-12-29`);
    assert.equal(db.writes.length, 1);
    const write = db.writes[0];
    assert.equal(write.path, `users/${ALLOWED_UID}/settlements/2026-12-29`);
    assert.deepEqual(write.options, { merge: true });

    const d = write.data;
    assert.equal(d.date, "2026-12-29");
    assert.equal(d.dinner, "삼겹살 200g, 소주 2잔");
    assert.equal(d.breakfast, "");
    assert.equal(d.lunch, "");
    assert.equal(d.snack, "");
    assert.equal(d.remark, "");
    assert.equal(d.exercise, "");
    assert.equal(d.hasExercise, false);
    assert.equal(d.finalized, false);
    assert.equal(d.analyzing, false);
    assert.equal(d.analysisResult, "");
    assert.equal(d.netCalories, 0);
    assert.equal(d.bmr, 0);
    assert.equal(d.male, true);
    assert.deepEqual(d.tags, []);
    assert.deepEqual(d.details, []);
    assert.equal("analysisDetail" in d, false);
    // 함부로 더 쓴 필드가 없는지: 초안 기본값 29개 + date 뿐(끼니는 기본값 안에 있다)
    assert.equal(Object.keys(d).length, 30);
});

test("기존 초안 — 대상 끼니 글만 merge 로 이어 붙이고 다른 필드는 안 건드린다", async () => {
    const existing = {
        date: "2026-12-29",
        breakfast: "떡 1개",
        lunch: "",
        dinner: "",
        snack: "",
        exercise: "",
        remark: "기존 비고",
        steps: 3210,
        finalized: false,
        analyzing: false,
        analysisResult: ""
    };
    const { res, db } = await call({ body: { date: "2026-12-29", meal: "lunch", items: ["김밥", "계란"] }, existing });
    assert.equal(res.statusCode, 200);
    assert.equal(res.body.created, false);
    assert.equal(res.body.before, "");
    assert.equal(res.body.after, "김밥, 계란");
    assert.equal(res.body.needsReanalysis, false);

    assert.equal(db.writes.length, 1);
    assert.deepEqual(db.writes[0].data, { lunch: "김밥, 계란" });
    assert.deepEqual(db.writes[0].options, { merge: true });
    const stored = db.store.existing;
    assert.equal(stored.breakfast, "떡 1개");
    assert.equal(stored.steps, 3210);
    assert.equal(stored.remark, "기존 비고");
    assert.equal(stored.finalized, false);
});

test("이미 있는 글 — 기본은 append, 기존 글 끝의 쉼표·공백은 정리한다", async () => {
    const existing = { date: "2026-12-29", lunch: "떡 1개, 프로틴밀  ", finalized: false, analysisResult: "" };
    const { res, db } = await call({ body: { date: "2026-12-29", meal: "lunch", text: "김밥" }, existing });
    assert.equal(res.body.before, "떡 1개, 프로틴밀  ");
    assert.equal(res.body.after, "떡 1개, 프로틴밀, 김밥");
    assert.equal(db.writes[0].data.lunch, "떡 1개, 프로틴밀, 김밥");

    const commaEnd = { date: "2026-12-29", lunch: "떡 1개,", finalized: false };
    const r2 = await call({ body: { date: "2026-12-29", meal: "lunch", text: "김밥" }, existing: commaEnd });
    assert.equal(r2.res.body.after, "떡 1개, 김밥");
});

test("이미 분석한 날 — 분석 결과는 그대로 두고 다시 분석이 필요하다고 알린다", async () => {
    const existing = {
        date: "2026-12-28",
        breakfast: "프로틴밀",
        lunch: "",
        dinner: "파스타",
        snack: "",
        remark: "",
        finalized: true,
        analyzing: false,
        analysisResult: "📋 오늘의 영양 분석 리포트",
        analysisDetail: { bmr: 1630, meals: { breakfast: [{ name: "프로틴밀", kcal: 210 }] } },
        netCalories: -913,
        breakfastKcal: 210,
        bmr: 1630
    };
    const { res, db } = await call({ body: { date: "2026-12-28", meal: "breakfast", items: ["사과", "바나나"] }, existing });
    assert.equal(res.statusCode, 200);
    assert.equal(res.body.created, false);
    assert.equal(res.body.after, "프로틴밀, 사과, 바나나");
    assert.equal(res.body.needsReanalysis, true);
    assert.equal(res.body.finalized, true);

    // 대상 끼니 하나만 쓴다. analysisResult·analysisDetail·netCalories 는 건드리지 않는다
    assert.deepEqual(db.writes[0].data, { breakfast: "프로틴밀, 사과, 바나나" });
    const stored = db.store.existing;
    assert.equal(stored.analysisResult, "📋 오늘의 영양 분석 리포트");
    assert.equal(stored.netCalories, -913);
    assert.equal(stored.analysisDetail.bmr, 1630);
    assert.equal(stored.finalized, true);
});

test("분석 결과가 있는데 finalized 가 없어도 analysisResult 가 있으면 다시 분석이 필요하다", async () => {
    const existing = { date: "2026-12-27", lunch: "김밥", analysisResult: "옛 리포트" };
    const { res } = await call({ body: { date: "2026-12-27", meal: "lunch", text: "라면" }, existing });
    assert.equal(res.body.needsReanalysis, true);
    assert.equal(res.body.finalized, false);
});

test("mode: replace — 기존 글을 새 글로 바꾼다", async () => {
    const existing = { date: "2026-12-29", lunch: "떡1개, 프로틴밀", remark: "기존 비고", finalized: false };
    const { res, db } = await call({
        body: { date: "2026-12-29", meal: "lunch", text: "김밥", mode: "replace", remark: "새 비고" },
        existing
    });
    assert.equal(res.statusCode, 200);
    assert.equal(res.body.mode, "replace");
    assert.equal(res.body.before, "떡1개, 프로틴밀");
    assert.equal(res.body.after, "김밥");
    assert.equal(res.body.remark, "새 비고");
    assert.deepEqual(db.writes[0].data, { lunch: "김밥", remark: "새 비고" });
});

test("remark — 주면 같은 규칙으로 비고에 덧붙인다", async () => {
    const existing = { date: "2026-12-29", dinner: "", remark: "저녁 둘이 먹음", finalized: false };
    const { res, db } = await call({ body: { date: "2026-12-29", meal: "dinner", text: "치킨", remark: "반만 먹음" }, existing });
    assert.equal(res.body.remark, "저녁 둘이 먹음, 반만 먹음");
    assert.deepEqual(db.writes[0].data, { dinner: "치킨", remark: "저녁 둘이 먹음, 반만 먹음" });

    // 새 기록에 remark 를 주면 remark 에 그대로 들어간다
    const fresh = await call({ body: { date: "2026-12-29", meal: "dinner", text: "치킨", remark: "반만 먹음" } });
    assert.equal(fresh.res.body.remark, "반만 먹음");
    assert.equal(fresh.db.writes[0].data.remark, "반만 먹음");
});

test("text 와 items — 순서대로 합치고 제어문자·앞뒤 공백을 정리한다", async () => {
    const { res, db } = await call({
        body: { date: "2026-12-29", meal: "lunch", text: "  회식\u0000 ", items: [" 삼겹살 200g ", "소주\t2잔"] }
    });
    assert.equal(res.statusCode, 200);
    assert.equal(res.body.added, "회식, 삼겹살 200g, 소주\t2잔");
    assert.equal(db.writes[0].data.lunch, "회식, 삼겹살 200g, 소주\t2잔");
});

test("합친 결과가 상한을 넘으면 400, 아무것도 쓰지 않는다", async () => {
    const existing = { date: "2026-12-29", lunch: "가".repeat(MAX_MEAL_CHARS - 10), finalized: false };
    const { res, db } = await call({ body: { date: "2026-12-29", meal: "lunch", text: "나".repeat(20) }, existing });
    assert.equal(res.statusCode, 400);
    assert.equal(res.body.error, "invalid_request");
    assert.equal(db.writes.length, 0);
    assert.equal(db.store.existing.lunch.length, MAX_MEAL_CHARS - 10);
});

test("appendEntry 단위 규칙", () => {
    assert.equal(appendEntry("", "김밥"), "김밥");
    assert.equal(appendEntry(undefined, "김밥"), "김밥");
    assert.equal(appendEntry("  ", "김밥"), "김밥");
    assert.equal(appendEntry("떡", "김밥"), "떡, 김밥");
    assert.equal(appendEntry("떡, ", "김밥"), "떡, 김밥");
    assert.equal(appendEntry("떡\n", "김밥"), "떡, 김밥");
});

test("운동 — meal: exercise 로 운동 칸을 새 기록에 쓰고 hasExercise 를 true 로 맞춘다", async () => {
    const { res, db } = await call({ body: { date: "2026-12-30", meal: "exercise", text: "불독복싱 1시간" } });
    assert.equal(res.statusCode, 200);
    assert.equal(res.body.ok, true);
    assert.equal(res.body.meal, "exercise");
    assert.equal(res.body.created, true);
    assert.equal(res.body.before, "");
    assert.equal(res.body.after, "불독복싱 1시간");
    assert.equal(res.body.added, "불독복싱 1시간");
    assert.equal(res.body.hasExercise, true);
    assert.equal(res.body.needsReanalysis, false);
    assert.equal(res.body.path, `users/${ALLOWED_UID}/settlements/2026-12-30`);

    assert.equal(db.writes.length, 1);
    assert.deepEqual(db.writes[0].options, { merge: true });
    const d = db.writes[0].data;
    assert.equal(d.exercise, "불독복싱 1시간");
    assert.equal(d.hasExercise, true);
    assert.equal(d.breakfast, "");
    assert.equal(d.lunch, "");
    assert.equal(d.dinner, "");
    assert.equal(d.snack, "");
    assert.equal(d.finalized, false);
    assert.equal(d.analysisResult, "");
    assert.equal(d.exerciseKcal, 0);
    // 초안 기본값 29개 + date 뿐(운동 칸은 기본값 안에 있다)
    assert.equal(Object.keys(d).length, 30);
});

test("운동 — 기존 기록에는 exercise 와 hasExercise 만 merge 로 바꾸고 다른 필드는 안 건드린다", async () => {
    const existing = {
        date: "2026-12-30",
        breakfast: "프로틴밀",
        lunch: "김밥",
        dinner: "",
        snack: "",
        exercise: "달리기 30분",
        remark: "",
        hasExercise: false,
        finalized: false,
        analysisResult: "",
        steps: 5000
    };
    const { res, db } = await call({ body: { date: "2026-12-30", meal: "exercise", text: "불독복싱 1시간" }, existing });
    assert.equal(res.statusCode, 200);
    assert.equal(res.body.created, false);
    assert.equal(res.body.before, "달리기 30분");
    assert.equal(res.body.after, "달리기 30분, 불독복싱 1시간");
    assert.equal(res.body.hasExercise, true);
    assert.equal(res.body.needsReanalysis, false);

    assert.equal(db.writes.length, 1);
    assert.deepEqual(db.writes[0].data, { exercise: "달리기 30분, 불독복싱 1시간", hasExercise: true });
    assert.deepEqual(db.writes[0].options, { merge: true });
    const stored = db.store.existing;
    assert.equal(stored.breakfast, "프로틴밀");
    assert.equal(stored.lunch, "김밥");
    assert.equal(stored.steps, 5000);
    assert.equal(stored.hasExercise, true);
});

test("운동 — mode: replace 는 운동 칸을 새 글로 바꾸고 hasExercise 는 true 로 유지한다", async () => {
    const existing = { date: "2026-12-30", exercise: "달리기", hasExercise: true, finalized: false };
    const { res, db } = await call({ body: { date: "2026-12-30", meal: "exercise", text: "수영 1시간", mode: "replace" }, existing });
    assert.equal(res.statusCode, 200);
    assert.equal(res.body.before, "달리기");
    assert.equal(res.body.after, "수영 1시간");
    assert.equal(res.body.hasExercise, true);
    assert.deepEqual(db.writes[0].data, { exercise: "수영 1시간", hasExercise: true });
});

test("운동 — 이미 분석한 날에도 분석 결과는 두고 다시 분석이 필요하다고 알린다", async () => {
    const existing = {
        date: "2026-12-28",
        exercise: "",
        hasExercise: false,
        finalized: true,
        analysisResult: "📋 오늘의 영양 분석 리포트",
        analysisDetail: { bmr: 1630, exercises: [] },
        netCalories: -913,
        exerciseKcal: 0
    };
    const { res, db } = await call({ body: { date: "2026-12-28", meal: "exercise", items: ["불독복싱", "러닝 30분"] }, existing });
    assert.equal(res.statusCode, 200);
    assert.equal(res.body.needsReanalysis, true);
    assert.equal(res.body.finalized, true);
    assert.equal(res.body.after, "불독복싱, 러닝 30분");
    assert.equal(res.body.hasExercise, true);

    assert.deepEqual(db.writes[0].data, { exercise: "불독복싱, 러닝 30분", hasExercise: true });
    const stored = db.store.existing;
    assert.equal(stored.analysisResult, "📋 오늘의 영양 분석 리포트");
    assert.equal(stored.netCalories, -913);
    assert.equal(stored.analysisDetail.bmr, 1630);
    assert.equal(stored.finalized, true);
    assert.equal(stored.exerciseKcal, 0);
});

test("운동 — 합친 결과가 상한을 넘으면 400, 아무것도 쓰지 않는다", async () => {
    const existing = { date: "2026-12-30", exercise: "가".repeat(MAX_MEAL_CHARS - 10), hasExercise: true, finalized: false };
    const { res, db } = await call({ body: { date: "2026-12-30", meal: "exercise", text: "나".repeat(20) }, existing });
    assert.equal(res.statusCode, 400);
    assert.equal(res.body.error, "invalid_request");
    assert.equal(db.writes.length, 0);
    assert.equal(db.store.existing.exercise.length, MAX_MEAL_CHARS - 10);
});

test("문서 경로는 항상 고정된 한 계정·settlements 아래다", async () => {
    for (const [date, meal] of [["2026-12-29", "breakfast"], ["2025-05-23", "snack"], ["2026-01-01", "lunch"]]) {
        const { db } = await call({ body: { date, meal, text: "음식" } });
        assert.equal(db.writes.length, 1);
        assert.equal(db.writes[0].path, `users/${ALLOWED_UID}/settlements/${date}`);
        assert.ok(db.writes[0].path.startsWith("users/SrHePU7wmTZf2NjpjyQLb7NPFZY2/settlements/"));
    }
});
