/**
 * 칼로리 정확도 시험. 프롬프트나 모델을 고치기 전후에 돌려 숫자로 비교한다.
 *
 *   GEMINI_API_KEY=... npm run bench                    결과를 bench/results/에 저장
 *   GEMINI_API_KEY=... npm run bench -- --compare       직전 결과와 비교
 *   GEMINI_API_KEY=... npm run bench -- --repeat 1      빨리 한 번만
 *   npm run bench -- --dry                              모델을 부르지 않고 흐름만 확인
 *
 * 운영과 **같은 analyzeDiet 코드**를 그대로 부른다. 프롬프트를 베껴 오면 언젠가 어긋나고,
 * 곱셈·나눗셈은 모델이 아니라 서버가 하므로 모델만 재면 사용자가 보는 숫자가 아니다.
 * 바꿔 끼우는 것은 로그인·App Check·횟수 차감뿐이다.
 *
 * ⚠️ 운영과 같은 키를 쓰면 하루 무료 한도를 나눠 쓴다. 기본 실행은 8건 × 3회 = 24번 부른다.
 */
const fs = require("fs");
const path = require("path");
const cases = require("./cases");
const { scoreCase, summarize } = require("./score");

const args = process.argv.slice(2);
const dry = args.includes("--dry");
const repeatAt = args.indexOf("--repeat");
const repeat = repeatAt >= 0 ? Number(args[repeatAt + 1]) : 3;
if (!Number.isInteger(repeat) || repeat < 1) {
    console.error("--repeat 뒤에는 1 이상의 정수를 적으세요");
    process.exit(1);
}
if (!dry && !process.env.GEMINI_API_KEY) {
    console.error("GEMINI_API_KEY가 없습니다. 흐름만 보려면 --dry를 붙이세요");
    process.exit(1);
}

/** require가 이 모듈 대신 [exports]를 돌려주게 한다 */
function replaceModule(name, exports) {
    const id = require.resolve(name);
    require.cache[id] = { id, filename: id, loaded: true, exports };
}
replaceModule("firebase-functions/v2/https", { onRequest: (_options, handler) => handler });
replaceModule("../requestGuard", { rejectNonAppRequest: () => false });
replaceModule("../quota", {
    REQUIRE_AUTH: false, QUOTA_TIMEOUT_MS: 0, withTimeout: (p) => p,
    verifyUser: async () => null, reserveAnalysis: async () => null, refundAnalysis: async () => {}
});
const { analyzeDiet } = require("../analyzeDiet");

const MEALS = ["breakfast", "lunch", "dinner", "snack"];
/** 끼니 하나에 항목 하나씩, 네 개를 한 번에 묻는다. 호출 수가 1/4이 된다 */
const batches = [];
for (let i = 0; i < cases.length; i += MEALS.length) batches.push(cases.slice(i, i + MEALS.length));

/** 한 묶음의 끼니별 kcal. 실패하면 전부 null */
async function ask(batch) {
    if (dry) return batch.map((c) => c.kcal);
    const body = { weight: 70, height: 172, isMale: true, birthDate: "1995-01-01", steps: 0, language: "ko" };
    batch.forEach((c, i) => { body[MEALS[i]] = c.input; });
    let reply = null;
    const res = { status(code) { this.code = code; return this; }, json(data) { if (this.code === 200) reply = data; } };
    await analyzeDiet({ body, headers: {}, method: "POST" }, res);
    return batch.map((_, i) => {
        const items = reply?.structured?.meals?.[MEALS[i]];
        // 항목이 비어 온 것은 0 kcal이라고 답한 것이 아니다
        return Array.isArray(items) && items.length > 0 ? items.reduce((sum, m) => sum + m.kcal, 0) : null;
    });
}

const percent = (v) => `${(v * 100).toFixed(1)}%`;
const LABEL = { all: "전체", food: "무게가 적힌 음식", stated: "칼로리가 적힌 음식", math: "개수·나눠 먹기" };

async function main() {
    const jobs = [];
    for (let r = 0; r < repeat; r++) batches.forEach((batch, b) => jobs.push({ r, b, batch }));
    const answers = cases.map(() => Array(repeat).fill(null));

    // 서버 로그는 채점표를 덮으므로 끈다. 실패 사유만 모은다
    const real = { log: console.log, warn: console.warn, error: console.error };
    const errors = [];
    console.log = console.warn = () => {};
    console.error = (...m) => errors.push(m.join(" "));
    const started = Date.now();
    // 무료 한도의 분당 제한에 걸리지 않게 셋씩만 동시에 보낸다
    await Promise.all(Array.from({ length: 3 }, async () => {
        for (let job = jobs.shift(); job; job = jobs.shift()) {
            const got = await ask(job.batch);
            got.forEach((kcal, i) => { answers[job.b * MEALS.length + i][job.r] = kcal; });
        }
    }));
    Object.assign(console, real);

    const scored = cases.map((c, i) => scoreCase(c, answers[i]));
    const summary = summarize(scored);

    const dir = path.join(__dirname, "results");
    const previous = fs.existsSync(dir) ? fs.readdirSync(dir).filter((f) => f.endsWith(".json")).sort().pop() : null;
    const before = args.includes("--compare") && previous
        ? JSON.parse(fs.readFileSync(path.join(dir, previous), "utf8")).summary : null;

    console.log(`${dry ? "[흐름 확인, 모델 안 부름] " : ""}${cases.length}문항 × ${repeat}회, ${Math.round((Date.now() - started) / 1000)}초`);
    for (const [kind, s] of Object.entries(summary)) {
        const was = (key) => (before?.[kind] ? ` (직전 ${percent(before[kind][key])})` : "");
        console.log(
            `${LABEL[kind]}: 맞음 ${s.passed}/${s.asked}, 평균 오차 ${percent(s.error)}${was("error")}, ` +
            `치우침 ${percent(s.bias)}${was("bias")}, 흔들림 ${percent(s.spread)}${was("spread")}` +
            (s.missing ? `, 답 없음 ${s.missing}` : "")
        );
    }
    const wrong = scored.filter((s) => s.passed < repeat).sort((a, b) => (b.error ?? 9) - (a.error ?? 9));
    if (wrong.length) console.log("\n틀린 문항");
    for (const s of wrong) console.log(`  ${s.input}: 정답 ${s.kcal}, 답 ${s.answers.map((v) => v ?? "없음").join(" / ")}`);
    if (errors.length) console.log(`\n오류 ${errors.length}건: ${[...new Set(errors)].slice(0, 3).join(" | ").slice(0, 400)}`);

    // 답을 못 받은 회차가 있으면 다음 비교의 기준으로 삼지 않는다
    if (dry || summary.all.missing > 0) return;
    fs.mkdirSync(dir, { recursive: true });
    const file = path.join(dir, `${new Date().toISOString().replace(/[:.]/g, "-")}.json`);
    fs.writeFileSync(file, JSON.stringify({ repeat, summary, cases: scored }, null, 2));
    console.log(`\n저장: ${file}`);
}

main().catch((e) => { process.stderr.write(`${e.stack}\n`); process.exit(1); });
