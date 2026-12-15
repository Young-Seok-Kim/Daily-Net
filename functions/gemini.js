/**
 * Gemini 응답을 안전하게 JSON으로 바꾸는 공통 유틸.
 * 모델이 가끔 설명 문구나 마크다운을 섞어 보내기 때문에 그대로 JSON.parse 할 수 없다.
 */

/**
 * 파싱이 깨졌을 때 로그에 남길 원문의 끝 길이.
 *
 * 앞이 아니라 **끝**을 남긴다. 잘린 응답은 "어디서 끊겼는지"가 원인의 전부인데,
 * 앞부분은 매번 스키마 그대로라 봐도 알 수 있는 게 없다.
 */
const RAW_TAIL_CHARS = 300;

/**
 * 재시도할 때 쓸 temperature.
 *
 * 같은 프롬프트를 **같은 온도로** 다시 물으면 대체로 같은 답이 온다.
 * 실제로 겪었다 — 응답이 잘려 세 번을 다시 물었는데 세 번 다 똑같이 잘려 분석이 통째로 실패했다.
 * (2026-08-04 08:49, `Expected ',' or ']' after array element ... position 351`)
 * 재시도가 의미를 가지려면 **다른 경로로 생성하게** 만들어야 한다.
 */
const RETRY_TEMPERATURES = [0.7, 1.0];

/**
 * 한 번의 호출을 이만큼 기다렸는데도 답이 없으면 끊고 다시 묻는다.
 *
 * 무료 등급으로 옮긴 날 실제로 겪었다 — 에러도 응답도 없이 한 호출이 100초 넘게 매달려 있었고,
 * 세 번째에 답이 왔을 땐 이미 180초가 지나 함수 타임아웃(120초)도 앱 타임아웃(120초)도
 * 넘긴 뒤였다. 서버 로그에만 성공으로 남고 사용자는 실패를 봤다.
 * (2026-08-05 11:31 gemini=180735ms, 13:54 gemini=146393ms)
 * 끊어야 재시도라도 할 수 있다.
 */
const ATTEMPT_TIMEOUT_MS = 25000;

/**
 * **첫 번째** 호출만 이만큼 기다린다. 두 번째부터는 ATTEMPT_TIMEOUT_MS를 쓴다.
 *
 * 평소 답은 2~4초에 온다 (9월 123건: 중앙값 2.6초, 95%가 3.5초 안). 그런데 가끔 한 호출이
 * 아무 말 없이 매달리고, 그러면 25초를 통째로 기다린 뒤에야 다시 묻는다.
 * 2026-09-28 04:34 실제로 그랬다 — 무응답 25초 + 재시도 4초 = 사용자는 31초를 기다렸다.
 * 다시 물었을 때는 4초 만에 왔으니, 매달린 호출은 빨리 끊는 게 낫다.
 *
 * 그렇다고 상한을 전부 줄이면 안 된다. 16초 걸려서 **정상으로** 온 답도 한 번 있었다
 * (2026-09-21 14:24). 항목이 많은 날은 만드는 데 오래 걸릴 수 있다. 첫 시도만 짧게 끊고,
 * 재시도에서는 넉넉히 기다려 그런 답도 받는다.
 * 12초인 이유: 정상 응답 중 제일 길었던 7.4초에 여유를 두고, 25초의 절반 아래로.
 */
const FIRST_ATTEMPT_TIMEOUT_MS = 12000;

/**
 * 대기 시간까지 포함해 모델에 쓸 수 있는 전체 시간.
 *
 * 함수 타임아웃이 120초인데 뒤에 식약처 조회(최대 6초)와 응답 조립이 남는다.
 * 여기서 다 써버리면 어차피 아무것도 못 돌려준다.
 */
const TOTAL_BUDGET_MS = 80000;

/** 재시도 간격 상한. 이보다 더 기다려봐야 예산만 먹는다. */
const MAX_BACKOFF_MS = 8000;

