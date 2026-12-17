// The score card image for sharing — mirrors app/.../ui/screens/ShareCard.kt (same layout, 1080x1350):
// the title scene darkened, the title, the score, the car on a glow, and where to get the game.
// The share text (with the web and Google Play links) goes along with it.

const SHARE_CARD_W = 1080;
const SHARE_CARD_H = 1350;

function loadShareImage(src) {
  return new Promise((resolve) => {
    const img = new Image();
    img.onload = () => resolve(img);
    img.onerror = () => resolve(null);
    img.src = src;
  });
}

/** Draws the card; info = { score, cityName, carName, challenge (bool), carSrc, sceneSrc }. Resolves to a canvas. */
async function drawShareCard(info) {
  const canvas = document.createElement('canvas');
  canvas.width = SHARE_CARD_W;
  canvas.height = SHARE_CARD_H;
  const g = canvas.getContext('2d');
  const [scene, car] = await Promise.all([loadShareImage(info.sceneSrc), loadShareImage(info.carSrc)]);
  const font = (weight, size) => `${weight} ${size}px -apple-system, 'Apple SD Gothic Neo', 'Noto Sans KR', 'Malgun Gothic', sans-serif`;
  const center = SHARE_CARD_W / 2;

  g.fillStyle = '#120B22';
  g.fillRect(0, 0, SHARE_CARD_W, SHARE_CARD_H);
  if (scene) {
    const srcH = scene.width * SHARE_CARD_H / SHARE_CARD_W;
    const top = Math.max(0, (scene.height - srcH) * 0.2);
    g.drawImage(scene, 0, top, scene.width, srcH, 0, 0, SHARE_CARD_W, SHARE_CARD_H);
  }
  const shade = g.createLinearGradient(0, 0, 0, SHARE_CARD_H);
  shade.addColorStop(0, 'rgba(18,11,34,0.8)');
  shade.addColorStop(0.45, 'rgba(18,11,34,0.4)');
  shade.addColorStop(0.7, 'rgba(18,11,34,0.8)');
  shade.addColorStop(1, 'rgba(18,11,34,0.9)');
  g.fillStyle = shade;
  g.fillRect(0, 0, SHARE_CARD_W, SHARE_CARD_H);

  g.textAlign = 'center';
  g.save();
  g.shadowColor = 'rgba(0,0,0,0.67)';
  g.shadowBlur = 16;
  g.shadowOffsetY = 6;
  g.fillStyle = '#FFC93C';
  g.font = font(900, 150);
  g.fillText('LANE DASH', center, 230);
  g.restore();

  g.fillStyle = '#FF2E92';
  g.font = font(700, 46);
  g.fillText(info.challenge ? t('daily_challenge') : info.cityName, center, 400);

  g.fillStyle = 'rgba(255,255,255,0.8)';
  g.font = font(900, 54);
  g.fillText('SCORE', center, 500);
  g.save();
  g.shadowColor = 'rgba(0,0,0,0.67)';
  g.shadowBlur = 18;
  g.shadowOffsetY = 8;
  g.fillStyle = '#FFFFFF';
  g.font = font(900, 210);
  g.fillText(info.score.toLocaleString(), center, 700);
  g.restore();

  if (car) {
    const w = 480, h = w * car.height / car.width, bottom = 1170;
    const glow = g.createRadialGradient(center, bottom - 10, 0, center, bottom - 10, 260);
    glow.addColorStop(0, 'rgba(255,201,60,0.53)');
    glow.addColorStop(1, 'rgba(255,201,60,0)');
    g.fillStyle = glow;
    g.beginPath();
    g.ellipse(center, bottom - 10, 260, 50, 0, 0, Math.PI * 2);
    g.fill();
    g.drawImage(car, center - w / 2, bottom - h, w, h);
  }
  g.fillStyle = '#FFFFFF';
  g.font = font(700, 42);
  g.fillText(`${info.carName} · ${info.cityName}`, center, 1225);

  g.fillStyle = 'rgba(0,0,0,0.6)';
  g.fillRect(0, 1262, SHARE_CARD_W, SHARE_CARD_H - 1262);
  g.fillStyle = '#FFFFFF';
  g.font = font(700, 34);
  g.fillText(t('share_card_footer'), center, 1306);
  g.fillStyle = '#FFC93C';
  g.font = font(700, 28);
  g.fillText('khcompany.app/LaneDash/web', center, 1340);
  return canvas;
}

/**
 * Shares the card image with the text where the browser can share files (most phones); otherwise shares
 * or copies the text alone. Resolves to 'shared', 'copied' or 'cancelled'.
 */
async function shareScoreCard(info, text) {
  let file = null;
  try {
    const canvas = await drawShareCard(info);
    const blob = await new Promise((resolve) => canvas.toBlob(resolve, 'image/png'));
    if (blob) file = new File([blob], 'lane_dash_score.png', { type: 'image/png' });
  } catch (e) {
    console.error('share card failed', e);
  }
  try {
    if (file && navigator.canShare && navigator.canShare({ files: [file], text })) {
      await navigator.share({ files: [file], text });
      return 'shared';
    }
    if (navigator.share) {
      await navigator.share({ text });
      return 'shared';
    }
    await navigator.clipboard.writeText(text);
    return 'copied';
  } catch (e) {
    if (e && e.name === 'AbortError') return 'cancelled';
    throw e;
  }
}
