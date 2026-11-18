# AGENTS.md

이 저장소에서 코드를 작성하는 AI 에이전트와 사람이 따르는 규칙입니다. 작업을 시작하기 전에 이 파일 전체와 `docs/PRD.md`의 해당 화면 절을 읽습니다.

## 1. 프로젝트

- voteit: 질문 카드를 상하좌우로 밀어 투표하는 Android 앱입니다. 모바일프로그래밍 그룹 5의 2주 팀 프로젝트입니다.
- 패키지: `com.mochaive.voteit`
- 팀: 박상욱(기획·팀장), 이동현, 정근주

## 2. 판단 기준

1. **동작의 기준은 `docs/PRD.md`입니다.** 화면 문구, 버튼 활성 조건, 이동 규칙, 오류 문구는 PRD에 적힌 그대로 구현합니다.
2. **PRD에 없는 동작은 만들지 않습니다.** 필요하면 작업을 멈추고 사람에게 질문을 남깁니다. 질문에는 막힌 지점과 선택지를 적습니다. 기획자가 PRD를 고친 뒤에 구현합니다.
3. **PRD와 이 파일이 충돌하면 작업을 멈추고 사람에게 알립니다.**
4. PRD 0장의 "확정 필요" 항목은 본문에 적힌 기본값으로 구현합니다.
5. `docs/proposal.pdf`(프로젝트 제안서)는 배경 자료입니다. 제안서와 PRD가 다르면 PRD를 따릅니다.

## 3. 기술 스택

| 영역 | 사용 |
|---|---|
| 언어·UI | Kotlin, Jetpack Compose, Material 3 |
| 구조 | MVVM: ViewModel + `StateFlow` |
| 내비게이션 | Navigation 3 (`navigation3-runtime`, `navigation3-ui`, `lifecycle-viewmodel-navigation3`) |
| 백엔드 | supabase-kt (`auth-kt`, `postgrest-kt`) + Ktor OkHttp 엔진 |
| 직렬화 | kotlinx-serialization |
| 테스트 | JUnit 4, `kotlinx-coroutines-test`, Compose UI Test |
| 의존성 관리 | `gradle/libs.versions.toml` (version catalog) |

- 의존성은 version catalog로만 추가합니다. 새 라이브러리는 사람의 승인 없이 추가하지 않습니다.
- 다음 라이브러리는 쓰지 않습니다: Hilt, Retrofit, Room, Navigation 2(`navigation-compose`), `material-icons-extended`.

## 4. 폴더와 담당

```
app/src/main/java/com/mochaive/voteit/
├─ VoteitApp.kt, MainActivity.kt, AppContainer.kt   박상욱
├─ navigation/        Routes.kt, VoteitNavHost.kt    박상욱
├─ core/model/        모델, directionsFor()          박상욱
├─ core/designsystem/ theme/, component/            박상욱
├─ data/<domain>/     인터페이스·Fake               박상욱
│                     Supabase 구현                 아래 표
└─ feature/<screen>/  Screen, ViewModel             아래 표
app/src/main/res/values/strings_<feature>.xml       해당 화면 담당
supabase/migrations/                                파일마다 작성자 (아래 규칙)
supabase/seed.sql                                   정근주
docs/PRD.md                                         박상욱
```

| 담당 | `feature/` | `data/` Supabase 구현 |
|---|---|---|
| 박상욱 | `feed/` (카드 `card/` 포함) | — |
| 이동현 | `login/`, `result/` | `auth/`, `feed/`, `result/` |
| 정근주 | `profilesetup/`, `question/`, `profile/`, `opinion/` | `question/`, `opinion/`, `profile/` |

- 작업할 수 있는 범위는 이슈 담당자가 소유한 폴더와 파일입니다. 위 표와 트리에서 담당자 이름이 붙은 곳이 소유 범위입니다.
- 마이그레이션은 누구나 새 파일로 추가할 수 있습니다. 자기 이슈의 RPC나 쿼리에 필요한 범위만 담습니다. 기존 테이블의 컬럼이나 RLS를 바꾸는 마이그레이션은 박상욱이 승인합니다.
- 다른 사람이 소유한 기존 코드를 바꿔야 하면 작업을 멈추고 사람에게 알립니다. 소유자가 승인하면 진행합니다.

## 5. 코드 규칙

### 5.1 화면 (`feature/`)

- 화면 하나는 `XxxScreen.kt`와 `XxxViewModel.kt`로 이루어집니다.
- 화면 상태는 화면마다 `data class XxxUiState`로 정의하고, ViewModel이 `StateFlow<XxxUiState>`로 내보냅니다.
- Composable은 `collectAsStateWithLifecycle()`로 상태를 읽습니다.
- 화면은 `NavBackStack`이나 내비게이션 API를 직접 다루지 않습니다. 이동이 필요하면 파라미터로 받은 이벤트 람다(`onNext: () -> Unit` 등)만 호출합니다. 람다와 실제 이동의 연결은 `VoteitNavHost.kt`에서만 합니다.
- ViewModel은 `viewModelFactory { initializer { … } }`로 만듭니다. Repository는 `AppContainer`에서 받습니다.
- 로딩·빈 상태·오류는 `core/designsystem/component/StateViews.kt`의 컴포넌트로 표시합니다.

### 5.2 디자인

- 색, 글꼴, 간격은 Theme 값(`MaterialTheme.colorScheme`, `MaterialTheme.typography`, 디자인 시스템 상수)만 씁니다. 화면 코드에 `Color(0xFF…)`나 임의의 dp 값을 직접 쓰지 않습니다.
- 방향별 색은 `DirectionColors`, 방향 계산은 `directionsFor(count)`만 씁니다. 방향 규칙을 화면에서 다시 구현하지 않습니다.
- 아이콘은 필요한 것만 Vector Asset으로 `res/drawable`에 추가합니다.
- 화면 문구는 `strings_<feature>.xml`에 둡니다. 문구 내용은 PRD의 따옴표 안 글자를 그대로 씁니다.

