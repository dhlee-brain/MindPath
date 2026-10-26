# 마음의 길 (MindPath)

> 딴생각에 빠졌다는 걸 알아차리는 순간을 기록하는 명상 앱

명상을 하다 보면 금방 생각에 빠집니다. **마음의 길**은 생각에 빠져 있었다는 걸 알아차렸을 때 화면을 한 번 터치해 다시 호흡과 몸으로 돌아오게 하고, 그 순간들을 기록해 세션이 끝난 뒤 얼마나 자주 딴생각을 했는지 돌아볼 수 있게 해 줍니다.

명상을 해보고 싶지만 집중이 잘 안 되는 **명상 입문자**를 위해 만들었습니다.

## 주요 기능

- **다이얼로 세션 시작**: 원형 버튼을 360도 돌려서 세션을 시작합니다.
- **시간 모드 / 자유 모드**
  - 시간 모드: 프리셋(1·3·5·10·15·20분)이나 직접 정한 시간 동안 진행하고, 끝나면 알림을 줍니다.
  - 자유 모드: 시간 제한 없이 진행하고, 원할 때 뒤로가기로 마칩니다.
- **알아차림 터치**: 세션 중 화면을 터치하면 물결이 퍼지고(AGSL 셰이더), 터치한 시각이 기록됩니다.
- **소감 기록**: 세션을 마칠 때 그 순간의 느낌을 짧게 남깁니다.
- **기록**: 달력과 세션 카드로 다시 봅니다.
  - 총 명상 시간과 명상한 날 수
  - 알아차림 터치 타임라인과 모드 태그
  - 밀어서 삭제하고 되돌리기
- **설정**: 종료 알림(싱잉볼 소리 / 진동 / 소리 + 진동 / 없음)을 고르고, 사용법을 다시 볼 수 있습니다.
- **온보딩**: 화면을 직접 터치해 보면서 사용법을 익힙니다.

## 기술 스택

| 분류 | 사용 기술 |
|---|---|
| 언어 | Kotlin 2.0 |
| UI | Jetpack Compose, Material 3 |
| 아키텍처 | MVVM (ViewModel + StateFlow) |
| 로컬 DB | Room 2.8 (세션 / 터치 기록, 스키마 마이그레이션) |
| 설정 저장 | DataStore Preferences |
| 내비게이션 | Navigation Compose |
| 그래픽 | AGSL `RuntimeShader` (물결 효과) |
| 달력 | [kizitonwose/Calendar](https://github.com/kizitonwose/Calendar) (Compose) |
| 빌드 | Gradle (Kotlin DSL, Version Catalog), R8 코드 축소/난독화 |

- **minSdk 33** (Android 13 이상): `RuntimeShader`를 쓰기 위해서입니다.
- **targetSdk 36**

## 프로젝트 구조

```
app/src/main/java/com/dhlee/mindpath/
├── MainActivity.kt / MindPathApp.kt   # 진입점, 온보딩 여부에 따른 화면 분기, NavHost
├── MyApplication.kt                   # Repository 싱글톤 보관
├── data/                              # Room(Entity, Dao, Database) + DataStore 설정 저장소
├── viewmodel/                         # Timer / Meditation / Settings ViewModel, SessionMode, EndAlert
└── ui/
    ├── screens/                       # 명상(DialStart), 세션(Ripple), 기록, 설정, 온보딩
    ├── components/                    # 다이얼, 셰이더, 달력, 세션 카드, 다이얼로그 등
    └── theme/                         # 색상, 글꼴(Noto Sans KR, 나눔손글씨)
```

## 빌드

1. Android Studio(최신 안정 버전)에서 프로젝트를 엽니다.
2. Android 13 이상 기기나 에뮬레이터에서 `app`을 실행합니다.

```bash
./gradlew assembleDebug
```

> release 빌드 타입은 기기 테스트를 위해 임시로 debug 키로 서명되어 있습니다.
> 스토어 제출용 번들은 **Build > Generate Signed Bundle**에서 업로드 키로 만들어야 합니다.

## 개인정보 처리방침

[docs/privacy.md](docs/privacy.md)

## 버전 기록

| 버전 | 주요 내용 |
|---|---|
| 1.1.0 | 자유 모드, 종료 시 소감 입력 창 통합, 기록에 모드 태그, 설정 탭(종료 알림 선택) |
| 1.0.2 | 세션 삭제(밀어서 삭제 + 되돌리기), Noto Sans KR 글꼴 통일, 스플래시 정리, 맞춤법 수정 |
| 1.0.1 | 개인정보 처리방침 추가 |
| 1.0.0 | 비공개 테스트 첫 버전 |