/**
 * 5xx나 429가 이만큼 **연달아** 오면 다음 예비 모델로 갈아탄다.
 *
 * 2026-09-04 저녁 실제로 겪었다 — 3.5-flash-lite가 "high demand" 503을 40초 내내 돌려줘
 * 6번을 다 재시도하고도 실패했고, 사용자는 매번 40초를 기다린 뒤 실패를 봤다.
 * 같은 모델을 계속 두드려서는 과부하가 풀리길 기다리는 것뿐이다. 다른 모델은 다른 큐라
 * 두 번 연달아 튕겼으면 바로 옮기는 편이 낫다. 한 번은 잡음일 수 있어 두 번으로 잡았다.
 *
 * 429도 센다. 무료 등급 한도는 모델·키마다 따로라, 한도에 걸린 모델을 붙들고 기다리느니
 * 한도가 남은 다음 모델(또는 유료 키)로 넘기는 편이 빠르다.
 *
 * 무응답(제한 시간 초과)도 센다. 처음엔 "과부하 중에 섞여 오는 증상"이라 보고 세지 않았는데,
 * 2026-10-22 저녁 실제로 겪었다 — lite가 에러 한 번 없이 네 번 연달아 매달려(12+25+25+16초)
 * 84초 뒤 실패했고, 그동안 예비 모델은 한 번도 묻지 않았다. 20:45·22:13에도 첫 호출이 매달려
 * 31초·41초가 걸렸다. 말없이 매달리는 것도 그 모델이 지금 답을 못 주는 신호다.
 * 같은 패턴이 9/23 저녁(5건 연속 실패), 10/6에도 있었다. 두 번 매달렸으면 갈아타는 편이 낫다.
 */
const FALLBACK_AFTER_OVERLOADS = 2;

/**
 * 사진 함수(extractMeal·extractInbody)가 쓰는 재시도 옵션.
 *
 * 두 함수는 타임아웃이 60초라 analyzeDiet(80초 예산)보다 짧게 잡아야 하는데,
 * 예전 값(한 번 20초, 예산 40초)은 **예비 모델을 한 번도 못 묻는 조합**이었다.
 * 2026-10-27 23:39·23:40(UTC) 실제로 겪었다 — lite가 두 번 연달아 매달려 20초+20초를 쓰고 나니
 * "예비 모델로 갈아탐" 로그 바로 다음 줄에 "예산 40000ms 소진"이 찍혔다. 갈아타기로 해놓고
 * 물을 시간이 없어 그대로 실패했고, 사용자는 40초를 기다린 뒤 "인식 실패"를 봤다.
 *
 * 그래서 **매달린 두 번 + 예비 모델 한 번**이 예산 안에 들어가게 맞춘다.
 * 15 + (대기 최대 1) + 15 + 15 = 46초 < 48초. 함수 타임아웃 60초까지 12초가 남아
 * 환불·응답 조립은 충분하다.
 * 15초인 이유: 사진 호출의 정상 응답은 2~7초고 제일 길었던 게 13초였다 (2026-10-22 11:46).
 * 그걸 자르지 않으면서, 매달린 호출을 20초보다는 빨리 끊는다.
 */
const PHOTO_RETRY_OPTIONS = Object.freeze({ attemptTimeoutMs: 15000, totalBudgetMs: 48000 });

/**
 * 429가 났을 때 `retryReason`이 돌려주는 사유. 다른 곳에서 이 값으로 "한도"를 판별한다.
 * 문자열을 여기저기 베껴 쓰면 한쪽만 고쳤을 때 조용히 안 맞는다.
 */
const QUOTA_REASON = "429 호출 한도";

/**
 * 2.5 계열이 받는 모양으로 바꾼다. thinking만 끄고 나머지는 그대로.
 *
 * 2.5는 `thinkingConfig: { thinkingLevel }`을 모른다. 그대로 넘기면 400 INVALID_ARGUMENT로
 * 죽는다 — 3.x로 올릴 때 `thinkingBudget`을 넘겨 겪은 것의 **반대 방향**이다.
 * (2.5 시절 설정은 `thinkingConfig: { thinkingBudget: 0 }`이었다. b3b40e0 이전 커밋 참고)
 *
 * 나머지(responseMimeType·temperature·maxOutputTokens)는 그대로 들고 간다. 설정을 통째로
 * 덮어쓰면 JSON 모드가 꺼져 응답이 글자로 와 파싱에서 깨진다.
 * 원본 객체는 건드리지 않는다 — 3.x 모델들이 그 객체를 같이 들고 있다.
 */
function generationConfig25(generationConfig = {}) {
    const { thinkingConfig, ...rest } = generationConfig;
    return { ...rest, thinkingConfig: { thinkingBudget: 0 } };
}

