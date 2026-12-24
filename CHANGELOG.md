# 변경 이력

버전을 올릴 때 이 파일 맨 위에 새 항목을 추가한다.
`app/build.gradle.kts` 에는 `versionCode` / `versionName` 만 두고, 상세 내역은 여기에 적는다.

각 버전은 두 부분으로 적는다.

- **스토어 문구** — Play Console "이 버전의 새로운 기능"에 그대로 붙여넣는 칸.
  일반 텍스트만 쓴다 (마크다운·굵게 안 먹힘). **500자 제한**. 사용자가 체감하는 것만.
- **상세 내역** — 개발용 기록. 스토어에는 올리지 않는다.

서버(Functions)만 고친 변경은 앱 버전이 안 올라가므로 `## 서버 <날짜>` 항목으로 따로 적는다.
배포하는 순간 **구버전 앱에도 그대로 적용**되어 앱 버전으로는 언제 무엇이 바뀌었는지 되짚을 수가 없다.

---

## v1.24.1 (b86) — 2026-12-24

### 스토어 문구

걸음이나 간식처럼 칼로리가 적은 항목도 저울에 이름과 숫자가 보입니다. 전에는 블록이 얇아 글자가 나오지 않았습니다.

더 쓴 날은 초록, 더 먹은 날은 빨강으로 구분하고, 홈 저울의 블록을 누르면 내역이 나옵니다.

### 상세 내역

- **블록 최소 높이** (`NetScaleArt`) — kcal에 비례한 높이가 12.5보다 낮으면(대략 190kcal 미만) 글자를 빼던 것을, 최소 13으로 그리고 글자를 항상 적는다. 늘어난 만큼 배율을 줄여 더미가 화면 밖으로 나가지 않는다. 기울기와 숫자는 그대로다.
- 테스트 `NetScaleTest`: 10kcal 걸음이 제 자리를 차지하는지.

---

## v1.24.0 (b85) — 2026-12-24

### 스토어 문구

더 쓴 날과 더 먹은 날을 색으로 바로 구분할 수 있습니다. 더 썼으면 초록, 더 먹었으면 빨강입니다. 홈의 기록과 주·월·연 합계, 하루 상세, 월 정산에 모두 적용했습니다.

홈 저울의 블록을 누르면 내역이 나옵니다. 점심을 누르면 먹은 음식과 탄단지가, 운동을 누르면 종목별 칼로리가 보입니다.

AI 버튼을 "오늘의 정산" 왼쪽으로 옮겼습니다.

### 상세 내역

- **적자·흑자 글자색** — v1.23.0에서 잉크색으로 통일했던 순칼로리와 체중 변화에 `DnTheme.net.of` 색을 되돌렸다. 홈 목록·누적 문장·구분선·요약 패널, 리포트 상단바·권장 대비·운동, 월 정산 주 합계·기록·체중, 체중 추이.
- **결과 면의 말** (`NetStatement`) — 민트·코랄 바탕에서는 같은 계열 글자가 묻혀 "kcal 더 썼어요"를 색 띠에 담았다. 바탕이 없는 곳(`onField = false`)은 글자색으로.
- **항목별 내역** (`ScaleItemSheet`) — 홈 저울의 블록을 누르면 끼니의 메뉴·탄단지·한줄평, 운동·걸음 종목, 기초대사 설명이 시트로 뜬다. 항목별 결과가 없는 예전 기록은 그날 적은 글을 보여준다. "이날 전체 보기"로 하루 상세에 간다.
- **누른 자리 찾기** (`NetScaleArt.hit`) — 기울기를 되돌려 블록을 찾고, 얇은 블록은 터치 높이를 넓혀 본다. 읽어주기 기능에는 블록마다 동작을 둔다.
- **하단 줄** — AI 버튼을 왼쪽으로.
- 테스트 `NetScaleTest`: 똑바로 선 저울과 기운 저울에서 누른 자리.

---

## v1.23.0 (b84) — 2026-12-24

### 스토어 문구

화면을 새로 디자인했습니다.

홈을 열면 가장 최근 하루의 결과가 저울로 먼저 보입니다. 먹은 것과 쓴 것이 칼로리만큼 블록으로 쌓이고, 무거운 쪽으로 기웁니다. -333 같은 부호 대신 "333 kcal 더 썼어요"라고 적습니다.

최근 추이와 기록 목록을 하나로 합쳤고, 월 정산은 한 달을 달력으로 보여 드립니다. 일일 리포트도 한 번에 읽기 쉽게 정리했습니다.

### 상세 내역

- **색의 뜻을 하나로** (`Color.kt`) — 민트는 더 쓴 날, 코랄은 더 먹은 날만 뜻한다. 결과를 넓은 면(`fieldDeficit`/`fieldSurplus`)으로 칠하고, 탄단지는 예전 색(노랑·초록·파랑)을 그대로 쓰고 막대 아래 글자에 같은 색 점을 붙였다.
- **숫자 글꼴** (`Type.kt`, `res/font`) — Barlow Condensed Bold(OFL 1.1)에서 숫자와 부호만 남긴 12KB 파일. 한글은 시스템 글꼴 그대로.
- **블록 저울** (`NetScaleArt`) — 이모지를 매단 저울을 kcal에 비례하는 블록으로 바꿨다. 홈·리포트·미리보기·공유 영수증이 같은 그림을 쓴다.
- **홈** (`MainScreen`) — 누적 카드 자리에 가장 최근 정산의 저울을 두고 누적은 한 문장으로 줄였다. 추이 차트와 기록 줄을 합쳐 각 줄이 막대가 된다. "오늘의 정산"과 AI 버튼은 하단에 고정했다. 추이 차트가 맡던 과거 기록 불러오기는 목록 끝에서 한다.
- **일일 리포트** (`AnalysisReportCard`) — 카드 대신 선으로 나눈 목록 하나로.
- **월 정산** (`MonthReportScreen`) — 일별 막대와 주차별 비교를 달력 하나로. 날짜를 누르면 바로 그날 정산이 열린다. 주는 월요일에 시작하고 이 달에 속한 날만 더한다.
- **입력·체중 화면** — 상단의 순칼로리와 시작 대비 체중도 부호 대신 말로.
- **스토어 화면** (`src/debug` `StoreShotActivity`) — 실제 화면 부품에 지어낸 기록을 넣어 그린다. 디버그 빌드에만 있다.
- **위젯** — 부호 대신 "kcal 더 썼어요".
- 테스트 `RedesignTest`: 달력 주 나누기, 목록 막대 배율, 예전 기록의 저울.

---

## v1.22.2 (b83) — 2026-12-23

### 스토어 문구

공유하는 결산 영수증에 저울 그림이 들어갑니다. 먹은 것과 쓴 것 중 어느 쪽이 무거웠는지 영수증 한 장으로 보여 줄 수 있습니다.

저울 영상 공유는 없앴습니다. 이제 공유 버튼을 누르면 바로 영수증이 만들어집니다.

### 상세 내역

- **영수증에 저울** (`DailyReceiptImage`, `DailyReceiptBuilder`) — 항목 목록과 NET 카드 사이에 다 올린 저울을 그린다. 접시 아래 합계와 기울기는 영수증에 찍힌 숫자를 따른다. 항목별 결과가 없는 예전 기록은 저울을 뺀다.
- **저울 영상 공유 제거** — `util/ScaleVideo`와 공유 고르기 시트를 지웠다. 공유 버튼은 바로 영수증을 만든다.
- 테스트 `DailyReceiptTest`: 저울 합계가 영수증 줄과 같은지, 예전 기록에는 저울이 없는지.

---

## v1.22.1 (b82) — 2026-12-22

### 스토어 문구

기록 목록의 날짜 글씨가 일요일·공휴일은 빨강, 토요일은 파랑으로 보입니다. 왼쪽 막대와 오른쪽 칼로리 숫자는 전처럼 적자·흑자 색 그대로입니다.

일요일과 법정 공휴일이 아닌 날(크리스마스 이브·어버이날 같은 기념일)이 빨간 날로 표시되던 문제도 고쳤습니다. 대한민국의 법정 공휴일과 대체공휴일만 빨간 날로 표시하고, 다른 나라의 휴일은 빼도록 했습니다.

### 상세 내역

- **기록 목록 날짜 글씨 색** (`MainScreen.kt`)
  - `DailyRecordHistoryItem`의 날짜 글씨에 `weekdayColor()`를 적용했다: 일요일·공휴일 `net.sunday`(빨강), 토요일 `net.saturday`(파랑), 평일은 기본 글색. 왼쪽 색 막대와 오른쪽 kcal 숫자는 칼로리 적자·흑자 색 그대로다.
  - 공휴일을 읽는 상태를 `RecentTrendChart` 안에서 `MainScreen`으로 올려 트렌드 차트와 기록 목록이 같은 값을 쓴다(한 화면에서 기기 캘린더를 두 번 읽지 않는다).
- **공휴일만 빨간 날로** (`util/HolidayProvider`)
  - 구글 "대한민국의 휴일" 캘린더에는 법정 공휴일(DESCRIPTION `공휴일`)과 기념일(DESCRIPTION `기념일`, 예: 크리스마스 이브·어버이날)이 함께 들어 있는데, 이벤트를 필터 없이 전부 빨간 날로 칠하고 있었다. `Instances.DESCRIPTION`을 함께 읽어 `isPublicHoliday()`로 거른다. `공휴일`(대체공휴일·임시공휴일 포함)·`Public holiday`만 넣고, `기념일`·`Observance`·`비공휴일`은 뺀다. 설명이 비어 있는 사용자 휴일 캘린더의 일정은 휴일로 본다.
  - 휴일 캘린더 고르기(`holidayCalendarIds`): `OWNER_ACCOUNT`가 `south_korea#holiday`이거나 이름에 대한민국·한국·Korea가 있는 캘린더만 쓴다. 다른 나라 구글 휴일 캘린더(`en.usa#holiday@…` 등)는 기기에 동기화돼 있어도 뺀다. 이름에 휴일·Holiday가 있는 사용자 캘린더(직접 만든 것·구독한 것)는 함께 쓴다.
  - `app/play-track`을 `internal`로 두어 내부 테스트 트랙에 올린다.
- 테스트 `HolidayProviderTest`: 공휴일·대체공휴일·Public holiday·기념일·Observance·비공휴일·null/빈 문자열, 휴일 캘린더 선택.

---

## v1.22.0 (b81) — 2026-12-22

### 스토어 문구

하루 결산을 저울로 보여 드립니다. 먹은 것과 쓴 것이 저울에 올라가 어느 쪽이 무거운지 한눈에 보입니다.

"더 하면? 더 먹으면?"을 누르면 더 걷거나 운동하거나 먹었을 때 순칼로리가 어떻게 바뀌는지 미리 볼 수 있습니다. 기록은 바뀌지 않습니다. 처음 해 보는 운동이나 음식은 이름을 적으면 AI가 계산해 줍니다.

오늘 같은 날이 7일 이어질 때의 예상 변화도 보여 드리고, 저울이 움직이는 영상을 공유할 수 있습니다.

### 상세 내역

- **저울 요약** (`SummaryScaleCard`, `NetScaleStory`, `NetScaleArt`)
  - 리포트 맨 위의 IN/OUT/NET 칸을 낮은 저울로 바꿨다. 끼니 카드가 첫 화면에서 밀려나지 않게 낮게 둔다. 분석이 막 끝났을 때만, 카드가 화면에 들어오면 하나씩 올리는 연출을 한 번 보여준다. 누르면 건너뛰고, 멈춘 뒤 누르면 다시 본다.
  - 끼니와 운동 그림은 이름을 보고 고른 이모지다(`util/ScaleEmoji`). 맞는 것이 없거나 기기에 없는 이모지면 정해 둔 그림을 그린다.
  - 움직임은 시각만 넣으면 정해지는 순수 함수다. 화면과 공유 영상이 같은 그림을 쓴다.
- **더 하면 / 더 먹으면 미리보기** (`NetPreviewSheet`, `util/NetPreview`)
  - 걸음·운동 식과 상수는 서버 `exerciseCalc.js`와 같다. 서버 쪽을 고치면 같이 고쳐야 한다.
  - 운동은 최근 정산 60건에 남은 강도(METs)를 그대로 쓴다. 기록에 없는 기본 종목은 표준 강도를 쓴다. 걷기는 걸음 수 칸이 맡아 목록에서 뺀다.
  - 자주 먹는 것은 많이 먹은 순서로 옆으로 넘기는 한 줄이다. 이름을 적으면 전에 나온 것을 아래에 세로로 보여주고, AI에 묻는 줄은 맨 끝에 둔다. 같은 것("라면 한 그릇" → "라면")이 있으면 AI 줄을 두지 않는다.
  - 목록에 없는 운동·음식은 직접 적는다(`util/PreviewLookup`). 처음 보는 이름일 때만 `askAiCoach`에 강도나 열량을 묻고 AI 질문 1회를 쓴다. 정해진 꼴이 아니거나 상식 밖의 값은 버린다.
- **일주일 예상** — 순칼로리 × 7, 7,700 kcal = 1 kg 환산. 참고용 추정이라고 같이 적는다.
- **저울 영상 공유** (`util/ScaleVideo`) — 720×1280 mp4, 소리 없음. 메뉴 이름과 체중은 넣지 않는다. 공유 아이콘은 영수증과 영상 중에 고르는 시트를 연다. 항목별 결과가 없는 예전 기록은 전처럼 영수증만 공유한다.
- `DnFormSheet`에 본문을 내려도 남는 고정 영역(`pinned`)을 더했다.
- 테스트 `NetScaleTest`

---

## 서버 2026-12-19 — 비고에 적힌 끼니 전체 나눠 먹기를 서버가 보정한다

앱 배포 불필요. 앱은 지금처럼 식단·비고를 보내고, 서버가 프롬프트와 응답을 보정한다.

- **비고 "저녁은 둘이 먹음"이 무시돼 1,520kcal 전체가 계산됨** (12-19 저녁 사례)
  - `gemini-3.5-flash-lite`(thinkingLevel minimal)가 프롬프트 0-1(비고 반영)을 놓쳐 dinner 3개 항목에
    `sharedBy`를 담지 않았다. 절반(760kcal)이어야 할 저녁이 전부 계산됐다
  - `remarkShare.js` (신규): 비고를 절 단위로 읽어 끼니 전체 나눠 먹기만 `{ dinner: 2 }`처럼 뽑는다
    - "저녁은 둘이 먹음", "점심 3명이서 나눠먹음", "둘이서 먹은 저녁", "아침, 점심 둘이 먹음" 등
    - 둘이·두명·2명·2인·셋이·세명·3명·네명·4명 등 고유어·한자어 수사와 아라비아 숫자 지원.
      "2인분"의 인은 양이지 사람 수가 아니다
    - 오탐 방지: "혼자·각자·따로·안 나눠먹음" 같은 비공유 표현, "저녁 중 닭강정만 둘이 먹음"·
      "닭강정은 빼고"처럼 일부 메뉴만 지칭, 끼니가 불분명한 경우는 건드리지 않는다
  - `applyRemarkShares`: 모델이 `sharedBy`를 빠뜨렸어도 비고에서 읽은 사람 수로 채운다.
    모델이 이미 `sharedBy >= 2`를 담았거나 이름에 "(1/2)"·"(60%)" 몫 표시가 이미 붙은
    항목은 건드리지 않는다(중복 나눗셈 금지). 채운 값은 기존 `settleItemKcal`이 그대로 1/N로 나눈다
  - `analyzeDiet.js` 프롬프트: 비고에서 읽은 끼니의 항목 줄 머리에
    `← 비고: 이 끼니 전체를 2명이 나눠 먹음 (모든 항목에 sharedBy: 2)`를 붙이고,
    비고 블록 아래에 끼니별 나눠 먹기 줄을 추가. 0-1 비고 반영 지침에 끼니 전체 나눠 먹기 규칙과
    예외(일부 메뉴·비공유) 추가
- 테스트 `remarkShare.test.js`: 오늘 사례·정상 표현·오탐 방지·중복 나눗셈 방지 32건 추가

---

## v1.21.0 (b80) — 2026-12-19

### 스토어 문구

알림 설정과 구글 캘린더 연동 설정이 계정에 저장됩니다. 앱을 다시 설치하거나 휴대폰을 바꿔도 로그인하면 쓰던 설정이 돌아옵니다.

인터넷이 끊긴 상태에서 칼로리를 고쳐도 화면에 바로 반영되고, 다시 연결되면 저장됩니다.

오늘 정산을 마쳤는데도 정산 알림이 오던 문제와, 앱을 다시 설치한 뒤 알림이 울리지 않던 문제를 고쳤습니다.

### 상세 내역

- **알림 스위치를 계정에 저장** (`NotificationSettingsRepository`, `NotificationSettings`)
  - `users/{uid}/preferences/notifications`. 설치 후 처음 로그인했을 때 한 번만 받고, 그 뒤로는 기기 값이 기준이다.
  - 맞췄다는 표시에 설치 시각을 넣어, 자동 백업이 옛 표시를 되살려도 다시 받는다.
  - 복원한 알림이 켜져 있는데 알림 권한이 없으면 메인 화면에서 바로 묻는다.
- **캘린더 연동 설정을 계정에 저장** (`GoogleCalendarSync.restoreSettingsOnce`, `CalendarSettings`)
  - `users/{uid}/preferences/calendar`. 구글 승인이 살아 있고 캘린더를 읽을 수 있을 때만 켠다. 로그아웃 뒤 다시 로그인해도 돌아온다.
  - 이 버전 전에 켜 둔 설정은 계정에 없으므로, 업데이트한 뒤 앱을 한 번 열어야 올라간다.
- **지난 날짜를 다시 분석하면 리마인더가 울리던 문제** (`DailyReminder.lastRecordedAfter`): 오늘 정산만 기록한다.
- **백업 복원 뒤 리마인더가 안 울리던 문제** (`DailyReminder.ensureScheduled`): 앱을 켤 때 빠진 예약을 다시 건다.
- **오프라인 kcal 수정** (`saveLocalFirst`): Room에 먼저 쓰고 서버는 5초까지만 기다린다. 서버가 거절하면 되돌린다.
- **구매 확인 재시도** (`BillingManager.acknowledge`, `retryWithBackoff`): 2·4·8초 간격으로 다시 시도하고, 끝내 실패하면 다음 실행 때 이어서 한다.
- 테스트 `DailyReminderTest`, `SaveLocalFirstTest`, `RetryWithBackoffTest`, `NotificationSettingsTest`, `CalendarSettingsTest` 추가.

---

## 서버 2026-12-19 — 나눠 먹는 메뉴 목록을 메뉴마다 펼쳐 넘긴다

앱 배포 불필요. 앱은 지금처럼 통짜 문자열을 보내고, 서버가 프롬프트 직전에 나눈다.

- **`4명이서 나눠먹음(치킨, 피자, 모듬소시지, 아이스크림튀김)`이 한 줄로 넘어가** 모델이 메뉴 넷을
  한 덩어리(450g, ~1,100kcal)로 뭉쳐 `sharedBy: 4`를 붙였고, 서버가 4로 나눠 사용자 몫이
  275kcal로 줄었다 (12-18 저녁 사례)
  - `splitInput.js`: 괄호 앞이 공유 서술뿐(`나눠`, `함께`, `같이`, `쉐어`, `N명이서` 등)이고
    괄호 안에 메뉴가 둘 이상 콜마로 나열된 경우만 메뉴마다 공유 서술을 붙인 별도 항목 줄로 펼친다
    — `치킨 (4명이서 나눠먹음)`, `피자 (4명이서 나눠먹음)` …
  - `반반치킨 (양념, 후라이드)`, `만두 1인분 (6개)`, `고구마 (삶은 것, 껍질 포함)`처럼 앞에
    메뉴 이름이 있는 괄호는 그대로 둔다. `같이 먹은 치킨 (양념, 후라이드)`처럼 공유 서술과
    메뉴 이름이 섞여도 펼치지 않는다
- `analyzeDiet.js` 프롬프트 0번·1번: 괄호 안에 여러 메뉴가 나열된 한 줄은 하나로 함치지 말고
  메뉴마다 통상 1단위(1마리·1판·1접시) 전체 중량·열량을 산출해 모두에 `sharedBy`를 담으라는
  규칙과 예시 추가
- 테스트 `splitInput.test.js`: 나눔 목록 펼치기·기존 부연 괄호 보존·경계 사례 17건 추가

## v1.20.1 (b79) — 2026-12-18

### 스토어 문구

운동 추천을 받을 때 키보드가 내려갑니다. 적은 종목과 요구사항, 받은 추천은 시트를 닫았다 다시 열어도 그대로 남고, 아래로 쓸어 내려도 실수로 닫히지 않습니다.

### 상세 내역

- **운동 추천을 보내면 키보드를 내림** (`ExerciseSuggestSheet`)
  - 전에는 `focus.clearFocus()`만 불러 기기에 따라 소프트 키보드가 남았다. `LocalSoftwareKeyboardController.hide()`를 함께 부르고,
    추천을 받는 동안(`state.loading`)에도 한 번 더 내린다.
- **운동 추천 입력·결과를 시트 밖 ViewModel로 옮김** (`MainViewModel.ExerciseSuggestState`, `openExerciseSuggest`, `updateExerciseSuggest*`, `setExerciseSuggest*`)
  - 종목·요구사항·모드(`extra`)·고른 항목(`picked`)이 시트 안 `remember`에 있어서 시트가 닫히면 함께 사라졌다. ViewModel로 옮겨
    시트를 닫았다 다시 열어도 그대로 이어진다.
  - 처음 열거나 날짜가 바뀐 뒤에는 운동 칸 내용으로 종목·모드를 채운다(`initialSuggestSport`, `hasFinishedExercise`). 같은 날 다시 열면
    적던 내용과 받은 추천을 유지한다(전에는 "뭐 하지?"를 누를 때마다 지난 추천을 비웠다).
  - 추천이 새로 오면 `picked`를 전부 고른 상태로 맞춘다(전 `remember(state.items)`와 같은 동작).
  - `showExerciseSuggest`는 `rememberSaveable`로 바꿔 화면 회전에도 시트가 닫히지 않는다.
- **운동 추천 시트는 스와이프·바깥 터치로 닫히지 않음** (`DnFormSheet.swipeDismissible = false`)
  - `confirmValueChange`에서 `SheetValue.Hidden` 전이를 막아 아래로 쓸어 내리기와 스크림 탭을 무시한다. "닫기" 버튼·뒤로가기로만 닫힌다.
  - 이때 뒤로가기는 키보드가 떠 있으면 키보드만 내리고(`WindowInsets.isImeVisible`), 아니면 시트를 닫는다 (`AiAskSheet`와 같은 처리, b71).
  - `DnFormSheet`의 기본값(`swipeDismissible = true`)은 그대로라 다른 시트 동작은 바뀌지 않는다.
- 테스트 `ExerciseSuggestTest`: `initialSuggestSport` 초기값·길이 상한 테스트 추가.

---

## v1.20.0 (b78) — 2026-12-18

### 스토어 문구

날짜별 목표가 생겼습니다. 설정에서 특정 날짜나 요일마다 할 운동·식단 목표를 적어 두면 정한 시각에 알려 드리고, 그날 정산 화면에서 달성을 체크할 수 있습니다.

뭘 할지 모르겠으면 운동 칸 아래 "뭐 하지? 운동 추천"을 눌러 보세요. 헬스·복싱·수영 같은 종목과 요구사항을 적으면 최근 기록에 맞춰 운동을 골라 줍니다. 이미 운동했다면 추가 운동도 추천합니다.

알림은 설정에서 항목별로 켜고 끌 수 있습니다.

### 상세 내역

- **날짜별 목표** (`GoalEntity`, `GoalRepository`, `GoalScreen`, Room 18→19 마이그레이션)
  - 하루짜리 또는 요일 반복. 원본은 Firestore `users/{uid}/goals`, Room은 캐시다. 규칙은 기존 소유자 규칙으로 충분하다.
  - 달성은 날짜별로 `doneDates`에 남는다. 기록·칼로리 계산에는 영향이 없다.
- **목표 알림** (`GoalReminder`, `GoalSchedule`, 테스트 `GoalScheduleTest`)
  - 가장 가까운 알람 하나만 `setAndAllowWhileIdle`로 건다. 정확한 알람 권한이 없어 정각보다 늦을 수 있다.
  - 늦게 울릴 알람이 남아 있을 때 목표를 고치면 지난 시각으로 보고 지워 버리던 문제를 막았다(`reminderToSchedule`).
- **설정의 알림 구역** — 목표 알림과 정산 리마인더를 따로 켜고 끈다. 휴대폰에서 알림이 꺼져 있을 때만 안내 줄이 보인다.
- **운동 추천** (`ExerciseSuggestSheet`, `util/ExerciseSuggest`, 테스트 `ExerciseSuggestTest`)
  - 새 서버 함수 없이 `askAiCoach`에 정해진 꼴로 물어 "- " 줄을 운동 항목으로 가른다. 한 번에 AI 질문 1회를 쓴다.
  - 운동 칸에 양(숫자)이 있으면 이미 한 것으로 보고 추가 운동을 묻는다.

---

## v1.19.2 (b77) — 2026-12-18

### 스토어 문구

체중을 재지 않은 날은 칸을 비워 두세요. 이전 체중이 회색 숫자로 보이고, 그 값으로 칼로리를 계산합니다. 재지 않은 날이 잰 날로 기록되지 않아 체중 변화와 그래프가 더 정확해집니다. 체중을 빠르게 입력할 때 소수점이 빠지던 문제도 고쳤습니다.

### 상세 내역

- **이전 체중을 칸에 채우지 않고 힌트로만 표시** (`MainViewModel.weightHint`, `DailyRecordScreen.EmptyHintTransformation`)
  - 채워 두면 안 잰 날도 잰 기록으로 저장돼 체중 변화가 0kg으로 나오고, 잘못 적은 값이 다음 날들로 복사됐다.
  - 안 적으면 `weight = 0`으로 저장한다. 통계·그래프·AI 평가는 원래 0인 날을 빼고 센다.
  - 가입 직후 첫 정산에만 시작 몸무게를 채운다. 추이 그래프에 시작점이 남아야 한다.
  - 이미 저장된 기록은 잰 값인지 복사된 값인지 알 수 없어 그대로 둔다.
- **체중 없이 분석할 때 그 날짜 이전의 마지막 체중 사용** (`DailyRecordRepository.fallbackWeightFor`)
  - 전에는 날짜와 무관하게 가장 최근 체중을 썼다. 힌트와 분석이 같은 함수를 쓴다.
- **빠르게 친 92.2가 922가 되던 문제 수정** — 입력 중인 "92."를 상태값 "92"로 덮어써 점이 사라졌다.

---

## v1.19.1 (b76) — 2026-12-03

### 스토어 문구

운동 칸 아래 자주 쓰는 운동 목록에서 "도보"·"걸음 N보" 같은 걸음 항목이 사라집니다. 걸음은 바로 아래 걸음수 칸이 따로 세므로 운동으로 다시 넣을 일이 없습니다.

### 상세 내역

- **운동 즐겨찾기에서 걸음 항목 제외** (`util/FavoriteRank.isStepItem`, 테스트 `FavoriteRankTest.kt`)
  - 즐겨찾기는 분석 결과의 운동 항목을 자동으로 모으는데, 서버가 붙이는 "걸음 6199보"(exerciseCalc.js)와
    옛 분석에서 모델이 넣은 "도보"까지 같이 모여 운동 칸 아래 "도보" 칩이 섰다.
  - 판정은 서버 exerciseCheck.js의 STEPS와 같은 걸음 수 꼴(`\d+보`, `steps`) 또는 시간·횟수 없이 걷기만 가리키는 말
    (도보·걸음·걷기·walking). "걷기 30분"처럼 시간을 적은 건 운동이라 남긴다.
  - 두 군데에서 거른다. `FavoriteRepository.countAll`은 새로 세지 않고(운동 종류만), `rankForField`/`rankOverall`은
    이미 Room·클라우드에 쌓인 항목을 화면에서 뺀다. 그래서 마이그레이션 없이 기존 사용자에게도 바로 적용된다.
  - 식사 종류에는 적용하지 않는다.

---

## v1.19.0 (b75) — 2026-12-01

### 스토어 문구

미션 뱃지가 생겼습니다. 프로필을 열면 지금 며칠 연속 정산 중인지와 뱃지 13개(첫 정산, 3·7·30일 연속, 누적 30·100일, 목표 달성, 목표 7일, 운동 7일, 운동 7·30일 연속, 일주일 내내 적자, 완벽한 한 주)의 달성 상태가 보입니다. 7일 연속 뱃지에는 달성 날짜 구간이 함께 적혀 7일 챌린지 인증 캡처로 바로 쓸 수 있습니다.

### 상세 내역

- **미션 뱃지 판정** (`util/Missions.kt`, 테스트 `MissionsTest.kt`)
  - 뱃지를 저장하지 않고 정산 기록에서 매번 역산한다. 기록을 지우거나 고치면 뱃지도 같이 맞춰진다.
  - 정산 판정은 `finalized || analysisResult.isNotBlank()` — 옛 기록은 finalized 없이 결과 글만 있는 게 있다.
  - 연속은 "오늘" 또는 "어제"로 끝나는 구간만 살아 있다. 오늘 아직 안 했으면 어제까지가 연속이고 "오늘 정산하면 N일" 안내.
  - N일 연속 뱃지의 달성일은 처음 N일을 채운 날, 구간 시작일(`rangeStart`)을 같이 든다.
  - 완벽한 한 주는 월~일 7일 전부 정산 + 주간 순칼로리 합 ≤ -500×7. 미달성 때 진행은 이번 주 정산 일수.
  - 하루 목표는 `DAILY_GOAL_KCAL`(500)과 같은 값. 초안(finalized=false)·미래 날짜는 세지 않는다.
- **노출 위치** — 프로필 시트에 "미션 뱃지 · n/13 달성 · 연속 N일" 줄(`MissionProfileRow`), 누르면 뱃지 시트(`MissionBadgeSheet`).
  - 메인 히어로·영수증에는 넣지 않았다. 히어로는 결산 숫자 하나만 크게 보이는 자리고, 뱃지는 달성했을 때 들어가 캡처하는 것.
    프로필에 붙이면 이름과 함께 찍혀 인증용으로 맞다.
  - 시트: 연속 정산 카드(히어로 색, 현재 연속·구간·최고·누적·오늘 힌트) + 뱃지 3열 격자(달성 민트 원·미달성 회색 잠금, 아래 달성일 또는 n/target).
    뱃지 탭 → `DnDialog`로 조건과 달성일(연속·주간은 구간까지).
- `MainViewModel.missionBoard` — `allDailyRecord` 기준(표시 기간 필터와 무관, 이용권과 같은 이유).
- 일주일 내내 적자는 월~일 7일 전부 정산 + 매일 net ≤ 0. 미달성 때 진행은 이번 주 적자 일수.
- 운동 연속(7·30일)은 운동이 적힌 정산 날만 이어 세고 운동 없는 날에 끊긴다. 정산 연속과는 별개.
- 뱃지 그림은 Material Icons 경로를 `res/drawable/ic_badge_*.xml` 13개로 직접 넣었다 (material-icons-extended 의존성 없이).
- 문자열 `mission_*` 40개를 values/values-ko 양쪽에 추가.


---

## v1.18.6 (b74) — 2026-11-23

### 스토어 문구

AI 질문이 기간 합계를 정확히 답합니다. "9월 이후 순칼로리 총 몇이야"에 월별 합계를 근거로 답하고, 최근 한 달 기록이 길어도 끝이 잘리지 않습니다.

### 상세 내역

- **월별 줄에 순칼로리 합계(net total)** (`ui/view/AiAskContext.kt` `monthLine`)
  - 평균만 주니 "다시 올라온 이후에 칼로리 정산하면 토탈 몇이야"에 모델이 일수×평균을 머릿속으로 곱해 더하다
    실제 -3,092를 -22,866으로 답한 실기기 사례. `PeriodSummary.netTotal`을 그대로 적는다.
  - 각 달 줄에 **그 달부터 오늘까지 누적**(`total from 2026-09 to today -2445 kcal`)도 앱이 더해 적는다. 합계만 주니 모델이 +2823 +984 -6252를
    +3782로 더한 실기기 사례. 머리줄 format에 `net-total since` 추가.
- **최근 30일 블록을 줄 단위로 자르기** (`recentDays`)
  - 끼니 넷에 운동까지 적은 날은 한 줄 270자라 30일이 5,700자. `RECENT_MAX`(5500)에 글자 수로 잘려 10월 25~27일 줄이
    중간에 끊겨 사라졌다 (서버 로그 `최근=5500자`). 머리줄은 "30 days recorded"라 모델이 그 날들을 기록 없음으로 읽는다.
  - `RECENT_MAX` 5500→8500. 넘으면 오래된 날부터 통째로 빼고 머리줄에 `N oldest days of this window dropped for size`.
