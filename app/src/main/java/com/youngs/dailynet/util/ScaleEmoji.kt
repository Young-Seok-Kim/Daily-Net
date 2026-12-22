package com.youngs.dailynet.util

import com.youngs.dailynet.data.model.AnalysisItem

/**
 * 메뉴·운동 이름에서 저울에 올릴 이모지를 고른다.
 *
 * 이름만 보고 고르므로 AI도 서버도 쓰지 않고, 예전 기록에도 그대로 통한다.
 * 못 고르면 null이고, 그때는 저울이 끼니마다 정해 둔 그림을 그린다. 틀린 그림보다 그쪽이 낫다.
 */
object ScaleEmoji {

    private class Rule(val emoji: String, pattern: String) {
        val regex = Regex(pattern, RegexOption.IGNORE_CASE)
    }

    /** 낱말 끝에 올 때만 맞는 한 글자. "국"이 "중국집"에, "면"이 "면역"에 걸리지 않게 한다 */
    private const val END = "(?![가-힣])"
    private const val ALONE = "(?<![가-힣])"

    private val FOODS = listOf(
        Rule("🍕", "피자|\\bpizza"),
        Rule("🍔", "버거|와퍼|빅맥|burger"),
        Rule("🌭", "핫도그|소시지|소세지|hot ?dog|sausage"),
        Rule("🍟", "감자튀김|프렌치프라이|후렌치|\\bfries"),
        Rule("🍗", "치킨|통닭|닭다리|닭강정|닭가슴살|닭갈비|닭볶음|백숙|\\bchicken"),
        Rule("🥓", "베이컨|\\bbacon"),
        Rule("🥩", "스테이크|삼겹살|목살|항정살|등심|안심|차돌|소고기|돼지고기|쇠고기|한우|불고기|제육|육회|고기${END}|\\bsteak|\\bbeef|\\bpork"),
        Rule("🍖", "갈비|족발|보쌈|수육|돈까스|돈가스|까스|탕수육|\\bribs"),
        Rule("🍤", "튀김|새우|가라아게|\\bshrimp|\\btempura"),
        Rule("🥟", "만두|딤섬|교자|dumpling"),
        Rule("🍳", "계란프라이|달걀프라이|계란후라이|달걀후라이|오믈렛|계란말이|스크램블|\\bomelet|fried egg"),
        Rule("🥚", "계란|달걀|\\beggs?\\b"),
        Rule("🥗", "샐러드|포케|나물|\\bsalad|\\bpoke\\b"),
        Rule("🥪", "샌드위치|토스트|\\bsandwich|\\btoast"),
        Rule("🌮", "타코|\\btaco"),
        Rule("🌯", "부리또|부리토|또띠아|월남쌈|\\bburrito|\\bwrap\\b"),
        Rule("🍝", "파스타|스파게티|\\bpasta|spaghetti"),
        Rule("🍜", "라면|라멘|국수|우동|소바|짜장면|자장면|짬뽕|냉면|쫄면|면${END}|\\bnoodles?|\\bramen"),
        Rule("🥘", "비빔밥|볶음밥|리조또|빠에야|두루치기|\\bbibimbap"),
        Rule("🍛", "카레|커리|덮밥|\\bcurry"),
        Rule("🍲", "찌개|전골|국밥|떡볶이|마라탕|샤브샤브|해장국|부대찌개|(국|탕)${END}|\\bstew|\\bsoup"),
        Rule("🥣", "시리얼|오트밀|그래놀라|수프|스프|죽${END}|\\bcereal|\\boat"),
        Rule("🍱", "도시락|\\bbento"),
        Rule("🍣", "초밥|스시|사시미|(?<![\\d ])회${END}|\\bsushi|\\bsashimi"),
        Rule("🍙", "김밥|주먹밥|\\bgimbap|\\bkimbap"),
        Rule("🍚", "밥${END}|현미|\\brice\\b"),
        Rule("🍢", "어묵|오뎅|꼬치"),
        Rule("🍡", "떡${END}"),
        Rule("🥬", "김치|상추|배추|양배추|쌈${END}|\\bkimchi"),
        Rule("🐟", "생선|고등어|연어|참치|갈치|삼치|조기${END}|\\bfish|\\bsalmon|\\btuna"),
        Rule("🦑", "오징어|쭈꾸미|주꾸미|\\bsquid"),
        Rule("🐙", "문어|낙지|\\boctopus"),
        Rule("🦀", "꽃게|대게|킹크랩|게장|\\bcrab"),
        Rule("🧀", "치즈|\\bcheese"),
        Rule("🥞", "팬케이크|핫케이크|부침개|파전|김치전|전${END}|\\bpancake"),
        Rule("🥐", "크루아상|크로와상|크로플|\\bcroissant"),
        Rule("🥖", "바게트|\\bbaguette"),
        Rule("🍞", "빵|베이글|\\bbread|\\bbagel"),
        Rule("🍩", "도넛|도너츠|\\bdonut|doughnut"),
        Rule("🍪", "쿠키|과자|비스킷|크래커|\\bcookie|\\bcracker"),
        Rule("🍰", "케이크|케익|타르트|마카롱|티라미수|\\bcake"),
        Rule("🍫", "초콜릿|초콜렛|초코${END}|초코바|에너지바|프로틴바|단백질바|\\bchocolate"),
        Rule("🍬", "사탕|젤리|캐러멜|\\bcandy"),
        Rule("🍮", "푸딩|\\bpudding"),
        Rule("🍦", "아이스크림|빙수|소프트콘|\\bice ?cream|\\bgelato"),
        Rule("🥛", "우유|두유|요거트|요구르트|\\bmilk|\\byogh?urt"),
        Rule("☕", "커피|아메리카노|라떼|라테|카푸치노|에스프레소|콜드브루|마끼아또|\\bcoffee|\\blatte|americano|cappuccino|espresso"),
        Rule("🧋", "버블티|밀크티|bubble tea|milk tea"),
        Rule("🍵", "녹차|홍차|보리차|허브티|차${END}|\\btea\\b"),
        Rule("🥤", "콜라|사이다|주스|쥬스|스무디|에이드|탄산|음료|쉐이크|셰이크|프로틴${END}|\\bcoke|\\bcola|\\bsoda|\\bjuice|\\bsmoothie|\\bshake"),
        Rule("🍺", "맥주|\\bbeers?\\b"),
        Rule("🍷", "와인|\\bwine"),
        Rule("🍶", "소주|막걸리|청주|사케|\\bsoju|\\bsake\\b"),
        Rule("🥃", "위스키|하이볼|\\bwhisk"),
        Rule("🍎", "사과|\\bapple"),
        Rule("🍐", "${ALONE}배${END}|\\bpear"),
        Rule("🍊", "귤|오렌지|한라봉|\\borange|\\btangerine"),
        Rule("🍌", "바나나|\\bbanana"),
        Rule("🍉", "수박|\\bwatermelon"),
        Rule("🍈", "멜론|참외|\\bmelon"),
        Rule("🍇", "포도|샤인머스캣|\\bgrape"),
        Rule("🍓", "딸기|strawberr"),
        Rule("🫐", "블루베리|blueberr"),
        Rule("🍑", "복숭아|자두|\\bpeach"),
        Rule("🍒", "체리|\\bcherr"),
        Rule("🍍", "파인애플|pineapple"),
        Rule("🥝", "키위|\\bkiwi"),
        Rule("🍅", "토마토|\\btomato"),
        Rule("🥑", "아보카도|avocado"),
        Rule("🍠", "고구마|sweet potato"),
        Rule("🥔", "감자|\\bpotato"),
        Rule("🌽", "옥수수|\\bcorn\\b"),
        Rule("🥒", "오이|cucumber"),
        Rule("🥕", "당근|\\bcarrot"),
        Rule("🥦", "브로콜리|broccoli"),
        Rule("🍄", "버섯|mushroom"),
        Rule("🥜", "땅콩|아몬드|견과|호두|캐슈|\\bpeanut|\\balmond|\\bnuts?\\b"),
        // 그림이 없는데 다른 낱말에 걸리는 것
        Rule("", "설탕|eggplant")
    )

