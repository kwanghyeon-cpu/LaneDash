# Lane Dash — 스토어 등록정보

## 앱 이름
Lane Dash

## 짧은 설명 (80자 이내)
부드러운 일러스트 도시를 질주하는 차선 러너! 레벨마다 빨라지는 도로에서 세계 랭킹에 도전하세요.

(글자 수: 54자)

## 전체 설명 (4000자 이내)

🚗 한 차선씩 도시를 질주하는 LANE DASH
같은 차선을 달리는 게 아니라, 차선을 넘나들며 도시를 질주하세요!
장애물을 피하고, 연료를 채우고, 최고 속도로 얼마나 멀리 갈 수 있는지 도전하는
클래식 아케이드 감성의 캐주얼 레이싱 게임입니다.

🏙️ 4개의 도시를 달려보세요
서울, 도쿄, 뉴욕, 파리 — 각 도시마다 다른 스카이라인과 분위기 속에서
부드러운 일러스트로 그려진 랜드마크를 배경으로 질주합니다.

🚙 나만의 차량을 골라보세요
SUV, 스포츠카, 세단, 승합차 — 4가지 개성 있는 차량 중 원하는 걸로 달려보세요.

🛣️ 장애물을 피하고 연료를 관리하세요
버스, 트럭, 세단, 콘, 바리케이드까지 — 다양한 장애물이 차선을 가로막습니다.
연료가 떨어지기 전에 기름통 아이템을 챙겨서 계속 달리세요.

⚡ 갈수록 빨라지는 레벨
25초마다 레벨이 올라 점점 빨라지고, 오래 달릴수록 장애물이 더 빽빽해져요.

🏆 전 세계 유저와 순위를 겨루세요
실시간 글로벌 TOP 10 리더보드에서 다른 플레이어들과 최고 기록을 겨뤄보세요.
순위권에 들면 이름을 남길 수 있어요.

📺 광고 보고 한 번 더 도전
아깝게 충돌했다면, 광고 시청으로 그 자리에서 바로 이어서 도전할 수 있어요.
간단한 조작, 중독성 있는 속도감, 산뜻한 그림 — Lane Dash에서 확인해보세요!

함께 쓰면 좋은 앱: 요리조리 런 — 도시 산책로를 좌우로 요리조리 달리며 자전거와 강아지를 피하는 같은 개발자의 러닝 게임이에요.

---

## English (en-US)

### App name
Lane Dash

### Short description (80 characters max)
Dodge traffic through colorful cities in an arcade racer that keeps speeding up!

(Length: 80 characters)

### Full description (4000 characters max)

LANE DASH — dash through the city, one lane at a time

Weave between lanes and race through the city! Squeeze past obstacles, grab fuel and see how far you can go in this colorful arcade racer.

Vertical, behind-the-car arcade racing
A curving five-lane road seen from behind your car. Tap left or right to move one lane at a time, and dodge traffic, cones and barriers that get denser as you speed up.

Level up as you go
Every 25 seconds you reach a new level and the road gets faster. The longer you last, the tighter the obstacles pack in.

Four cities
Race in front of the skylines of Seoul, Tokyo, New York and Paris, drawn as smooth, friendly illustrations.

Pick your ride
Choose an SUV, a sports car, a sedan or a van.

Near-miss bonus
Change lanes just before you hit something to earn bonus points and fuel.

Power-ups
- Fuel can: refills your tank
- Shield: smash through obstacles for 6 seconds
- Magnet: pulls in fuel from every lane for 8 seconds

Worldwide TOP 10
Compete with players around the world on the live global leaderboard, and leave your name when you make the top 10.

Handy extras
Pause, vibration feedback and score sharing.

One more try
Crashed just short of a record? Watch an ad and keep going from where you were.

(Length: 1248 characters)

---
## 다음 버전 올릴 때 할 일

