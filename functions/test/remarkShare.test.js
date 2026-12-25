/**
 * 비고(remark)의 끼니 전체 나눠 먹기 파싱·보정 검증.
 *
 * 지켜야 할 계약은 둘이다.
 *   1) 2026-12-19 사례 — 저녁에 비고 "저녁은 둘이 먹음", 모델이 sharedBy를 빠뜨려도
 *      서버가 채워 1/2로 나눈다 (1,520kcal → 760kcal)
 *   2) 잘못 읽으면 없던 나눗셈이 생긴다 — 비공유 표현·일부 메뉴 지칭·불분명한 끼니는
 *      건드리지 않고, 이미 나눈 항목은 두 번 나누지 않는다
 */
const test = require("node:test");
const assert = require("node:assert/strict");

const { parseRemarkShares, applyRemarkShares, nameHasShareTag } = require("../remarkShare");
const { settleItemKcal } = require("../shareItems");

/** 2026-12-19 실제 저녁. 모델이 sharedBy를 담지 않아 1,520kcal 전체가 그대로 계산됐다 */
function dinnerData() {
    return {
        calories: { breakfast: 0, lunch: 0, dinner: 1520, snack: 0 },
        meals: {
            dinner: [
                { name: "전복 비빔국수 1그릇 500g", kcal: 450 },
                { name: "들기름 파스타와 고기 1접시 400g", kcal: 700 },
                { name: "닭강정 소자 250g", kcal: 370 }
            ]
        },
        macros: { dinner: { carb: 180, protein: 60, fat: 50 } }
    };
}

test("parseRemarkShares - 끼니 전체 나눠 먹기 정상 사례", async (t) => {
    await t.test("오늘 실제 사례: \"저녁은 둘이 먹음\" → dinner 2", () => {
        assert.deepEqual(parseRemarkShares("저녁은 둘이 먹음"), { dinner: 2 });
    });

    await t.test("끼니별 여러 표현 — 점심 3명이서 나눠먹음", () => {
        assert.deepEqual(parseRemarkShares("점심 3명이서 나눠먹음"), { lunch: 3 });
    });

    await t.test("둘이서 먹은 저녁", () => {
        assert.deepEqual(parseRemarkShares("둘이서 먹은 저녁"), { dinner: 2 });
    });

    await t.test("아침, 점심 둘이 먹음 — 콤마로 이은 끼니 목록 둘 다", () => {
        assert.deepEqual(parseRemarkShares("아침, 점심 둘이 먹음"), { breakfast: 2, lunch: 2 });
    });

    await t.test("아침과 점심은 둘이 먹음", () => {
        assert.deepEqual(parseRemarkShares("아침과 점심은 둘이 먹음"), { breakfast: 2, lunch: 2 });
    });

    await t.test("수사·숫자 표현을 고루 읽는다", () => {
        assert.deepEqual(parseRemarkShares("저녁은 셋이 먹음"), { dinner: 3 });
        assert.deepEqual(parseRemarkShares("저녁은 세명이서 나눠먹음"), { dinner: 3 });
        assert.deepEqual(parseRemarkShares("저녁은 네 명이 먹음"), { dinner: 4 });
        assert.deepEqual(parseRemarkShares("저녁은 4명이 먹음"), { dinner: 4 });
        assert.deepEqual(parseRemarkShares("점심은 2인 먹음"), { lunch: 2 });
        assert.deepEqual(parseRemarkShares("간식은 둘이 먹음"), { snack: 2 });
        assert.deepEqual(parseRemarkShares("아침은 두 명이서 먹음"), { breakfast: 2 });
        assert.deepEqual(parseRemarkShares("점심은 2명이서 나눠먹음"), { lunch: 2 });
    });

    await t.test("같이·함께·나눠·시켜 먹음도 읽는다", () => {
        assert.deepEqual(parseRemarkShares("저녁은 둘이 같이 먹음"), { dinner: 2 });
        assert.deepEqual(parseRemarkShares("점심은 3명이 함께 먹음"), { lunch: 3 });
        assert.deepEqual(parseRemarkShares("저녁은 둘이 나눠 먹음"), { dinner: 2 });
        assert.deepEqual(parseRemarkShares("저녁은 둘이서 시켜 먹음"), { dinner: 2 });
    });

    await t.test("문장이 여러 개면 절마다 따로 읽는다", () => {
        assert.deepEqual(parseRemarkShares("저녁은 둘이 먹음. 아침은 혼자 먹음"), { dinner: 2 });
        assert.deepEqual(parseRemarkShares("저녁은 둘이 먹음, 아침은 각자 먹음"), { dinner: 2 });
        assert.deepEqual(parseRemarkShares("저녁은 둘이 먹음\n점심은 셋이 먹음"), { dinner: 2, lunch: 3 });
        assert.deepEqual(parseRemarkShares("아침은 거르고 점심은 둘이 먹음"), { lunch: 2 });
    });
});