### 5.3 데이터 (`data/`)

- 도메인 폴더 하나에 `XxxRepository`(인터페이스), `FakeXxxRepository`, `SupabaseXxxRepository`를 둡니다.
- Supabase 호출은 `SupabaseXxxRepository` 안에서만 합니다. ViewModel과 화면에서는 Supabase를 직접 호출하지 않습니다.
- 인터페이스를 바꿔야 하면 작업을 멈추고 사람에게 알립니다. 인터페이스를 바꾸면 Fake와 다른 사람의 코드도 함께 바뀌기 때문입니다.
- 모델은 `core/model`의 `@Serializable` 클래스를 그대로 씁니다. DB 컬럼 이름은 `@SerialName("snake_case")`로 맞춥니다. DTO나 mapper를 따로 만들지 않습니다.
- 질문과 선택지는 중첩 조회(`*, options(*)`)로 한 번에 받습니다.
- Fake와 실제 구현의 전환은 `local.properties`의 `voteit.real` 목록으로 합니다 (예: `voteit.real=auth,feed`). `auth` 외의 Repository를 실제로 쓰려면 `auth`도 실제여야 합니다.

### 5.4 Supabase

- 앱에는 anon key만 넣습니다. service_role key는 어디에도 넣지 않습니다.
- URL과 key는 `local.properties`에서 `BuildConfig`로 읽습니다. 커밋하지 않습니다.
- 스키마, RLS, RPC의 변경은 새 마이그레이션 파일로만 합니다 (`supabase migration new <설명>`). 이미 merge된 마이그레이션 파일은 고치지 않습니다.
- RPC는 기본값인 `security invoker`로 만듭니다. `security definer`는 PRD 11.3에 definer로 적힌 함수에만 쓰고, 아래 세 가지를 모두 적용합니다.
  - 함수 안에서 `auth.uid()`로 호출자를 확인합니다.
  - `set search_path = ''`를 설정합니다.
  - 실행 권한은 `PUBLIC`과 `anon`에서 회수하고 `authenticated`에만 부여합니다.
- 익명 의견의 작성자 정보는 RPC 응답에 넣지 않습니다.
- 원격 DB에 대해 다음 명령은 실행하지 않습니다: `supabase db reset --linked`, `--db-url`을 쓴 reset, `supabase db push`. 원격 적용은 PR이 merge된 뒤 박상욱이 합니다.

### 5.5 제스처

- 방향 판정과 임계 거리 계산은 `feature/feed/card/SwipeGesture.kt`의 순수 함수로 둡니다.
- 수치(24dp, 120dp, 15°, 500ms, 8dp)는 그 파일의 상수로만 둡니다. 값은 기획자의 승인 없이 바꾸지 않습니다.

## 6. 검증

PR을 올리기 전에 아래 명령을 실행하고, 모두 통과해야 합니다.

```bash
./gradlew assembleDebug testDebugUnitTest
```

- 순수 로직(방향 판정, 입력 검사)과 ViewModel에는 JUnit 테스트를 둡니다. ViewModel 테스트는 Fake Repository를 씁니다.
- 화면을 바꿨다면 PR에 스크린샷을 첨부합니다.
- definer 함수를 추가했다면 PR에 확인 결과 두 가지를 첨부합니다.
  - 다른 계정으로 조회했을 때 남의 데이터나 익명 작성자가 보이지 않는다는 결과
  - 로그인하지 않으면 호출이 거부된다는 결과

## 7. Git

- `develop`이 기본 브랜치입니다. `main`은 아직 없습니다. 프로젝트 완료 시 최종 시연 빌드용으로 만듭니다.
- `main`과 `develop`에는 직접 push하지 않습니다. force push도 하지 않습니다.
- 브랜치: `<type>/vot-<이슈 번호>-<설명>` (예: `feat/vot-12-swipe-card`)
- 커밋: `<type>(VOT-<이슈 번호>): <무엇을 했는지>` (예: `feat(VOT-12): 카드 방향 판정 추가`)
- type: `feat`, `fix`, `refactor`, `chore`, `docs`, `test`
- PR은 `develop`으로 보내고 squash merge 합니다. 본문 끝에 `Closes #<이슈 번호>`를 적습니다.
- 이슈 없는 작업(문서 정리, 설정 변경 등): 브랜치 `<type>/<설명>`, 커밋 `<type>: <무엇을 했는지>`. PR 본문의 `Closes` 줄은 생략합니다.
- PR 본문은 `.github/pull_request_template.md`의 틀을 채웁니다.
- 승인자는 작성자가 아닌 팀원입니다.

| 작성자 | 승인자 |
|---|---|
| 박상욱 (마이그레이션·Auth 설정) | 이동현 |
| 박상욱 (그 밖의 코드) | 정근주 |
| 이동현 | 박상욱 |
| 정근주 | 박상욱 |

## 8. 하지 말 것

- PRD에 없는 화면, 버튼, 문구, 동작을 추가하지 않습니다.
- 이슈 범위 밖의 리팩터링, 이름 변경, 포맷 일괄 변경을 하지 않습니다.
- 다른 사람이 소유한 기존 코드를 소유자의 승인 없이 고치지 않습니다.
- 테스트를 지우거나 건너뛰어서 검증을 통과시키지 않습니다.
- key, 비밀번호, 개인 정보를 코드나 커밋에 넣지 않습니다.
