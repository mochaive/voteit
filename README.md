# voteit

질문 카드를 상하좌우로 밀어 투표하고, 길게 눌러 의견을 남기는 Android 앱입니다.

- 팀: 모바일프로그래밍 그룹 5 (박상욱, 이동현, 정근주)
- 기술: Kotlin, Jetpack Compose, Material 3, Supabase
- 패키지: `com.mochaive.voteit`

## 문서

- [docs/PRD.md](docs/PRD.md): 화면별 동작의 기준 문서
- [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md): 코드 구조, 기술 스택과 버전, 개발 환경
- [AGENTS.md](AGENTS.md): 코드·Git 규칙 (AI 에이전트 포함)
- [docs/README.md](docs/README.md): 문서 목록

## 브랜치 규칙

| 브랜치 | 용도 |
|---|---|
| `develop` | 기본·통합 브랜치. 모든 PR은 `develop`으로 보냅니다 |
| `main` | 프로젝트 완료 시 만듭니다. 최종 시연 빌드용입니다 |
| `<type>/vot-<이슈 번호>-<설명>` | 이슈 작업. 예: `feat/vot-4-swipe-card` |
| `<type>/<설명>` | 이슈 없는 작업. 예: `docs/prd-agents` |

- type: `feat`, `fix`, `refactor`, `chore`, `docs`, `test`
- 커밋: `<type>(VOT-<이슈 번호>): <무엇을 했는지>`. 이슈가 없으면 `<type>: <무엇을 했는지>`
- `develop`에 직접 push하지 않습니다. PR을 열고, 작성자가 확인을 마치면 squash merge 합니다. 필수 승인 절차는 없습니다.
- 자세한 규칙은 [AGENTS.md](AGENTS.md) 7장에 있습니다.