/**
 * 3.x 모델 중 `minimal`을 안 받는 모델에 쓸 설정.
 *
 * gemini-3.8-flash는 사고 수준이 low·medium·high뿐이고 `minimal`은 400으로 거부한다
 * (Gemini 문서 'thinking' 표). 그중 low가 가장 빠르고 토큰을 적게 쓴다.
 */
function generationConfigLowThinking(generationConfig = {}) {
    const { thinkingConfig, ...rest } = generationConfig;
    return { ...rest, thinkingConfig: { thinkingLevel: "low" } };
}

/**
 * 무료 키로 쓸 예비 모델 목록. 앞 모델이 429·503으로 막혔을 때 이 순서로 갈아탄다.
 *
 *   1. 3.5-flash      — 무료 한도가 lite보다 작아 평소엔 안 쓴다. lite가 죽은 날의 첫 대안
 *   2. 3.8-flash      — 다른 세대·다른 한도. `minimal`을 안 받아 low로 묻는다
 *   3. 2.5-flash-lite — 마지막 무료 카드. 지금도 서비스되는 모델이고 한도가 따로 잡힌다
 *
 * 왜 늘렸나: 2026-12, 3.5-flash-lite가 503을 돌려주는 동안 3.5-flash가 하루 20회 한도로 429가 나
 * 분석이 통째로 실패했다. 예비 모델이 유료 키 하나뿐이라 무료로 넘어갈 곳이 없었다.
 * 한도는 모델마다 따로 잡히므로(RPM·RPD 모두), 다른 모델을 하나 더 두면 그 날에도 살아난다.
 *
 * **2.5-flash는 넣지 않는다.** 지금은 폐기(deprecated)돼 요청이 3.5-flash-lite로 자동 라우팅된다.
 * 그러면 이미 한도에 걸린 그 모델을 한 번 더 묻는 셈이고(얻는 게 없다), 2.5용 thinkingBudget을
 * 받는 3.x 모델에 넘기면 400이 날 수도 있다. 2.5-flash-lite는 폐기되지 않아 그대로 둔다.
 * 3.5-flash도 문서상 3.6-flash로 라우팅되지만, 지금 동작하는 설정 그대로라 그대로 둔다.
 *
 * 유료 키 모델은 여기 넣지 않는다. 부르는 쪽이 마지막에 붙인다 — 거기까지 온 호출만 요금이 나간다.
 */
function freeFallbackModels(genAI, generationConfig) {
    return [
        genAI.getGenerativeModel({ model: "gemini-3.5-flash", generationConfig }),
        genAI.getGenerativeModel({ model: "gemini-3.8-flash", generationConfig: generationConfigLowThinking(generationConfig) }),
        genAI.getGenerativeModel({ model: "gemini-2.5-flash-lite", generationConfig: generationConfig25(generationConfig) })
    ];
}

/**
 * 유료 키로 만든 모델. 시크릿 GEMINI_API_KEY_PAID가 비어 있으면 null.
 *
 * 무료 키가 과부하·한도로 연달아 튕길 때 **마지막 예비**로만 쓴다. 여기까지 온 호출만 요금이 나가므로
 * 한 달에 몇백 원 수준이다. 무료 키로 옮기며 API 제한으로 막아 뒀던 그 키를 되살려 넣는다.
 * (원복: `gcloud services api-keys update <uid> --api-target=service=generativelanguage.googleapis.com`)
 */
function paidModel(modelName, generationConfig) {
    // 파이프로 넣은 시크릿엔 줄바꿈이 따라올 수 있다. 키 끝에 붙으면 400 API key not valid로 죽는다.
    const key = (process.env.GEMINI_API_KEY_PAID || "").trim();
    if (!key) return null;
    const { GoogleGenerativeAI } = require("@google/generative-ai");
    return new GoogleGenerativeAI(key).getGenerativeModel({ model: modelName, generationConfig });
}

// 마크다운 코드펜스를 걷어낸다. 모델이 순수 JSON만 달라고 해도 가끔 붙여 보낸다.
function stripFences(rawText) {
    return (rawText || "").replace(/```json/g, "").replace(/```/g, "").trim();
}