test("parseRemarkShares - 오탐 방지: 비공유 표현", async (t) => {
    await t.test("혼자·각자·따로·안 나눠먹음은 나누지 않는다", () => {
        assert.deepEqual(parseRemarkShares("저녁은 혼자 먹음"), {});
        assert.deepEqual(parseRemarkShares("저녁은 각자 먹음"), {});
        assert.deepEqual(parseRemarkShares("저녁은 따로 먹음"), {});
        assert.deepEqual(parseRemarkShares("저녁은 안 나눠먹음"), {});
        assert.deepEqual(parseRemarkShares("저녁은 둘이 각자 먹음"), {});
        assert.deepEqual(parseRemarkShares("저녁은 둘이 안 나눠먹음"), {});
        assert.deepEqual(parseRemarkShares("점심은 2명이 따로 먹음"), {});
    });

    await t.test("나머지 절이 비공유라도 다른 절의 공유는 살린다", () => {
        assert.deepEqual(parseRemarkShares("아침은 혼자 먹음, 저녁은 둘이 먹음"), { dinner: 2 });
    });

    await t.test("사람 수가 1명이면 나누지 않는다", () => {
        assert.deepEqual(parseRemarkShares("저녁은 한 명이 먹음"), {});
        assert.deepEqual(parseRemarkShares("저녁은 1명이 먹음"), {});
    });
});

test("parseRemarkShares - 오탐 방지: 일부 메뉴만·불분명한 끼니", async (t) => {
    await t.test("저녁 중 닭강정만 둘이 먹음 — 끼니 전체가 아니다", () => {
        assert.deepEqual(parseRemarkShares("저녁 중 닭강정만 둘이 먹음"), {});
        assert.deepEqual(parseRemarkShares("저녁 닭강정만 둘이 먹음"), {});
        assert.deepEqual(parseRemarkShares("닭강정만 둘이 먹음"), {});
    });

    await t.test("특정 메뉴를 빼거나 주제로 삼은 경우 — 끼니 전체가 아니다", () => {
        assert.deepEqual(parseRemarkShares("저녁은 닭강정 빼고 둘이 먹음"), {});
        assert.deepEqual(parseRemarkShares("저녁 닭강정은 둘이 먹음"), {});
        assert.deepEqual(parseRemarkShares("저녁은 치킨 제외하고 둘이 먹음"), {});
    });

    await t.test("끼니가 불분명하면 나누지 않는다", () => {
        assert.deepEqual(parseRemarkShares("둘이 먹음"), {});
        assert.deepEqual(parseRemarkShares("둘이서 나눠먹음"), {});
        assert.deepEqual(parseRemarkShares("브런치 둘이 먹음"), {});
    });

    await t.test("끼니에 붙은 특정 메뉴 표현은 끼니 전체로 읽지 않는다", () => {
        assert.deepEqual(parseRemarkShares("저녁에 먹은 치킨은 둘이 먹음"), {});
        assert.deepEqual(parseRemarkShares("저녁에 치킨은 둘이 먹음"), {});
    });

    await t.test("사람 수가 아니라 양(2인분)은 사람 수로 읽지 않는다", () => {
        assert.deepEqual(parseRemarkShares("저녁은 2인분 먹음"), {});
        assert.deepEqual(parseRemarkShares("점심은 3인분 나눠먹음"), {});
    });

    await t.test("\"둘 다 먹음\"은 두 사람이 나눈 것이 아니다", () => {
        assert.deepEqual(parseRemarkShares("저녁은 둘 다 먹음"), {});
    });

    await t.test("비었거나 계산과 무관한 비고", () => {
        assert.deepEqual(parseRemarkShares(""), {});
        assert.deepEqual(parseRemarkShares(null), {});
        assert.deepEqual(parseRemarkShares("야근했음"), {});
        assert.deepEqual(parseRemarkShares("기분 좋은 저녁"), {});
    });
});

