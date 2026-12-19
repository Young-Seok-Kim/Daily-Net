/**
 * 사용자가 콤마로 이어 적은 입력을 항목 단위로 나눈다.
 *
 * 항목 경계 판단을 모델에게 맡기지 않는다 — 곱셈(shareItems.js)·운동 계산(exerciseCalc.js)과
 * 같은 결론이다. 통짜 문자열을 주면 모델이 경계를 매번 다르게 추측해서,
 * 같은 입력인데 항목이 붙었다 떨어졌다 했다. 쪼개기는 결정적인 일이라 코드가 한다.
 * 모델에게는 번호 붙은 줄로 넘기고 "줄 하나가 항목 하나"라고 못박는다.
 *
 * 콤마라고 다 경계는 아니다:
 *   - 숫자 사이 콤마는 자릿수 표기다 ("아이스티 1,000ml")
 *   - 괄호 안 콤마는 부연 설명이다 ("반반치킨 (양념, 후라이드)")
 *
 * 다만 괄호 앞이 **여럿이 나눠 먹었다는 서술뿐**이고 괄호 안에 메뉴가 콤마로 나열된 경우는
 * 예외다 — "4명이서 나눠먹음(치킨, 피자, 모듬소시지, 아이스크림튀김)"의 괄호 안은 부연 설명이
 * 아니라 **메뉴 목록**이다. 이걸 한 줄로 넘기면 모델이 메뉴 넷을 한 덩어리(450g 1,100kcal)로
 * 뭉쳐 sharedBy: 4를 붙이고, 서버가 4로 나눠 사용자 몫이 275kcal로 줄어든다
 * (2026-12-18 저녁 사례). 그래서 공유 서술을 메뉴마다 붙여 항목 줄로 펼친다
 * — "치킨 (4명이서 나눠먹음)". "반반치킨 (양념, 후라이드)"처럼 앞에 메뉴 이름이 있는
 * 괄호는 그대로 둔다.
 */

/** 항목을 가르는 문자. 전각 콤마와 일본식 모점도 콤마로 취급한다 */
const SEPARATORS = new Set([",", "，", "、"]);

const isDigit = (ch) => ch >= "0" && ch <= "9";

/** 괄호 안 목록을 나누는 콤마인지. "1,000"처럼 양옆이 숫자면 자릿수 표기라 안 자른다 */
function splitList(text) {
    const raw = String(text || "");
    const parts = [];
    let buf = "";

    for (let i = 0; i < raw.length; i++) {
        const ch = raw[i];
        if (SEPARATORS.has(ch)) {
            const prev = raw[i - 1] || "";
            const next = raw[i + 1] || "";
            if (!(isDigit(prev) && isDigit(next))) {
                parts.push(buf);
                buf = "";
                continue;
            }
        }
        buf += ch;
    }
    parts.push(buf);

    return parts.map((s) => s.trim()).filter(Boolean);
}

/**
 * 괄호 앞 공유 서술을 이루는 낱말들. 공백·구두점을 걷어낸 접두어 전체가 이 낱말들의
 * 조합일 때만 "공유 서술만 있다"고 본다 — "같이 먹은 치킨 (양념, 후라이드)"처럼
 * 메뉴 이름이 섞여 있으면 괄호는 부연 설명이므로 펼치지 않는다
 */
const SHARE_TOKENS = [
    "다", "모두", "서로", "각자", "다같이", "같이", "함께", "한꺼번에", "함께먹음", "같이먹음",
    "나눠(?:서|어|어서|먹(?:음|은|고|기|는|어|었음)?|드(?:심|신|셨음|시는|시고)?|주(?:고|는|기)?)?",
    "나누(?:어|어서|면|고|기|는|은|심|신|었음)?(?:먹\\S*|드\\S*)?",
    "나눈(?:거|것)?", "나눔",
    "(?:먹|드)(?:음|은|고|기|는|어|었음|심|신|셨음|시는|시고)?",
    "(?:쉐어|셰어|share)(?:d|ing|해서|해|함|한|하고)?",
    "(?:\\d+|한|두|세|네|다섯|여섯|일곱|여덟|아홉|열|몇)(?:명|인|사람)(?:이서|이랑|하고|끼리|이|서|도|는|은|와|과|랑|을|를)?"
];
const SHARE_PREFIX_RE = new RegExp(`^(?:${SHARE_TOKENS.join("|")})+$`, "i");
/** 사람 수·나눔을 가리키는 낱말이 하나라도 있어야 공유 서술이다 */
const SHARE_MARKER_RE = /나눠|나누|나눔|나눈|함께|같이|쉐어|셰어|share/i;
const GROUP_MARKER_RE = /(?:\d+|한|두|세|네|다섯|여섯|일곱|여덟|아홉|열|몇)(?:명|인|사람)/;