// 응답 텍스트에서 JSON 오브젝트만 안전하게 추출/파싱
function safeParseJson(rawText) {
    let text = stripFences(rawText);
    // 앞뒤에 설명 문구가 섞여도 첫 '{' ~ 마지막 '}' 구간만 파싱
    const start = text.indexOf("{");
    const end = text.lastIndexOf("}");
    if (start !== -1 && end !== -1 && end > start) {
        text = text.substring(start, end + 1);
    }
    return JSON.parse(text);
}

/**
 * 중간에 잘린 JSON을 **마지막으로 온전한 값까지만** 남기고 닫는다. 못 살리면 null.
 *
 * 왜 필요한가:
 * 응답이 `maxOutputTokens`에 걸려 끊기면 [safeParseJson]은 마지막 '}'까지 자르는데,
 * 그 '}'는 대개 배열 **안쪽** 원소의 것이라 배열이 안 닫힌 문자열이 남는다.
 * 그래서 에러가 "끝이 잘렸다"가 아니라 `Expected ',' or ']' after array element`로 나온다.
 * 열려 있는 괄호를 우리가 닫아 주면 끊기기 전까지의 내용은 그대로 쓸 수 있다.
 *
 * 자르는 기준은 **닫힌 괄호 뒤**로만 잡는다. 숫자 한가운데서 끊긴 `"kcal": 40`을 40으로
 * 읽어버리면 400일 수도 있는 값을 조용히 틀리게 쓴다. 빠뜨리는 것보다 그게 나쁘다.
 */
function salvageTruncatedJson(rawText) {
    const text = stripFences(rawText);
    const start = text.indexOf("{");
    if (start === -1) return null;

    const open = [];        // 아직 안 닫힌 괄호들이 기다리는 닫는 문자
    let inString = false;
    let escaped = false;
    let cutAt = -1;         // 마지막으로 값이 온전히 끝난 자리
    let cutOpen = null;     // 그 자리에서 아직 안 닫혀 있던 괄호들

    for (let i = start; i < text.length; i++) {
        const c = text[i];

        // 문자열 안에서는 괄호도 글자일 뿐이다. 메뉴 이름에 '{'가 들어와도 흔들리지 않아야 한다.
        if (inString) {
            if (escaped) escaped = false;
            else if (c === "\\") escaped = true;
            else if (c === '"') inString = false;
            continue;
        }

        if (c === '"') inString = true;
        else if (c === "{" || c === "[") open.push(c === "{" ? "}" : "]");
        else if (c === "}" || c === "]") {
            open.pop();
            cutAt = i + 1;
            cutOpen = [...open];
        }
    }

    if (cutAt === -1) return null;   // 닫힌 괄호가 하나도 없다. 건질 게 없다.

    const closed = text.slice(start, cutAt) + cutOpen.reverse().join("");
    try {
        return JSON.parse(closed);
    } catch (_) {
        return null;
    }
}

/**
 * 왜 실패했는지 로그 한 줄로 남긴다.
 *
 * `finishReason`이 핵심이다. MAX_TOKENS면 모델이 아니라 **우리 상한**이 자른 것이고,
 * STOP인데 JSON이 깨졌다면 그건 다른 문제다. 이 값을 안 남겨서 원인을 한참 뒤에야 알았다.
 */
function describeResponse(response) {
    const reason = response?.candidates?.[0]?.finishReason ?? "?";
    const usage = response?.usageMetadata ?? {};
    return `finishReason=${reason} 프롬프트=${usage.promptTokenCount ?? "?"} `
        + `출력=${usage.candidatesTokenCount ?? "?"} 사고=${usage.thoughtsTokenCount ?? 0}`;
}

/**
 * 다시 물으면 될 수도 있는 에러인지 판정한다. 재시도할 이유면 로그에 쓸 사유, 아니면 null.
 *
 * 예전엔 메시지에 "503"이 들어 있는지만 봤다. 유료 등급에선 그걸로 충분했는데
 * 무료 등급으로 옮기자마자 걸러지지 않는 실패가 쏟아졌다 (2026-08-05):
 *   - `fetch failed`  — 응답을 받기도 전에 연결이 끊긴 것. 상태 코드가 아예 없어 그냥 통과해 실패했다.
 *   - 429             — 무료 등급은 분당 15회 제한이 있다. 잠깐 기다리면 되는 건데 즉시 실패했다.
 * 반대로 400/401/403/404는 **절대 재시도하지 않는다.** 키가 틀렸거나 모델명이 틀렸거나
 * 요청이 잘못된 것이라 몇 번을 물어도 같은 답이 오고, 사용자만 그만큼 늦게 실패를 본다.
 * (3.x로 올릴 때 thinkingBudget이 INVALID_ARGUMENT로 죽던 게 바로 이 부류다)
 */
