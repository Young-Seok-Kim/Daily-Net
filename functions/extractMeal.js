/**
 * 음식 사진에서 메뉴명을 읽어오는 함수.
 */
const { onRequest } = require("firebase-functions/v2/https");
const { rejectNonAppRequest } = require("./requestGuard");
const { GoogleGenerativeAI } = require("@google/generative-ai");
const { LABELS, resolveLang } = require("./labels");
const { generateAndParse, paidModel, freeFallbackModels, PHOTO_RETRY_OPTIONS } = require("./gemini");
const { verifyUser, reservePhoto, refundPhoto } = require("./quota");
const { normalizeExtracted, toInputText } = require("./extractItems");

/**
 * 한 요청에 받는 사진 장수 상한. 앱의 갤러리 선택(PickMultipleVisualMedia maxItems)과 같은 값이다.
 * 앱이 768px·JPEG 80%로 줄여 보내므로 5장이어도 요청 본문은 1MB 안팎이다.
 * 더 받아봐야 한 끼에 그만큼 찍는 일이 없고, 토큰과 응답 시간만 는다.
 */
const MAX_IMAGES = 5;

/**
 * 음식 사진에서 메뉴를 읽어 입력창에 채울 텍스트로 바꿔준다.
 *
 * 분석(analyzeDiet)과 분리한 이유:
 * - 분석 횟수를 소모하면 안 된다. 사진은 "입력을 돕는" 단계일 뿐이다
 * - 실패해도 분석 경로에 영향이 없어야 한다
 * - 응답이 짧아 타임아웃도 훨씬 짧게 잡을 수 있다
 *
 * 결과를 그대로 확정하지 않고 입력창 초안으로 채워 사용자가 고치게 하는 것을 전제로 한다.
 * AI의 양(그램) 추정은 정확하지 않기 때문이다.
 */
