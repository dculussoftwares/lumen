// Plays the app screens (components/Screen.astro) once, when they first scroll into view. CSS entrances key off the
// `play` class. Without script, or with reduced motion, every screen shows its final state.
const pad = (n: number) => String(n).padStart(2, "0");

/** The status bar clock shows the visitor's own time. */
function stampNow() {
  const now = new Date();
  document.querySelectorAll<HTMLElement>("[data-now]").forEach((el) => {
    el.textContent = `${now.getHours()}:${pad(now.getMinutes())}`;
  });
}

stampNow();
window.setInterval(stampNow, 20_000);

const screens = document.querySelectorAll<HTMLElement>("[data-live]");
if ("IntersectionObserver" in window) {
  const visible = new IntersectionObserver(
    (entries) => {
      for (const { target, isIntersecting } of entries) {
        if (!isIntersecting) continue;
        target.classList.add("play");
        visible.unobserve(target);
      }
    },
    { threshold: 0.25 },
  );
  screens.forEach((s) => visible.observe(s));
} else {
  screens.forEach((s) => s.classList.add("play"));
}
