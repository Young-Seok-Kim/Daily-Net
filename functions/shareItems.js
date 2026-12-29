/**
 * 항목 열량의 곱셈·나눗셈을 **서버가 계산한다.** 모델은 판단만 하고 산수는 여기서 한다.
 *
 * 왜 가져왔는가:
 *   "4명이서 치킨 2마리"가 프롬프트를 세 번 고치는 동안에도 계속 틀렸다.
 *   1마리 800g 1500(곱하기도 나누기도 안 함) → 0.5마리 ×2 2100(나눈 몫을 두 줄로
 *   내보내 서버 병합이 도로 합침) → 0.5마리 500g 2100(이름은 몫인데 kcal은 다른 값).
 *
 *   나눗셈을 서버로 옮기자 이번에는 곱셈이 남았다 — 1마리는 2100으로 잡으면서
 *   2마리 전체를 2400으로 냈다. **개수가 몇이든 한 단위 값 근처의 총합**을 내는 것이다.
 *
 *   운동(exerciseCalc.js)·성분표(extractItems.js)와 같은 결론이다 —
 *   thinkingLevel minimal에서 다단계 산수를 시키면 모델은 식을 풀지 않고 아무 값이나 낸다.
 *
 * 그래서 역할을 가른다. 모델이 항목에 담는 것은 판단뿐이다:
 *   - unitKcal / units: 한 단위(1마리·1개…)의 열량과 사용자가 적은 개수
 *   - sharedBy: 나눠 먹은 사람 수 (혼자면 담지 않음)
 *   - myShare: 똑같이 나누지 않았을 때 사용자 몫의 비율 (예: 0.6. 균등이면 담지 않음)
 *              **나눠 먹은 경우(sharedBy >= 2)에만 뜻이 있다.** 혼자 먹은 소수 분량
 *              ("피자 0.75판", "파스타 0.4인분")은 myShare가 아니라 units다
 * 전체(unitKcal × units) → 몫(÷ sharedBy) 순서로 여기서 계산하고,
 * 끼니 합계·탄단지도 그에 맞춰 보정한다.
 */

const { splitItems } = require("./splitInput");

const MEALS = ["breakfast", "lunch", "dinner", "snack"];

/** 이름에 적힌 중량. kcalCheck의 WEIGHT와 같은 꼴 */
const WEIGHT_RE = /(\d+(?:\.\d+)?)\s*(kg|g|ml|l)(?![a-z])/i;

/**
 * 이름에 적힌 개수. 낱개 단위(extractItems의 COUNT_UNITS)에
 * 인분·공기처럼 끼니를 세는 단위를 더했다 — 몫으로 바꿀 때는 모두 양이다
 */
const COUNT_RE =
    /(\d+(?:\.\d+)?)\s*(개|봉지|봉|캔|병|팩|조각|장|줄|마리|컵|잔|알|판|회|인분|공기|그릇|접시|쪽)/;

/**
 * 이름에 적힌 개수 전부. "만두 1인분 (6개)"면 [1, 6]
 *
 * units 보정에 쓴다. 사용자가 "복숭아 1.5개"라고 적었는데 모델이 units를 1로 주면
 * 서버 곱셈이 1.5개 값이 아니라 1개 값을 낸다 — 실제로 같은 입력이 3시간 간격으로
 * 70×1.5=105와 120×1=120으로 갈렸다. 이름의 개수는 사용자가 적은 값이라 더 믿을 만하다
 */
function countsInName(name) {
    const re = new RegExp(COUNT_RE.source, "g");
    const out = [];
    let m;
    while ((m = re.exec(String(name || ""))) !== null) out.push(Number(m[1]));
    return out;
}

/**
 * 곱셈에 쓸 개수. 모델의 units와 이름에 적힌 개수가 어긋나면 이름 쪽을 쓴다.
 *
 * - 이름의 개수 중 하나라도 units와 같으면 모델을 믿는다.
 *   "만두 1인분 (6개)"에 units=6이면 모델이 개당 열량을 준 것이니 6이 맞다
 * - 이름에 개수가 **하나뿐**이고 units와 다르면 이름 쪽을 쓴다 (복숭아 1.5개, units=1)
 * - 이름에 개수가 여럿인데 어느 것과도 안 맞으면 어느 단위인지 모르니 모델을 믿는다
 *
 * @returns {{ units: number, corrected: boolean }}
 */
