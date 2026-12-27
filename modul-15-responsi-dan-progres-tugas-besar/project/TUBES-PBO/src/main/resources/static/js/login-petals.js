(() => {
  const canvas = document.querySelector('.petal-canvas');
  if (!canvas) return;

  const context = canvas.getContext('2d');
  if (!context) return;

  const motionPreference = window.matchMedia('(prefers-reduced-motion: reduce)');
  const petals = [];
  let width = 0;
  let height = 0;
  let frame = 0;
  let lastTime = 0;

  function createPetal(randomY = false) {
    return {
      x: Math.random() * width,
      y: randomY ? Math.random() * height : -15,
      size: 2.5 + Math.random() * 3.5,
      speed: 18 + Math.random() * 20,
      drift: 10 + Math.random() * 18,
      phase: Math.random() * Math.PI * 2,
      rotation: Math.random() * Math.PI * 2
    };
  }

  function resize() {
    const ratio = Math.min(window.devicePixelRatio || 1, 1.5);
    width = window.innerWidth;
    height = window.innerHeight;
    canvas.width = Math.round(width * ratio);
    canvas.height = Math.round(height * ratio);
    context.setTransform(ratio, 0, 0, ratio, 0, 0);

    const count = width < 420 ? 12 : width < 768 ? 20 : 32;
    while (petals.length < count) petals.push(createPetal(true));
    petals.length = count;
    context.clearRect(0, 0, width, height);
  }

  function stop() {
    if (frame) window.cancelAnimationFrame(frame);
    frame = 0;
    context.clearRect(0, 0, width, height);
  }

  function draw(time) {
    frame = 0;
    if (document.hidden || motionPreference.matches) return;

    const delta = Math.min((time - (lastTime || time)) / 1000, 0.04);
    lastTime = time;
    context.clearRect(0, 0, width, height);
    petals.forEach((petal) => {
      petal.y += petal.speed * delta;
      petal.phase += delta;
      petal.x += Math.sin(petal.phase) * petal.drift * delta;
      petal.rotation += delta;
      if (petal.y > height + 12) Object.assign(petal, createPetal());
      context.save();
      context.translate(petal.x, petal.y);
      context.rotate(petal.rotation);
      context.fillStyle = 'rgba(255, 222, 231, 0.82)';
      context.beginPath();
      context.ellipse(0, 0, petal.size, petal.size * 0.58, 0, 0, Math.PI * 2);
      context.fill();
      context.restore();
    });
    frame = window.requestAnimationFrame(draw);
  }

  function updateMotion() {
    if (motionPreference.matches || document.hidden) {
      stop();
    } else if (!frame) {
      frame = window.requestAnimationFrame(draw);
    }
  }

  resize();
  window.addEventListener('resize', resize, { passive: true });
  document.addEventListener('visibilitychange', updateMotion);
  motionPreference.addEventListener('change', updateMotion);
  updateMotion();
  window.addEventListener('pagehide', () => {
    stop();
    window.removeEventListener('resize', resize);
    document.removeEventListener('visibilitychange', updateMotion);
    motionPreference.removeEventListener('change', updateMotion);
  }, { once: true });
})();