test("parseRemarkShares - 끼니와 특정 메뉴를 함께 언급한 12-25 실제 비고", async (t) => {
    await t.test("점심하고 치킨은 둘이 먹음 + 점심은 크리스마스 코스 → lunch 2", () => {
        assert.deepEqual(
            parseRemarkShares("점심하고 치킨은 둘이 먹음, 점심은 크리스마스 코스라 양 얼마안댐"),
            { lunch: 2 }
        );
    });

    await t.test("끼니가 연결어로 나란히 공유 대상이면 그 끼니만 전체 공유로 읽는다", () => {
        assert.deepEqual(parseRemarkShares("점심하고 치킨은 둘이 먹음"), { lunch: 2 });
        assert.deepEqual(parseRemarkShares("점심이랑 치킨은 둘이 먹음"), { lunch: 2 });
    });
});

test("applyRemarkShares - 오늘 실제 사례: 모델이 sharedBy를 빠뜨려도 절반으로 나눈다", async () => {
    const data = dinnerData();
    const logs = applyRemarkShares(data, "저녁은 둘이 먹음");

    assert.equal(logs.length, 1);
    assert.match(logs[0], /비고 보정 저녁=2명/);

    const calcLogs = settleItemKcal(data);

    // 1,520 → 760. 항목별 절반
    assert.deepEqual(data.meals.dinner.map((i) => i.kcal), [225, 350, 185]);
    assert.equal(data.calories.dinner, 760);
    assert.equal(data.meals.dinner[0].name, "전복 비빔국수 0.5그릇 250g (1/2)");
    assert.ok(data.meals.dinner.every((i) => i.name.endsWith("(1/2)")));
    // 탄단지도 절반
    assert.deepEqual(data.macros.dinner, { carb: 90, protein: 30, fat: 25 });
    // 판단 필드는 지워진다
    assert.ok(data.meals.dinner.every((i) => !("sharedBy" in i)));
    assert.equal(calcLogs.length, 3);
});

