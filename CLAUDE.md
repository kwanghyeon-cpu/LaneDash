# Lane Dash

세로 화면 아웃런 스타일 레이싱 게임. 차 뒤에서 바라보는 5차선 도로를 좌우 버튼으로 한 차선씩 옮겨 가며 차량·장애물을 피한다.
그림은 깔끔한 캐주얼 일러스트(3.2부터, 그 전에는 픽셀아트)이고, 도로는 코드로 부드럽게 그린다(`drawSmoothRoad`).
Android 앱(Kotlin, Jetpack Compose)과 웹 버전(HTML5/JS)이 같은 엔진 값을 쓴다.

- 패키지 `com.khcompany.lanedash`, Google Play 출시 중. 버전은 `app/build.gradle.kts`(현재 3.4.1, versionCode 32)
- GitHub 공개 저장소 `kwanghyeon-cpu/LaneDash`, 웹은 master의 `web/`가 GitHub Pages로 자동 배포된다:
  https://khcompany.app/LaneDash/web/
- 3.0부터 클래식(가로) 모드는 없앴다. 하이웨이 한 가지 모드뿐이다.
- 이 앱을 복제한 별도 게임 "요리조리 런"(`C:\Users\innocean\AndroidStudioProjects\YorijoriRun`)이 있다. **이 저장소에서는 그 게임을 건드리지 않는다.**

## 구조

- 엔진(순수 로직, 화면과 무관): `app/.../game/highway/HighwayEngine.kt`·`HighwayRoad.kt` ↔ `web/js/highway-engine.js`
  **숫자나 규칙을 바꾸면 앱과 웹을 같이 바꾸고, 양쪽 테스트를 같이 맞춘다.**
- 렌더링: `ui/screens/HighwayScreen.kt`·`HighwayFx.kt` ↔ `web/js/highway-render.js`, 공용 그림 함수는 `ui/components/GameArt.kt` ↔ `web/js/art.js`
- 화면 흐름: 타이틀 → 도시 선택 → 자동차 선택 → 게임 → 순위표 (`LaneDashApp.kt` ↔ `web/js/main.js`)
- 도로 투영: 거리 → 화면 높이는 `tForDz`/`dzForT`(완만한 원근), 도로 폭은 `roadHalfWidth`(수평선에서도 폭이 남음).
  화면 맨 아래 도로는 항상 중앙에 고정되고, 차가 그 위를 좌우로 움직인다.
- 난이도: **레벨**(`LEVEL_SECONDS`=25초마다 +1, 최고 속도가 `LEVEL_SPEED_STEP`씩 올라 `TOP_SPEED_CAP`까지, 화면에 "LEVEL n" 표시) + 장애물 간격 램프(`RAMP_SECONDS`, `DENSITY_RAMP_SECONDS`)
  + 후반 `late`(`LATE_START_SECONDS`부터 밀도·정지 장애물·게이트·연료 소모 증가, 간격도 `LATE_GAP_EXTRA`만큼 더 좁아짐). `MAX_SPEED`는 효과용 기준 속도일 뿐 상한이 아니다.
  장애물은 공정성 규칙(`requiredGapSeconds`)과 레인 분산(`obstacleLaneOrder`, 같은 레인 추가 간격)을 지켜 생성된다.