- [ ] 주소 바꾸기(회사 도메인 khcompany.app, 2026-12-10부터): 스토어 등록정보 → 개인정보처리방침 `https://khcompany.app/LaneDash/privacy-policy`, 웹사이트 `https://khcompany.app/LaneDash/web/`. 옛 github.io 주소도 301로 넘어가니 급하지 않다.
- [x] 순위표 규칙 배포(3.3.0 작업, 2026-12-15 · 3.4.0과 함께 2026-12-17 배포, 내 순위 count 상한 1,000): `firebase deploy --only firestore:rules --project lanedash-2cc5d`. 점수 상한 200,000, 빈 이름·줄바꿈 이름 막기. 배포 전 `tools/rules-test`로 확인(CLAUDE.md 검증 참고).
- [ ] 데이터 보안: 3.3.0의 Play 인앱 리뷰는 앱이 수집하는 데이터를 바꾸지 않는다(평가는 Google Play가 직접 받음). 데이터 보안 양식은 그대로 두면 된다. 개인정보처리방침은 시행일자 2026-12-15로 고쳤으니 master에 합치면 공개 주소에도 반영된다.
- [ ] 새 그래픽 이미지 업로드: 스토어 등록정보 → 그래픽 이미지(1024×500)를 `store-assets/feature-graphic-3.2/feature_ko.png`(한국어)·`feature_en.png`(영어)로 바꾼다. 제목을 왼쪽 끝에서 100px 넘게 떨어뜨려 Play의 16:9 카드에서 잘리지 않게 고친 판이다.

---

## 릴리스 노트 — 3.4.1 (versionCode 32)

2026-12-18 점검 수정(순위표에 참가자가 상한 1,000명에 닿으면 상위 % 없이 순위만). 3.4.0이 아직 검토 중이면 이 버전으로 바꾸므로 3.4.0 내용을 합쳤다. 언어별 500자 이내: 한국어 311자, 영어 491자.

<ko-KR>
새 기능이 가득한 업데이트예요
• 오늘의 도전: 매일 같은 조건으로 달리고 도전 순위에 도전해요
• 순위표에 이번 주·오늘 탭이 생기고, TOP 10 밖이어도 내 순위와 상위 몇 %인지 보여요
• 점수 카드 이미지를 친구에게 공유할 수 있어요
• 며칠 연속으로 달리면 새 차 도색이 열려요
• 홈 화면 위젯으로 오늘의 목표와 연속 출석을 확인해요
• 배경음·효과음 크기를 따로 조절할 수 있어요
• 게임 중 뒤로 가기는 일시정지, 순위 등록·불러오기 실패 땐 이유와 다시 시도 버튼
• 참가자가 아주 많은 순위표에서는 상위 % 대신 순위만 정확히 보여 줘요
</ko-KR>

<en-US>
Packed with new features
• Daily Challenge: everyone races the same run each day, with its own board
• Weekly and Today tabs, plus your rank and top % even outside the TOP 10
• Share your score card
• Play several days in a row to unlock new car paints
• Home-screen widget with today's goal and your streak
• Separate music and effects volume
• Back pauses a run; if sending or loading scores fails, you see why and can retry
• On very busy boards you see your rank without an inexact top %
</en-US>

---

## 릴리스 노트 — 3.4.0 (versionCode 31)

2026-12-17 새 기능(오늘의 도전, 주간·오늘 순위와 내 순위, 점수 카드 공유, 연속 출석 도색, 홈 화면 위젯, 소리 설정). 검토 중일 수 있는 3.3.1 내용(뒤로 가기 일시정지, 실패 안내·다시 시도)도 합쳤다. 언어별 500자 이내: 한국어 269자, 영어 481자.

<ko-KR>
새 기능이 가득한 업데이트예요
• 오늘의 도전: 매일 같은 조건으로 달리고 도전 순위에 도전해요
• 순위표에 이번 주·오늘 탭이 생기고, TOP 10 밖이어도 내 순위와 상위 몇 %인지 보여요
• 점수 카드 이미지를 친구에게 공유할 수 있어요
• 며칠 연속으로 달리면 새 차 도색이 열려요
• 홈 화면 위젯으로 오늘의 목표와 연속 출석을 확인해요
• 배경음·효과음 크기를 따로 조절할 수 있어요
• 게임 중 뒤로 가기는 일시정지, 순위 등록·불러오기 실패 땐 이유와 다시 시도 버튼
</ko-KR>