test("applyRemarkShares - 중복 나눗셈 금지", async (t) => {
    await t.test("모델이 이미 sharedBy >= 2를 담았으면 다시 채우지 않는다", () => {
        const data = dinnerData();
        data.meals.dinner.forEach((i) => { i.sharedBy = 2; });
        const logs = applyRemarkShares(data, "저녁은 둘이 먹음");
        assert.deepEqual(logs, []);
        assert.ok(data.meals.dinner.every((i) => i.sharedBy === 2));

        settleItemKcal(data);
        assert.equal(data.calories.dinner, 760);
        assert.equal(data.meals.dinner[0].name, "전복 비빔국수 0.5그릇 250g (1/2)");
    });

    await t.test("모델이 sharedBy 4를 담았으면 비고의 2로 덮지 않는다", () => {
        const data = dinnerData();
        data.meals.dinner.forEach((i) => { i.sharedBy = 4; });
        assert.deepEqual(applyRemarkShares(data, "저녁은 둘이 먹음"), []);
        settleItemKcal(data);
        // 1/4 그대로 (113 + 175 + 93 = 381, 항목별 반올림)
        assert.equal(data.calories.dinner, 381);
    });

    await t.test("이름에 이미 몫 표시가 있으면 건드리지 않는다", () => {
        const data = {
            calories: { dinner: 1050 },
            meals: { dinner: [{ name: "치킨 0.5마리 500g (1/2)", kcal: 1050 }] }
        };
        assert.equal(nameHasShareTag("치킨 0.5마리 500g (1/2)"), true);
        assert.equal(nameHasShareTag("피자 0.6판 (60%)"), true);
        assert.equal(nameHasShareTag("치킨 2마리 2000g"), false);

        assert.deepEqual(applyRemarkShares(data, "저녁은 둘이 먹음"), []);
        assert.deepEqual(settleItemKcal(data), []);
        assert.equal(data.meals.dinner[0].kcal, 1050);
        assert.equal(data.meals.dinner[0].name, "치킨 0.5마리 500g (1/2)");
    });

    await t.test("두 번 적용해도 한 번만 보정한다", () => {
        const data = dinnerData();
        assert.equal(applyRemarkShares(data, "저녁은 둘이 먹음").length, 1);
        assert.deepEqual(applyRemarkShares(data, "저녁은 둘이 먹음"), []);
    });

    await t.test("일부 항목만 sharedBy가 있으면 빠진 항목만 채운다", () => {
        const data = dinnerData();
        data.meals.dinner[0].sharedBy = 3;
        const logs = applyRemarkShares(data, "저녁은 둘이 먹음");
        assert.equal(logs.length, 1);
        assert.equal(data.meals.dinner[0].sharedBy, 3);
        assert.equal(data.meals.dinner[1].sharedBy, 2);
        assert.equal(data.meals.dinner[2].sharedBy, 2);
    });
});

test("applyRemarkShares - 나눠 먹기가 아닌 비고는 아무것도 바꾸지 않는다", async (t) => {
    await t.test("오탐 방지 사례 전부 그대로", () => {
        for (const remark of [
            "저녁은 혼자 먹음",
            "저녁 중 닭강정만 둘이 먹음",
            "각자 먹음",
            "둘이 먹음",
            "저녁은 2인분 먹음"
        ]) {
            const data = dinnerData();
            const logs = applyRemarkShares(data, remark);
            assert.deepEqual(logs, [], `비고: ${remark}`);
            assert.ok(data.meals.dinner.every((i) => !("sharedBy" in i)), `비고: ${remark}`);
            assert.equal(data.calories.dinner, 1520);
        }
    });

    await t.test("비고에 지정한 끼니만 바꾼다", () => {
        const data = dinnerData();
        data.meals.lunch = [{ name: "김치찌개 600g", kcal: 600 }];
        data.calories.lunch = 600;
        const logs = applyRemarkShares(data, "저녁은 둘이 먹음");
        assert.equal(logs.length, 1);
        assert.equal("sharedBy" in data.meals.lunch[0], false);
        assert.equal(data.meals.dinner[0].sharedBy, 2);
    });

    await t.test("여러 끼니를 한 번에: 아침, 점심 둘이 먹음", () => {
        const data = {
            meals: {
                breakfast: [{ name: "토스트 200g", kcal: 400 }],
                lunch: [{ name: "덮밥 500g", kcal: 800 }],
                dinner: [{ name: "라면 550g", kcal: 500 }]
            }
        };
        const logs = applyRemarkShares(data, "아침, 점심 둘이 먹음");
        assert.equal(logs.length, 2);
        assert.equal(data.meals.breakfast[0].sharedBy, 2);
        assert.equal(data.meals.lunch[0].sharedBy, 2);
        assert.equal("sharedBy" in data.meals.dinner[0], false);
    });

    await t.test("meals·calories가 없어도 죽지 않는다", () => {
        assert.deepEqual(applyRemarkShares({}, "저녁은 둘이 먹음"), []);
        assert.deepEqual(applyRemarkShares(null, "저녁은 둘이 먹음"), []);
        assert.deepEqual(applyRemarkShares({ meals: { dinner: [] } }, "저녁은 둘이 먹음"), []);
    });
});