- 아이템: 연료통, 방어막(6초), 자석(8초). 근접 회피 보너스. 게임오버 전면광고(10판마다), 보상형 "광고 보고 계속하기"(판당 1회).
- 오늘의 목표·연속 출석: `game/DailyGoals.kt` ↔ `web/js/daily.js`(날짜마다 목표 5가지 중 하나, 같은 날 앱·웹 같은 목표). 홈 화면과 게임오버에 표시. 목표 수치를 바꾸면 양쪽 테스트를 같이 맞춘다.
- 오늘의 도전: `game/DailyChallenge.kt` ↔ `web/js/daily.js`. UTC 날짜("YYYYMMDD")로 도시·자동차·도로 시드(mulberry32)를 정해 모두 같은 길, 광고 이어하기 없음. 점수는 도전 순위표에만(BEST에는 안 들어감).
- 순위표 탭: 전체(`scores_highway`)·이번 주(`weekly_highway/{월요일}/scores`)·오늘(`daily_highway/{날짜}/scores`)·도전(`challenge_highway/{날짜}/scores`), 모두 {name, score}. TOP 10 밖이면 기기의 내 최고 점수로 "n위 · 상위 x%"(count, 1,000 상한 — 넘으면 "1,000위 밖", 웹은 REST). 규칙과 `tools/rules-test`를 같이 고친다.
- 연속 출석 보상: 최고 연속 3·7·14·30일에 자동차 도색(색 행렬, 외형만) 해금 — `game/StreakRewards.kt` ↔ `CAR_PAINTS`(daily.js). 자동차 선택 화면에서 고름.
- 점수 카드 이미지 공유: `ui/screens/ShareCard.kt`(FileProvider) ↔ `web/js/share-card.js`. 소리 설정: `audio/SoundSettings.kt`(홈 오른쪽 위·일시정지). 홈 위젯: `widget/DailyGoalWidget.kt`(RemoteViews, 앱만).
- 첫 판에서 고른 도시·자동차를 기억해 다음부터 PLAY가 바로 출발한다(홈의 "도시·자동차 바꾸기"로 다시 고름). 인앱 리뷰는 새 최고 기록 때만(`review/ReviewPrompter.kt`, 8판 이상·60일 간격·광고 직후 제외).
- 언어: 휴대폰·브라우저 언어가 한국어면 한국어, 그 외는 영어(3.1.0부터). 앱은 `res/values/strings.xml`(영어 기본)·`values-ko`, 웹은 `web/js/i18n.js`(`?lang=en|ko`로 강제).
  화면 문구를 코드에 직접 쓰지 않는다. 문구를 바꾸면 영어·한국어와 앱·웹을 같이 고친다(`StringsParityTest`, 웹 테스트가 키를 맞춰 본다).
  형제 앱은 `name_en`이 있는 앱만 영어 화면에 나온다.
- 광고 동의(GDPR): `ads/AdManager.kt`가 시작할 때 Google UMP로 동의를 받고, 받을 수 있을 때만 광고 SDK를 켠다. 문구는 AdMob 콘솔 → 개인정보 보호 및 메시지에서 관리. EEA·영국 등에서는 일시정지 화면에 "광고 개인정보 설정" 버튼이 나온다.
- 형제 앱 홍보("함께 즐기면 좋은 게임"): 공용 목록 https://khcompany.app/related-apps.json(관리는 포트폴리오 저장소)을 하루 한 번 받고, 실패하면 기본 사본(`app/src/main/assets/related-apps.json` = `web/related-apps.json`, 두 사본은 같아야 함)을 쓴다.
  `related/RelatedApps*.kt` ↔ `web/js/related.js`. 순위표 화면 카드, 게임오버 한 줄, 웹 타이틀 아래 링크. 형제 앱 package는 `AndroidManifest.xml`의 `<queries>`에도 넣는다.

## 계정·외부 연결 (값 바꾸지 말 것)