    private val SPORTS = listOf(
        Rule("🥊", "복싱|권투|무에타이|격투기|\\bmma\\b|boxing"),
        Rule("🥋", "태권도|유도|주짓수|검도|합기도|가라테|taekwondo|\\bjudo|jiu.?jitsu|karate"),
        Rule("🧗", "클라이밍|암벽|볼더링|climbing|bouldering"),
        Rule("🏊", "수영|아쿠아로빅|swim"),
        Rule("🚴", "자전거|사이클|스피닝|라이딩|\\bbik(e|ing)|cycling|spinning"),
        Rule("🏃", "달리기|러닝|런닝|조깅|마라톤|트레드밀|\\brun|jogging|marathon|treadmill"),
        Rule("🚶", "걷기|산책|워킹|\\bwalk"),
        Rule("⛰️", "등산|하이킹|트레킹|hiking|trekking"),
        Rule("🧘", "요가|필라테스|명상|yoga|pilates"),
        Rule("🤸", "스트레칭|체조|맨몸운동|stretching|gymnastics"),
        Rule("💃", "댄스|줌바|에어로빅|발레|춤|danc(e|ing)|zumba|aerobic"),
        Rule("⚽", "축구|풋살|soccer|futsal|football"),
        Rule("🏀", "농구|basketball"),
        Rule("⚾", "야구|캐치볼|baseball"),
        Rule("🏐", "배구|volleyball"),
        Rule("🎾", "테니스|스쿼시|tennis|squash"),
        Rule("🏸", "배드민턴|badminton"),
        Rule("🏓", "탁구|table tennis|ping.?pong"),
        Rule("⛳", "골프|\\bgolf"),
        Rule("🎳", "볼링|bowling"),
        Rule("🎱", "당구|billiard"),
        Rule("⛷️", "스키|\\bski(ing)?\\b"),
        Rule("🏂", "스노보드|스노우보드|snowboard"),
        Rule("⛸️", "스케이트|스케이팅|skating"),
        Rule("🏄", "서핑|surfing"),
        Rule("🚣", "로잉|카약|조정${END}|rowing|kayak"),
        Rule("🏇", "승마|horse"),
        Rule("🤺", "펜싱|fencing"),
        Rule("🤼", "레슬링|씨름|wrestling")
    )