function retryReason(error) {
    if (error instanceof SyntaxError) return "JSON 파싱 실패";

    const msg = error?.message || "";
    // SDK가 HTTP 에러에 status를 실어준다. 메시지 문자열을 훑는 것보다 이쪽이 정확하다.
    const status = Number.isFinite(error?.status)
        ? error.status
        : Number((msg.match(/\[(\d{3})\s/) || [])[1]) || 0;

    if (status === 429) return QUOTA_REASON;
    if (status >= 500) return `${status} 과부하`;
    if (status >= 400) return null;

    // 상태 코드가 없다는 건 응답을 받기 전에 끝났다는 뜻이다. 이건 대체로 다시 하면 된다.
    if (/abort/i.test(msg)) return "응답 없음(제한 시간 초과)";
    if (/fetch failed|ECONNRESET|ETIMEDOUT|ENOTFOUND|EAI_AGAIN|socket hang up/i.test(msg)) {
        return "네트워크 오류";
    }
    return null;
}

/**
 * 생성 + JSON 파싱을 함께 재시도 (503 과부하 및 파싱 실패 모두 대응).
 *
 * @param {object} options
 *   - maxRetries: 시도 횟수
 *   - salvageIfHas: 전부 다 실패했을 때, 잘린 응답에서 건져 쓸지 판단할 필수 키 목록.
 *     여기 적힌 키가 **하나라도 안 살아나면 건지지 않고 실패시킨다.**
 *     숫자가 반쯤 빠진 리포트를 멀쩡한 척 보여주는 것보다 실패가 낫다.
 *   - attemptTimeoutMs: 한 번의 호출을 기다릴 상한
 *   - firstAttemptTimeoutMs: 첫 번째 호출만 따로 거는 상한. 안 주면 attemptTimeoutMs와 같다.
 *     매달린 첫 호출을 빨리 끊으려는 용도다 (FIRST_ATTEMPT_TIMEOUT_MS 주석 참고)
 *   - totalBudgetMs: 대기까지 합쳐 여기서 쓸 수 있는 전체 시간.
 *     **부르는 쪽의 함수 타임아웃보다 반드시 짧아야 한다.** 넘기면 응답을 조립할 시간이 없다.
 *   - fallbackModels: 5xx·429·무응답이 연달아 오면 남은 시도를 넘길 예비 모델 목록. 앞에서부터
 *     차례로 갈아타고, 다 쓰면 마지막 모델로 끝까지 간다. 없으면 끝까지 같은 모델로 간다.
 *   - fallbackAfter: 몇 번 연달아 튕겨야 갈아타는지
 */
async function generateAndParse(model, prompt, options = {}) {
    const {
        // 6회인 이유: 어제 과부하가 38초 이어졌다 (11:27:38~11:28:16).
        // 503은 2초쯤이면 튕겨 나오므로 시도 자체는 시간을 거의 안 먹고 대기가 창을 만든다.
        // 1+2+4+8+8초 = 23초에 시도 시간을 더해 35초쯤 버틴다.
        // 더 늘리지 않는 것은 무료 등급이 분당 15회 제한이라 마구 두드리면
        // 과부하가 풀려도 이번엔 429로 막히기 때문이다.
        maxRetries = 6,
        salvageIfHas = null,
        attemptTimeoutMs = ATTEMPT_TIMEOUT_MS,
        firstAttemptTimeoutMs = attemptTimeoutMs,
        totalBudgetMs = TOTAL_BUDGET_MS,
        fallbackModels = [],
        fallbackAfter = FALLBACK_AFTER_OVERLOADS
    } = options;
    // null이 섞여 올 수 있다 (유료 키가 없으면 그 자리를 비운다). 걸러서 순서만 남긴다.
    const chain = [model, ...fallbackModels.filter(Boolean)];
    const deadline = Date.now() + totalBudgetMs;

    // 프롬프트는 문자열이거나 파트 배열이다. 사진을 함께 보내는 쪽(extractMeal)이 배열을 쓴다.
    const parts = Array.isArray(prompt)
        ? prompt.map((part) => (typeof part === "string" ? { text: part } : part))
        : [{ text: prompt }];

    let lastError;
    let lastRaw = null;
    // 온도는 **파싱이 깨졌을 때만** 올린다. 과부하나 네트워크 문제로 다시 묻는 것은
    // 모델이 답을 만들지도 못한 경우라, 답의 내용을 바꿀 이유가 없다.
    let parseRetries = 0;
    // 5xx·429·무응답이 연달아 온 횟수. 모델이 답을 만들어 준 순간(파싱 실패 포함) 0으로 돌아간다.
    // 네트워크 오류는 세지 않는다 — 우리 쪽 연결 문제라 모델을 바꿔도 달라질 게 없다.
    let overloads = 0;
    let stage = 0;                 // chain에서 지금 묻고 있는 모델의 자리
    let current = chain[stage];

    for (let i = 0; i < maxRetries; i++) {
        const left = deadline - Date.now();
        if (left <= 0) {
            console.warn(`[gemini] 예산 ${totalBudgetMs}ms 소진 - ${i}번 시도하고 포기`);
            break;
        }

        let response = null;
        try {
            const request = { contents: [{ role: "user", parts }] };
            if (parseRetries > 0) {
                // 재시도 때 온도만 바꿔 다시 보내려면 원래 설정을 그대로 들고 가야 한다.
                // 요청에 generationConfig를 실으면 모델에 걸어둔 값을 **합치지 않고 통째로 덮어쓴다.**
                const baseConfig = current.generationConfig || {};
                const idx = Math.min(parseRetries - 1, RETRY_TEMPERATURES.length - 1);
                request.generationConfig = { ...baseConfig, temperature: RETRY_TEMPERATURES[idx] };
            }

            // 한 번의 호출에 상한을 건다. 이게 없으면 매달린 호출 하나가 예산을 통째로 먹고
            // 재시도할 기회조차 남기지 않는다.
            const cap = i === 0 ? firstAttemptTimeoutMs : attemptTimeoutMs;
            const result = await current.generateContent(request, {
                timeout: Math.min(cap, left)
            });
            response = result.response;
            lastRaw = response.text();
            return safeParseJson(lastRaw); // 파싱까지 성공해야 반환
        } catch (error) {
            lastError = error;
            const reason = retryReason(error);
            const isParseError = error instanceof SyntaxError;

            if (isParseError) {
                // 다음에 또 이러면 로그만 보고 원인을 잡을 수 있어야 한다.
                const tail = (lastRaw || "").slice(-RAW_TAIL_CHARS);
                console.warn(`[gemini] 파싱 실패 - ${describeResponse(response)} 길이=${(lastRaw || "").length}`);
                console.warn(`[gemini] 원문 끝: ${tail}`);
                parseRetries++;
                overloads = 0;
            }

            // 다시 물어도 소용없는 에러(키·모델명·요청이 틀림)는 즉시 종료.
            //
            // 단, **예비 모델**이 400·403·404로 거부한 것은 그 모델의 이름·설정·권한이 우리와
            // 안 맞는 것이다. 그 하나 때문에 뒤에 남은 모델(유료 키 포함)까지 못 물어보고 실패하면
            // 안 되므로, 뒤에 더 남아 있으면 건너뛴다.
            // 첫 모델의 거부는 그대로 던진다 — 프롬프트 자체가 틀렸다면 어느 모델에 물어도 같다.
            // (2026-12: 모델마다 받는 thinking 설정이 달라, 설정이 안 맞는 예비 모델 하나가
            //  예비 모델 사슬 전체를 끊을 수 있었다. gemini.js generationConfigLowThinking 참고)
            if (!reason) {
                if (stage > 0 && stage < chain.length - 1) {
                    console.warn(`[gemini] 예비 모델 ${stage}단계가 거부됨 - 다음 모델로 건너뜀 (${error?.message || error})`);
                    stage++;
                    current = chain[stage];
                    overloads = 0;
                    continue;
                }
                throw error;
            }

            // 마지막 시도 뒤에는 기다리지 않는다. 다시 물어보지도 않을 거면서
            // 4초를 더 세우면 사용자만 그만큼 늦게 실패를 본다.
            if (i === maxRetries - 1) break;

            // 429(호출 한도)는 기다린다고 풀리지 않는다. 한도는 모델·키마다 따로 잡히므로
            // 한도에 걸린 모델을 두 번 붙들 이유가 없다 — 예비 모델이 남아 있으면 **첫 429에서** 옮긴다.
            // (2026-12: 3.5-flash-lite가 503인 동안 3.5-flash가 하루 20회 429로 막혀, 두 번을
            //  기다리는 사이 예산이 끝나 분석이 통째로 실패했다)
            // 503·무응답은 한 번은 잡음일 수 있어 기존처럼 두 번까지 센다.
            // 마지막 모델이면 옮겨 갈 곳이 없으니 아래 백오프 재시도로 간다.
            if (reason === QUOTA_REASON && stage < chain.length - 1) {
                stage++;
                current = chain[stage];
                overloads = 0;
                console.warn(`[gemini] ${reason} - 기다리지 않고 바로 예비 모델 ${stage}단계로 갈아탐 (${current.model || "?"}, 남은 예산 ${Math.max(0, deadline - Date.now())}ms)`);
                continue;
            }

            // 5xx·429·무응답이 연달아 오면 다음 예비 모델로 갈아탄다. 기다리지 않고 바로 묻는다 —
            // 대기는 같은 모델의 과부하가 풀리길 기대하는 것인데, 모델을 바꿨으면 그 이유가 없다.
            if (/과부하|한도|응답 없음/.test(reason)) overloads++;
            if (stage < chain.length - 1 && overloads >= fallbackAfter) {
                stage++;
                current = chain[stage];
                // 남은 예산도 같이 남긴다. 갈아타 놓고 물을 시간이 없으면 다음 줄에 "예산 소진"이 찍히는데,
                // 그 둘을 붙여 봐야 "옵션 조합이 틀렸다"는 걸 알 수 있다 (PHOTO_RETRY_OPTIONS 주석 참고).
                console.warn(`[gemini] ${reason} ${overloads}번 연속 - 예비 모델 ${stage}단계로 갈아탐 (${current.model || "?"}, 남은 예산 ${Math.max(0, deadline - Date.now())}ms)`);
                overloads = 0;
                continue;
            }

            // 1·2·4·8초에서 절반~전부 사이로 흔든다. 같은 순간에 몰려 다시 나가면
            // 과부하일 때 똑같이 또 튕긴다.
            const base = Math.min(MAX_BACKOFF_MS, Math.pow(2, i) * 1000);
            const delay = Math.round(base * (0.5 + Math.random() * 0.5));
            if (Date.now() + delay >= deadline) {
                console.warn(`[gemini] 예산이 ${delay}ms를 못 버팀 - ${i + 1}번 시도하고 포기 (사유: ${reason})`);
                break;
            }

            console.warn(`재시도(${i + 1}/${maxRetries}) - 사유: ${reason} (${delay}ms 대기)`);
            await new Promise(resolve => setTimeout(resolve, delay));
        }
    }

    // 마지막 수단. 여기까지 왔다는 건 다시 물어도 안 된다는 뜻이라,
    // 잘린 응답이라도 필요한 부분이 다 들어 있으면 실패시키는 것보다 쓰는 편이 낫다.
    if (salvageIfHas) {
        const salvaged = salvageTruncatedJson(lastRaw);
        const enough = salvaged && salvageIfHas.every((key) => salvaged[key] != null);
        if (enough) {
            console.warn(`[gemini] 잘린 응답에서 건져 씀 - 살린 키: ${Object.keys(salvaged).join(", ")}`);
            return salvaged;
        }
    }

    // 한 번도 못 물어본 채로 예산이 끝났으면 lastError가 없다. 그대로 던지면
    // undefined가 올라가 호출한 쪽의 error.message에서 또 터진다.
    throw lastError || new Error(`[gemini] 시간이 없어 한 번도 묻지 못함 (예산 ${totalBudgetMs}ms)`);
}

module.exports = {
    safeParseJson, salvageTruncatedJson, generateAndParse, retryReason, paidModel,
    generationConfig25, generationConfigLowThinking, freeFallbackModels, QUOTA_REASON,
    FIRST_ATTEMPT_TIMEOUT_MS, PHOTO_RETRY_OPTIONS
};
