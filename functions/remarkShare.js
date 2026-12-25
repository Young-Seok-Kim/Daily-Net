/**
 * 비고(remark)에 적힌 "끼니 전체 나눠 먹기"를 서버가 읽는다.
 *
 * 왜 필요한가:
 *   2026-12-19 실제 입력 — 저녁 "전복 비빔국수 1그릇, 들기름 파스타와 고기 1접시, 닭강정 소자",
 *   비고 "저녁은 둘이 먹음". gemini-3.5-flash-lite(thinkingLevel: minimal)가 프롬프트
 *   0-1(비고 반영)을 놓쳐 dinner 항목에 sharedBy를 담지 않았고, 1,520kcal 전체가 그대로
 *   계산됐다(절반 760kcal이어야 했다).
 *
 *   splitInput.js는 끼니 입력 문자열 안의 "4명이서 나눠먹음(치킨, 피자)"은 코드로 펼치지만,
 *   비고란에 따로 적힌 끼니별 나눠 먹기는 모델 프롬프트에만 기대고 있었다.
 *   그래서 이중으로 막는다:
 *     1) analyzeDiet.js 프롬프트 — 비고에서 읽은 끼니별 사람 수를 항목 줄과 비고 블록에
 *        분명히 적어 모델이 놓치지 않게 한다
 *     2) 이 파일(applyRemarkShares) — 모델이 sharedBy를 빠뜨려도 서버가 sharedBy를 채운다.
 *        그 뒤 settleItemKcal이 1/N로 나눈다 (곱셈·나눗셈은 여전히 서버가 한다)
 *
 *   다만 비고는 자유 문장이라 잘못 읽으면 없던 나눗셈이 생긴다. 그래서 보수적으로 읽는다:
 *     - 끼니(아침·점심·저녁·간식)가 분명해야 한다 — 끼니가 불분명하면 건드리지 않는다
 *     - 사람 수(2 이상)와 먹기·나눔 표현이 함께 있어야 한다
 *     - "혼자·각자·따로·안 나눠" 같은 비공유 표현이 있으면 버린다
 *     - "저녁 중 닭강정만 둘이 먹음"처럼 일부 메뉴만 지칭하면 버린다(끼니 전체를 나누지 않는다)
 *     - 다만 "점심하고 치킨은 둘이 먹음"처럼 끼니 자체가 다른 메뉴와 나란히 공유 대상으로
 *       적혔으면 그 끼니(점심)는 전체를 나눈다. 특정 메뉴(치킨)는 모델이 그 항목에만 담는다
 *     - 모델이 이미 sharedBy >= 2를 담았거나 이름에 "(1/2)"·"(60%)"가 이미 붙은 항목은
 *       다시 나누지 않는다 (중복 나눗셈 금지)
 */

const MEALS = ["breakfast", "lunch", "dinner", "snack"];
const MEAL_WORDS = { 아침: "breakfast", 점심: "lunch", 저녁: "dinner", 간식: "snack" };
const MEAL_LABELS = { breakfast: "아침", lunch: "점심", dinner: "저녁", snack: "간식" };

const MEAL_WORD_RE = /아침|점심|저녁|간식/;

/** 비공유 표현. 한 절에 하나라도 있으면 그 절은 나눠 먹기로 읽지 않는다 */
const NEGATIVE_RE = /혼자|혼자서|각자|각각|따로|따로따로|개별|단독|안\s*나눠|안\s*나누|안\s*나눔|나눠\s*먹지\s*않|나누지\s*않|나눠먹지\s*마/;

/** 사람 수 옆에 있어야 "먹었다"는 뜻으로 읽는 표현 */
const EAT_OR_SHARE_RE = /나눠|나누|나눈|나눔|함께|같이|쉐어|셰어|share|먹|드심|드셨|드신|드시|시켜|주문/i;

/**
 * 사람 수 표현. "2인분"의 "인"은 사람 수가 아니라 양이므로 뺀다(부정 전방 탐색).
 *   아라비아: 2명·2인·2사람 / 한글 수사+명: 두명·세명·네 명·한 명
 *   고유어+이: 둘이·둘·이서·셋이·넷이·다섯이…  ("둘 다"의 "둘"은 이/이서가 없어 안 잡힌다)
 */
const PEOPLE_RE = /(\d+)\s*(?:명|인(?!분|용)|사람)|(한|두|세|네|다섯|여섯|일곱|여덟|아홉|열)\s*(?:명|인(?!분|용)|사람)|(둘|셋|넷|다섯|여섯|일곱|여덟|아홉|열)(?:이서|이)(?![가-힣])/;

const SINO_PEOPLE = { 한: 1, 두: 2, 세: 3, 네: 4, 다섯: 5, 여섯: 6, 일곱: 7, 여덟: 8, 아홉: 9, 열: 10 };
const NATIVE_PEOPLE = { 둘: 2, 셋: 3, 넷: 4, 다섯: 5, 여섯: 6, 일곱: 7, 여덟: 8, 아홉: 9, 열: 10 };

