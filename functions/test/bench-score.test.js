const test = require("node:test");
const assert = require("node:assert");
const { scoreCase, summarize } = require("../bench/score");
const cases = require("../bench/cases");

test("무게가 적힌 음식은 15%까지, 적힌 칼로리는 그대로여야 맞다", () => {
    assert.equal(scoreCase({ kind: "food", kcal: 200 }, [230, 231, 170]).passed, 2);
    assert.equal(scoreCase({ kind: "stated", kcal: 400 }, [400, 404, 410]).passed, 2);
});

test("치우침은 방향을, 흔들림은 답끼리의 차이를 잰다", () => {
    const s = scoreCase({ kind: "food", kcal: 100 }, [120, 80]);
    assert.equal(s.bias, 0);
    assert.equal(s.error, 0.2);
    assert.equal(s.spread, 0.4);
});

test("답이 0인 문항에서 0으로 나누지 않는다", () => {
    const s = scoreCase({ kind: "stated", kcal: 0 }, [0, 5]);
    assert.equal(s.passed, 1);
    assert.equal(s.error, 0.05);
});

test("못 받은 답은 틀린 것으로 세되 오차 평균에는 섞지 않는다", () => {
    const sum = summarize([
        scoreCase({ kind: "food", kcal: 100 }, [null, null]),
        scoreCase({ kind: "food", kcal: 100 }, [110, 110])
    ]);
    assert.deepEqual([sum.all.asked, sum.all.passed, sum.all.missing], [4, 2, 2]);
    assert.ok(Math.abs(sum.food.error - 0.1) < 1e-9);
});

test("시험지: 입력이 겹치지 않고 답이 숫자다", () => {
    assert.equal(new Set(cases.map((c) => c.input)).size, cases.length);
    for (const c of cases) assert.ok(Number.isFinite(c.kcal) && c.kcal >= 0, c.input);
});
