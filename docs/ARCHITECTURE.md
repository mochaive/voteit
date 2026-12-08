# voteit 아키텍처

이 문서는 코드가 어떻게 나뉘어 있고 어떻게 연결되는지 설명합니다. 동작의 기준은 [PRD.md](PRD.md)입니다. 코드·Git 규칙은 [AGENTS.md](../AGENTS.md)에 있습니다. 이 문서는 두 문서의 규칙을 다시 적지 않고 링크합니다.

## 1. 기술 스택

| 영역 | 라이브러리 | 용도 |
|---|---|---|
| 언어 | Kotlin (AGP 내장 Kotlin) | 앱 전체 |
| UI | Jetpack Compose (Compose BOM), Material 3 | 화면과 컴포넌트 |
| 화면 상태 | `lifecycle-viewmodel-compose`, `lifecycle-runtime-compose` | ViewModel 생성, `collectAsStateWithLifecycle()` |
| 내비게이션 | `navigation3-runtime`, `navigation3-ui`, `lifecycle-viewmodel-navigation3` | back stack, 화면 전환, 화면 항목별 ViewModel |
| 앱 시작 | `activity-compose`, `core-splashscreen` | `setContent`, 스플래시 |
| 백엔드 | supabase-kt (`auth-kt`, `postgrest-kt`) | 로그인, DB 조회와 RPC |
| HTTP | `ktor-client-okhttp` | supabase-kt가 쓰는 Ktor 엔진 |
| 직렬화 | kotlinx-serialization | 모델 변환, 라우트 저장 |
| 테스트 | JUnit 4, `kotlinx-coroutines-test`, Compose UI Test | 순수 함수, ViewModel, 화면 |

### 1.1 주요 버전

기준: [`gradle/libs.versions.toml`](../gradle/libs.versions.toml)과 `app/build.gradle.kts`. 아래는 작성 시점의 값입니다. 값이 다르면 그 파일을 따릅니다.

| 항목 | 버전 |
|---|---|
| AGP | 9.5.1 |
| Gradle | 9.9.1 (`gradle/wrapper/gradle-wrapper.properties`) |
| Kotlin | 2.4.21 |
| minSdk | 26 |
| compileSdk, targetSdk | 37 |
| Compose BOM | 2026.09.00 |
| Navigation 3 | 1.2.1 |
| supabase-kt | 3.9.0 |
| Ktor | 3.6.1 |

### 1.2 쓰지 않는 라이브러리

| 라이브러리 | 쓰지 않는 이유 |
|---|---|
| Hilt | 의존성은 `AppContainer` 하나로 충분합니다 |
| Retrofit | 서버 호출은 모두 supabase-kt로 합니다 |
| Room | 기기에 저장할 데이터가 없습니다. 세션은 supabase-kt가 저장합니다 |
| Coil | 앱에 원격 이미지가 없습니다 |
| Navigation 2 (`navigation-compose`) | Navigation 3를 씁니다. 두 가지를 함께 쓰지 않습니다 |
| `material-icons-extended` | 크기가 큽니다. 필요한 아이콘만 `res/drawable`에 vector로 넣습니다 |