/** 이름에 이미 몫이 붙었는지. 서버(settleItemKcal)가 붙이는 "(1/2)"·"(60%)" 꼴 */
const SHARE_TAG_RE = /[（(]\s*(?:1\s*\/\s*\d+(?:\.\d+)?|\d+(?:\.\d+)?\s*%)\s*[)）]/;

function nameHasShareTag(name) {
    return SHARE_TAG_RE.test(String(name || ""));
}

/** 끼니 이름만 있는 조각인지 ("아침", "아침과 점심은") — 콤마로 나뉜 "아침, 점심 둘이 먹음"을 붙이려고 */
function isMealOnly(text) {
    const s = String(text || "");
    if (!MEAL_WORD_RE.test(s)) return false;
    const rest = s
        .replace(/아침|점심|저녁|간식|식사|밥/g, "")
        .replace(/에는|엔|에|은|는|이|가|도|과|와|랑|하고|및|만/g, "")
        .replace(/[\s·,，、/&()（）-]+/g, "");
    return rest === "";
}

/**
 * "아침은 거르고 점심은 둘이 먹음"처럼 이어 적은 문장을 연결 어미 뒤에서 나눈다.
 *
 * 다만 "점심하고 치킨은 둘이 먹음"의 "하고"는 동사가 아니라 "~와/과" 뜻의 나열 조사다.
 * 이걸 연결 어미로 잘라 버리면 "점심하" / "치킨은 둘이 먹음"이 되어 점심이 사라진다.
 * 그래서 끼니 뒤의 "하고"는 자르지 않는다.
 */
function splitConnectives(part) {
    const re = /(?<=[가-힣])(?:고|며|면서|지만|는데)\s+/g;
    const out = [];
    let last = 0;
    let m;
    while ((m = re.exec(part)) !== null) {
        const cut = m.index;
        const before = part.slice(0, cut);
        if (/고\s*$/.test(m[0]) && before.endsWith("하")) {
            const stem = before.slice(0, -1);
            if (/(?:아침|점심|저녁|간식)$/.test(stem)) continue;
        }
        const seg = part.slice(last, cut).trim();
        if (seg) out.push(seg);
        last = cut + m[0].length;
    }
    const tail = part.slice(last).trim();
    if (tail) out.push(tail);
    return out;
}

/**
 * 비고 문장을 절 단위로 나눈다.
 *
 *   - 줄바꿈·문장부호·콤마가 기본 경계다. 다만 "아침, 점심 둘이 먹음"의 콤마는 끼니 목록이라
 *     끼니 이름만 있는 조각("아침")은 다음 조각에 붙인다
 *   - "아침은 거르고 점심은 둘이 먹음"처럼 이어 적은 문장은 연결 어미 뒤에서 한 번 더 나눈다
 *     (안 나누면 "거르고" 쪽 의미까지 한 절로 뭉쳐 끼니를 잘못 붙일 수 있다)
 */
function splitClauses(remark) {
    const text = String(remark || "").trim();
    if (!text) return [];

    const out = [];
    for (const sentence of text.split(/[\n\r]+|[.!?。！？;；]+/)) {
        const pieces = sentence
            .split(/(?<!\d)[,，、]|[,，、](?!\d)/)
            .map((s) => s.trim())
            .filter(Boolean);

        const merged = [];
        for (let i = 0; i < pieces.length; i++) {
            if (isMealOnly(pieces[i]) && i + 1 < pieces.length) {
                pieces[i + 1] = `${pieces[i]} ${pieces[i + 1]}`;
            } else if (isMealOnly(pieces[i]) && merged.length > 0) {
                merged[merged.length - 1] += ` ${pieces[i]}`;
            } else {
                merged.push(pieces[i]);
            }
        }

        for (const part of merged) {
            for (const sub of splitConnectives(part)) {
                const s = sub.trim();
                if (s) out.push(s);
            }
        }
    }
    return out;
}

/** 절에서 2명 이상 사람 수 표현을 찾는다. 없으면 null */
function findPeopleCount(clause) {
    const re = new RegExp(PEOPLE_RE.source, "g");
    let m;
    while ((m = re.exec(clause)) !== null) {
        const raw = m[1] !== undefined ? m[1] : (m[2] !== undefined ? m[2] : m[3]);
        let count = 0;
        if (m[1] !== undefined) count = Number(raw);
        else if (m[2] !== undefined) count = SINO_PEOPLE[raw] || 0;
        else count = NATIVE_PEOPLE[raw] || 0;
        if (count >= 2) return { count, index: m.index, length: m[0].length };
    }
    return null;
}

/**
 * 끼니 전체가 아니라 일부 메뉴만 지칭하는지.
 *   "저녁 중 닭강정만 둘이 먹음", "닭강정은 빼고 둘이", "저녁 닭강정은 둘이 먹음" → true
 *   "저녁은 둘이 먹음", "아침, 점심 둘이 먹음", "저녁만 둘이 먹음" → false
 */