    fun food(name: String): String? = pick(FOODS, name)

    fun sport(name: String): String? = pick(SPORTS, name)

    /**
     * 맞는 것 가운데 이름의 가장 뒤쪽에 있는 것을 고른다. "바나나우유"는 우유고 "김치찌개"는 찌개다.
     * 끝나는 자리가 같으면 긴 쪽이다 ("비빔밥"은 밥이 아니라 비빔밥).
     */
    private fun pick(rules: List<Rule>, name: String): String? {
        var best: Rule? = null
        var bestRange = IntRange(0, -1)
        for (rule in rules) {
            val range = rule.regex.findAll(name).lastOrNull()?.range ?: continue
            if (range.last > bestRange.last || (range.last == bestRange.last && range.first < bestRange.first)) {
                best = rule
                bestRange = range
            }
        }
        return best?.emoji?.ifEmpty { null }
    }

    /**
     * 여러 개를 한 그림으로 보여줄 때 쓸 것. 열량이 큰 것부터 찾는다.
     * 가장 큰 것의 절반도 안 되는 것으로는 대신하지 않는다. 모르는 요리에 커피가 붙었다고 커피를 올리면 틀린 그림이 된다.
     */
    fun of(items: List<AnalysisItem>, find: (String) -> String?): String? {
        val top = items.maxOfOrNull { it.kcal } ?: return null
        return items.sortedByDescending { it.kcal }
            .takeWhile { it.kcal * 2 >= top }
            .firstNotNullOfOrNull { find(it.name) }
    }
}
