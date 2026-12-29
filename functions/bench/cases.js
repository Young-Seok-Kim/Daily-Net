/**
 * 칼로리 정확도 시험지. 답이 하나로 정해지는 것만 넣는다.
 *
 * "제육볶음 1인분"처럼 집집마다 다른 음식은 넣지 않는다. 답이 흐리면 점수가 흔들려도
 * 프롬프트 탓인지 답 탓인지 알 수 없다.
 *
 * kind
 *   food   무게가 적힌 단일 식품. 답 = USDA FoodData Central(SR Legacy)의 100g당 kcal × 무게.
 *          per100 옆 번호가 fdcId다 (https://fdc.nal.usda.gov/food-details/<fdcId>)
 *   stated 입력에 칼로리가 적힌 것. 적힌 값 그대로여야 한다
 *   math   개당 값·나눠 먹기. 곱하고 나눈 값이어야 한다
 */
const food = (input, per100, grams, fdcId) =>
    ({ kind: "food", input, kcal: Math.round((per100 * grams) / 100), fdcId });
const stated = (input, kcal) => ({ kind: "stated", input, kcal });
const math = (input, kcal) => ({ kind: "math", input, kcal });

module.exports = [
    food("껍질 벗긴 바나나 120g", 89, 120, 173944),
    food("껍질 벗긴 생사과 200g", 48, 200, 171689),
    food("삶은 계란 껍질 빼고 100g", 155, 100, 173424),
    food("구운 닭가슴살 150g", 165, 150, 171477),
    food("일반 우유 200g", 61, 200, 171265),
    food("올리브유 10g", 884, 10, 171413),
    food("생아몬드 30g", 579, 30, 170567),
    food("호두 20g", 654, 20, 170187),
    food("아보카도 과육 100g", 160, 100, 171705),
    food("껍질 벗긴 삶은 감자 200g", 86, 200, 170440),
    food("껍질 벗긴 군고구마 150g", 90, 150, 168483),
    food("오렌지 과육 200g", 47, 200, 169097),
    food("파인애플 과육 150g", 50, 150, 169124),
    food("계란후라이 50g", 196, 50, 173423),
    food("껍질 벗긴 바나나 60g", 89, 60, 173944),
    food("구운 닭가슴살 300g", 165, 300, 171477),

    stated("씨리얼 초코 80g 400kcal", 400),
    stated("그릭요거트 150g 120kcal", 120),
    stated("현미밥 1공기 210g 310kcal", 310),
    // 개수가 있어도 "개당"이 없으면 이미 총합이다. 앱의 "내 칼로리" 칩이 이 꼴로 넣는다
    stated("삶은 계란 2개 140kcal", 140),
    stated("김밥 1줄 480kcal", 480),
    stated("닭가슴살 소시지 3개 270kcal", 270),
    // 상식보다 낮거나 높아 보여도 고치면 안 된다
    stated("저칼로리 아이스크림 100g 60kcal", 60),
    stated("제로콜라 355ml 0kcal", 0),

    math("초코바 3개 (개당 39g 171kcal)", 513),
    math("이온음료 2캔 (개당 500ml 105kcal)", 210),
    math("단백질바 2개 (개당 50g 190kcal)", 380),
    math("치킨 1마리 1800kcal 3명이 나눠먹음", 600),
    math("피자 1판 2000kcal 4명이 나눠먹음", 500),
    math("감자튀김 400kcal 둘이 나눠먹음", 200),
    math("쿠키 5개 (개당 12g 60kcal)", 300),
    math("만두 10개 (개당 35g 70kcal)", 700)
];