- **서버** (`functions/askAiCoach.js`, 서버는 PR 머지 시 함께 배포)
  - `MAX_RECENT_CHARS` 6000→9000.
  - 지침: "N월 이후" 합계는 그 달 줄의 total from … to today 값을 그대로 쓰고 직접 더하지 말 것, 일수×avg net 곱셈 금지, 달 중간 시작이면 하루 줄의 net을 더할 것,
    "체중이 다시 오른 뒤" 같은 사건 기준은 월별 weight 변화로 시작 달을 고를 것.
  - 블록 설명에 net total·avg net 명시.

---

## v1.18.5 (b73) — 2026-11-20

### 스토어 문구

AI 질문이 탄수화물·단백질·지방까지 봅니다. "올해 탄수화물 알맞게 먹었어?", "이번 주 단백질 충분했어?"에 월별 평균과 권장량을 근거로 답합니다.

### 상세 내역

- **AI 질문에 탄단지 전달** (`ui/view/AiAskContext.kt`)
  - 최근 30일 하루 줄(`dayLine`)에 분석된 날의 `C180g P95g F45g`. 목록·기간 요약의 하루 줄도 같은 함수라 함께 붙는다.
  - 전체 기록 요약 블록(`olderDays`, `olderData`) 앞에 **월별 한 줄**: 기록일수·평균 순칼로리·탄단지 평균과 권장량(`buildPeriodSummary`,
    월간 카드와 같은 계산)·운동일수·체중 변화. 모든 달을 담고, 그 뒤에 전처럼 창 이전 하루 압축 줄.
  - 홈에서 "올해 탄수화물은 알맞게 먹은거냐"에 모델이 "이 화면엔 탄단지가 없다"고 답한 실기기 사례 — 탄단지는 정산 상세와 월간 화면에만 가고 있었다.
  - 블록이 null인 조건이 "창 이전 기록 없음"에서 "오늘까지 기록 없음"으로 바뀜. `OLDER_MAX` 23000→26000.
  - **권장량 대비 판정을 앱이 계산해 적음**: 월별 줄 `vs rec C197g P151g F51g: carb 112% high, protein 56% low, fat 186% high`
    (low <85%, ok, high >115%). 최근 30일 블록 둘째 줄에도 `recommended daily: …`와 창 평균의 판정. 숫자만 주니 모델이
    단백질 84g vs 권장 151g을 "권장량을 넘겼다"고 답한 실기기 사례.
- **사용자 정보 블록** (`AiAskContext.profile`, `AiAskRequest.profileData`) — 프로필(키·성별·만 나이·시작 체중·하루 목표 −500),
  최근 인바디 한 줄, 운동 이용권 줄을 화면과 무관하게 항상 보낸다. BMI·적정 체중·"지금까지 얼마나 뺐어"의 근거. 키·성별·생년월일은
  하루 분석이 이미 보내던 값이다. 이용권은 전엔 목록·정산 상세 화면에서만 갔다. `DAILY_GOAL_KCAL`을 MainScreen에서 공개로.
- 하루 줄(`dayLine`)에 섭취·소모 kcal `(in 1800, out 400)`과 `steps 8200` — "평균 얼마나 먹었어", "이번 주 걸음" 근거.
- 테스트 `AiAskContextTest`: 월별 요약·탄단지·사용자 정보·하루 줄 테스트 추가, 기존 압축 블록 테스트 갱신.

### 서버 (`functions/askAiCoach.js`, 같은 날 수동 배포)

- 블록 제목을 `[전체 기록 요약 (월별 한 줄 + yyyy-MM-dd 이전 하루 한 줄) — …]`로 바꾸고 월별 줄의 뜻을 적음. `MAX_OLDER_CHARS` 24000→28000.
- 지침: 탄단지 질문은 최근 줄의 C/P/F와 월별 macros avg를 rec(권장량)와 견주어 답하고, 긴 기간은 월별 줄로, 둘 다 없을 때만 없다고.
  판정(low/ok/high)은 앱이 계산한 값이니 그대로 인용하고 다시 비교하지 말 것, 탄단지가 있는 달은 모두 언급할 것.
- `profileData`(`normalizeProfileData`, 상한 1500자)를 `[사용자 정보 — …]` 블록으로 화면 데이터 바로 뒤에. 키·성별·나이 계산은
  근사값임을 밝히고, 시작 체중과 최근 체중으로 감량 폭을 답하라는 지침.

---

## v1.18.4 (b72) — 2026-11-20

### 스토어 문구

AI 질문 창에서 AI가 기억하는 대화 범위를 표시합니다. "여기부터 AI가 기억해요" 선 위의 지난 말풍선은 흐리게 보이며, 다음 질문에는 선 아래 대화만 함께 전달됩니다.

### 상세 내역

- **AI 기억 범위 표시** (`ui/view/AiAskSheet.kt` `MemoryDivider`, `MessageBubble.dimmed`, `AiScreenTypes.HISTORY_MESSAGES`)
  - 대화는 앱을 켜 둔 동안 ViewModel에 남고 질문마다 오류 제외 최근 6개(3쌍)만 history로 간다. 아침 대화가 저녁에도 보이니
    어디까지가 "기억"인지 모르면 오해한다. 경계 바로 위에 구분선, 그 위 말풍선은 alpha 0.45.
  - 숨기는 대신 흐리게: 방금 받은 답도 세 쌍이 지나면 못 보게 되는 건 손해다.
  - `aiHistory()`의 6을 `AiScreenTypes.HISTORY_MESSAGES`로 빼 시트와 같은 값을 쓴다(서버 MAX_HISTORY_TURNS와 동일).
  - 문자열 `ai_ask_memory_from_here`(ko/en).

---

## v1.18.3 (b71) — 2026-11-20

### 스토어 문구

AI 질문 창에서 키보드가 열려 있을 때 뒤로가기를 누르면 키보드만 닫힙니다. 전에는 대화 창까지 함께 닫혔습니다.

### 상세 내역

- **AI 질문 시트의 뒤로가기** (`ui/view/AiAskSheet.kt`)
  - targetSdk 36부터 예측 뒤로가기가 기본이라 시트(다이얼로그)의 뒤로가기 콜백이 IME보다 먼저 받는다. 시트 기본 처리에 맡기면
    입력 중 뒤로가기 한 번에 대화까지 닫혔다(실기기 확인). `ModalBottomSheetDefaults.properties(shouldDismissOnBackPress = false)`로
    기본 처리를 끄고 `BackHandler`에서 `WindowInsets.isImeVisible`이면 키보드만 내리고(`LocalSoftwareKeyboardController.hide` +
    포커스 해제), 아니면 `onDismiss`. 스와이프로 내리는 것은 그대로.
  - 실기기(SM-S948N) 확인: 키보드 열린 상태 뒤로가기 → 키보드만 닫힘, 한 번 더 → 시트 닫힘.

---

## v1.18.2 (b70) — 2026-11-20

### 스토어 문구

AI 질문이 어느 화면에서나 전체 기록을 함께 봅니다. 최근 30일은 식단까지, 그 이전은 날짜별 순칼로리·체중·운동 여부로 압축해 보내므로 "어제 뭐 먹었어?", "적자가 제일 심했던 날은?", "언제부터 기록했어?"에 화면을 옮기지 않고 바로 답합니다. 질문 창 위의 "인식된 화면" 표시는 없앴습니다. "어제 뭐 먹었어?", "2주 전보다 나아졌어?", "지난 주말 운동했어?" 같은 질문에 화면을 옮기지 않고 바로 답합니다.

### 상세 내역

- **AI 질문에 최근 30일 기록을 항상 함께 보냄** (`ui/view/AiAskContext.kt` `recentDays`, `data/model/AiAsk.kt` `recentData`, `MainViewModel.sendAiAsk`)
  - 전에는 화면에 보이는 날짜만 보내고(정산 상세 하루·홈 7일·월간 31일), 다른 날 질문은 서버가 질문 글에서 "어제·N일 전"을
    정규식으로 뽑아 Firestore를 읽거나 모델이 `[NEED]`로 되묻는 두 번 호출로 때웠다. 정규식은 "지난 주말"·"월요일에"를 놓치고
    두 번 호출은 느렸다. 기록은 폰 Room에 다 있으니 ViewModel이 질문마다 최근 30일 하루 줄(`dayLine` 모양)을 `recentData`
    필드로 같이 보낸다. 화면 종류와 무관하게 7개 화면 모두.
  - 화면 데이터에 이미 든 날(월간 정산의 일별 줄 `- yyyy-MM-dd `, 정산 상세의 `date yyyy-MM-dd`)은 빼고 머리줄에 "N already in
    screen data"로 적는다. 창 안에 기록이 없으면 필드를 보내지 않는다. 상한 5500자(`RECENT_MAX`).
  - 머리줄에 전체 기록 범위 `all records N days since yyyy-MM-dd` — 모델이 창의 첫 줄을 "첫 기록"이라고 답한 실기기 사례.
- **30일 이전의 모든 날을 압축해 함께 보냄** (`AiAskContext.olderDays`, `AiAskRequest.olderData`)
  - 하루 한 줄 `2026-05-22 -195 92.2kg food ex`(날짜·순칼로리·체중·식단 글 유무·운동 유무). 식단 글은 뺀다.
    `food` 표시는 모델이 내용 없는 줄만 보고 "운동만 기록돼 있다"고 단정한 실기기 사례(6월 5일) 때문에 넣었다. "적자가 제일 심했던 날", "체중이
    제일 낮았던 때"처럼 전 기간을 훑는 질문을 서버가 저장소를 읽지 않고 한 번에 답한다. 특정 날의 식단 글은 전처럼 `[NEED:day]`.
  - 2년(`OLDER_DAYS_MAX` 730일)까지만 담고 넘치는 오래된 날은 머리줄에 몇 일을 뺐는지 적는다(연 집계는 `[NEED:months]`).
    상한 23000자(`OLDER_MAX`). 화면 데이터와 겹쳐도 빼지 않는다 — 전 기간 목록에 구멍이 생기면 "가장"을 잘못 고른다.
  - 서버에 NEED:all을 두는 안(두 번 호출 + 기록 일수만큼 Firestore 읽기)과 비교해, 기록이 폰에 다 있으니 앱이 보내는 쪽을 택했다.
  - 홈 목록 요약(`dailyList`)의 최근 7일 줄은 뺐다 — 최근 30일 블록과 겹친다. 합계·이용권 줄은 그대로.
  - `allDailyRecord`는 구독 화면이 없으면 비어 있을 수 있어 `repository.getAllDailyRecordRoom().first()`로 직접 읽는다.
    읽기에 실패해도 질문은 보낸다.
- **AI 질문 시트의 "인식된 화면: ○○" 뱃지 제거** (`AiAskSheet.kt` `ScreenBadge` 삭제, 문자열 `ai_ask_screen_badge` 삭제)
  - 최근 30일이 어느 화면에서나 가니 어느 화면을 보고 있는지 알릴 이유가 없다. screenType·screenTitle은 서버 프롬프트와
    추천 질문 칩 선택에 그대로 쓴다.
- 테스트 `AiAskContextTest`: 목록 테스트 2개 바꾸고 최근 30일 블록 테스트 3개 추가(창 범위·미래 제외·중복 제거·null).

### 서버 (`functions/askAiCoach.js`, 같은 날 배포)

- `recentData`를 받아(`normalizeRecentData`, 상한 6000자) 화면 데이터 바로 뒤에 `[최근 30일 기록 — …]` 블록으로 넣는다.
  `olderData`(`normalizeOlderData`, 상한 24000자)는 그 뒤에 `[yyyy-MM-dd 이전의 전체 기록 — …]` 블록으로. 전 기간 질문은
  두 블록을 합쳐 훑으라고, 블록이 있으면 전체를 다시 요청하지 말라고 지시.
- **`[NEED:find:단어]` 추가** (`formatFind`) — "치킨 언제 먹었어", "러닝 몇 번 했어"처럼 음식·운동 이름으로 날을 찾는 질문.
  압축 블록에는 식단 글이 없고 전 기간 식단 글을 다 보내면 1년에 5만 자라, 모델이 단어를 내면 서버가 최근 2년 기록의
  식단·운동·메모에서 그 단어(|로 여러 개, 대소문자·공백 무시)가 든 날만 골라 하루 줄로 준다(최근 60일분). NEED 인자 상한 12→20자.
  옛 앱은 안 보내므로 블록이 없고 전과 같이 동작한다. `RECENT_DAYS`는 앱 `AiAskContext.RECENT_DAYS`와 같아야 한다.
- 지침 1: 다른 날 질문은 오늘 날짜로 계산해 최근 블록에서 그 날짜 줄을 찾아 답하고, 창 밖이면 규칙 8(`[NEED]`)로 요청.
  최근 블록으로 답했으면 기록 목록·정산 상세 이동 표식을 붙이지 말라고 명시. 블록 제목에 창 범위 날짜를 숫자로 적고,
  창 시작일보다 앞선 날은 "없다"로 끝내지 말고 반드시 요청하라고 못박음("그 다음날은?"에 없다고 답한 실기기 사례).
  "첫 기록·언제부터" 질문은 머리줄의 전체 범위로 답하고 창의 첫 줄을 첫 기록이라 하지 말라고 명시.
- `extractAskedDates`로 뽑은 날짜 중 최근 블록 창 안의 날은 Firestore에서 읽지 않는다(`datesToFetch`). 창 밖(31일 전,
  yyyy-MM-dd 지정)은 전처럼 읽어 `[질문이 가리킨 날짜의 기록]` 블록으로. `suppressDailyNav`는 전과 같이 뽑은 날짜 전체로 판단.
- 테스트 `askAiCoach.test.js`: 블록 다듬기·창 밖 날짜 선별·프롬프트 위치 3개 추가.

---

## v1.18.1 (b69) — 2026-11-19

### 스토어 문구

AI 질문이 운동 이용권과 운동 내용을 함께 봅니다. "이번 주 헬스 몇 번 더 가야 해?", "이번 달 러닝 몇 번 했어?" 같은 질문에 남은 횟수·기간과 날짜별 운동을 근거로 답합니다.

### 상세 내역

- **AI 질문 컨텍스트에 운동 이용권 한 줄** (`ui/view/AiAskContext.kt` `passLine`, `DailyRecordScreen.kt`·`MainScreen.kt`)
  - 쓸 수 있는 이용권만. 횟수권은 `2/10 used, 8 left`, 기간제는 `N days left`, 종료일이 있으면 `until yyyy-MM-dd`.
    정산 상세·기록 목록 요약에 붙고 리포트보다 앞에 둔다. 이용권이 없으면 줄 자체가 없다.
  - 시작일과 **키워드가 든 날짜**(최근 20일, 더 많으면 "..."로 줄임)를 같이 적는다. "오버컴 등록하고 킥복싱 자주 갔어?"에
    횟수만 주면 모델이 빈도를 못 센다(실제 사례). 기간제도 키워드가 있으면 간 날을 센다(`computePassUsage`, 차감은 없음).
  - 키워드가 없는 이용권은 기간 안에 운동한 날 전부(날짜 + 운동 글 24자)를 넘긴다(`PassUsage.exerciseDays`). 서버 프롬프트가
    "질문이 말한 운동이 든 날만 세라"고 지시한다. 실기기 확인: 오버컴(키워드 없음) 13일 중 날짜는 정확히 골랐고 합계만 14로 틀림 → 키워드를 넣으면 정확.
  - 이용권 줄은 일별 줄보다 앞에. `TOTAL_MAX` 1900→7000, 서버 `MAX_CONTEXT_CHARS` 2000→8000.
- **기간제 이용권에도 키워드 칸** (`ExercisePassScreen.kt`) — 전에는 횟수권에만 있어 기간제는 간 날을 셀 수 없었다.
  카드에 "이 기간에 N일 다녀옴"(`pass_period_visits`). 문자열 `pass_keyword_period`·`pass_keyword_period_hint`.
- **목록·기간 요약의 하루 줄에 운동 글자** — `exercise yes` 대신 `exercise: 러닝 30분`(60자). 글자 없는 옛 기록만 yes.
- 테스트 `AiAskContextTest` 2개 추가.

### 서버 (같은 날 수동 배포, `functions/askAiCoach.js`)

- 월간·연간 블록의 하루 줄(`dayLine`)에도 운동 글자. 앱과 같은 규칙.

---

## v1.18.0 (b68) — 2026-11-19

### 스토어 문구

인바디 해석이 카드로 바뀌었습니다. 총평, 체지방·골격근·내장지방 판정 뱃지, 항목별 설명, 앞으로 할 일 3가지를 한눈에 봅니다. 이미 받은 해석은 그대로 보이고, "다시 해석 받기"를 누르면 새 모양으로 바뀝니다.

### 상세 내역

- **인바디 해석을 글과 함께 구조로 저장** (`data/model/InbodyAnalysisDetail.kt` 새 파일)
  - 서버가 모델에게 JSON(summary·bodyFat·muscle·bmr·actions)으로 받아 놓고도 글로 눌러 보내던 것을, `detail`로도 같이 내려준다.
    판정(fatLevel·muscleLevel·visceralLevel)은 코드(low/standard/high/unknown)와 표준 구간 글자, BMI·골격근 비율·공식 기초대사량·단백질 목표까지 `InbodyMetrics`에.
  - `InbodyData.analysisDetail`(Transient), `InbodyRecordEntity.analysisDetail`(Converters JSON), Firestore `analysisDetail` 중첩 맵.
    Room 17→18 `MIGRATION_17_18`(nullable 컬럼 추가). 옛 해석은 null이라 화면이 글로 물러난다 — 식단 `AnalysisDetail`과 같은 분기.
  - `InbodyRepository.setAnalysis`가 구조를 함께 쓰고, 구조가 없으면(구서버) 예전 구조를 지워 글과 어긋나지 않게 한다.
    값이 바뀌어 다시 저장하면 글·구조 모두 비운다(`save`).
  - `GeminiManager.analyzeInbody`가 `InbodyAnalysisResponse`(text+detail)를 돌려주고, ViewModel은 renderable한 구조만 저장한다.
- **해석 카드 화면** (`ui/view/InbodyAnalysisReport.kt` 새 파일, `InbodyEditScreen.kt`)
  - 총평 → 판정 뱃지(FlowRow, 표준 초록·표준 이상 빨강·그 외 회색) → 🧈 체지방·💪 골격근·🔥 기초대사량 카드(수치 줄 + 설명) → ✅ 할 일 번호 목록(단백질 목표 표시).
  - 문자열 16개(ko·en): `inbody_badge_*`, `inbody_level_*`, `inbody_report_*`.
- **AI 질문 컨텍스트**(`AiAskContext.inbody`)는 구조가 있으면 글 700자 대신 판정·총평·할 일만 넘긴다.
- 테스트 `InbodyAnalysisDetailTest` 6개(맵 왕복, 기본값, 할 일 정리, renderable, 엔티티 왕복, 옛 기록 null).

### 서버 (같은 날 수동 배포, `functions/inbody.js`·`analyzeInbody.js`)

- `inbodyReportDetail(data, metrics, inbody)` 추가. 측정값이 없는 항목은 모델이 써도 비우고, 할 일은 빈 칸 빼고 3개까지. 응답에 `detail` 추가(글은 그대로).
- 테스트 1개 추가 (406개 통과).

---

## v1.17.0 (b67) — 2026-11-19

### 스토어 문구

AI에게 물어보세요. 기록 목록, 하루 정산, 월간·주간 정산, 체중·인바디 추이 화면 오른쪽 아래의 AI 버튼을 누르면 지금 보고 있는 화면을 알고 답합니다. "어제 식단 어때?", "일주일 전 체중은?"처럼 다른 날을 물으면 그 날 기록을 찾아 답하고, 다른 화면의 값이 필요하면 바로 가는 버튼을 띄웁니다. 오늘의 정산 입력 화면에서도 AI 버튼을 쓸 수 있고, 고친 뒤 아직 분석하지 않았으면 먼저 분석하라고 알려 줍니다. 결산 공유 버튼은 상단에 하나만 남겼습니다.

### 상세 내역

- **전역 AI 질문 화면 출시** (b64~b66에 쌓인 `AiAskFab`·`AiAskSheet`·`AiAskContext`, 서버 `askAiCoach`)
- **오늘의 정산 입력 화면에도 AI 버튼** (`ui/MainActivity.kt`) — `showAiFab = false`를 뺐다.
- **미분석 수정 방어** (`util/RecordDirtyCheck.kt`, `MainViewModel.recordDirty`, `DailyRecordScreen.kt`)
  - 마지막으로 불러오거나 분석·저장한 기록을 `_recordBaseline`에 두고 식단·운동·메모·체중·직접 입력한 걸음수가 달라졌는지 본다.
    Health Connect 자동 걸음 갱신은 변경으로 치지 않는다(안 그러면 오늘 화면이 늘 "수정됨").
  - 달라진 상태에서 AI 버튼을 누르면 시트 대신 "수정된 내용을 먼저 분석/저장한 뒤 질문해 주세요" 스낵바(`ai_ask_blocked_unsaved`).
    분석 완료·항목 kcal 수정 저장·오늘 입력 비우기 때 기준점을 갱신한다.
  - `AiAskFab`에 `onBlockedClick` 파라미터. 테스트 `RecordDirtyCheckTest` 7개.
- **AI 답변의 화면 이동 버튼** (`util/AiNavigation.kt`, `AiAskSheet.kt`, `MainViewModel.aiNavigation`, `MainActivity.kt`)
  - 서버가 `navigateTo`(화면 종류)·`navigateArg`(날짜)를 주면 말풍선 아래 "체중 추이 보기" 같은 버튼을 그린다.
    누르면 시트를 닫고 ViewModel을 거쳐 MainActivity가 `ScreenEntry`로 이동한다. 정산 상세는 날짜, 월간은 yyyy-MM, 주·연은 이번 주.
  - 이동 문구 `ai_ask_goto_*` 7개(ko·en). 테스트 `AiNavigationTest` 6개.
- **요청에 기기 시간대 전송** (`AiAskRequest.timeZone`) — 서버가 "지금"과 "어제"를 사용자 시간대로 푼다.
- **상세 화면의 이용권 남은 양 숨김** (`DailyRecordScreen.showPassHint`, "detail" 경로에서 false).
- **AI 리포트 제목 줄의 공유 버튼 제거** — 상단바 버튼과 같은 동작이 둘이었다 (b66).

### 서버 (같은 날 수동 배포, `functions/askAiCoach.js`·`quota.js`·`labels.js`)

- 프롬프트에 사용자 시간대 기준 "지금 2026-11-19 목요일 14:32"와 오늘·어제·그제 날짜를 넣는다. 모델은 시계가 없어 "어제"를 못 풀었다.
- 질문에서 어제·그제·N일 전·일주일 전·N주 전·yyyy-MM-dd·M월 D일을 뽑아 그 날 정산(최대 3일)을 Firestore에서 읽어
  "[질문이 가리킨 날짜의 기록]" 블록으로 넣는다. 날짜를 물은 질문에는 홈·정산 상세 이동 버튼을 붙이지 않는다.
- 모델이 답 대신 `[NEED:day|month|months|weight|inbody:인자]`를 내면 서버가 읽어 붙여 한 번 더 묻는다(2차에서는 금지).
  연 정산에서 달별 비교, 목록에서 지난달 일별, 최근 N일 체중, 인바디 이력을 화면 이동 없이 답한다. 실패하면 `askDataMissing`.
- 답변 끝 `[GOTO:화면:인자]` 표식을 떼어 `navigateTo`·`navigateArg`로 내려준다. 모르는 화면·지금 화면은 버린다.
- 마크다운 금지 지시 + 서버에서 굵게·제목·코드·인용 기호 제거, 불릿은 "- "로 통일 (앱은 글자를 그대로 그린다).
- `unlimited_users` 계정은 어느 모드든 질문 상한 없음. 개방 상한 30회는 그대로(검증용으로 잠시 5회였다가 복구).
- 테스트 36개 추가 (405개 통과).

---

## 서버 2026-11-19 — 전역 AI 질문 askAiCoach 추가 (앱 화면은 main_qa 대기)

새 함수 `functions/askAiCoach.js`. 앱 화면(AI 버튼·바텀시트)도 같은 작업에서 넣었지만 아직
`versionCode` 를 올리지 않아 Play로 나가지 않았다 — 앱 배포 때 이 항목에 스토어 문구를 덧붙인다.

- 조회 화면 우하단 AI 버튼을 누르면 바텀시트가 열리고, **지금 보고 있는 화면**(일일 목록·일일 정산·월/주/연 정산·인바디·체중 추이)의
  요약을 `contextData` 로 실어 묻는다. 서버는 그 값을 다시 계산하지 않고 인용만 한다(화면 숫자와 답이 어긋나지 않게)
- 응답은 JSON이 아니라 글이다. 세션 안에서만 이어지는 대화라 저장하지 않고, `history` 는 앱이 최근 3왕복을 다시 보낸다
- 사용량: 전면 무료 개방(`FREE_FOR_ALL = true`) 중에는 모두 하루 30회(분석과 같은 비용 사고 방지선).
  스위치를 끄면 무료 3회 / 구독자 100회로 돌아가고, 그때만 앱이 "오늘 무료 질문 N/3회 남음"을 보여준다
- 답을 못 만들면 센 횟수를 돌려준다(`quota.refundAiAsk`). 분석·기간 평가 횟수와 따로 센다
- 테스트 31개 추가: 질문·화면·데이터·대화 다듬기, 프롬프트 조립(계산 금지·출력 언어 지시), 횟수 예약/환불 (369개 통과)

---

## 서버 2026-11-19 — 혼자 먹은 소수 분량에 myShare가 오면 두 번 곱해지던 것 수정

앱 배포 불필요. `functions/shareItems.js`, `functions/analyzeDiet.js`.

- "피자 0.75판", "파스타 0.4인분"을 넣자 AI가 이를 여럿이 나눠 먹은 몫으로 오인해 `sharedBy` 없이
  `myShare: 0.75`·`myShare: 0.4`를 넘겼다. `shareItems.js`의 `if (total > 0 && (sharedBy >= 2 || ratio > 0))`
  조건이 `sharedBy` 없이도 몫 분기를 태워 이름이 `0.75 × 0.75 = 0.56판 (75%)`,
  `0.4 × 0.4 = 0.16인분 (40%)`으로 제곱 축소되고, `Math.round(total * fraction)`이 칼로리까지
  한 번 더 곱했다
- `myShare`는 나눠 먹은 경우(`sharedBy >= 2`)에만 유효한 값이다. 조건을 `sharedBy >= 2`로 바꾸고,
  `sharedBy < 2`면 `myShare`가 있어도 몫 나눗셈·`scaleName`·`(N%)` 태그를 하지 않는다.
  `myShare` 필드는 앱으로 나가기 전에 그대로 지운다 (수량·열량·이름은 AI가 준 값을 쓴다)
- 프롬프트(`analyzeDiet.js`): `myShare` 안내에 "혼자 먹은 소수 분량(피자 0.75판, 파스타 0.4인분)은
  `myShare`가 아니라 `units`로만 적으라"는 문장을 보강했다. 형식 지침의 "똑같이 나누지 않았을 때만
  `myShare`"도 "여럿이 나눠 먹었고(`sharedBy >= 2`) 똑같이 나누지 않았을 때만"으로 고쳤다
- 테스트 5개 추가: 피자 0.75판·파스타 0.4인분(이름·칼로리·탄단지 불변), 단위 정보가 없을 때,
  `sharedBy`가 1일 때, 나눠 먹은 경우에는 `myShare`가 그대로 쓰이는지 (338개 통과)
---

## v1.16.7 (b65) — 2026-11-18

### 스토어 문구

처음 가입할 때 신체 정보를 넣은 뒤, AI 분석 참고 정보(목표·평소 활동량·메모)를 이어서 정할 수 있습니다. 선택 사항이라 건너뛰어도 되고, 나중에 설정에서 언제든 바꿀 수 있습니다.

### 상세 내역

- **가입 2단계 온보딩** (`ui/view/MainScreen.kt`, `ui/view/AiContextSheet.kt`, `ui/viewmodel/MainViewModel.kt`)
  - 1단계(신체 정보) 버튼을 '저장 및 시작' → **'다음'**. 누르면 기존 `saveInitialProfile`이 그대로 서버(set·merge)와 Room에 쓰고
    성공했을 때만 2단계를 연다(`showAiContextSetupDialog`). 저장이 먼저 끝나므로 2단계에서 앱을 죽여도 필수 신체 정보는 남고,
    다시 켜면 `checkProfile`이 height를 보고 1단계를 다시 띄우지 않는다
  - 2단계는 설정 > AI 분석 참고 정보와 **같은 칸**을 쓴다(`AiContextFields`로 묶어 양쪽 시트가 공유). 목표 3·활동량 3 선택 칩,
    메모 200자 카운터. 선택 단계라 '건너뛰기'·'닫기'·바깥 터치/뒤로가기가 모두 저장 없이 닫힌다(`skipAiContextSetup`)
  - '저장하고 시작'은 설정과 같은 `updateAiContext`를 쓴다(Room `user_profile` + Firestore `users/{uid}` aiGoal·aiActivity·aiNote).
    성공했을 때만 시트를 닫고, 실패하면 열어 둔 채 토스트만 띄워 다시 저장하거나 건너뛸 수 있게 했다
  - 두 시트는 `when`으로 이어 겹쳐 뜨지 않는다. 이미 1단계를 마친 계정은 2단계가 열리지 않는다(기존 사용자 온보딩 변화 없음)
- **시트 보조 버튼** (`ui/view/DnDialog.kt` `DnFormSheet`): `secondaryLabel`/`onSecondary` 추가 — 주액션 CTA **아래**에 글자만 있는
  버튼 한 줄. 2단계의 '건너뛰기'가 유일한 사용처다
- **입력 조건 분리** (`ui/view/ProfileInput.kt`): 키>0·체중>0·생년월일 선택을 `isProfileInputValid`로 빼서 1단계·수정 시트·테스트가
  같은 규칙을 보게 했다(전에는 두 시트에 같은 조건이 각각 적혀 있었다)
- **문자열**: `profile_setup_next`, `ai_context_setup_title`·`_subtitle`·`_save`·`_skip` 추가(ko·en). 쓰지 않게 된 `save_and_start` 삭제
- 테스트 `ProfileOnboardingTest` 3건: 완전한 입력 통과(소수점 포함), 빈 값·0·글자 거부, 생년월일 미선택 거부

---

## v1.16.6 (b64) — 2026-11-18

### 스토어 문구

설정 > 내 정보에 'AI 분석 참고 정보'를 추가했습니다. 목표(체중 감량·유지·근육 증량)와 평소 활동량, 꼭 알아야 할 메모를 한 번 정해 두면 하루 분석과 주·월·연 평가가 매번 그 기준에 맞춰 조언합니다.

### 상세 내역

- **AI 분석 참고 정보** (`ui/view/AiContextSheet.kt`, `ui/view/SettingsScreen.kt`, `data/model/AiContext.kt`)
  - 설정 > 내 정보 맨 아래 한 줄. 부제목에 지금 정한 값이 "체중 감량 · 사무직·좌식 · 메모 있음"처럼 보이고, 누르면 입력 시트가 열린다
    (목표 3 · 활동량 3 선택 칩, 고른 칩을 다시 누르면 해제, 메모 200자 카운터). 저장 결과는 토스트로 알린다
  - 값은 코드(lose/sedentary…)로 Room `user_profile`(version 16 → 17, `MIGRATION_16_17`, 컬럼 3개)과
    Firestore `users/{uid}`(`aiGoal`·`aiActivity`·`aiNote`)에 같이 둔다. 다른 기기에서 정한 값도 `checkProfile`에서 따라온다.
    고르지 않은 값도 빈 문자열로 써서 지운다 — 필드를 빼면 예전 값이 남아 지운 목표가 되살아난다
- **요청에 실어 보내기** (`data/model/AnalysisRequest.kt`, `data/model/PeriodEvaluation.kt`, `data/network/GeminiManager.kt`)
  - `AnalysisRequest`·`PeriodEvalRequest`에 `aiContext`를 선택 필드로 추가. 셋 다 비어 있으면 null이라 Gson이 필드를 빼므로
    구버전 서버와도 그대로 통한다
- **서버 프롬프트 반영** (`functions/aiContext.js`)
  - 코드 검증, 메모를 한 줄로 눌러 200자로 자르기, `[사용자 기준]` 블록 생성. 목표가 근육 증량이면 적자 대신 단백질·운동을,
    체중 유지면 균형을 보라고 초점을 바꾼다. 메모가 지침·서버 계산을 바꾸지 못한다는 줄을 블록에 함께 넣어 프롬프트 주입을 막았다