<en-US>
A big update full of new features
• Daily Challenge: everyone races the same run each day, with its own leaderboard
• Weekly and Today leaderboard tabs, plus your rank and top % even outside the TOP 10
• Share your score as a card image
• Play several days in a row to unlock new car paints
• Home-screen widget with today's goal and your play streak
• Separate music and sound-effect volume
• Back now pauses a run; if sending or loading scores fails, you'll see why and can retry
</en-US>

---

## 릴리스 노트 — 3.3.1 (versionCode 30)

2026-12-16 UX 개선(뒤로 가기 일시정지, 순위 등록·TOP 10 실패 안내와 다시 시도). 언어별 500자 이내: 한국어 105자, 영어 182자.

<ko-KR>
더 편하고 믿을 수 있게 다듬었어요
• 게임 중 뒤로 가기를 누르면 바로 끝나지 않고 일시정지돼요
• 순위 등록이나 TOP 10 불러오기가 실패하면 이유를 알려 주고 다시 시도할 수 있어요
</ko-KR>

<en-US>
Smoother and more reliable
• Pressing Back during a run now pauses the game instead of ending it
• If sending your score or loading the TOP 10 fails, you'll see why and can try again
</en-US>

---

## 릴리스 노트 — 3.3.0 (versionCode 29)

Play Console의 "이 버전의 새로운 기능" 칸에 그대로 붙여 넣으세요 (언어별 500자 이내: 한국어 173자, 영어 286자).

<ko-KR>
매일 달릴 이유가 생겼어요!
• 오늘의 목표: 날마다 바뀌는 미션에 도전해요
• 연속 출석: 며칠째 달리고 있는지 홈 화면에 보여요
• 다시 달리기: 게임오버 화면 맨 위 버튼으로 바로 재출발
• 마지막에 고른 도시·자동차를 기억해 PLAY 한 번이면 출발해요
• 화면 읽기(TalkBack) 지원을 다듬었어요
</ko-KR>

<en-US>
A reason to race every day!
• Today's goal: a new challenge every day
• Streak: the home screen shows how many days in a row you've raced
• Run again: one tap at the top of the game-over card
• Your last city and car are remembered, so PLAY drives straight off
• Better TalkBack support
</en-US>

---

## 릴리스 노트 — 3.2.1 (versionCode 28)

Play Console의 "이 버전의 새로운 기능" 칸에 그대로 붙여 넣으세요 (언어별 500자 이내: 한국어 112자, 영어 206자).

<ko-KR>
더 세련된 도로로 다듬었어요!
• 차분한 회색 아스팔트와 깔끔한 흰 차선
• 콘크리트 연석과 보도블록 인도
• 길가에 둥근 가로수와 날렵한 가로등
• 커브 끝에서 도로가 찌그러져 보이던 문제를 고쳤어요
</ko-KR>

<en-US>
A more polished road!
• Calm slate asphalt with clean white lane lines
• Concrete curbs and paved sidewalks
• Round trees and sleek street lamps along the road
• Fixed the far end of curves looking squashed
</en-US>

---

## 릴리스 노트 — 3.2.0 (versionCode 27)

Play Console의 "이 버전의 새로운 기능" 칸에 그대로 붙여 넣으세요 (언어별 500자 이내: 한국어 132자, 영어 240자).

<ko-KR>
새 그림으로 확 바뀌었어요!
• 도시·자동차·도로를 부드러운 일러스트로 새로 그렸어요
• 도로를 달리는 다른 차들도 새 디자인이에요
• 25초마다 레벨이 올라 점점 빨라져요
• 오래 달릴수록 장애물이 더 빽빽해져요
• 앱 용량이 줄었어요
</ko-KR>