function resolveUnits(name, units) {
    const named = countsInName(name);
    if (named.length === 0) return { units, corrected: false };
    if (named.some((c) => Math.abs(c - units) < 0.001)) return { units, corrected: false };
    if (named.length === 1 && named[0] > 0) return { units: named[0], corrected: true };
    return { units, corrected: false };
}

/**
 * 이름 속 수량을 사용자 몫으로 바꾼다. "치킨 2마리 1800g" ×1/4 → "치킨 0.5마리 450g"
 *
 * 사용자는 자기가 먹은 양을 보고 싶어 한다. 전체(2마리 1800g)를 그대로 두면
 * "내가 먹은 건 0.5마리인데 왜 2마리냐"가 된다 — 실제로 그렇게 나왔다.
 */
function scaleName(name, fraction) {
    return String(name || "")
        .replace(WEIGHT_RE, (m, num, unit) => {
            const v = Number(num) * fraction;
            const isBig = unit.toLowerCase() === "kg" || unit.toLowerCase() === "l";
            return `${isBig ? Math.round(v * 100) / 100 : Math.round(v)}${unit}`;
        })
        .replace(COUNT_RE, (m, num, unit) => {
            return `${Math.round(Number(num) * fraction * 100) / 100}${unit}`;
        });
}

/** 적힌 열량이 전체가 아니라 한 단위나 한 사람 값이라는 말. 이런 줄은 전체로 읽지 않는다 */
const NOT_TOTAL_RE = /당|각각|각자|씩|몫|내가|나는|\bper\b|\beach\b|\bmy\b/i;

/**
 * 끼니 입력에서 "이 음식 전체가 몇 kcal"이라고 적힌 값들.
 * 한 줄에 열량이 하나만 있고 "개당"·"내 몫" 같은 말이 없을 때만 전체로 본다.
 */
function statedTotals(text) {
    return splitItems(text).flatMap((line) => {
        const found = [...line.matchAll(/(\d[\d,]*(?:\.\d+)?)\s*kcal/gi)];
        if (found.length !== 1 || NOT_TOTAL_RE.test(line)) return [];
        const kcal = Number(found[0][1].replace(/,/g, ""));
        return kcal > 0 ? [kcal] : [];
    });
}

/**
 * 모델이 이미 나눠서 준 값이면 나누기 전 전체를, 아니면 null을 돌려준다.
 *
 * "치킨 1마리 1800kcal 3명이 나눠먹음"에 모델이 sharedBy: 3과 함께 600을 담는 일이 잦다.
 * 그대로 두면 서버가 또 나눠 200이 된다 (2026-12-29 시험지에서 9번 중 4번).
 * 전체가 적혀 있으면 [전체 × 몫]과 같은지로 가려낼 수 있다. 그 값이 다른 음식의 적힌
 * 전체이기도 하면 어느 쪽인지 모르므로 손대지 않는다.
 */
function wholeBeforeShare(value, fraction, totals) {
    const same = (a, b) => Math.abs(a - b) <= 1;
    if (totals.some((t) => same(t, value))) return null;
    return totals.find((t) => same(t * fraction, value)) ?? null;
}

/**
 * 항목 kcal을 서버 계산값으로 바꾼다. data를 직접 고친다.
 *
 * - 개수 항목: kcal = unitKcal × units. 모델이 kcal 칸에 곱해 담은 값보다 이쪽을 믿는다
 *   units가 이름에 적힌 개수와 어긋나면 이름 쪽을 쓴다 (resolveUnits 참고)
 * - 나눠 먹은 항목: 위의 전체를 몫으로 나누고 이름에 "(1/4)"나 "(60%)"를 붙인다
 *   — 번역이 필요 없어 언어 설정과 무관하다 (mergeItems의 ×2와 같은 이유)
 * - 끼니 calories: 값이 바뀐 끼니는 항목 합으로 다시 세운다. 어차피 합이어야 하는 값이다
 * - 끼니 macros: 끼니 열량이 바뀐 비율만큼 함께 움직인다.
 *   항목별 탄단지가 없어 그 이상 정밀하게는 못 나눈다
 *
 * 판단 필드(units·unitKcal·sharedBy·myShare)는 쓰고 나서 지운다.
 * 앱은 {name, kcal}만 알면 된다.
 *
 * @param inputs 끼니별 사용자 입력 글. 있으면 모델이 미리 나눈 값을 가려낸다 (wholeBeforeShare)
 * @returns 계산한 항목들의 로그 문자열 배열 (없으면 빈 배열)
 */