function looksPartial(clause, match) {
    if (/(빼고|제외|말고|외에)/.test(clause)) return true;
    // 끼니 안의 일부를 고르는 "저녁 중 …"
    if (/(?:아침|점심|저녁|간식)\s*(?:중|중에|가운데)/.test(clause)) return true;

    const before = clause.slice(0, match.index);
    // 사람 수 바로 앞의 "X만" — X가 끼니면 "저녁만 둘이"라 괜찮고, 메뉴면 일부다
    const only = /([가-힣A-Za-z0-9]+)\s*만\s*$/.exec(before);
    if (only && !MEAL_WORD_RE.test(only[1])) return true;
    // "저녁 닭강정은 둘이" — 사람 수 앞 주제어가 끼니가 아니면 일부 메뉴
    const topic = /([가-힣A-Za-z0-9]+)\s*(?:은|는)\s*$/.exec(before);
    if (topic && !MEAL_WORD_RE.test(topic[1])) return true;

    // "둘이서 닭강정만 먹음"
    const after = clause.slice(match.index + match.length);
    const onlyAfter = /^\s*(?:같이|함께|나눠|나누|먹|드|시켜|쉐어)?\s*[가-힣A-Za-z0-9]+\s*만\s/.exec(after);
    if (onlyAfter && !MEAL_WORD_RE.test(onlyAfter[0])) return true;

    return false;
}

/**
 * "점심하고 치킨은 둘이 먹음"처럼 끼니가 연결어(하고·과·와·랑…)로 다른 메뉴와
 * 나란히 공유 주어로 묶였는지. "저녁에 먹은 치킨은"·"저녁 닭강정은"은 해당하지 않는다.
 */
function mealJoinedAsSubject(clause, match, mealWord) {
    const before = clause.slice(0, match.index);
    const re = new RegExp(`${mealWord}\\s*(?:하고|과|와|랑|이랑|및|,|·|/)\\s*\\S`);
    return re.test(before);
}

/**
 * 비고에서 끼니별 "전체 나눠 먹은 사람 수"를 읽는다.
 *
 * @param {string} remark 사용자가 비고란에 적은 글
 * @returns {{ breakfast?: number, lunch?: number, dinner?: number, snack?: number }}
 *   예: "저녁은 둘이 먹음" → { dinner: 2 }
 */
function parseRemarkShares(remark) {
    const out = {};
    for (const clause of splitClauses(remark)) {
        if (!MEAL_WORD_RE.test(clause)) continue;
        if (NEGATIVE_RE.test(clause)) continue;

        const found = findPeopleCount(clause);
        if (!found) continue;
        if (!EAT_OR_SHARE_RE.test(clause)) continue;

        // "점심하고 치킨은 둘이 먹음"처럼 일부 메뉴를 콕 집은 절이어도, 끼니가 연결어로
        // 그 공유 주어에 나란히 묶였으면 그 끼니는 전체가 공유 대상이다.
        // (점심은 모든 항목, 치킨은 그 메뉴 항목에만 담는 것은 모델이 맡는다 — 프롬프트 참고)
        const joinedMeals = Object.keys(MEAL_WORDS)
            .filter((word) => mealJoinedAsSubject(clause, found, word));
        const partial = looksPartial(clause, found);
        if (partial && joinedMeals.length === 0) continue;

        // "아침, 점심 둘이 먹음"처럼 여러 끼니가 한 절에 있으면 그 끼니 모두에 적용한다
        for (const [word, key] of Object.entries(MEAL_WORDS)) {
            if (!clause.includes(word)) continue;
            if (partial && !joinedMeals.includes(word)) continue;
            if (!(out[key] >= 2)) {
                out[key] = found.count;
            }
        }
    }
    return out;
}

/**
 * 모델이 놓친 sharedBy를 비고에서 읽은 사람 수로 채운다. data의 항목을 직접 고친다.
 *
 * - 모델이 이미 sharedBy >= 2를 담은 항목은 건드리지 않는다 (중복 나눗셈 금지)
 * - 이름에 이미 "(1/2)"·"(60%)" 몫 표시가 붙은 항목도 건드리지 않는다
 * - sharedBy를 채운 뒤 settleItemKcal이 1/N로 나눈다
 * - 비고에서 끼니 전체 나눠 먹기를 읽지 못하면 아무것도 하지 않는다
 *
 * @returns 보정한 내용의 로그 문자열 배열 (없으면 빈 배열)
 */
function applyRemarkShares(data, remark) {
    const logs = [];
    const shares = parseRemarkShares(remark);

    for (const meal of MEALS) {
        const count = shares[meal];
        if (!(count >= 2)) continue;

        const items = data?.meals?.[meal];
        if (!Array.isArray(items) || items.length === 0) continue;

        const corrected = [];
        for (const item of items) {
            if (!item) continue;
            const existing = Math.floor(Number(item.sharedBy) || 0);
            if (existing >= 2) continue;
            if (nameHasShareTag(item.name)) continue;

            item.sharedBy = count;
            corrected.push(String(item.name || "?"));
        }

        if (corrected.length > 0) {
            logs.push(`비고 보정 ${MEAL_LABELS[meal]}=${count}명: ${corrected.join(", ")}`);
        }
    }

    return logs;
}

module.exports = { parseRemarkShares, applyRemarkShares, nameHasShareTag };
