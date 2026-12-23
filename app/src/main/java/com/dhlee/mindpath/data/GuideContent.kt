package com.dhlee.mindpath.data

/**
 * 7일 가이드의 내용.
 * 문구만 바꾸고 싶으면 이 파일의 문자열만 고치면 됨 (화면 코드는 건드릴 필요 없음).
 */
data class GuideDay(
    val day: Int,                  // 1 ~ 7
    val title: String,             // 명상 탭 가이드 카드에 보이는 그날 주제
    val minutes: Int,              // 세션 시간 (분)
    val touchEnabled: Boolean,     // false면 세션 중 터치를 기록하지 않음 (Day 1)
    val sessionHint: String,       // 세션 화면 하단 안내 문구
    val reflectionPrompt: String,  // 마칠 때 소감 창의 질문
    val pages: List<GuidePage>,
)

/**
 * 안내 한 장. 본문은 lead + emphasis(강조 색) + tail 순서로 이어 붙여 보여줌.
 */
data class GuidePage(
    val eyebrow: String,
    val lead: String,
    val emphasis: String,
    val tail: String,
    val large: Boolean = false,    // 첫 장(제목)과 마지막 장은 글자를 크게
    val sub: String? = null,       // 하단에 덧붙이는 한 줄 설명
    val example: GuideExample? = null,
)

/** 예시 카드: 생각이 이어지는 모양(chain)과 설명 */
data class GuideExample(
    val isGood: Boolean,           // true: "이때 터치해요" / false: "터치하지 않아요"
    val label: String,
    val chain: List<String>,
    val result: String,
)

object GuideContent {
    const val TOTAL_DAYS = 7

    private const val TOUCH_HINT = "생각에 빠졌음을 알아차렸을 때\n화면을 터치하여 돌아와 보세요"
    private const val DEFAULT_PROMPT = "지금의 느낌이나 감정을 짧게 남겨보세요."

    private fun lastPage(emphasis: String = "호흡", tail: String = "을 느껴 보세요.") = GuidePage(
        eyebrow = "이제 시작해요",
        lead = "편안히 앉아\n눈을 감고,\n",
        emphasis = emphasis,
        tail = tail,
        large = true,
    )

