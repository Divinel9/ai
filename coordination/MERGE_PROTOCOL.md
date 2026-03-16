# MERGE_PROTOCOL

## 기본 원칙
- 데스크탑과 노트북은 **같은 checkout** 에서 동시에 작업하지 않습니다.
- 각자 **별도 local worktree/clone + 별도 branch** 에서 작업합니다.
- accepted patch 는 가능한 한 빨리 main/dev 기준 브랜치에 rebase/merge 합니다.

## 권장 브랜치 이름
- 데스크탑: `desktop/<domain>/<yyyymmdd-hhmm>`
- 노트북: `laptop/<domain>/<yyyymmdd-hhmm>`

## merge_required
Codex 최종 JSON 에서 `merge_required = true` 가 나오면:
1. patch 를 커밋합니다.
2. 다른 기기는 다음 사이클 시작 전에 최신 main/dev 를 pull/rebase 합니다.
3. shared core conflict 가 있으면 **먼저 충돌 해소 후** 다음 기능군으로 갑니다.

## result 파일
- 데스크탑: `coordination/DESKTOP_RESULT.md`
- 노트북: `coordination/LAPTOP_RESULT.md`

## shared docs
가능하면 역할 결과 문서를 먼저 갱신하고, shared docs 는 patch 내용이 실제로 바뀐 경우에만 갱신합니다.
shared docs conflict 가 났을 때는:
- 두 결과 문서의 핵심 변화/테스트/build/blocker 를 합치고
- 나머지 문장은 새로 정리합니다.