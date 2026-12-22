// Les icônes au trait de l'appli (outils/maquettes.py et ui/Icones.kt), et le dessin de l'icône (branding/arcticons, CC BY-SA 4.0).
const SVG = "http://www.w3.org/2000/svg";
const TRACES = {
  reglages: ["M12 2.8v2.4M12 18.8v2.4M2.8 12h2.4M18.8 12h2.4M5.5 5.5l1.7 1.7M16.8 16.8l1.7 1.7M5.5 18.5l1.7-1.7M16.8 7.2l1.7-1.7", "M15.2 12a3.2 3.2 0 1 1-6.4 0a3.2 3.2 0 1 1 6.4 0", "M18.6 12a6.6 6.6 0 1 1-13.2 0a6.6 6.6 0 1 1 13.2 0"],
  recherche: ["M17.5 11a6.5 6.5 0 1 1-13 0a6.5 6.5 0 1 1 13 0", "M16 16l4.5 4.5"],
  coche: ["M5 12.5l4.5 4.5L19 7.5"],
  dehors: ["M14 5h5v5M19 5l-8 8M11 7H6v11h11v-5"],
  triangle: ["M12 4l9 16H3z", "M12 10v4.5M12 17.2v.1"],
  fil: ["M4 6.5h16M4 12h16M4 17.5h10"],
  agenda: ["M6 5.5h12a2 2 0 0 1 2 2V18a2 2 0 0 1-2 2H6a2 2 0 0 1-2-2V7.5a2 2 0 0 1 2-2z", "M4 10h16M8.5 3.5v4M15.5 3.5v4"],
  telephone: ["M9 3h6a2 2 0 0 1 2 2v14a2 2 0 0 1-2 2H9a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2z", "M11 18h2"],
  chevron: ["M9 6l6 6-6 6"],
  mairie: ["M3.5 20.5h17M5.5 20.5V11h13v9.5M4 11l8-5 8 5", "M9 20.5v-5.5M12 20.5v-5.5M15 20.5v-5.5", "M12 6V2.5l3 1-3 1"],
  montagne: ["M2.5 19.5l6.5-10 3.5 5 2.5-3.5 6.5 8.5z", "M7 12.6l2-3 1.5 2.2M13.6 12.5l1.4-1.5 1.6 2"],
  nuage: ["M7 15h10.5a3.5 3.5 0 0 0 .3-7 5.5 5.5 0 0 0-10.6 1A3 3 0 0 0 7 15z", "M12.5 12.5l-2 4h3l-2 4"],
  vague: ["M3 15c3-3 6 3 9 0s6 3 9 0", "M3 19.5c3-3 6 3 9 0s6 3 9 0", "M12 3v8M8.5 7.5L12 11l3.5-3.5"],
  flamme: ["M12 21c-3.9 0-6.5-2.6-6.5-6.2 0-3.4 2.4-5.4 3.6-8.3.9 1.6 1.2 2.9 1.1 4.2 1.7-1.3 2.9-3.6 2.7-7.2 3.2 2.3 5.6 6 5.6 10.6 0 4-2.7 6.9-6.5 6.9z", "M12 21c-1.7 0-2.8-1.2-2.8-2.8 0-1.8 1.6-2.7 2.3-4.3 1.6 1.2 3.3 2.5 3.3 4.4 0 1.6-1.1 2.7-2.8 2.7z"],
  logo: ["M6.5 21h25a1.5 1.5 0 0 1 1.5 1.5v12a1.5 1.5 0 0 1-1.5 1.5h-25a1.5 1.5 0 0 1-1.5-1.5v-12a1.5 1.5 0 0 1 1.5-1.5z", "M9 26h16M9 30.5h11M10 36v7M28 36v7", "M9.5 21c2.8-1.9 16.2-1.9 19 0", "M13 20.2v-5.4c0-1.7 12-1.7 12 0v5.4M13 17.4h12", "M41.5 11.5a2.6 2.6 0 0 0-5.2 0M41.5 11.5v6.5", "M41.5 18l2.6 4-1.4 16h-2.4l-1.4-16z", "M39.8 26.5h3.4M41.5 38v4.5", "M23.2 15.2a1.2 1.2 0 1 1-2.4 0a1.2 1.2 0 1 1 2.4 0"],
};

export function icone(nom, classes = "") {
  const svg = document.createElementNS(SVG, "svg");
  svg.setAttribute("viewBox", nom === "logo" ? "0 0 48 48" : "0 0 24 24");
  svg.setAttribute("class", `icone ${classes}`.trim());
  svg.setAttribute("aria-hidden", "true");
  for (const d of TRACES[nom]) {
    const p = document.createElementNS(SVG, "path");
    p.setAttribute("d", d);
    svg.append(p);
  }
  return svg;
}