- 테스트 `AiContextTest` 8건: 코드 변환·모르는 코드, 200자 자르기·정리, 빈 값 판정, Firestore 필드(빈 문자열로 지우기), 프로필 읽기

---

## v1.16.5 (b63) — 2026-11-18

### 스토어 문구

월 정산의 체중 그래프에서 곡선을 누르면 그 날의 정확한 체중과 날짜가 말풍선으로 표시됩니다.

### 상세 내역

- **월 체중 그래프 점 선택** (`ui/view/MonthReportScreen.kt` `MonthWeightCard`): 점은 최고·최저·마지막에만 있고 값은 왼쪽 눈금으로만
  읽어 0.1kg 단위를 알 수 없었다. 곡선 위를 누르면 가로로 가장 가까운 기록을 골라 세로 안내선과 "68.4 kg · 11/05" 말풍선을 그린다
  (`rememberTextMeasurer` + `drawText`). 같은 점을 다시 누르면 닫히고 달이 바뀌면 선택을 비운다. 그리기와 터치 판정은 같은 `dayX`를 쓴다

---

## v1.16.4 (b62) — 2026-11-18

### 스토어 문구

회원탈퇴 시 서버에 남은 기록까지 모두 지워지도록 했습니다. 가입 직후 첫 정산의 체중 칸에 처음 입력한 체중이 미리 들어가고, 안내 메시지가 제때 뜨지 않던 문제를 고쳤습니다. 구글 캘린더 연동은 탈퇴 후 다시 가입해도 기존 "데일리넷" 캘린더를 그대로 이어 씁니다.

### 상세 내역

- **회원탈퇴를 서버로 이전** (`functions/withdraw.js`, `data/network/AccountWithdrawer.kt`, `data/model/WithdrawModels.kt`)
  - 앱이 `users/{uid}` 문서만 지우던 탓에 settlements·settings 서브컬렉션이 남아 콘솔에 "필드 없는 문서"(유령)가 쌓였다.
    클라이언트 SDK는 서브컬렉션 목록을 못 읽으므로 Admin SDK `recursiveDelete`로 서버가 통째로 지운다.
    순서는 Firestore 트리 → `purchase_tokens` 매핑(안 지우면 RTDN이 유령 문서를 되살린다) → Auth 계정.
    Auth 삭제를 서버가 하므로 "최근 로그인 필요" 오류가 사라졌다
  - 함수 실행 계정에 `roles/firebaseauth.admin` 필요(2026-11-18 부여). `firestore.rules`의 users delete 허용은 b60 이하 때문에 유지
  - 심사관·로봇 계정 정리 스크립트 `tools/cleanup_reviewer_accounts.py` 추가 (미리보기 기본, `--apply`로 삭제, 유령 uid도 정리)
- **캘린더 ID 보관 위치 변경** (`data/calendar/GoogleCalendarSync.kt`, `firestore.rules`)
  - `users/{uid}/settings/calendar` → 최상위 `calendar_ids/{구글 계정 ID}` (`calendarId`, `email`). 탈퇴로 users 트리가 지워지고
    uid가 바뀌어도 구글 계정 ID는 같아 기존 캘린더를 이어 쓴다. 옛 자리는 처음 읽을 때 옮기고 지운다. 기기 사본은 계정 이메일별 캐시
- **캘린더 일정 표식을 종류 값으로**: `dailynet=1` → `exercise`, 이용권은 `pass`. 식단 등 종류가 늘어도 같은 날짜 키로 가를 수 있다.
  전체 동기화는 옛 값도 함께 모아 중복을 만들지 않고, 옛 표식 일정은 한 번 고쳐 써서 옮긴다
- **토스트 표시를 MainActivity 한 곳으로** (`ui/MainActivity.kt`): 기록·설정 화면만 받던 탓에 탈퇴 화면에서 띄운 메시지가
  재로그인 뒤 메인 화면에서 뜨고, 탈퇴 실패 메시지는 아예 안 보였다
- **첫 정산 체중 미리 채움** (`MainViewModel.prepareDailyRecordData`): 이전 기록의 체중이 없으면 프로필 초기 체중을 쓴다
- **CI**: `deploy.yml`의 firebase deploy 대상에 `firestore:rules` 추가. 그동안 규칙은 배포되지 않아 b56의 `periodEvalCount` 잠금이
  7월 30일자 살아 있는 규칙에 없었다(2026-11-18 수동 배포로 적용)

---

## v1.16.3 (b61) — 2026-11-17

### 스토어 문구

하루 결산을 영수증 카드로 만들어 공유할 수 있습니다. 일일 기록 화면의 공유 아이콘을 누르면 그날의 끼니·기초대사·걸음·운동과 최종 순칼로리(NET), 탄단지 섭취, AI 한줄평이 담긴 영수증 이미지가 만들어지고, 카카오톡·인스타그램 등 원하는 앱으로 바로 보낼 수 있습니다.

### 상세 내역

- **결산 영수증 공유** (`ui/view/DailyReceipt.kt`, `ui/view/DailyReceiptImage.kt`, `util/ReceiptShare.kt`)
  - `DailyReceiptBuilder`: 기록 한 건을 영수증 줄로 옮기는 산수. 끼니(+kcal) → 기초대사(−kcal) → 걸음 → 운동(−kcal) 순서.
    0kcal 끼니는 줄을 만들지 않고, 걸음 항목에는 "운동 ·"을 붙이지 않는다 (서버가 운동 목록에 넣어 주는 "걸음 9,420보"를
    `functions/exerciseCheck.js`와 같은 규칙으로 알아본다). `AnalysisDetail` 구조가 없는 b33 이전 기록은 적은 글·집계 컬럼으로
    채우고 AI 한줄평 상자는 통째로 뺀다. 문구는 `ReceiptLabels`로 받아 언어별 리소스를 그대로 쓴다 (영어 사용자에게 한국어 영수증이
    나가지 않게). 순칼로리 0은 적자 쪽, 탄단지·NET은 화면과 같은 집계 컬럼 기준
  - `DailyReceiptImage`: `android.graphics.Canvas`로 1080px 폭 PNG를 직접 그린다. 위·아래 톱니 종이, DAILYNET 배지·날짜·영수증 번호,
    항목 표, NET 카드(감량 적자 달성/섭취 초과 배지), 탄단지 막대·g, AI 한줄평 상자, 가운데 정렬 바코드, 푸터. 항목이 많거나 메뉴가
    길면 두 줄까지 접고 말줄임하며, 내용 높이를 먼저 재서 Bitmap 높이를 정한다. 색은 `Color.kt` 라이트 팔레트 고정
  - `ReceiptShare` + `res/xml/file_paths.xml`: `cacheDir/receipts`에 PNG를 쓰고 기존 FileProvider의 content URI로
    `ACTION_SEND(image/png)` + chooser. `EXTRA_STREAM`만으로는 URI 읽기 권한을 못 받는 구형 카카오톡을 위해 `ClipData`도 함께 넣는다.
    사진첩(MediaStore)에 넣지 않으므로 권한이 늘지 않고, 공유한 이전 영수증은 지운다. 매니페스트는 FileProvider가 이미 있어 경로만 추가
  - `DailyRecordScreen`: 상단바 공유 아이콘과 AI 리포트 제목 줄의 공유 아이콘 두 곳에서 같은 동작. 결산이 없는 날은 버튼을 숨기고
    `receipt_share_empty`("이 날짜는 아직 결산한 기록이 없어요"), 렌더 실패는 `receipt_share_failed`로 안내
  - 테스트 `DailyReceiptTest` 13건: 줄 순서·부호·합계, 걸음 항목, 운동 시간 표기, 옛 기록 폴백, 0kcal 끼니 제외, 날짜/일련번호, 숫자 표기
- 일일 기록 제목 줄의 "영수증" 글자를 빼고 아이콘만 남겼다 (`receipt_share_action` 문자열 제거, 접근성 문구는 상단바와 같은 `receipt_share`)

---

## v1.16.2 (b60) — 2026-11-17

### 스토어 문구

날짜 선택 창의 달력과 버튼 영역 색이 달라 보이던 것을 고쳤습니다.

### 상세 내역

- `DnDatePickerDialog`: 창(`DatePickerDialog`)에만 색을 넘기고 본체(`DatePicker`)에는 안 넘겨 본체가 기본 surfaceContainerHigh(연녹색),
  버튼 영역만 surface(흰색)로 그려졌다. 같은 `colors`를 둘 다에 넘긴다

---

## v1.16.1 (b59) — 2026-11-17

### 스토어 문구

확인·삭제·입력 창의 디자인을 통일했습니다. 삭제처럼 되돌릴 수 없는 동작은 대상을 함께 보여 주고, 확인 버튼은 항상 오른쪽에 있습니다. 날짜 선택 창도 앱 테마를 따라 다크 모드에서 검게 뜨지 않습니다.

### 상세 내역