<en-US>
A brand-new look!
• Cities, cars and the road are redrawn as smooth illustrations
• All-new traffic designs on the road
• Level up every 25 seconds — it keeps getting faster
• Obstacles pack in tighter the longer you last
• Smaller app size
</en-US>

---
## 릴리스 노트 — 3.1.0 (versionCode 26)

Play Console의 "이 버전의 새로운 기능" 칸에 그대로 붙여 넣으세요 (언어별 500자 이내: 한국어 85자, 영어 164자).

<ko-KR>
이제 영어로도 즐길 수 있어요!
• 휴대전화 언어가 한국어가 아니면 모든 화면이 영어로 나와요
• 전 세계 더 많은 플레이어와 TOP 10을 겨뤄 보세요
</ko-KR>

<en-US>
Lane Dash now speaks English!
• Every screen is in English when your phone isn't set to Korean
• Race players from more countries for a spot in the worldwide TOP 10
</en-US>

---
## 릴리스 노트 — 3.0.9 (versionCode 25)

Play Console의 "이 버전의 새로운 기능" 칸에 그대로 붙여 넣으세요 (언어별 500자 이내: 한국어 177자, 영어 352자). 3.0.6·3.0.7은 올리지 않아 그 내용(도로·난이도)을 이 버전에 합쳤습니다.

<ko-KR>
도로와 난이도를 다듬었어요!
• 처음부터 더 빨리 달리고, 장애물이 도로 전체에 골고루 나와요
• 오래 달릴수록 더 어려워져요: 속도가 오르고 장애물 줄(게이트)이 나와요
• 도로가 화면 폭 가득 넓어지고, 서울·도쿄·뉴욕·파리 배경을 새로 그렸어요
• 순위표에서 같은 개발자의 새 게임 "요리조리 런"을 만나 보세요
</ko-KR>

<en-US>
Road and difficulty polish!
• Faster from the very start, with obstacles spread across the whole road
• The longer you survive, the harder it gets: faster speed and walls of obstacles with one open lane
• The road fills the screen, with all-new backdrops for Seoul, Tokyo, New York and Paris
• Check out our new game "Yorijori Run" from the leaderboard
</en-US>

---

## 릴리스 노트 — 3.0.8 (versionCode 24)

Play Console의 "이 버전의 새로운 기능" 칸에 그대로 붙여 넣으세요 (언어별 500자 이내: 한국어 90자, 영어 148자). 3.0.7을 올리지 않았다면 3.0.7 노트의 항목을 아래에 이어 붙이세요.

<ko-KR>
눈이 편해지는 업데이트예요!
• 빠르게 달려도 도로 줄무늬와 차선이 깜빡이지 않아요
• 화면 흔들림을 줄여 더 부드럽게 달려요
• 차량 움직임이 더 매끄러워졌어요
</ko-KR>

<en-US>
Easier on the eyes!
• Road stripes and lane lines no longer flicker at high speed
• Gentler screen shake for a smoother ride
• Smoother car movement
</en-US>

---

## 릴리스 노트 — 3.0.7 (versionCode 23)

Play Console의 "이 버전의 새로운 기능" 칸에 그대로 붙여 넣으세요 (언어별 500자 이내: 한국어 202자, 영어 392자). 3.0.1~3.0.6을 올리지 않았다면 이 버전에 합친 노트입니다. 이미 올린 버전이 있다면 마지막 두 줄(속도·분포)만 남겨 증분 노트로 쓰세요.

<ko-KR>
도로와 난이도를 다듬었어요!
• 도로가 화면 폭 가득 넓어지고, 좌우로 움직여도 도로가 흔들리지 않아요
• 다가오는 차량이 훨씬 부드러워졌어요
• 서울·도쿄·뉴욕·파리 배경 그림을 새로 그렸어요
• 처음부터 더 빨리 달리고, 장애물이 도로 전체에 골고루 나와요
• 오래 달릴수록 더 어려워져요: 속도가 오르고 장애물 줄(게이트)이 나와요
• 앱 용량이 줄었어요
</ko-KR>

