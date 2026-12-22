// Fabrique les icônes PNG de la version web (web/icones/) depuis branding/arcticons/mairie_poppins.svg.
// À lancer depuis la racine du dépôt : node outils/icones_web.js (Playwright et Chromium).
const { chromium } = require("playwright");
const fs = require("fs");

const FOND = "#6750A4"; // icone_fond (app/src/main/res/values/icone.xml)
(async () => {
  const dessin = fs.readFileSync("branding/arcticons/mairie_poppins.svg", "utf8").replace(/^[\s\S]*?(?=<svg)/, "");
  const navigateur = await chromium.launch();
  for (const taille of [180, 192, 512]) {
    const page = await navigateur.newPage({ viewport: { width: taille, height: taille } });
    // Le dessin tient dans les 62 % du milieu : il reste entier quand Android ou iOS arrondit l'icône.
    await page.setContent(`<style>body{margin:0;background:${FOND};display:grid;place-items:center;height:100vh}svg{width:62%;height:62%}</style>${dessin}`);
    await page.screenshot({ path: `web/icones/icone-${taille}.png` });
    await page.close();
  }
  await navigateur.close();
})();