exports.extractMeal = onRequest({
    region: "asia-northeast3",
    cors: true,
    // 유료 키 폴백(gemini.js paidModel)은 시크릿 GEMINI_API_KEY_PAID가 있어야 산다.
    // 2026-09-15 확인: 그 시크릿이 Secret Manager에 만들어진 적이 없어 배포가 검증 단계에서 막혔다.
    // 되살리려면 시크릿을 만들고(`firebase functions:secrets:set GEMINI_API_KEY_PAID`)
    // 아래 목록에 "GEMINI_API_KEY_PAID"를 다시 넣어 재배포한다. 코드 쪽은 키가 없으면 그냥 건너뛴다.
    secrets: ["GEMINI_API_KEY"],
    enforceAppCheck: true,
    timeoutSeconds: 60,
}, async (req, res) => {
    // 스캐너·봇의 GET이나 빈 요청은 모델을 부르기 전에 끊는다 (requestGuard.js 참고)
    if (rejectNonAppRequest(req, res)) return;

    const lang = resolveLang(req.body && req.body.language);
    const L = LABELS[lang];

    // 결과를 못 냈을 때 차감분을 되돌리려면 catch에서도 알아야 한다
    let user = null;
    let reserved = false;

    try {
        const { image, mimeType } = req.body;

        // b34부터 갤러리에서 여러 장을 골라 한 요청에 보낸다 (images). 같은 끼니를 접시별로
        // 따로 찍어둔 경우라, 장마다 따로 묻는 것보다 한 번에 보고 한 끼로 묶어 읽는 편이
        // 중복(같은 반찬이 두 장에 보임)도 피하고 Gemini 호출도 한 번으로 끝난다.
        // 구버전 앱은 image 하나만 보내므로 그것도 그대로 받는다.
        const images = (Array.isArray(req.body.images) ? req.body.images : [image])
            .filter((img) => typeof img === "string" && img.length > 0)
            .slice(0, MAX_IMAGES);

        if (images.length === 0) {
            return res.status(400).json({ text: "", items: [], error: "image required" });
        }

        // 이 함수는 b24에서 처음 생겼다. 호출하는 앱은 전부 토큰을 보내므로
        // analyzeDiet과 달리 구버전 호환을 걱정할 필요 없이 인증을 요구할 수 있다.
        user = await verifyUser(req);
        if (!user) {
            return res.status(401).json({ text: "", items: [], error: L.authRequired });
        }

        // 사진 인식에는 횟수 제한이 없다. 다만 계정 탈취·스크립트로 하루 수백 장을 보내는
        // 비용 사고만 막는 시도 상한(quota.js DAILY_PHOTO_ATTEMPT_LIMIT)이 있고, 장수만큼 센다.
        const photo = await reservePhoto(user, images.length);
        if (!photo.allowed) {
            console.warn(`[extract] 시도 상한 ${photo.attempts}/${photo.limit} uid=${user.uid}`);
            return res.status(429).json({ text: "", items: [], error: L.photoLimitReached });
        }
        reserved = true;

        const genAI = new GoogleGenerativeAI(process.env.GEMINI_API_KEY);
        const generationConfig = {
            responseMimeType: "application/json",
            temperature: 0.2, // 메뉴 인식은 창의성이 필요 없다
            maxOutputTokens: 1024,
            // 3.x는 thinkingBudget 대신 thinkingLevel (analyzeDiet.js 주석 참고)
            thinkingConfig: { thinkingLevel: "minimal" }
        };
        // 무료 등급 하루 한도 때문에 3.5-flash-lite (analyzeDiet.js 주석 참고)
        const model = genAI.getGenerativeModel({ model: "gemini-3.5-flash-lite", generationConfig });
        // 그다음은 3.5-flash → 3.8-flash → 2.5-flash-lite 순, 마지막이 유료 키 (gemini.js freeFallbackModels 참고)
        const fallbackModels = [
            ...freeFallbackModels(genAI, generationConfig),
            paidModel("gemini-3.5-flash-lite", generationConfig)
        ];

        const multi = images.length > 1;
        const prompt = `
            ${multi
                ? `이 ${images.length}장의 사진에 담긴 음식을 식별하십시오.
            사진들은 **모두 같은 한 끼**를 찍은 것입니다. 접시나 각도를 달리해 찍었을 뿐이므로,
            **같은 음식이 여러 장에 겹쳐 보여도 한 번만 세십시오.** 장마다 따로 적으면 열량이 몇 배로 부풀어 오릅니다.`
                : "이 사진에 담긴 음식을 식별하십시오."}

            [지침]
            1. 보이는 메뉴를 각각 항목으로 나누십시오. 반찬처럼 여러 개가 함께 있으면 묶어도 됩니다.
            2. **포장지·컵·라벨·간판에서 브랜드나 제품명을 읽을 수 있으면 name 앞에 붙이십시오.**
               (예: "아메리카노"가 아니라 "스타벅스 아메리카노", "삼각김밥"이 아니라 "GS25 참치마요 삼각김밥")
               - 브랜드가 확실할 때만 붙이십시오. 비슷해 보인다는 이유로 짐작해 붙이지 마십시오.
               - 글자가 안 보이거나 일반 조리 음식이면 브랜드 없이 메뉴명만 적으십시오.
               - **제로·라이트·무설탕·다이어트 표기를 특히 주의해서 찾으십시오.**
                 (zero, light, no sugar, 무가당, 저칼로리, 슈가프리 등. 작게 인쇄된 경우가 많습니다)
                 - 같은 브랜드라도 이 표기 하나로 열량이 **0에 가깝게 달라집니다.**
                   파워에이드 360mL는 90kcal이지만 제로는 0kcal입니다.
                 - 표기가 있으면 반드시 이름에 넣으십시오. (예: "파워에이드 제로 마운틴블라스트")
                 - **글씨가 작아 확신이 없으면 맛 이름까지 단정하지 말고 브랜드만 적으십시오.**
                   틀린 맛 이름을 붙이면 그 제품의 열량으로 계산되어 오히려 더 크게 틀립니다.
            3. **포장에 용량·중량이 적혀 있으면 그것을 그대로 amount에 옮기십시오.**
               (예: 캔에 "500mL", 봉지에 "90g", 병에 "1.5L"가 보이면 그대로)
               - 이건 눈대중이 아니라 **읽은 사실**이므로 어림짐작보다 우선합니다.
               - 여러 개가 보이면 개수도 함께 적으십시오. (예: "500mL 2캔")
               - ⚠️ **여러 개가 든 포장은 "총 내용량"이 아니라 낱개 중량을 옮기십시오.**
                 - 예: "총 내용량 180g (30g x 6개)" → amount는 **"1개 30g"** (180g이 아닙니다)
                 - 총 내용량은 **봉지에 든 전부**이지 사용자가 먹은 양이 아닙니다.
                   몇 개를 먹었는지는 아래 5번을 따르십시오
                 - **실제로 오예스 6개입이 180g·900kcal로 나간 적이 있습니다.**
                   인쇄된 숫자를 옮기라는 이 지시와 5번이 부딪친 결과였습니다. 5번이 맞습니다
               - 글자가 흐려 확실하지 않으면 적지 마십시오. 숫자를 지어내면 안 됩니다.
            4. 용량이 안 보이는 음식은 양을 눈대중으로 추정해 amount에 적고,
               그 양을 기준으로 칼로리를 산출하십시오.
               - 일상에서 쓰는 짧은 표현으로 적으십시오. (예: 1공기, 1인분, 2개, 반 접시, 조금)
               - 이때는 그램(g)을 쓰지 마십시오. 눈대중한 무게는 사용자가 가늠하기 어렵습니다.
                 (포장에 인쇄된 중량을 옮겨 적는 위 3번과는 다릅니다)
               - 양을 도저히 가늠할 수 없으면 amount를 빈 문자열("")로 두십시오. 지어내지 마십시오.
               - **메뉴판·영수증·주문 내역에 적힌 가격은 열량이 아닙니다.** kcal에 옮기지 마십시오.
                 (실제로 "숙성삼겹 16,000원"이 16000kcal로 나간 적이 있습니다)
                 가격만 보이고 음식 사진이 없어도 kcal은 메뉴명으로 눈대중해 산출하십시오.
            5. **영양성분표가 보이면 숫자를 읽어 label과 eatenAmount에 담으십시오.**
               인쇄된 값이 가장 정확합니다.
               - ⚠️ **계산은 하지 마십시오. 읽은 숫자를 그대로 담기만 하십시오.**
                 곱하고 나누는 것은 서버가 합니다. 당신이 셈까지 하면 틀릴 수 있습니다
               - **label.kcal** — 성분표에 적힌 열량 숫자
               - **label.basisAmount** — 그 열량이 **무엇 얼마당**인지, 숫자만
                 ("100g당"이면 100, "1회 제공량(30g)당"이면 30, "총 내용량 80g당"이면 80)
               - **eatenAmount** — 사용자가 먹은 양. **basisAmount와 같은 단위로** 적으십시오
                 (기준이 g이면 g으로, ml이면 ml로. 단위가 같아야 서버가 맞게 계산합니다)
               - ⚠️ **eatenAmount는 amount에 적은 양과 반드시 일치해야 합니다.**
                 amount에 "468g"이라고 적어놓고 eatenAmount에 39를 담으면,
                 사용자는 **468g이라 쓰여 있는데 39g치 열량**을 보게 됩니다. 그 자체로 모순입니다
               - ⚠️ **여러 개가 든 포장(N개입)은 몇 개를 먹었는지 사진만으로 알 수 없습니다.**
                 **표시가 없으면 1개만 먹은 것으로 잡고, amount에도 "1개"를 적으십시오.**
                 - 예: "39g당 171kcal"인 초코파이 **12봉지들이 박스**가 보임
                   → amount:"**1개 39g**", label:{kcal:171, basisAmount:39}, eatenAmount:39
                 - ❌ amount에 "468g (39g x 12봉지)"라고 **포장 총량을 적으면 안 됩니다.**
                   468g이라 써놓고 39g치 열량을 붙이면 그 줄은 그 자체로 앞뒤가 안 맞습니다.
                   **실제로 그렇게 나갔습니다.** amount와 eatenAmount는 언제나 같은 양을 가리켜야 합니다
                 - 12개들이 박스를 통째로 먹는 일은 드뭅니다. 사용자가 입력창에서
                   "3개"로 고칠 수 있으니 **모르면 적게 잡는 쪽**을 고르십시오
                 - 뜯긴 껍질이나 꺼내놓은 개수가 보이면 **그만큼 세십시오.**
                   그때는 amount:"3개 117g", eatenAmount:117 처럼 개수를 곱해 적습니다
                 - **봉지 하나짜리는 그 봉지 전체가 1개입니다.** (과자 82g 한 봉 → eatenAmount:82)
                   여러 개가 든 포장에만 해당하는 규칙입니다
               - 예: "100g당 500kcal" 봉지(80g)를 다 먹음
                 → label:{kcal:500, basisAmount:100}, eatenAmount:80
               - 예: "1회 제공량 30g당 150kcal"인 80g 봉지를 다 먹음
                 → label:{kcal:150, basisAmount:30}, eatenAmount:80
                 (**1회 제공량은 봉지 전체가 아닙니다.** basisAmount는 30이지 80이 아닙니다)
               - 예: "100ml당 62kcal" 우유를 200ml 마심
                 → label:{kcal:62, basisAmount:100}, eatenAmount:200
               - **기준이 무엇인지 확실하지 않으면 label을 null로 두십시오.**
                 기준을 잘못 잡은 값은 눈대중보다 나쁩니다. 몇 배씩 틀립니다
               - 숫자가 흐리거나 일부만 보여도 null로 두십시오. 지어내면 안 됩니다
               - 성분표가 없는 일반 조리 음식은 당연히 null이고, 그때는 4번대로 kcal에 눈대중값을 담습니다
            6. **성분표가 아니라도 열량이 인쇄되어 있으면 printedKcal에 그 숫자를 담으십시오.**
               카페·패스트푸드 메뉴판, 컵 홀더나 컵 라벨 스티커, 도시락·샐러드 포장 앞면,
               주문 앱 화면처럼 **"아메리카노 10kcal", "열량 520kcal"** 식으로 적힌 값입니다.
               - 이것도 읽은 사실이므로 눈대중(kcal)보다 우선합니다. **보이는데 안 담으면 버려집니다.**
               - printedKcal은 **1개(1잔·1인분)당** 값입니다. 곱하지 마십시오. 여러 개를 먹었으면
                 amount에 "2잔"처럼 개수를 적고, 곱셈은 서버가 합니다
                 (예: 메뉴판에 "카페라떼 180kcal", 2잔 보임 → amount:"2잔", printedKcal:180)
               - **"kcal"(또는 칼로리) 단위가 함께 적힌 숫자만** 담으십시오. 가격·용량·당류 숫자는 아닙니다.
                 메뉴판의 4,500원이나 355ml가 printedKcal로 들어오면 한 끼가 통째로 틀립니다
               - 메뉴판에 여러 메뉴의 열량이 있으면 **먹은 그 메뉴의 값**만 담으십시오.
                 사이즈별로 다르면 보이는 컵 크기에 맞는 값을, 어느 것인지 모르면 작은 쪽을 고르십시오
               - 흐리거나 어느 메뉴의 값인지 확실하지 않으면 null로 두십시오. 지어내면 안 됩니다
               - 성분표(5번)를 읽을 수 있으면 그쪽이 더 정확하므로 label을 채우고 printedKcal은 null로 둡니다
            7. 음식이 아니거나 식별할 수 없으면 빈 배열([])을 반환하십시오. 추측으로 지어내지 마십시오.
            8. 메뉴명(name)과 양(amount) 모두 반드시 ${L.outputLanguage}로 작성하십시오.
               (브랜드명은 고유명사이므로 원래 표기 그대로 두십시오)
            9. Markdown 없이 순수 JSON만 응답하십시오.

            {
              "items": [{
                "name": "메뉴명", "amount": "1인분", "kcal": 0,
                "label": { "kcal": 0, "basisAmount": 0 }, "eatenAmount": 0,
                "printedKcal": null
              }]
            }
        `;

        // analyzeDiet과 같은 무료 등급 모델을 쓴다. 과부하와 끊긴 연결은 여기서도 그대로 온다.
        //
        // 예산이 analyzeDiet(80초)보다 짧은 이유는 이 함수의 타임아웃이 60초이기 때문이다.
        // 재시도하다 60초를 넘기면 사용자는 아무것도 못 받는다. 다만 매달린 호출 두 번 뒤에
        // 예비 모델을 한 번은 물을 수 있어야 한다 (gemini.js PHOTO_RETRY_OPTIONS 주석 참고).
        // 건져 쓰기(salvageIfHas)는 하지 않는다 — 잘린 목록은 음식이 통째로 빠진 목록이고,
        // 그건 사용자가 알아채기 어려운 채로 칼로리를 덜 세게 만든다.
        const data = await generateAndParse(
            model,
            [
                ...images.map((img) => ({ inlineData: { data: img, mimeType: mimeType || "image/jpeg" } })),
                prompt
            ],
            { ...PHOTO_RETRY_OPTIONS, fallbackModels }
        );
        const items = normalizeExtracted(data.items);

        // 음식을 못 알아봤으면 사용자가 얻은 게 없으므로 횟수를 돌려준다.
        // (시도 횟수는 그대로 남아 악용은 계속 막힌다)
        if (items.length === 0 && reserved) {
            await refundPhoto(user.uid);
        }

        // 사진에서 무엇을 읽어냈는지.
        //
        // 브랜드와 용량을 읽으라고 지시해 뒀지만 **모델이 지키는지는 결과를 봐야 안다.**
        // 이걸 안 남기면 "사진으로 용량이 들어오나?"를 확인할 방법이 없다.
        // (analyzeDiet의 [meals]와 같은 이유다 — 무엇이 들어왔는지 알아야 무엇이 빠졌는지 안다)
        // *는 사진에서 읽은 값이라는 표시. 괄호 안은 그 근거다 — 성분표면 열량/기준×먹은양,
        // 메뉴판 등에 인쇄된 개당 값이면 열량×개수. 기준이 30인지 100인지 400인지 보여야
        // 1회 제공량을 봉지 전체로 착각했는지 가릴 수 있다.
        console.log(
            "[extract]",
            multi ? `(${images.length}장)` : "",
            items.length === 0
                ? "인식 실패"
                : items
                    .map((m) =>
                        `${m.name}${m.amount ? " " + m.amount : ""} ${m.kcal}` +
                        (m.kcalFromLabel ? `*(${m.basis})` : "")
                    )
                    .join(" / ")
        );

        // 이름에 적은 양과 계산에 쓴 양이 어긋난 줄. 값은 그대로 두고 알리기만 한다.
        // 프롬프트로도 막아뒀지만 지시는 지켜지는지 확인할 방법이 없어서 여기서 잰다.
        for (const bad of items.filter((m) => m.mismatch)) {
            console.warn(`[extract-warn] ${bad.name} ${bad.amount} → ${bad.kcal}kcal: ${bad.mismatch}`);
        }

        // 입력창에 그대로 넣을 수 있는 형태로 합쳐서 준다.
        //
        // 양을 함께 넣는 이유는 두 가지다.
        // 하나는 사용자가 "밥 1공기"를 "밥 반공기"로 고치는 편이 처음부터 타이핑하는 것보다 쉬워서고,
        // 다른 하나는 이 문자열이 그대로 analyzeDiet으로 넘어가기 때문이다.
        // "밥"만 있을 때보다 "밥 1공기"가 있을 때 칼로리 추정이 훨씬 정확해진다.
        //
        // 앱은 이 text만 보고 입력창을 채우므로 구버전에서도 그대로 적용된다.
        //
        // 사진에서 읽은 열량(성분표·메뉴판 등 인쇄된 값)은 **텍스트에 같이 적는다.** 그래야 analyzeDiet까지
        // 살아서 간다. items[].kcal은 여기서 끝나고 분석에는 안 쓰이기 때문이다 — 읽어놓고 안 적으면 버려진다.
        res.status(200).json({
            text: toInputText(items, L.perUnit),
            items: items
        });
    } catch (error) {
        console.error("extractMeal Error:", error.message);

        // 오류로 끝났으면 차감분을 되돌린다
        if (reserved && user) {
            await refundPhoto(user.uid);
        }

        res.status(500).json({ text: "", items: [], error: L.error });
    }
});