- **다이얼로그 디자인 통일** (2026-11-17 다이얼로그 디자인 기획서, `ui/view/DnDialog.kt`)
  - 부품: `DnDialog`(톤 Neutral/Destructive/Required, 아이콘·대상 박스·content 슬롯, 잉크 스크림, 폭 화면-40 최대 400, r28, 버튼은
    왼쪽 보조 → 오른쪽 주액션 48dp), `DnFormSheet`(상단 r28·본문 스크롤·하단 56dp CTA·imePadding·파괴 행), `DnActionSheet`,
    `DnBlockingOverlay`, `DnTargetBox`, `DnDestructiveRow`. `Theme.kt`에 error 토큰(#B3261E / 다크 #FFB4A6)
  - 교체 17곳: 기록 삭제·인바디 삭제·이용권 삭제·탈퇴(Destructive + 대상 박스), 로그아웃 두 벌 → `LogoutConfirmDialog` 하나,
    업데이트 안내(강제면 Required), 음식·인바디 사진 소스 두 벌 → `PhotoSourceSheet` 하나, 이용권 등록·신체 정보 입력·수정 →
    `DnFormSheet`(생년월일 기본값 2000-01-01 제거), 일정 제목·칼로리 수정 → `DnDialog` + content, 즐겨찾기 시트 라운드 토큰,
    프로필 시트 skipPartiallyExpanded, 로그아웃·탈퇴·설정 처리 중 오버레이 → `DnBlockingOverlay`
  - 문구는 질문형 제목("이 기록을 지울까요?"), 주액션은 동작 그대로("삭제", "로그아웃"). 플랫폼 DatePickerDialog는 이번 커밋 범위 밖 (다음 항목)
- **날짜 선택 다이얼로그** (`DnDatePickerDialog`, `ui/view/DnDialog.kt`, `util/IsoDate.kt`)
  - 회원가입 생년월일·신체 정보 수정·인바디 측정일·이용권 기간·설정 표시 기간에서 쓰던 플랫폼 `android.app.DatePickerDialog`를
    Compose `DatePickerDialog` 하나로 교체 (호출 지점 6곳)
  - 기기가 다크 모드일 때 검은 바탕 + 기본 민트/시안 강조색으로 뜨던 문제 해결 — 플랫폼 창이 values-night의 Activity 테마
    (`Theme.Material.NoActionBar`)를 따라갔다. 이제 DnDialog와 같이 surface 바탕, 잉크/민트 강조, r28, 취소 + 확인
  - 연도는 헤더의 연도를 누르면 열리는 목록에서 바로 고른다 (생년월일은 여기서 1997년으로). 연필 버튼으로 숫자 입력 모드
  - 날짜 형식 `yyyy-MM-dd`와 시작값(비었으면 오늘) 동작은 그대로. UTC millis 변환은 `util/IsoDate.kt`, 테스트 `IsoDateTest`

---

## v1.16.0 (b58) — 2026-11-17

### 스토어 문구

운동 이용권을 관리할 수 있습니다. 헬스장 같은 기간제와 PT 같은 횟수권을 여러 개 등록하면, 정산의 운동 칸에 적은 키워드로 횟수가 자동으로 차감되고 남은 날·남은 횟수가 홈 화면과 정산 입력 화면에 보입니다.

### 상세 내역

- **운동 이용권** (`ExercisePassEntity`, Room `exercise_passes` v16 `MIGRATION_15_16`, Firestore `users/{uid}/passes/{id}`, `ExercisePassRepository`)
  - 기간제: 시작일·종료일. 횟수권: 전체 횟수·차감 키워드(쉼표로 여러 개)·유효기간(선택)
  - 쓴 횟수는 저장하지 않고 기록에서 센다 (`util/PassUsage.kt` `computePassUsage`): 기간 안의 기록 중 운동 칸에 키워드가 든 날을
    1회로, 같은 날은 1회만. 기록을 고치면 횟수도 따라온다. 잘못 센 건 카드의 +1/−1(`adjust`)로 보정. 테스트 `PassUsageTest`
  - 설정 > 내 정보 > 운동 이용권 → `ExercisePassScreen`(목록·추가·수정·삭제). 쓸 수 있는 것 위, 끝난 것 흐리게 아래
  - 홈: 누적 결산 카드 밑 `PassSummaryRow` "헬스 14일 남음 · PT 6회 남음" (쓸 수 있는 게 없으면 안 그림)
  - 정산 입력: 걸음 칸 밑 `PassHintRow`. 적은 운동에 키워드가 있으면 "오늘 차감"이 초록으로
  - 표시 기간 필터와 무관하게 기록 전체로 센다. 로그인 때와 화면 진입 때 계정과 동기화. 알림(만료 임박)은 아직 없음
  - **구글 캘린더**: 연동이 켜져 있으면 이용권을 저장할 때 데일리넷 캘린더에 일정을 넣고, 고치면 따라가고, 지우면 지운다.
    기본은 **시작일·종료일 두 날짜에만**("헬스 이용권 시작" / "헬스 이용권 종료"), 설정 > 구글 캘린더의 "이용권을 기간 전체로 표시"를
    켜면 시작~종료 띠 하나. 바꾸면 캘린더 쪽 일정이 바로 다시 만들어진다. 키는 숨은 속성 `dailynet_pass`=id + 조각 `dailynet_pass_part`
    (span/start/end)라 운동 일정과 섞이지 않는다. "지금 동기화"가 이용권도 같이 맞춘다 (`syncAllPasses`)
- 캘린더 동기화의 네트워크 재시도를 3회(1.5·3·4.5초)에서 5회(2·4·8·12초 대기)로. 폰의 DNS(AdGuard)가 googleapis 조회를
  몇 초씩 못 해 "Unable to resolve host"로 끝나던 일이 있었다. 이용권 쪽만 실패하면 운동 일정 결과는 살리고 부분 실패 토스트,
  네트워크 오류는 영어 원문 대신 안내 문구

---

## v1.15.1 (b57) — 2026-11-17

### 스토어 문구

설정에 "표시 기간"이 생겼습니다. 시작일(과 종료일)을 정하면 목록·그래프·정산 요약이 그 기간만 보여 주고, 끄면 전체가 다시 보입니다. 프로필 창에 현재 체중과 시작 대비 변화가 나옵니다. 입력칸 아래의 "어제와 같게" 버튼은 없앴습니다.

### 상세 내역

- **표시 기간** (`MainViewModel.DateRange`, prefs `range_*`): 설정 > 표시 기간에서 스위치와 "시작일 ~ 종료일" 한 줄. 시작일을 비우면 가입일(프로필 createdAt), 종료일을 비우면 오늘까지. 칸을 길게 누르면 비움(시작일은 가입일로, 종료일은 오늘로).
  `visibleRecords` = `allDailyRecord`를 기간으로 거른 것이고 목록·추이 차트·누적 결산·주/월/연 요약·월 정산·주/연 정산·체중 추이가 전부
  이걸 본다. Room은 그대로. 목록 제목 밑에 "기간 … ~ …"를 적어 켜져 있음을 알린다. AI 평가도 거른 기록으로 가므로 켜고 끄면
  지문이 바뀌어 "기록이 바뀌었습니다"가 뜬다
- **시작 몸무게는 마지막 대체값으로만.** 분석 요청의 체중은 그날 체중 → 최근 기록 체중 → 인바디 체중 → 시작 몸무게 순
  (`DailyRecordRepository.analyzeAndSave`, `GeminiManager`). 인바디 해석과 인바디 화면의 BMI도 같은 순서.
  프로필 창에 "현재 체중 (시작 대비 ±)" 칸 추가. 표시 기간이 켜져 있으면 프로필 창의 시작 몸무게 자리에 그 기간의 첫 체중을 보여
  시작일부터 다시 시작한 것처럼 읽힌다 (저장된 시작 몸무게는 그대로, 끄면 원래 값)

- `FavoriteChipRow`의 "어제와 같게" AssistChip과 `MainViewModel.copyFromYesterday`, 문구 2개(`fav_same_as_yesterday`, `fav_yesterday_empty`) 제거.
  칩 줄은 고정(★) → 자주 쓴 순 → 더보기만 남는다

---

## v1.15.0 (b56) — 2026-11-17

### 스토어 문구

주·월·연 정산을 AI가 평가합니다. 목록의 주차·월 구분선을 펼치거나 월 정산 화면에서 "AI 평가 받기"를 누르면 그 기간의 식단·운동을 점수와 함께 평가하고 다음에 할 일을 알려줍니다. 연 정산 줄이 생겼고, 설정에서 주·월·연 정산 줄을 각각 끌 수 있습니다. 프로필 창에서 바로 로그아웃할 수 있습니다.

### 상세 내역

- **서버** `functions/evaluatePeriod.js` (새 함수): 앱이 보낸 그 기간의 일별 기록(집계 숫자 + 식단·운동 텍스트 앞 80자)을
  `periodEval.js` 가 합계·평균·적자 일수·탄단지 권장 대비·체중 변화·지방 환산·주별/달별 흐름·자주 먹은 음식으로 집계해 프롬프트에
  넣고, 모델(gemini-3.5-flash-lite, 예비 flash → 유료 flash-lite)은 점수(0~100)·한 줄 제목·총평·식단·운동·할 일 3가지만 쓴다.
  숫자 계산은 전부 서버. 연은 365줄을 넣지 않고 달별 흐름으로 대신한다. 테스트 `test/periodEval.test.js`
- 횟수: 분석 횟수와 따로 `quota.reserveEvaluation` 로 하루 20회(비용 사고 방지선). 필드 `periodEvalCount/periodEvalDate` 는
  `firestore.rules` 서버 전용 목록에 추가. 테스트 `test/eval-quota.test.js`. 429 문구 `labels.evalLimitReached`
- **앱** 평가 결과는 `users/{uid}/evaluations/{week-202646 | month-2026-11 | year-2026}` 에 저장(`PeriodEvaluationRepository`).
  패널을 펼치면 한 번 읽어 오고, 받은 뒤 기록이 바뀌면(지문 `recordsFingerprint`) "그 뒤로 기록이 바뀌었습니다" + "다시 평가".
  자동 재평가는 하지 않는다 (정산 한 번에 주·월·연 세 번 나가면 비용)
- `PeriodEvaluation.kt` (ui/view): `PeriodKind`, 기간 범위(주는 월요일~일요일), 요청 조립(자주 먹은 음식·운동은 분석 결과 항목명을 세서 12개),
  `PeriodEvaluationSection` 카드(점수 pill: 80↑ 적자색 / 60↓ 흑자색)
- 목록: **연 구분선** 추가(민트 바탕, `DividerLevel.YEAR`). 연도 첫 기록 위에 항상 나온다. 패널은 월 패널 재사용(라벨만 "연 합계").
  주·월·연 패널 아래에는 **한 줄짜리** AI 평가(점수·제목·›)만 두고, 전문은 상세에서 본다 — 월은 월 정산 화면, 주·연은
  새 `PeriodReportScreen`(합계 카드 + 평가 카드, 경로 "period", date는 "week:202646"/"year:2026").
  평가 받기 버튼도 상세에만 있다 (목록 안에서 열 줄짜리 글이 기록을 밀어내던 것을 뺌). 설정 > 정산 목록에서 주·월·연 구분선을 각각 끌 수 있다
  (`KEY_SHOW_*_DIVIDER`, 기본 켬). 끄면 그 자리에 기록 줄 윗선을 긋는다
- 프로필 시트의 "설정 열기" 버튼을 **로그아웃** 으로 교체. 확인 창 → 진행 표시(설정 화면과 같은 오버레이) → 로그인 화면.
  설정은 상단 톱니 버튼으로 그대로 간다
- 로그아웃 때 메모리의 평가·펼침 상태를 비운다 (다음 계정 패널에 남의 평가가 보이면 안 됨)
- 집계의 "운동한 날"은 운동 칸에 적은 날(hasExercise)만 센다. 처음엔 exerciseKcal>0 으로 세서 걸음 소모만 있는 날까지
  운동한 날이 됐고, 운동 7일인 11월이 "15일 중 15일 운동"으로 평가됐다. 소모 칼로리는 프롬프트에 "활동 소모(운동+걸음)"로 적고
  운동 횟수를 소모량으로 짐작하지 말라고 지침에 박았다
- **로컬 캐시가 낡는 문제** 두 가지 수정. 앱을 지웠다 다시 깔 때 안드로이드 자동 백업이 며칠 전 Room을 복원했고, 앱은
  캐시가 있다고 서버에서 받지 않아 그 사이 정산한 11-15·16이 목록·집계에서 빠졌다 (서버에는 있었음).
  - `backup_rules.xml`·`data_extraction_rules.xml`: database 도메인(Room·Firestore 캐시)을 백업·기기 이전에서 제외. 설정은 그대로
  - 앱을 켤 때 캐시가 있어도 최근 45일은 서버에서 받아 덮어쓴다 (`fetchRecentFromFirebase`, 프로세스당 한 번).
    다른 기기에서 정산한 것도 이걸로 따라온다
- 정산 화면: 사진을 읽는 동안(`photoProcessingField != null`) 정산 버튼을 잠그고 "사진을 읽는 중이에요…"를 보인다.
  전에는 사진 결과가 들어오기 전에 분석이 나가 그 끼니가 빠진 채 정산됐다

---

## v1.14.2 (b55) — 2026-11-16

### 스토어 문구

월 정산의 체중 그래프에 눈금을 넣어 몇 kg인지 바로 읽을 수 있게 했습니다.

### 상세 내역

- 월 정산 체중 그래프 (`MonthReportScreen.kt`): 왼쪽에 최고·가운데·최저 kg 눈금과 점선 세 줄을 넣었다. 일별 차트와 같은 자리·같은 폭(44dp)이라
  두 그래프를 같은 눈으로 읽는다. 점마다 숫자를 찍는 방식은 한 달치가 겹쳐 읽을 수 없어 쓰지 않는다. 점은 최고·최저·마지막에만

---

## v1.14.1 (b54) — 2026-11-16

### 스토어 문구

새 앱 아이콘을 적용했습니다.

### 상세 내역

- 런처 아이콘을 확정 시안(2안) 이미지로 교체 (어댑티브 전경·모노크롬 PNG, 배경 #013042). b53 에는 코드로 그린 벡터 아이콘이 들어가 있어
  플레이 스토어 아이콘과 폰 홈 화면 아이콘이 달랐다. 아이콘 외 변경 없음
- 아이콘·그래픽·스크린샷 파일은 b53 뒤 등록정보 배포로 이미 스토어에 반영됐다. 이 빌드는 APK 안의 아이콘만 맞춘다

---

## v1.14.0 (b53) — 2026-11-16

### 스토어 문구

앱 디자인을 새로 했습니다. 홈·월 정산·AI 리포트가 브랜드 색(딥틸·민트)으로 통일되고, AI 리포트는 끼니별 카드와 탄단지 막대로 보입니다. 새 앱 아이콘이 적용됩니다.

### 상세 내역

디자인 개선 기획서(2026-11-16, `dailynet-design-redesign-plan.md`)의 Phase 1~3 을 한 번에 적용했다.

- **테마 토큰** (`ui/theme/`)
  - 동적 색(배경화면 색) 사용을 껐다. 안드로이드 12 이상에서 기기마다 앱 색이 달라지던 원인이었다
  - 브랜드 팔레트(웹과 같은 딥틸 `#06303F` · 민트 `#5FE1B0` · 코랄 `#FF4D2E`)로 라이트·다크 스킴을 전면 지정
  - 적자/흑자 색을 `NetColors` 로 모아 CompositionLocal 로 내려보낸다 (`DnTheme.net`). 24곳에 흩어져 있던 `Color(0xFF4CAF50)` 류를 전부 걷어냈다.
    새 색은 흰 배경 대비 적자 5.32:1 / 흑자 4.95:1 로 작은 글자 기준(4.5:1)을 넘는다 (예전 초록은 2.78:1)
  - 타이포 11스타일 지정, 전역 자간 0, 숫자에는 `tabular()`(tnum) 로 자릿수 폭 고정
  - 라운드는 12/16/20/28 네 단만 (`DnDimens`). 위젯 색(colors.xml·values-night)도 같은 값으로
  - 창 배경·상태바·시스템 스플래시 배경을 브랜드 색으로 (`values*/themes.xml`)
- **공용 컴포넌트** (`ui/view/DnComponents.kt`): DnCard · SectionHeader · KcalValue · NetDeltaBadge · DnChip · MacroStackBar · MacroChipRow · MacroProgressRow · StatCell · QuoteBlock
- **홈** (`MainScreen.kt`): 딥틸 히어로 카드(좌측 정렬, 최근 하루 배지, 3지표 라벨 위·값 아래), 추이 차트(칸 40dp·막대 10dp, 하루 목표 -500 점선,
  오늘 막대 민트 외곽선, 달 경계 세로선, "28 화" 한 줄 라벨), 정산 기록은 카드 대신 행(좌측 색 바·운동 칩·우측 kcal), 월은 띠·주는 옅은 띠, FAB 코랄
- **월 정산** (`MonthReportScreen.kt`): 헤드라인 카드, 일별 차트 0선 2dp·주 시작 틈·선택 툴팁 pill·축 폭 44dp, 주차 비교를 "7/1–7/7" 범위 라벨과 12dp 트랙으로,
  체중 곡선에 민트 그라데이션·최고/최저 라벨, 하이라이트는 KPI 타일 3개, 빈 달에는 "이번 달 기록하러 가기" 버튼
- **AI 리포트** (`AnalysisReportCard.kt` 재작성): 요약 스트립(IN/OUT/NET + 권장 대비 진행 바) → 끼니 카드 4장(항목·양·kcal, 탄단지 스택 바 + 칩, 한줄평) →
  운동 카드(시간·METs) → 목표 가이드(진행 바 3개) → 총평 인용 카드. 항목 행 전체가 눌려 kcal 수정, 고치면 "AI 추정 ○○ → ○○ kcal" 스낵바.
  b33 이전 텍스트 기록은 이모지·대괄호를 걷어내고 카드에 넣어 "이전 형식" 안내를 붙인다. 바깥 카드를 없애 카드 안 카드가 생기지 않게 했다
- **서버** (`functions/analyzeDiet.js`): 메뉴 항목에 `amount`(사용자가 적은 양), 운동 항목에 `minutes`·`mets` 를 응답에 포함. 앱 `AnalysisItem` 에 같은 필드를 기본값으로 추가
  (구버전 응답·기존 기록은 빈 값으로 읽힌다). 프롬프트에 "amount 는 적힌 양 그대로, 없으면 생략" 을 추가
- **아이콘**: 어댑티브 전경·배경·모노크롬을 벡터로 교체(딥틸 + 민트 링 + 코랄 점 + 흰 불꽃). 플레이 512 PNG · 웹 192 PNG · legacy mipmap 을
  `tools/make_icons.py` 가 같은 좌표로 뽑는다. 예전엔 네 곳이 전부 달랐고 홈화면에는 안드로이드 템플릿 초록 격자가 보였다
- **스토어 등록정보**: `play_listing.py` 가 `store-listing/ko-KR/icon.png`(앱 아이콘)와 `feature-graphic.png`(그래픽 이미지)도 올린다.
  스크린샷 5장을 새 화면으로 다시 찍어 `tools/make_store_shots.py` 로 합성 (원본 캡처는 저장소에 넣지 않는다)
- 문자열에서 이모지 장식 제거 (`report_*`, `ai_report_title`, `has_exercise` 등)

---

## v1.13.4 (b52) — 2026-11-13

### 스토어 문구

삼성 헬스보다 걸음 수가 적게 들어오던 문제를 고쳤습니다. 걸음 기록을 출처별로 읽어 가장 많이 잡힌 값을 씁니다.

### 상세 내역

- **걸음 수가 삼성 헬스의 절반만 들어오던 문제** (`HealthStepReader.kt`)
  - Health Connect 의 합계(aggregate)는 겹치는 기록 중 사용자 우선순위 목록의 출처만 센다. 삼성 폰은 시스템이
    센서 값을 조각으로 넣는 출처("OO의 S26 Ultra")가 기본 1순위이고 삼성 헬스가 넣는 하루 합계는 목록에 없어
    무시됐다. 그 조각 기록이 오후 산책을 통째로 빠뜨려 삼성 헬스 4,966걸음이 앱에서는 2,560으로 나왔다
  - 합계 대신 `readRecords` 로 그날 걸음 기록을 전부 읽어 출처(패키지)별로 더하고 **가장 큰 출처** 하나를 쓴다.
    출처들은 같은 걸음을 각자 센 것이라 합치면 안 되고(우선순위에 둘 다 넣으면 7,424 로 두 배가 됐다),
    가장 많이 잡은 출처가 가장 완전하다. 기록을 못 읽으면 예전처럼 합계로 떨어진다
  - 사용자가 Health Connect 의 데이터 소스·우선순위를 손대지 않아도 된다

## v1.13.3 (b51) — 2026-11-13

### 스토어 문구

재설치 뒤 로그인이 풀린 상태에서 구글 캘린더를 켜면 캘린더가 하나 더 생기던 문제를 고쳤습니다.

### 상세 내역

- **세션이 끊겨도 화면이 로그인 상태로 남던 문제** (`AuthViewModel.kt`)
  - 재설치하면 안드로이드 백업이 Firebase 로그인 정보를 복원하는데 이미 만료된 세션이라 Firebase 가 곧바로
    sign-out 한다. 앱은 `currentUser` 를 시작할 때 한 번만 읽어서 그 뒤의 sign-out 을 몰랐고, 화면은 로그인된
    채 Firestore 는 전부 PERMISSION_DENIED 였다
  - `AuthStateListener` 를 달아 Firebase 가 로그아웃시키면 로그인 화면으로 보낸다
- **로그인이 안 된 상태에서 캘린더를 만들던 문제** (`GoogleCalendarSync.kt`)
  - 위 상태에서 캘린더 토글을 켜면 Firestore 의 캘린더 ID 를 못 읽어 "데일리넷 운동"을 하나 더 만들었다(폰에서
    실제로 생겨 웹에서 지움). 로그인이 없으면 안내하고 멈춘다. Firestore 읽기 실패(오프라인·권한)도 "없다"가
    아니라 "모른다"로 보고 만들지 않는다

- **인바디 기록의 createdAt 을 Firestore 에 날짜(Timestamp)로** (`InbodyRepository.kt`)
  - 밀리초 숫자로 넣어 콘솔에서 날짜로 안 읽혔다. 새로 쓰는 값은 Timestamp 로 넣고, 동기화 때 숫자로 남아 있는
    예전 문서도 Timestamp 로 바꿔 둔다. 앱은 이 필드를 읽지 않아(기기 Room 에는 Long) 동작 변화는 없다

- **캘린더 이름을 "데일리넷 운동" → "데일리넷"으로** (`GoogleCalendarSync.kt`, strings)
  - 캘린더는 ID 로 찾으므로 기존 사용자에게 새 캘린더가 생기지 않는다. 대신 작업 전 확인 호출에서 이름이 다르면
    `calendars.patch` 로 이름만 고쳐 기존 사용자도 다음 접속 때 "데일리넷"이 된다

## v1.13.2 (b50) — 2026-11-13

### 스토어 문구

구글 캘린더 연동을 켤 때 연달아 누르면 캘린더가 여러 개 생기던 문제를 고쳤습니다.

### 상세 내역

- **토글을 연달아 누르면 "데일리넷 운동" 캘린더가 여러 개 생김** (`GoogleCalendarSync.kt`, `SettingsScreen.kt`)
  - 연결에 2~3초 걸리는 동안 스위치가 안 움직이니 다시 누르게 되고, 연결이 동시에 여러 개 돌면서 각자
    캘린더를 만들었다(b49 태블릿에서 1.4초 간격 세 번 → 캘린더 3개). 앱은 마지막 ID만 쓰므로 나머지는 빈
    캘린더로 남는다
  - 캘린더 ID를 찾거나 만드는 구간을 Mutex로 한 번에 하나만 돌게 하고, 설정 화면은 연결·동의 처리 중에
    "구글 캘린더에 연결하는 중..." 덮개로 잠근다
  - 이미 생긴 빈 캘린더는 앱이 지우지 않는다(ID를 모름). 구글 캘린더 설정에서 직접 지우면 된다
- **사용자가 지운 캘린더에 계속 쓰던 문제** (`GoogleCalendarApi.kt`, `GoogleCalendarSync.kt`)
  - 웹에서 "데일리넷 운동" 캘린더를 지워도 구글 API는 그 ID로 `calendars.get`과 일정 추가를 한동안 받아
    준다. 그래서 앱은 살아 있다고 믿고 지워진 캘린더에 29건을 넣었고 사용자 목록에는 아무것도 안 보였다
  - 작업 전마다 `calendars.get`으로 캘린더를 한 번 읽어 404면 기기·Firestore의 ID를 비우고 새로 만든다.
    지운 직후 몇 분은 구글이 아직 정상 응답하므로 그 사이의 일정은 잃는다. 문서상 이 범위로 된다는
    `calendarList.get`(deleted 플래그 제공)은 실제로는 401 Invalid Credentials라 못 쓴다(폰·태블릿 확인)

- **배포 트랙을 파일로 고른다** (`app/play-track`, `.github/workflows/deploy.yml`, `promote.yml`)
  - `app/play-track`이 `production`이면 바로 출시, `internal`이면 내부 테스트 트랙에만 올린다(테스터는 심사 없이
    즉시). 내부 테스트로 올린 빌드는 "Play 프로덕션 승격" 워크플로를 수동 실행해 같은 번들을 출시한다
  - 첫 시도는 "내부 테스트 업로드 뒤 자동 승격"이었는데 승격의 마지막 호출 주소를 `/commit`으로 적어 404가 났다
    (구글 API는 `edits/{id}:commit`). 그래서 b50은 내부 테스트 트랙에만 올라갔고, 그 김에 자동 승격 대신
    파일로 고르는 방식으로 바꿨다. 승격 워크플로는 내부 트랙에 그 versionCode가 있는지 먼저 확인한다

## v1.13.1 (b49) — 2026-11-13

### 스토어 문구

구글 캘린더 연동을 켤 때 오류가 나던 문제를 고쳤습니다.

### 상세 내역

- **스토어(릴리스) 빌드에서 캘린더 연동이 400 "Missing summary."로 실패** (`app/proguard-rules.pro`)
  - R8이 `data/network/GoogleCalendarApi.kt`의 JSON 모델(CalendarBody, EventBody 등) 필드 이름을 난독화해
    Gson이 `{"a":"데일리넷 운동"}` 꼴로 보냈다. 기존 keep 규칙은 `data.model.**`만 지키고 있었다
  - 디버그 빌드는 난독화가 없어 폰 검증에서는 못 잡았다. 태블릿에 스토어 b48을 깔고서야 드러났다
  - 모델 여덟 개를 keep 규칙에 명시했다. 앞으로 Gson 모델은 `data.model`에 두거나 규칙에 추가할 것

## v1.13.0 (b48) — 2026-11-13

### 스토어 문구

운동 기록을 구글 캘린더에 자동으로 넣을 수 있습니다. 설정 > 구글 캘린더에서 켜면 정산할 때마다 운동 내용이 "데일리넷 운동" 캘린더에 하루 일정으로 들어갑니다. 제목을 운동 내용으로 할지, 고정 제목에 메모로 넣을지 고를 수 있고, 지금까지 기록한 운동을 한 번에 넣거나 바뀐 제목 방식에 맞게 고치는 동기화 버튼도 있습니다.

### 상세 내역

- **운동 → 구글 캘린더 등록** (`data/calendar/GoogleCalendarSync.kt`, `data/network/GoogleCalendarApi.kt`,
  `SettingsScreen.kt`, `MainViewModel.kt`)
  - 범위는 `calendar.app.created` 하나. 앱이 직접 만든 보조 캘린더("데일리넷 운동")만 읽고 쓸 수 있는
    **민감하지 않은 범위**라 구글 OAuth 심사(시연 영상)가 필요 없다. 사용자 기본 캘린더에 쓰는
    `calendar.events`는 민감한 범위라 심사·100명 한도·"확인되지 않은 앱" 경고가 붙어서 피했다
  - 접근 토큰은 로그인(Credential Manager, ID 토큰만 줌)과 별개로 `AuthorizationClient`(play-services-auth
    22.0.0)로 받는다. 처음 한 번만 동의 화면이 뜨고 그다음은 화면 없이 토큰이 나온다. 토큰은 Play 서비스가
    캐시하므로 앱은 저장하지 않는다. 401이면 토큰을 비우고 한 번 재시도
  - 캘린더 API는 공식 자바 클라이언트 대신 기존 Retrofit으로 다섯 개 호출만 직접 적었다
    (캘린더 생성, 일정 조회·추가·수정·삭제). 주소가 달라 `AppModule`에 Retrofit을 따로 둔다
  - 일정은 **하루 종일 일정**이다. 운동 기록에 시각이 없어서다. `transparency=transparent`로 바쁨 시간에 안
    잡히게 하고 기본 알림은 끈다. 숨은 속성 `dailynet_date=yyyy-MM-dd`로 날짜를 적어 두고, 같은 날을 다시
    정산하면 새로 만들지 않고 그 일정을 고친다. 운동을 지우고 정산하면 일정도 지운다
  - 보조 캘린더 ID는 `user_prefs`의 `calendar_id`와 Firestore `users/{uid}/settings/calendar`에 함께 기억한다.
    `calendar.app.created` 범위로는 **캘린더 목록 조회(calendarList.list)가 403**이라 이름으로 되찾을 수
    없어서다(폰 테스트에서 확인). 재설치·기기 교체 뒤에는 Firestore에서 가져오고, 사용자가 캘린더를 지워
    404가 나면 양쪽을 비우고 새로 만든다
  - 설정 > 구글 캘린더 섹션: 등록 토글(켜는 순간 동의 화면, 승인돼야 켜짐), 제목 방식 토글(켜면 운동 내용이
    제목 / 끄면 고정 제목 + 내용은 메모, 고정 제목은 대화상자로 편집), 지금 동기화(Firestore 전체를 받은 뒤
    캘린더에 없는 날짜는 추가하고, 있는 일정은 지금 제목 방식·열량으로 만든 내용과 다를 때만 수정)
  - 반영 시점: 분석 저장 직후와 리포트 kcal 수정 직후(`mirrorToCalendar`). 실패는 로그만 남기고 정산 흐름을
    막지 않는다. 로그아웃·탈퇴 때 연동 설정과 캘린더 ID를 지운다(`GoogleCalendarSync.clear`)
  - 콘솔: Google Calendar API 사용 설정, 데이터 액세스에 `calendar.app.created` 등록(2026-11-13)
- **홈페이지에 개인정보처리방침 페이지 추가** (`hosting/privacy.html`, `index.html` 꼬리 링크, `sitemap.xml`)
  - 구글 OAuth 브랜딩 확인(동의 화면에 앱 이름·로고 표시)에 내 도메인의 홈페이지·개인정보처리방침 주소가
    필요하다. gist 주소는 내 도메인이 아니라 안 된다. 기존 gist 내용을 옮기고 캘린더 연동 항목을 보탰다

## v1.12.3 (b47) — 2026-11-12

### 스토어 문구

앱을 켤 때 나오던 시작 애니메이션을 없애 바로 기록 화면으로 들어갑니다.

### 상세 내역

- **앱 시작 스플래시 연출 끄기** (`MainActivity.kt` `SPLASH_ENABLED`, `res/values-v31/themes.xml`)
  - 콜드 스타트마다 약 3.3초짜리 순수 연출(링·막대·제목·문구·페이드아웃)이 돌았다. 로그인 상태와 기록은
    즉시 준비되므로 가릴 로딩도 없었고, 매일 켜는 기록 앱에서는 기다리는 시간만 늘렸다. 업데이트 안내
    대화상자도 연출이 끝날 때까지 미뤄졌다
  - 코드를 지우지 않고 `SPLASH_ENABLED = false` 한 줄로 끈다. `SplashScreen.kt`와 콜드 스타트 판별
    로직(`splashShownInProcess`)은 그대로 둬서 다시 켤 때 상수 하나와 테마 주석 두 줄만 되살리면 된다
  - 안드로이드 12 이상 시스템 스플래시는 투명 아이콘·연보라 배경 설정을 주석 처리해 기본(앱 아이콘)으로
    돌렸다. 연출이 없는데 투명 아이콘이면 빈 연보라 화면만 잠깐 보이기 때문

## 서버 2026-11-09 — 사진에 열량이 인쇄돼 있는데 입력 텍스트에 안 적히던 것 수정

앱 배포 불필요. `functions/extractMeal.js` 프롬프트, `functions/extractItems.js`.

- 사진 인식은 "영양성분표에서 읽은 열량"만 텍스트에 적고 눈대중값은 버리는 규칙이었다.
  카페 메뉴판·컵 라벨·도시락 포장 앞면처럼 "아메리카노 10kcal"로 **그냥 인쇄된 열량**은 담을 자리가
  없어 눈대중 칸(kcal)으로 들어왔다가 그 규칙에 걸려 버려졌다. 칼로리가 뻔히 보이는데 안 적힌 이유다
- 응답에 `printedKcal`(1개·1잔·1인분당 인쇄된 열량) 필드를 추가했다. 성분표(label)가 있으면 그쪽이
  우선이고, 없으면 printedKcal, 둘 다 없을 때만 눈대중. 개수는 서버가 곱한다(`kcalFromPrinted`)
  - "스타벅스 아메리카노 1잔" + 10 → `스타벅스 아메리카노 1잔 (개당 10kcal)`
  - "카페라떼 2잔" + 180 → `카페라떼 2잔 (개당 180kcal)` (중량은 모르므로 안 붙임)
  - "샐러드 1인분" + 245 → `샐러드 1인분 245kcal`
- 프롬프트에 6번 지침 추가: kcal 단위가 붙은 숫자만, 가격·용량은 아님, 여러 메뉴 중 먹은 것만,
  사이즈 모르면 작은 쪽, 불확실하면 null. 뒤 항목은 7~9번으로 밀렸다
- 로그의 `*` 표시는 이제 "사진에서 읽은 값"을 뜻하고, 근거 칸은 `10×2개` 형태로 남는다
- 테스트 14개 추가 (308개 통과)
---

## 서버 2026-10-28 — 열량을 직접 적은 끼니의 탄단지가 0으로 오던 것 프롬프트로 막음

앱 배포 불필요. `functions/analyzeDiet.js` 프롬프트만.

- 10-27 저녁 "스팸 클래식 1개 170g 600칼로리, 흰쌀밥 1공기"(850kcal)의 탄단지가 0·0·0으로 저장돼
  그날 단백질 합계(41g)에서 저녁이 통째로 빠졌다. 끼니별 탄단지가 있는 기록 32건 중 유일한 건이고,
  사용자가 열량을 직접 적은 끼니였다. "적힌 값을 그대로 쓰라"는 지시를 AI가 탄단지에도 적용해
  0으로 둔 것으로 보인다
- 그 지시 아래에 "적힌 값만 쓰는 규칙은 열량에만 해당하고 탄단지는 0으로 두지 말라"는 문장을 보탰다.
  서버 보정·로그 추가는 하지 않기로 했다(사용자 결정, 프롬프트만)
---

## 서버 2026-10-28 — 분석 결과의 걸음 항목이 앱 걸음 수와 다르던 것 제거

앱 배포 불필요. `functions/exerciseCalc.js`, `functions/analyzeDiet.js`.

- 운동 입력이 있으면 AI가 "운동 중에 걸은 걸음"(stepsInExercise)을 추정하고 서버가 그만큼 빼서
  결과의 걸음 항목을 만들었다. 그래서 앱에 8887보로 보이는데 결과에는 "걸음 7387보"가 나왔고,
  같은 "킥복싱 50분" 입력에 800·1000·1500보를 제각각 추정해 분석할 때마다 값이 달랐다 (10-27 로그)
- **빼지 않는다.** 걸음 항목은 앱에 보이는 그날 걸음 수 그대로다 (사용자 결정).
  러닝처럼 발로 하는 운동은 걸음 칼로리와 일부 겹치지만, 그 몇십 kcal보다 숫자가 맞는 편이 낫다
- 프롬프트에서 stepsInExercise 지시·필드를 지우고, 로그의 "(운동중 N 제외)"도 없앴다
- 테스트: 겹침 테스트 2개를 "있어도 무시한다"·"걸음 0이면 항목 없음"으로 교체 (294개 통과)
---

## 서버 2026-10-28 — 사진 인식이 매달릴 때 예비 모델을 실제로 묻도록 예산 조정

앱 배포 불필요. `functions/gemini.js`, `functions/extractMeal.js`, `functions/extractInbody.js`.

- 2026-10-28 08:39·08:40(KST) 음식 사진 인식이 두 번 연달아 40초 뒤 실패했다. 서버 로그:
  3.5-flash-lite가 에러 없이 20초씩 두 번 매달림 → "예비 모델 1단계로 갈아탐" → 바로 다음 줄
  "예산 40000ms 소진 - 2번 시도하고 포기". 갈아타기로 해놓고 물을 시간이 없어 그대로 실패했다
- 원인: 사진 함수의 옵션(한 번 20초, 예산 40초)은 매달림 2회가 예산을 정확히 다 먹는 조합이라,
  b46에서 넣은 "무응답 2회면 예비 모델로"가 사진 경로에서는 한 번도 동작할 수 없었다
- **한 번 15초, 예산 48초로 바꿨다** (`gemini.js` `PHOTO_RETRY_OPTIONS`, 두 사진 함수가 함께 쓴다).
  매달림 15+15초 뒤 예비 모델(3.5-flash)에 15초를 물을 수 있다 (46초 < 48초, 함수 타임아웃 60초).
  정상 응답은 2~7초, 제일 길었던 13초(10-22)도 안 잘린다. 사용자 최악 대기는 40초 실패 → 45초쯤 성공
- 갈아탈 때 로그에 남은 예산(ms)을 함께 찍는다. 다음에 같은 조합 실수를 하면 로그 한 줄로 보인다
- 테스트: 사진 옵션이 "매달림 2회 + 대기 1초 + 예비 1회 ≤ 예산"을 만족하는지 검사하는 회귀 테스트 추가 (294개 통과)
---

## v1.12.2 (b46) — 2026-10-23

### 스토어 문구

분석 서버가 잠깐 응답하지 못했을 때 자동으로 한 번 더 시도합니다. AI가 응답 없이 멈추면 다른 모델로 바로 넘어가 기다리는 시간을 줄였습니다.

### 상세 내역

2026-10-22 저녁 분석이 31초·41초씩 걸리고 21:02에는 84초 뒤 실패했으며, 10-23 07:23에는 즉시 실패한 건의
원인을 서버 로그(Cloud Logging)로 좇아 고쳤다. 무료 등급 유지(사용자 결정) — 유료 키 폴백·minInstances는 쓰지 않는다.

- **서버: 무응답(제한 시간 초과)도 예비 모델로 갈아탈 사유로 센다** (`functions/gemini.js` `generateAndParse`)
  - 원인: 3.5-flash-lite가 에러 없이 매달리기만 하면(12초·25초 상한에 걸림) 과부하 횟수에 세지 않아 예비 모델
    (3.5-flash)로 넘어가지 않았다. 21:02 건은 같은 모델에 4번 물어 84초를 쓰고 실패했다. 9/23 저녁 5건 연속 실패,
    10/6도 같은 패턴. 30일 462건 중 Gemini 응답 90%는 3.3초 안이고, 10초를 넘긴 9건이 거의 다 이 무응답이다
  - 두 번 연달아 매달리면 기다리지 않고 바로 다음 모델에 묻는다. 네트워크 오류는 우리 쪽 문제라 세지 않는다
  - 배포하는 순간 구버전 앱에도 적용. `parsing.test.js`에 테스트 3건 추가
- **앱: 서버에 닿지 못하고 바로 튕긴 5xx는 한 번만 다시 보낸다** (`GeminiManager.kt` `retryOnceIfRejectedFast`)
  - 원인: 07:23 건은 Cloud Run이 컨테이너를 띄우기도 전에 0초 만에 500을 돌려준 인프라 일시 오류였다
    (요청 로그만 있고 인스턴스 기동·함수 로그 없음, 30일 중 유일, Google Cloud 장애 공지 없음). 9분 뒤 재시도는 6.7초에 정상
  - 3초 안에 온 5xx만 다시 보낸다. 80초 기다린 뒤의 500(Gemini 포기)을 다시 보내면 사용자가 또 80초를 기다리기 때문
  - 분석·사진 추출·인바디 사진·인바디 해석 네 호출 모두 적용. 429·4xx는 전처럼 그대로 던진다

## v1.12.1 (b45) — 2026-10-20

### 스토어 문구

즐겨찾기 목록에서 고정을 켜고 끄면 항목이 새 자리로 미끄러지며 이동하고, 숨긴 항목은 서서히 사라집니다.

### 상세 내역

- **즐겨찾기 시트 목록 애니메이션** (`FavoriteInput.kt` `FavoriteSheet`)
  - 각 행을 `Modifier.animateItem()`으로 감싸 자리 이동·숨김(fadeOut)·새 항목(fadeIn)에 기본 스프링 애니메이션
  - 스크롤은 따라가지 않는다. 처음엔 토글한 항목이 화면 밖으로 나가면 `animateScrollToItem`으로 따라가게 했는데,
    고정을 누를 때마다 화면이 튀어 빼고 제자리에 두기로 함(2026-10-20 사용자 결정)
  - LazyColumn 기본 동작(맨 위 보이는 항목을 키로 따라감) 때문에 맨 윗줄 항목의 고정을 끄면 화면이 따라 내려가던 것도
    `listed`가 바뀔 때 `requestScrollToItem(firstVisibleItemIndex, firstVisibleItemScrollOffset)`을 불러 막음

---

## v1.12.0 (b44) — 2026-10-13

### 스토어 문구

인바디 추이 화면이 생겼습니다. 측정이 쌓이면 체중·골격근량·체지방량·체지방률·기초대사량 등을 항목별 그래프로 보고, 보고 싶은 항목만 골라 켤 수 있습니다.

### 상세 내역

- **인바디 추이** (`InbodyTrendScreen.kt`, `TrendLineChart.kt`, 라우트 `inbody_trend`)
  - 목록 화면 오른쪽 위 그래프 버튼(측정 2건 이상일 때). 항목 토글 칩(기기에 저장, `inbody_trend_hidden`) → 요약 카드
    (측정 횟수·기간·체중/골격근/체지방 변화) → 항목별 꺾은선 그래프. 값이 있는 측정이 2건 미만인 항목은 칩 비활성
  - 그래프는 체중 추이의 그리는 방식을 값 목록으로 일반화한 `TrendLineChart` (Canvas, LazyRow, 라이브러리 없음).
    한 그래프에 한 항목. 점을 누르면 아래 줄에 그 측정 요약, 한 번 더 누르면 그 측정 화면
- **디버그 전용 더미 측정** (`InbodyRepository.insertDummy`, `inbody_records.isDummy`, Room 14 → 15)
  - 추이 화면 아래 "더미 6건 넣기/지우기" 버튼(디버그 빌드만). 2026-03~08 가짜 측정을 기기에만 넣는다.
    `isDummy` 행은 계정에 올리지 않고(`getAllReal`), 분석에 쓰는 최근 측정(`getLatest`)에서도 뺀다. 목록에는 "더미" 표시

### 스토어 문구

인바디 화면에 BMI와 체지방률 막대가 생겼습니다. 저체중·정상·과체중·비만 구간 위에 내 위치가 표시되어 어디쯤인지 바로 보입니다.

### 상세 내역

- **내 위치 막대** (`RangeGauge.kt`, `InbodyEditScreen.kt` 해석 제목 위)
  - BMI: 대한비만학회(아시아·태평양) 기준 저체중 <18.5 / 정상 18.5~23 / 과체중 23~25 / 비만 25~30 / 고도비만 ≥30. 축 15~35.
    측정 체중(없으면 프로필 시작 체중)과 프로필 키로 계산하고, 칸에 숫자를 넣는 대로 저장 전에도 움직인다
  - 체지방률: 인바디 표준 구간(남 10~20%, 여 18~28%) 기준 낮음 / 표준 / 높음 / 매우 높음
  - 색만으로 구분하지 않는다 — 구간마다 라벨과 경계 숫자, 2dp 틈. 라이트·다크 색은 색각 이상 구분(ΔE)·밝기 검증을 통과한 값
    (라이트 #4A86E8 #2E9E5B #C9971E #C43C3C #8E44AD, 다크 #5B93F0 #35A862 #B8891A #C43C3C #9A55BF)
- 버전 규칙: 새 기능은 가운데 자리, 수정은 마지막 자리 (2026-10-13 결정)

### 스토어 문구

(사용자에게 보이는 변화 없음 — 인바디 저장 구조 정리)

### 상세 내역

- **인바디는 `users/{uid}/inbody/{측정일}` 서브컬렉션 한 곳에만** (`InbodyRepository.kt`)
  - b41까지는 가장 최근 측정을 `users/{uid}.inbody` 필드와 Room 프로필 컬럼에도 복사했다(b39·b40 호환용).
    b39·b40은 심사 중에 대체돼 실제 사용자에게 간 적이 없으므로 복사본을 없앴다. 같은 값이 두 곳에 있으면 헷갈리기만 한다
  - 남아 있는 `users/{uid}.inbody` 필드는 동기화 때 서브컬렉션으로 옮긴 뒤 지운다. 프로필 컬럼은 스키마만 남고 읽지 않는다
  - 설정 요약과 식단 분석은 이력의 가장 최근 측정에서 읽는다. `InbodyData.fromProfile`·`withInbody` 삭제

### 스토어 문구

인바디 결과를 측정일별로 쌓아 둘 수 있습니다. 목록에서 예전 측정과 해석을 다시 볼 수 있고, 새 측정을 추가하면 가장 최근 것이 분석에 쓰입니다. 결과지의 내장지방 레벨·인바디 점수·체수분도 함께 읽어 해석에 반영합니다.

### 상세 내역

- **인바디 측정 이력** (`InbodyRecordEntity`, `InbodyDao`, `InbodyRepository`, `InbodyListScreen`, `InbodyEditScreen`)
  - 설정 > 내 정보 > 인바디 결과가 목록이 된다. 최근 측정이 위, 맨 위 것에 "분석에 적용 중". 줄을 누르면 그 측정의
    값·해석을 보고 수정·삭제·다시 해석, 아래 버튼으로 새 측정 추가. 측정일이 키라 같은 날짜로 저장하면 덮어쓴다
  - 저장 위치는 Firestore `users/{uid}/inbody/{측정일}` + Room `inbody_records`(13 → 14, `MIGRATION_13_14`가 프로필
    컬럼의 마지막 한 건을 첫 줄로 옮긴다). 로그인·목록 진입 때 계정 것을 로컬에 덮어쓰고, 계정이 비어 있으면 로컬 것을 올린다.
    가장 최근 측정은 전처럼 프로필 컬럼과 `users/{uid}.inbody`에도 복사해 b39·b40과 설정 요약이 그대로 본다
  - 식단 분석 요청에는 가장 최근 측정(`InbodyRepository.latest()`)을 싣는다. 규칙은 기존 `users/{uid}/{sub}/**`로 충분
- **읽는 항목 추가**: 내장지방 레벨(표준 1~9), 인바디 점수, 체수분. 결과지 인식·입력칸·해석 측정값 줄에 들어간다
  (`functions/inbody.js RANGES`, `extractInbody.js`, `analyzeInbody.js`)
- 결과지 사진은 저장하지 않는다 — 읽는 데만 쓰고 임시 파일은 바로 지운다 (식사 사진과 같다)

### 스토어 문구

인바디 결과 화면이 생겼습니다. 결과지를 저장하면 체지방률·골격근량·기초대사량을 표준 범위와 비교해 해석해 주고, 앞으로 할 일을 알려 줍니다.

### 상세 내역

- **인바디 입력을 다이얼로그에서 전용 화면으로** (`InbodyScreen.kt`, 라우트 `inbody`)
  - 사진 버튼·칸 여섯 개·해석 글까지 한 창에 담기엔 길었고, 다이얼로그는 별도 창이라 카메라를 가리는 문제도 있었다.
    설정 > 내 정보 > 인바디 결과를 누르면 화면으로 들어간다. `InbodyDialog.kt`는 지웠다
- **인바디 해석 리포트** (`functions/analyzeInbody.js`, `functions/inbody.js bodyMetrics·inbodyReportText`)
  - 저장하면 서버가 BMI, 체지방률의 표준 구간(남 10~20% / 여 18~28%), 골격근량의 체중 대비 비율, 공식 기초대사량과의
    차이를 **먼저 계산해** 프롬프트에 넣고, 모델은 그 뜻을 풀어 쓰기만 한다 (요약 / 체지방 / 골격근 / 기초대사량 / 할 일 3가지).
    제목 줄은 labels.js의 ko/en, 본문은 기기 언어로 받는다. 분석 횟수는 소모하지 않는다
  - 결과는 `users/{uid}.inbody.analysis`·`analyzedAt`과 Room `user_profile`(12 → 13, `MIGRATION_12_13`)에 둔다.
    값을 바꿔 저장하면 예전 해석은 비우고 자동으로 다시 받는다. "다시 해석 받기" 버튼도 있다
  - `inbody.test.js`에 수치 판정·나이·리포트 조립 테스트 추가 (서버 290개 통과)

---

## v1.9.0 (b39) — 2026-10-13

### 스토어 문구

인바디 결과를 넣을 수 있습니다. 설정 > 내 정보 > 인바디 결과에서 결과지 사진을 찍으면 기초대사량·골격근량·체지방률을 읽어 채워 주고, 분석은 공식 추정 대신 인바디에 적힌 기초대사량을 사용합니다. 기록 화면에서 즐겨찾기 칩 줄 위를 좌우로 밀어도 전날·다음날로 넘어갑니다. 즐겨찾기 고정(★)·숨김·직접 추가한 항목이 계정에 저장되어 앱을 다시 설치해도 유지됩니다.

### 상세 내역

- **인바디 결과 입력과 분석 반영** (`Inbody.kt`, `InbodyDialog.kt`, `SettingsScreen.kt`, `functions/inbody.js`, `functions/extractInbody.js`)
  - 설정 > 내 정보에 "인바디 결과" 줄. 다이얼로그 맨 위 사진 버튼(카메라/갤러리, 식사 사진과 같은 흐름)으로
    결과지를 보내면 서버 `extractInbody`가 기초대사량·골격근량·체지방량·체지방률·체중·측정일을 읽어 칸에 채운다.
    바로 저장하지 않고 사용자가 확인·수정한 뒤 저장한다 (결과지 양식이 제각각이라 칸을 잘못 읽을 수 있다).
    사진 인식 시도 상한은 식사 사진과 같이 쓴다
  - 저장 위치는 Firestore `users/{uid}.inbody` 맵 + Room `user_profile` 컬럼 6개(Room 11 → 12, `MIGRATION_11_12`).
    로그인하면 `checkProfile`이 서버 값을 로컬에 얹는다. 규칙 변경 없음(서버 전용 필드 아님)
  - 분석 요청에 `inbody`를 같이 보내고, 서버는 `bmr`이 있으면 공식(Mifflin-St Jeor) 대신 그 값을 기초대사량으로 쓴다
    (`resolveBmr`). 골격근량·체지방률은 프롬프트에 "참고용 실측값"으로 넣는다. 구버전 앱은 `inbody`를 안 보내므로
    지금과 똑같이 공식으로 계산된다 → **필수 업데이트 불필요**, 권장 업데이트만 (Google 승인 뒤 Remote Config
    `recommend_version_code`를 39로)
  - 응답 `structured.bmrSource`("inbody"/"formula")로 리포트의 배출 줄에 "인바디 기초대사 N 포함"이라고 표시
  - `functions/test/inbody.test.js`, `InbodyDataTest` 추가
- **메인 프로필 시트의 구독 칸 제거** (`MainScreen.kt`). 키·시작 체중만 남긴다

- **즐겨찾기 고정·숨김·직접 추가를 Firestore에 보관** (`FavoriteCloud.kt`, `FavoriteRepository.kt`)
  - 횟수는 기록(settlements)에서 백필로 다시 세지만 고정·숨김·직접 추가는 기록에 없어 재설치하면 사라졌다.
    그 셋만 `users/{uid}/favorites/items` 문서 하나에 목록(`items: [{kind, text, pinnedFields, hidden, manual}]`)으로 둔다.
    메뉴명에 "/"나 "."가 있어도 깨지지 않게 문서 ID·필드 키로 쓰지 않는다. 규칙은 기존 `users/{uid}/{sub}/**`로 충분해 서버 변경 없음
  - 고정·숨김·추가 직후마다 기기 전체를 통째로 덮어쓴다(`pushToCloud`). 기기당 한 번(`KEY_FAVORITES_PULLED`) 내려받아
    Room에 얹고(`pullFromCloudLocked`, 횟수는 기기 것 유지), 받은 직후 한 번 올려 b38 이하에서 기기에만 있던 고정도 바로 올라간다.
    로그아웃·탈퇴로 로컬을 지우면 플래그도 지워 다음 로그인 뒤 다시 받는다
  - `FavoriteCloudTest` 추가

- **칩 줄 위에서 좌우 스와이프가 안 먹던 문제** (`DailyRecordScreen.kt`)
  - b37에서 넣은 즐겨찾기 칩 줄이 `horizontalScroll`이라 자기 위에서 시작된 가로 드래그를 전부 가져가서,
    본문의 `detectHorizontalDragGestures`까지 오지 않았다. 칸마다 칩 줄이 있어 오늘 입력 화면은
    입력칸 위를 정확히 밀지 않는 한 거의 다 막혔고, 위젯으로 열면 바로 그 화면이라 "위젯으로 열면 안 된다"로 보였다.
    (실제로는 위젯 여부와 무관하고, 정산 끝난 날은 칩 줄이 없어 멀쩡했다)
  - 본문 Column에 `nestedScroll`을 달아 칩 줄이 끝까지 스크롤돼 못 먹은 가로 드래그(`onPostScroll`)를
    `swipeOffset`에 더한다. 본문이 한 번 밀리기 시작하면 `onPreScroll`에서 가로 드래그를 전부 가져가 칩 줄이
    되돌리지 못하게 하고, 손을 떼면 `onPreFling`에서 기존 `finishSwipe()`로 마무리한다 (칩 줄 튕김은 막는다)

---

## v1.8.10 (b38) — 2026-10-12

### 스토어 문구

즐겨찾기 고정(★)이 끼니별로 따로 됩니다. 점심에서 고정한 메뉴는 점심 칸에서만 맨 앞에 오고, 아침·저녁 칸에는 영향을 주지 않습니다.

### 상세 내역

- **즐겨찾기 고정을 칸별로** (`FavoriteItemEntity.pinnedFields`)
  - b37에서는 항목당 고정 하나(Boolean)라 점심에서 ★를 누르면 아침·저녁·간식 칸에서도 맨 앞에 와버렸다.
    고정은 "이 칸에서 자주 넣는다"는 뜻이라 어느 칸에서 고정했는지를 `"lunch,dinner"`처럼 남긴다.
    칩 줄·시트의 ★·"고정만" 탭 모두 지금 열려 있는 칸 기준으로만 본다
  - Room 10 → 11 (`MIGRATION_10_11`). `pinned` 컬럼을 빼야 하는데 minSdk 26의 SQLite는 DROP COLUMN이
    안 되므로 새 테이블로 옮기고 바꿔 끼운다. b37에서 고정했던 항목은 식사면 네 끼 전부, 운동이면 운동 칸에
    고정한 것으로 옮겨 보이던 그대로다
- 새로 설치한 직후 즐겨찾기가 비어 보이던 문제 수정. ViewModel이 만들어질 때 Room이 비어 백필이 건너뛰고
  그 뒤 기록을 받아와도 다시 돌지 않았다. 전체 동기화가 끝난 자리에서 백필을 한 번 더 부른다
  (b37 머지 전에 함께 들어갔지만 스토어 문구에는 없어 여기 적는다)

## v1.8.9 (b37) — 2026-10-12

### 스토어 문구

입력이 쉬워졌습니다. 아침·점심·저녁·간식·운동 칸 아래에 자주 먹는 메뉴와 자주 한 운동이 칩으로 뜨고, 누르면 바로 들어갑니다. "어제와 같게"를 누르면 어제 그 칸에 적은 내용을 그대로 가져옵니다. "더보기"에서는 검색해서 여러 개를 한 번에 넣고, 자주 쓰는 항목은 ★로 맨 앞에 고정하거나 ✕로 숨길 수 있습니다. 그동안 정산한 기록을 바탕으로 처음부터 채워져 있습니다.

### 상세 내역

- **입력 즐겨찾기** (`FavoriteInput.kt`, `FavoriteRepository`, `favorites` 테이블)
  - 즐겨찾기 단위는 칸 전체가 아니라 **항목 하나**(메뉴 하나·운동 하나)다. 칩을 누르면 칸 끝에
    `, 항목`으로 이어 붙는다 (`FavoriteRank.append`). 이미 들어 있는 항목은 다시 붙이지 않는다
  - 별도 버튼 없이 **칸 아래 칩 한 줄**이 진입점이다. 순서는 "어제와 같게" → ★ 고정 → 그 칸에서 많이 쓴 순
    → "더보기". 정산이 끝난 날(읽기 전용)에는 숨긴다
  - **자동 수집**: 사용자가 저장하는 게 아니라 분석이 끝날 때마다 서버가 정규화한 항목명
    (`analysisDetail.meals.*`, `exercises`)을 세어 쌓는다. 끼니별 횟수를 따로 세어 점심 칸에는
    점심에 먹던 것이 먼저 온다. 평균 kcal도 같이 누적해 시트에 힌트로 보여준다
  - **백필**: 앱을 켜면 Room에 쌓인 과거 기록을 한 번 훑어 채운다. 항목별 분석 결과가 있는 기록(b33 이후)은
    그것을, 없는 옛 기록은 입력칸 글을 쉼표로 나눠 센다. 플래그(`KEY_FAVORITES_BACKFILLED`)로 한 번만 돌고,
    로컬 데이터를 지우면 플래그도 지워 다음 동기화 뒤 다시 채운다. 첫 분석과 겹쳐 두 번 세지 않도록
    `Mutex`로 한 줄로 세운다 (`FavoriteRepository.recordAnalysis`)
  - **"어제와 같게"**: 어제 같은 칸 텍스트를 항목 단위로 이어 붙인다. 어제 기록이 없으면 토스트
  - **더보기 시트**: 검색창에 친 글자와 똑같은 항목이 없으면 "○○ 추가" 줄이 생겨 저장과 동시에 선택된다.
    탭은 "이 끼니에 자주 / 전체 식사 / 고정만"(운동은 "자주 / 고정만"). 체크로 여러 개 골라 하단 버튼으로
    한 번에 넣는다. ★ 토글 = 고정, ✕ = 숨김(같은 이름을 다시 추가하면 풀린다)
  - Room 9 → 10 (`MIGRATION_9_10`, `favorites` 테이블 추가). 기존 테이블은 건드리지 않는다
  - 아직 기기(Room)에만 둔다. Firestore 동기화는 다음 단계
- `FavoriteRankTest` 추가 (정렬·이어 붙이기·중복 규칙)

## v1.8.8 (b36) — 2026-10-02

### 스토어 문구

사진 인식 하루 횟수 제한이 없어졌습니다. 갤러리에서 한 끼 사진을 여러 장(최대 5장) 골라 한 번에 인식할 수 있고, 월 결산 화면은 좌우로 넘겨 이전 달·다음 달을 바로 볼 수 있습니다.

### 상세 내역

- **앱 코드 변경 없음.** b34·b35와 같은 소스다. GitHub Actions 자동 배포(`deploy.yml`)가 Play 프로덕션까지
  실제로 올리는지 확인하는 첫 릴리스라 번호만 올렸다. 스토어 문구는 b34·b35 내용을 합쳐 다시 안내한다
- 이 버전부터 릴리스 절차가 바뀐다: main_qa에서 버전 올려 커밋 → 자동 생성된 PR 머지 → CI가 AAB를 만들어
  Play 프로덕션에 올리고, 출시 노트는 이 파일의 `### 스토어 문구`를 그대로 쓴다. 로컬에서 AAB를 만들어
  콘솔에 올리는 일은 더 하지 않는다 (README "자동 배포" 참고)

## v1.8.7 (b35) — 2026-10-02

### 스토어 문구

월 결산 화면에서 좌우로 넘기면 이전 달·다음 달로 바로 이동합니다. 상단 화살표로도 넘길 수 있습니다.

### 상세 내역

- **월 결산 좌우 넘기기** (`MonthReportScreen`)
  - `HorizontalPager`로 감쌌다. 범위는 가장 오래된 기록이 있는 달부터 이번 달까지, 빈 달도 빠뜨리지
    않고 이어진다(`monthRangeOf`). 빈 달은 "기록이 없습니다"만 보여준다. 미래 달은 뺀다
  - 상단에 ‹ › 버튼. 손가락으로 넘길 수 있다는 걸 모르는 사용자용. 끝 달에서는 비활성
  - 제목은 `currentPage`를 따라 손가락과 함께 바뀐다. 멈춘 뒤 바뀌면 어디로 가는지 안 보인다
  - **스크롤 위치는 달마다 따로**(`monthReportScrollStates`). 옆 달로 갔다 돌아와도 보던 자리가 남는다.
    상세에 갔다 돌아오면 들어올 때의 달이 아니라 **넘겨서 보던 달**(`monthReportShownMonth`)로 돌아간다.
    목록에서 다른 달 구분선으로 새로 열면(`monthReportEntryMonth` 비교) 전부 비우고 그 달 맨 위부터
  - 기록이 로딩되어 달 목록이 바뀌면 `key(months)`로 페이저를 다시 만든다. 번호가 밀려 다른 달을
    가리키는 것보다 한 번 다시 그리는 쪽이 낫다. 드문 일이다
  - 옆 달을 한 장 미리 그린다(`beyondViewportPageCount = 1`). 넘길 때 빈 화면이 비치지 않는다

## v1.8.6 (b34) — 2026-10-02

### 스토어 문구

갤러리에서 한 끼 사진을 여러 장(최대 5장) 한 번에 고를 수 있습니다. 반찬이나 접시를 따로 찍어둔 사진을 같이 고르면 한 끼로 묶어 메뉴를 읽습니다.
사진 인식 하루 횟수 제한이 없어졌습니다.

### 상세 내역

- **갤러리 다중 선택** (`DailyRecordScreen`, `MainViewModel.extractMealFromPhoto`, `GeminiManager`)
  - `PickVisualMedia` → `PickMultipleVisualMedia(maxItems = 5)`. 권한은 여전히 필요 없다
  - 고른 사진을 **한 요청에 묶어** 보낸다 (`MealPhotoRequest.images`). 장마다 따로 묻지 않는 이유는
    같은 끼니를 접시별로 찍은 사진이라 한 번에 봐야 겹치는 음식(같은 반찬이 두 장에 보임)을
    두 번 세지 않기 때문이다. 서버 호출도 한 번이라 매달린 호출 문제를 N배로 겪지 않는다
  - `image`에는 첫 장을 그대로 넣어 둔다. 서버가 먼저 배포되지 않아도 첫 장만으로는 동작한다
  - 읽지 못한 사진은 빼고 나머지로 진행한다. 전부 못 읽었을 때만 "사진을 읽지 못했어요"
  - 카메라 경로는 한 장짜리 목록으로 같은 함수를 탄다
- **사진 인식 횟수 제한 제거.** 서버 항목(아래 10/02) 참고. 앱에서는 `photo_limit_free` 문자열과
  구독 여부 분기를 지웠고, 429가 오면 "너무 많이 사용했어요. 내일 다시" 하나만 띄운다
- 서버가 먼저 배포되므로 **필수 업데이트 아님.** 구버전 앱은 한 장씩 보내던 대로 동작한다

## 서버 2026-10-02 — 사진 인식 횟수 제한 제거, 한 요청에 여러 장

앱 배포 불필요(제한 제거). 여러 장은 b34 앱부터. `functions/quota.js`, `functions/extractMeal.js`, `functions/labels.js`.

- **성공 횟수 상한(무료 3 / 구독 30, `todayPhotoCount`)을 없앴다.** 사진은 입력을 돕는 단계라
  마음껏 다시 찍을 수 있어야 하고, 전면 무료 개방 뒤로는 유료 관문으로서의 의미도 없었다
- 남긴 것은 **하루 시도 상한 300장**(`DAILY_PHOTO_ATTEMPT_LIMIT`) 하나다. 유료 관문이 아니라
  계정 탈취·스크립트로 하루 수천 장을 보내는 **비용 사고 방지선**이다. 사람이 닿을 높이가 아니다.
  성공 여부와 무관하게 세고 환불하지 않는다 (음식 아닌 사진으로 무한 호출을 끌어내는 걸 막는다)
  - 한 요청에 여러 장이면 **장수만큼** 센다. 토큰 비용이 장수에 비례하기 때문이다
  - `unlimited_users`(운영자)는 전처럼 상한 없음. `todayPhotoCount`는 콘솔 확인용으로 계속 센다
  - 그 밖의 방어는 그대로다: App Check(`enforceAppCheck`), 로그인 필수, 무료 등급 키의 분당·하루 한도
- `images[]`를 받는다. 최대 5장(`MAX_IMAGES`), 넘으면 앞 5장만. 없으면 예전처럼 `image` 하나.
  여러 장일 때 프롬프트에 "모두 같은 한 끼이니 겹쳐 보여도 한 번만 세라"를 덧붙인다.
  로그 `[extract] (N장)`으로 몇 장 들어왔는지 남긴다
- 429 안내 문구를 하나로 합쳤다 (`photoLimitReached`). "구독하면 더" 문구(`photoLimitFree`)는 삭제
- 테스트 `photo-quota.test.js` (상한 미만 통과·장수 합산·상한 초과 차단·무제한 계정·날짜 바뀜)

## v1.8.5 (b33) — 2026-09-28

### 스토어 문구

분석 결과에서 항목을 누르면 칼로리를 직접 고칠 수 있습니다. AI가 양을 잘못 잡았을 때 숫자만 바로잡으면 합계와 순칼로리가 바로 다시 계산됩니다. 고친 항목에는 AI가 냈던 값이 함께 남습니다.
비고에 적은 설명과 요청을 분석이 더 잘 따릅니다.

### 상세 내역

- **리포트 항목의 kcal을 사용자가 고칠 수 있다** (`AnalysisReportCard`, `AnalysisEdit`)
  - AI는 양을 자주 틀린다(파스타 600g처럼). 프롬프트를 조여도 한계가 있어, 사용자가 항목 하나를
    고치면 그날 숫자가 확실해지도록 했다. 정확도에 직접 효과가 있는 유일한 수단이다
  - 항목을 누르면 kcal 입력창이 뜬다. 이름은 못 고친다 — 항목 자체를 바꾸려면 입력을 고쳐
    다시 분석하는 게 맞다. 여기서 고치는 건 "양을 잘못 잡았다"를 바로잡는 것뿐
  - **서버에 다시 묻지 않는다.** 끼니 합계·섭취·소모·결산을 기기에서 다시 센다. 분석 횟수도 안 쓴다.
    끼니 탄단지는 항목별 값이 없어 그 끼니 kcal이 바뀐 비율대로 함께 움직인다 (근사)
  - 고친 항목은 굵게·기본색으로 표시하고 아래에 "AI 추정 ○○kcal"를 남긴다. 카드 위에 "✏️ 수정됨" 배지.
    다시 분석하면 고친 건 사라지고 새 결과가 기준이 된다
  - 집계 컬럼(끼니별 kcal·탄단지·netCalories)도 같이 바뀌므로 차트·월간 리포트·위젯이 고친 값을 본다
- **리포트를 텍스트가 아니라 구조(`AnalysisDetail`)에서 그린다.** 텍스트는 숫자 하나를 바꾸면 같은 글
  안의 합계와 어긋나서 못 쓴다. 서버 텍스트와 같은 순서·같은 문구를 앱 문자열로 옮겼다(ko·en)
  - 서버 `structured`에 끼니별 탄단지(`mealMacros`)·끼니 한줄평(`descriptions`)·총평(`evaluation`)을
    추가했다. `mealMacros.present`로 b33 이후 응답인지 가른다. **구버전 앱은 모르는 필드라 무시한다.**
    필수 업데이트 아님
  - b33 이전에 분석한 기록은 이 구조가 없어(`analysisDetail` null 또는 `isRenderable` false)
    예전처럼 텍스트를 그대로 보여준다. 고칠 수 있는 건 b33 이후 분석한 기록부터
  - 리포트 텍스트(`analysisResult`)는 계속 저장한다. 구버전 앱으로 같은 계정을 보면 그게 뜬다.
    고친 뒤에는 그 텍스트가 옛 숫자를 담고 있지만, 구버전을 위한 것이라 손대지 않는다
- **Room 9 (MIGRATION_8_9).** `analysisDetail TEXT`(구조 전체를 JSON 한 칸에)와
  `resultEdited INTEGER` 두 컬럼. 항목 개수와 무관하게 컬럼 수는 고정이다.
  Firestore에는 중첩 객체로 그대로 들어간다. 각 항목에 `aiKcal`을 저장 시점에 새겨둔다
  - `AnalysisDetail.isRenderable`·`AnalysisItem.isEdited`는 계산값이라 `@get:Exclude`로 Firestore에 안 쓴다
- **비고 반영 개선·Gemini 첫 호출 12초 상한**은 서버 항목(아래 9/28 두 건) 참고. 앱 변경 없음
- 단위 테스트 `AnalysisEditTest` 7건 (항목 수정, AI 값 보존, 탄단지 비율, 운동 수정, 범위 밖, 음수, 컬럼 반영)

## 서버 2026-09-28 — 매달린 Gemini 첫 호출을 12초에 끊는다

앱 배포 불필요. `functions/gemini.js`, `functions/analyzeDiet.js`.

- 평소 답은 2~4초에 오는데(9월 123건 중앙값 2.6초, 95%가 3.5초 안) 가끔 한 호출이 무응답으로
  매달리고, 상한이 25초라 그대로 25초를 날린 뒤 재시도했다. 04:34 실제로 31초가 걸렸다
- **첫 시도만 12초에 끊고**(`firstAttemptTimeoutMs`) 재시도부터는 25초를 그대로 둔다.
  16초 걸려 정상으로 온 답도 있어서(9/21) 전부 줄이면 그런 건이 실패로 간다.
  같은 상황이면 사용자 대기가 31초 → 16초쯤으로 준다. 사진 추출(extractMeal)은 손대지 않았다

## 서버 2026-09-28 — 비고에 적은 설명·요청이 무시되던 문제 수정

앱 배포 불필요. `functions/analyzeDiet.js`만 고쳤다.

- **원인**: 비고가 프롬프트에 `- 비고: ...` 한 줄로만 들어가고, 지침 어디에도 "비고를 어떻게
  반영하라"는 말이 없었다. lite 모델에 thinking까지 끈 상태라 항목 줄에 없는 말은 그냥 지나쳤다
- **비고 반영 지침(0-1)을 추가.** 비고는 항목 옆에 적은 것과 같은 힘을 갖고, 계산 전에 먼저 읽어
  어느 항목에 대한 말인지 찾아 반영하라고 못박았다. 계산 요청이면 따르되 서버가 계산하는 것
  (개수 곱셈·몫 나눗셈·운동 칼로리)은 비고로도 못 바꾼다
- **응답 JSON에 `remarkApplied` 칸 추가.** 모델이 비고를 어디에 어떻게 반영했는지 한 줄 적는다.
  사용자에게는 안 나가고 `[remark]` 로그로만 남긴다. 비고를 적었는데 이 칸이 비면 경고가 찍힌다.
  칸을 채우게 하는 것 자체가 비고를 읽게 만드는 효과도 있다
- 비고가 비어 있으면 `(없음)`으로 넘긴다. 빈 채로 나가면 다음 줄을 비고로 읽는 일이 있어서다

## v1.8.4 (b32) — 2026-09-09

b30은 스토어에 올리기 전에 오늘 화면 스와이프가 추가되어 번호만 넘겼다.
b31은 스토어에서 이미 쓰인 번호라 카메라 무음·줌과 스플래시 정리를 더해 b32로 나간다.

### 스토어 문구

음식 사진을 앱 안에서 바로 찍습니다. 셔터음이 나지 않고, 손가락으로 벌리거나 줌 바를 끌어 확대할 수 있습니다.
정산 상세 화면에서 좌우로 밀면 전날·다음날 기록으로 바로 넘어갑니다.
앱 첫 화면은 처음 켤 때만 나오고, 잠깐 나갔다 다시 들어올 때는 바로 열립니다.

### 상세 내역

- **음식 사진을 앱 내 CameraX 카메라로 촬영** (`MealCameraScreen`)
  - 시스템 카메라 앱을 인텐트로 띄우면 셔터음을 끌 수 없어(국내 단말은 무음 모드에서도 강제)
    CameraX로 직접 캡처한다. 소리는 앱이 재생할 때만 나므로 아무 소리도 내지 않는다.
    일부 삼성 국내 모델은 펌웨어에서 강제해 서드파티 앱도 소리가 날 수 있다
  - CAMERA 권한을 매니페스트에 선언하고 카메라를 고를 때 런타임으로 요청한다.
    거부하면 갤러리는 계속 쓸 수 있다는 토스트만 띄운다. `uses-feature`는 required=false
  - 두 손가락 핀치와 좌우로 끄는 줌 바(linearZoom 0~1) 두 가지로 줌. 현재 배율을 "1.0x"로 표시
  - 사진은 캐시의 임시 파일(`meal_photos/capture.jpg`)에만 쓰고 갤러리에는 저장하지 않는다.
    인식이 끝나면 기존대로 지운다. 인식 로직에는 FileProvider URI로 넘겨 갤러리 사진과 같은 경로를 탄다
  - 의존성: camera-core / camera-camera2 / camera-lifecycle / camera-view 1.4.2
- **스플래시는 콜드 스타트에만** (`MainActivity.splashShownInProcess`)
  - 스플래시는 아무것도 기다리지 않는 순수 연출이라(로그인 상태·기록은 즉시 준비됨) 자주 나오면 성가시다.
    프로세스 단위 플래그를 두어 뒤로가기로 닫았다가 곧 다시 열면 건너뛴다.
    회전(saveable)·위젯 진입(pendingRoute)은 기존대로 건너뛴다. 프로세스가 죽으면 다시 나온다
- **정산 상세 화면 좌우 스와이프** (`DailyRecordScreen.onSwipeDate`)
  - 왼쪽으로 밀면 다음날, 오른쪽으로 밀면 전날. 본문이 손가락을 따라 밀리며 옅어지고,
    화면 폭의 1/4을 넘기면 그 방향으로 빠져나간 뒤 새 날짜가 반대쪽에서 들어온다
  - 오늘 이후로는 넘어가지 않는다. 분석 중에는 받지 않는다
  - `MainActivity`에서는 backStack에 쌓지 않고 현재 칸의 날짜만 바꾼다. 여러 날을 넘긴 뒤
    뒤로가기를 눌러도 하나씩 되짚지 않고 들어온 화면으로 바로 돌아간다
  - 오늘의 정산 입력 화면(위젯·홈 버튼으로 들어온 오늘)에서도 오른쪽으로 밀면 어제가
    상세 화면으로 열린다. 왼쪽은 오늘 이후라 막힌다
- **위젯으로 들어올 때 스플래시 생략** (`MainActivity`)
  - 인텐트에 열 화면 이름(`EXTRA_ROUTE`)이 실려 오면 스플래시 표시 초기값을 false로 둔다

---

## v1.8.1 (b29) — 2026-09-03

### 스토어 문구

앱을 켤 때 나오는 첫 화면을 새로 꾸몄습니다.
신체 정보가 없는 상태에서 분석 버튼을 누르면 앱이 멈추던 문제를 고쳤습니다.

### 상세 내역

- **애니메이션 스플래시 추가** (`ui/view/SplashScreen.kt`)
  - 앱을 켜면 연보라 배경 위에 빛 덩어리가 떠다니고, 링이 그려진 뒤 안쪽 막대 세 개가 자라고,
    제목이 한 글자씩 떠오른 다음 전체가 사라지며 원래 화면으로 이어진다. 3초 남짓
  - `MainActivity`에서 Scaffold 위에 덮는다. 화면 회전으로 액티비티가 다시 만들어져도
    또 나오지 않도록 `rememberSaveable`. 업데이트 안내 대화상자는 스플래시가 끝난 뒤에만 띄운다
  - 색은 앱 테마(다이나믹 컬러)와 무관하게 고정. 라이트/다크 어느 쪽이든 같은 첫 화면
  - 안드로이드 12 이상의 시스템 스플래시(`values-v31/themes.xml`)는 끌 수 없으므로
    아이콘을 투명으로 두고 배경색을 스플래시 상단색과 맞춰 아이콘 없이 곧장 이어지게 했다
- **로컬 프로필이 없을 때 나던 NPE를 막았다** (`UserProfileDao.getProfile`)
  - 반환형이 `UserProfileEntity`(non-null)였는데 Room이 만든 코드는 행이 없으면 그대로
    null을 돌려준다. 호출부는 그걸 모르고 곧장 뒤지므로 **분석 버튼 한 번에 앱이 죽는다**
  - 행이 없을 수 있는 자리는 실제로 있다 — `checkProfile`이 네트워크 오류로 실패하면
    로컬 행이 없는 채로 화면이 뜬다. 같은 파일 안에서도 어떤 호출부는 `?.`로 받고
    어떤 호출부는 그냥 받고 있었다. 반환형을 `?`로 바꿔 세 자리를 정리했다
  - 분석(`analyzeAndFinalize`): 신체 정보 없이 보내면 키·체중이 0으로 나가
    기초대사량이 엉뚱하게 잡힌다. **그럴듯한 거짓 리포트가 저장되는 쪽이 더 나쁘므로**
    멈추고 신체 정보 입력 화면을 다시 띄운다
  - 한도 사전 확인(`checkAndAnalyze`): 프로필이 없으면 막지 않는다.
    진짜 초과라면 어차피 서버가 429로 거절한다 (기존 "확인 실패 시 막지 않는다"와 같은 원칙)
  - 프로필 수정(`updateProfile`): 로컬 행이 없으면 새로 만든다.
    방금 서버에 쓴 값이 그대로 있으니 지금 만들어도 서버와 어긋나지 않는다

---

## v1.8.0 (b28) — 2026-08-27

### 스토어 문구

이번 버전부터 모든 기능을 무료로 쓸 수 있습니다.
식단 분석 하루 3회 제한이 없어졌고, 사진 인식도 하루 30회까지 쓸 수 있습니다.
분석을 마치면 남은 횟수 대신 완료 안내만 보여줍니다.

### 상세 내역

- **분석 완료 문구가 서버 정책을 따라간다** (`MainViewModel.analyzeAndFinalize`)
  - 무료 개방 중인데 "오늘 5/3회 분석했습니다"가 나왔다. 문자열에 3이 박혀 있어서다
  - `onSuccess`가 횟수 하나 대신 서버가 준 사용량(`AnalysisUsage`)을 통째로 받는다.
    `unlimited`이면 횟수를 말하지 않고 "분석 및 저장이 완료되었습니다"만 띄운다
  - 한도가 있는 상태로 되돌아가면 `%1$d/%2$d`에 서버가 준 한도가 들어간다.
    **앱을 다시 올리지 않아도** 서버 스위치 하나로 문구가 같이 돌아온다는 것이 요점이다
  - 한도 초과 안내도 같은 이유로 서버가 준 한도를 쓴다 (예전에는 "(3회)" 고정)
- **분석 버튼을 눌러도 몇 초 동안 아무 반응이 없던 것 수정** (`MainViewModel.checkAndAnalyze`)
  - 진행 표시(`analyzing`)를 `analyzeAndFinalize` 안에서 켜고 있었다. 그런데 버튼이 부르는 건
    `checkAndAnalyze`이고, 거기서 거기까지 오는 길에 **네트워크 왕복이 최소 한 번** 있다 —
    무제한 여부(Firestore 읽기), 구독 상태(Play Billing 조회), 무료 사용자면 서버 횟수 확인까지
  - 그동안 버튼도 그대로고 프로그레스바도 없어서 **눌린 건지 알 수가 없었다.**
    회선이 느리거나 Billing이 콜드 스타트면 5~6초씩 비었다. 그 사이 또 누르게 된다
  - 켜는 자리를 **누른 즉시**로 당겼다. 대신 중간에 빠져나가는 길에서 **반드시 꺼야 한다** —
    빠뜨리면 버튼이 "분석 중"에 갇혀 다시 누를 수 없다. 빠져나가는 길은 셋이다:
    한도 초과로 구독 창을 띄울 때, 사전 확인이 예외로 끝날 때, 로그인 상태가 아닐 때

---

## 서버 2026-08-27 — 전체 무료 개방 (되돌릴 수 있음)

앱 배포 불필요. 배포하는 순간 **이미 설치된 모든 버전이 무료**가 된다.

- **`functions/quota.js`의 `FREE_FOR_ALL` 하나로 켜고 끈다.** 되돌리려면 `false`로 바꾸고
  `firebase deploy --only functions`. 앱은 손대지 않으므로 구버전까지 함께 되돌아간다
  - 분석: 구독 여부를 보지 않고 하루 `FREE_MODE_ANALYSIS_LIMIT`(30)회.
    사진: 모두에게 구독자 한도(30회). 시도 상한(50회)은 그대로 둔다
  - **무제한이 아니라 상한을 옮긴 것**이다. Gemini 호출은 건당 비용이라 계정 하나가
    스크립트로 수천 번 부르면 요금이 그대로 나온다. 사람이 닿을 일 없는 높이로만 열었다
- **무료 기간 사용량은 `freeModeAnalysisCount`에 따로 적고, `todayAnalysisCount`는 0으로 눌러둔다.**
  이미 설치된 앱은 서버 응답과 무관하게 그 필드가 3에 닿으면 **스스로 결제창을 띄운다**
  (`MainViewModel.checkAndAnalyze` → `isOverDailyLimitOnServer`). 여기가 이 변경의 핵심이다 —
  덕분에 앱을 새로 올리지 않아도 결제창이 사라진다
  - 분석 실패 환불(`refundAnalysis`)도 무료 기간에는 `freeModeAnalysisCount`를 되돌린다.
    원래 필드를 건드리면 0으로 눌러둔 값이 흐트러져 구버전 앱에 결제창이 뜬다
- 사진 한도 안내의 `paid`를 무료 기간에는 항상 true로 보낸다. 결제가 없는 기간에
  "구독하면 30회" 안내를 내보내지 않으려는 것
- `test/free-mode.test.js` — **스위치를 끈 상태에서도 통과하도록** 두 갈래를 모두 검증한다.
  되돌린 뒤 테스트가 깨지면 되돌리기를 망설이게 된다
- 홈페이지(`hosting/index.html`)의 이용권 이벤트 안내도 무료 안내로 교체.
  스위치를 되돌릴 때 **같이 되돌려야 한다** (HTML 주석으로 적어 둠)
- Play Console의 구독 상품은 그대로 살아 있다. 앱에서 결제창이 열릴 길은 없지만
  **기존 구독자에게는 계속 청구된다** — 정지 여부는 따로 판단할 것

---

## 서버 2026-08-18 — 콤마 항목 구분을 서버가 한다

앱 배포 불필요. 앱은 지금처럼 통짜 문자열을 보내고, 서버가 프롬프트 직전에 나눈다.

- **콤마로 이어 적은 항목을 모델이 매번 다르게 갈랐다.** 통짜 문자열을 주고 경계를
  추측하게 시키던 것을, 서버가 나눠 **번호 붙은 줄**로 넘긴다 (`splitInput.js`) —
  운동·나눗셈·곱셈과 같은 수순. 쪼개기는 결정적인 일이라 코드가 한다
  - 경계가 아닌 콤마 둘은 안 자른다: 숫자 사이 자릿수 표기("1,000ml"),
    괄호 안 부연 설명("반반치킨 (양념, 후라이드)", 사진 추출의 "(개당 30g 171kcal)")
  - 전각 콤마·모점·줄바꿈도 경계로 취급. 안 닫힌 괄호는 줄바꿈에서 끊어
    뒷줄의 콤마까지 삼키지 않게 했다
- 프롬프트 지침 0번으로 **"줄 하나가 항목 하나, 경계를 다시 긋지 말 것"**을 추가.
  다만 서술의 **뜻은 줄을 넘을 수 있다** — "피자 한 판, 치킨 3명이서 나눠먹음"에서
  뜻이 피자에도 미치면 두 항목 모두에 sharedBy를 담으라고 명시
  - "여러 가지를 함께 먹었으면 나누어 계산" 규칙은 그대로다. 금지는 줄끼리
    합치거나 경계를 옮기는 것뿐
- 계약 테스트 `splitInput.test.js` 11개. 한계도 적어 둔다 — "치킨, 양념반 후라이드반"처럼
  설명을 콤마로 이은 것은 글자만으로 구분할 수 없어 두 항목으로 갈린다
  (통짜로 주던 예전에도 모델이 똑같이 헷갈리던 입력이다)

## 서버 2026-08-18 — 나눠 먹은 항목의 이름 속 수량도 사용자 몫으로 바꾼다

앱 배포 불필요. 8-14 건의 후속.

- **kcal은 몫(1050)인데 이름은 전체("치킨 2마리 1800g")로 남아** "내가 먹은 건
  0.5마리인데 왜 2마리냐"가 됐다. 서버가 나누면서 이름 속 수량도 몫으로 바꾼다
  (`scaleName`) — "치킨 0.5마리 450g (1/4)"
  - 중량(g·ml)은 반올림, kg·L는 소수 둘째 자리까지 살린다 (수박 1.2kg ÷3 → 0.4kg)
  - 개수 단위에는 인분·공기·그릇처럼 끼니를 세는 단위도 포함 — 몫으로 바꿀 때는 모두 양이다
- **unitKcal을 전체÷개수로 거꾸로 만드는 것을 지시로 금지했다.** 한 단위만 먹었을 때의
  열량이어야 하고, 적힌 개수와 무관해야 한다고 못 박음
  - 계산이 이미 맞아도 [calc] 로그를 남기게 바꿨다 — 정말 한 단위 값을 준 것인지
    역산으로 맞춘 것인지 로그로 가려야 해서
  - units·unitKcal 중 하나만 온 항목은 "단위정보 불완전"으로 남긴다

## 서버 2026-08-14 — 개수로 적은 양이 무시되던 문제 수정 (치킨 2마리 → 1마리)

앱 배포 불필요. `analyzeDiet` 프롬프트만 고쳤다.

- **"4명이서 치킨 2마리"가 요청마다 1마리 1000g 2100 / 2마리 700g 1500 / 1마리 800g 1500으로
  제멋대로 나왔다.** 2마리 그대로도, 4로 나눈 몫(0.5마리)도 아닌, 어느 계산에서도
  나올 수 없는 개수를 지어냈다
- 원인은 둘이 겹쳤다
  - **재추정 금지 규칙이 단위를 나열하고 있었다** (`ml·g·인분·공기처럼`). 이 프롬프트가
    다른 규칙마다 "나열하면 나열된 것만 지킨다"고 일부러 나열을 피하는데 이 규칙만
    나열식이라, 마리 같은 개수 단위가 규칙 밖으로 샜다. 나열을 빼고
    **"수량으로 적혀 있으면 단위가 무엇이든 해당, 사용자가 양을 정했는가만 보라"**로 바꿨다
  - **개수 규칙과 나눠 먹기 규칙이 만났을 때 순서가 없었다.** 개수는 사용자가 정한 값이니
    지키라는 규칙과 몫만 계산하라는 규칙 사이에서, 모델이 둘 다 어중간하게 반영했다.
    **곱하고(개수 × 한 단위) → 나누기(사람 수)** 순서를 명시하고, 이름에는 나눈 몫을
    그대로 적으라고 했다 ("치킨 0.5마리 500g")
- 한 단위의 양은 개수와 무관하게 같아야 한다는 것도 못 박았다.
  1마리를 1000g으로 잡아놓고 2마리를 700g으로 잡는 것이 실제로 나왔다
- 순서를 명시하자 이번에는 **나눈 몫(0.5마리)에 적힌 개수를 또 곱해 "0.5마리 ×2 2100kcal"**이
  나왔다. 개수 규칙과 나눠 먹기 규칙이 겹쳐 적용된 것. **곱하기와 나누기는 각각 정확히 한 번,
  나눈 몫이 최종값**이고 이름에 ×2 같은 배수 표기를 붙이지 말라고 못 박았다
- 그래도 **이름만 몫(0.5마리 500g)이고 kcal은 2100인 채**로 나와서, 프롬프트 수정을 접고
  **나눗셈을 서버로 가져왔다** (`shareItems.js`). 운동 칼로리(exerciseCalc)와 같은 수순 —
  thinkingLevel minimal에서 다단계 산수를 시키면 모델은 식을 풀지 않고 아무 값이나 낸다
  - 모델은 판단만 담는다: kcal에 나누기 전 **전체 열량**, "sharedBy"에 나눠 먹은 사람 수,
    똑같이 나누지 않았으면 "myShare"에 사용자 몫의 비율(0.6 등)
  - 서버가 몫으로 나누고 이름에 "(1/4)"·"(60%)"를 붙인다 (×2처럼 번역 불필요).
    끼니 calories는 항목 합으로 다시 세우고, macros는 줄어든 비율만큼 깎는다
  - 100g당 검산은 나누기 **전에** 잡는다. 이름의 중량은 전체인데 kcal만 몫이 되면
    나눠 먹은 항목마다 "낮다"는 거짓 경고가 찍히기 때문
  - 0.5마리 ×2는 모델 잘못이 아니었을 수 있다 — 몫을 두 줄로 내보낸 것을
    mergeItems의 같은-메뉴 병합이 도로 합쳐 ×2를 붙인 정황. 서버가 나누면 이 경로도 안전하다
- 나눗셈을 옮기자 이번에는 **곱셈이 빠진 전체**가 왔다 (1마리는 2100으로 잡으면서
  2마리 전체를 2400으로). 처음부터 모든 실패가 같은 뿌리였다 —
  **개수가 몇이든 한 단위 값 근처의 총합**을 낸다. 곱셈도 서버로 가져갔다
  - 모델은 "units"(적힌 개수)와 "unitKcal"(한 단위의 열량)만 담는다.
    서버가 전체(unitKcal × units) → 몫(÷ sharedBy) 순서로 계산한다 (`settleItemKcal`)
  - 로그 [calc]에 계산 과정이 그대로 남는다 ("치킨 2마리: 2400 → 2100 ×2 = 4200 → 1/4 = 1050")
  - 계약 테스트를 `shareItems.test.js`에 몰아 뒀다 (18개)

## 서버 2026-08-10 — 사진에 영양성분표가 보이면 읽어서 그 열량을 쓴다

앱 배포 불필요. **앱은 `response.text`만 읽으므로**(`GeminiManager.kt`) 손댈 곳이 없다.

- **모델이 제일 못하는 자리에 인쇄된 정답이 붙어 있다.** 브랜드 가공식품이 계속 틀렸는데
  (`LOTTE 씨리얼 초코`가 42g→40kcal, 80g→260kcal), **하필 성분표가 붙어 있는 게
  정확히 그 가공식품들이다.** 눈대중이 필요 없는 항목이었던 것

- 죽어 있는 바코드 경로(`바코드 → C005 → 영양성분DB`)를 **우회한다.** C005는 `sample` 키로도
  500을 뱉는 식약처 서버 문제라 손쓸 수가 없다. 성분표를 직접 읽으면 그 체인이 통째로 필요 없다

- **읽은 값이 분석까지 살아가게 하는 것이 이번 작업의 핵심이다**
  - `extractMeal`의 `items[].kcal`은 **거기서 끝나고 분석에 안 쓰인다.** 앱은 `text`만 보고
    입력창을 채우고, `analyzeDiet`은 그 텍스트만 받는다. 읽어놓고 안 적으면 그냥 버려진다
  - 그래서 성분표에서 읽었을 때만 **텍스트에 열량을 함께 적는다**
    (`"씨리얼 초코 80g 400kcal"`, 개수가 잡히면 `"초코파이 1개 (개당 39g 171kcal)"`)
  - `analyzeDiet`에는 **"열량이 적혀 있으면 그 숫자를 그대로 쓰고 다시 계산하지 말라"**를 넣었다.
    값이 예상과 달라도 올리거나 깎지 말라고 못 박았다 — 그 판단이 틀려서 생긴 문제다
  - 이 규칙은 **사용자가 칼로리를 직접 타이핑한 경우에도 걸린다.** 지금까지는 무시됐다

- **눈대중으로 낸 kcal은 절대 텍스트에 안 적는다** (`extractItems.js`)
  - 이게 새면 `analyzeDiet`이 모델의 추측을 포장에 인쇄된 값처럼 믿는다.
    성분표를 읽었을 때만 `kcalFromLabel`이 서고, **정확히 `true`일 때만** 인정한다
    (모델이 `"true"` 문자열이나 `1`을 보내는 일이 있어 느슨하게 받으면 추측이 섞인다)
  - 열량이 0이면 읽은 값으로 보지 않는다. 0kcal은 읽은 게 아니라 못 읽은 것이다
  - 이 계약이 이 기능에서 제일 중요해서 **테스트를 그쪽에 몰아 뒀다** (`extractItems.test.js`)

- **모델은 숫자만 읽고, 곱셈은 코드가 한다**
  - 모델이 채우는 것은 셋뿐이다 — `label.kcal`(성분표 열량), `label.basisAmount`(무엇 얼마당),
    `eatenAmount`(먹은 양). `500 × 80 ÷ 100`은 서버가 한다
  - 모델에게 셈까지 시키지 않는 이유는 **씨리얼 중량을 42g/30g/80g으로 오락가락했고
    우유 200ml을 70~160으로 냈기** 때문이다. 읽는 것과 세는 것을 나눠 셈은 틀릴 수 없게 했다
  - 기준과 먹은 양의 **단위가 같기만 하면 비율에서 약분된다.** g·ml을 나눠 다룰 필요가 없다
  - 방어선: 양이 1~5000 밖이면 자릿수를 잘못 읽은 것으로 보고 버린다.
    한 항목이 5000kcal을 넘어도 버린다(기준을 `1g`으로 읽으면 이렇게 된다).
    **`0kcal`은 통과시킨다** — 제로 음료의 정상값이라 못 읽은 것과 구분해야 한다

- **기준(무엇 몇 g당)을 반드시 같이 읽게 했다**
  - 성분표 기준은 제품마다 다르다 — `100g당` / `1회 제공량(30g)당` / `총 내용량(80g)당`
  - **이걸 헷갈리면 `Z10500` 때와 똑같은 사고가 난다.** 닭강정 1마리가 184g 포장으로
    계산되던 그 문제다. 1회 제공량을 봉지 전체로 착각하면 실제의 절반도 안 나온다
  - 기준이 확실하지 않으면 `label`을 null로 두게 했다.
    **기준을 잘못 잡은 값은 눈대중보다 나쁘다** — 몇 배씩 틀린다

- **N개입 포장은 1개만 먹은 것으로 잡는다**
  - 실제로 1분 사이에 정반대로 갈렸다. **규칙이 없어 매번 새로 판단했다**

    ```
    제로 초코파이 336g (28g x 12봉)     1320*(110/28×336)   ← 12봉 다 먹은 걸로
    오리온 초코파이 468g (39g x 12봉지)  171*(171/39×39)     ← 1봉만 먹은 걸로
    ```
  - **답이 사진에 없다.** 박스 사진만으로는 한 개를 먹었는지 열둘을 먹었는지 알 수 없다.
    어떤 규칙을 정해도 가끔 틀리므로, **가정한 개수가 화면에 보이게** 하는 쪽을 골랐다
  - 진짜 문제는 1을 고른 게 아니라 **이름에 `468g`이라 써놓고 39g치 열량을 붙인 것**이었다.
    어느 쪽으로 읽어도 모순인 줄이다. `amount`와 `eatenAmount`는 언제나 같은 양을 가리켜야 한다
  - 적게 잡는 쪽이 기본인 게 걸리긴 한다(덜 세는 건 조용히 틀리는 방향이다).
    그래도 12개들이를 통째로 먹는 일은 드물어서, 반대로 하면 대부분의 날에 2,000kcal씩 과다 계상된다.
    **화면에 `1개`라고 적혀 있으면 고칠 근거라도 보인다**는 것이 이 선택의 요지다

- **개수가 잡히는 항목은 열량도 중량도 개당으로 적는다** (`"초코파이 1개 (개당 39g 171kcal)"`)
  - 총합을 적으면 사용자가 `1개`를 `3개`로 고쳐도 숫자가 그대로다.
    `analyzeDiet`이 적힌 kcal을 그대로 쓰라는 지시를 받기 때문이다.
    **개당으로 적으면 개수만 고쳐도 열량과 중량이 함께 따라온다**
  - `analyzeDiet`에 "개당(each)이 붙어 있으면 개수를 곱하라"를 넣었다.
    괄호 안의 중량도 곱해야 한다는 것과, **개당이 없는 그냥 `400kcal`은 이미 총합이니
    곱하지 말라**는 것도 함께 적었다. 두 형식이 섞여 들어간다
  - 개당 중량은 문자열이 아니라 **`eatenAmount`를 개수로 나눠 낸다.**
    적힌 순서만으로는 총량인지 개당인지 알 수 없다 —
    `"3개 117g"`은 117이 총량이고 `"500mL 2캔"`은 500이 이미 개당이다.
    총량을 나누면 둘 다 맞는다(`117/3=39`, `1000/2=500`)
  - 개수로 세지 않는 것(`치토스 82g`, `우유 200ml`)은 총량 그대로다. "개당"이 의미가 없다
  - 개수 단위에 **`회`를 빠뜨렸다가 로그에서 잡았다.** 성분표의 "1회 제공량"을 그대로 옮겨
    `해태 오예스 1회 30g`으로 나오는데, `회`가 목록에 없어 그 항목만 개당 표기가 안 붙었다.
    `3회`로 고쳐도 열량이 그대로였을 것이다 (`servings`도 함께 넣었다)

- **3번 지시가 5번 지시를 이기고 있었다** (오예스가 계속 봉지 전체로 나가던 문제)

  ```
  03:45:58  해태 오예스 180g              900*(150/30×180)   ← 고치기 전
  03:46:19  해태 오예스 180 g             900*(150/30×180)
  03:47:17  해태 오예스 미니 192g          960*(150/30×192)
  03:52:47  해태 오예스 미니 1개 30g        150*(150/30×30)    ← 고친 뒤
  ```
  - 3번은 *"포장에 인쇄된 용량을 그대로 옮기고, 그게 **우선**"*이라 하고
    5번은 *"N개입은 1개로 잡아라"*라고 한다. 오예스 봉지에 `총 내용량 180g`이 찍혀 있어
    **정면으로 부딪쳤고, "우선"이라는 말이 붙은 3번이 이겼다**
  - 3번은 원래 **한 개짜리 포장**(캔 500mL, 봉지 90g)을 두고 쓴 것이다.
    5번을 넣으면서 여러 개들이에서 충돌한다는 걸 못 봤다
  - 3번에 예외를 명시해 둘이 같은 말을 하게 했다.
    세 번 연속 틀리던 것이 고친 직후 바로 `1개 30g`으로 돌아섰다

- **`wholePackGuess`** — `eatenAmount`가 `basisAmount`의 정수배면 로그에 남긴다
  (`180 = 30 × 6`). N개입을 통째로 센 신호다
  - `amount`에 개수를 적었으면(`3개 117g`) 안 잡는다. 밝히고 센 것은 규칙 위반이 아니다
  - 값은 고치지 않는다. 정말 다 먹었을 수도 있다
  - **구멍이 있다** — 위 로그의 `192g`은 `192÷30=6.4`라 정수배가 아니어서 못 잡는다.
    `amountMismatch`도 `amount`와 `eatenAmount`가 둘 다 192라 안 걸린다.
    **기준과 포장이 정수배로 맞는 제품에서만 작동한다.** 넓히면
    `100g당` 기준으로 250g 먹은 정상 케이스까지 걸려 로그가 시끄러워져 이대로 뒀다
  - `"개당"`은 언어별 낱말이라 `labels.js`에 뒀다 (ko `개당` / en `each`)

- **로그 두 줄로 확인한다**
  - `[extract]`에 성분표에서 읽은 항목은 `*`와 근거를 붙인다 —
    `LOTTE 씨리얼 초코 80g 400*(500/100×80)`. 괄호 안이 `열량/기준×먹은양`이라
    **기준이 30인지 100인지 400인지 눈으로 가릴 수 있다**
  - `[extract-warn]`은 `amount`에 적은 양과 `eatenAmount`가 어긋난 줄을 잡는다.
    프롬프트로도 막아뒀지만 **지시는 지켜지는지 확인할 방법이 없어서** 코드로 잰다
    (아메리카노 때 프롬프트만 믿었다가 중량 표기가 통째로 사라진 걸 이틀 뒤에 발견했다)
  - 값은 고치지 않는다. 사용자가 정말 한 개만 먹었을 수도 있고 그건 우리가 알 수 없다
  - 적게 잡은 쪽만 본다. `500mL 2캔`처럼 여러 개를 먹어 더 큰 것은 정상이다

- **`[kcal]` 검사는 성분표에서 읽은 값을 건너뛴다**
  - 입력에 `400kcal`처럼 적혀 있던 값은 범주 밴드로 재지 않는다.
    **인쇄된 값이 내 어림 밴드보다 정확하다**
  - 다만 **100g당 900 초과는 그대로 건다.** 그건 제품 특성이 아니라 잘못 읽었다는 뜻이다

## 서버 2026-08-07 (4) — 중량 표기가 사라지던 문제 수정 + 양이 명시된 항목은 재추정 금지

앱 배포 불필요. 배포 즉시 모든 버전에 적용된다.

- **(2)에서 넣은 브랜드 금지 지시가 중량 표기까지 막고 있었다**
  - 같은 식단을 세 번 돌린 로그다. 중량이 사라진 시점이 (2) 배포와 정확히 겹친다

    ```
    배포1  바나나 150g / 우유 200ml / 닭가슴살 100g / 닭강정 400g /
           핫바 80g / 치토스 82g / 칸쵸 43g / 씨리얼 30g      → 9개 중 8개
    배포2  얼린 바나나 / 우유 200ml / 닭가슴살 1개 / 닭강정 0.5마리 /
           핫바 1개 / 치토스 82g / 칸쵸 1개 / 씨리얼           → 9개 중 2개
    ```
  - 원인은 *"항목 이름도 그대로 두십시오"*라는 문장이다. **가게 이름만 붙이지 말라는
    뜻이었는데 범위가 너무 넓어** 모델이 중량까지 안 붙이는 쪽으로 받아들였다
  - **금지 대상을 가게·브랜드 이름으로 좁혔고**, 중량은 오히려 적으라고 못 박았다
  - 이 때문에 (3)에서 넣은 `[kcal]` 경고가 **사실상 눈이 멀어 있었다.** 중량이 있어야
    100g당 값을 재는데 항목 대부분에 중량이 없었다

- **[중량 표기] 항목을 새로 뒀다** — 이전에는 금액·인원수를 적은 경우에만 g을 적게 했는데,
  이제 **모든 항목**에 적게 한다. 2번의 단계별 사고에서 어차피 예상 중량을 정하고 계산하므로
  새로 지어내는 것이 아니라 그 값을 그대로 적으면 된다.
  안 적으면 사용자는 양을 잘못 잡은 것인지 열량을 잘못 잡은 것인지 구분할 수 없다

- **양이 명시된 항목은 재추정하지 말라고 넣었다**
  - `우유 200ml`이 **105 / 120 / 125 / 160**으로 매번 다르게 나왔다.
    양이 완전히 지정된, 답이 하나뿐인 항목이다
  - **(1)에서 `temperature`를 0.4 → 0.1로 내린 것으로는 안 잡혔다.**
    이전이 70~150, 이후가 105~160으로 거의 그대로다. 원인이 표집 폭이 아니었던 것이다
  - 프롬프트로 옮겼다. 답이 하나뿐인 항목은 표준 성분표 값을 그대로 환산하고,
    같은 입력에 같은 숫자가 나와야 하며, 흔들리면 **추세를 볼 수 없게 되므로
    값이 조금 틀리는 것보다 나쁘다**고 적었다

## 서버 2026-08-07 (3) — 100g당 열량이 상식 밖이면 로그에 경고

앱 배포 불필요. 배포 즉시 모든 버전에 적용된다.

- DB 보정을 뺀 뒤로 **모델이 틀려도 알아챌 방법이 없어졌다.** 씨리얼이 42g에 40kcal로
  나간 것을 로그를 눈으로 훑다가 발견했다. 그물을 하나 놔둔다 (`kcalCheck.js`)

- **숫자는 절대 고치지 않는다. `console.warn`으로 남기기만 한다.**
  잘못 짚어도 로그 한 줄이 늘 뿐이지만, 값을 고치는 순간 식약처 DB 보정과 똑같은
  실패로 간다 — 맞을 때 얻는 것보다 틀릴 때 잃는 게 큰 구조다

- **기준은 둘뿐이고, 음식별 정답을 아는 게 아니라 100g당 값이 가능한지만 본다**
  - **100g당 900 초과** — 순수 지방이 900이다. 어떤 음식도 넘을 수 없어 오탐이
    원리적으로 불가능하다. 모든 항목에 건다 (과대추정만 잡힌다)
  - **범주 밴드** — 100g당 값이 좁게 몰린 것만.
    과자류 350~650 / 견과류 450~750 / 유지류 650~950
  - **밥·국·고기·과일은 일부러 뺐다.** 실제 로그에서 우유가 35~75, 닭강정이 190~200,
    핫바가 150~188로 폭이 넓다. 여기에 기준을 두면 멀쩡한 값이 매번 걸리고,
    시끄러운 로그는 결국 아무도 안 본다
  - 이름에 **중량이 적혀 있을 때만** 잰다. `아메리카노 1잔`은 100g당 값을 낼 수 없다

- **과자류 하한 350의 근거** — 처음에 300으로 뒀더니 씨리얼 30g 90kcal(= 정확히 300)이
  딱 걸쳐서 빠져나갔다. 380 위로 올리면 콘플레이크(100g당 380)가 매번 걸린다.
  **350~380 사이가 쓸 수 있는 폭 전부다**

- **실제 로그 22건으로 맞춰봤다** — 틀린 2건(씨리얼)만 걸리고 멀쩡한 20건은 다 통과했다

- **한계** — 범주 이름이 안 붙으면 못 잡는다. `LOTTE 칸쵸 Choco 43g`은 "과자"라는 말이
  없어 검사 자체가 안 된다(마침 512로 맞게 나왔을 뿐이다). 못 잡는 경우가 잡는 경우보다
  많을 것이다. **칼로리가 맞는지 검사하는 장치가 아니라, 대놓고 어긋난 것이 눈에 띄게
  만드는 그물이다**

## 서버 2026-08-07 (2) — 안 적은 브랜드가 메뉴 이름에 붙던 문제 수정

앱 배포 불필요. 배포 즉시 모든 버전에 적용된다.

- **바로 위 배포에서 생긴 문제다.** `아메리카노`라고만 적었는데
  리포트에 **`스타벅스 아메리카노`**로 나갔다
  - 어제: `간식: 아메리카노 1잔 10`
  - 오늘: `간식: 스타벅스 아메리카노 1잔 10`
- 원인은 DB 대신 넣은 지시다. "브랜드가 적혀 있으면 그 제품 공표값을 쓰라"고 쓰면서
  예시로 `스타벅스 아메리카노 톨`을 들었더니, **모델이 조건은 흘리고 예시만 따라갔다**
- **안 적은 브랜드를 붙이지 말라**는 문장을 명시적으로 넣었다.
  적힌 이름을 그대로 두라고, 어느 가게인지는 알 수 없고 짐작할 일도 아니라고 적었다
- 칼로리 자체는 10kcal로 같아서 숫자에는 영향이 없었다. 사용자가 자기가 안 적은
  가게 이름을 자기 기록에서 보게 되는 것이 문제다

- **없어진 코드를 설명하던 주석도 걷어냈다** (33줄)
  - 식약처 DB를 왜 뺐는지, 되살리려면 어떻게 하는지 설명하던 블록.
    CHANGELOG와 커밋에 이미 있는 내용이고, **없는 코드 얘기를 코드에 두면**
    읽는 사람이 그 코드를 찾으러 간다
  - `temperature` 판단 근거, `[meals]` 로그 설명, `mergeItems.js`의 유래 설명도 줄였다
  - 살아 있는 동작을 설명하는 주석은 그대로 뒀다

## 서버 2026-08-07 — 칼로리를 프롬프트만으로 계산하도록 (식약처 DB 보정 중단)

앱 배포 불필요. 배포 즉시 모든 버전에 적용된다.

- **모델이 낸 칼로리를 식약처 DB 값으로 덮어쓰던 것을 끊었다** (`analyzeDiet.js`)
  - `lookupMany` → `correctWithFoodDb` 호출을 뺐다. 이제 프롬프트 결과가 그대로 나간다
  - 조회가 통째로 사라져 응답이 **한 단계 빨라진다.** 캐시가 비어 있을 때 `fooddb=`에
    2초 넘게 찍히던 자리가 없어졌다

- **뺀 이유는 이름으로 제품을 찾는 일이 계속 어긋나서다**
  - `치킨` → 치킨데리야끼, `라떼` → 검은콩 라떼, 외식 탕수육 → 냉동 간편식 행.
    하나를 막으면 다른 하나가 새로 붙었다 (08-06 (2)·(3)·(4) 항목이 전부 이것이다)
  - 브랜드 가공식품처럼 맞을 때 얻는 것보다, 일반 메뉴에 엉뚱한 제품이 붙어
    **잘 나오던 숫자를 망칠 때 잃는 게 컸다**

- **관련 코드를 전부 지웠다** (호출만 끊었다가, 같은 날 마저 정리했다)
  - 삭제: `foodDb.js`(1,129줄), `commonMenus.js`, `warmCache.js`, `scripts/probeFoodDb.js`,
    `test/foodDb.test.js`. `analyzeDiet`의 `FOOD_API_KEY` 시크릿 선언과
    `index.js`의 warmCache 안내 주석도 함께 뺐다
  - 되살릴 일이 있으면 **이 커밋 직전을 보면 된다.** 주석으로 남겨두는 것보다
    git에서 꺼내는 쪽이 정확하고, 죽은 코드가 남아 있으면 고칠 때마다 따라온다

- **DB가 하던 일 중 남긴 것**
  - **중복 항목 합치기**는 `mergeItems.js`로 옮겨 살렸다. 계산이 아니라 "코카콜라" 두 줄을
    "코카콜라 ×2"로 만드는 **표시 정리**라서 보정과 성격이 다르다.
    같이 쓰는 `normalize`도 함께 옮겼고, 테스트도 그 두 개만 `test/mergeItems.test.js`로 남겼다
  - **중량(g)을 이름에 적으라는 지시**도 남긴다. 서버 환산용이었지만, 1인분이 아닌 양으로
    계산했을 때 그 근거가 보여야 사용자가 맞는지 판단할 수 있다. 프롬프트의 이유만 바꿨다
  - **브랜드 제품은 공표값을 쓰라는 지시를 프롬프트에 새로 넣었다.** DB가 그나마 잘하던 게
    이것이라, 빼기만 하면 제로·라이트 표기를 무시한 값이 그대로 나갈 수 있다

- **오차를 잡는 지시도 프롬프트에 넣었다.** 숫자를 붙잡아 줄 DB가 없어졌으니 여기가 전부다
  - 있던 것은 `터무니없는 고칼로리 산출 절대 금지` **한쪽 방향뿐**이었다.
    이 문구는 08-06 (3)에서 이미 문제가 된 적이 있다 — 많이 먹은 날일수록 적게 잡히는 쪽으로 눌렸다
  - **애매할 때 낮은 쪽으로 깎지 말고 통상적인 값을 쓰라**고 명시했다.
    항목마다 조금씩 깎으면 하루 총합에서 수백 kcal이 조용히 사라진다
  - 조리법(튀김·볶음 vs 구이·찜)과 눈에 안 보이는 기름·설탕·소스를 반영하라고 적었다.
    반대로 **적히지 않은 것을 넣어 올리지도 말라**는 문장을 함께 뒀다 — 한쪽만 적으면 그쪽으로 치우친다

- **되살릴 거라면 유사도를 더 조이는 방향은 아니다.** 사고는 전부 일반명사(`치킨`·`라떼`·
  `탕수육`)에서 났고 브랜드가 적힌 이름에서는 안 났다. **브랜드가 있을 때만 조회**하는
  쪽으로 다시 짜는 게 맞다. 마침 `extractMeal`이 사진에서 브랜드를 읽어 이름 앞에 붙여준다

- **Firebase 쪽도 정리했다** (코드 삭제만으로는 안 없어지는 것들)
  - `FOOD_API_KEY` 시크릿 삭제 완료. 배포 후에 지웠다 — 순서를 반대로 하면
    아직 그 시크릿을 물고 있는 구버전 함수가 뜨지 못한다
  - Firestore `foodCache` 컬렉션(210건) 삭제:
    `firebase firestore:delete foodCache --recursive --force`
  - 되살릴 때는 시크릿을 다시 만들고 `warmCache`로 캐시를 채워야 한다.
    둘 다 없어도 조회는 되지만 첫 조회가 매번 1~4초씩 걸린다

- 테스트는 145건 → 86건. 줄어든 59건은 **지운 코드를 검사하던 것**이다.
  안 쓰는 코드의 초록불은 아무것도 보장하지 않으면서 고칠 때마다 손이 간다

- **`temperature` 0.4 → 0.1** (`analyzeDiet.js`)
  - 로그를 보다 발견했다. **같은 입력을 다시 분석하면 다른 숫자가 나온다.**
    어제 저녁 것만 봐도 `우유 200ml`이 **70 / 90 / 95 / 100 / 120 / 125 / 150 / 150**,
    `닭강정 0.5마리`가 700~1200이었다
  - `우유 200ml`은 양이 완전히 지정된, 정답이 하나뿐인 항목이다. 그게 두 배 넘게 벌어졌다.
    추세를 보는 앱에서는 값이 조금 틀리는 것보다 이게 나쁘다
  - 0으로 두지 않은 이유는 사진·문장 해석에 약간의 폭이 필요해서다.
    (메뉴만 읽는 `extractMeal`은 0.2를 쓴다)

- **씨리얼이 40kcal로 나온 건은 DB 탓이 아니었다.** 로그로 확인했다
  - `[fooddb]` 보정은 08-06T01:40이 마지막이고 그 뒤로 한 건도 안 걸렸다.
    v4로 올린 뒤 캐시가 비면서 사실상 보정이 멈춰 있었다
  - 같은 간식이 다섯 번 돌아갔는데 `과자 시리얼 50g`은 200으로 맞게 나오다가,
    이름이 `LOTTE 씨리얼 초코 42g`으로 바뀌자 **40**으로 떨어졌다.
    같은 응답 안에서 `LOTTE 칸쵸 Choco 43g`은 220이었다 — 43g에 220을 내면서
    42g에 40을 냈으니 아예 다른 것을 잡은 것이다
  - **모델은 브랜드 가공식품에서 무너진다.** 하필 DB가 제일 잘하던 자리다.
    프롬프트에 공표값을 쓰라고 적어뒀지만 지시는 검증이 안 된다.
    이런 값을 걸러낼 방법(예: 100g당 열량이 상식 밖이면 경고)이 지금은 없다

## 서버 2026-08-06 (4) — 일반명사가 엉뚱한 제품에 붙던 문제 수정

앱 배포 불필요. 배포 즉시 모든 버전에 적용된다.

- **증상** — 두 건이 실제로 뚫려 있었다
  - `치킨` → **`치킨데리야끼`** (950 → 1,248로 덮어씀)
  - `라떼` → **`라떼_검은콩 라떼 핫(HOT)`** (일반 카페라떼 180 → 224, 두 번)
  - 두 번째는 이미 고쳤다고 주석에 적혀 있던 건이다. **고쳐놓고도 계속 나가고 있었다**
    (원인은 아래 캐시 항목)

- **원인은 후보를 세는 자리였다** (`foodDb.js` `pickVariant`)
  - 정확한 이름이 없으면 같은 계열에서 대표를 찾는데, **후보가 하나로 좁혀졌을 때만** 쓴다.
    이 규칙은 *"자갈치처럼 고유한 이름은 하나만 남고, 라떼 같은 일반명사는 여러 개 남는다"*는
    전제 위에 서 있었다
  - 그런데 세는 자리가 **Z10500·환산 근거 필터 뒤**였다. 치킨너겟·치킨가스처럼
    환산 근거가 없는 행이 먼저 떨어져 나가면서, **일반명사인데도 하나만 남는** 일이 생겼다.
    전제가 깨진 자리가 아니라 **재는 자리가 틀렸던 것이다**
  - 세는 자리를 필터 **앞**으로 옮겼다. 이제 전제가 실제로 성립한다.
    `자갈치` → `자갈치문어맛`(계열 제품이 정말 하나뿐)은 그대로 통과한다

- **고쳐도 안 바뀌던 이유는 캐시다**
  - 잘못 붙은 결과가 `foodCache`에 그대로 남아 있어 코드를 고쳐도 옛날 값이 나간다.
    라떼가 딱 그래서 살아남아 있었다
  - `RULES_VERSION`을 **v3 → v4**로 올려 통째로 무효화했다.
    **매칭·환산 규칙을 고칠 때는 이 값을 반드시 같이 올릴 것**

- **실제로 확인했다** (2026-08-06 01:51) — `[fooddb]` 줄이 아예 사라졌다.
  보정을 안 하고 모델 추정(950)을 그대로 둔다. `fooddb=256ms`로 느려진 것은
  캐시가 비어 실제 API를 다시 탄 흔적이다

- **이름 길이 배수로 막는 방법도 검토했으나 쓰지 않았다.**
  `치킨`(2) → `치킨데리야끼`(6)은 걸리고 `자갈치`(3) → `자갈치문어맛`(6)은 통과하는
  경계가 딱 두 배라 동작은 했지만, 글자 수는 같은 계열인지와 아무 상관이 없다.
  경계에 걸친 멀쩡한 이름을 언제 자를지 알 수 없다

## 서버 2026-08-06 (3) — 금액·인원수를 적으면 그에 맞게 계산하도록

앱 배포 불필요. 배포 즉시 모든 버전에 적용된다.

- **없던 기능이다.** "3만원어치", "2명이서 나눠먹음"이라고 적어도 프롬프트에 규칙이 없어
  그냥 1인분으로 계산됐다. 오히려 "터무니없는 고칼로리 산출 금지" 지시가 있어
  많이 먹은 날일수록 적게 잡히는 쪽으로 눌렸다

- **금액** (`analyzeDiet.js` 프롬프트)
  - 금액이 적히면 그 금액어치 양을 추정한다. **1인분 기준보다 이쪽이 우선**이라고 명시했다
  - 추정한 중량을 **항목 이름에 g으로 적게** 했다 (예: `삼겹살 400g`)
  - **가격 기준을 "음식점에서 사 먹은 가격"으로 못 박았다.** 이게 없으면 마트 시세로 잡는다 —
    처음 돌렸을 때 삼겹살 3만원어치가 **900g(2,340kcal)**으로 나왔다. 마트 100g 3,000원 기준이다.
    음식점은 1인분 200g에 15,000원쯤이라 3만원이면 **400g**이 맞다
  - 마트·정육점에서 사 왔다고 적혀 있을 때만 소매 가격으로 잡는다

- **인원수**
  - 인원수가 적히면 **사용자 몫만** 계산한다. 몫의 중량을 이름에 g으로 적는다
  - 몇 명인지 안 적혀 있으면 나누지 않는다. 짐작해서 나누면 안 된다
  - **똑같이 안 나눴다고 적으면 그 말을 반영한다.** ("내가 좀 더 먹음" → 절반보다 많게)
    - "~인 것 같음"처럼 확실하지 않게 적어도 똑같이 반영한다
    - 얼마나 더인지 안 적혀 있으면 **6:4 정도로만** 잡는다. "좀 더"는 두 배가 아니다

- **중량(g)을 이름에 적게 한 것이 핵심이다** (`foodDb.js`)
  - 이름에 g이 있으면 기존 [statedAmountOf]가 읽어 DB 값을 그 중량으로 환산한다.
    **코드를 안 고쳐도 보정이 맞아떨어진다**
  - 안 적히면 보정이 DB의 1인분으로 도로 덮어써 나눈 사실이 통째로 사라진다.
    모델이 지시를 안 지켰을 때를 받는 그물로 [sharedMarkerOf]를 뒀다 —
    이름에 `3명이서`·`나눠`·`반씩`·`1/3` 같은 표시가 있는데 g이 없으면 보정을 건너뛴다

- **실제 기기에서 세 번 돌려 확인했다** (2026-08-06)
  입력: 점심 `삼겹살 3만원 어치` / 저녁 `치킨 2명이서 나눠먹었는데 내가 좀 더 먹은것같음`

  | | 삼겹살 | 치킨 |
  |---|---|---|
  | 가격 기준 없음 | 900g | 720g |
  | 가격 기준 추가 | 400g | 360g |
  | 설명 문구 정리 | 450g | 600g |

  - 금액은 **3만원이라는 고정된 숫자가 있어 안정적**이다 (400~450g)
  - 인원수 쪽은 규칙대로 나뉘지만 **편차가 크다**(360~720g).
    "한 마리"를 몇 g으로 보느냐에 기준이 없어서다. 음식마다 기준 중량을 박는 건 끝이 없으므로
    두기로 했다 — 사용자가 g을 직접 적으면 사라지는 편차다

- **남은 것** — 이때 `치킨`이 DB의 `치킨데리야끼`에 붙었다. 붙은 제품이 틀렸다.
  단위가 아니라 [pickBest] 매칭 문제이고, `탕수육`이 냉동 간편식 행에 붙던 것과 같은 부류다.
  자주 보이면 그때 매칭을 봐야 한다

## 서버 2026-08-06 (2) — "닭강정 1마리"를 184g 포장 하나로 계산하던 문제 수정

앱 배포 불필요. 배포 즉시 모든 버전에 적용된다.

- **증상** — 저녁에 적은 `닭강정 1마리`가 **403kcal**로 들어갔다.
  모델은 2,200으로 봤는데 식약처 보정이 그걸 덮어썼다 (2026-08-05 22:59)

- **원인은 `마리`를 개수 단위로 본 것이다** (`foodDb.js`)
  - `COUNT_UNITS`에 `마리`가 들어 있어서 "1마리"의 1을 **개수**로 읽고 DB 값에 곱했다
  - 그런데 DB가 아는 닭강정은 **184g들이 포장 하나(403kcal)**다. 1을 곱해봐야 403 그대로다.
    **곱할 단위 자체가 틀렸다.** 1마리는 800g쯤이라 실제로는 4배 넘게 차이 난다
  - 다른 단위는 이 문제가 없다. 콜라 1캔은 DB의 1캔이고 새우깡 1봉지는 DB의 1봉지라
    크기가 대충 맞아서 개수만 곱하면 됐다. 이건 그 전제가 깨지는 경우다

- **덩어리 단위가 붙으면 보정하지 않는다**
  - `마리` · `판` · `통` 셋이다. 피자 1판도 치킨 1통도 같은 문제를 낸다
  - 잘못 환산한 값을 넣느니 모델 추정을 그대로 두는 것이 낫다.
    이 파일이 환산 근거가 없을 때 이미 그렇게 하고 있고 같은 기준이다
  - **g·mL이 적혀 있으면 예외로 보정한다.** `닭강정 1마리 800g`은 읽은 사실이라
    그 크기로 환산할 수 있다 (403 × 800/184 = 1,752)
  - 숫자나 한글 수사가 **바로 앞에 붙은 경우만** 본다. 안 그러면 `통닭`·`통밀빵`·`판모밀`의
    글자가 걸려 멀쩡한 보정까지 막힌다
  - 건너뛴 건은 `[fooddb] 보정 건너뜀` 으로 로그에 남긴다.
    **왜 안 고쳐졌는지는 이 줄이 유일한 단서다**

- **이건 보정을 안 하는 쪽이라 여전히 모델 추정에 기댄다.** 1마리가 정확히 몇 g인지는 아무도 모른다.
  적어도 184g으로 우기지는 않는다

## 서버 2026-08-06 — 무료 등급으로 옮긴 뒤 분석이 실패하던 문제 수정

앱 배포 불필요. 배포 즉시 모든 버전에 적용된다.

- **증상** — 8월 5일 하루에 `analyzeDiet`가 사용자 눈에 보이는 실패를 7번 냈다.
  7월 23일 이후 로그 전체에서 과부하·네트워크 실패는 이 날에만 있다.
  전날 Gemini를 무료 등급 키 + `gemini-3.5-flash-lite`로 옮긴 것이 계기다
  (모델은 그대로 두기로 했다. 요금 때문에 옮긴 것이고 무료 한도가 하루 500회로 넉넉하다)

- **원인 1. 다시 물어봐야 할 실패를 안 물어봤다** (`gemini.js`)
  - 재시도 판정이 `msg.includes("503")` 하나뿐이었다. 유료 등급에서는 그걸로 충분했다
  - 무료 등급에서 나오는 `fetch failed`는 **상태 코드가 아예 없다.** 응답을 받기 전에
    연결이 끊긴 것이라 그냥 통과해 재시도 없이 실패했다 (11:27:38)
  - 무료 등급은 분당 15회 제한이 있어 429도 나는데 이것도 안 걸렸다
  - 반대로 400·401·403·404는 **일부러 즉시 실패**시키게 했다. 키나 모델명이나 요청이
    틀린 것이라 몇 번을 물어도 같은 답이 오고 사용자만 그만큼 늦게 실패를 본다
    (3.x로 올릴 때 `thinkingBudget`이 INVALID_ARGUMENT로 죽던 게 이 부류다)

- **원인 2. 기다리는 창이 과부하보다 짧았다**
  - 대기가 1초·2초뿐이라 전체 창이 4초였다. 그런데 이 날 과부하는 **38초** 이어졌다
    (11:27:38~11:28:16). 세 번 다 같은 스파이크 안에서 튕기고 포기한 것이다
  - 6회 / 1·2·4·8초로 늘려 35초쯤 버틴다. 대기에 지터를 섞어 같은 순간에 다시 몰리지 않게 했다
  - **더 늘리지 않았다.** 무료 등급 분당 15회 제한이 있어 마구 두드리면
    과부하가 풀려도 이번엔 429로 막힌다

- **원인 3. 한 번의 호출에 상한이 없었다**
  - 에러도 응답도 없이 한 호출이 100초 넘게 매달린 적이 두 번 있다.
    총 187초(11:34)와 152초(14:04)가 걸렸고 **둘 다 결국 성공했다**
  - 그런데 함수 타임아웃이 120초, 앱 `REQUEST_TIMEOUT_MS`도 120초다.
    **서버 로그에는 성공으로 남고 사용자는 실패를 봤다.** 로그만 보면 멀쩡해 보이는 실패다
  - 호출당 25초, 대기까지 합쳐 전체 80초 상한을 걸었다. 이제 매달린 호출은 끊고 다시 묻는다.
    80초는 함수 타임아웃 120초에서 식약처 조회(최대 6초)와 응답 조립 시간을 남긴 값이다

- **`extractMeal`도 같은 경로로 옮겼다**
  - 같은 무료 모델을 쓰면서 재시도가 **아예 없었다.** 이 날 안 터졌을 뿐 노출은 같다
  - 함수 타임아웃이 60초라 예산은 40초(호출당 20초)로 짧게 잡았다
  - 잘린 응답에서 건져 쓰지는 않는다. 잘린 목록은 음식이 통째로 빠진 목록이고
    그건 사용자가 알아채기 어려운 채로 칼로리를 덜 세게 만든다

- **남는 위험** — 과부하가 35초보다 오래 가면 여전히 실패한다. 무료 등급을 쓰는 이상
  코드로는 여기까지다. 또 나면 **끝까지 실패했을 때만 유료 키로 한 번 더** 부르는 폴백을 넣는다
  (유료 키는 지우지 않고 API 제한으로 막아만 뒀다. 폴백은 실패한 건만 타므로 요금은 월 몇백 원 수준)

## 서버 2026-08-05 — Gemini를 무료 등급 키 + `gemini-3.5-flash-lite`로 교체

앱 배포 불필요. 배포 즉시 모든 버전에 적용된다.
**바로 다음 날 이 변경 때문에 분석이 실패했다. 위 `서버 2026-08-06` 항목과 함께 봐야 한다.**

- **왜 바꿨나** — 혼자 쓰는 앱인데 Gemini 요금이 매달 2,400원쯤 나갔다. 없애려고 무료 등급 키로 옮겼다

- **모델까지 바꿔야 했던 이유** — 무료 등급은 모델마다 한도가 다르다
  - `gemini-2.5-flash`의 무료 한도는 **하루 20회 / 분당 5회**뿐이다
  - 실사용은 하루 평균 14회에 많은 날은 59회다. **최근 31일 중 6일이 20회를 넘었다.** 못 버틴다
  - `gemini-3.5-flash-lite`는 **하루 500회 / 분당 15회**에 입력 토큰은 하루 무제한이라 여유가 크다
  - 예전에 "정확도 때문에 lite는 안 쓴다"고 적어둔 것은 **`2.5-flash-lite`를 두고 한 판단**이다.
    `3.5-flash-lite`는 그보다 한 세대 위라 같은 이유가 적용되지 않는다고 보고 다시 썼다

- **모델명만 바꾸면 전부 죽는다** (`analyzeDiet.js`, `extractMeal.js`)
  - **3.x 계열은 `thinkingBudget`을 안 받는다.** 그대로 두면 호출이 통째로 INVALID_ARGUMENT로 실패한다
  - `thinkingConfig: { thinkingLevel: "minimal" }`로 쓴다. thinking 토큰 0이라 기존 `thinkingBudget: 0`과 같은 효과다
  - `"none"`은 거부된다. `"medium"`은 thinking 590토큰에 2.8초로 느려진다

- **키를 어떻게 바꿨나**
  - 무료 키는 `daily-net-95d28`이 아니라 **`gen-lang-client-0010606441`** 프로젝트 소속이다.
    시크릿 `GEMINI_API_KEY` **버전 5**가 그것이고 `analyzeDiet` / `extractMeal`이 이걸 본다
  - 기존 유료 키는 **지우지 않았다.** API 제한을 `firebasehosting.googleapis.com`으로 돌려 무력화만 해뒀다
  - 유료로 되돌리려면 키 제한을 원복하고 시크릿에 유료 키를 다시 넣은 뒤 재배포한다
    (원복 명령은 키 ID가 필요하다. `gcloud services api-keys list --project daily-net-95d28`로 찾는다)

- **되짚을 때 주의할 것**
  - **사용량 지표가 다른 프로젝트에 쌓인다.** 이제 `daily-net-95d28`이 아니라 무료 키 프로젝트에 남으므로
    콘솔에서 프로젝트를 바꿔서 봐야 한다. 여기서 한참 헤맬 수 있다
  - **Blaze 요금제는 끄면 안 된다.** Functions 2세대가 Blaze 전용이라 분석이 통째로 죽는다.
    Gemini 요금이 없어진 것과 Blaze를 끄는 것은 별개다
  - 칼로리 숫자가 흔들리거나 리포트 질이 떨어지면 두 파일의 모델명을 `gemini-2.5-flash`로 되돌리고 재배포한다.
    단 그러면 다시 하루 20회 한도로 돌아간다

## 서버 2026-08-04 (2) — 총평이 엉뚱한 목표 칼로리를 지어내던 문제 수정

앱 배포 불필요. 배포 즉시 모든 버전에 적용된다.

- **증상** — 섭취가 1,375 kcal인 날에 전문가 총평이 "목표 2,000 kcal 대비 섭취가 높다"고 나왔다.
  숫자도 틀렸고(권장은 1,738이다) 방향도 틀렸다(1,375는 권장보다 **적다**)

- **원인은 총평을 모델이 쓰기 때문이다** (`analyzeDiet.js`)
  - 리포트에서 숫자가 들어가는 칸은 전부 서버가 계산한다. 권장 칼로리도, 내 섭취량도,
    많고 적음 판정(`totalIn > recommendedCalories`)도 서버 몫이다
  - 그런데 맨 아래 총평 한 줄만 모델이 쓴 문장을 그대로 싣는다.
    모델은 자기가 방금 만든 끼니별 칼로리를 **다시 떠올려 합산**해야 하는데,
    `thinkingBudget: 0`이라 그 과정이 없다. 그래서 "다이어트 목표는 대충 2000"이라는
    흔한 값을 끌어다 썼다
  - 결과적으로 **한 화면 안에서 두 말이 맞부딪혔다.** 바로 위 칸에는
    "권장 1,738 / 내 섭취 1,375 (권장 이내)"가 찍혀 있는데 아래에서는 높다고 한다

- **숫자와 문장의 담당을 갈랐다**
  - 총평에 **칼로리 숫자를 아예 쓰지 못하게** 했다. 목표치도 섭취량도 금지다.
    숫자는 이미 위 칸이 정확하게 보여주고 있어서, 총평이 반복할 이유가 없다
  - 총평은 **식단 구성에 대한 평가만** 적는다 ("단백질은 충분하나 채소가 부족하고 지방 비중이 높습니다")
  - 지시를 어기고 숫자가 남아 있으면 **로그로 남긴다** (`[eval] 총평에 칼로리 숫자가 들어감`).
    문장을 기계로 고쳐 쓰지는 않는다 — 남의 문장을 잘라내면 더 이상해진다.
    계속 나오면 프롬프트를 더 조여야 한다는 신호로 쓴다

- **숫자만 막았더니 판정이 남아 같은 충돌이 재발해서, 판정도 막았다**
  - 배포 후 나온 총평: *"아침 식사 부재와 저녁의 고지방, 고탄수화물 식단으로
    영양 불균형이 심각하며 **체중 감량에 불리합니다**"*
  - 그날은 섭취가 1,400kcal대라 기초대사량만으로도 적자였다. 위 칸의 순칼로리는 마이너스인데
    아래에서는 감량에 불리하다고 한다. **형태만 바뀐 같은 문제였다** — 숫자가 빠지고 판정만 남은 것
  - 그래서 총평에서 **"빠질지 찔지"도 쓰지 못하게** 했다. 남는 것은 식단의 질이다 —
    끼니 거름, 채소·단백질 부족, 지방·나트륨 과다, 한 끼에 몰아 먹음
  - 가드도 같이 넓혔다 (`[eval] 총평이 체중 방향을 판정함`).
    실제로 나왔던 문장 두 개를 넣어 잡히는지 확인하고, 정상 문장은 안 걸리는 것도 확인했다

## 서버 2026-08-04 — 정산이 통째로 실패하던 문제 수정

앱 배포 불필요. 배포 즉시 모든 버전에 적용된다.

- **증상** — 08:49 정산 요청 하나가 실패했다. 서버 로그에 파싱 실패 재시도가 세 번 찍히고
  `Internal Error: Expected ',' or ']' after array element in JSON at position 351`로 끝났다

- **원인은 배열 문법이 아니라 잘린 응답이었다** (`gemini.js`)
  - 모델 응답이 `maxOutputTokens`에 걸려 중간에 끊겼다. 그런데 `safeParseJson`은
    **첫 `{` ~ 마지막 `}`** 구간만 남기는데, 끊긴 응답에서 그 마지막 `}`는 대개
    배열 **안쪽 원소**의 것이라 배열이 안 닫힌 문자열이 남는다.
    그래서 에러가 "끝이 잘렸다"가 아니라 배열 문법 오류로 나와 **원인을 가렸다**
  - 응답이 SAFETY/RECITATION으로 막힌 경우라면 SDK의 `text()`가 다른 예외를 던져
    재시도 없이 즉시 끝난다. 파싱 실패로 재시도가 돈 것 자체가 "본문은 왔는데 잘렸다"는 증거다

- **재시도가 세 번 다 같은 자리에서 실패한 이유** — 같은 프롬프트를 **같은 온도(0.4)로** 다시 물었다.
  재시도라고 부르지만 사실상 같은 요청이라 같은 답이 온다.
  이제 재시도마다 temperature를 0.7 → 1.0으로 올려 **다른 경로로 생성하게** 한다.
  요청에 실은 `generationConfig`는 모델에 걸어둔 값을 합치지 않고 통째로 덮어쓰므로
  나머지 설정(`maxOutputTokens` 등)까지 같이 실어 보낸다

- **끝까지 안 되면 잘린 응답에서라도 건져 쓴다** (`salvageTruncatedJson`)
  - 열려 있는 괄호를 닫아 마지막으로 온전한 값까지만 살린다.
    자르는 자리는 **닫힌 괄호 뒤로만** 잡는다. 숫자 한가운데서 끊긴 `"kcal": 40`을 40으로 읽으면
    400일 수도 있는 값이 조용히 틀리게 나간다. 빠뜨리는 것보다 그게 나쁘다
  - 그래도 `calories`·`meals`·`macros`가 **전부 살았을 때만** 쓴다. 스키마 순서상 거기까지 왔으면
    계산에 쓰는 숫자는 다 온 것이고 빠진 건 한줄평뿐이다.
    숫자가 반쯤 빠진 리포트를 멀쩡한 척 보여주느니 실패가 낫다

- **실패를 4초 늦게 알리던 것도 고쳤다** — 마지막 시도가 실패한 뒤에도 다음 재시도용 대기(4초)를
  그대로 자고 나서 에러를 돌려줬다. 다시 물어보지도 않을 거면서 사용자만 그만큼 늦게 실패를 봤다

- **다음에 또 나면 로그만 보고 잡도록** — 파싱이 깨지면 `finishReason`·토큰 수·**원문 끝 300자**를 남긴다.
  이번에 이 값이 없어서 원인을 한참 뒤에야 알았다. 원문은 앞이 아니라 끝을 남긴다 —
  앞부분은 매번 스키마 그대로라 볼 게 없고, 어디서 끊겼는지가 원인의 전부다

## v1.7.9 (b27) — 2026-08-03

### 스토어 문구

```
[새로운 기능]
• 월 정산이 추가되었습니다. 정산 기록에서 월 구분선을 누르면 그 달의 합계, 체중 변화, 하루 평균을 볼 수 있습니다.
• "이 달 한눈에 보기"를 누르면 월 정산 화면이 열립니다. 1일부터 말일까지의 일별 그래프, 주차별 비교, 체중 곡선, 가장 잘한 날을 한 화면에서 확인할 수 있습니다.

[개선]
• 최근 추이 그래프를 왼쪽으로 밀면 지난 달까지 이어서 볼 수 있습니다.
• 그래프에 눈금이 생겨 막대가 몇 kcal인지 읽을 수 있습니다.
```

### 상세 내역

- **최근 추이 차트 월 단위 페이징** (`RecentTrendChart`)
  - 이번 달만 보여주고 끝이었다. 왼쪽 끝까지 밀면 한 달치가 통째로 이어 붙는다
  - 경계를 "그 달 1일"로 잡아 **어느 달을 불러오든 1일부터 말일까지 통째로** 들어온다.
    날짜가 `yyyy-MM-dd` 고정폭이라 문자열 비교만으로 날짜 비교가 된다
  - **기록이 하나도 없는 달은 건너뛴다** (`expandTrendChart`). 한 달씩만 물러나면
    공백 구간에서 아무리 밀어도 막대가 안 늘어 멈춘 것처럼 보인다
  - 끝에 닿았다는 불린이 아니라 **"몇 번째까지 보이는지"를 본다.** 불린은 한 번 true가 되면
    목록이 늘지 않는 한 true에 머물러 다시 트리거되지 않는다
  - Room에는 서버에서 받아온 만큼만 쌓이므로 다음 페이지도 함께 당겨온다.
    (실제로는 로그인 시 `fetchAllFromFirebase`로 전부 들어오므로 거의 안 타는 안전장치다)
  - 달이 바뀌는 첫 막대에 월 표기를 붙였다. 표기 없는 날도 빈 줄로 자리를 잡아야
    `Arrangement.Bottom` 기준선이 흔들리지 않는다

- **월 구분선 + 월 요약** (목록에 인라인, 주차 구분선 위 계층)
  - `WeekSummary` → **`PeriodSummary`로 일반화**했다. 계산이 기간에 의존하지 않고
    넘겨준 기록 목록을 집계할 뿐이라, 달로 묶어 넣으면 그대로 월 요약이 된다.
    새로 쓴 계산 로직은 `weightDiff` 하나뿐이다 (파일도 `PeriodSummary.kt`로 rename)
  - 주·월 구분선은 **`SectionDivider` 하나를 공유**한다. 굵기·색·제목 스타일만
    `emphasized`로 갈린다. 복붙해두면 나중에 한쪽만 고쳐져 따로 논다
  - 월 패널은 달 단위에서 의미가 큰 둘을 앞으로 끌어올린다 — 그 달 **합계**(주 패널은 평균만)와
    **체중 변화**(한 주로는 잘 안 드러난다)
  - 여러 달을 동시에 펼칠 수 있다. 달끼리 비교하는 게 목적이라 하나만 열리면 오히려 불편하다

- **월 정산 화면 추가** (`MonthReportScreen`, 라우트 `"month"`, `date`에 `"yyyy-MM"`)
  - 인라인 패널과 **역할을 나눠 갖는다.** 패널은 목록 사이에 낀 자리라 그래프를 넣으면
    목록이 밀린다. 같은 숫자를 크게 옮겨 그린 화면이면 두 군데를 다 고쳐야 해서 값을 못 한다
  - **일별 순칼로리** — 1일부터 말일까지 자리를 고정한다. 메인 차트는 "기록 있는 날만 이어 붙인
    흐름"이라 빠진 날이 안 보이는데, 여기서는 **기록 없는 날이 빈칸으로 남는다.** 그게 이 화면에서
    가장 보고 싶은 것이라 가로 스크롤 없이 한 화면에 넣었다
    - 0을 기준선으로 **적자는 아래, 흑자는 위**로 그린다. 30개 막대에 숫자를 다 적을 수 없어서
      위아래 방향이 그 달의 균형을 읽는 수단이 된다
    - 이번 달이면 오늘까지만 그린다. 아직 오지 않은 날을 빈칸으로 두면 빠뜨린 날처럼 보인다
  - **주차별 비교** — 주차 기준은 목록과 같은 `getWeekIdentifier`를 쓰되, 합계는 **이 달에 속한 날만**
    더한다. 달을 넘나드는 주는 목록의 값보다 작게 나오지만, 월 정산에서는 주차 합이
    월 합계와 맞아떨어지는 쪽이 맞다
  - **체중 곡선** — x축이 실제 날짜 위치다. 안 잰 구간은 점 사이가 넓게 벌어지는데,
    균등 간격으로 펴면 매일 잰 것처럼 보인다
  - **하이라이트** — 가장 잘한 날 / 가장 많이 먹은 날 / 운동한 날. 앞 둘은 눌러서 그날 정산으로.
    전부 적자인 달이면 최고와 최악이 같은 날이 되므로 그때는 한 줄만 보여준다
  - 하루 칸이 8dp 남짓이라 바로 이동시키면 옆 날짜를 잘못 연다.
    몸무게 추이 화면과 같은 **한 번 선택 → 한 번 더 눌러 열기**로 맞췄다

- **그래프에 눈금 도입** (월 정산 화면)
  - 색만으로는 부호를 알아도 **막대가 200인지 2,000인지 읽을 수가 없었다.**
    범례는 부호만 알려주므로 반쪽이다. 왼쪽에 눈금 숫자를 세워 크기를 읽게 했다
  - 눈금값은 90퍼센타일을 **딱 떨어지는 수로 올려** 쓴다. "1,137"이 적히면 읽을 수가 없다
  - 눈금을 넘는 날은 자르지 않고 선 위로 삐져나오게 둔다. 얼마나 넘었는지가 보인다
  - 부호(`+1,000` / `-1,000`)를 함께 적어 **색 범례 없이도 방향이 읽힌다**
  - 체중 곡선도 같은 자리·같은 방식으로 맞췄다. 다만 눈금 범위를 중앙값 ±최소 0.25kg으로 잡아야
    **선에 걸린 값과 적힌 숫자가 어긋나지 않는다** (변동이 0.5kg 미만인 달)
  - x축 날짜가 `1 5 1 1 1 2 2`로 잘렸다. 눈금이 `weight(1f)` 칸(8dp)에 갇혀 두 자리가 안 들어갔다.
    칸 정렬은 지키고 글자만 칸 밖으로 그리게 했다 (`wrapContentWidth(unbounded = true)`).
    31일 달은 30과 31이 붙어 겹치므로 **마지막 날은 직전 눈금과 3일 이상 떨어졌을 때만** 적는다

- **화면을 옮겼다 돌아와도 보던 자리가 남도록**
  - 월 정산 화면의 세로 스크롤을 ViewModel로 옮겼다. 거기서 날짜를 눌러 상세로 갔다 오면
    맨 위로 튀었다. 다른 달을 열 때만 맨 위로 돌아간다
  - **펼쳐둔 주·달도 함께 옮겼다.** `remember`로 들고 있으면 화면을 옮길 때 전부 접혀서,
    스크롤 위치가 남아 있어도 화면은 아까와 다른 모습이 된다

### 서버 (같은 날 함께 배포 — 앱 버전과 무관하게 구버전에도 적용)

- **식약처 식품영양성분 DB로 칼로리를 바로잡는다** (`foodDb.js` 신설, `warmCache.js`)
  - 브랜드 가공식품은 **정답이 정해져 있다.** 모델 기억에 맡기면 코카콜라 한 캔이 매번 다른 값으로 나온다
  - 모델을 **먼저** 돌리는 순서는 바꿀 수 없다. 사용자가 적는 건 "스타벅스 아메리카노 톨 1잔" 같은
    문장이라 그대로는 검색이 안 되고, 모델이 메뉴 단위로 갈라준 뒤라야 이름으로 찾을 수 있다
  - 이름이 **확실히 맞는 것만** 바꾼다. 애매하면 모델 추정값을 그대로 둔다.
    엉뚱한 행을 붙이면 아예 안 고치느니만 못하다
  - `FOOD_API_KEY`가 없거나 조회가 실패해도 분석은 그대로 나간다. 정확도를 올리는 보조 수단이지
    분석의 전제가 아니다
  - 조회 규칙을 바꾸면 `RULES_VERSION`을 올린다. 규칙만 고치고 캐시를 그대로 두면
    고친 게 반영이 안 된다 (실제로 라떼가 검은콩 라떼로 붙던 걸 고쳤는데 캐시 때문에 그대로였다)

- **캐시에 만료를 붙였다** (`foodCache`, `expireAt` / TTL 90일)
  - "안 쓰면 지운다"가 아니라 **"쓴 지 오래되면 지운다"** 이다. 캐시는 없을 때만 쓰므로,
    매일 조회되는 메뉴여도 90일이 지나면 한 번 다시 물어본다
  - 읽을 때마다 기한을 늘리면 캐시 적중이 전부 쓰기가 되어 캐시를 쓰는 의미가 없다
  - ⚠️ 필드만 넣는다고 지워지지 않는다. **Firebase 콘솔에서 `foodCache`에 `expireAt` 기준
    TTL 정책을 켜야** 실제로 삭제된다 (README에 절차 정리)

- **개수와 용량을 칼로리에 반영** (`analyzeDiet.js`, `extractMeal.js`)
  - "새우깡 3개"가 한 봉지 값으로 계산됐다. 개수를 곱하도록 고쳤다
  - 사진에서 **브랜드·용량·제로 표기까지** 읽도록 프롬프트를 고쳤다.
    "제로"를 놓치면 콜라 한 캔이 0kcal이 아니라 100kcal로 잡힌다
  - **무언가에 타 먹은 것은 재료를 따로 센다.** "프로틴을 우유에 타먹음"에서 우유를 빼면
    그 자체로 100kcal이 넘는 것이 통째로 빠진다
  - 같은 메뉴가 여러 줄로 나오던 것을 한 줄로 합친다. 합계는 맞지만 리포트에 두 번 뜬다.
    **보정 뒤에** 합쳐야 각 줄이 DB 값으로 바뀐 뒤의 합이 된다

- **조회가 느려서 시간 예산을 다시 잡았다**
  - 이 API는 행 수와 거의 무관하게 **1~4초**가 걸린다. 개별 타임아웃은 전체 예산보다
    **뚜렷하게 짧아야** 한다. 둘이 같으면 개별 타임아웃이 잡히기 전에 전체 예산이 먼저 잘라버려
    실패를 캐시할 틈이 없어지고, 같은 조회를 매 정산마다 다시 하며 계속 시간만 쓴다
  - 낱말이 셋 이상인 서술형 이름("베러핏 고단백 저당 쉐이크 옛날커피맛")은 **아예 조회하지 않는다.**
    식약처 DB의 식품명과 형태가 달라 가망이 없으면서, 0건이라 재조회까지 타서 7초를 쓰고 실패한다
  - 조회를 **끝내지 못한 것도 짧게(1시간) 캐시한다.** "없다"가 아니라 "지금은 안 된다"라서
    90일씩 묶으면 안 되고, 안 막아두면 매 정산마다 같은 실패를 반복한다

- **100g 기준량만 있는 행은 1인분으로 쓰지 않는다**
  - 먹는 양이 기준량과 똑같으면 환산한 게 아니라 **1인분 정보가 없어서 기준량이 그대로 적힌 것**이다.
    제육볶음이 그랬다 — 100g치 151kcal이 1인분으로 들어가 모델 추정(550)을 절반 이하로 깎았다

## v1.7.8 (b26) — 2026-07-31

### 스토어 문구

```
[새로운 기능]
• 홈 화면 위젯이 추가되었습니다. 앱을 열지 않아도 오늘의 순칼로리를 바로 볼 수 있습니다.
  아직 정산하지 않은 날에는 "정산하기"가 표시되고, 누르면 오늘 정산 화면으로 바로 들어갑니다.
  위젯은 길게 눌러 원하는 크기로 조절할 수 있습니다.
```

### 상세 내역

- **홈 화면 위젯 추가** (앱 전용, 서버 배포 불필요)
  - 저녁 9시 리마인더와 목적이 다르다. 리마인더는 그 순간을 놓치면 끝이지만,
    위젯은 홈 화면을 볼 때마다 눈에 들어와 **앱을 여는 이유를 하루 종일 남겨둔다**
  - 상태는 둘뿐이다. `netCalories`는 분석을 마쳐야 생기는 값이라 정산 전에는 보여줄 게 없다.
    그 자리를 비워두지 않고 **입력 유도로 쓴다**
    - 정산 전 → "정산하기"
    - 정산 완료 → 순칼로리 (적자 초록 / 흑자 빨강)
  - 탭하면 메인이 아니라 **오늘 정산 화면으로 직행**한다.
    메인으로 보내면 위젯을 누른 이유를 한 번 더 찾아 들어가야 한다
    - `MainActivity`에 `EXTRA_ROUTE`를 받아 처리하는 경로를 추가했다
    - 로그인 전이면 경로를 버리지 않고 들고 있다가, 로그인을 마치는 순간 이어서 이동한다
  - **Glance**로 만들었다 (`androidx.glance:glance-appwidget`). RemoteViews를 직접 다루지 않아
    나머지 화면과 같은 문법으로 쓸 수 있다
  - 기본 크기는 **2x1**이다. 값이 숫자 하나뿐이라 한 칸(1x1)으로 줄여봤는데,
    **폰의 좁은 셀에서는 "정산하기"조차 다 보이지 않았다.** 태블릿 셀이 넓어 괜찮아 보였을 뿐이다.
    기본값은 폰을 기준으로 잡아야 한다
  - 다만 줄이고 싶은 사람을 위해 `minResize`는 한 칸까지 열어 두고,
    `SizeMode.Responsive`로 **폭에 따라 레이아웃을 바꾼다** (좁으면 단위만, 넓으면 설명까지)

- **위젯 갱신 경로를 두 갈래로 둔 이유** (실제로 두 번 겪은 문제다)
  - 처음에는 갱신 지점을 손으로 다섯 군데 심었다 (분석 완료 / 삭제 / 동기화 / 로그아웃 / 탈퇴).
    → **위젯을 붙인 직후 로그인 동기화가 뒤늦게 끝나자, 정산을 마친 날인데도 "정산 전"이 남았다.**
    지점을 세는 방식은 한 군데만 어긋나도 자체 갱신 주기(30분) 동안 거짓말을 한다
  - 그래서 지점을 세지 않고 **Room을 구독**하도록 바꿨다 (`observeTodayRecordForWidget`).
    기록이 어떤 경로로 바뀌든 여기로 들어오고, 값이 실제로 달라질 때만 갱신한다
  - 그런데도 **분석 직후 반영이 90초쯤 늦었다.** `updateAll()`은 WorkManager를 거치는데,
    이미 돌고 있는 Glance 세션이 끝나기를 기다리기 때문이다
  - 그래서 **위젯 자신도 Room을 구독한다** (`observeDailyRecordByDate`).
    세션이 살아 있는 동안에는 기록이 저장되는 순간 바로 다시 그려진다
    - 흐름의 초기값은 미리 읽어둔 값으로 준다. `null`로 두면 그릴 때마다 "정산 전"이 스친다
  - **두 경로가 모두 필요하다.** 위젯이 잠들어 세션이 없을 때는 구독이 돌지 않으므로
    밖에서 밀어넣는 `updateAll()`이 있어야 하고, 세션이 살아 있을 때의 즉시성은 구독만 준다
  - 로그아웃·탈퇴는 관찰에 맡기지 않고 직접 부른다. 그 직후엔 ViewModel이 정리되면서
    통지를 못 받을 수 있는데, **남의 순칼로리가 홈 화면에 남는 것**은 감수할 수 없다

- **위젯이 Room만 읽는 이유**
  - 네트워크를 타면 홈 화면을 넘길 때마다 Firestore를 왕복하고, 오프라인에서는 빈 위젯이 된다
  - 날짜는 그릴 때마다 새로 구한다. 앱을 켜둔 채 자정을 넘겨도 위젯은 그날 값을 따라간다
    (⚠️ `MainViewModel`의 `today`는 여전히 생성 시점에 고정된다. 별개 문제로 남아 있다)

- **다크모드는 색 리소스로 처리** (`values-night/colors.xml`)
  - Glance 1.1.1에는 day/night를 코드에서 함께 지정하는 `ColorProvider`가 없다.
    문서에는 나오지만 실제 아티팩트에는 `ColorProvider(color)` / `ColorProvider(resId)`뿐이다
  - ⚠️ 순칼로리 색은 `DailyRecordScreen`의 기준과 같아야 한다.
    한쪽만 고치면 위젯과 화면이 같은 날을 다른 색으로 보여준다

---

## v1.7.7 (b25) — 2026-07-30

### 스토어 문구

```
[새로운 기능]
• 음식 사진을 찍으면 메뉴와 함께 대략적인 양도 입력됩니다. (예: 밥 1공기)
  그대로 두거나 고쳐서 쓰면 됩니다.

[개선]
• 구독 중에는 사진 인식 하루 30회를 온전히 쓸 수 있습니다.
  인식에 실패한 횟수 때문에 일찍 막히던 문제를 고쳤습니다.
• 구독 상태를 서버에서 확인하도록 바꿔 결제 후 반영이 더 정확해졌습니다.
• 오류가 생겼을 때 원인을 파악할 수 있도록 진단 기능을 추가했습니다.
```

### 상세 내역

- **구독 여부를 앱이 아닌 서버가 판단하도록 이전** (⚠️ 서버 배포 필요)
  - 앱이 Play Billing을 확인한 뒤 Firestore의 `isSubscribed`를 **직접 쓰고 있었다**.
    그런데 그 문서는 규칙상 본인이 쓸 수 있어서, 결제하지 않고 필드만 true로 바꾸면
    분석이 무제한이 됐다. `quota.js`가 그 값을 그대로 믿기 때문이다
  - 이제 앱은 **구매 토큰만** 보내고, 서버가 Google Play Developer API로 직접 확인한다.
    앱은 "나 구독자야"를 주장할 수단이 없다
  - **만료를 앱 실행과 무관하게 잡는다.** 예전에는 앱이 켜져야 만료를 감지했다.
    Play의 RTDN(실시간 개발자 알림)을 Pub/Sub으로 받아 서버가 스스로 갱신한다
    - 알림 종류(갱신/해지/만료)로 분기하지 않고 알림이 오면 Play에 다시 물어본다.
      종류별로 나누면 새 타입이 생길 때마다 빠뜨린다
  - RTDN이 유실돼도 끊기도록 **만료 시각 백스톱**을 뒀다 (`isSubscribedNow`).
    플래그만 믿으면 알림 한 번 놓쳤을 때 영영 구독자로 남는다
    - 만료 정보가 없는 문서는 예전처럼 플래그만 믿는다. b24까지 앱이 쓴 기록에는
      만료 시각이 없어서, 여기서 막으면 기존 구독자가 한꺼번에 구독을 잃는다
  - 서버는 판단에 **실패했을 때 구독을 끄지 않는다**. Play 장애로 정상 구독자가 기능을 잃는 쪽이
    잠깐 판단을 못 하는 것보다 나쁘다
  - 앱도 **구매 조회 실패와 "구매 없음"을 구분**한다 (`queryActivePurchaseToken`).
    실패를 해지로 처리하면 통신이 잠깐 끊길 때 정상 구독자의 구독이 풀린다
  - ⚠️ **아직 구멍이 닫히지 않았다.** 앱 쓰기를 없앤 것과 규칙으로 막는 것은 다르다.
    개조한 앱은 여전히 `isSubscribed`를 쓸 수 있다.
    b25가 보급되고 `min_version_code`를 25로 올린 **뒤에** 규칙의 `serverOnlyFields()`에
    `isSubscribed` / `todayAnalysisCount` / `lastAnalyzedDate`를 추가해야 완료다.
    지금 잠그면 구버전의 결제와 신규 가입이 실패한다

- **사진 인식이 음식의 양도 함께 읽는다** (⚠️ 서버 배포로 즉시 반영됨 — 구버전 포함)
  - 예전엔 메뉴명만 채워줬다 → `제육볶음, 공기밥, 김치`
  - 이제 양까지 채운다 → `제육볶음 1인분, 공기밥 1공기, 김치 조금`
  - 두 가지가 좋아진다. 사용자는 "1공기"를 "반공기"로 **고치는 편이 처음부터 타이핑하는 것보다 쉽고**,
    이 문자열이 그대로 `analyzeDiet`으로 넘어가 **칼로리 추정이 정확해진다**
  - 그램(g)은 쓰지 않도록 했다. 사용자가 "200g"인지 아닌지 가늠할 수 없어 고칠 수가 없다
  - 양을 가늠 못 하면 **빈 문자열로 두고 지어내지 않는다**. 틀린 양은 없는 양보다 나쁘다
  - 앱은 서버가 준 `text`를 그대로 입력창에 넣으므로 **앱 수정 없이 적용된다**

- **사용량·구독 필드를 서버 전용으로 잠금** (⚠️ 규칙 배포로 즉시 반영됨)
  - `todayPhotoCount` / `todayPhotoAttempts` / `lastPhotoDate` —
    b24부터 서버만 쓰던 필드라 잠가도 앱이 깨지지 않는다.
    앱에서 0으로 덮어 하루 상한을 푸는 우회가 막혔다
  - `subscriptionExpiry` / `subscriptionState` / `subscriptionCheckedAt` — 이번에 생긴 필드.
    지금 막지 않으면 나중에 `isSubscribed`를 잠그기 전에 미리
    `isSubscribed: true` + `subscriptionExpiry: "2099-..."`를 써둘 수 있고,
    잠근 뒤엔 서버가 그걸 믿어 **영구 프리미엄**이 된다 (앱 쓰기가 막혀 되돌릴 수도 없다)
  - ⚠️ 규칙 구조를 바꿨다. rules_version 2의 `{document=**}`는 **0개 세그먼트도 매칭**해서
    유저 문서 자신까지 포함한다. 규칙은 OR로 평가되므로 예전처럼 한 블록으로 두면
    필드를 막아도 서브컬렉션 규칙이 그대로 허용한다.
    그래서 `/users/{userId}`와 `/users/{userId}/{sub}/{document=**}`를 분리했다
  - 회원 탈퇴가 유저 문서를 지우면 횟수도 초기화된다. 프로필 전체를 잃는 대가라
    상시 우회 수단은 못 되지만, 완전히 막으려면 탈퇴를 Cloud Function으로 옮겨야 한다

- **구독자가 사진 인식 30회를 못 쓰던 문제 수정** (⚠️ 서버 배포로 즉시 반영됨)
  - 성공 상한(`SUBSCRIBER_PHOTO_LIMIT`)과 시도 상한(`DAILY_PHOTO_ATTEMPT_LIMIT`)이 **둘 다 30**이었다
  - 시도 횟수는 항상 성공 횟수보다 크거나 같으므로, 구독자는 성공 30회에 닿기 전에
    **시도 30회에서 먼저 막혔다**. 10번 실패하면 20번만 쓰고 끝났다
  - 인식 실패 시 횟수를 돌려주는 환불 로직이 구독자에게는 **사실상 동작하지 않았다**
  - 시도 상한을 50으로 올렸다. 어뷰징 방어라는 원래 목적은 유지하면서
    정상 구독자는 닿지 않는 높이가 됐다

- **앱이 Firestore에 쓰던 사용량 기록 제거**
  - 가입 시 초기값(`todayAnalysisCount: 0`, `lastAnalyzedDate: ""`, `isSubscribed: false`)과
    분석 후 구버전 폴백 경로에서 앱이 직접 쓰고 있었다
  - 이 쓰기가 남아 있으면 규칙으로 잠글 수 없다 (잠그는 순간 신규 가입이 실패한다)
  - 값이 없어도 서버는 0으로, 앱은 false로 읽으므로 동작에 차이가 없다.
    신규 가입자는 첫 분석 시점에 서버가 필드를 만든다

- **권장 단백질 계산 오류 수정** (⚠️ 서버 배포로 즉시 반영됨)
  - 권장 칼로리의 **40%를 단백질로 배분**하고 있었다. 체중을 전혀 보지 않아
    2000kcal면 누구나 200g이 나왔고, 70kg 기준 2.9g/kg으로 웬만한 보디빌더보다 높았다
  - 단백질은 칼로리 비율이 아니라 **체중 기준**이 표준이다
    (일반 성인 0.8g/kg, 감량 중 근손실 방지 1.2~2.0g/kg → **1.6g/kg** 적용)
  - 단백질·지방을 먼저 정하고 **남은 칼로리를 탄수화물로** 채운다.
    그래야 세 값의 칼로리 합이 권장 칼로리와 맞는다
  - 지방 비율도 20% → 25%로 올렸다 (일반 권장 범위 20~35%의 하한에 붙어 있었다)
  - 70kg/175cm/30세 남성 예시: 탄 200→220g · 단 200→**112g** · 지 44→49g
  - 계산을 `functions/nutrition.js`로 분리해 **기준이 어디인지 명확히** 했다
  - ⚠️ 앱 `WeekSummary.kt`에 같은 계산이 있다. 한쪽만 고치면 리포트와 화면이 어긋난다
  - 이미 저장된 과거 리포트의 문구는 그대로다 (텍스트로 저장돼 소급 수정 불가)

- **주차 구분선을 누르면 그 주 요약이 펼쳐진다**
  - b24에서 끼니별 칼로리·탄단지를 저장하기 시작했는데 화면에서 쓰는 곳이 없었다.
    파이프만 깔고 물은 안 흘리던 상태를 처음으로 해소한 것
  - 새 화면을 만들지 않고 **이미 스크롤하며 지나가는 자리**에 붙였다
  - 하루 단위 요약은 만들지 않았다. AI 리포트 본문에 이미 끼니별 칼로리가 있어 중복이다.
    주 단위는 리포트가 알려주지 않는 정보라 여기서만 얻을 수 있다
  - 두 단으로 나눈다
    - 기록 일수·운동 일수·하루 평균 순칼로리 → `netCalories`는 예전부터 저장돼 **지난 주도 나온다**
    - 하루 평균 탄단지 → b24 이후 분석한 날만. 한 날도 없으면 이 구간을 통째로 숨긴다
  - **"(N일 기준)"을 반드시 함께 보여준다.** 7일 중 2일만 분석한 주의 평균을 그냥
    "하루 평균"이라 쓰면 한 주 전체로 오해한다
  - 권장 탄단지는 저장하지 않고 `bmr`에서 계산한다.
    ⚠️ `functions/analyzeDiet.js`와 같은 공식이라 한쪽을 고치면 다른 쪽도 고쳐야 한다
  - 여러 주를 동시에 펼칠 수 있다 (주끼리 비교하는 게 목적이라 아코디언은 오히려 불편)
  - 처음엔 텍스트 화살표(`▾`)를 썼는데 실기기에서 거의 안 보였다.
    → 강조색 아이콘으로 바꾸고 터치 영역도 넓혔다. 누를 수 있다는 신호가 없으면 없는 기능이다
  - 차트 라이브러리 없이 `Box` 비율 채우기로 그린다 (의존성 추가 없음)

- **Crashlytics 추가**
  - b24에서 Room 스키마·서버 인증·사진·알림·다국어를 한 번에 바꿨는데,
    정작 실사용자 기기에서 문제가 나도 알 방법이 없었다
  - 실제로 b24 개발 중 앱이 시작하자마자 죽는 문제가 있었고,
    그건 기기를 손에 들고 adb를 붙일 수 있어서 잡은 것이다. 실사용자였다면 그냥 앱을 지웠을 것이다
  - **삼킨 예외도 함께 보고한다** (`CrashReporter`)
    - 이 앱에서 잦은 실패는 앱이 죽는 게 아니라 조용히 실패하는 쪽이다
    - 분석 실패, 사진 인식 실패, `checkProfile` 실패를 비정상 종료가 아닌 형태로 올린다
    - 특히 `checkProfile` 실패는 화면상 "신규 사용자"와 구분이 안 돼서 반드시 필요했다
  - 한도 초과(429)는 정상 동작이라 보고하지 않는다

---

## v1.7.6 (b24) — 2026-07-29

### 스토어 문구

```
[새로운 기능]
• 음식 사진을 찍으면 메뉴를 자동으로 채워줍니다. 직접 타이핑할 필요가 줄어듭니다.
• 정산을 안 한 날 저녁에 알림을 받을 수 있습니다. (설정 > 알림)

[개선]
• 영어를 지원합니다. 기기 언어에 맞춰 화면과 AI 분석 리포트가 함께 바뀝니다.
• 나이를 반영해 기초대사량을 계산합니다. 분석 결과가 더 정확해집니다.
• 분석 결과의 끼니별 칼로리와 탄단지가 기록으로 남습니다.
• 꼭 필요한 업데이트가 있을 때 앱을 켜면 안내해 드립니다.
```

### 상세 내역

- **분석 결과를 구조화해서 저장** (⚠️ 서버 배포 필요)
  - 예전에는 리포트를 긴 문자열 하나로만 받아서, 화면에 뿌리는 것 말고는 할 수 있는 게 없었다.
    끼니별 칼로리도 탄단지도 텍스트에 묻혀 있어 차트도 기간별 집계도 불가능했고,
    매일 분석을 돌려도 쌓이는 건 `netCalories` 숫자 하나뿐이었다
  - 서버 응답에 `structured`를 **추가**했다. `feedback`은 그대로 두어 구버전 앱은 영향이 없다
  - Room에 끼니별 칼로리·탄단지·기초대사량을 컬럼으로 저장 (DB 7 → 8, `MIGRATION_7_8`)
  - b24 이전에 분석한 기록에는 이 값이 없다. 소급 생성이 불가능하므로
    `DailyRecordModel.hasNutritionData`로 걸러서 "데이터 없음"으로 다뤄야 한다

- **분석 횟수 검증을 서버로 이전** (⚠️ 서버 배포 필요)
  - 예전에는 앱이 횟수를 세고 Firestore에 썼다. 앱 데이터를 지우거나 문서를 손대면
    그대로 우회돼서, Gemini 호출 비용이 걸린 문제인데도 막을 방법이 없었다
  - 이제 요청에 Firebase ID 토큰을 실어 보내고, 서버가 트랜잭션으로 세고 차감한다
  - 분석이 실패하면 차감분을 되돌려준다 (실패한 분석까지 세면 사용자만 손해)
  - 날짜는 서울 기준으로 계산한다. 런타임이 UTC라 그냥 두면 한국 자정 이후 9시간 동안 어제로 센다
  - 앱의 사전 확인은 **막는 근거가 아니라 힌트**로만 쓴다
    - 로컬 횟수가 실제보다 클 수 있다 (환불된 분석, 다른 기기에서 쓴 값의 반영 지연)
    - 그 상태로 막으면 남은 횟수가 있는데 구독 창을 보게 되므로,
      막기 직전에 서버 값을 한 번 확인하고 로컬도 함께 맞춘다
    - 확인이 실패하면 **막지 않는다.** 진짜 초과면 서버가 429로 거절하므로,
      통신 장애 때 미리 막아버리는 쪽이 더 나쁜 실패다
    - 429 응답에 담긴 실제 횟수로 로컬을 갱신해 다음 사전 확인이 틀리지 않게 한다
  - `REQUIRE_AUTH = false`로 두어 토큰을 안 보내는 구버전은 예전처럼 통과시킨다.
    **min_version_code를 24로 올려 구버전을 정리한 뒤 true로 바꾸면 우회가 완전히 막힌다**

- **음식 사진으로 메뉴 채우기** (⚠️ 새 함수 `extractMeal` 배포 필요)
  - 식사 입력창의 📷 버튼 → 촬영 → 메뉴명이 입력창에 자동으로 채워진다
  - 결과를 확정하지 않고 **초안**으로 넣는다. AI의 양 추정은 정확하지 않아 사용자가 고쳐야 한다.
    이미 적어둔 내용은 지우지 않고 뒤에 덧붙인다
  - 사진은 **저장하지 않는다.** 768px로 줄여 보내고 텍스트로 바꾼 뒤 임시 파일을 지운다
    (Cloud Storage에 쌓으면 1인당 연 수백 MB인데 다시 볼 일이 거의 없다)
  - 분석 횟수를 소모하지 않고, 사진 인식만의 하루 상한을 따로 둔다
    (**무료 3회 / 구독 30회**, 서버 상수라 앱 배포 없이 조정 가능)
  - 무료도 쓸 수 있게 열어둔 이유: 사진 인식은 곧 입력 부담을 없애는 기능이라
    아예 막으면 무료 사용자가 손 입력에 지쳐 나가고 구독할 사람 자체가 안 생긴다.
    3회면 한두 끼는 사진으로 처리하면서 차이를 느껴 구독 이유가 생긴다
  - 한도에 걸리면 무료 사용자에게는 구독 안내를, 구독자에게는 한도 안내를 띄운다
    ("음식을 못 알아봤다"와 구분해야 다시 찍는 헛수고를 안 한다)
  - `analyzeDiet`과 분리한 이유: 실패해도 분석 경로에 영향이 없고, 타임아웃도 짧게 잡을 수 있다
  - 이 함수는 b24에서 처음 생겨 호출하는 앱이 전부 토큰을 보내므로 인증을 필수로 요구한다

- **서버 코드 파일 분리** (동작 변화 없음)
  - `index.js` 한 파일이 700줄을 넘겨 어디를 고쳐야 할지 찾기 어려웠다
  - `analyzeDiet` / `extractMeal` / `quota` / `labels` / `gemini` 로 나누고
    `index.js`는 배포 대상만 내보낸다. 배포 명령어는 그대로다
  - 무제한 계정(`unlimited_users`)은 사진 인식도 상한 없이 쓴다 (분석과 동일하게 맞춤)
  - 사용량 확인의 Firestore 왕복을 2회 → 1회로 줄였다 (분석 1회당 약 0.5초 단축).
    무제한 계정 조회를 별도 쿼리가 아니라 같은 트랜잭션 안에서 함께 읽는다
  - 사용량 확인에 3초 상한을 뒀다. 부가 기능이 분석 전체를 붙잡으면 안 된다

- **정산 리마인더 알림** (앱 전용, 서버 불필요)
  - 설정 > 알림에서 켜면 매일 밤 9시에 알려준다. 그날 정산을 끝냈으면 울리지 않는다
  - WorkManager로 기기 안에서만 처리한다 (FCM 불필요)
  - 안드로이드 13+ 알림 권한은 스위치를 켜는 시점에 요청한다. 거부하면 켜지 않는다
    (알림이 안 오는데 켜져 있는 것처럼 보이면 더 혼란스럽다)

- **강제/권장 업데이트 안내 추가** (Firebase Remote Config 기반)
  - 앱을 켤 때 `BuildConfig.VERSION_CODE`와 콘솔의 기준값을 비교한다
    - `min_version_code` 미만 → 닫을 수 없는 강제 안내
    - `recommend_version_code` 미만 → 하루 한 번만 뜨는 권장 안내
    - `force_update_message` / `recommend_update_message` → 다이얼로그 본문
      (비우면 각 상황에 맞는 앱 내장 문구를 쓴다)
  - 기준값을 콘솔에 두는 이유는, 서버 응답 형식을 바꿔야 할 때
    **앱 배포 없이** 구버전 사용자를 차단하기 위해서다
  - 검사에 실패하면(네트워크 없음, 타임아웃, Firebase 장애) 무조건 통과시킨다.
    기본값도 0이라 값을 못 받은 사용자의 앱이 잠기는 일은 없다
  - fetch 대기는 4초, 캐시 유효시간은 1시간 (SDK 기본 12시간은 긴급 대응이 안 됨)
  - ⚠️ b23 이하 사용자에게는 이 다이얼로그가 뜨지 않는다. b24부터 적용된다

- **분석 요청에 `birthDate` 추가** (서버 수정 없이 동작)
  - `functions/index.js`는 이미 `birthDate`로 나이·기초대사량을 계산하고 있었는데
    앱이 이 값을 안 보내서 **모든 사용자가 29세로 계산**되고 있었다
  - 서버는 그대로 두고 앱에서 필드만 채워 보내도록 고쳤다

- **회원탈퇴 최종 확인 창에 탈퇴 대상 계정을 표시**
  - 계정을 여러 개 쓰는 사람이 엉뚱한 계정을 지우는 사고를 막는다
  - 되돌릴 수 없는 마지막 단계에서 이메일을 강조색으로 보여준다

- **로그인 직후 `users/{uid}` 문서를 먼저 만든다** (온보딩 이탈 추적)
  - 예전에는 신체 정보 입력 후 [저장 및 시작]을 눌러야만 문서가 생겼다.
    그래서 로그인만 하고 입력 화면에서 나간 사람은 **Authentication에는 계정이 있는데
    Firestore에는 아무것도 없는** 상태가 되어, 가입자 수도 이탈 지점도 알 수 없었다
  - 이제 프로필이 없으면 `email` / `googleName` / `createdAt` / `profileCompleted=false`를
    먼저 기록하고 입력 팝업을 띄운다
  - `profileCompleted`가 false인 문서 = **가입은 했으나 온보딩 미완료**
  - `createdAt`은 최초 로그인 시각으로 고정된다 (프로필 저장은 merge로 바꿔 덮어쓰지 않는다)
  - 기존 사용자 문서에는 앱을 켤 때 `profileCompleted=true`가 자동으로 채워진다
  - 스텁 쓰기가 실패해도 로그인 흐름은 막지 않는다 (다음 실행 때 보정된다)

- **다국어 지원 (영어 / 한국어)**
  - 앱 화면: 하드코딩된 한글을 모두 문자열 리소스로 뺐다
    - `res/values/strings.xml` = **영어(기본·폴백)**, `res/values-ko/strings.xml` = 한국어
    - 기본을 영어로 둔 이유: 번역이 없는 언어(프랑스어 등)의 기기가 폴백으로 떨어질 때
      한국어보다 영어가 읽을 수 있는 확률이 높다. 한국어 기기는 어차피 `values-ko`를 쓴다
    - ViewModel/Repository는 토스트·예외 문구를 위해 `@ApplicationContext`를 주입받는다
    - `CategoryInfo`는 문자열 대신 `@StringRes` ID를 들고 있도록 바꿨다
  - AI 분석 리포트: 요청에 `language`(BCP-47 태그)를 실어 보내고, 서버가 그 언어로 응답한다
    - 서버의 고정 문구는 `functions/index.js`의 `LABELS` 표에서 언어별로 꺼낸다
    - AI가 쓰는 문장(메뉴명·총평 등)은 프롬프트에 출력 언어를 지시해 처리한다
    - `language`가 없으면(구버전 앱) 한국어로 떨어져 **기존 사용자는 지금과 완전히 동일**하다
    - 지원하지 않는 언어가 오면 한국어가 아니라 영어로 응답한다
  - `locales_config.xml` 추가 → 안드로이드 13 이상에서 [설정 > 앱 > 언어]로 앱 언어만 따로 지정 가능

- **분석 요청에 `appVersion` 추가**
  - 지금 서버는 이 값을 쓰지 않는다 (구조 분해에 없으면 그냥 무시된다)
  - 나중에 서버가 버전별로 응답을 분기하거나 구버전에 안내 문구를 내려주려면
    앱이 먼저 버전을 보내고 있어야 해서 미리 심어둔다

---

## v1.7.5 (b23) — 2026-07-28

### 스토어 문구

```
[개선]
• 정산 화면 맨 위에서 그날의 순칼로리를 바로 볼 수 있습니다.
• 지난 날짜를 열어도 그날 걸음 수가 자동으로 채워집니다. (비어 있을 때만)
• 걸음 수를 다시 불러오는 새로고침 버튼을 추가했습니다.
• 분석 중에 진행 단계와 경과 시간을 보여줍니다.

[수정]
• 분석이 끝난 뒤 결과로 자동 이동하지 않던 문제를 수정했습니다.
• 분석이 정상 처리됐는데도 실패로 표시되던 문제를 수정했습니다.
```

b22와 사용자가 체감하는 차이는 없어 문구는 그대로 둔다.

### 상세 내역

- 가입일시(`createdAt`)를 밀리초 숫자 대신 **Firestore Timestamp**로 저장
  - 콘솔에서 `1785108766791` 대신 날짜/시간으로 보인다
  - 예전 문서는 앱을 한 번 켜면 자동으로 변환된다 (읽을 때는 숫자·Timestamp 둘 다 처리)
  - 이메일 보정과 한 번의 쓰기로 묶어 통신 횟수는 늘지 않았다
  - Room의 `createdAt`은 `Long` 그대로라 스키마 변경 없음

---

## v1.7.4 (b22) — 2026-07-28

### 스토어 문구

```
[개선]
• 정산 화면 맨 위에서 그날의 순칼로리를 바로 볼 수 있습니다.
• 지난 날짜를 열어도 그날 걸음 수가 자동으로 채워집니다. (비어 있을 때만)
• 걸음 수를 다시 불러오는 새로고침 버튼을 추가했습니다.
• 분석 중에 진행 단계와 경과 시간을 보여줍니다.

[수정]
• 분석이 끝난 뒤 결과로 자동 이동하지 않던 문제를 수정했습니다.
• 분석이 정상 처리됐는데도 실패로 표시되던 문제를 수정했습니다.
```

### 상세 내역
- 무제한 계정 등록 방식을 배열에서 **문서 ID = 이메일**로 변경
  - `unlimited_users` 컬렉션에 이메일을 문서 ID로 하는 빈 문서를 만들면 된다
  - 본인 문서만 읽도록 보안 규칙을 걸 수 있어 등록된 이메일 목록이 노출되지 않는다
    (배열은 읽는 순간 다른 사람 이메일까지 다 보였다)
- 사용자 정보에 **구글 로그인 이메일** 저장 추가
  - 기존 사용자는 업데이트 후 앱을 한 번 켜면 자동으로 채워진다 (재로그인 불필요)
  - DB 버전 6 → 7. 마이그레이션(`MIGRATION_6_7`)을 정의해
    기존 정산 기록 캐시가 지워지지 않도록 함
  - 전화번호는 구글 로그인으로 받을 수 없어 제외 (별도 SMS 인증 필요)

---

## v1.7.3 (b21) — 2026-07-27

### 개선
- **정산 화면에서 그날의 순칼로리를 한눈에 볼 수 있도록 변경**
  - 기존에는 순칼로리가 AI 레포트 본문 글 속에만 있어 찾아 읽어야 했음
  - 상단바 날짜 아래에 순칼로리를 함께 표시 (적자는 초록 / 흑자는 빨강)
  - 스크롤 위치나 레포트 길이와 상관없이 항상 보인다
- **지난 날짜도 그날의 걸음 수가 자동으로 채워지도록 변경**
  - 기존에는 오늘 걸음 수만 자동 기입됐음
  - 지난 날짜를 열면 **걸음수가 비어 있을 때만** 그날 걸음 수를 채운다
    (이미 저장된 값이나 직접 입력한 값은 덮어쓰지 않음)
  - 걸음수 새로고침 버튼도 모든 날짜에서 쓸 수 있게 함
  - 30일보다 오래된 날짜도 채울 수 있도록 Health Connect
    "과거 데이터 읽기" 권한(READ_HEALTH_DATA_HISTORY)을 추가로 요청
    (지원하는 기기에서만 요청하며, 거부해도 최근 30일치는 그대로 동작)

### 내부 수정 (사용자에게 보이지 않음)
- 분석 횟수 무제한 계정을 코드 하드코딩에서 **Firestore 조회**로 변경
  - 앱을 새로 배포하지 않아도 대상을 바꿀 수 있다
  - 조회 실패(오프라인) 시 마지막으로 확인된 값 사용
- 결과 카드 자동 스크롤이 동작하지 않던 문제
  - 위치 측정을 AnimatedVisibility 안쪽에서 해 좌표 기준이 어긋나 있었음

---

## v1.7.2 (b20) — 2026-07-27

### 개선
- **AI 분석 중 진행 상황이 한눈에 보이도록 변경**
  - 버튼 안의 작은 스피너 대신 화면 전체를 덮는 안내 팝업 표시
  - 경과 시간(초)과 진행 단계 문구를 함께 보여줌
    (식단 읽는 중 → 칼로리 계산 → 운동·걸음 반영 → 피드백 정리)
  - 분석 중 뒤로가기를 누르면 안내 후 화면에 머무름 (결과를 놓치지 않도록)
- **분석이 끝난 순간을 확실히 알 수 있도록 변경**
  - 완료 시 진동 알림
  - 결과 카드가 나타나면서 그 위치로 자동 스크롤
  - 방금 나온 결과에는 강조 테두리와 "방금 완료" 배지 표시
  - 결과가 이미 있으면 버튼 문구가 "다시 분석하기"로 바뀜

### 수정
- **걸음수가 그날 저장된 기록이 있어야만 표시되던 문제**
  - 걸음 수를 읽어와도 정산 데이터 불러오기가 뒤늦게 끝나면서 0으로 덮어쓰던 문제
  - 이제 데이터 로드가 끝난 뒤 걸음 수를 다시 반영한다
- 걸음수 입력창에 **새로고침 버튼** 추가
  - 직접 입력해 둔 값도 최신 걸음 수로 되돌릴 수 있음
- 분석 요청이 30초 만에 끊겨 정상 분석도 실패로 표시되던 문제
  - 서버 처리 한도(120초)에 맞춰 응답 대기 시간을 늘림

### 내부 수정 (사용자에게 보이지 않음)
- 오늘의 정산 화면 진입 시 데이터 불러오기가 재구성마다 반복 호출되던 문제
  (입력 중인 내용이 초기화될 수 있었음)
- 걸음수 권한 요청 팝업이 중복으로 뜨지 않도록 가드 추가
- 사용하지 않던 분석 결과 스트리밍 코드 정리

---

## v1.7.1 (b19) — 2026-07-23

### 개선
- 뒤로가기가 항상 메인으로 가던 동작을 **직전 화면으로 되돌아가도록** 변경
  - 예: 몸무게 그래프 → 정산 상세 → 뒤로가기 = 몸무게 그래프
  - 화면 이동 기록(back stack)을 쌓아 들어온 경로를 그대로 되짚는다
  - 화면 이름뿐 아니라 **그 화면이 보던 날짜까지 함께 기록**한다.
    (정산 A → 그래프 → 정산 B → 뒤로 두 번 = 정산 A. 예전엔 날짜가 공용 변수라 정산 B가 나왔다)
- 몸무게 그래프에서 정산 상세에 갔다 돌아와도 **보던 스크롤 구간이 유지**되도록 수정

### 내부 수정 (사용자에게 보이지 않음)
- 그래프 화면에서 기록 데이터가 갱신되면 스크롤이 기준 날짜로 되돌아가던 문제
  - 현재 구조에서는 그래프를 보는 동안 기록을 쓸 수 없어 재현되지 않으나,
    이후 백그라운드 동기화가 추가되면 드러날 수 있어 미리 정리
- 설정 화면에서 컴포지션 도중 상태를 변경하던 코드 제거 (재구성 루프 위험)

---

## v1.7.0 (b18) — 2026-07-23

### 신규
- **몸무게 추이 그래프 화면** 추가
  - 정산 입력/상세 화면 우측 상단 그래프 아이콘으로 진입
  - 진입한 화면의 날짜를 기준으로 열리고, 좌우 스와이프로 전체 기간 조회
  - 이전 날짜 대비 몸무게가 바뀐 날만 표시 (같은 값이 이어지는 구간은 생략)
  - 점을 누르면 위에 정보 표시, 한 번 더 누르면 그날 정산으로 이동
- **설정 화면** 추가 (메인 우측 상단 톱니바퀴)
  - 신체 정보(키 / 시작 몸무게 / 성별 / 생년월일) 수정 기능
  - 로그아웃 · 회원탈퇴를 설정 화면으로 이동
  - 회원탈퇴는 전용 화면 + 동의 체크 + 최종 확인까지 3단계로 분리 (오클릭 방지)
- 프로필 시트에 구글 계정 프로필 사진 표시

### 수정
- 설정 / 그래프 화면에서 시스템 뒤로가기 시 앱이 종료되던 문제

---

## v1.6.4 (b17) — 2026-07-23

### 수정
- 최근 추이 차트에서 막대를 눌러 상세로 이동한 뒤 돌아와도
  보던 가로 스크롤 위치가 그대로 유지되도록 수정 (기존에는 맨 끝으로 초기화됨)

---

## v1.6.3 (b16) 이전

이 파일을 만들기 전 버전. 변경 내역은 git 커밋 로그 참고.
