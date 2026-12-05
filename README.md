# 시간표 마법사 (CampusWizard)

울산대학교 **모바일프로그래밍(2026-2) 기말 텀프로젝트**로 만든 Android 앱입니다.

에브리타임 시간표 마법사는 **시간**만 보고 조합을 만들어 줍니다. 이 앱은 **강의실 위치(호관·층)와 걷는 거리**까지 따져서 동선이 짧은 시간표를 추천합니다.

## 사용 흐름

메인 화면의 **시간표 마법사**를 누르면 3단계로 진행합니다.

1. **과목 담기**: 2026-2학기 개설강좌를 한 목록에서 필터(전공/교양, 학년, 트랙, 교양 영역, 요일, 학점)로 좁혀 보고 과목을 담습니다. 분반은 펼쳐서 일부만 남길 수 있고, 총 학점(전공·교양)이 위에 표시됩니다.
2. **조건 고르기**: "건물 사이를 덜 걷고 싶어요 / 학교에 덜 오고 싶어요 / 아침 수업은 피하고 싶어요" 카드를 누른 순서가 우선순위가 됩니다. 서로 부딪히는 조건은 안내해 줍니다.
3. **결과**: 추천 3개를 탭으로 넘겨 봅니다. 추천 1은 내 우선순위대로, 추천 2는 점심 확보, 추천 3은 우주공강 줄이기를 먼저 봅니다. "가능한 시간표 전체 N개 보기"로 겹치지 않는 모든 조합을 미니 시간표 목록(이동·등교일·오전·점심·공강 순 정렬)에서 훑어보고 골라 쓸 수도 있습니다. 큰 시간표 아래로 스크롤하면 요일별 이동 경로 지도(확대·이동 가능)와 구간별 이동 목록이 나옵니다.

**완료**를 누르면 고른 추천이 메인 시간표에 들어가고, 앱 내부 파일에 저장되어 다시 켜도 남아 있습니다.

추천 계산 방식은 [docs/추천-로직.md](docs/추천-로직.md)에 정리했습니다.

## 이동 시간

걷는 시간에 층 이동 시간을 더합니다. 계단은 한 층에 0.5분, 엘리베이터는 1.5분(계단과 비교해 빠른 쪽)입니다. 건물 사이 걷는 시간은 캠퍼스 보행로(`res/raw/campus_map.txt`)를 따라 미리 계산해 둔 값(`res/raw/buildings.txt`)입니다. 엘리베이터가 있는 건물은 1·19·43호관뿐이고, 나머지 건물은 계단으로 계산합니다.

## 수업에서 배운 내용 활용

| 강의 | 사용한 기술 | 적용 위치 |
|---|---|---|
| 2장 기본 위젯과 이벤트 | EditText + TextWatcher, OnClickListener, Toast | 과목 검색, 버튼, 안내 문구 |
| 3장 레이아웃 | LinearLayout(weight), FrameLayout, ScrollView | 모든 화면, 시간표 격자 |
| 6장 액티비티와 인텐트 | Intent, putExtra, 결과 받기(Activity Result API) | 메인 ↔ 마법사 |
| 8장 리소스 | string·string-array, selector, color state list, style | `res/` |
| 10장 어댑터 뷰·프래그먼트 | ListView + BaseAdapter(행 2종류), Fragment | 과목 목록, 마법사 3단계 |
| 11장 파일 | 내부 저장소 파일(openFileInput/openFileOutput) | 정한 시간표 저장 (`TimetableStore`) |

수업 밖에서 추가로 쓴 것: ViewModel(단계 사이 상태 공유), Canvas로 그리는 커스텀 View(`RouteMapView`, 확대·이동 제스처).

## 실행 방법

- Android Studio에서 이 폴더를 열고 실행합니다. Java, minSdk 35, targetSdk 36입니다.
- 단위 테스트: `./gradlew testDebugUnitTest`

## 폴더 구성

- `app/src/main/java/com/changhwan/campuswizard/`
  - `ui/`: 화면 (`MainActivity`, `WizardActivity`, 단계별 Fragment, `SubjectAdapter`, `TimetableController`, `RouteMapView`)
  - `model/`: 화면에 의존하지 않는 계산·데이터 (`CourseCatalog`, `Section`, `Course`, `Campus`, `CampusMap`, `TimetableMaker`, `Candidate`, `TimetableStore`). 단위 테스트(`app/src/test/`)로 확인합니다.
- `app/src/main/res/raw/`: `courses.txt`(개설강좌 표, 학기가 바뀌면 이 파일만 바꿈), `buildings.txt`, `campus_map.txt`
- `docs/추천-로직.md`: 추천 조건과 거르는 방법
- `tools/`: 건물 표를 만드는 스크립트와 지도 원본 데이터

## 데이터 출처

캠퍼스 건물 좌표와 보행 거리는 [uou-campus.site](https://uou-campus.site)의 길 데이터로 계산했습니다(허락받고 사용). 지도의 건물·길 모양은 OpenStreetMap 데이터입니다. © [OpenStreetMap](https://www.openstreetmap.org/copyright) 기여자, ODbL.