/** 접두어(괄호 포함)와 괄호 안. 괄호 안에 다시 괄호가 있으면 펼치지 않는다 */
const GROUP_RE = /^([^()（）]+)[(（]([^()（）]+)[)）]$/;

/**
 * "4명이서 나눠먹음(치킨, 피자)"처럼 괄호 앞이 공유 서술뿐이고 괄호 안에 메뉴가
 * 둘 이상 콤마로 나열돼 있으면, 메뉴마다 공유 서술을 붙인 별도 항목으로 펼친다.
 * 해당하지 않으면 null.
 */
function splitSharedGroup(part) {
    const m = GROUP_RE.exec(part);
    if (!m) return null;

    const prefix = m[1].trim();
    const inner = m[2].trim();
    if (!prefix) return null;

    const compact = prefix.replace(/[\s,·:;~!.\-]+/g, "");
    if (!compact) return null;
    if (!SHARE_PREFIX_RE.test(compact)) return null;
    if (!SHARE_MARKER_RE.test(compact) && !GROUP_MARKER_RE.test(compact)) return null;

    const menus = splitList(inner);
    if (menus.length < 2) return null;

    return menus.map((menu) => `${menu} (${prefix})`);
}

/** 입력을 항목 문자열 배열로. 빈 조각은 버린다 */
function splitItems(text) {
    const raw = String(text || "");
    const parts = [];
    let buf = "";
    let depth = 0;

    for (let i = 0; i < raw.length; i++) {
        const ch = raw[i];

        // 줄바꿈은 언제나 경계다. 괄호를 안 닫고 줄을 바꿨으면 그냥 잘못 적은 것이니
        // depth도 함께 버린다 — 안 버리면 다음 줄들의 콤마까지 전부 삼킨다
        if (ch === "\n") {
            parts.push(buf);
            buf = "";
            depth = 0;
            continue;
        }

        if (ch === "(" || ch === "（") depth++;
        else if (ch === ")" || ch === "）") depth = depth > 0 ? depth - 1 : 0;

        if (SEPARATORS.has(ch) && depth === 0) {
            const prev = raw[i - 1] || "";
            const next = raw[i + 1] || "";
            // "1,000"처럼 양옆이 숫자면 자릿수 표기다. 경계는 "사과 1, 배 2"처럼
            // 콤마 뒤에 공백이나 글자가 온다
            if (!(isDigit(prev) && isDigit(next))) {
                parts.push(buf);
                buf = "";
                continue;
            }
        }

        buf += ch;
    }
    parts.push(buf);

    return parts
        .map((s) => s.trim())
        .filter(Boolean)
        .flatMap((part) => splitSharedGroup(part) || [part]);
}

/**
 * 프롬프트에 넣을 번호 붙은 줄. 비어 있으면 "(없음)".
 *
 * 프롬프트 지시가 한국어라 "(없음)"도 한국어로 고정한다. 사용자에게 보이는 글이 아니다.
 *
 * @param indent 각 줄 앞에 붙일 들여쓰기. 프롬프트 템플릿의 줄맞춤용
 */
function numberedLines(text, indent = "") {
    const items = splitItems(text);
    if (items.length === 0) return `${indent}(없음)`;
    return items.map((s, i) => `${indent}${i + 1}. ${s}`).join("\n");
}

module.exports = { splitItems, numberedLines };