    val days: List<GuideDay> = listOf(
        GuideDay(
            day = 1,
            title = "그냥 앉아 보기",
            minutes = 3,
            touchEnabled = false,
            sessionHint = "오늘은 터치 없이 호흡만 느껴 보세요",
            reflectionPrompt = "마음이 얼마나 자주 다른 곳에 가 있었나요?",
            pages = listOf(
                GuidePage("DAY 1 · 3분", "", "그냥 앉아", " 보기", large = true,
                    sub = "7일 동안 하루에 한 걸음씩 함께 걸어가요."),
                GuidePage("자세", "편안하게 앉아\n어깨의 힘을 빼 보세요.\n\n", "허리는 곧게", ",\n몸은 부드럽게."),
                GuidePage("호흡", "코로 들어오고 나가는\n숨을 느껴 보세요.\n\n", "바꾸려 하지 않고", "\n그저 지켜보기만 해요."),
                GuidePage("오늘은 터치하지 않아요", "마음이 다른 곳으로\n흘러가도 괜찮아요.\n\n오늘은 ",
                    "마음이 얼마나 자주 떠나는지", "\n가만히 느껴 보는 날이에요."),
                lastPage(),
            ),
        ),
        GuideDay(
            day = 2,
            title = "언제 터치하나요?",
            minutes = 3,
            touchEnabled = true,
            sessionHint = TOUCH_HINT,
            reflectionPrompt = "알아차린 순간, 어떤 생각을 하고 있었나요?",
            pages = listOf(
                GuidePage("DAY 2 · 3분", "", "언제 터치", "하나요?", large = true,
                    sub = "오늘은 이 앱에서 가장 중요한 한 가지를 연습해요."),
                GuidePage("생각은 계속 떠올라요", "명상을 하다 보면\n생각은 쉬지 않고 떠올라요.\n\n그건 실패가 아니라\n",
                    "아주 자연스러운 일", "이에요."),
                GuidePage("이럴 땐 그냥 두세요", "생각이 떠오를 때마다\n", "터치하지는 않아요.", "",
                    example = GuideExample(false, "터치하지 않아요", listOf("점심 뭐 먹지?"),
                        "떠오르자마자 누르면 명상이 계속 끊겨요.\n생각이 떠오르는 건 그냥 두세요.")),
                GuidePage("바로 이 순간", "생각을 따라 한참 흘러가다가\n", "“아, 딴생각하고 있었네”",
                    "\n알아차린 순간에만 터치해요.",
                    example = GuideExample(true, "이때 터치해요", listOf("점심 메뉴", "그 식당", "지난주 약속", "주말 계획"),
                        "…한참 흘러간 뒤 “아!” 하고 알아차린 그 순간,\n한 번 터치하고 호흡으로 돌아와요.")),
                GuidePage("터치의 의미", "터치는 실수를 적는 게 아니라\n", "돌아온 순간",
                    "을 기록하는 거예요.\n\n알아차렸다면\n이미 잘하고 있는 거예요."),
                lastPage(),
            ),
        ),
        GuideDay(
            day = 3,
            title = "부드럽게 돌아오기",
            minutes = 5,
            touchEnabled = true,
            sessionHint = "알아차렸다면 터치하고\n숨 한 번과 함께 부드럽게 돌아오세요",
            reflectionPrompt = "돌아올 때 마음이 어땠나요?",
            pages = listOf(
                GuidePage("DAY 3 · 5분", "", "부드럽게", " 돌아오기", large = true,
                    sub = "알아차린 다음이 오늘의 주제예요."),
                GuidePage("어제를 떠올려 봐요", "딴생각을 알아차렸을 때\n혹시 ", "“또 놓쳤네”", "\n하고 아쉬웠나요?"),
                GuidePage("알아차림은 성공이에요", "생각에 빠졌던 건 실패가 아니에요.\n\n", "알아차린 그 순간",
                    "이\n명상이 일어난 순간이에요.",
                    example = GuideExample(true, "이렇게 돌아와요", listOf("알아차림", "터치", "숨 한 번", "다시 호흡으로"),
                        "자책 대신 숨을 한 번 느끼며, 길 잃은 강아지를 데려오듯 부드럽게 돌아와요.")),
                GuidePage("횟수의 의미", "알아차림 횟수가 많다면\n", "그만큼 자주 돌아온 것",
                    "이에요.\n\n숫자는 점수가 아니라\n돌아온 발자국이에요."),
                lastPage(),
            ),
        ),
        GuideDay(
            day = 4,
            title = "몸이라는 닻",
            minutes = 5,
            touchEnabled = true,
            sessionHint = "생각을 알아차리면 터치하고\n몸의 감각으로 돌아와 보세요",
            reflectionPrompt = "오늘 가장 편한 닻은 어디였나요?",
            pages = listOf(
                GuidePage("DAY 4 · 5분", "", "몸", "이라는 닻", large = true,
                    sub = "호흡이 잘 느껴지지 않는 날을 위한 연습이에요."),
                GuidePage("닻이란", "배가 파도에 떠밀려도\n닻이 있으면 제자리로 돌아오죠.\n\n명상에서는 ", "돌아올 곳",
                    "이\n닻이 되어 줘요."),
                GuidePage("몸의 감각", "호흡이 잘 느껴지지 않으면\n", "몸의 감각", "으로 돌아와도 돼요.",
                    example = GuideExample(true, "이런 곳으로 돌아와요", listOf("바닥에 닿은 발", "포갠 손", "앉은 자리의 무게"),
                        "가장 또렷하게 느껴지는 곳 하나를 골라,\n오늘의 닻으로 삼아요.")),
                GuidePage("오늘의 순서", "호흡을 느끼다가\n생각에 빠진 걸 알아차리면\n터치하고, ", "몸의 감각", "으로 돌아와요."),
                lastPage(emphasis = "몸의 무게", tail = "를 느껴 보세요."),
            ),
        ),
        GuideDay(
            day = 5,
            title = "찾아오는 것들과 함께 앉기",
            minutes = 7,
            touchEnabled = true,
            sessionHint = "소리와 감정은 지나가게 두고\n끌려갔음을 알아차리면 터치하세요",
            reflectionPrompt = "오늘 찾아온 소리나 감정이 있었나요?",
            pages = listOf(
                GuidePage("DAY 5 · 7분", "", "찾아오는 것들", "과\n함께 앉기", large = true,
                    sub = "밀어내지 않고 지나가게 두는 연습이에요."),
                GuidePage("소리", "자동차 소리, 사람 목소리…\n소리가 들리면\n", "“소리가 들리네”", "\n하고 알아차리기만 해요."),
                GuidePage("감정", "답답함, 지루함, 조급함도\n찾아올 수 있어요.\n\n", "없애려 하지 말고",
                    "\n구름처럼 지나가게 둬요."),
                GuidePage("언제 터치하나요", "소리나 감정에\n", "끌려가 한참 머물다가", "\n알아차렸을 때 터치해요.",
                    example = GuideExample(true, "이때 터치해요", listOf("차 소리", "어디 가는 차지?", "나도 여행 가고 싶다", "아!"),
                        "소리를 듣는 건 괜찮아요. 소리를 따라 생각이 흘러갔다는 걸 알아차린 순간에 터치해요.")),
                lastPage(),
            ),
        ),
        GuideDay(
            day = 6,
            title = "내 마음의 길 보기",
            minutes = 10,
            touchEnabled = true,
            sessionHint = "$TOUCH_HINT\n끝나면 기록 탭에서 오늘 세션을 펼쳐 보세요",
            reflectionPrompt = "오늘 기록에서 무엇이 눈에 띄었나요?",
            pages = listOf(
                GuidePage("DAY 6 · 10분", "", "내 마음의 길", " 보기", large = true,
                    sub = "조금 길게 앉고, 끝난 뒤 기록을 함께 읽어요."),
                GuidePage("기록 막대", "세션 기록의 막대에 찍힌\n세로줄 하나하나가\n", "돌아온 순간", "이에요."),
                GuidePage("패턴 찾기", "줄이 ", "어디에 몰려 있는지", "\n살펴보세요.",
                    example = GuideExample(true, "이런 모양이 보일 수 있어요", listOf("초반에 많음", "중반엔 뜸함", "후반에 다시 늘어남"),
                        "패턴에 좋고 나쁨은 없어요.\n내 마음이 움직이는 모양을 알아 가는 거예요.")),
                GuidePage("오늘은 10분", "지금까지보다 조금 길어요.\n\n길게 느껴지면\n", "숨 하나만 더",
                    " 지켜본다는\n마음으로 앉아 보세요."),
                lastPage(),
            ),
        ),
        GuideDay(
            day = 7,
            title = "혼자 걸어가기",
            minutes = 10,
            touchEnabled = true,
            sessionHint = TOUCH_HINT,
            reflectionPrompt = "7일 전과 비교해 무엇이 달라졌나요?",
            pages = listOf(
                GuidePage("DAY 7 · 10분", "", "혼자", " 걸어가기", large = true,
                    sub = "7일 가이드의 마지막 연습이에요."),
                GuidePage("돌아보기", "첫날 3분이 길게 느껴졌다면\n오늘은 10분을 앉게 됐어요.\n\n", "그 자체로 충분해요.", ""),
                GuidePage("기억할 한 가지", "생각에 빠져 있다가\n", "알아차린 순간에만", " 터치하고\n호흡으로 돌아와요."),
                GuidePage("이제 나만의 길로", "내일부터는\n", "시간 모드나 자유 모드", "로\n나만의 길을 걸어가요."),
                lastPage(),
            ),
        ),
    )

    /** 범위를 벗어난 값이 와도 크래시 없이 가장 가까운 날로 */
    fun day(day: Int): GuideDay = days[(day - 1).coerceIn(0, days.lastIndex)]

    /** 가이드가 아닌 일반 세션의 소감 질문 */
    const val DEFAULT_REFLECTION_PROMPT = DEFAULT_PROMPT
}
