/** 시험지 채점. 모델을 부르지 않는 산수만 둔다 (test/bench-score.test.js가 검사한다) */

/** 이만큼까지 맞은 것으로 친다. 적힌 값과 산수는 답이 하나라 반올림 오차만 봐준다 */
const TOLERANCE = { food: 0.15, stated: 0.01, math: 0.01 };
/** 칼로리가 작은 항목에서 1~2 kcal 차이로 틀리지 않게 하는 여유 */
const SLACK_KCAL = 2;

const mean = (xs) => (xs.length ? xs.reduce((a, b) => a + b, 0) / xs.length : 0);
/** 답이 0인 항목(제로콜라)으로 나누지 않도록 분모에 하한을 둔다 */
const ratio = (diff, truth) => diff / Math.max(truth, 50);

/** @param answers 같은 항목을 여러 번 물어 받은 kcal. 못 받은 회차는 null */
function scoreCase(testCase, answers) {
    const got = answers.filter((v) => Number.isFinite(v));
    const limit = Math.max(testCase.kcal * TOLERANCE[testCase.kind], SLACK_KCAL);
    return {
        ...testCase,
        answers,
        missing: answers.length - got.length,
        passed: got.filter((v) => Math.abs(v - testCase.kcal) <= limit).length,
        error: got.length ? mean(got.map((v) => ratio(Math.abs(v - testCase.kcal), testCase.kcal))) : null,
        bias: got.length ? mean(got.map((v) => ratio(v - testCase.kcal, testCase.kcal))) : null,
        // 같은 입력을 다시 물었을 때 얼마나 벌어지는지
        spread: got.length > 1 ? ratio(Math.max(...got) - Math.min(...got), testCase.kcal) : 0
    };
}

/** 종류별·전체 요약. 못 받은 답은 맞은 수에서만 빠지고 오차 평균에는 섞지 않는다 */
function summarize(scored) {
    const groups = { all: scored };
    for (const s of scored) (groups[s.kind] ||= []).push(s);
    return Object.fromEntries(Object.entries(groups).map(([kind, list]) => {
        const answered = list.filter((s) => s.error !== null);
        return [kind, {
            cases: list.length,
            asked: list.reduce((a, s) => a + s.answers.length, 0),
            passed: list.reduce((a, s) => a + s.passed, 0),
            missing: list.reduce((a, s) => a + s.missing, 0),
            error: mean(answered.map((s) => s.error)),
            bias: mean(answered.map((s) => s.bias)),
            spread: mean(answered.map((s) => s.spread))
        }];
    }));
}

module.exports = { scoreCase, summarize };