function settleItemKcal(data, inputs = {}) {
    const logs = [];

    for (const meal of MEALS) {
        const items = data?.meals?.[meal];
        if (!Array.isArray(items) || items.length === 0) continue;

        const totals = statedTotals(inputs[meal]);
        let before = 0;
        let after = 0;

        for (const item of items) {
            const claimed = Number(item?.kcal) || 0;
            const units = Number(item?.units) || 0;
            const unitKcal = Number(item?.unitKcal) || 0;
            const sharedBy = Math.floor(Number(item?.sharedBy) || 0);

            // 비율은 (0, 1) 밖이면 버린다. 1 이상은 "나눠 먹지 않았다"는 뜻이 될 수 없다
            let ratio = Number(item?.myShare) || 0;
            if (!(ratio > 0 && ratio < 1)) ratio = 0;
            // 혼자 먹은 소수 분량("피자 0.75판")을 몫으로 오인한 값은 버린다.
            // 나누지 않았는데 myShare를 그대로 쓰면 0.75 × 0.75 = 0.56판, 0.4 × 0.4 = 0.16인분처럼
            // 한 번 더 곱해지고 이름·칼로리가 함께 줄어든다
            if (sharedBy < 2) ratio = 0;

            const name = String(item?.name || "?");
            delete item.units;
            delete item.unitKcal;
            delete item.sharedBy;
            delete item.myShare;

            before += claimed;
            const steps = [];

            // 1) 개수 곱셈: 전체 = 한 단위 × 개수
            // 값이 이미 맞아도 로그에는 남긴다 — 모델이 unitKcal을 전체÷개수로 거꾸로
            // 만들어 맞춘 것인지, 정말 한 단위 값을 준 것인지 로그로 가려야 한다
            // 한 단위 열량이 있으면 개수는 이름에 적힌 것과 맞춰 본다 (resolveUnits 참고)
            let total = claimed;
            const resolved = unitKcal > 0 ? resolveUnits(name, units) : { units, corrected: false };
            if (resolved.corrected) {
                steps.push(`개수 ${units}→${resolved.units}(이름 기준)`);
            }
            const count = resolved.units;
            if (count > 0 && unitKcal > 0) {
                total = Math.round(count * unitKcal);
                steps.push(`${unitKcal} ×${count} = ${total}`);
            } else if (count > 0 || unitKcal > 0) {
                steps.push(`단위정보 불완전(units=${count}, unitKcal=${unitKcal})`);
            }

            // 2) 몫 나눗셈: 몫 = 전체 ÷ 사람 수 (비율이 있으면 그 비율)
            // 이름 속 수량도 몫으로 바꾼다. 사용자는 자기가 먹은 양을 보고 싶어 한다
            // **나눠 먹은 경우에만 나눈다.** myShare는 sharedBy가 있을 때만 뜻이 있는 값이라
            // sharedBy < 2면 ratio도 위에서 0으로 버렸다 (혼자 먹은 소수 분량 사례)
            let final = total;
            if (total > 0 && sharedBy >= 2) {
                const fraction = ratio > 0 ? ratio : 1 / sharedBy;
                const whole = wholeBeforeShare(total, fraction, totals);
                if (whole !== null) {
                    steps.push(`이미 나눈 값이라 적힌 전체로 = ${whole}`);
                    total = whole;
                }
                final = Math.round(total * fraction);
                const tag = ratio > 0 ? `${Math.round(ratio * 100)}%` : `1/${sharedBy}`;
                steps.push(`${tag} = ${final}`);
                item.name = `${scaleName(item.name, fraction)} (${tag})`.trim();
            }

            if (steps.length > 0) logs.push(`${name}: ${claimed} → ${steps.join(" → ")}`);
            item.kcal = final;
            after += final;
        }

        if (after === before) continue;

        if (data.calories && typeof data.calories === "object") {
            data.calories[meal] = after;
        }
        const macros = data.macros?.[meal];
        if (macros && before > 0) {
            const factor = after / before;
            for (const key of ["carb", "protein", "fat"]) {
                macros[key] = Number(((Number(macros[key]) || 0) * factor).toFixed(1));
            }
        }
    }

    return logs;
}

module.exports = { settleItemKcal, statedTotals };
