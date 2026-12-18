// UI text in Korean and English, the same strings as the app's res/values (English) and values-ko.
// Korean browsers get Korean; everyone else gets English (?lang=en / ?lang=ko forces one, e.g. for
// store screenshots). Keep the two tables in step.
const LANG = (() => {
  const forced = typeof location !== 'undefined' && new URLSearchParams(location.search).get('lang');
  if (forced === 'ko' || forced === 'en') return forced;
  return /^ko\b/i.test((navigator.languages && navigator.languages[0]) || navigator.language || '') ? 'ko' : 'en';
})();

const STRINGS = {
  en: {
    home_tagline: 'Dash through the city, one lane at a time',
    home_change_ride: 'Change city & car',
    daily_goal: "Today's goal: {0}", goal_score: 'score {0} in one run', goal_survive: 'survive {0} seconds',
    goal_near_miss: '{0} near misses in one run', goal_fuel: '{0} fuel cans in one run', goal_plays: 'play {0} runs',
    goal_done: "Today's goal complete!", streak_days: '{0} days in a row',
    city_select_title: 'Choose a city',
    city_select_next: 'Next: choose a car',
    city_seoul: 'Seoul', city_tokyo: 'Tokyo', city_newyork: 'New York', city_paris: 'Paris',
    car_select_title: 'Choose a car',
    car_select_start: 'Start game',
    car_suv: 'SUV', car_sports_car: 'Sports car', car_sedan: 'Sedan', car_van: 'Van',
    lane_left: 'Left lane', lane_right: 'Right lane', pause: 'Pause',
    controls_hint: '← / → or the buttons move one lane, P pauses',
    pause_title: 'Paused', pause_resume: 'Resume', pause_restart: 'Restart',
    gameover_fuel_empty: 'Out of fuel', gameover_crash: 'Crashed',
    gameover_stats: 'Survived {0}s · Near misses {1} · Fuel {2}',
    gameover_plays_today: 'Run #{0} today', gameover_run_again: 'Run again',
    rank_qualified: 'You made the TOP 10!', rank_name_hint: 'Your name', rank_submit: 'Submit',
    rank_submitting: 'Submitting…', rank_points_to_top10: '{0} more points to the TOP 10!',
    leaderboard: 'Leaderboard', share: 'Share', share_copied: 'Copied!',
    share_text: '🚗💨 Lane Dash — {1} points in {0}! (My best: {2})\nPlay in your browser → {3}\nGoogle Play → {4}',
    hud_shield: 'Shield {0}s', hud_magnet: 'Magnet {0}s', hud_level_up: 'LEVEL {0}  ·  Faster!',
    leaderboard_subtitle: 'Worldwide ranking', leaderboard_loading: 'Loading…',
    leaderboard_failed_title: "Couldn't load the leaderboard.",
    rank_submit_failed: "Couldn't send your score. {0}", rank_offline_retry: 'Not connected · Retry', retry: 'Retry',
    error_offline: 'Please check your internet connection.', error_timeout: 'The connection timed out. Please try again.',
    error_server: 'Something went wrong. Please try again in a moment.',
    leaderboard_empty: 'No scores yet.\nBe the first on the board!',
    leaderboard_home: 'Home',
    settings_title: 'Sound settings', settings_bgm: 'Music', settings_sfx: 'Effects', settings_vibration: 'Vibration',
    settings_vibration_hint: 'Mobile browsers only', settings_close: 'Close',
    daily_challenge: 'Daily challenge',
    challenge_button: 'Daily challenge · {0} · {1}',
    challenge_best: 'Your best today: {0} · one life, same road for everyone',
    challenge_hint: 'Same road for everyone today · one life',
    board_all_time: 'All time',
    board_weekly: 'This week',
    board_today: 'Today',
    board_challenge: 'Challenge',
    my_rank: 'Your best {0} · #{1} · top {2}%',
    my_rank_no_percent: 'Your best {0} · #{1}',
    my_rank_capped: 'Your best {0} · outside the top {1}',
    share_text_challenge: '🚗💨 Lane Dash daily challenge — {0} points in {1}! Same road for everyone today, can you beat it?\nPlay in your browser → {2}\nGoogle Play → {3}',
    share_card_footer: 'Free on Google Play and in your browser',
    paint_title: 'Paint · earned with your play streak',
    paint_stock: 'Stock',
    paint_shift: '3-day paint',
    paint_flip: '7-day paint',
    paint_twist: '14-day paint',
    paint_chrome: '30-day chrome',
    paint_locked: '{0} days in a row',
    streak_next_paint: '{0} more days in a row for a new paint',
    paint_unlocked: 'New paint unlocked: {0}! Pick it on the car screen',
    related_title: 'More games to try', related_try: 'Try {0} too',
  },
  ko: {
    home_tagline: '한 차선씩, 도시를 질주하세요',
    home_change_ride: '도시·자동차 바꾸기',
    daily_goal: '오늘의 목표: {0}', goal_score: '한 판에 {0}점', goal_survive: '{0}초 버티기',
    goal_near_miss: '한 판에 근접 회피 {0}번', goal_fuel: '한 판에 연료통 {0}개', goal_plays: '{0}판 달리기',
    goal_done: '오늘의 목표 달성!', streak_days: '{0}일 연속 출석',
    city_select_title: '도시 선택',
    city_select_next: '다음: 자동차 선택',
    city_seoul: '서울', city_tokyo: '도쿄', city_newyork: '뉴욕', city_paris: '파리',
    car_select_title: '자동차 선택',
    car_select_start: '게임 시작',
    car_suv: 'SUV', car_sports_car: '스포츠카', car_sedan: '세단', car_van: '승합차',
    lane_left: '왼쪽 차선', lane_right: '오른쪽 차선', pause: '일시정지',
    controls_hint: '← / → 키나 버튼으로 한 차선씩 이동, P 키로 일시정지',
    pause_title: '일시정지', pause_resume: '계속하기', pause_restart: '다시 시작',
    gameover_fuel_empty: '연료 소진', gameover_crash: '충돌 발생',
    gameover_stats: '생존 {0}초 · 근접 회피 {1}회 · 연료 {2}개',
    gameover_plays_today: '오늘 {0}번째 판', gameover_run_again: '다시 달리기',
    rank_qualified: 'TOP 10 진입!', rank_name_hint: '이름 입력', rank_submit: '등록하기',
    rank_submitting: '등록 중...', rank_points_to_top10: 'TOP 10까지 {0}점!',
    leaderboard: '순위표', share: '공유하기', share_copied: '복사됨!',
    share_text: '🚗💨 Lane Dash — {0}에서 {1}점! (내 최고 {2}점)\n웹에서 바로 플레이 → {3}\nGoogle Play → {4}',
    hud_shield: '방어막 {0}초', hud_magnet: '자석 {0}초', hud_level_up: 'LEVEL {0}  ·  더 빨라져요!',
    leaderboard_subtitle: '전 세계 순위', leaderboard_loading: '불러오는 중...',
    leaderboard_failed_title: '순위표를 불러오지 못했어요.',
    rank_submit_failed: '점수를 보내지 못했어요. {0}', rank_offline_retry: '연결 안 됨 · 다시 시도', retry: '다시 시도',
    error_offline: '인터넷 연결을 확인해 주세요.', error_timeout: '연결 시간이 초과됐어요. 다시 시도해 주세요.',
    error_server: '일시적인 오류예요. 잠시 후 다시 시도해 주세요.',
    leaderboard_empty: '아직 기록이 없어요.\n첫 번째 기록을 남겨보세요!',
    leaderboard_home: '홈으로',
    settings_title: '사운드 설정', settings_bgm: '배경음악', settings_sfx: '효과음', settings_vibration: '진동',
    settings_vibration_hint: '모바일 브라우저에서만 동작', settings_close: '닫기',
    daily_challenge: '오늘의 도전',
    challenge_button: '오늘의 도전 · {0} · {1}',
    challenge_best: '오늘 내 최고 {0}점 · 모두 같은 길, 한 번의 기회',
    challenge_hint: '오늘은 모두 같은 길 · 한 번의 기회',
    board_all_time: '전체',
    board_weekly: '이번 주',
    board_today: '오늘',
    board_challenge: '도전',
    my_rank: '내 최고 {0}점 · {1}위 · 상위 {2}%',
    my_rank_no_percent: '내 최고 {0}점 · {1}위',
    my_rank_capped: '내 최고 {0}점 · {1}위 밖',
    share_text_challenge: '🚗💨 Lane Dash 오늘의 도전 — {1}에서 {0}점! 오늘은 모두 같은 길, 이길 수 있을까요?\n웹에서 바로 플레이 → {2}\nGoogle Play → {3}',
    share_card_footer: 'Google Play와 웹에서 무료로 플레이',
    paint_title: '도색 · 연속 출석 보상',
    paint_stock: '기본',
    paint_shift: '3일 도색',
    paint_flip: '7일 도색',
    paint_twist: '14일 도색',
    paint_chrome: '30일 크롬',
    paint_locked: '{0}일 연속',
    streak_next_paint: '{0}일 더 연속 출석하면 새 도색',
    paint_unlocked: '새 도색 해금: {0}! 자동차 선택에서 고를 수 있어요',
    related_title: '함께 즐기면 좋은 게임', related_try: '{0}도 달려 보기',
  },
};

/** The UI string `key` in the player's language, with {0}, {1}… filled from `args`. */
function t(key, ...args) {
  const s = STRINGS[LANG][key] ?? STRINGS.en[key] ?? key;
  return s.replace(/\{(\d+)\}/g, (_, i) => String(args[Number(i)]));
}

/** Fills `data-i18n` text, and `data-i18n-aria` / `data-i18n-placeholder` attributes. */
function applyI18n(root) {
  const scope = root || document;
  document.documentElement.lang = LANG;
  scope.querySelectorAll('[data-i18n]').forEach((el) => { el.textContent = t(el.dataset.i18n); });
  scope.querySelectorAll('[data-i18n-aria]').forEach((el) => el.setAttribute('aria-label', t(el.dataset.i18nAria)));
  scope.querySelectorAll('[data-i18n-placeholder]').forEach((el) => el.setAttribute('placeholder', t(el.dataset.i18nPlaceholder)));
}
