/**
 * MonkeyParty — spawns animated SVG monkey/banana silhouettes
 * from a source element. No emoji — proper SVG illustrations.
 */

const MONKEY_SVG = `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 80 100" fill="currentColor">
  <path d="M54 82 C64 88 70 78 66 68 C63 61 56 63 59 70" fill="none" stroke="currentColor" stroke-width="4.5" stroke-linecap="round"/>
  <ellipse cx="38" cy="78" rx="17" ry="19"/>
  <circle cx="12" cy="30" r="9"/>
  <circle cx="68" cy="30" r="9"/>
  <circle cx="40" cy="30" r="23"/>
  <ellipse cx="40" cy="36" rx="13" ry="11" fill-opacity="0.15" fill="white"/>
  <circle cx="32" cy="25" r="4" fill="white"/>
  <circle cx="48" cy="25" r="4" fill="white"/>
  <circle cx="33" cy="26" r="2.2"/>
  <circle cx="49" cy="26" r="2.2"/>
</svg>`;

const JUMP_SVG = `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 90 117" fill="currentColor">
  <path d="M22 56 C12 44 4 34 6 22" fill="none" stroke="currentColor" stroke-width="6.5" stroke-linecap="round"/>
  <path d="M64 56 C74 44 82 34 80 22" fill="none" stroke="currentColor" stroke-width="6.5" stroke-linecap="round"/>
  <circle cx="14" cy="32" r="9"/>
  <circle cx="70" cy="32" r="9"/>
  <circle cx="42" cy="32" r="23"/>
  <ellipse cx="42" cy="38" rx="13" ry="11" fill-opacity="0.15" fill="white"/>
  <circle cx="34" cy="27" r="4.5" fill="white"/>
  <circle cx="50" cy="27" r="4.5" fill="white"/>
  <circle cx="35" cy="28" r="2.5"/>
  <circle cx="51" cy="28" r="2.5"/>
  <ellipse cx="42" cy="80" rx="16" ry="20"/>
</svg>`;

const SPRITES = [MONKEY_SVG, JUMP_SVG, MONKEY_SVG, JUMP_SVG, MONKEY_SVG];

export function useMonkeyParty() {
  /**
   * Spawns animated SVG monkey silhouettes from the given element.
   *
   * @param originEl  source element for the spawn origin
   * @param count     number of sprites to spawn (default 5)
   */
  const spawnMonkeys = (originEl: HTMLElement, count = 5) => {
    const rect = originEl.getBoundingClientRect();
    const cx = rect.left + rect.width / 2;
    const cy = rect.top  + rect.height / 2;

    for (let i = 0; i < count; i++) {
      const svg   = SPRITES[Math.floor(Math.random() * SPRITES.length)];
      const el    = document.createElement('div');

      const dx       = (Math.random() - 0.5) * 280;
      const dy       = -(Math.random() * 180 + 60);
      const rot      = (Math.random() - 0.5) * 60;
      const size     = Math.random() * 18 + 24;
      const delay    = i * 55;
      const duration = 950 + Math.random() * 450;

      // Amber or ink colour
      const clr = Math.random() > 0.65 ? '#C08B2A' : '#1A1714';

      el.innerHTML = svg;
      el.style.cssText = `
        position: fixed;
        left: ${cx}px;
        top:  ${cy}px;
        width: ${size}px;
        height: ${size * 1.25}px;
        color: ${clr};
        pointer-events: none;
        z-index: 99999;
        transform: translate(-50%, -50%);
        will-change: transform, opacity;
        user-select: none;
      `;

      document.body.appendChild(el);

      requestAnimationFrame(() => {
        setTimeout(() => {
          el.style.transition = `transform ${duration}ms cubic-bezier(0.22, 1, 0.36, 1), opacity ${duration * 0.42}ms ease ${duration * 0.58}ms`;
          el.style.transform  = `translate(calc(-50% + ${dx}px), calc(-50% + ${dy}px)) rotate(${rot}deg) scale(0.25)`;
          el.style.opacity    = '0';
        }, delay);
      });

      setTimeout(() => el.remove(), delay + duration + 120);
    }
  };

  /**
   * Celebration burst from the screen center.
   *
   * @param count number of sprites (default 10)
   */
  const spawnCelebration = (count = 10) => {
    const fakeEl = {
      getBoundingClientRect: () => ({
        left: window.innerWidth / 2 - 1,
        top:  window.innerHeight / 2 - 1,
        width: 2, height: 2,
      }),
    } as HTMLElement;
    spawnMonkeys(fakeEl, count);
  };

  return { spawnMonkeys, spawnCelebration };
}