<en-US>
Road and difficulty polish!
• The road fills the screen width and stays put when you change lanes
• Approaching cars move much more smoothly
• All-new backdrops for Seoul, Tokyo, New York and Paris
• Faster from the very start, with obstacles spread across the whole road
• The longer you survive, the harder it gets: faster speed and walls of obstacles with one open lane
• Smaller app size
</en-US>

---

## 릴리스 노트 — 3.0.0 (versionCode 16)

Play Console의 "이 버전의 새로운 기능" 칸에 그대로 붙여 넣으세요 (언어별 500자 이내: 한국어 210자, 영어 359자).

<ko-KR>
Lane Dash가 하이웨이 하나로 새로 태어났어요! 🏎️
• 클래식 모드를 없애고, 세로 화면 하이웨이 한 가지로 통합
• 도로가 더 멀리까지 보이고 배경 도시는 작아졌어요
• 도로가 휘면 배경이 반대로 살짝 움직여요
• 하이웨이에서도 "광고 보고 이어하기" 가능
• 화면은 항상 세로 · 도시/자동차 선택도 뒷모습으로 보여요
• 순위표는 하이웨이 TOP 10 하나로 정리
</ko-KR>

<en-US>
Lane Dash is now all about Highway! 🏎️
• Classic mode is gone: one portrait, behind-the-car game
• The road stretches farther and the city backdrop is smaller
• The backdrop leans slightly against the road's bends
• "Watch an ad to continue" now works in Highway too
• Always portrait; city and car pickers show the rear view
• One Highway TOP 10 leaderboard
</en-US>

---

## 릴리스 노트 — 2.0.1 (versionCode 14)

Play Console의 "이 버전의 새로운 기능" 칸에 그대로 붙여 넣으세요 (언어별 500자 이내: 한국어 161자, 영어 306자).

<ko-KR>
하이웨이 모드가 더 좋아졌어요!
• 좌우 버튼으로 한 번에 한 차선씩 이동
• 연료, 연료통, 방어막, 자석 아이템 추가
• 라바콘·바리케이드 등 장애물이 늘고 더 잘 보여요
• 새로운 세로 타이틀 화면
• 모드에 맞춰 화면이 자동으로 가로/세로 전환 (클래식은 가로, 하이웨이는 세로)
</ko-KR>

<en-US>
Highway mode just got better!
• Left/right buttons: one lane per tap
• Fuel, fuel cans, shield and magnet pickups
• More obstacles, including cones and barriers, and easier to spot
• New portrait title screen
• The screen now switches landscape/portrait with the mode (Classic landscape, Highway portrait)
</en-US>

---

## 릴리스 노트 — 2.0.0 (versionCode 13)

Play Console의 "이 버전의 새로운 기능" 칸에 그대로 붙여 넣으세요 (언어별 500자 이내: 한국어 207자, 영어 363자).

<ko-KR>
새 게임 모드 "하이웨이"가 추가됐어요! 🏎️
• 세로 화면, 차 뒤에서 바라보는 아웃런 스타일 레이싱
• 5차선 도로를 좌우로 달리며 커브를 돌파하세요
• 달릴수록 점점 빨라지고 차가 많아져요
• 아슬아슬하게 지나가면 NEAR MISS 보너스!
• 클래식/하이웨이 모드별 TOP 10 순위표
• 클래식 모드 차선 이동에 묵직한 반동 모션 추가
• 모드 선택 화면 추가
</ko-KR>

<en-US>
New game mode: "Highway"! 🏎️
• Portrait, behind-the-car OutRun-style racing
• Weave through a 5-lane road and take the curves
• It gets faster and busier the longer you survive
• Pass close to traffic for NEAR MISS bonuses!
• Separate TOP 10 leaderboards for Classic and Highway
• Classic lane changes now have a springy, weighty feel
• New mode selection screen
</en-US>