- Firebase 프로젝트 `lanedash-2cc5d`. 순위표 컬렉션 `scores_highway`(옛 클래식 `scores` 규칙도 구버전 앱 때문에 남겨 둠). 규칙은 `firestore.rules`.
- `app/google-services.json`, `keystore.properties`, `keystore/`는 로컬 전용(gitignore). 저장소가 공개라 절대 커밋하지 않는다.
- AdMob: `AndroidManifest.xml`의 앱 ID와 `ads/AdManager.kt`의 실제 광고 단위 ID. 디버그 빌드는 Google 샘플 ID를 쓴다.
- 개인정보처리방침: `privacy-policy.md`(공개 주소 https://khcompany.app/LaneDash/privacy-policy. 스토어에는 아직 옛 github.io 주소가 등록돼 있고 301로 넘어온다).
  **수집하는 정보나 제3자 서비스(SDK·Firebase 사용 범위 등)가 바뀌면 이 문서와 시행일자를 함께 고친다.**

## 검증

- 앱 테스트: `JAVA_HOME="C:\Program Files\Android\Android Studio\jbr" ./gradlew.bat :app:testDebugUnitTest`
- 웹 테스트: `node --test web/test/highway.test.mjs` (폴더가 아니라 파일을 지정해야 한다)
- 순위표 규칙 테스트(로컬 에뮬레이터, 배포 아님): `firebase emulators:exec --only firestore --project demo-lanedash "node tools/rules-test/test.mjs"` (JAVA_HOME은 Android Studio jbr). 규칙 배포는 사용자가 한다: `firebase deploy --only firestore:rules --project lanedash-2cc5d`
- 난이도 측정: `RUNS=30 CAP=600 REACTIONS=0.2,0.35,0.5 node tools/difficulty-planner.mjs` — 앞을 내다보는 봇의 생존 시간(값이 클수록 약한 플레이어)
- 웹 화면 확인: `web/`를 로컬 정적 서버로 띄워 브라우저에서 본다.
- 앱 화면 확인: 에뮬레이터 `D:\Dev\Android\Sdk\emulator\emulator.exe -avd trifortune_en`(Android 16, Google APIs)에 디버그 APK를 설치한다. Git Bash에서는 `MSYS_NO_PATHCONV=1`을 켜고 adb를 쓴다. 소리는 끄고 시작한다.
  USB로 연결된 실제 폰은 다른 세션이 쓸 수 있으니 건드리지 않는다. 언어는 `adb shell cmd locale set-app-locales com.khcompany.lanedash --locales ko-KR|en-US`.
  유럽 동의 창은 디버그 빌드에서 `adb shell am start -n com.khcompany.lanedash/.MainActivity --es ump_geo eea --ez ump_reset true`(유럽 밖은 `other`)로 확인한다.

## 배포 순서

1. 작업은 `feature/...` 또는 `fix/...` 브랜치에서 하고 푸시한다.
2. 사용자가 "마스터에 합치고 웹 배포해줘"라고 하면 master에 fast-forward로 합치고 푸시한다. Pages 빌드가 끝났는지 `gh api repos/kwanghyeon-cpu/LaneDash/pages/builds/latest`로 확인한다.
   웹 파일을 바꾸면 `web/index.html`의 `?v=` 캐시 번호를 올린다(이미지는 `main.js`의 `ASSET_VERSION`).
3. 앱 번들: `app/build.gradle.kts`의 versionCode·versionName을 올리고 `./gradlew.bat :app:bundleRelease`, 결과를 프로젝트 안 `releases\lanedash-<버전>-<코드>.aab`(`D:\AndroidStudioProjects\LaneDash\releases\`, gitignore)로 복사한다.
4. 출시 노트는 `store-listing.md`에 한국어·영어로 추가한다(언어별 500자 이내, 글자 수 표기). 올리지 않은 버전은 다음 버전 노트에 합친다.

## 도구와 자산

- 스토어 스크린샷(1080×1920): `node tools/store-screenshots/serve.mjs screenshots-3.1` 후 `http://127.0.0.1:8145/shots.html?save=1` (영어판은 폴더 이름 끝에 `-en`, 주소에 `&lang=en`)
- 그림 가공: `node design/smooth-art/make-smooth.cjs` — `design/smooth-art/originals/`의 제미나이 원본(파일 이름 = 게임 이름)을 WebP로 만들어 웹(`web/assets/{cities,rear,ui}`)과 앱(`drawable-nodpi`)에 함께 넣는다.
  배경은 하늘 자르기(2.45:1)·잔디색 땅 띠·좌우 이음·워터마크 지우기, 차·장애물은 흰 배경 지우기·384px. 프롬프트 `design/smooth-art/gemini-prompts.md`. (`design/city-backdrops/`는 옛 픽셀아트용)
- 아이콘: Phosphor 글리프를 `tools/gen-icons.mjs`로 앱·웹에 생성. 새 아이콘은 Iconify에서 가져오고 라이선스를 확인해 `NOTICE.md`에 적는다.
- 블로그 개발기(`blog/`)와 카드뉴스(`store-assets/instagram*`)는 로컬에만 두고 커밋하지 않는다.
