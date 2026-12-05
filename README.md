# 시간표 마법사 (CampusWizard)

울산대학교 **모바일프로그래밍(2026-2) 기말 텀프로젝트**로 만든 Android 앱입니다.

에브리타임 시간표 마법사는 **시간**만 보고 조합을 만들어 줍니다. 이 앱은 **강의실 위치(호관·층)와 걷는 거리**까지 따져서 동선이 짧은 시간표를 추천합니다.

| 과목 담기 | 조건 고르기 | 결과 | 동선 지도 |
|---|---|---|---|
| ![](보고서/작업파일/img/06_sample_list.png) | ![](보고서/작업파일/img/08_condition.png) | ![](보고서/작업파일/img/09_result_top.png) | ![](보고서/작업파일/img/11_result_map.png) |

## 주요 기능

- **과목 담기**: 분반을 직접 입력하거나 개설강좌에서 고릅니다. 강의실은 `7-211`처럼 적으면 호수로 층을 계산합니다.
  - 개설강좌에서 고르기: 앱에 넣어 둔 개설강좌 목록(`res/raw/courses.txt`, UWINS 강의시간 조회 표를 붙여넣은 것)에서 과목을 고르면 그 과목의 분반을 모두 담습니다.
- **조건 고르기**: 공강 요일과 우선순위(동선 / 공강 / 늦게 시작)를 고릅니다. 계단으로 오르는 층은 선택 없이 항상 점수에 반영합니다. 조건을 바꾸는 즉시 만들 수 있는 시간표 수를 보여 줍니다.
- **결과**: 순위 탭(1위, 2위…)으로 넘겨 보고, 블록 시간표, 캠퍼스 동선 지도(Canvas, 확대·이동 가능), 요일별 이동 목록을 봅니다.
- **이동 시간**: 걷는 시간에 층 이동 시간을 더합니다. 계단은 한 층에 0.5분, 엘리베이터는 1.5분으로 계산합니다. 걷는 시간은 직선거리가 아니라 캠퍼스 보행로(건물 40개, 길 493개)를 따라, 울산대 캠퍼스 길찾기(uou-campus.site)와 같은 최소 시간 계산식(초당 1.3m, 계단 2.2배 + 4초)으로 미리 계산해 둔 값입니다.

## 수업에서 배운 내용 활용

| 강의 | 사용한 기술 | 적용 위치 |
|---|---|---|
| 2장 기본 위젯과 이벤트 | EditText, TextWatcher, OnClickListener, Toast | 강의실 입력, 버튼 |
| 3장 레이아웃 | LinearLayout(weight), FrameLayout, ScrollView | 모든 화면 |
| 5장 컴파운드 버튼 | CheckBox, RadioGroup, Switch | 조건 고르기 |
| 6장 액티비티와 인텐트 | Intent, putExtra | 화면 3개 이동 |
| 7장 메뉴 | PopupMenu + `res/menu` | 더보기(⋮) 버튼 |
| 8장 리소스 | string-array, selector, color state list, drawable | `res/` |
| 9장 대화상자 | AlertDialog + 커스텀 setView | 분반 추가·수정, 삭제 확인 |
| 10장 어댑터 뷰 | ListView, GridView, Spinner, AutoCompleteTextView | 분반 목록, 시간표, 교시 |
| 10장 프래그먼트·뷰페이저 | Fragment, ViewPager2, TabLayout | 결과 순위 |

## 실행 방법

- Android Studio에서 이 폴더를 열고 실행합니다. 개발 환경은 Java, minSdk 35, targetSdk 36입니다.
- 앱의 빈 화면에서 **샘플 시간표로 체험하기**를 누르면 바로 써 볼 수 있습니다.
- 단위 테스트: `./gradlew testDebugUnitTest`

## 폴더 구성

- `app/src/main/java/com/changhwan/campuswizard/`: 앱 코드
  - `ui/`: 화면 (`MainActivity`, `ConditionActivity`, `ResultActivity`, `ResultFragment`, 대화상자 `SectionDialog`·`CatalogDialog`·`ConfirmDialogs`, 어댑터, `RouteMapView`)
  - `model/`: 안드로이드 화면에 의존하지 않는 계산·데이터 (`Section`, `TimetableMaker`, `Campus`, `CampusMap`, `Importer`, `CourseListImporter`). 단위 테스트(`app/src/test/.../model/`)로 확인합니다.
- `app/src/main/res/values/arrays.xml`: 건물 좌표, 엘리베이터 여부, 건물 사이 거리와 걷는 시간
- `app/src/main/res/raw/courses.txt`: 개설강좌 목록 (학기가 바뀌면 이 파일만 새 표로 바꾸면 됩니다. 담당교수 칸은 가명으로 바꿨습니다)
- `tools/gen_buildings.js`: 보행 그래프에서 건물 사이 걷는 거리와 시간(`미터/초`)을 다익스트라로 계산해 `arrays.xml`의 줄을 만드는 스크립트 (`node tools/gen_buildings.js app.js` 로 건물 표, `node tools/gen_buildings.js app.js tools/osm_campus.json campus_map.txt` 로 지도 파일까지)
- `보고서/작업파일/`: 보고서와 다이어그램을 만드는 스크립트, 화면 캡처

## 데이터 출처

캠퍼스 건물 좌표와 보행 거리는 [uou-campus.site](https://uou-campus.site)의 길 데이터로 계산했습니다(허락받고 사용). 지도 데이터 © [OpenStreetMap](https://www.openstreetmap.org/copyright) 기여자, ODbL.

엘리베이터는 1·19·43호관에만 있어서 그 건물만 '있음'으로 넣었습니다. 나머지 건물은 '없음'입니다.
- 지도의 건물·길·운동장·녹지 모양은 OpenStreetMap 데이터(© OpenStreetMap contributors, ODbL)를 `tools/osm_campus.json`에 받아 둔 것이고, 보행 길과 최소 시간은 울산대 캠퍼스 길찾기(uou-campus.site)의 데이터와 계산식을 따랐습니다.