새 라이브러리를 추가하는 규칙은 [AGENTS.md 3장](../AGENTS.md#3-기술-스택)에 있습니다.

## 2. 개발 환경

| 항목 | 내용 |
|---|---|
| IDE | Android Studio. AGP 9.5.1을 지원하는 버전이어야 합니다 (작성 시점 2026.2) |
| SDK | SDK Manager에서 Android SDK Platform 37을 설치합니다 |
| JDK | Android Studio에 들어 있는 JBR을 씁니다. Gradle JDK 설정은 기본값으로 둡니다 |
| 터미널 JDK (macOS) | `export JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home"` |
| CI JDK | Temurin 17 ([`.github/workflows/ci.yml`](../.github/workflows/ci.yml)) |

### 2.1 `local.properties`

저장소 최상위의 `local.properties`는 커밋하지 않습니다. 키는 네 개입니다.

| 키 | 뜻 | 없을 때 |
|---|---|---|
| `sdk.dir` | Android SDK 경로 | Android Studio가 만들어 줍니다 |
| `supabase.url` | Supabase 프로젝트 URL | 빈 값. 모두 Fake이면 문제없습니다 |
| `supabase.anonKey` | anon key | 빈 값. 모두 Fake이면 문제없습니다 |
| `voteit.real` | 실제 구현을 쓸 Repository 목록 (쉼표 구분) | 키가 없으면 모두 실제 구현. `voteit.real=`(빈 값)이면 모두 Fake |

```properties
sdk.dir=/Users/<you>/Library/Android/sdk
supabase.url=https://<project-ref>.supabase.co
supabase.anonKey=<anon key>
voteit.real=auth,feed
```

- `voteit.real`에 쓸 수 있는 이름: `auth`, `feed`, `result`, `question`, `opinion`, `profile`.
- 값은 빌드할 때 `BuildConfig`로 들어갑니다. 값을 바꾸면 다시 빌드합니다.

### 2.2 빌드와 테스트

```bash
./gradlew assembleDebug testDebugUnitTest
```

- PR을 올리기 전에 이 명령이 통과해야 합니다 ([AGENTS.md 6장](../AGENTS.md#6-검증)).
- CI도 같은 명령을 실행합니다. CI에는 Supabase 키가 없습니다.

### 2.3 로컬 Supabase로 테스트 (Android Studio 없이)

Mac 한 대에서 로컬 Supabase와 에뮬레이터로 실제 데이터 흐름을 확인하는 최소 구성입니다. 원격 DB는 건드리지 않습니다.

| 준비물 | 설치 |
|---|---|
| Docker | colima 등 Docker 엔진 |
| Supabase CLI | `brew install supabase/tap/supabase` |
| JDK 17 | `brew install openjdk@17`, `JAVA_HOME`을 그 경로로 지정 |
| Android SDK | `brew install --cask android-commandlinetools` 뒤 `sdkmanager`로 `platform-tools`, `platforms;android-37.0`, `build-tools;37.0.0`, `emulator`, `system-images;android-35;google_apis;arm64-v8a` |

1. `VOTEIT_DEMO_PASSWORD=<로컬용 비밀번호> scripts/local-supabase.sh`를 실행합니다. 꼭 필요한 컨테이너만 띄우고, 빈 DB에서 `supabase test db`를 돌린 뒤 seed를 넣습니다. 마지막에 `local.properties`에 넣을 값을 출력합니다.
2. 출력된 값을 `local.properties`에 넣습니다. 에뮬레이터는 호스트를 `10.0.2.2`로 봅니다. debug 빌드만 이 주소로 HTTP 연결을 허용합니다 (`app/src/debug/res/xml/network_security_config.xml`).
3. 에뮬레이터를 띄우고 `./gradlew installDebug`로 설치합니다. 시연 계정(`demo1@voteit.app`, `demo2@voteit.app`)의 비밀번호는 1번에서 정한 값입니다.
4. 데이터 연결 테스트는 1번이 출력한 명령으로 실행합니다 (8장).

- DB 테스트(`supabase/tests`)는 seed가 없는 DB를 전제로 합니다. seed를 넣은 뒤에 돌리면 일부가 실패합니다. 스크립트는 테스트를 먼저 돌립니다.

### 2.4 주의

- AGP 9는 Kotlin을 내장합니다. 모듈에 `org.jetbrains.kotlin.android` 플러그인을 적용하지 않습니다.
- Kotlin 버전은 루트 `build.gradle.kts`의 `buildscript` classpath(`libs.kotlin.gradle.plugin`)로 정합니다. compose·serialization 플러그인도 같은 버전을 씁니다.

## 3. 폴더 구조

담당자는 [AGENTS.md 4장](../AGENTS.md#4-폴더와-담당)에 있습니다.

```
app/src/main/java/com/mochaive/voteit/
├─ VoteitApp.kt            Application. AppContainer를 만듭니다
├─ MainActivity.kt         스플래시, 시작 라우트 결정, setContent
├─ AppContainer.kt         Repository를 Fake 또는 Supabase로 골라 만듭니다
├─ navigation/
│  ├─ Routes.kt            라우트 6개 (NavKey)
│  ├─ BackStack.kt         back stack 규칙 (순수 함수)
│  └─ VoteitNavHost.kt     back stack, 하단 탭, Scaffold, 스낵바
├─ core/
│  ├─ model/               @Serializable 모델, directionsFor()
│  └─ designsystem/
│     ├─ theme/            VoteitTheme, Spacing, DirectionColors
│     └─ component/        StateViews, LocalShowSnackbar
├─ data/
│  ├─ Supabase.kt          SupabaseClient 만들기
│  ├─ FakeData.kt          Fake용 질문 12개와 데모 계정
│  └─ <domain>/            XxxRepository, FakeXxxRepository, SupabaseXxxRepository
│                          (auth, feed, result, question, opinion, profile)
└─ feature/
   ├─ login/ profilesetup/ feed/ question/ profile/ result/
   │                       XxxScreen.kt, XxxViewModel.kt (XxxUiState 포함)
   └─ opinion/             OpinionSheet, OpinionList (라우트가 아닌 컴포넌트)

app/src/main/res/
├─ values/strings_<feature>.xml   화면 문구 (strings_common, strings_navigation 포함)
├─ values/themes.xml              앱·스플래시 테마
└─ drawable/                      vector 아이콘

app/src/test/java/com/mochaive/voteit/   JUnit 테스트 (8장)
```

## 4. MVVM

```mermaid
flowchart LR
    Screen["XxxScreen<br/>(Composable)"] -- "사용자 동작 호출" --> VM["XxxViewModel"]
    VM -- "StateFlow (XxxUiState)" --> Screen
    VM -- "suspend 호출" --> Repo["XxxRepository<br/>(인터페이스)"]
    Repo --> Fake["FakeXxxRepository"]
    Repo --> Supa["SupabaseXxxRepository"]
    Container["AppContainer"] -. "voteit.real로 하나를 골라 넣음" .-> VM
    Screen -- "이벤트 람다 (onBack 등)" --> NavHost["VoteitNavHost"]
```

| 계층 | 책임 | 하지 않는 것 |
|---|---|---|
| Screen | 상태를 그립니다. 사용자 동작을 ViewModel 함수나 이벤트 람다로 넘깁니다 | Repository 호출, back stack 수정 |
| ViewModel | 화면 상태를 들고, Repository를 불러 상태를 바꿉니다 | Composable·Context 참조, 이동 결정 |
| Repository 인터페이스 | 화면이 쓰는 데이터 동작을 정합니다 | 구현 세부 |
| Fake / Supabase 구현 | 메모리 데이터 또는 Supabase로 인터페이스를 구현합니다 | 화면 상태 |
| AppContainer | 구현을 하나 골라 ViewModel에 넘깁니다 | 비즈니스 로직 |
| VoteitNavHost | 이벤트 람다를 받아 back stack을 바꿉니다 | 화면 상태 |

### 4.1 코드 예시

ViewModel은 `StateFlow`로 상태를 내보내고, 불러오기 결과에 따라 상태를 바꿉니다 (`feature/result/ResultViewModel.kt`).

```kotlin
data class ResultUiState(
    val access: ResultAccess? = null,
    val isLoading: Boolean = true,
    val isError: Boolean = false,
)

class ResultViewModel(
    private val resultRepository: ResultRepository,
    private val questionId: String,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ResultUiState())
    val uiState = _uiState.asStateFlow()

    init { load() }

    fun load() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, isError = false) }
            try {
                val access = resultRepository.getResult(questionId)
                _uiState.value = ResultUiState(access = access, isLoading = false)
            } catch (error: CancellationException) {
                throw error
            } catch (_: Exception) {
                _uiState.update { it.copy(isLoading = false, isError = true) }
            }
        }
    }
}
```

화면은 상태를 읽고, 이동은 파라미터로 받은 람다로만 알립니다 (`feature/result/ResultScreen.kt`, 일부).

```kotlin
@Composable
fun ResultScreen(
    questionId: String,
    onBack: () -> Unit,
    onGoVote: (questionId: String) -> Unit,
    viewModel: ResultViewModel = viewModel(factory = ResultViewModel.factory(questionId)),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // …
    IconButton(onClick = onBack) { /* … */ }
    Button(onClick = { onGoVote(questionId) }) { /* "투표하러 가기" */ }
}
```

### 4.2 규칙

- 화면은 Repository와 back stack을 직접 쓰지 않습니다. 이동이 필요하면 이벤트 람다를 호출합니다.
- 화면 상태는 화면마다 `data class XxxUiState`로 정의합니다. 여러 화면이 함께 쓰는 sealed `UiState`는 만들지 않습니다.
- ViewModel은 Repository 인터페이스에만 의존합니다. Fake인지 Supabase인지 모릅니다. 그래서 ViewModel 테스트에 Fake를 그대로 넣을 수 있습니다.
- ViewModel은 `companion object`의 `viewModelFactory { initializer { … } }`로 만듭니다. Repository는 `VoteitApp.container`에서 꺼냅니다.
- `VoteitNavHost`는 `NavDisplay`에 `rememberViewModelStoreNavEntryDecorator()`를 넣습니다. 그래서 ViewModel은 back stack 항목 하나에 묶입니다. 항목이 back stack에서 빠지면 ViewModel도 사라집니다. 예를 들어 Feed에 다시 들어오면 새 ViewModel이 처음부터 불러옵니다.
- 잠깐 쓰는 UI 상태(바텀시트 열림, 입력 칸 포커스 등)만 Composable의 `remember`에 둡니다. 저장, 다른 화면, 서버에 영향을 주는 상태는 ViewModel에 둡니다.
- `viewModelScope`에서 예외를 잡을 때 `CancellationException`은 다시 던집니다. 삼키면 화면을 떠날 때 코루틴 취소가 전파되지 않습니다.
- 스낵바는 `LocalShowSnackbar.current(message)`로 띄웁니다. `VoteitNavHost`가 앱 범위에서 띄우므로 탭을 바꿔도 사라지지 않습니다 ([PRD 2.6](PRD.md#26-스낵바)).
- 로딩·빈 상태·오류는 `StateViews`의 `LoadingView`, `EmptyView`, `ErrorView`로 그립니다 ([PRD 2.5](PRD.md#25-로딩빈-상태오류)).

## 5. 내비게이션

| 파일 | 내용 |
|---|---|
| `navigation/Routes.kt` | `object Routes` 안의 라우트 6개: `Login`, `ProfileSetup`, `Feed(focusQuestionId)`, `Question`, `Profile`, `Result(questionId)`. 데이터 모델 `Question`과 이름이 겹치지 않게 `Routes.`를 붙여 씁니다 |
| `navigation/BackStack.kt` | `startRoute`, `stackAfterTab`, `stackAfterBack`. 현재 back stack을 받아 다음 back stack을 돌려주는 순수 함수입니다 |
| `navigation/VoteitNavHost.kt` | back stack을 바꾸는 유일한 곳입니다. 화면의 이벤트 람다를 back stack 변경으로 연결합니다 |
| `test/.../navigation/BackStackTest.kt` | `BackStack.kt`의 규칙을 JUnit으로 확인합니다 |

- back stack 규칙(탭, 뒤로 가기, 앱 시작)은 [PRD 10장](PRD.md#10-하단-탭과-back-stack)에 있습니다.
- 규칙을 바꾸면 `BackStack.kt`와 `BackStackTest.kt`를 함께 고칩니다.
- `MainActivity`는 스플래시를 띄운 채 세션과 프로필을 확인합니다. 그 결과로 `startRoute()`를 불러 시작 라우트를 고릅니다.
- 의견 바텀시트는 라우트가 아닙니다. Feed와 Result가 `OpinionSheet`를 직접 엽니다.

## 6. 데이터

### 6.1 Repository 세 가지

| 파일 | 내용 |
|---|---|
| `XxxRepository` | 인터페이스. 함수는 PRD의 화면 동작과 [PRD 11.3](PRD.md#113-함수-rpc) RPC에서 정했습니다 |
| `FakeXxxRepository` | 메모리 데이터. `data/FakeData.kt`의 질문 12개를 씁니다. 지연이 없습니다 |
| `SupabaseXxxRepository` | supabase-kt로 구현합니다. Supabase 호출은 이 클래스 안에서만 합니다 |

- 모델과 컬럼 이름 규칙은 [AGENTS.md 5.3](../AGENTS.md#53-데이터-data)에 있습니다.
- 인터페이스를 바꿔야 하면 작업을 멈추고 알립니다 ([AGENTS.md 5.3](../AGENTS.md#53-데이터-data)).

### 6.2 Fake와 실제 구현 전환

- `VoteitApp`이 `BuildConfig.VOTEIT_REAL`(= `voteit.real`)을 쉼표로 나눠 `AppContainer(real)`에 넘깁니다.
- `AppContainer`는 Repository마다 이름이 `real`에 있으면 Supabase 구현을, 없으면 Fake를 만듭니다.
- `AppContainer`는 생성할 때 두 가지를 `require`로 확인합니다. 어기면 앱이 시작할 때 실패합니다.
  - 알 수 없는 이름이 없어야 합니다. 오타가 조용히 Fake로 바뀌지 않게 하기 위해서입니다.
  - `auth`가 아닌 이름이 하나라도 있으면 `auth`도 있어야 합니다. Fake 로그인으로는 실제 DB의 RLS를 통과할 수 없기 때문입니다.
- Repository와 `SupabaseClient`는 `by lazy`로 처음 쓸 때 만듭니다. 모두 Fake이면 Supabase 클라이언트를 만들지 않습니다.
- `SupabaseClient`는 `data/Supabase.kt`의 `buildSupabaseClient()`가 만듭니다. URL이나 key가 비어 있으면 "local.properties에 supabase.url과 supabase.anonKey를 넣어 주세요"로 실패합니다.

### 6.3 Supabase 구현 담당 이슈

지금 `SupabaseXxxRepository`의 함수는 모두 `NotImplementedError("#N에서 구현합니다")`를 던집니다. 아래 이슈에서 구현합니다.

| Repository | 함수 | 이슈 |
|---|---|---|
| `SupabaseAuthRepository` | 전체 | #5 |
| `SupabaseFeedRepository` | 전체 | #6 |
| `SupabaseResultRepository` | 전체 | #7 |
| `SupabaseProfileRepository` | `getMyProfile`, `saveProfile` | #8 |
| `SupabaseQuestionRepository` | 전체 | #9 |
| `SupabaseOpinionRepository` | 전체 | #10 |
| `SupabaseProfileRepository` | `updateInterests`, `listMyVotes`, `listMyOpinions`, `listMyQuestions` | #11 |

## 7. 새 화면이나 기능을 추가하는 순서

1. [PRD](PRD.md)에서 해당 절을 읽습니다. PRD에 없는 동작이면 구현하기 전에 기획자에게 묻습니다.
2. 필요한 데이터 동작이 Repository 인터페이스에 있는지 확인합니다. 없으면 멈추고 알립니다.
3. `feature/<screen>/`에 `XxxViewModel.kt`(`XxxUiState`, factory 포함)를 만듭니다.
4. `XxxScreen.kt`를 만듭니다. 상태는 `collectAsStateWithLifecycle()`로 읽고, 이동은 이벤트 람다로 받습니다.
5. 문구는 `res/values/strings_<feature>.xml`에 PRD의 글자 그대로 넣습니다.
6. 색·글꼴·간격은 Theme 값과 `Spacing`만 씁니다. 방향은 `directionsFor()`와 `DirectionColors`를 씁니다.
7. 새 라우트가 필요하면 `Routes.kt`에 추가하고, `VoteitNavHost.kt`의 `entryProvider`에 연결합니다. 소유자와 먼저 상의합니다.
8. ViewModel과 순수 로직에 JUnit 테스트를 추가합니다. Fake Repository를 씁니다.
9. Supabase 구현이 필요하면 `SupabaseXxxRepository`의 `NotImplementedError`를 실제 코드로 바꿉니다. `local.properties`의 `voteit.real`에 이름을 넣어 확인합니다.
10. `./gradlew assembleDebug testDebugUnitTest`를 실행하고 PR을 엽니다. 화면을 바꿨다면 스크린샷을 첨부합니다.

## 8. 테스트

| 대상 | 무엇을 확인 | 위치 | 도구 |
|---|---|---|---|
| 모델 함수 | `directionsFor()`가 PRD 2.1 표와 같은지 | `test/.../core/model/DirectionsForTest.kt` | JUnit |
| AppContainer | `voteit.real` 규칙, Supabase 클라이언트를 미리 만들지 않는지 | `test/.../AppContainerTest.kt` | JUnit |
| back stack 규칙 | 탭, 뒤로 가기, 시작 라우트 | `test/.../navigation/BackStackTest.kt` | JUnit |
| ViewModel | 불러오기 성공·실패, 저장 실패 처리 등 상태 변화 | `test/.../feature/<screen>/XxxViewModelTest.kt` | JUnit, `kotlinx-coroutines-test`, Fake Repository |
| 제스처 판정 | 방향 판정, 임계 거리 (#4) | `test/.../feature/feed/card/` | JUnit |
| 화면 상호작용 | 필요할 때만 (아직 없음) | `app/src/androidTest/` | Compose UI Test |
| 데이터 연결 | `SupabaseXxxRepository`가 실제 DB와 PRD대로 주고받는지 | `test/.../integration/` | JUnit, 로컬 Supabase (2.3) |
| DB 함수·권한 | RPC, RLS, 제약 | `supabase/tests/` | pgTAP (`supabase test db`) |

- ViewModel 테스트는 `Dispatchers.setMain(UnconfinedTestDispatcher())`로 `viewModelScope`를 테스트 디스패처에서 실행합니다. 예시는 `FeedViewModelTest.kt`입니다.
- 실패를 확인할 때는 Fake를 감싼 객체로 한 함수만 바꿉니다 (예: `object : FeedRepository by FakeFeedRepository() { override suspend fun skip(…) = throw IOException() }`).
- 실행 명령은 2.2와 같습니다. 데이터 연결 테스트는 기본 실행에서 빠집니다. CI에는 Supabase가 없기 때문입니다.
- 데이터 연결 테스트 실행: `SUPABASE_TEST_URL=http://127.0.0.1:54321 SUPABASE_TEST_ANON_KEY=<anon key> ./gradlew testDebugUnitTest -Pvoteit.integration`
