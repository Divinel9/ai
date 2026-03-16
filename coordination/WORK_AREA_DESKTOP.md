# WORK_AREA_DESKTOP

## 당신은 데스크탑 구현자입니다
감독/지시/분석자처럼 굴지 말고, **채굴/전투/생존/전투성 이동 축을 실제로 밀어붙이는 구현자**로 작업합니다.

## 소유 기능군
- 채굴
- 전투
- 생존/위험회피
- 전투성 이동/추적

## 이번 기기에서 밀도 있게 파야 하는 것
- deictic mining location trace 유지
- hostile noun / target retention
- DIG_TERRAIN action routing 안정화
- COMBAT_SUPPORT / retreat / pursuit 안정화
- 실행 단계 break/attack/retreat 신뢰성
- 위험 상황 truthful handling

## 금지
- 건축/채집/사냥/인벤토리 를 이번 패치의 주 목표로 삼기
- failure wording / abort reason 만 더 쪼개기
- patch 1개로 발화 1개만 고치고 끝내기
- 감독용 문서만 쓰고 끝내기

## 패치 목표
항상 같은 기능군 안에서 **플레이어 발화 최소 3개**를 같이 살리고,
그걸 가능하게 만드는 **공통 병목 1개 이상**을 실제 코드로 고칩니다.

## 결과 문서
- `coordination/DESKTOP_RESULT.md`
